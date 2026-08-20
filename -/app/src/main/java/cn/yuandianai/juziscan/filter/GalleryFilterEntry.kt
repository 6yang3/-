package cn.yuandianai.juziscan.filter

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 相册后期处理入口
 *
 * 提供"应用徕卡滤镜"按钮的逻辑：
 * 1. 从相册选择图片（Uri）
 * 2. 加载为 Bitmap
 * 3. 应用 LUT 滤镜
 * 4. 保存处理后的图片
 *
 * 使用方式：
 * 在 GalleryScreen.kt 中调用 applyLeicaFilterToGalleryImage()
 */
object GalleryFilterEntry {

    private const val TAG = "GalleryFilterEntry"

    /**
     * 对相册图片应用徕卡滤镜
     *
     * @param context Android Context
     * @param imageUri 选中图片的 Uri
     * @param lutFileName LUT 文件名（"leica_vivid.cube" 或 "leica_natural.cube"）
     * @return 处理后的 Bitmap，失败返回 null
     */
    suspend fun applyLeicaFilterToGalleryImage(
        context: Context,
        imageUri: Uri,
        lutFileName: String
    ): Bitmap? {
        return withContext(Dispatchers.IO) {
            try {
                // 第一步：从 Uri 加载 Bitmap
                val originalBitmap = loadBitmapFromUri(context, imageUri)
                    ?: throw IllegalStateException("无法加载图片")

                // 第二步：应用 LUT 滤镜
                val filteredBitmap = ColorProcessor.applyLUT(
                    context,
                    originalBitmap,
                    lutFileName
                )

                Log.d(TAG, "滤镜应用成功: $lutFileName")
                filteredBitmap
            } catch (e: Exception) {
                Log.e(TAG, "应用滤镜失败: ${e.message}")
                null
            }
        }
    }

    /**
     * 从 Uri 加载 Bitmap
     */
    private fun loadBitmapFromUri(context: Context, uri: Uri): Bitmap? {
        return try {
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        } catch (e: Exception) {
            Log.e(TAG, "加载 Bitmap 失败: ${e.message}")
            null
        }
    }

    /**
     * 保存处理后的图片到相册
     *
     * @param context Android Context
     * @param bitmap 处理后的 Bitmap
     * @param displayName 文件名（如 "leica_filtered_1234567890.jpg"）
     * @return 保存后的 Uri，失败返回 null
     */
    suspend fun saveFilteredBitmap(
        context: Context,
        bitmap: Bitmap,
        displayName: String
    ): Uri? {
        return withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                val contentValues = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, displayName)
                    put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(
                        android.provider.MediaStore.Images.Media.RELATIVE_PATH,
                        "Pictures/JuZiScan"
                    )
                }

                val uri = resolver.insert(
                    android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    contentValues
                ) ?: return@withContext null

                resolver.openOutputStream(uri)?.use { outputStream ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 95, outputStream)
                }

                Log.d(TAG, "图片已保存: $displayName")
                uri
            } catch (e: Exception) {
                Log.e(TAG, "保存图片失败: ${e.message}")
                null
            }
        }
    }
}
