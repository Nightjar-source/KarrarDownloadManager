package com.karrar.downloadmanager.core.download

import com.karrar.downloadmanager.core.model.Outcome

/**
 * The small slice of the real extractor that the UI needs: its version, an
 * official update, and a self test. Keeping it as an interface stops feature
 * code from depending on the adapter implementation while still using the same
 * single engine instance (no second runtime, no second queue).
 */
interface EngineControl {
    /** Real extractor version reported by the binary, or null when it cannot run. */
    suspend fun versionName(): String?

    /**
     * Downloads the latest official extractor release. Never runs
     * automatically; the caller must have explicit user consent. It must work
     * even when the previously installed extractor fails to start, otherwise an
     * engine update can never repair a broken engine.
     */
    suspend fun update(): Outcome<String>

    /**
     * Runs the engine in-process and returns a human-readable report: whether
     * the bundled Python runtime started, the extractor version, and how many
     * extractors the binary reports. Never throws.
     */
    suspend fun selfTest(): String

    /** Full, untruncated text of the last engine failure, for the copy button. */
    fun diagnostics(): String
}
