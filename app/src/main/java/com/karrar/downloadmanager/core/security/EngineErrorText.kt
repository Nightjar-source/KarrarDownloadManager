package com.karrar.downloadmanager.core.security

/**
 * Converts raw extractor/process output into a short, non-sensitive line that
 * is safe to show in the UI, and keeps the untruncated text for diagnostics.
 *
 * The engine writes ANSI escapes, carriage-return progress frames and full URLs
 * with signed query parameters on failure; none of those belong on screen, and
 * signed URLs must never be persisted. Choosing the *first* non-empty line is
 * not enough: yt-dlp buffered output can start with a stray progress fragment
 * (the reported `dj0`/`dk0` case), so a line carrying `ERROR:`/`FATAL`/
 * `Traceback` wins over any other line.
 */
object EngineErrorText {
    private val ANSI = Regex("\u001B\\[[0-9;?]*[ -/]*[@-~]")
    private val CONTROL = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001A\\u001C-\\u001F\\u007F]")
    private val URL = Regex("https?://\\S+", RegexOption.IGNORE_CASE)
    private val WHITESPACE = Regex("\\s+")
    private val LEVEL = Regex("^\\s*(error|fatal|traceback|exception)\\b", RegexOption.IGNORE_CASE)
    private const val MAX_LENGTH = 300
    private const val MAX_DIAGNOSTIC_STACK = 4_000

    /** Cleaned, non-empty output lines in the order the engine wrote them. */
    fun lines(raw: String?): List<String> = raw.orEmpty()
        .lineSequence()
        .map { clean(it) }
        .filter { it.isNotEmpty() }
        .toList()

    /**
     * Picks the most informative line: the first `ERROR:`/`FATAL`/`Traceback`
     * line plus up to two following lines (yt-dlp prints the cause under the
     * traceback), otherwise the first two non-empty lines.
     */
    fun pick(raw: String?): String? {
        val all = lines(raw)
        if (all.isEmpty()) return null
        val index = all.indexOfFirst { LEVEL.containsMatchIn(it) }
        val chosen = if (index >= 0) all.drop(index).take(3) else all.take(2)
        return clip(chosen.joinToString(" · "))
    }

    fun clean(line: String): String {
        val withoutAnsi = ANSI.replace(line, "")
        val withoutControl = CONTROL.replace(withoutAnsi, "")
        return URL.replace(withoutControl, "<url>")
            .replace(WHITESPACE, " ")
            .trim()
    }
    fun clip(text: String): String =
        if (text.length <= MAX_LENGTH) text
        else text.take(MAX_LENGTH - 1).trimEnd() + "…"

    fun sanitize(throwable: Throwable?, fallback: String = ""): String =
        pick(throwable?.message) ?: fallback

    /**
     * Full, untruncated description for the on-device diagnostics report. It is
     * never shown as the headline; it exists so a user can copy the real cause
     * instead of a three-character fragment.
     */
    fun full(throwable: Throwable?): String {
        if (throwable == null) return ""
        return buildString {
            var current: Throwable? = throwable
            var depth = 0
            while (current != null && depth < 5) {
                if (depth > 0) appendLine("caused by:")
                appendLine(current.toString())
                val stack = current.stackTraceToString()
                appendLine(stack.take(MAX_DIAGNOSTIC_STACK))
                current = current.cause
                depth++
            }
        }.trim()
    }
}
