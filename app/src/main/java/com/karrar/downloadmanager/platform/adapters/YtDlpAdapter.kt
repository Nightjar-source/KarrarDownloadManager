package com.karrar.downloadmanager.platform.adapters

import android.content.Context
import android.os.Build
import android.os.StatFs
import android.system.Os
import android.system.OsConstants
import com.karrar.downloadmanager.BuildConfig
import com.karrar.downloadmanager.core.download.EngineControl
import com.karrar.downloadmanager.core.model.AppError
import com.karrar.downloadmanager.core.model.MediaFormat
import com.karrar.downloadmanager.core.model.MediaInfo
import com.karrar.downloadmanager.core.model.Outcome
import com.karrar.downloadmanager.core.model.PlatformCapabilities
import com.karrar.downloadmanager.core.model.SupportStatus
import com.karrar.downloadmanager.core.security.EngineErrorText
import com.yausername.aria2c.Aria2c
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import com.yausername.youtubedl_android.YoutubeDLResponse
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Real extraction adapter for the shipped app, backed by the same verified
 * youtubedl-android engine used by the isolated PoC. It does NOT claim
 * per-platform support: status stays EXPERIMENTAL until a permitted URL for
 * that specific platform passes a recorded test. No cookies, no login, no
 * DRM/paywall/anti-bot handling.
 *
 * Every engine call is guarded against [Throwable], not [Exception]: the
 * bundled Python/FFmpeg runtime can fail with `UnsatisfiedLinkError` or
 * `ExceptionInInitializerError` on devices whose native ABI or page size the
 * prebuilt binaries do not support. Those are `Error`s, and letting one escape
 * used to close the whole app as soon as a link was inspected.
 *
 * Two behaviours were added after the 1.3.0 field report ("engine never
 * started", raw detail `dk0`):
 *  - the version is read from the binary itself (`--version`), because
 *    `YoutubeDL.versionName()` reads a preference that only the library's own
 *    updater writes, so it is null on every fresh install;
 *  - [update] installs the official release without requiring a working
 *    initialization, so a broken bundled extractor can actually be repaired
 *    from inside the app.
 */
class YtDlpAdapter(private val context: Context) : PlatformAdapter, EngineControl {
    override val platformId = "yt-dlp"
    override val displayName = "yt-dlp engine"
    override val canonicalDomains: Set<String> = emptySet()
    override val shortDomains: Set<String> = emptySet()

    @Volatile
    private var ready: Boolean = false

    @Volatile
    private var initFailure: String? = null

    @Volatile
    private var initFailureDetails: String = ""

    @Volatile
    private var version: String? = null

    /** Bounded record of the last engine process runs, used by the report. */
    @Volatile
    private var runs: String = ""

    @Volatile
    private var lastAttemptAt: Long = 0L

    /** Non-null when the last initialization attempt failed. */
    val initializationError: String?
        get() = initFailure

    val isReady: Boolean
        get() = ready

    private fun ensureInitialized() {
        if (ready) return
        synchronized(this) {
            if (ready) return
            // A permanent failure must not be retried on every tap (the Python
            // package is ~14 MB), but it must never be cached forever either:
            // after a successful engine update a retry has to be allowed.
            val now = System.currentTimeMillis()
            if (initFailure != null && now - lastAttemptAt < RETRY_WINDOW_MS) return
            lastAttemptAt = now
            // FFmpeg and aria2c are optional helpers: a failure there must not
            // disable extraction of progressive formats.
            runCatching { FFmpeg.getInstance().init(context) }
            runCatching { Aria2c.getInstance().init(context) }
            try {
                YoutubeDL.getInstance().init(context)
                ready = true
                initFailure = null
                initFailureDetails = ""
            } catch (t: Throwable) {
                initFailure = EngineErrorText.sanitize(t, "engine initialization failed")
                initFailureDetails = EngineErrorText.full(t).ifBlank {
                    "engine initialization failed: ${t.javaClass.name}"
                }
            }
        }
    }

    /** Direct file URLs are handled earlier by DirectMediaAdapter. */
    override fun canHandle(url: HttpUrl): Boolean =
        url.scheme == "http" || url.scheme == "https"

    override fun capabilities() = PlatformCapabilities(
        platformId = platformId,
        displayName = displayName,
        status = SupportStatus.EXPERIMENTAL,
        supportsMetadata = true,
        supportsDirectDownload = true,
        extractionCapable = true,
        downloadCapable = true,
        limitation = "Real engine; no platform-specific permitted test recorded yet.",
        evidence = "Engine init + --dump-json + permitted-sample download verified on x86_64 emulator (CI run 46827080804).",
    )

    override suspend fun resolve(url: HttpUrl, client: OkHttpClient): Outcome<MediaInfo> =
        withContext(Dispatchers.IO) {
            ensureInitialized()
            initFailure?.let { reason ->
                return@withContext Outcome.Failure(AppError.Engine(reason))
            }
            try {
                val request = YoutubeDLRequest(url.toString())
                    .addOption("--no-playlist")
                val info = YoutubeDL.getInfo(request)
                val formats = info.formats.orEmpty().mapNotNull { f ->
                    val id = f.formatId?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val direct = f.url?.takeIf { it.startsWith("http") } ?: return@mapNotNull null
                    val ext = f.ext?.lowercase().orEmpty()
                    val audioOnly = (f.height == 0 || f.height <= 0) &&
                        f.vcodec.isNullOrBlank() && !f.acodec.isNullOrBlank()
                    MediaFormat(
                        id = id,
                        label = listOfNotNull(
                            f.height.takeIf { it > 0 }?.let { "${it}p" },
                            f.fps.takeIf { it > 0 }?.let { "${it}fps" },
                            ext.takeIf { it.isNotBlank() },
                            if (audioOnly) "audio" else null,
                        ).joinToString(" · ").ifBlank { id },
                        mimeType = ext.toMime(),
                        width = f.width.takeIf { it > 0 },
                        height = f.height.takeIf { it > 0 },
                        contentLength = f.fileSize.takeIf { it > 0 }
                            ?: f.fileSizeApproximate.takeIf { it > 0 },
                        directUrl = direct,
                        audioOnly = audioOnly,
                    )
                }
                if (formats.isEmpty()) {
                    Outcome.Failure(
                        AppError.Engine("no downloadable formats were returned for this link")
                    )
                } else {
                    Outcome.Success(
                        MediaInfo(
                            platformId = platformId,
                            title = info.title?.takeIf { it.isNotBlank() } ?: "Untitled",
                            sourceUrl = url.toString(),
                            thumbnailUrl = info.thumbnail?.takeIf { it.isNotBlank() },
                            durationMs = info.duration.takeIf { it > 0 }?.times(1000L),
                            formats = formats,
                            status = SupportStatus.EXPERIMENTAL,
                            limitation = "yt-dlp engine result; platform not individually verified.",
                            description = info.description?.takeIf { it.isNotBlank() },
                            uploader = info.uploader?.takeIf { it.isNotBlank() },
                            extractor = info.extractor?.takeIf { it.isNotBlank() }
                                ?: info.extractorKey?.takeIf { it.isNotBlank() },
                        )
                    )
                }
            } catch (t: Throwable) {
                recordFailure("extract", t)
                Outcome.Failure(
                    AppError.Engine(EngineErrorText.sanitize(t, fallback = "extraction failed"))
                )
            }
        }

    /**
     * Real version reported by the binary (`--version`), with the library's
     * preference as a fallback. Null only when the engine cannot run at all.
     */
    override suspend fun versionName(): String? = withContext(Dispatchers.IO) {
        version?.let { return@withContext it }
        ensureInitialized()
        if (!ready) return@withContext null
        val reported = probeVersion()
        version = reported
        reported
    }

    private fun probeVersion(): String? {
        val reported = runCatching {
            val request = YoutubeDLRequest("https://example.com")
                .addOption("--version")
            val response = YoutubeDL.execute(request, null, false)
            recordRun("--version", response)
            if (response.exitCode == 0) {
                EngineErrorText.lines(response.out).firstOrNull()?.take(60)
            } else {
                null
            }
        }.getOrElse { error ->
            recordFailure("--version", error)
            null
        }
        val pref = runCatching { YoutubeDL.versionName(context) }.getOrNull()
        return reported ?: pref?.takeIf { it.isNotBlank() }
    }

    /**
     * The engine's own extractor list (`--list-extractors`). This is the honest
     * answer to "which sites does it support?": a real list produced by the
     * bundled binary, not a marketing number.
     */
    suspend fun supportedSites(): Outcome<List<String>> = withContext(Dispatchers.IO) {
        ensureInitialized()
        initFailure?.let { return@withContext Outcome.Failure(AppError.Engine(it)) }
        try {
            val request = YoutubeDLRequest("https://example.com")
                .addOption("--no-warnings")
                .addOption("--list-extractors")
            // Explicit arity: the library exposes two `execute` overloads whose
            // parameters are all optional, so a one-argument call is ambiguous.
            val response = YoutubeDL.execute(request, null, false)
            recordRun("--list-extractors", response)
            val sites = response.out.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("[") && EXTRACTOR_NAME.matches(it) }
                .distinct()
                .sorted()
                .toList()
            if (sites.isEmpty()) {
                Outcome.Failure(
                    AppError.Engine(
                        EngineErrorText.sanitize(
                            RuntimeException(response.err.ifBlank { "no extractors reported" }),
                            "no extractors reported",
                        )
                    )
                )
            } else {
                Outcome.Success(sites)
            }
        } catch (t: Throwable) {
            recordFailure("list-extractors", t)
            Outcome.Failure(
                AppError.Engine(EngineErrorText.sanitize(t, "listing extractors failed"))
            )
        }
    }

    override suspend fun update(): Outcome<String> = withContext(Dispatchers.IO) {
        try {
            // A cached init failure must not block the repair.
            initFailure = null
            initFailureDetails = ""
            lastAttemptAt = 0L
            ensureInitialized() // best effort; the library's updater needs init

            // Prefer the library's own updater when the engine can start…
            val libraryUpdated = ready && runCatching {
                YoutubeDL.updateYoutubeDL(context, YoutubeDL.UpdateChannel.STABLE)
            }.isSuccess

            // …and fall back to installing the same official release directly,
            // which also works when the bundled extractor cannot start at all.
            val release = if (libraryUpdated) {
                Release(
                    tag = runCatching { YoutubeDL.version(context) }.getOrNull().orEmpty(),
                    name = runCatching { YoutubeDL.versionName(context) }.getOrNull().orEmpty(),
                    downloadUrl = "",
                )
            } else {
                standaloneUpdate()
                    ?: return@withContext Outcome.Failure(
                        AppError.Engine("could not read the official yt-dlp release feed")
                    )
            }

            version = null
            initFailure = null
            initFailureDetails = ""
            lastAttemptAt = 0L
            ensureInitialized()
            version = probeVersion()
            val label = release.name.ifBlank { release.tag.ifBlank { version ?: "updated" } }
            Outcome.Success(if (version != null) "$label ($version)" else label)
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            recordFailure("update", t)
            Outcome.Failure(
                AppError.Engine(EngineErrorText.sanitize(t, "engine update failed"))
            )
        }
    }

    /**
     * Installs the official `yt-dlp` zipapp asset from yt-dlp's own GitHub
     * release feed. No cookies, no account, no third-party mirror. Returns null
     * when the feed or asset cannot be read; throws for a broken download.
     */
    private fun standaloneUpdate(): Release? {
        val release = fetchLatestRelease() ?: return null
        val temp = File(context.cacheDir, "yt-dlp-${System.currentTimeMillis()}")
        try {
            download(release.downloadUrl, temp)
            if (!looksLikeZipApp(temp)) {
                throw IllegalStateException("the downloaded file is not a yt-dlp release")
            }
            val target = ytDlpBinary()
            target.parentFile?.mkdirs()
            temp.copyTo(target, overwrite = true)
            target.setReadable(true, true)
            target.setExecutable(true, true)
        } finally {
            temp.delete()
        }
        // Keep the library's own bookkeeping in sync so its updater does not
        // re-download the same release later.
        runCatching {
            context.getSharedPreferences(YOUTUBEDL_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString("dlpVersion", release.tag)
                .putString("dlpVersionName", release.name)
                .apply()
        }
        return release
    }

    override suspend fun selfTest(): String = withContext(Dispatchers.IO) {
        val report = StringBuilder()
        report.appendLine("== device ==")
        report.appendLine(deviceHeader())
        ensureInitialized()
        report.appendLine("init=" + if (ready) "ok" else "FAILED")
        if (!ready) {
            report.appendLine(initFailureDetails.ifBlank { initFailure ?: "unknown" })
            return@withContext report.toString().trim()
        }
        report.appendLine("version=" + (probeVersion() ?: "unknown"))
        report.appendLine("runs:")
        report.appendLine(runs.ifBlank { "none" })
        val count = runCatching {
            val request = YoutubeDLRequest("https://example.com")
                .addOption("--no-warnings")
                .addOption("--list-extractors")
            val response = YoutubeDL.execute(request, null, false)
            recordRun("--list-extractors", response)
            response.out.lineSequence()
                .map { it.trim() }
                .count { it.isNotEmpty() && !it.startsWith("[") && EXTRACTOR_NAME.matches(it) }
        }.getOrElse { error ->
            recordFailure("list-extractors", error)
            -1
        }
        report.appendLine("extractors=$count")
        report.appendLine("runs:")
        report.appendLine(runs.ifBlank { "none" })
        report.toString().trim()
    }

    override fun diagnostics(): String = buildString {
        if (initFailureDetails.isNotBlank()) {
            appendLine("== initialization failure ==")
            appendLine(initFailureDetails)
        }
        if (runs.isNotBlank()) {
            appendLine("== engine runs ==")
            appendLine(runs)
        }
        if (isEmpty()) append("no engine diagnostics recorded yet")
    }.trim()

    // ---------------------------------------------------------------- report

    private fun deviceHeader(): String = buildString {
        appendLine("app=${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) git=${BuildConfig.GIT_SHA}")
        appendLine(
            "abi=${Build.SUPPORTED_ABIS.joinToString(",")} sdk=${Build.VERSION.SDK_INT} " +
                "page=${pageSizeKb()}kb"
        )
        appendLine("free=${freeMb()}MB")
        appendLine("native=" + NATIVE_LIBS.joinToString(" ") { name ->
            val file = File(context.applicationInfo.nativeLibraryDir, name)
            "$name:${if (file.exists()) "${file.length()}b" else "MISSING"}"
        })
        val binary = ytDlpBinary()
        appendLine(
            "yt-dlp=${if (binary.exists()) "${binary.length()}b exec=${binary.canExecute()}" else "MISSING"}"
        )
        val pythonDir = pythonDir()
        appendLine(
            "python-dir=${if (pythonDir.exists()) "${pythonDir.walkTopDown().count()} files" else "MISSING"}"
        )
        appendLine("version-pref=$version")
    }

    private fun pageSizeKb(): Long = runCatching {
        Os.sysconf(OsConstants._SC_PAGESIZE) / 1024L
    }.getOrDefault(-1L)

    private fun freeMb(): Long = runCatching {
        StatFs(context.filesDir.path).availableBytes / (1024L * 1024L)
    }.getOrDefault(-1L)

    private fun ytDlpBinary(): File =
        File(File(context.noBackupFilesDir, YOUTUBEDL_DIR), "yt-dlp/yt-dlp")

    private fun pythonDir(): File =
        File(File(context.noBackupFilesDir, YOUTUBEDL_DIR), "packages/python")

    private fun recordRun(label: String, response: YoutubeDLResponse) {
        val chunk = buildString {
            appendLine("$label exit=${response.exitCode} time=${response.elapsedTime}ms")
            if (response.out.isNotBlank()) appendLine("stdout: " + response.out.trim().take(1500))
            if (response.err.isNotBlank()) appendLine("stderr: " + response.err.trim().take(2500))
        }
        runs = (runs + chunk).takeLast(6_000)
    }

    private fun recordFailure(label: String, error: Throwable) {
        val chunk = buildString {
            appendLine("$label failed")
            appendLine(EngineErrorText.full(error).take(3_000))
        }
        runs = (runs + chunk).takeLast(6_000)
    }

    // ---------------------------------------------------------------- update

    private data class Release(
        val tag: String,
        val name: String,
        val downloadUrl: String,
    )

    private fun fetchLatestRelease(): Release? {
        val body = httpGet("https://api.github.com/repos/yt-dlp/yt-dlp/releases/latest")
        if (body.isBlank()) return null
        val tag = TAG_JSON.find(body)?.groupValues?.get(1) ?: return null
        val name = NAME_JSON.find(body)?.groupValues?.get(1) ?: tag
        val url = ASSET_JSON.find(body)?.groupValues?.get(1) ?: return null
        return Release(tag = tag, name = name, downloadUrl = url)
    }

    private fun httpGet(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "KarrarTubeDownload/${BuildConfig.VERSION_NAME}")
        }
        return try {
            val code = connection.responseCode
            if (code !in 200..299) return ""
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun download(url: String, target: File) {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 120_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "KarrarTubeDownload/${BuildConfig.VERSION_NAME}")
        }
        try {
            if (connection.responseCode !in 200..299) {
                throw IllegalStateException("HTTP ${connection.responseCode} while downloading the engine")
            }
            connection.inputStream.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun looksLikeZipApp(file: File): Boolean {
        if (!file.exists() || file.length() < 1_000_000L) return false
        // yt-dlp's official `yt-dlp` asset is a zipapp: `PK` at offset 0, or a
        // `#!/usr/bin/env python3` shebang line followed by the zip. Scan the
        // first 8 KB instead of assuming byte 0.
        return runCatching {
            val head = ByteArray(8_192)
            val read = file.inputStream().use { it.read(head) }
            if (read <= 0) return@runCatching false
            val bytes = head.copyOf(read)
            val window = 8_192
            var i = 0
            while (i + 3 < bytes.size && i < window) {
                if (bytes[i] == 'P'.code.toByte() &&
                    bytes[i + 1] == 'K'.code.toByte() &&
                    bytes[i + 2] == 3.toByte() &&
                    bytes[i + 3] == 4.toByte()
                ) return@runCatching true
                i++
            }
            false
        }.getOrDefault(false)
    }

    private fun String.toMime(): String = when (this) {
        "mp4", "m4v" -> "video/mp4"
        "webm" -> "video/webm"
        "mkv" -> "video/x-matroska"
        "mp3" -> "audio/mpeg"
        "m4a" -> "audio/mp4"
        "ogg", "opus" -> "audio/ogg"
        "wav" -> "audio/wav"
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        else -> "application/octet-stream"
    }

    private companion object {
        val EXTRACTOR_NAME = Regex("""[A-Za-z0-9_:-]+""")
        const val RETRY_WINDOW_MS = 20_000L
        const val YOUTUBEDL_DIR = "youtubedl-android"
        const val YOUTUBEDL_PREFS = "youtubedl-android"
        val TAG_JSON = Regex("\"tag_name\"\\s*:\\s*\"([^\"]+)\"")
        val NAME_JSON = Regex("\"name\"\\s*:\\s*\"([^\"]*)\"")
        val ASSET_JSON = Regex("\"browser_download_url\"\\s*:\\s*\"([^\"]*/yt-dlp)\"")
        val NATIVE_LIBS = listOf(
            "libpython.so",
            "libpython.zip.so",
            "libqjs.so",
            "libffmpeg.so",
            "libaria2c.so",
        )
    }
}
