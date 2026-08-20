package cn.yuandianai.juziscan.filter

import android.content.Context
import android.graphics.Bitmap
import android.renderscript.Allocation
import android.renderscript.Element
import android.renderscript.RenderScript
import android.renderscript.ScriptIntrinsic3DConvolve
import android.renderscript.Type
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * LUT 色彩处理器
 *
 * 核心功能：
 * 1. 解析 .cube 格式 LUT 文件（Adobe 标准色彩查找表）
 * 2. 使用 RenderScript GPU 加速应用 LUT 滤镜
 * 3. 支持实时预览和后期处理
 *
 * 原理：
 * - LUT（Look-Up Table）是 3D 色彩映射表，将输入 RGB 映射到输出 RGB
 * - .cube 格式是行业标准，包含 LUT 尺寸和 RGB 映射数据
 * - RenderScript 利用 GPU 并行计算加速色彩转换
 *
 * 依赖：
 * - RenderScript（Android SDK 内置，无需额外依赖）
 */
object ColorProcessor {

    private const val TAG = "ColorProcessor"

    // 缓存已加载的 LUT 数据，避免重复解析
    private val lutCache = mutableMapOf<String, LUTData>()

    /**
     * LUT 数据结构
     *
     * @param size LUT 维度大小（通常 17、25、33）
     * @param rgbData RGB 映射数据，大小为 size^3 * 3
     */
    data class LUTData(
        val size: Int,
        val rgbData: FloatArray
    )

    /**
     * 应用 LUT 滤镜到 Bitmap
     *
     * @param context Android Context，用于访问 assets
     * @param bitmap 原始图片
     * @param lutFileName LUT 文件名（位于 assets/luts/ 目录）
     * @return 应用滤镜后的图片
     */
    suspend fun applyLUT(
        context: Context,
        bitmap: Bitmap,
        lutFileName: String
    ): Bitmap {
        return withContext(Dispatchers.IO) {
            try {
                // 第一步：加载或从缓存获取 LUT 数据
                val lutData = lutCache.getOrPut(lutFileName) {
                    loadLUTFromAssets(context, lutFileName)
                }

                // 第二步：使用 RenderScript 应用 LUT
                applyLUTWithRenderScript(context, bitmap, lutData)
            } catch (e: Exception) {
                Log.e(TAG, "应用 LUT 失败: ${e.message}")
                bitmap // 失败时返回原图
            }
        }
    }

    /**
     * 从 assets 加载 .cube LUT 文件
     *
     * .cube 文件格式：
     * ```
     * TITLE "Leica Vivid"
     * LUT_3D_SIZE 33
     * 0.0 0.0 0.0
     * 0.03 0.01 0.02
     * ...
     * ```
     */
    private fun loadLUTFromAssets(context: Context, fileName: String): LUTData {
        val inputStream = context.assets.open("luts/$fileName")
        val reader = BufferedReader(InputStreamReader(inputStream))

        var size = 0
        val rgbValues = mutableListOf<Float>()

        reader.useLines { lines ->
            for (line in lines) {
                val trimmed = line.trim()

                // 跳过空行和注释
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue

                // 解析 LUT 尺寸
                if (trimmed.startsWith("LUT_3D_SIZE")) {
                    size = trimmed.substringAfter("LUT_3D_SIZE").trim().toInt()
                    continue
                }

                // 解析 RGB 值（三个浮点数，空格分隔）
                if (trimmed.matches(Regex("^[-\\d.]+\\s+[-\\d.]+\\s+[-\\d.]+$"))) {
                    val parts = trimmed.split("\\s+".toRegex())
                    if (parts.size == 3) {
                        rgbValues.add(parts[0].toFloat())
                        rgbValues.add(parts[1].toFloat())
                        rgbValues.add(parts[2].toFloat())
                    }
                }
            }
        }

        if (size == 0 || rgbValues.isEmpty()) {
            throw IllegalArgumentException("无效的 LUT 文件: $fileName")
        }

        Log.d(TAG, "加载 LUT: $fileName, 尺寸: $size, 数据量: ${rgbValues.size}")

        return LUTData(size, rgbValues.toFloatArray())
    }

    /**
     * 使用 RenderScript GPU 加速应用 LUT
     *
     * 原理：
     * 1. 将 Bitmap 转换为 RenderScript Allocation
     * 2. 对每个像素的 RGB 值进行三线性插值
     * 3. 根据 LUT 映射计算输出颜色
     * 4. GPU 并行处理所有像素
     */
    private fun applyLUTWithRenderScript(
        context: Context,
        bitmap: Bitmap,
        lutData: LUTData
    ): Bitmap {
        val renderScript = RenderScript.create(context)

        try {
            // 创建输入 Allocation
            val inputAllocation = Allocation.createFromBitmap(
                renderScript,
                bitmap,
                Allocation.MipmapControl.MIPMAP_NONE,
                Allocation.USAGE_SCRIPT
            )

            // 创建输出 Allocation
            val outputAllocation = Allocation.createTyped(
                renderScript,
                inputAllocation.type
            )

            // 创建 LUT 脚本（使用自定义 RenderScript 内核）
            val script = ScriptC_lut(renderScript)

            // 设置 LUT 数据
            val lutType = Type.Builder(renderScript, Element.F32_3(renderScript))
                .setX(lutData.size * lutData.size * lutData.size)
            val lutAllocation = Allocation.createTyped(renderScript, lutType.create())
            lutAllocation.copyFrom(lutData.rgbData)

            script.set_lutSize(lutData.size)
            script.set_lutData(lutAllocation)

            // 执行滤镜
            script.forEach_lutFilter(inputAllocation, outputAllocation)

            // 复制结果到 Bitmap
            val resultBitmap = bitmap.copy(bitmap.config, true)
            outputAllocation.copyTo(resultBitmap)

            inputAllocation.destroy()
            outputAllocation.destroy()
            lutAllocation.destroy()
            script.destroy()

            return resultBitmap
        } finally {
            renderScript.destroy()
        }
    }

    /**
     * 清除 LUT 缓存
     */
    fun clearCache() {
        lutCache.clear()
        Log.d(TAG, "LUT 缓存已清除")
    }

    /**
     * 预加载常用 LUT（应用启动时调用，提升首次使用速度）
     */
    suspend fun preloadLUTs(context: Context, fileNames: List<String>) {
        withContext(Dispatchers.IO) {
            fileNames.forEach { fileName ->
                if (!lutCache.containsKey(fileName)) {
                    lutCache[fileName] = loadLUTFromAssets(context, fileName)
                }
            }
        }
    }
}
