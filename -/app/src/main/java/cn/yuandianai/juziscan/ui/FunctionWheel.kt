package cn.yuandianai.juziscan.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import cn.yuandianai.juziscan.ui.theme.iOSTheme

/**
 * 底部功能转盘 - iOS 风格
 *
 * 功能：
 * - 底部弹出式圆形功能转盘
 * - 包含"扫描模式"、"滤镜"、"闪光灯"、"定时"等选项
 * - 毛玻璃效果（使用 Compose blur 修饰符）
 */
@Composable
fun FunctionWheel(
    isVisible: Boolean,
    onDismiss: () -> Unit,
    onFunctionSelected: (FunctionType) -> Unit
) {
    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { it })
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f))
                .clickable { onDismiss() }
        ) {
            // 底部转盘容器
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 32.dp)
            ) {
                // 毛玻璃背景
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.15f),
                                    Color.White.copy(alpha = 0.05f)
                                )
                            )
                        )
                        .blur(radius = 20.dp)
                )

                // 功能按钮网格
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "功能菜单",
                        color = Color.White,
                        style = iOSTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        FunctionButton(
                            icon = Icons.Default.DocumentScanner,
                            label = "扫描模式",
                            onClick = {
                                onFunctionSelected(FunctionType.SCAN_MODE)
                                onDismiss()
                            }
                        )

                        FunctionButton(
                            icon = Icons.Default.Filter,
                            label = "滤镜",
                            onClick = {
                                onFunctionSelected(FunctionType.FILTER)
                                onDismiss()
                            }
                        )

                        FunctionButton(
                            icon = Icons.Default.FlashOn,
                            label = "闪光灯",
                            onClick = {
                                onFunctionSelected(FunctionType.FLASH)
                                onDismiss()
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        FunctionButton(
                            icon = Icons.Default.Timer,
                            label = "定时",
                            onClick = {
                                onFunctionSelected(FunctionType.TIMER)
                                onDismiss()
                            }
                        )

                        FunctionButton(
                            icon = Icons.Default.GridOn,
                            label = "网格",
                            onClick = {
                                onFunctionSelected(FunctionType.GRID)
                                onDismiss()
                            }
                        )

                        FunctionButton(
                            icon = Icons.Default.Settings,
                            label = "设置",
                            onClick = {
                                onFunctionSelected(FunctionType.SETTINGS)
                                onDismiss()
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * 功能按钮组件
 */
@Composable
private fun FunctionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.2f))
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = label,
            color = Color.White,
            style = iOSTheme.typography.bodySmall
        )
    }
}

/**
 * 功能类型枚举
 */
enum class FunctionType {
    SCAN_MODE,      // 扫描模式
    FILTER,         // 滤镜
    FLASH,          // 闪光灯
    TIMER,          // 定时拍摄
    GRID,           // 网格线
    SETTINGS        // 设置
}
