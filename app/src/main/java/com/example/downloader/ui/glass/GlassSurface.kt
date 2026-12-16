package com.example.downloader.ui.glass

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect

/**
 * Glass surface dengan fallback solid untuk perangkat low-end dan API < 31.
 */
@Composable
fun GlassSurface(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val canBlur = remember { canUseHaze(context) }

    if (canBlur) {
        Box(modifier = modifier.hazeEffect(state = hazeState)) {
            content()
        }
    } else {
        Surface(
            modifier = modifier,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
        ) {
            content()
        }
    }
}

private fun canUseHaze(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    return am?.isLowRamDevice == false
}
