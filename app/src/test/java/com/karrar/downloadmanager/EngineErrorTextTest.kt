package com.karrar.downloadmanager

import com.karrar.downloadmanager.core.security.EngineErrorText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineErrorTextTest {

    @Test
    fun `strips ANSI colour codes`() {
        val text = EngineErrorText.sanitize(
            RuntimeException("\u001B[0;31mERROR:\u001B[0m unable to extract player response")
        )
        assertEquals("ERROR: unable to extract player response", text)
    }

    @Test
    fun `removes full urls with signed parameters`() {
        val text = EngineErrorText.sanitize(
            RuntimeException("failed on https://cdn.example.com/v.mp4?token=SECRET&sig=abc")
        )
        assertFalse(text.contains("SECRET"))
        assertFalse(text.contains("cdn.example.com"))
        assertTrue(text.contains("<url>"))
    }

    @Test
    fun `ERROR lines win over stray progress fragments like dk0`() {
        // Field report: a stray three-character progress fragment was shown as
        // the whole error. A real ERROR line must take precedence.
        val text = EngineErrorText.sanitize(
            RuntimeException("dk0\nWARNING: noisy\nERROR: [youtube] NS2_HCxkLkk: Video unavailable")
        )
        assertTrue(text.startsWith("ERROR: [youtube]"))
        assertTrue(text.contains("Video unavailable"))
    }

    @Test
    fun `tracebacks keep the cause lines`() {
        val text = EngineErrorText.sanitize(
            RuntimeException(
                "Traceback (most recent call last):\n  File \"x\", line 1\nKeyError: dk0"
            )
        )
        assertTrue(text.startsWith("Traceback (most recent call last):"))
        assertTrue(text.contains("KeyError: dk0"))
    }

    @Test
    fun `first lines are kept when there is no level marker`() {
        val text = EngineErrorText.sanitize(
            RuntimeException("\n\n  first line  \nsecond line")
        )
        assertEquals("first line · second line", text)
    }

    @Test
    fun `caps very long output`() {
        val text = EngineErrorText.sanitize(RuntimeException("x".repeat(500)))
        assertTrue(text.length <= 300)
        assertTrue(text.endsWith("…"))
    }

    @Test
    fun `uses fallback for missing or blank messages`() {
        assertEquals("fallback", EngineErrorText.sanitize(null, "fallback"))
        assertEquals("fallback", EngineErrorText.sanitize(RuntimeException("   \n "), "fallback"))
        assertEquals("", EngineErrorText.sanitize(null))
    }

    @Test
    fun `full keeps untruncated cause chain for diagnostics`() {
        val cause = IllegalStateException("root cause dk0")
        val error = RuntimeException("outer", cause)
        val text = EngineErrorText.full(error)
        assertTrue(text.contains("outer"))
        assertTrue(text.contains("root cause dk0"))
        assertTrue(text.contains("caused by"))
    }
}
