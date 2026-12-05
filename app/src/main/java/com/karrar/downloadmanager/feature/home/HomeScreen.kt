package com.karrar.downloadmanager.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karrar.downloadmanager.BuildConfig
import com.karrar.downloadmanager.R
import com.karrar.downloadmanager.core.designsystem.EngineErrorCard
import com.karrar.downloadmanager.core.designsystem.ProblemCard
import com.karrar.downloadmanager.core.designsystem.formatBytes
import com.karrar.downloadmanager.core.designsystem.formatDuration
import com.karrar.downloadmanager.core.model.AppError
import com.karrar.downloadmanager.core.model.MediaFormat
import com.karrar.downloadmanager.core.model.MediaInfo
import com.karrar.downloadmanager.core.model.SupportStatus
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onShowPlatforms: () -> Unit,
    onOpenBrowser: () -> Unit = {},
) {
    val input by viewModel.input.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val media by viewModel.media.collectAsState()
    val error by viewModel.error.collectAsState()
    val notice by viewModel.notice.collectAsState()
    val engineUpdating by viewModel.engineUpdating.collectAsState()
    val engineVersion by viewModel.engineVersion.collectAsState()
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(notice) {
        if (notice != null) {
            delay(4_000)
            viewModel.consumeNotice()
        }
    }

    val sortedFormats = remember(media) {
        media?.formats.orEmpty().sortedWith(
            compareByDescending<MediaFormat> { it.height ?: 0 }
                .thenByDescending { it.contentLength ?: 0L }
        )
    }
    val visibleFormats = sortedFormats.take(12)
    val hiddenCount = sortedFormats.size - visibleFormats.size

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "hero") { HomeHero(engineVersion) }

        item(key = "composer") {
            LinkComposer(
                input = input,
                loading = loading,
                onInput = viewModel::onInput,
                onPaste = { viewModel.onInput(clipboard.getText()?.text.orEmpty()) },
                onClear = viewModel::clearInput,
                onAnalyze = viewModel::analyze,
            )
        }

        notice?.let { resource ->
            item(key = "notice") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                        Text(stringResource(resource), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        error?.let { problem ->
            item(key = "error") {
                if (problem is AppError.Engine) {
                    EngineErrorCard(
                        reason = problem.reason,
                        updating = engineUpdating,
                        onUpdateEngine = viewModel::updateEngine,
                        onRetry = viewModel::analyze,
                        onDismiss = viewModel::dismissError,
                    )
                } else {
                    ProblemCard(
                        error = problem,
                        onRetry = viewModel::analyze,
                        onDismiss = viewModel::dismissError,
                    )
                }
            }
        }

        media?.let { info ->
            item(key = "media") { MediaSummary(info) }
            item(key = "formats-header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.choose_quality),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = stringResource(R.string.home_formats_count, sortedFormats.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            items(visibleFormats, key = { it.id }) { format ->
                FormatRow(format = format, onDownload = { viewModel.download(format) })
            }
            if (hiddenCount > 0) {
                item(key = "more-formats") {
                    Text(
                        text = stringResource(R.string.home_more_formats, hiddenCount),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item(key = "footer") { SupportFooter(onShowPlatforms, onOpenBrowser) }
    }
}

@Composable
private fun HomeHero(engineVersion: String?) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(scheme.primary, scheme.tertiary)))
                .padding(24.dp),
        ) {
            Canvas(Modifier.matchParentSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.10f),
                    radius = size.minDimension * 0.55f,
                    center = Offset(size.width * 0.96f, size.height * 0.06f),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.07f),
                    radius = size.minDimension * 0.38f,
                    center = Offset(size.width * 0.06f, size.height * 0.98f),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroChip(stringResource(R.string.home_badge_engine))
                    HeroChip(
                        engineVersion?.let { "yt-dlp $it" }
                            ?: stringResource(R.string.home_badge_direct)
                    )
                }
                Text(
                    text = stringResource(R.string.home_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = scheme.onPrimary,
                )
                Text(
                    text = stringResource(R.string.home_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onPrimary.copy(alpha = 0.9f),
                )
                Text(
                    text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onPrimary.copy(alpha = 0.75f),
                )
            }
        }
    }
}

@Composable
private fun HeroChip(text: String) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(50),
        color = scheme.onPrimary.copy(alpha = 0.16f),
        contentColor = scheme.onPrimary,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun LinkComposer(
    input: String,
    loading: Boolean,
    onInput: (String) -> Unit,
    onPaste: () -> Unit,
    onClear: () -> Unit,
    onAnalyze: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = scheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextField(
                value = input,
                onValueChange = onInput,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                label = { Text(stringResource(R.string.home_input_label)) },
                placeholder = { Text(stringResource(R.string.home_input_hint)) },
                leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                trailingIcon = {
                    if (input.isNotEmpty()) {
                        IconButton(onClick = onClear) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.home_clear))
                        }
                    }
                },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = scheme.surfaceContainerHighest,
                    unfocusedContainerColor = scheme.surfaceContainerHighest,
                    disabledContainerColor = scheme.surfaceContainerHighest,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                ),
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(onClick = onPaste, shape = RoundedCornerShape(50)) {
                    Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.home_paste))
                }
                OutlinedButton(
                    onClick = onClear,
                    enabled = input.isNotEmpty(),
                    shape = RoundedCornerShape(50),
                ) {
                    Text(stringResource(R.string.home_clear))
                }
            }

            Button(
                onClick = onAnalyze,
                enabled = !loading && input.isNotBlank(),
                shape = RoundedCornerShape(28.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (loading) {
                    LoadingIndicator(
                        modifier = Modifier.size(24.dp),
                        color = scheme.onPrimary,
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.inspecting), style = MaterialTheme.typography.titleMedium)
                } else {
                    Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.home_inspect), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun MediaSummary(info: MediaInfo) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = scheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Brush.linearGradient(listOf(scheme.secondaryContainer, scheme.tertiaryContainer))),
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.align(Alignment.Center).size(64.dp),
                    tint = scheme.onSecondaryContainer.copy(alpha = 0.55f),
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.55f),
                    contentColor = Color.White,
                    modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                ) {
                    Text(
                        text = stringResource(statusLabel(info.status)),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                info.durationMs?.takeIf { it > 0 }?.let { duration ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.55f),
                        contentColor = Color.White,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
                    ) {
                        Text(
                            text = formatDuration(duration / 1000L),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = info.title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(info.uploader, info.extractor).distinct().joinToString(" · ")
                        .ifBlank { info.platformId },
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
                info.limitation?.let { limitation ->
                    Text(
                        text = limitation,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun FormatRow(format: MediaFormat, onDownload: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = scheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = if (format.audioOnly) scheme.tertiaryContainer else scheme.primaryContainer,
                contentColor = if (format.audioOnly) scheme.onTertiaryContainer else scheme.onPrimaryContainer,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (format.audioOnly) Icons.Filled.MusicNote else Icons.Filled.Movie,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = format.label,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = format.contentLength?.let { formatBytes(it) }
                        ?: stringResource(R.string.unknown_size),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            FilledTonalButton(
                onClick = onDownload,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.download), maxLines = 1)
            }
        }
    }
}

@Composable
private fun SupportFooter(onShowPlatforms: () -> Unit, onOpenBrowser: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.home_supported_hint),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = stringResource(R.string.home_trust_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onShowPlatforms, shape = RoundedCornerShape(50)) {
                Text(stringResource(R.string.home_quick_engine))
            }
            TextButton(onClick = onOpenBrowser, shape = RoundedCornerShape(50)) {
                Text(stringResource(R.string.open_browser))
            }
        }
    }
}

@Composable
private fun statusLabel(status: SupportStatus): Int = when (status) {
    SupportStatus.VERIFIED -> R.string.status_verified
    SupportStatus.LIMITED -> R.string.status_limited
    SupportStatus.EXPERIMENTAL -> R.string.status_experimental
    SupportStatus.UNAVAILABLE -> R.string.status_unavailable
    SupportStatus.DISABLED -> R.string.status_disabled
}
