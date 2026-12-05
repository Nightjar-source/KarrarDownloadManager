package com.karrar.downloadmanager.core.security

import java.util.Locale

/**
 * Why an extractor run failed, expressed in terms the UI can localise.
 *
 * The raw engine output is never shown as the primary message: depending on the
 * device it can be a truncated signature fragment (the `dj0` symptom), an ANSI
 * line, or an English wall of text. The taxonomy turns it into a category with
 * a fixed Arabic/English explanation and a concrete next action.
 */
enum class EngineFailureKind {
    /** The site demands an interactive "not a bot" check. Not bypassable by design. */
    BOT_CHECK,

    /** The bundled extractor is older than the site's current player/signature. */
    EXTRACTOR_OUTDATED,

    /** Private, members-only or age-gated content. No account support by design. */
    LOGIN_REQUIRED,

    /** Removed, deleted or never public. */
    UNAVAILABLE,

    /** Blocked for the current country/region. */
    GEO_BLOCKED,

    /** The URL shape is not handled by any bundled extractor. */
    UNSUPPORTED,

    /** DNS/TLS/connection failure. */
    NETWORK,

    /** The site did not answer in time. */
    TIMEOUT,

    /** No space left for the download. */
    STORAGE,

    /** The native Python/FFmpeg runtime could not start on this device/ABI. */
    RUNTIME,

    /** Audio/video post-processing (muxing) failed. */
    MERGE,

    /** The site answered with an explicit refusal (typically HTTP 403). */
    FORBIDDEN,

    /**
     * The content is not public for everyone / not visible to certain
     * audiences. Honestly surfaced; NOT bypassed. No account/cookie/age
     * verification is used by design.
     */
    AUDIENCE_RESTRICTED,

    /** Nothing matched. */
    UNKNOWN,
}

object EngineErrorTaxonomy {

    fun classify(reason: String?): EngineFailureKind {
        val text = reason?.lowercase(Locale.ROOT).orEmpty()
        if (text.isBlank()) return EngineFailureKind.UNKNOWN
        return when {
            // A broken native runtime outranks every extractor message.
            text.hasAny(RUNTIME_MARKERS) -> EngineFailureKind.RUNTIME
            text.hasAny(STORAGE_MARKERS) -> EngineFailureKind.STORAGE
            text.hasAny(BOT_MARKERS) -> EngineFailureKind.BOT_CHECK
            text.hasAny(LOGIN_MARKERS) -> EngineFailureKind.LOGIN_REQUIRED
            text.hasAny(AUDIENCE_MARKERS) -> EngineFailureKind.AUDIENCE_RESTRICTED
            text.hasAny(GEO_MARKERS) -> EngineFailureKind.GEO_BLOCKED
            text.hasAny(UNAVAILABLE_MARKERS) -> EngineFailureKind.UNAVAILABLE
            text.hasAny(UNSUPPORTED_MARKERS) -> EngineFailureKind.UNSUPPORTED
            text.hasAny(TIMEOUT_MARKERS) -> EngineFailureKind.TIMEOUT
            text.hasAny(MERGE_MARKERS) -> EngineFailureKind.MERGE
            text.hasAny(NETWORK_MARKERS) -> EngineFailureKind.NETWORK
            text.hasAny(FORBIDDEN_MARKERS) -> EngineFailureKind.FORBIDDEN
            text.hasAny(OUTDATED_MARKERS) -> EngineFailureKind.EXTRACTOR_OUTDATED
            else -> EngineFailureKind.UNKNOWN
        }
    }

    /**
     * True when updating the official extractor is a genuinely useful next
     * step. Bot checks and opaque failures often come from a stale extractor;
     * login/geo/removal errors never do, so no update button is offered there.
     */
    fun suggestsUpdate(kind: EngineFailureKind): Boolean = when (kind) {
        EngineFailureKind.BOT_CHECK,
        EngineFailureKind.EXTRACTOR_OUTDATED,
        EngineFailureKind.UNKNOWN,
        -> true
        else -> false
    }

    private fun String.hasAny(markers: List<String>): Boolean = markers.any { contains(it) }

    private val RUNTIME_MARKERS = listOf(
        "initialization failed",
        "engine init",
        "no implementation found",
        "unsatisfiedlink",
        "exceptionininitializer",
        "failed to start",
        "python could not",
        "python binary",
        "libpython",
        "ffmpeg not found",
        "exec format error",
        "cannot execute",
        "cannot run program",
        "permission denied",
        "dlopen failed",
        "library not found",
        "cannot link executable",
        "instance not initialized",
        "can't find any python library",
        "couldn't find python",
    )

    private val STORAGE_MARKERS = listOf(
        "no space left",
        "enospc",
        "disk full",
        "storage full",
        "insufficient storage",
    )

    private val BOT_MARKERS = listOf(
        "not a bot",
        "not a robot",
        "confirm you're",
        "confirm you’re",
        "sign in to confirm",
        "checking your browser",
        "captcha",
        "unusual traffic",
    )

    private val LOGIN_MARKERS = listOf(
        "private video",
        "private content",
        "login required",
        "log in to",
        "sign in to",
        "members-only",
        "members only",
        "join this channel",
        "age-restricted",
        "age restricted",
        "confirm your age",
        "inappropriate for some users",
        "account required",
        "authentication required",
    )

    private val AUDIENCE_MARKERS = listOf(
        "isn't available to everyone",
        "is not available to everyone",
        "can't be seen by certain audiences",
        "cannot be seen by certain audiences",
        "not available to everyone",
        "audience restriction",
        "restricted audience",
        "not available for everyone",
        "this content isn't available",
        "content is not available to you",
    )

    private val GEO_MARKERS = listOf(
        "available in your country",
        "not available in your country",
        "geo restrict",
        "georestrict",
        "blocked it in your country",
        "not available from your location",
    )

    private val UNAVAILABLE_MARKERS = listOf(
        "video unavailable",
        "this video is unavailable",
        "no longer available",
        "has been removed",
        "been deleted",
        "does not exist",
        "is not available",
        "content is unavailable",
        "404 not found",
    )

    private val UNSUPPORTED_MARKERS = listOf(
        "unsupported url",
        "no suitable extractor",
        "no suitable info extractor",
        "unable to find a suitable",
        "is not a valid url",
        "not a valid url",
        "generic extractor",
    )

    private val TIMEOUT_MARKERS = listOf(
        "timed out",
        "timeout",
        "read timeout",
        "connect timeout",
    )

    private val NETWORK_MARKERS = listOf(
        "connection refused",
        "connection reset",
        "connection aborted",
        "network is unreachable",
        "temporary failure in name resolution",
        "name or service not known",
        "nodename nor servname",
        "ssl",
        "certificate verify failed",
        "dns",
        "unable to download webpage",
        "failed to resolve",
    )

    private val MERGE_MARKERS = listOf(
        "ffmpeg",
        "postprocessing",
        "post-processing",
        "merging",
        "conversion failed",
        "muxing",
    )

    private val FORBIDDEN_MARKERS = listOf(
        "403",
        "forbidden",
        "http error 4",
        "access denied",
        "requested format is not available",
    )

    private val OUTDATED_MARKERS = listOf(
        "nsig",
        "unable to extract",
        "player response",
        "js runtime",
        "javascript runtime",
        "signature",
        "please report this issue",
        "make sure you are using the latest version",
        "extractor",
        "no downloadable formats",
    )
}
