package com.example.downloader.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.downloader.ui.device.DeviceCapability
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect

@OptIn(ExperimentalHazeApi::class)
@Composable
fun GlassSurface(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val useHaze = remember { DeviceCapability.shouldUseHaze(context) }
    val surfaceColor = MaterialTheme.colorScheme.surface
    val g1 = Color(0x2BEEF6F7)
    val g2 = Color(0x11DCE8EB)

    if (useHaze) {
        Box(
            modifier = modifier
                .clip(shape)
                .hazeEffect(state = hazeState) {
                    backgroundColor = surfaceColor.copy(alpha = 0.6f)
                }
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        brush = Brush.linearGradient(listOf(g1, g2))
                    )
            )
            content()
        }
    } else {
        Box(
            modifier = modifier
                .clip(shape)
                .background(surfaceColor.copy(alpha = 0.85f))
                .background(
                    brush = Brush.linearGradient(listOf(g1, g2))
                )
                .border(1.dp, Color(0x29E1EFF1), shape)
        ) {
            content()
        }
    }
}
