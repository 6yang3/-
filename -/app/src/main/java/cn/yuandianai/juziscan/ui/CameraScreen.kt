package cn.yuandianai.juziscan.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import cn.yuandianai.juziscan.filter.CameraPreviewFilter
import cn.yuandianai.juziscan.ui.theme.iOSTheme
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * 主相机界面 - iOS 风格
 *
 * 布局：
 * - 全屏相机预览
 * - 底部：左侧相册缩略图 + 中间大圆形快门键 + 右侧前后摄像头切换
 * - 顶部：闪光灯开关
 */
@Composable
fun CameraScreen(
    onNavigateToGallery: () -> Unit,
    onPhotoTaken: (File) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    // 相机状态
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var preview by remember { mutableStateOf<Preview?>(null) }
    var cameraExecutor by remember { mutableStateOf<ExecutorService?>(null) }
    var cameraSelector by remember { mutableStateOf(CameraSelector.DEFAULT_BACK_CAMERA) }

    // 滤镜状态
    var previewFilter by remember { mutableStateOf<CameraPreviewFilter?>(null) }
    var currentLUT by remember { mutableStateOf<String?>(null) }

    // 闪光灯状态
    var flashEnabled by remember { mutableStateOf(false) }

    // 权限请求
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            // 权限已授予，初始化相机
            initCamera(
                context = context,
                lifecycleOwner = lifecycleOwner,
                cameraSelector = cameraSelector,
                onCameraProvider = { cameraProvider = it },
                onImageCapture = { imageCapture = it },
                onPreview = { preview = it },
                onExecutor = { cameraExecutor = it },
                onFilter = { previewFilter = it }
            )
        }
    }

    // 启动时请求权限并初始化
    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            initCamera(
                context = context,
                lifecycleOwner = lifecycleOwner,
                cameraSelector = cameraSelector,
                onCameraProvider = { cameraProvider = it },
                onImageCapture = { imageCapture = it },
                onPreview = { preview = it },
                onExecutor = { cameraExecutor = it },
                onFilter = { previewFilter = it }
            )
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // 释放资源
    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor?.shutdown()
            previewFilter?.release()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // 相机预览
        preview?.let {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        this.controller = it
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // 顶部控制栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 闪光灯开关
            IconButton(
                onClick = {
                    flashEnabled = !flashEnabled
                    // TODO: 更新相机闪光灯模式
                }
            ) {
                Icon(
                    imageVector = if (flashEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                    contentDescription = "闪光灯",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }

            // 滤镜按钮
            TextButton(
                onClick = {
                    // TODO: 显示滤镜选择器
                    scope.launch {
                        currentLUT = "leica_vivid.cube"
                        previewFilter?.setLUT(currentLUT!!)
                    }
                }
            ) {
                Text(
                    text = "滤镜",
                    color = Color.White,
                    style = iOSTheme.typography.bodyLarge
                )
            }
        }

        // 底部控制栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 左侧：相册缩略图
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.DarkGray)
                    .clickable { onNavigateToGallery() },
                contentAlignment = Alignment.Center
            ) {
                // TODO: 显示最近一张照片的缩略图
                Text(
                    text = "相册",
                    color = Color.White,
                    style = iOSTheme.typography.bodySmall
                )
            }

            // 中间：快门按钮
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(4.dp, Color.DarkGray, CircleShape)
                    .clickable {
                        // 拍照
                        imageCapture?.let { capture ->
                            takePhoto(
                                imageCapture = capture,
                                cameraExecutor = cameraExecutor!!,
                                onPhotoTaken = onPhotoTaken
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                // 快门按钮内部白色圆形
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                )
            }

            // 右侧：前后摄像头切换
            IconButton(
                onClick = {
                    cameraSelector = if (cameraSelector == CameraSelector.DEFAULT_BACK_CAMERA) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                    // 重新绑定相机
                    cameraProvider?.let { provider ->
                        initCamera(
                            context = context,
                            lifecycleOwner = lifecycleOwner,
                            cameraSelector = cameraSelector,
                            onCameraProvider = { cameraProvider = it },
                            onImageCapture = { imageCapture = it },
                            onPreview = { preview = it },
                            onExecutor = { cameraExecutor = it },
                            onFilter = { previewFilter = it }
                        )
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.Default.Cameraswitch,
                    contentDescription = "切换摄像头",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}

/**
 * 初始化相机
 */
private fun initCamera(
    context: android.content.Context,
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    cameraSelector: CameraSelector,
    onCameraProvider: (ProcessCameraProvider) -> Unit,
    onImageCapture: (ImageCapture) -> Unit,
    onPreview: (Preview) -> Unit,
    onExecutor: (ExecutorService) -> Unit,
    onFilter: (CameraPreviewFilter) -> Unit
) {
    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

    cameraProviderFuture.addListener({
        val cameraProvider = cameraProviderFuture.get()

        // 创建预览
        val preview = Preview.Builder()
            .build()
            .also {
                it.setSurfaceProvider(null) // 由 PreviewView 处理
            }

        // 创建拍照用例
        val imageCapture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .build()

        // 创建滤镜处理器
        val previewFilter = CameraPreviewFilter(context)

        try {
            // 解绑所有用例
            cameraProvider.unbindAll()

            // 绑定用例到相机
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                cameraSelector,
                preview,
                imageCapture
            )

            onCameraProvider(cameraProvider)
            onImageCapture(imageCapture)
            onPreview(preview)
            onExecutor(Executors.newSingleThreadExecutor())
            onFilter(previewFilter)
        } catch (exc: Exception) {
            Log.e("CameraScreen", "相机初始化失败", exc)
        }
    }, ContextCompat.getMainExecutor(context))
}

/**
 * 拍照
 */
private fun takePhoto(
    imageCapture: ImageCapture,
    cameraExecutor: ExecutorService,
    onPhotoTaken: (File) -> Unit
) {
    val photoFile = File(
        android.os.Environment.getExternalStoragePublicDirectory(
            android.os.Environment.DIRECTORY_PICTURES
        ),
        "JuZiScan_${System.currentTimeMillis()}.jpg"
    )

    val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

    imageCapture.takePicture(
        outputOptions,
        ContextCompat.getMainExecutor(android.os.Looper.getMainLooper().toString().let {
            android.os.Looper.getMainLooper().thread.contextClassLoader?.let {
                android.content.Context::class.java.classLoader
            }
        } as android.content.Context),
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                onPhotoTaken(photoFile)
            }

            override fun onError(exc: ImageCapture.ImageCaptureException) {
                Log.e("CameraScreen", "拍照失败: ${exc.message}")
            }
        }
    )
}
