package com.karrar.downloadmanager

import com.karrar.downloadmanager.core.designsystem.engineFailureTitle
import com.karrar.downloadmanager.core.security.EngineErrorTaxonomy
import com.karrar.downloadmanager.core.security.EngineFailureKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression tests for the `dj0` defect: an opaque, truncated extractor
 * fragment must never be classified as a meaningful message and must always
 * map to a localised headline instead of being shown verbatim.
 */
class EngineErrorTaxonomyTest {

    @Test
    fun `truncated engine fragment is unknown, not the user message`() {
        assertEquals(EngineFailureKind.UNKNOWN, EngineErrorTaxonomy.classify("dj0"))
        assertEquals(R.string.engine_error_unknown_title, engineFailureTitle(EngineFailureKind.UNKNOWN))
    }

    @Test
    fun `blank reason is unknown`() {
        assertEquals(EngineFailureKind.UNKNOWN, EngineErrorTaxonomy.classify(""))
        assertEquals(EngineFailureKind.UNKNOWN, EngineErrorTaxonomy.classify(null))
    }

    @Test
    fun `bot check is recognised and offers an engine update`() {
        val kind = EngineErrorTaxonomy.classify(
            "ERROR: [youtube] NS2_HCxkLkk: Sign in to confirm you’re not a bot"
        )
        assertEquals(EngineFailureKind.BOT_CHECK, kind)
        assertTrue(EngineErrorTaxonomy.suggestsUpdate(kind))
        assertEquals(R.string.engine_error_bot_title, engineFailureTitle(kind))
    }

    @Test
    fun `nsig and player response failures mean the extractor is stale`() {
        assertEquals(
            EngineFailureKind.EXTRACTOR_OUTDATED,
            EngineErrorTaxonomy.classify("Unable to extract nsig; please report this issue"),
        )
        assertEquals(
            EngineFailureKind.EXTRACTOR_OUTDATED,
            EngineErrorTaxonomy.classify("failed to extract player response"),
        )
    }

    @Test
    fun `private and age gated content never suggests an update`() {
        val privateVideo = EngineErrorTaxonomy.classify("ERROR: Private video. Sign in if you have access")
        assertEquals(EngineFailureKind.LOGIN_REQUIRED, privateVideo)
        assertFalse(EngineErrorTaxonomy.suggestsUpdate(privateVideo))

        val ageGated = EngineErrorTaxonomy.classify("This video is age-restricted")
        assertEquals(EngineFailureKind.LOGIN_REQUIRED, ageGated)
    }

    @Test
    fun `removed content is unavailable`() {
        assertEquals(
            EngineFailureKind.UNAVAILABLE,
            EngineErrorTaxonomy.classify("Video unavailable. This video has been removed"),
        )
    }

    @Test
    fun `geo blocking is distinct from removal`() {
        assertEquals(
            EngineFailureKind.GEO_BLOCKED,
            EngineErrorTaxonomy.classify("The uploader has not made this video available in your country"),
        )
    }

    @Test
    fun `native runtime failures outrank extractor noise`() {
        assertEquals(
            EngineFailureKind.RUNTIME,
            EngineErrorTaxonomy.classify("java.lang.UnsatisfiedLinkError: dlopen failed: libpython.zip.so"),
        )
    }

    @Test
    fun `storage and network failures are separated`() {
        assertEquals(
            EngineFailureKind.STORAGE,
            EngineErrorTaxonomy.classify("OSError: [Errno 28] No space left on device"),
        )
        assertEquals(
            EngineFailureKind.NETWORK,
            EngineErrorTaxonomy.classify("Unable to download webpage: connection reset by peer"),
        )
        assertEquals(
            EngineFailureKind.TIMEOUT,
            EngineErrorTaxonomy.classify("The read operation timed out"),
        )
    }

    @Test
    fun `forbidden responses are classified`() {
        assertEquals(
            EngineFailureKind.FORBIDDEN,
            EngineErrorTaxonomy.classify("HTTP Error 403: Forbidden"),
        )
    }

    @Test
    fun `unsupported url is distinct from a stale extractor`() {
        assertEquals(
            EngineFailureKind.UNSUPPORTED,
            EngineErrorTaxonomy.classify("ERROR: Unsupported URL: https://example.invalid/x"),
        )
    }
}
