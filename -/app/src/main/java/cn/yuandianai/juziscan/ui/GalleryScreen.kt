package cn.yuandianai.juziscan.ui

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import cn.yuandianai.juziscan.filter.GalleryFilterEntry
import cn.yuandianai.juziscan.ui.theme.iOSTheme
import kotlinx.coroutines.launch

/**
 * 相册界面 - iOS 风格
 *
 * 布局：
 * - 顶部：返回按钮 + 标题
 * - 中间：网格布局显示照片缩略图（每行 3-4 张）
 * - 底部：照片/相簿两个 Tab 切换
 * - 长按照片显示"应用徕卡滤镜"按钮
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // 照片列表
    var photos by remember { mutableStateOf<List<PhotoItem>>(emptyList()) }
    var selectedTab by remember { mutableStateOf(0) } // 0: 照片, 1: 相簿
    var selectedPhoto by remember { mutableStateOf<PhotoItem?>(null) }
    var showFilterDialog by remember { mutableStateOf(false) }

    // 加载照片
    LaunchedEffect(Unit) {
        photos = loadPhotosFromDevice(context)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "相册",
                        style = iOSTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            // 底部 Tab 切换
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .navigationBarsPadding()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                TabButton(
                    text = "照片",
                    isSelected = selectedTab == 0,
                    onClick = { selectedTab = 0 }
                )
                TabButton(
                    text = "相簿",
                    isSelected = selectedTab == 1,
                    onClick = { selectedTab = 1 }
                )
            }
        }
    ) { paddingValues ->
        if (photos.isEmpty()) {
            // 空状态
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "暂无照片",
                    style = iOSTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            // 照片网格
            LazyVerticalGrid(
                columns = GridCells.Fixed(3), // 每行 3 张
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(4.dp),
                contentPadding = PaddingValues(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(photos) { photo ->
                    PhotoThumbnail(
                        photo = photo,
                        onClick = {
                            selectedPhoto = photo
                            showFilterDialog = true
                        }
                    )
                }
            }
        }

        // 滤镜选择对话框
        if (showFilterDialog && selectedPhoto != null) {
            FilterSelectionDialog(
                onDismiss = {
                    showFilterDialog = false
                    selectedPhoto = null
                },
                onFilterSelected = { lutFileName ->
                    scope.launch {
                        selectedPhoto?.let { photo ->
                            val filteredBitmap = GalleryFilterEntry.applyLeicaFilterToGalleryImage(
                                context = context,
                                imageUri = photo.uri,
                                lutFileName = lutFileName
                            )

                            filteredBitmap?.let { bitmap ->
                                val displayName = "leica_${System.currentTimeMillis()}.jpg"
                                val savedUri = GalleryFilterEntry.saveFilteredBitmap(
                                    context = context,
                                    bitmap = bitmap,
                                    displayName = displayName
                                )

                                savedUri?.let {
                                    // 重新加载照片列表
                                    photos = loadPhotosFromDevice(context)
                                }
                            }
                        }
                        showFilterDialog = false
                        selectedPhoto = null
                    }
                }
            )
        }
    }
}

/**
 * 照片缩略图组件
 */
@Composable
private fun PhotoThumbnail(
    photo: PhotoItem,
    onClick: () -> Unit
) {
    AsyncImage(
        model = photo.uri,
        contentDescription = photo.displayName,
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() },
        contentScale = ContentScale.Crop
    )
}

/**
 * Tab 按钮组件
 */
@Composable
private fun TabButton(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        colors = ButtonDefaults.textButtonColors(
            contentColor = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    ) {
        Text(
            text = text,
            style = if (isSelected) {
                iOSTheme.typography.titleMedium
            } else {
                iOSTheme.typography.bodyLarge
            }
        )
    }
}

/**
 * 滤镜选择对话框
 */
@Composable
private fun FilterSelectionDialog(
    onDismiss: () -> Unit,
    onFilterSelected: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "应用徕卡滤镜",
                style = iOSTheme.typography.titleLarge
            )
        },
        text = {
            Column {
                TextButton(
                    onClick = { onFilterSelected("leica_vivid.cube") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("徕卡鲜艳", style = iOSTheme.typography.bodyLarge)
                }

                TextButton(
                    onClick = { onFilterSelected("leica_natural.cube") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("徕卡自然", style = iOSTheme.typography.bodyLarge)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

/**
 * 照片数据类
 */
data class PhotoItem(
    val uri: Uri,
    val displayName: String,
    val dateAdded: Long
)

/**
 * 从设备加载照片
 */
private fun loadPhotosFromDevice(context: Context): List<PhotoItem> {
    val photos = mutableListOf<PhotoItem>()

    val projection = arrayOf(
        MediaStore.Images.Media._ID,
        MediaStore.Images.Media.DISPLAY_NAME,
        MediaStore.Images.Media.DATE_ADDED
    )

    val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

    context.contentResolver.query(
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
        projection,
        null,
        null,
        sortOrder
    )?.use { cursor ->
        val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
        val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
        val dateColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)

        while (cursor.moveToNext()) {
            val id = cursor.getLong(idColumn)
            val name = cursor.getString(nameColumn)
            val date = cursor.getLong(dateColumn)

            val contentUri = Uri.withAppendedPath(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                id.toString()
            )

            photos.add(PhotoItem(contentUri, name, date))
        }
    }

    return photos
}
