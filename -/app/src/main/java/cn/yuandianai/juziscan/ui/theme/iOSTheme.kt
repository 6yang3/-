package cn.yuandianai.juziscan.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * iOS 风格主题
 *
 * 特点：
 * - 类似 SF Pro 字体配置（使用系统默认 sans-serif）
 * - SF Symbol 风格的线性图标（使用 Material Icons Outlined）
 * - 简洁的配色方案
 */

// 颜色定义
private val iOSBlue = Color(0xFF007AFF)
private val iOSGreen = Color(0xFF34C759)
private val iOSOrange = Color(0xFFFF9500)
private val iOSRed = Color(0xFFFF3B30)
private val iOSGray = Color(0xFF8E8E93)
private val iOSLightGray = Color(0xFFE5E5EA)
private val iOSBackground = Color(0xFFF2F2F7)
private val iOSSurface = Color.White
private val iOSOnSurface = Color(0xFF000000)

// 浅色主题配色
private val iOSLightColorScheme = lightColorScheme(
    primary = iOSBlue,
    onPrimary = Color.White,
    primaryContainer = iOSBlue.copy(alpha = 0.1f),
    onPrimaryContainer = iOSBlue,
    secondary = iOSGreen,
    onSecondary = Color.White,
    secondaryContainer = iOSGreen.copy(alpha = 0.1f),
    onSecondaryContainer = iOSGreen,
    tertiary = iOSOrange,
    onTertiary = Color.White,
    tertiaryContainer = iOSOrange.copy(alpha = 0.1f),
    onTertiaryContainer = iOSOrange,
    error = iOSRed,
    onError = Color.White,
    errorContainer = iOSRed.copy(alpha = 0.1f),
    onErrorContainer = iOSRed,
    background = iOSBackground,
    onBackground = iOSOnSurface,
    surface = iOSSurface,
    onSurface = iOSOnSurface,
    surfaceVariant = iOSLightGray,
    onSurfaceVariant = iOSGray,
    outline = iOSGray
)

// 字体配置（类似 SF Pro）
private val iOSTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 41.sp,
        letterSpacing = 0.37.sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = 0.sp
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp
    )
)

/**
 * iOS 风格主题对象
 *
 * 使用方式：
 * ```kotlin
 * @Composable
 * fun MyApp() {
 *     iOSTheme {
 *         // 你的应用内容
 *     }
 * }
 * ```
 */
object iOSTheme {
    val colorScheme = iOSLightColorScheme
    val typography = iOSTypography
}

/**
 * iOS 主题 Composable
 */
@Composable
fun iOSTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = iOSLightColorScheme,
        typography = iOSTypography,
        content = content
    )
}
