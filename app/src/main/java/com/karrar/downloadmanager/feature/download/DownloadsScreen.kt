package com.karrar.downloadmanager.feature.download

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karrar.downloadmanager.R
import com.karrar.downloadmanager.core.designsystem.errorLabel
import com.karrar.downloadmanager.core.designsystem.formatBytes
import com.karrar.downloadmanager.core.designsystem.formatEta
import com.karrar.downloadmanager.core.designsystem.formatSpeed
import com.karrar.downloadmanager.core.model.DownloadItem
import com.karrar.downloadmanager.core.model.DownloadState

@Composable
fun DownloadsScreen(
    viewModel: DownloadsViewModel,
    onRequestNotifications: () -> Unit,
) {
    val items by viewModel.items.collectAsState()
    val active = items.count {
        it.state == DownloadState.DOWNLOADING ||
            it.state == DownloadState.RESOLVING ||
            it.state == DownloadState.QUEUED ||
            it.state == DownloadState.MERGING
    }

    if (items.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            DownloadsHero(activeCount = 0)
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(56.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null)
                        }
                    }
                    Text(
                        text = stringResource(R.string.downloads_empty_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = stringResource(R.string.downloads_empty_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = onRequestNotifications,
                        shape = RoundedCornerShape(50),
                    ) {
                        Icon(
                            Icons.Filled.Notifications,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.permission_notifications), maxLines = 2)
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "hero") { DownloadsHero(active) }
        items(items, key = { it.id }) { item ->
            DownloadRow(item, viewModel)
        }
    }
}

@Composable
private fun DownloadsHero(activeCount: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.downloads_title),
            style = MaterialTheme.typography.displaySmall,
        )
        Text(
            text = stringResource(R.string.downloads_active_count, activeCount),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun DownloadRow(item: DownloadItem, viewModel: DownloadsViewModel) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = scheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = scheme.secondaryContainer,
                    contentColor = scheme.onSecondaryContainer,
                ) {
                    Text(
                        text = stringResource(stateLabel(item.state)),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            val progress = item.progress
            when {
                progress != null -> LinearWavyProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                )
                item.state == DownloadState.DOWNLOADING || item.state == DownloadState.MERGING ->
                    LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            val parts = listOfNotNull(
                formatBytes(item.bytesDownloaded),
                item.totalBytes?.let { formatBytes(it) },
                item.speedBps?.let { formatSpeed(it) },
                item.etaSeconds?.let { stringResource(R.string.remaining, formatEta(it)) },
            )
            Text(
                text = parts.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )

            item.error?.let { problem ->
                Text(
                    text = errorLabel(problem),
                    color = scheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (item.state) {
                    DownloadState.DOWNLOADING, DownloadState.RESOLVING -> {
                        OutlinedButton(
                            onClick = { viewModel.pause(item.id) },
                            shape = RoundedCornerShape(50),
                        ) { Text(stringResource(R.string.pause)) }
                    }
                    DownloadState.PAUSED -> {
                        Button(
                            onClick = { viewModel.resume(item.id) },
                            shape = RoundedCornerShape(50),
                        ) { Text(stringResource(R.string.resume)) }
                    }
                    DownloadState.FAILED -> {
                        Button(
                            onClick = { viewModel.retry(item.id) },
                            shape = RoundedCornerShape(50),
                        ) { Text(stringResource(R.string.retry)) }
                    }
                    else -> Unit
                }
                if (item.state != DownloadState.COMPLETED) {
                    FilledTonalButton(
                        onClick = { viewModel.cancel(item.id) },
                        shape = RoundedCornerShape(50),
                    ) { Text(stringResource(R.string.cancel)) }
                }
                OutlinedButton(
                    onClick = { viewModel.delete(item.id) },
                    shape = RoundedCornerShape(50),
                ) { Text(stringResource(R.string.delete)) }
            }
        }
    }
}

@Composable
private fun stateLabel(state: DownloadState): Int = when (state) {
    DownloadState.QUEUED -> R.string.state_queued
    DownloadState.RESOLVING -> R.string.state_resolving
    DownloadState.DOWNLOADING -> R.string.state_downloading
    DownloadState.MERGING -> R.string.state_merging
    DownloadState.COMPLETED -> R.string.state_completed
    DownloadState.FAILED -> R.string.state_failed
    DownloadState.PAUSED -> R.string.state_paused
    DownloadState.CANCELLED -> R.string.state_cancelled
}
