package com.karrar.downloadmanager.core.download

import com.karrar.downloadmanager.core.model.Outcome

/**
 * The small slice of the real extractor that the UI needs: its version and a
 * user-triggered update. Keeping it as an interface stops feature code from
 * depending on the adapter implementation while still using the same single
 * engine instance (no second runtime, no second queue).
 */
interface EngineControl {
    /** Version reported by the bundled extractor, or null when it never started. */
    suspend fun versionName(): String?

    /**
     * Downloads the latest official extractor release. Never runs
     * automatically; the caller must have explicit user consent.
     */
    suspend fun update(): Outcome<String>
}
