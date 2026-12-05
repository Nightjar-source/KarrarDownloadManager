package com.karrar.downloadmanager.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.karrar.downloadmanager.R
import com.karrar.downloadmanager.core.model.AppError
import com.karrar.downloadmanager.core.security.EngineErrorTaxonomy
import com.karrar.downloadmanager.core.security.EngineFailureKind

@Composable
fun errorLabel(error: AppError?): String = when (error) {
    null -> stringResource(R.string.error_unknown)
    AppError.Network -> stringResource(R.string.error_network)
    AppError.UnsupportedScheme -> stringResource(R.string.error_unsupported_scheme)
    AppError.InvalidHost -> stringResource(R.string.error_invalid_host)
    AppError.BlockedHost -> stringResource(R.string.error_blocked_host)
    AppError.PlatformUnavailable -> stringResource(R.string.error_platform_unavailable)
    AppError.DirectOnly -> stringResource(R.string.error_direct_only)
    is AppError.Http -> stringResource(R.string.error_http, error.code)
    AppError.Timeout -> stringResource(R.string.error_timeout)
    AppError.FileError -> stringResource(R.string.error_file)
    AppError.LowStorage -> stringResource(R.string.error_low_storage)
    AppError.Duplicate -> stringResource(R.string.error_duplicate)
    AppError.Oversize -> stringResource(R.string.error_oversize)
    AppError.Interrupted -> stringResource(R.string.state_failed)
    AppError.Unknown -> stringResource(R.string.error_unknown)
    AppError.WifiRequired -> stringResource(R.string.error_wifi_required)
    // Never the raw extractor line: a truncated engine fragment such as "dj0"
    // is what the user saw before. The category title is the primary message.
    is AppError.Engine -> stringResource(engineFailureTitle(EngineErrorTaxonomy.classify(error.reason)))
    is AppError.Message -> error.text
}

/** Short, localised headline for an [EngineFailureKind]. */
fun engineFailureTitle(kind: EngineFailureKind): Int = when (kind) {
    EngineFailureKind.BOT_CHECK -> R.string.engine_error_bot_title
    EngineFailureKind.EXTRACTOR_OUTDATED -> R.string.engine_error_outdated_title
    EngineFailureKind.LOGIN_REQUIRED -> R.string.engine_error_login_title
    EngineFailureKind.UNAVAILABLE -> R.string.engine_error_unavailable_title
    EngineFailureKind.GEO_BLOCKED -> R.string.engine_error_geo_title
    EngineFailureKind.UNSUPPORTED -> R.string.engine_error_unsupported_title
    EngineFailureKind.NETWORK -> R.string.engine_error_network_title
    EngineFailureKind.TIMEOUT -> R.string.engine_error_timeout_title
    EngineFailureKind.STORAGE -> R.string.engine_error_storage_title
    EngineFailureKind.RUNTIME -> R.string.engine_error_runtime_title
    EngineFailureKind.MERGE -> R.string.engine_error_merge_title
    EngineFailureKind.FORBIDDEN -> R.string.engine_error_forbidden_title
    EngineFailureKind.AUDIENCE_RESTRICTED -> R.string.engine_error_audience_title
    EngineFailureKind.UNKNOWN -> R.string.engine_error_unknown_title
}

/** One sentence explaining what the user can do next. */
fun engineFailureHint(kind: EngineFailureKind): Int = when (kind) {
    EngineFailureKind.BOT_CHECK -> R.string.engine_error_bot_hint
    EngineFailureKind.EXTRACTOR_OUTDATED -> R.string.engine_error_outdated_hint
    EngineFailureKind.LOGIN_REQUIRED -> R.string.engine_error_login_hint
    EngineFailureKind.UNAVAILABLE -> R.string.engine_error_unavailable_hint
    EngineFailureKind.GEO_BLOCKED -> R.string.engine_error_geo_hint
    EngineFailureKind.UNSUPPORTED -> R.string.engine_error_unsupported_hint
    EngineFailureKind.NETWORK -> R.string.engine_error_network_hint
    EngineFailureKind.TIMEOUT -> R.string.engine_error_timeout_hint
    EngineFailureKind.STORAGE -> R.string.engine_error_storage_hint
    EngineFailureKind.RUNTIME -> R.string.engine_error_runtime_hint
    EngineFailureKind.MERGE -> R.string.engine_error_merge_hint
    EngineFailureKind.FORBIDDEN -> R.string.engine_error_forbidden_hint
    EngineFailureKind.AUDIENCE_RESTRICTED -> R.string.engine_error_audience_hint
    EngineFailureKind.UNKNOWN -> R.string.engine_error_unknown_hint
}
