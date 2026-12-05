package com.karrar.downloadmanager.feature.settings

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.karrar.downloadmanager.BuildConfig
import com.karrar.downloadmanager.R
import com.karrar.downloadmanager.core.model.LanguageMode
import com.karrar.downloadmanager.core.model.ThemeMode

@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val settings by viewModel.settings.collectAsState()
    val engineVersion by viewModel.engineVersion.collectAsState()
    val engineLoading by viewModel.engineLoading.collectAsState()
    val engineUpdating by viewModel.engineUpdating.collectAsState()
    val engineNotice by viewModel.engineNotice.collectAsState()
    val engineError by viewModel.engineError.collectAsState()
    val context = LocalContext.current
    val abi = remember { Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "hero") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.displaySmall,
                )
                Text(
                    text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        item(key = "appearance") {
            SettingsCard(title = stringResource(R.string.settings_appearance)) {
                Text(
                    text = stringResource(R.string.settings_theme),
                    style = MaterialTheme.typography.titleSmall,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    choiceChip(R.string.theme_system, settings.theme == ThemeMode.SYSTEM) {
                        viewModel.setTheme(ThemeMode.SYSTEM)
                    }
                    choiceChip(R.string.theme_light, settings.theme == ThemeMode.LIGHT) {
                        viewModel.setTheme(ThemeMode.LIGHT)
                    }
                    choiceChip(R.string.theme_dark, settings.theme == ThemeMode.DARK) {
                        viewModel.setTheme(ThemeMode.DARK)
                    }
                }
                Spacer(Modifier.size(4.dp))
                Text(
                    text = stringResource(R.string.settings_language),
                    style = MaterialTheme.typography.titleSmall,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    choiceChip(R.string.language_system, settings.language == LanguageMode.SYSTEM) {
                        viewModel.setLanguage(LanguageMode.SYSTEM)
                    }
                    choiceChip(R.string.language_english, settings.language == LanguageMode.ENGLISH) {
                        viewModel.setLanguage(LanguageMode.ENGLISH)
                    }
                    choiceChip(R.string.language_arabic, settings.language == LanguageMode.ARABIC) {
                        viewModel.setLanguage(LanguageMode.ARABIC)
                    }
                }
            }
        }

        item(key = "behavior") {
            SettingsCard(title = stringResource(R.string.settings_behavior)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(R.string.settings_wifi_only))
                        Text(
                            text = stringResource(R.string.settings_wifi_only_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = settings.wifiOnly, onCheckedChange = viewModel::setWifiOnly)
                }
            }
        }

        item(key = "engine") {
            val engineSelfTesting by viewModel.engineSelfTesting.collectAsState()
            val engineReport by viewModel.engineReport.collectAsState()
            val clipboard = LocalClipboardManager.current
            SettingsCard(title = stringResource(R.string.settings_engine_title)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Build,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = when {
                            engineLoading -> stringResource(R.string.settings_engine_loading)
                            engineVersion != null -> stringResource(
                                R.string.settings_engine_ready,
                                engineVersion.orEmpty(),
                            )
                            else -> stringResource(R.string.settings_engine_missing)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = viewModel::updateEngine,
                        enabled = !engineUpdating,
                        shape = RoundedCornerShape(50),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SystemUpdate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(
                                if (engineUpdating) R.string.engine_updating
                                else R.string.settings_engine_update
                            )
                        )
                    }
                    FilledTonalButton(
                        onClick = viewModel::runSelfTest,
                        enabled = !engineSelfTesting,
                        shape = RoundedCornerShape(50),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Build,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(
                                if (engineSelfTesting) R.string.engine_self_test_running
                                else R.string.engine_self_test
                            )
                        )
                    }
                    if (engineReport.isNotBlank()) {
                        FilledTonalButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(engineReport))
                            },
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(stringResource(R.string.copy_details))
                        }
                    }
                }
                engineNotice?.let { notice ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                engineError?.let { problem ->
                    Text(
                        text = com.karrar.downloadmanager.core.designsystem.errorLabel(problem),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (engineReport.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ) {
                        Text(
                            text = engineReport,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp),
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.engine_diag_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.settings_honesty_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item(key = "build") {
            SettingsCard(title = stringResource(R.string.settings_build_info)) {
                InfoRow(
                    stringResource(
                        R.string.settings_build_version,
                        BuildConfig.VERSION_NAME,
                        BuildConfig.VERSION_CODE,
                    )
                )
                InfoRow(stringResource(R.string.settings_build_git, BuildConfig.GIT_SHA))
                InfoRow(stringResource(R.string.settings_build_type, BuildConfig.BUILD_TYPE))
                InfoRow(stringResource(R.string.settings_build_abi, abi))
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Text(
                    text = stringResource(R.string.settings_privacy),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item(key = "crash") {
            val crash = remember {
                runCatching {
                    java.io.File(
                        context.filesDir,
                        com.karrar.downloadmanager.KarrarDownloadApp.CRASH_FILE,
                    ).takeIf { it.exists() }?.readText()?.take(600)
                }.getOrNull()
            }
            if (!crash.isNullOrBlank()) {
                SettingsCard(title = stringResource(R.string.settings_last_crash)) {
                    Text(
                        text = crash,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.headlineSmall)
            content()
        }
    }
}

@Composable
private fun InfoRow(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun choiceChip(label: Int, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(stringResource(label)) },
        leadingIcon = if (selected) {
            {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
        } else null,
    )
}
