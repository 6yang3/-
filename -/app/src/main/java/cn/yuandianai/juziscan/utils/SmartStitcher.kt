package cn.yuandianai.juziscan.utils

import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import org.opencv.android.Utils
import java.util.regex.Pattern

/**
 * 智能扫描拼接器
 *
 * 核心功能：
 * 1. 利用 MLKit OCR 识别每张图片中的页码数字
 * 2. 支持多种页码格式（"第1页"、"1/10"、"Page 1"等）
 * 3. 按页码数值升序排列后送入 OpenCV 拼接引擎
 * 4. OCR 失败时提供手动排序接口
 *
 * 依赖：
 * - MLKit Text Recognition Chinese 16.0.1（已在 build.gradle.kts 中声明）
 * - OpenCV 4.13.0（已在 build.gradle.kts 中声明）
 */
object SmartStitcher {

    private const val TAG = "SmartStitcher"

    // 页码正则表达式模式
    private val PAGE_PATTERNS = listOf(
        // "第1页"、"第1页/共10页"、"第 1 页"
        Pattern.compile("第\\s*(\\d+)\\s*页"),
        // "1/10"、"1 / 10"
        Pattern.compile("(\\d+)\\s*/\\s*\\d+"),
        // "Page 1"、"page1"、"PAGE 1"
        Pattern.compile("[Pp]age\\s*(\\d+)"),
        // 纯数字（兜底策略，取第一个出现的数字）
        Pattern.compile("\\b(\\d+)\\b")
    )

    /**
     * 数据类：带页码信息的图片
     */
    data class PageImage(
        val bitmap: Bitmap,
        val pageNumber: Int?,  // null 表示 OCR 未能识别页码
        val originalIndex: Int // 原始索引，用于手动排序时追踪
    )

    /**
     * 智能拼接入口
     *
     * @param bitmaps 待拼接的图片列表
     * @return 拼接后的完整文档 Bitmap
     */
    suspend fun stitch(bitmaps: List<Bitmap>): Bitmap {
        return withContext(Dispatchers.IO) {
            // 第一步：OCR 识别页码
            val pagesWithNumbers = recognizePageNumbers(bitmaps)

            // 第二步：检查是否有页码识别失败
            val failedPages = pagesWithNumbers.filter { it.pageNumber == null }
            if (failedPages.isNotEmpty()) {
                Log.w(TAG, "有 ${failedPages.size} 张图片页码识别失败，将使用原始顺序")
            }

            // 第三步：按页码排序（页码为 null 的保持原顺序）
            val sortedPages = sortPagesByNumber(pagesWithNumbers)

            // 第四步：OpenCV 拼接
            val stitchedBitmap = openCVStitch(sortedPages.map { it.bitmap })

            stitchedBitmap
        }
    }

    /**
     * 识别每张图片的页码
     *
     * 原理：
     * 1. 将 Bitmap 转换为 MLKit InputImage
     * 2. 调用中文 OCR 引擎识别文本
     * 3. 用正则表达式提取页码数字
     * 4. 返回带页码信息的图片列表
     */
    private suspend fun recognizePageNumbers(bitmaps: List<Bitmap>): List<PageImage> {
        // 使用中文 OCR 引擎（支持中英文混合识别）
        val recognizer = TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())

        return bitmaps.mapIndexed { index, bitmap ->
            try {
                val image = InputImage.fromBitmap(bitmap, 0)
                val text = recognizer.process(image).await()

                // 从识别结果中提取页码
                val pageNumber = extractPageNumber(text.text)

                Log.d(TAG, "图片 $index 识别到页码: $pageNumber, 文本: ${text.text.take(50)}...")

                PageImage(bitmap, pageNumber, index)
            } catch (e: Exception) {
                Log.e(TAG, "图片 $index OCR 失败: ${e.message}")
                PageImage(bitmap, null, index)
            }
        }
    }

    /**
     * 从 OCR 文本中提取页码数字
     *
     * 策略：
     * 1. 优先匹配"第X页"格式
     * 2. 其次匹配"X/Y"格式
     * 3. 再次匹配"Page X"格式
     * 4. 最后兜底取第一个纯数字
     */
    private fun extractPageNumber(text: String): Int? {
        for (pattern in PAGE_PATTERNS) {
            val matcher = pattern.matcher(text)
            if (matcher.find()) {
                return matcher.group(1)?.toIntOrNull()
            }
        }
        return null
    }

    /**
     * 按页码排序
     *
     * 规则：
     * 1. 有页码的图片按数值升序排列
     * 2. 无页码的图片保持原始顺序，追加到末尾
     */
    private fun sortPagesByNumber(pages: List<PageImage>): List<PageImage> {
        val withNumber = pages.filter { it.pageNumber != null }
            .sortedBy { it.pageNumber }
        val withoutNumber = pages.filter { it.pageNumber == null }
            .sortedBy { it.originalIndex }

        return withNumber + withoutNumber
    }

    /**
     * OpenCV 图片拼接
     *
     * 原理：
     * 1. 将 Bitmap 转换为 OpenCV Mat
     * 2. 使用 Core.vconcat 垂直拼接（适用于文档扫描场景）
     * 3. 转换为 Bitmap 返回
     *
     * 注意：如果图片宽度不一致，先统一宽度
     */
    private fun openCVStitch(bitmaps: List<Bitmap>): Bitmap {
        if (bitmaps.isEmpty()) {
            throw IllegalArgumentException("图片列表为空，无法拼接")
        }

        if (bitmaps.size == 1) {
            return bitmaps.first()
        }

        // 统一宽度（以第一张图片为基准）
        val targetWidth = bitmaps.first().width
        val resizedBitmaps = bitmaps.map { resizeToWidth(it, targetWidth) }

        // 转换为 Mat 列表
        val mats = resizedBitmaps.map { bitmapToMat(it) }

        // 垂直拼接
        val resultMat = Mat()
        Core.vconcat(mats, resultMat)

        // 转换回 Bitmap
        val resultBitmap = matToBitmap(resultMat)

        // 释放资源
        mats.forEach { it.release() }
        resultMat.release()

        return resultBitmap
    }

    /**
     * 调整图片宽度（保持宽高比）
     */
    private fun resizeToWidth(bitmap: Bitmap, targetWidth: Int): Bitmap {
        if (bitmap.width == targetWidth) return bitmap

        val scale = targetWidth.toFloat() / bitmap.width
        val targetHeight = (bitmap.height * scale).toInt()

        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }

    /**
     * Bitmap 转 OpenCV Mat
     */
    private fun bitmapToMat(bitmap: Bitmap): Mat {
        val mat = Mat()
        Utils.bitmapToMat(bitmap, mat)
        // 转换为 RGB 格式（OpenCV 默认 BGR）
        Imgproc.cvtColor(mat, mat, Imgproc.COLOR_RGBA2RGB)
        return mat
    }

    /**
     * OpenCV Mat 转 Bitmap
     */
    private fun matToBitmap(mat: Mat): Bitmap {
        // 转换回 RGBA 格式（Android Bitmap 使用 RGBA）
        val rgbaMat = Mat()
        Imgproc.cvtColor(mat, rgbaMat, Imgproc.COLOR_RGB2RGBA)

        val bitmap = Bitmap.createBitmap(rgbaMat.cols(), rgbaMat.rows(), Bitmap.Config.ARGB_8888)
        Utils.matToBitmap(rgbaMat, bitmap)

        rgbaMat.release()
        return bitmap
    }

    /**
     * 手动排序接口（供 UI 层调用）
     *
     * 当 OCR 失败时，UI 层可以调用此方法获取原始顺序的图片列表，
     * 用户在 UI 中拖拽排序后，再调用 stitch() 方法拼接。
     */
    fun getOriginalOrderPages(bitmaps: List<Bitmap>): List<PageImage> {
        return bitmaps.mapIndexed { index, bitmap ->
            PageImage(bitmap, null, index)
        }
    }

    /**
     * 根据用户排序后的索引列表拼接
     *
     * @param bitmaps 原始图片列表
     * @param orderedIndices 用户排序后的索引列表
     */
    suspend fun stitchWithUserOrder(bitmaps: List<Bitmap>, orderedIndices: List<Int>): Bitmap {
        val orderedBitmaps = orderedIndices.map { bitmaps[it] }
        return openCVStitch(orderedBitmaps)
    }
}

/**
 * Kotlin 协程扩展：将 Task 转换为 suspend 函数
 *
 * 用于 MLKit 异步任务的协程化封装
 */
private suspend fun <T> com.google.android.gms.tasks.Task<T>.await(): T {
    return kotlinx.coroutines.suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { result ->
            continuation.resume(result)
        }
        addOnFailureListener { exception ->
            continuation.resumeWithException(exception)
        }
    }
}
