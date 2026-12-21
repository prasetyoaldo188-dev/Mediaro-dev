package com.example.downloader.ui.downloads

import android.content.Context
import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.downloader.data.DownloadStatus
import com.example.downloader.data.DownloadTask
import com.example.downloader.download.DownloadActionReceiver
import com.example.downloader.ui.device.DeviceCapability
import com.example.downloader.ui.glass.GlassSurface
import com.example.downloader.ui.theme.glassCard
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import java.io.File

private object DownloadText {
    const val TITLE = "Unduhan"
    const val FILTER_ACTIVE = "Aktif"
    const val FILTER_QUEUED = "Antre"
    const val FILTER_DONE = "Selesai"
    const val FILTER_FAILED = "Gagal"
    const val STATUS_RUNNING = "Berjalan · "
    const val STATUS_PAUSED = "Dijeda · "
    const val STATUS_PENDING = "Antre"
    const val STATUS_DONE = "Selesai"
    const val STATUS_FAILED = "Gagal"
    const val EMPTY_ACTIVE_TITLE = "Tidak ada unduhan aktif"
    const val EMPTY_ACTIVE_SUBTITLE = "Unduhan yang berjalan akan muncul di sini."
    const val EMPTY_QUEUED_TITLE = "Antrean kosong"
    const val EMPTY_QUEUED_SUBTITLE = "Unduhan baru akan masuk ke antrean."
    const val EMPTY_DONE_TITLE = "Belum ada yang selesai"
    const val EMPTY_DONE_SUBTITLE = "Unduhan selesai akan muncul di sini."
    const val EMPTY_FAILED_TITLE = "Tidak ada kegagalan"
    const val EMPTY_FAILED_SUBTITLE = "Unduhan gagal akan muncul di sini."
    const val PAUSE = "Jeda"
    const val RESUME = "Lanjutkan"
    const val RETRY = "Coba lagi"
    const val CANCEL = "Batalkan"
}

enum class FilterType(val label: String, val statuses: Set<String>) {
    ACTIVE(DownloadText.FILTER_ACTIVE, setOf(DownloadStatus.RUNNING, DownloadStatus.PAUSED)),
    QUEUED(DownloadText.FILTER_QUEUED, setOf(DownloadStatus.PENDING)),
    DONE(DownloadText.FILTER_DONE, setOf(DownloadStatus.DONE)),
    FAILED(DownloadText.FILTER_FAILED, setOf(DownloadStatus.FAILED));

    fun matches(status: String): Boolean = status in statuses
}

private val PauseIcon: ImageVector = ImageVector.Builder(
    name = "Pause",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(fill = SolidColor(Color.White)) {
        moveTo(6f, 5f); lineTo(10f, 5f); lineTo(10f, 19f); lineTo(6f, 19f); close()
        moveTo(14f, 5f); lineTo(18f, 5f); lineTo(18f, 19f); lineTo(14f, 19f); close()
    }
}.build()

@Composable
fun DownloadListScreen(
    viewModel: DownloadListViewModel,
    hazeState: HazeState,
    bottomPadding: PaddingValues = PaddingValues(96.dp)
) {
    val tasks by viewModel.tasks.collectAsState()
    var filter by remember { mutableStateOf(FilterType.ACTIVE) }

    val filtered = tasks.filter { filter.matches(it.status) }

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
        ) {
            Spacer(modifier = Modifier.height(72.dp))

            FilterChipsRow(
                tasks = tasks,
                selected = filter,
                onSelect = { filter = it }
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                EmptyState(
                    filter = filter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(bottom = bottomPadding.calculateBottomPadding())
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 4.dp,
                        bottom = bottomPadding.calculateBottomPadding() + 8.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(items = filtered, key = { it.id }) { task ->
                        DownloadRow(task = task)
                    }
                }
            }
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
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = DownloadText.TITLE,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun FilterChipsRow(
    tasks: List<DownloadTask>,
    selected: FilterType,
    onSelect: (FilterType) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(items = FilterType.entries, key = { it.name }) { type ->
            FilterChip(
                label = type.label,
                count = tasks.count { type.matches(it.status) },
                selected = selected == type,
                onClick = { onSelect(type) }
            )
        }
    }
}

@Composable
private fun FilterChip(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(99.dp)
    val context = LocalContext.current
    val motionScale = remember { DeviceCapability.motionScale(context) }
    val animDuration = (200 * motionScale).toInt()
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.055f),
        animationSpec = tween(durationMillis = animDuration),
        label = "filterChipBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
        else MaterialTheme.colorScheme.outline,
        animationSpec = tween(durationMillis = animDuration),
        label = "filterChipBorder"
    )
    Row(
        modifier = Modifier
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(
                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = count.toString(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyState(filter: FilterType, modifier: Modifier = Modifier) {
    val (title, subtitle) = when (filter) {
        FilterType.ACTIVE -> DownloadText.EMPTY_ACTIVE_TITLE to DownloadText.EMPTY_ACTIVE_SUBTITLE
        FilterType.QUEUED -> DownloadText.EMPTY_QUEUED_TITLE to DownloadText.EMPTY_QUEUED_SUBTITLE
        FilterType.DONE -> DownloadText.EMPTY_DONE_TITLE to DownloadText.EMPTY_DONE_SUBTITLE
        FilterType.FAILED -> DownloadText.EMPTY_FAILED_TITLE to DownloadText.EMPTY_FAILED_SUBTITLE
    }
    Column(
        modifier = modifier.padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.List,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(40.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DownloadRow(task: DownloadTask) {
    val context = LocalContext.current
    val fileName = File(task.filePath).name
    val progress = if (task.totalBytes > 0) {
        (task.bytesDownloaded.toFloat() / task.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(shape = RoundedCornerShape(17.dp))
            .padding(horizontal = 11.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProgressRing(status = task.status, progress = progress)
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = fileName,
                fontSize = 13.5.sp,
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
            if (task.status == DownloadStatus.RUNNING || task.status == DownloadStatus.PAUSED) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(MaterialTheme.colorScheme.outline)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(5.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.secondary
                                    )
                                )
                            )
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(4.dp))
        RowAction(task = task, onAction = { action -> sendAction(context, action, task.id) })
    }
}

@Composable
private fun RowAction(task: DownloadTask, onAction: (String) -> Unit) {
    when (task.status) {
        DownloadStatus.RUNNING -> ActionButton(
            icon = PauseIcon,
            description = DownloadText.PAUSE,
            onClick = { onAction(DownloadActionReceiver.ACTION_PAUSE) }
        )
        DownloadStatus.PAUSED -> ActionButton(
            icon = Icons.Default.PlayArrow,
            description = DownloadText.RESUME,
            onClick = { onAction(DownloadActionReceiver.ACTION_RESUME) }
        )
        DownloadStatus.FAILED -> ActionButton(
            icon = Icons.Default.PlayArrow,
            description = DownloadText.RETRY,
            onClick = { onAction(DownloadActionReceiver.ACTION_RESUME) }
        )
        DownloadStatus.PENDING -> ActionButton(
            icon = Icons.Default.Close,
            description = DownloadText.CANCEL,
            onClick = { onAction(DownloadActionReceiver.ACTION_CANCEL) }
        )
        else -> Unit
    }
}

@Composable
private fun ActionButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick, modifier = Modifier.size(36.dp)) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ProgressRing(status: String, progress: Float) {
    val track = MaterialTheme.colorScheme.outline
    val color = when (status) {
        DownloadStatus.DONE -> MaterialTheme.colorScheme.tertiary
        DownloadStatus.FAILED -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }

    Box(modifier = Modifier.size(37.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 3.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            drawArc(
                color = track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            val sweep = if (status == DownloadStatus.DONE) 360f
            else 360f * progress.coerceIn(0f, 1f)
            if (sweep > 0f) {
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }
        when (status) {
            DownloadStatus.DONE -> Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(16.dp)
            )
            DownloadStatus.FAILED -> Icon(
                imageVector = Icons.Default.Close,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(14.dp)
            )
            else -> Unit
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
        DownloadStatus.RUNNING -> DownloadText.STATUS_RUNNING + percent + "%"
        DownloadStatus.PAUSED -> DownloadText.STATUS_PAUSED + percent + "%"
        DownloadStatus.DONE -> DownloadText.STATUS_DONE
        DownloadStatus.FAILED -> DownloadText.STATUS_FAILED
        else -> DownloadText.STATUS_PENDING
    }
}

private fun sendAction(context: Context, action: String, taskId: String) {
    val intent = Intent(context, DownloadActionReceiver::class.java).apply {
        this.action = action
        putExtra(DownloadActionReceiver.EXTRA_TASK_ID, taskId)
    }
    context.sendBroadcast(intent)
}
