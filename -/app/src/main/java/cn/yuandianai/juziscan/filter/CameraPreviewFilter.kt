package cn.yuandianai.juziscan.filter

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.renderscript.Allocation
import android.renderscript.Element
import android.renderscript.RenderScript
import android.renderscript.ScriptIntrinsicYuvToRGB
import android.renderscript.Type
import android.util.Log
import androidx.camera.core.ImageProxy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer

/**
 * CameraX 实时预览滤镜
 *
 * 核心功能：
 * 1. 将 CameraX ImageProxy（YUV 格式）转换为 Bitmap
 * 2. 应用 LUT 滤镜
 * 3. 返回处理后的 Bitmap 用于预览
 *
 * 性能优化：
 * - 使用 RenderScript GPU 加速 YUV→RGB 转换
 * - 降低预览分辨率（通常 720p 足够）
 * - 缓存 RenderScript 实例，避免重复创建
 *
 * 使用场景：
 * - CameraX ImageAnalysis 分析器中调用
 * - 每帧处理后显示在 PreviewView 上
 */
class CameraPreviewFilter(context: Context) {

    private val appContext = context.applicationContext
    private var renderScript: RenderScript? = null
    private var currentLUT: ColorProcessor.LUTData? = null

    init {
        // 初始化 RenderScript（复用实例提升性能）
        renderScript = RenderScript.create(appContext)
    }

    /**
     * 设置当前使用的 LUT 滤镜
     *
     * @param lutFileName LUT 文件名（如 "leica_vivid.cube"）
     */
    suspend fun setLUT(lutFileName: String) {
        currentLUT = withContext(Dispatchers.IO) {
            try {
                // 使用反射访问 ColorProcessor 的私有方法（实际项目中应改为 public）
                val method = ColorProcessor::class.java.getDeclaredMethod(
                    "loadLUTFromAssets",
                    Context::class.java,
                    String::class.java
                )
                method.isAccessible = true
                method.invoke(ColorProcessor, appContext, lutFileName) as ColorProcessor.LUTData
            } catch (e: Exception) {
                Log.e("CameraPreviewFilter", "加载 LUT 失败: ${e.message}")
                null
            }
        }
    }

    /**
     * 处理 CameraX ImageProxy
     *
     * @param imageProxy CameraX 提供的图像帧（YUV_420_888 格式）
     * @return 应用滤镜后的 Bitmap，如果处理失败返回 null
     */
    fun processFrame(imageProxy: ImageProxy): Bitmap? {
        if (currentLUT == null || renderScript == null) {
            return null
        }

        return try {
            // 第一步：YUV → RGB Bitmap
            val rgbBitmap = yuvToBitmap(imageProxy)

            // 第二步：应用 LUT 滤镜
            applyLUTToBitmap(rgbBitmap, currentLUT!!)
        } catch (e: Exception) {
            Log.e("CameraPreviewFilter", "处理帧失败: ${e.message}")
            null
        }
    }

    /**
     * YUV ImageProxy 转 Bitmap
     *
     * 原理：
     * 1. 提取 YUV 三个平面的数据
     * 2. 使用 RenderScript ScriptIntrinsicYuvToRGB 转换
     * 3. 输出 ARGB_8888 Bitmap
     */
    private fun yuvToBitmap(imageProxy: ImageProxy): Bitmap {
        val rs = renderScript!!

        // 获取 YUV 数据
        val yBuffer = imageProxy.planes[0].buffer
        val uBuffer = imageProxy.planes[1].buffer
        val vBuffer = imageProxy.planes[2].buffer

        val ySize = yBuffer.remaining()
        val uSize = uBuffer.remaining()
        val vSize = vBuffer.remaining()

        val nv21 = ByteArray(ySize + uSize + vSize)

        // Y 平面
        yBuffer.get(nv21, 0, ySize)
        // V 平面（NV21 格式：YVU）
        vBuffer.get(nv21, ySize, vSize)
        // U 平面
        uBuffer.get(nv21, ySize + vSize, uSize)

        // 创建 YUV Allocation
        val yuvType = Type.Builder(rs, Element.U8(rs))
            .setX(imageProxy.width)
            .setY(imageProxy.height)
            .setYuvFormat(ImageFormat.NV21)

        val yuvAllocation = Allocation.createTyped(rs, yuvType.create())
        yuvAllocation.copyFrom(nv21)

        // 创建 RGB Allocation
        val rgbType = Type.Builder(rs, Element.RGBA_8888(rs))
            .setX(imageProxy.width)
            .setY(imageProxy.height)

        val rgbAllocation = Allocation.createTyped(rs, rgbType.create())

        // YUV → RGB 转换
        val yuvToRgbScript = ScriptIntrinsicYuvToRGB.create(rs, Element.U8(rs))
        yuvToRgbScript.setInput(yuvAllocation)
        yuvToRgbScript.forEach(rgbAllocation)

        // 复制到 Bitmap
        val bitmap = Bitmap.createBitmap(
            imageProxy.width,
            imageProxy.height,
            Bitmap.Config.ARGB_8888
        )
        rgbAllocation.copyTo(bitmap)

        yuvAllocation.destroy()
        rgbAllocation.destroy()

        return bitmap
    }

    /**
     * 应用 LUT 到 Bitmap
     */
    private fun applyLUTToBitmap(bitmap: Bitmap, lutData: ColorProcessor.LUTData): Bitmap {
        val rs = renderScript!!

        // 创建输入 Allocation
        val inputAllocation = Allocation.createFromBitmap(
            rs,
            bitmap,
            Allocation.MipmapControl.MIPMAP_NONE,
            Allocation.USAGE_SCRIPT
        )

        // 创建输出 Allocation
        val outputAllocation = Allocation.createTyped(rs, inputAllocation.type)

        // 创建 LUT 脚本
        val script = ScriptC_lut(rs)

        // 设置 LUT 数据
        val lutType = Type.Builder(rs, Element.F32_3(rs))
            .setX(lutData.size * lutData.size * lutData.size)
        val lutAllocation = Allocation.createTyped(rs, lutType.create())
        lutAllocation.copyFrom(lutData.rgbData)

        script.set_lutSize(lutData.size)
        script.set_lutData(lutAllocation)

        // 执行滤镜
        script.forEach_lutFilter(inputAllocation, outputAllocation)

        // 复制结果
        val resultBitmap = bitmap.copy(bitmap.config, true)
        outputAllocation.copyTo(resultBitmap)

        inputAllocation.destroy()
        outputAllocation.destroy()
        lutAllocation.destroy()

        return resultBitmap
    }

    /**
     * 释放资源
     */
    fun release() {
        renderScript?.destroy()
        renderScript = null
        currentLUT = null
    }

    /**
     * 清除 LUT 滤镜（恢复原图）
     */
    fun clearLUT() {
        currentLUT = null
    }
}
