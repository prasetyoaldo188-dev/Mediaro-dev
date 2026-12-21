package com.example.downloader.ui.home

import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.downloader.data.DownloadStatus
import com.example.downloader.data.DownloadTask
import com.example.downloader.domain.Platform
import com.example.downloader.domain.SupportedPlatforms
import com.example.downloader.domain.UrlValidationResult
import com.example.downloader.ui.device.DeviceCapability
import com.example.downloader.ui.glass.GlassSurface
import com.example.downloader.ui.theme.glassCard
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import java.io.File

private object HomeText {
    const val BRAND_LEAD = "Media"
    const val BRAND_TAIL = "Ro"
    const val SETTINGS = "Pengaturan"
    const val PLATFORMS_TITLE = "Pilih platform"
    const val PLATFORMS_SUBTITLE = "Pilih sumber media yang ingin diunduh."
    const val MORE_ACTION = "Lainnya →"
    const val MORE_TITLE = "Lainnya"
    const val MORE_SUBTITLE = "Semua platform →"
    const val STATUS_ACTIVE = "Aktif"
    const val STATUS_SOON = "Segera"
    const val SELECTED_PREFIX = "Platform dipilih: "
    const val CLEAR_SELECTION = "Batalkan pilihan"
    const val LINK_TITLE = "Tempel tautan media"
    const val LINK_SUBTITLE_SELECTED_PREFIX = "Tautan "
    const val LINK_SUBTITLE_SELECTED_SUFFIX = " akan diperiksa."
    const val LINK_SUBTITLE_DEFAULT = "Pilih platform untuk mencoba alur unduhan"
    const val PLACEHOLDER_DEFAULT = "Tempel tautan media"
    const val PLACEHOLDER_SELECTED_PREFIX = "Tempel tautan "
    const val PASTE = "Tempel"
    const val SEARCH = "Cari"
    const val INVALID_PREFIX = "URL tidak valid: "
    const val UNKNOWN_PLATFORM = "Platform tidak dikenali"
    const val DETECTED_SUFFIX = " terdeteksi"
    const val LOADING = "Mencari media…"
    const val ERROR_TITLE = "Error"
    const val SUCCESS_TITLE = "Success"
    const val SUCCESS_SUFFIX = " items"
    const val RECENT_TITLE = "Aktivitas terbaru"
    const val DOWNLOADS = "Unduhan"
    const val EMPTY_RECENT_TITLE = "Belum ada aktivitas"
    const val EMPTY_RECENT_SUBTITLE = "Unduhan pertamamu akan muncul di sini."
    const val STATUS_RUNNING_PREFIX = "Berjalan · "
    const val STATUS_PAUSED_PREFIX = "Dijeda · "
    const val STATUS_DONE = "Selesai"
    const val STATUS_FAILED = "Gagal"
    const val STATUS_PENDING = "Antre"
}

private val ACTIVE_PLATFORMS = setOf(Platform.REDDIT)

private data class PlatformMeta(
    val platform: Platform,
    val label: String,
    val badge: String,
    val color: Color
)

private val PLATFORM_META: Map<Platform, PlatformMeta> = listOf(
    PlatformMeta(Platform.TIKTOK, "TikTok", "TT", Color(0xFFE6A06D)),
    PlatformMeta(Platform.INSTAGRAM, "Instagram", "IG", Color(0xFFC48DA8)),
    PlatformMeta(Platform.FACEBOOK, "Facebook", "FB", Color(0xFF88A9D0)),
    PlatformMeta(Platform.YOUTUBE, "YouTube", "YT", Color(0xFFD48B8B)),
    PlatformMeta(Platform.TWITTER, "X / Twitter", "X", Color(0xFFA3ADB9)),
    PlatformMeta(Platform.PINTEREST, "Pinterest", "Pin", Color(0xFFC9848E)),
    PlatformMeta(Platform.REDDIT, "Reddit", "Rdt", Color(0xFFD28E73)),
    PlatformMeta(Platform.SOUNDCLOUD, "SoundCloud", "SC", Color(0xFFD6A477)),
    PlatformMeta(Platform.SPOTIFY, "Spotify", "Sp", Color(0xFF83B59A))
).associateBy { it.platform }

private val FEATURED_PLATFORMS = listOf(
    Platform.REDDIT,
    Platform.TIKTOK,
    Platform.INSTAGRAM,
    Platform.YOUTUBE
)

private fun metaOf(platform: Platform?): PlatformMeta =
    platform?.let { PLATFORM_META[it] }
        ?: PlatformMeta(Platform.UNKNOWN, HomeText.UNKNOWN_PLATFORM, "?", Color(0xFF929CA6))

private fun effectivePlatformFor(selected: Platform?, detected: Platform?): Platform? = when {
    selected != null && detected != null &&
        detected != Platform.UNKNOWN && detected != selected -> null
    selected != null -> selected
    detected != null && detected != Platform.UNKNOWN -> detected
    else -> null
}

private fun isPlatformConflict(selected: Platform?, detected: Platform?): Boolean =
    selected != null && detected != null &&
        detected != Platform.UNKNOWN && detected != selected

private val LogoDroplet: ImageVector = ImageVector.Builder(
    name = "MediaRoDroplet",
    defaultWidth = 64.dp,
    defaultHeight = 64.dp,
    viewportWidth = 64f,
    viewportHeight = 64f
).apply {
    path(fill = SolidColor(Color(0xFF63D9C7))) {
        moveTo(32f, 5f)
        curveTo(22f, 19f, 14f, 29f, 14f, 41f)
        curveTo(14f, 51f, 22f, 59f, 32f, 59f)
        curveTo(42f, 59f, 50f, 51f, 50f, 41f)
        curveTo(50f, 29f, 42f, 19f, 32f, 5f)
        close()
    }
    path(
        stroke = SolidColor(Color(0xFF183331)),
        strokeLineWidth = 4.2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round
    ) {
        moveTo(32f, 23f)
        lineTo(32f, 45f)
        moveTo(24f, 37f)
        lineTo(32f, 45f)
        lineTo(40f, 37f)
    }
}.build()

private val GridIcon: ImageVector = ImageVector.Builder(
    name = "Grid",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(fill = SolidColor(Color.White)) {
        moveTo(4f, 4f); lineTo(10f, 4f); lineTo(10f, 10f); lineTo(4f, 10f); close()
        moveTo(14f, 4f); lineTo(20f, 4f); lineTo(20f, 10f); lineTo(14f, 10f); close()
        moveTo(4f, 14f); lineTo(10f, 14f); lineTo(10f, 20f); lineTo(4f, 20f); close()
        moveTo(14f, 14f); lineTo(20f, 14f); lineTo(20f, 20f); lineTo(14f, 20f); close()
    }
}.build()

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    hazeState: HazeState,
    onNavigateToPlatforms: () -> Unit,
    onNavigateToDownloads: () -> Unit,
    onNavigateToSettings: () -> Unit,
    bottomPadding: PaddingValues = PaddingValues(96.dp)
) {
    val selectedPlatform by viewModel.selectedPlatform.collectAsState()
    val url by viewModel.url.collectAsState()
    val validation by viewModel.validation.collectAsState()
    val detectedPlatform by viewModel.detectedPlatform.collectAsState()
    val scrapeState by viewModel.scrapeState.collectAsState()
    val recentDownloads by viewModel.recentDownloads.collectAsState()

    val context = LocalContext.current
    val effectivePlatform = effectivePlatformFor(selectedPlatform, detectedPlatform)
    val isConflict = isPlatformConflict(selectedPlatform, detectedPlatform)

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
                .padding(top = 64.dp, bottom = bottomPadding.calculateBottomPadding())
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp)) {
                PlatformSection(
                    selectedPlatform = selectedPlatform,
                    onMorePlatforms = onNavigateToPlatforms,
                    onPlatformSelected = viewModel::onPlatformSelect,
                    onClearPlatform = viewModel::clearPlatform
                )

                Spacer(modifier = Modifier.height(20.dp))

                LinkSection(
                    selectedPlatform = selectedPlatform,
                    url = url,
                    validation = validation,
                    detectedPlatform = detectedPlatform,
                    scrapeState = scrapeState,
                    effectivePlatform = effectivePlatform,
                    isConflict = isConflict,
                    onUrlChange = viewModel::onUrlChange,
                    onPaste = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val clip = clipboard?.primaryClip
                        val text = if (clip != null && clip.itemCount > 0) {
                            clip.getItemAt(0).coerceToText(context)?.toString()
                        } else {
                            null
                        }
                        if (text.isNullOrBlank()) {
                            Toast.makeText(context, "Clipboard kosong", Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.onUrlChange(text.trim())
                        }
                    },
                    onSearch = viewModel::onDownloadClick,
                    onClearPlatform = viewModel::clearPlatform
                )

                Spacer(modifier = Modifier.height(20.dp))

                RecentSection(
                    recentDownloads = recentDownloads,
                    onSeeAll = onNavigateToDownloads
                )

                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        GlassSurface(
            hazeState = hazeState,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
        ) {
            HeaderBar(onSettings = onNavigateToSettings)
        }
    }
}

@Composable
private fun HeaderBar(onSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            imageVector = LogoDroplet,
            contentDescription = null,
            modifier = Modifier.size(29.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = HomeText.BRAND_LEAD,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = HomeText.BRAND_TAIL,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        IconButton(onClick = onSettings) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = HomeText.SETTINGS,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PlatformSection(
    selectedPlatform: Platform?,
    onMorePlatforms: () -> Unit,
    onPlatformSelected: (Platform) -> Unit,
    onClearPlatform: () -> Unit
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = HomeText.PLATFORMS_TITLE,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = HomeText.PLATFORMS_SUBTITLE,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(onClick = onMorePlatforms) {
            Text(
                text = HomeText.MORE_ACTION,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        contentPadding = PaddingValues(horizontal = 1.dp)
    ) {
        items(items = FEATURED_PLATFORMS, key = { it.name }) { platform ->
            PlatformCard(
                meta = metaOf(platform),
                active = platform in ACTIVE_PLATFORMS,
                selected = selectedPlatform == platform,
                onClick = {
                    if (platform in ACTIVE_PLATFORMS) {
                        onPlatformSelected(platform)
                    } else {
                        Toast.makeText(
                            context,
                            "Platform ini segera hadir",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            )
        }
        item(key = "more") {
            MorePlatformCard(onClick = onMorePlatforms)
        }
    }

    if (selectedPlatform != null) {
        Spacer(modifier = Modifier.height(8.dp))
        SelectedPlatformChip(
            label = metaOf(selectedPlatform).label,
            onClear = onClearPlatform
        )
    }
}

@Composable
private fun PlatformCard(
    meta: PlatformMeta,
    active: Boolean,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(19.dp)
    val borderWidth = if (selected) 2.dp else 1.dp
    val context = LocalContext.current
    val motionScale = remember { DeviceCapability.motionScale(context) }
    val animDuration = (250 * motionScale).toInt()
    val targetBorderColor = when {
        selected -> MaterialTheme.colorScheme.primary
        active -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
        else -> MaterialTheme.colorScheme.outline
    }
    val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = tween(durationMillis = animDuration),
        label = "platformBorderColor"
    )

    Box(
        modifier = Modifier
            .width(130.dp)
            .height(130.dp)
            .then(
                if (selected) {
                    Modifier.shadow(
                        elevation = 12.dp,
                        shape = shape,
                        clip = false,
                        ambientColor = MaterialTheme.colorScheme.primary,
                        spotColor = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Modifier
                }
            )
            .glassCard(shape = shape, borderColor = borderColor, borderWidth = borderWidth)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            PlatformBadge(meta = meta, size = 45.dp, badgeSize = 13.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = meta.label,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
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
                    text = if (active) HomeText.STATUS_ACTIVE else HomeText.STATUS_SOON,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (active) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MorePlatformCard(onClick: () -> Unit) {
    val shape = RoundedCornerShape(19.dp)
    Box(
        modifier = Modifier
            .width(130.dp)
            .height(130.dp)
            .glassCard(shape = shape, borderColor = Color.Transparent)
            .dashedBorder(
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                radius = 19.dp
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(45.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.09f))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = GridIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = HomeText.MORE_TITLE,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = HomeText.MORE_SUBTITLE,
                fontSize = 10.5.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun SelectedPlatformChip(label: String, onClear: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(
                shape = shape,
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
            )
            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )
        Spacer(modifier = Modifier.width(9.dp))
        Text(
            text = buildAnnotatedString {
                append(HomeText.SELECTED_PREFIX)
                pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface))
                append(label)
                pop()
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.weight(1f))
        IconButton(onClick = onClear) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = HomeText.CLEAR_SELECTION,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun LinkSection(
    selectedPlatform: Platform?,
    url: String,
    validation: UrlValidationResult?,
    detectedPlatform: Platform?,
    scrapeState: ScrapeState,
    effectivePlatform: Platform?,
    isConflict: Boolean,
    onUrlChange: (String) -> Unit,
    onPaste: () -> Unit,
    onSearch: () -> Unit,
    onClearPlatform: () -> Unit
) {
    val searchEnabled = validation is UrlValidationResult.Valid &&
        scrapeState !is ScrapeState.Loading &&
        effectivePlatform != null &&
        effectivePlatform != Platform.UNKNOWN &&
        effectivePlatform in SupportedPlatforms.SET &&
        !isConflict

    val unsupportedPlatform = validation is UrlValidationResult.Valid &&
        !isConflict &&
        effectivePlatform != null &&
        effectivePlatform != Platform.UNKNOWN &&
        effectivePlatform !in SupportedPlatforms.SET

    Text(
        text = HomeText.LINK_TITLE,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
        text = if (selectedPlatform != null) {
            HomeText.LINK_SUBTITLE_SELECTED_PREFIX + metaOf(selectedPlatform).label +
                HomeText.LINK_SUBTITLE_SELECTED_SUFFIX
        } else {
            HomeText.LINK_SUBTITLE_DEFAULT
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Spacer(modifier = Modifier.height(12.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = url,
            onValueChange = onUrlChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            placeholder = {
                Text(
                    text = if (selectedPlatform != null) {
                        HomeText.PLACEHOLDER_SELECTED_PREFIX + metaOf(selectedPlatform).label
                    } else {
                        HomeText.PLACEHOLDER_DEFAULT
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            isError = validation is UrlValidationResult.Invalid,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Go,
                autoCorrectEnabled = false
            ),
            keyboardActions = KeyboardActions(
                onGo = { if (searchEnabled) onSearch() }
            ),
            textStyle = MaterialTheme.typography.bodySmall,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                unfocusedContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f),
                focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                errorBorderColor = MaterialTheme.colorScheme.error
            )
        )
        OutlinedButton(
            onClick = onPaste,
            modifier = Modifier.height(48.dp),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Text(
                text = HomeText.PASTE,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        GradientButton(
            onClick = onSearch,
            modifier = Modifier.height(48.dp),
            enabled = searchEnabled
        ) {
            Text(
                text = HomeText.SEARCH,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (searchEnabled) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f)
                }
            )
        }
    }

    if (unsupportedPlatform) {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Platform ${metaOf(effectivePlatform).label} belum tersedia. Saat ini hanya Reddit.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    if (url.isNotBlank()) {
        when (validation) {
            is UrlValidationResult.Invalid -> {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = HomeText.INVALID_PREFIX + (validation as UrlValidationResult.Invalid).reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            is UrlValidationResult.Valid -> {
                if (detectedPlatform != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    if (detectedPlatform == Platform.UNKNOWN) {
                        DetectionChip(meta = null, text = HomeText.UNKNOWN_PLATFORM)
                    } else {
                        DetectionChip(
                            meta = metaOf(detectedPlatform),
                            text = metaOf(detectedPlatform).label + HomeText.DETECTED_SUFFIX
                        )
                    }
                    if (isConflict && selectedPlatform != null && detectedPlatform != Platform.UNKNOWN) {
                        Spacer(modifier = Modifier.height(6.dp))
                        ConflictChip(
                            text = "URL ini dari ${metaOf(detectedPlatform).label}, " +
                                "bukan ${metaOf(selectedPlatform).label}. " +
                                "Hapus pilihan atau ganti URL.",
                            onDismiss = onClearPlatform
                        )
                    }
                }
            }
            null -> Unit
        }
    }

    when (val state = scrapeState) {
        is ScrapeState.Loading -> {
            Spacer(modifier = Modifier.height(8.dp))
            DropLoader()
        }
        is ScrapeState.Error -> {
            Spacer(modifier = Modifier.height(10.dp))
            ResultCard(
                title = HomeText.ERROR_TITLE,
                body = state.reason,
                container = MaterialTheme.colorScheme.errorContainer,
                content = MaterialTheme.colorScheme.onErrorContainer
            )
        }
        is ScrapeState.Success -> {
            Spacer(modifier = Modifier.height(10.dp))
            ResultCard(
                title = HomeText.SUCCESS_TITLE,
                body = state.title + " — " + state.itemCount + HomeText.SUCCESS_SUFFIX,
                container = MaterialTheme.colorScheme.primaryContainer,
                content = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        is ScrapeState.Idle -> Unit
    }
}

@Composable
private fun ConflictChip(text: String, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onDismiss) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = HomeText.CLEAR_SELECTION,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun DetectionChip(meta: PlatformMeta?, text: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f))
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline,
                RoundedCornerShape(99.dp)
            )
            .padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (meta != null) {
            PlatformBadge(meta = meta, size = 30.dp, badgeSize = 10.sp)
            Spacer(modifier = Modifier.width(8.dp))
        } else {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "?",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PlatformBadge(meta: PlatformMeta, size: Dp, badgeSize: androidx.compose.ui.unit.TextUnit) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(meta.color.copy(alpha = 0.14f))
            .border(1.dp, meta.color.copy(alpha = 0.25f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = meta.badge,
            fontSize = badgeSize,
            fontWeight = FontWeight.Bold,
            color = meta.color
        )
    }
}

@Composable
private fun DropLoader() {
    val transition = rememberInfiniteTransition(label = "dropLoader")
    val bob by transition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob"
    )
    val ringScale by transition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ringScale"
    )
    val ringAlpha by transition.animateFloat(
        initialValue = 0.8f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ringAlpha"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 120.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(76.dp, 82.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .graphicsLayer {
                        scaleX = ringScale
                        scaleY = ringScale
                        alpha = ringAlpha
                    }
                    .border(
                        2.dp,
                        MaterialTheme.colorScheme.primary,
                        CircleShape
                    )
            )
            Image(
                imageVector = LogoDroplet,
                contentDescription = null,
                modifier = Modifier
                    .size(62.dp)
                    .graphicsLayer { translationY = bob }
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = HomeText.LOADING,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ResultCard(
    title: String,
    body: String,
    container: Color,
    content: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = container)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = content
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = content
            )
        }
    }
}

@Composable
private fun RecentSection(
    recentDownloads: List<DownloadTask>,
    onSeeAll: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = HomeText.RECENT_TITLE,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(99.dp))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(99.dp))
                .clickable(onClick = onSeeAll)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = HomeText.DOWNLOADS,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    Spacer(modifier = Modifier.height(8.dp))

    if (recentDownloads.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.List,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = HomeText.EMPTY_RECENT_TITLE,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = HomeText.EMPTY_RECENT_SUBTITLE,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        recentDownloads.forEach { task ->
            RecentRow(task)
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun RecentRow(task: DownloadTask) {
    val fileName = File(task.filePath).name
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(shape = RoundedCornerShape(17.dp))
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(37.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.List,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = fileName,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = statusText(task),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun statusText(task: DownloadTask): String {
    val percent = if (task.totalBytes > 0) {
        ((task.bytesDownloaded * 100) / task.totalBytes).coerceIn(0, 100)
    } else {
        0
    }
    return when (task.status) {
        DownloadStatus.RUNNING -> HomeText.STATUS_RUNNING_PREFIX + percent + "%"
        DownloadStatus.PAUSED -> HomeText.STATUS_PAUSED_PREFIX + percent + "%"
        DownloadStatus.DONE -> HomeText.STATUS_DONE
        DownloadStatus.FAILED -> HomeText.STATUS_FAILED
        else -> HomeText.STATUS_PENDING
    }
}

@Composable
private fun GradientButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val gradient = Brush.linearGradient(
        colors = listOf(Color(0xFF8BE5D7), Color(0xFF63D9C7), Color(0xFF89BDFA))
    )
    val alpha = if (enabled) 1f else 0.4f
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(15.dp))
            .background(brush = gradient, alpha = alpha)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content
        )
    }
}

private fun Modifier.dashedBorder(color: Color, radius: Dp, width: Dp = 1.dp): Modifier =
    drawBehind {
        val strokeWidth = width.toPx()
        drawRoundRect(
            color = color,
            topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
            size = Size(size.width - strokeWidth, size.height - strokeWidth),
            cornerRadius = CornerRadius(radius.toPx(), radius.toPx()),
            style = Stroke(
                width = strokeWidth,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
            )
        )
    }
