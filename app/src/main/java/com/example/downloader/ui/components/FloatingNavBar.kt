package com.example.downloader.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.downloader.ui.device.DeviceCapability
import com.example.downloader.ui.glass.GlassSurface
import dev.chrisbanes.haze.HazeState

enum class NavTab { Home, Gallery, Downloads, Settings }

private data class NavItemSpec(
    val tab: NavTab,
    val label: String,
    val icon: ImageVector
)

private val NAV_ITEMS = listOf(
    NavItemSpec(NavTab.Home, "Beranda", Icons.Default.Home),
    NavItemSpec(NavTab.Gallery, "Galeri", Icons.Default.Star),
    NavItemSpec(NavTab.Downloads, "Unduhan", Icons.Default.List),
    NavItemSpec(NavTab.Settings, "Pengaturan", Icons.Default.Settings)
)

@Composable
fun FloatingNavBar(
    current: NavTab,
    onSelect: (NavTab) -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier
) {
    GlassSurface(
        hazeState = hazeState,
        shape = RoundedCornerShape(25.dp),
        modifier = modifier
            .widthIn(max = 430.dp)
            .fillMaxWidth()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp)
        ) {
            val tabWidth = maxWidth / NAV_ITEMS.size
            val activeIndex = NAV_ITEMS.indexOfFirst { it.tab == current }.coerceAtLeast(0)
            val context = LocalContext.current
            val motionScale = remember {
                DeviceCapability.motionScale(context)
            }
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * activeIndex.toFloat(),
                animationSpec = tween(
                    durationMillis = (300 * motionScale).toInt(),
                    easing = FastOutSlowInEasing
                ),
                label = "indicatorOffset"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(51.dp)
            ) {
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(tabWidth)
                        .height(51.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.27f),
                            RoundedCornerShape(20.dp)
                        )
                )
                Row(modifier = Modifier.fillMaxSize()) {
                    NAV_ITEMS.forEach { item ->
                        NavItem(
                            item = item,
                            selected = item.tab == current,
                            onClick = { onSelect(item.tab) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavItem(
    item: NavItemSpec,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val motionScale = remember {
        DeviceCapability.motionScale(context)
    }
    val animDuration = (200 * motionScale).toInt()
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = animDuration),
        label = "navContentColor"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = tween(durationMillis = animDuration, easing = FastOutSlowInEasing),
        label = "navIconScale"
    )
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = item.label,
            tint = contentColor,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
        Text(
            text = item.label,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = contentColor,
            maxLines = 1
        )
    }
}
