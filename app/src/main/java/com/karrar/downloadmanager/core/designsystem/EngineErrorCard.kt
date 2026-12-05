package com.karrar.downloadmanager.core.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.karrar.downloadmanager.R
import com.karrar.downloadmanager.core.security.EngineErrorTaxonomy
import com.karrar.downloadmanager.core.security.EngineFailureKind

/**
 * The single surface that explains a failed extraction.
 *
 * The headline and the hint are localised categories; the raw extractor line
 * is only available behind an explicit "technical details" toggle. That is the
 * fix for the old behaviour where a truncated engine fragment (for example
 * `dj0`) was rendered as if it were the error message.
 */
@Composable
fun EngineErrorCard(
    reason: String,
    updating: Boolean,
    onUpdateEngine: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val kind = remember(reason) { EngineErrorTaxonomy.classify(reason) }
    var showDetails by remember(reason) { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val unknownDetail = stringResource(R.string.error_unknown)
    val clipboard = LocalClipboardManager.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = scheme.errorContainer,
        contentColor = scheme.onErrorContainer,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(engineFailureTitle(kind)),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(engineFailureHint(kind)),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.error_dismiss))
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (EngineErrorTaxonomy.suggestsUpdate(kind)) {
                    Button(
                        onClick = onUpdateEngine,
                        enabled = !updating,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = scheme.error,
                            contentColor = scheme.onError,
                        ),
                    ) {
                        Icon(
                            Icons.Filled.SystemUpdate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(
                                if (updating) R.string.engine_updating else R.string.error_update_engine
                            ),
                            maxLines = 1,
                        )
                    }
                }
                OutlinedButton(onClick = onRetry, shape = RoundedCornerShape(50)) {
                    Icon(
                        Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.error_retry_action), maxLines = 1)
                }
                TextButton(
                    onClick = { showDetails = !showDetails },
                    colors = ButtonDefaults.textButtonColors(contentColor = scheme.onErrorContainer),
                ) {
                    Text(
                        stringResource(
                            if (showDetails) R.string.error_hide_details
                            else R.string.error_technical_details
                        ),
                        maxLines = 1,
                    )
                }
                TextButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(reason.ifBlank { unknownDetail }))
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = scheme.onErrorContainer),
                ) {
                    Icon(
                        Icons.Filled.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.copy_details), maxLines = 1)
                }
            }

            AnimatedVisibility(visible = showDetails) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = scheme.surface,
                    contentColor = scheme.onSurfaceVariant,
                ) {
                    Text(
                        text = reason.ifBlank { unknownDetail },
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                    )
                }
            }
        }
    }
}

/** Fallback card for non-engine problems (host, network, storage…). */
@Composable
fun ProblemCard(
    error: com.karrar.downloadmanager.core.model.AppError,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = scheme.errorContainer,
        contentColor = scheme.onErrorContainer,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.ErrorOutline, contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = errorLabel(error),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.error_dismiss))
                }
            }
            OutlinedButton(onClick = onRetry, shape = RoundedCornerShape(50)) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.error_retry_action))
            }
        }
    }
}

/** True when a failure should be rendered with the detailed engine card. */
fun isEngineFailure(kind: EngineFailureKind): Boolean = kind != EngineFailureKind.UNKNOWN
