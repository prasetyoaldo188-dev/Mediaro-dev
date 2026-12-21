package com.example.downloader.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val DarkColors = darkColorScheme(
    primary = Color(0xFF63D9C7),
    onPrimary = Color(0xFF152725),
    primaryContainer = Color(0xFF1C3B36),
    onPrimaryContainer = Color(0xFF8BE5D7),
    secondary = Color(0xFF89BDFA),
    onSecondary = Color(0xFF152432),
    secondaryContainer = Color(0xFF23303F),
    onSecondaryContainer = Color(0xFFB9D7FB),
    tertiary = Color(0xFF78D7B8),
    onTertiary = Color(0xFF10231D),
    background = Color(0xFF191C20),
    onBackground = Color(0xFFF2F4F6),
    surface = Color(0xFF272C32),
    onSurface = Color(0xFFF2F4F6),
    surfaceVariant = Color(0xFF353C43),
    onSurfaceVariant = Color(0xFFB9C0C7),
    error = Color(0xFFD99191),
    onError = Color(0xFF2B1414),
    errorContainer = Color(0xFF3D1F1F),
    onErrorContainer = Color(0xFFEBB7B7),
    outline = Color(0x24E7EFF2),
    outlineVariant = Color(0x24E7EFF2),
    scrim = Color(0xCC000000)
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-1.12).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.44).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp
    )
)

@Composable
fun Modifier.glassCard(
    shape: Shape = RoundedCornerShape(19.dp),
    borderColor: Color = Color(0x29E1EFF1),
    borderWidth: Dp = 1.dp
): Modifier {
    val sf = Color(0xDB272C32)
    val g1 = Color(0x2BEEF6F7)
    val g2 = Color(0x11DCE8EB)
    return this
        .clip(shape)
        .background(sf, shape)
        .background(
            brush = Brush.linearGradient(
                colors = listOf(g1, g2),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            ),
            shape = shape
        )
        .border(borderWidth, borderColor, shape)
}

@Composable
fun UniversalDownloaderTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = AppTypography,
        content = content
    )
}
