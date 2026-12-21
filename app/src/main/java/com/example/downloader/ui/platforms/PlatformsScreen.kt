package com.example.downloader.ui.platforms

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.downloader.domain.Platform
import com.example.downloader.ui.glass.GlassSurface
import com.example.downloader.ui.theme.glassCard
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

private object PlatformsText {
    const val HEADER = "Semua platform"
    const val EYEBROW = "MEDIARO PLATFORM LIBRARY"
    const val HEADLINE = "Temukan platform"
    const val SUBTITLE = "Pilih platform untuk melihat status dukungannya."
    const val AVAILABLE = "Aktif"
    const val SOON = "Segera"
}

private data class PlatformMeta(
    val platform: Platform,
    val label: String,
    val badge: String,
    val color: Color
)

private val PLATFORM_META = listOf(
    PlatformMeta(Platform.TIKTOK, "TikTok", "TT", Color(0xFFE6A06D)),
    PlatformMeta(Platform.INSTAGRAM, "Instagram", "IG", Color(0xFFC48DA8)),
    PlatformMeta(Platform.YOUTUBE, "YouTube", "YT", Color(0xFFD48B8B)),
    PlatformMeta(Platform.FACEBOOK, "Facebook", "FB", Color(0xFF88A9D0)),
    PlatformMeta(Platform.TWITTER, "X / Twitter", "X", Color(0xFFA3ADB9)),
    PlatformMeta(Platform.PINTEREST, "Pinterest", "PT", Color(0xFFC9848E)),
    PlatformMeta(Platform.REDDIT, "Reddit", "RD", Color(0xFFD28E73)),
    PlatformMeta(Platform.SOUNDCLOUD, "SoundCloud", "SC", Color(0xFFD6A477)),
    PlatformMeta(Platform.SPOTIFY, "Spotify", "SP", Color(0xFF83B59A))
)

private val ACTIVE_PLATFORMS = setOf(Platform.REDDIT)

@Composable
fun PlatformsScreen(
    onBack: () -> Unit,
    onPlatformSelected: (Platform) -> Unit,
    hazeState: HazeState,
    bottomPadding: PaddingValues = PaddingValues(96.dp)
) {
    val context = LocalContext.current

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF20252A), Color(0xFF191C20), Color(0xFF15181B))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(68.dp))

            Column(modifier = Modifier.padding(horizontal = 14.dp)) {
                Text(
                    text = PlatformsText.EYEBROW,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.2.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = PlatformsText.HEADLINE,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = PlatformsText.SUBTITLE,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            Column(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PLATFORM_META.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { meta ->
                            val active = meta.platform in ACTIVE_PLATFORMS
                            PlatformCard(
                                meta = meta,
                                active = active,
                                onClick = {
                                    if (active) {
                                        onPlatformSelected(meta.platform)
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "Platform ini segera hadir",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(bottomPadding.calculateBottomPadding()))
        }

        GlassSurface(
            hazeState = hazeState,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = PlatformsText.HEADER,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun PlatformCard(
    meta: PlatformMeta,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(17.dp)
    Column(
        modifier = modifier
            .heightIn(min = 116.dp)
            .glassCard(
                shape = shape,
                borderColor = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.outline
            )
            .clickable(onClick = onClick)
            .padding(11.dp)
    ) {
        PlatformBadge(meta = meta)
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = meta.label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(
                        if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = if (active) PlatformsText.AVAILABLE else PlatformsText.SOON,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (active) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PlatformBadge(meta: PlatformMeta) {
    Box(
        modifier = Modifier
            .size(39.dp)
            .clip(CircleShape)
            .background(meta.color.copy(alpha = 0.14f))
            .border(1.dp, meta.color.copy(alpha = 0.25f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = meta.badge,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = meta.color
        )
    }
}
