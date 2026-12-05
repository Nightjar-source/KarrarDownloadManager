package com.karrar.downloadmanager.feature.settings

import androidx.lifecycle.ViewModel
import com.karrar.downloadmanager.R
import com.karrar.downloadmanager.core.download.EngineControl
import com.karrar.downloadmanager.core.model.AppError
import com.karrar.downloadmanager.core.model.AppSettings
import com.karrar.downloadmanager.core.model.LanguageMode
import com.karrar.downloadmanager.core.model.Outcome
import com.karrar.downloadmanager.core.model.ThemeMode
import com.karrar.downloadmanager.core.security.EngineErrorText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: SettingsRepository,
    private val scope: CoroutineScope,
    private val engine: EngineControl,
) : ViewModel() {
    val settings: StateFlow<AppSettings> = repository.settings.stateIn(
        scope, SharingStarted.WhileSubscribed(5_000), AppSettings()
    )

    private val _engineVersion = MutableStateFlow<String?>(null)
    val engineVersion: StateFlow<String?> = _engineVersion.asStateFlow()

    private val _engineLoading = MutableStateFlow(true)
    val engineLoading: StateFlow<Boolean> = _engineLoading.asStateFlow()

    private val _engineUpdating = MutableStateFlow(false)
    val engineUpdating: StateFlow<Boolean> = _engineUpdating.asStateFlow()

    private val _engineSelfTesting = MutableStateFlow(false)
    val engineSelfTesting: StateFlow<Boolean> = _engineSelfTesting.asStateFlow()

    private val _engineNotice = MutableStateFlow<Int?>(null)
    val engineNotice: StateFlow<Int?> = _engineNotice.asStateFlow()

    private val _engineError = MutableStateFlow<AppError?>(null)
    val engineError: StateFlow<AppError?> = _engineError.asStateFlow()

    /** Last self-test report, or the recorded engine diagnostics. */
    private val _engineReport = MutableStateFlow("")
    val engineReport: StateFlow<String> = _engineReport.asStateFlow()

    init {
        refreshEngine()
    }

    fun setTheme(mode: ThemeMode) = scope.launch { repository.setTheme(mode) }
    fun setLanguage(mode: LanguageMode) = scope.launch { repository.setLanguage(mode) }
    fun setWifiOnly(value: Boolean) = scope.launch { repository.setWifiOnly(value) }

    fun refreshEngine() {
        scope.launch {
            _engineLoading.value = true
            _engineVersion.value = runCatching { engine.versionName() }.getOrNull()
            _engineLoading.value = false
            refreshReport()
        }
    }

    fun updateEngine() {
        if (_engineUpdating.value) return
        scope.launch {
            _engineUpdating.value = true
            _engineError.value = null
            try {
                when (val result = engine.update()) {
                    is Outcome.Success -> {
                        _engineNotice.value = R.string.settings_engine_updated
                        _engineVersion.value = runCatching { engine.versionName() }.getOrNull()
                    }
                    is Outcome.Failure -> _engineError.value = result.error
                }
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                _engineError.value = AppError.Engine(EngineErrorText.sanitize(t, "engine update failed"))
            } finally {
                _engineUpdating.value = false
                refreshReport()
            }
        }
    }

    /**
     * Runs the engine in-process (no internet link needed) and shows the real
     * output, so a failure can be reported precisely instead of as a fragment.
     */
    fun runSelfTest() {
        if (_engineSelfTesting.value) return
        scope.launch {
            _engineSelfTesting.value = true
            _engineError.value = null
            try {
                val report = runCatching { engine.selfTest() }.getOrElse { error ->
                    EngineErrorText.full(error).ifBlank { "self test failed" }
                }
                _engineReport.value = report
                _engineVersion.value = runCatching { engine.versionName() }.getOrNull()
            } finally {
                _engineSelfTesting.value = false
            }
        }
    }

    fun refreshReport() {
        _engineReport.value = runCatching { engine.diagnostics() }.getOrDefault("")
    }

    fun consumeEngineNotice() {
        _engineNotice.value = null
    }
}
