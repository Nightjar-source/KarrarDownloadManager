package com.karrar.downloadmanager.feature.home

import androidx.lifecycle.ViewModel
import com.karrar.downloadmanager.R
import com.karrar.downloadmanager.core.download.DownloadManager
import com.karrar.downloadmanager.core.download.EngineControl
import com.karrar.downloadmanager.core.download.LinkAnalyzer
import com.karrar.downloadmanager.core.model.AppError
import com.karrar.downloadmanager.core.model.MediaFormat
import com.karrar.downloadmanager.core.model.MediaInfo
import com.karrar.downloadmanager.core.model.Outcome
import com.karrar.downloadmanager.core.security.EngineErrorText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeViewModel(
    private val analyzer: LinkAnalyzer,
    private val manager: DownloadManager,
    private val scope: CoroutineScope,
    private val engine: EngineControl,
) : ViewModel() {
    private val _input = MutableStateFlow("")
    val input: StateFlow<String> = _input.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _media = MutableStateFlow<MediaInfo?>(null)
    val media: StateFlow<MediaInfo?> = _media.asStateFlow()

    private val _error = MutableStateFlow<AppError?>(null)
    val error: StateFlow<AppError?> = _error.asStateFlow()

    /** Resource id of the transient confirmation, null when nothing to show. */
    private val _notice = MutableStateFlow<Int?>(null)
    val notice: StateFlow<Int?> = _notice.asStateFlow()

    private val _engineUpdating = MutableStateFlow(false)
    val engineUpdating: StateFlow<Boolean> = _engineUpdating.asStateFlow()

    private val _engineVersion = MutableStateFlow<String?>(null)
    val engineVersion: StateFlow<String?> = _engineVersion.asStateFlow()

    init {
        scope.launch {
            _engineVersion.value = runCatching { engine.versionName() }.getOrNull()
        }
    }

    fun onInput(value: String) {
        _input.value = value
        _error.value = null
        _media.value = null
    }

    fun clearInput() {
        _input.value = ""
        _error.value = null
        _media.value = null
    }

    fun analyze() {
        val value = _input.value.trim()
        if (value.isEmpty()) {
            _error.value = AppError.InvalidHost
            return
        }
        scope.launch {
            _loading.value = true
            _error.value = null
            _media.value = null
            try {
                when (val result = analyzer.analyze(value)) {
                    is Outcome.Success -> _media.value = result.value
                    is Outcome.Failure -> _error.value = result.error
                }
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                _error.value = AppError.Engine(EngineErrorText.sanitize(t, "link analysis failed"))
            } finally {
                _loading.value = false
            }
        }
    }

    fun download(format: MediaFormat) {
        val info = _media.value ?: return
        scope.launch {
            try {
                when (val result = manager.enqueue(info, format)) {
                    is Outcome.Success -> {
                        _notice.value = R.string.downloaded_added
                        _media.value = null
                        _input.value = ""
                    }
                    is Outcome.Failure -> _error.value = result.error
                }
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                _error.value = AppError.Engine(
                    EngineErrorText.sanitize(t, "could not queue the download")
                )
            }
        }
    }

    /**
     * Explicit, user-triggered update of the official extractor. Used by the
     * classified error card: stale extractors are the most common cause of
     * opaque engine failures.
     */
    fun updateEngine() {
        if (_engineUpdating.value) return
        scope.launch {
            _engineUpdating.value = true
            try {
                when (val result = engine.update()) {
                    is Outcome.Success -> {
                        _notice.value = R.string.engine_update_done
                        _error.value = null
                        _engineVersion.value = runCatching { engine.versionName() }.getOrNull()
                        if (_input.value.isNotBlank()) analyze()
                    }
                    is Outcome.Failure -> _error.value = result.error
                }
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                _error.value = AppError.Engine(EngineErrorText.sanitize(t, "engine update failed"))
            } finally {
                _engineUpdating.value = false
            }
        }
    }

    fun dismissError() {
        _error.value = null
    }

    fun consumeNotice() {
        _notice.value = null
    }
}
