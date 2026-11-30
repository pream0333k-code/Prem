package com.example.core

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.StatFs
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.NetworkInterface
import java.util.Date
import java.util.concurrent.TimeUnit

sealed interface IncomingVirtualInstall {
    val sourceLabel: String

    data class ApkPackage(
        val displayName: String,
        val packageName: String,
        val versionName: String,
        val sizeBytes: Long,
        val permissions: List<String>,
        val suggestedWebUrl: String?,
        override val sourceLabel: String
    ) : IncomingVirtualInstall

    data class WebAppLink(
        val title: String,
        val url: String,
        override val sourceLabel: String
    ) : IncomingVirtualInstall

    data class VideoMedia(
        val title: String,
        val uri: Uri,
        val mimeType: String,
        override val sourceLabel: String
    ) : IncomingVirtualInstall
}

data class HostRootStatus(
    val hostSuBinaryFound: Boolean,
    val hostTestKeysBuild: Boolean,
    val summary: String
)

object VirtualPackageHelper {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val knownWebCompanions: Map<String, String> = mapOf(
        "org.telegram.messenger" to "https://web.telegram.org",
        "org.telegram.plus" to "https://web.telegram.org",
        "com.whatsapp" to "https://web.whatsapp.com",
        "com.instagram.android" to "https://www.instagram.com",
        "com.discord" to "https://discord.com/app",
        "com.spotify.music" to "https://open.spotify.com",
        "com.twitter.android" to "https://x.com",
        "com.zhiliaoapp.musically" to "https://www.tiktok.com",
        "com.google.android.youtube" to "https://m.youtube.com",
        "com.reddit.frontpage" to "https://www.reddit.com",
        "com.github.android" to "https://github.com",
        "org.wikipedia" to "https://en.wikipedia.org"
    )

    fun extractSourceLabel(intent: Intent?): String {
        val referrer = intent?.getStringExtra(Intent.EXTRA_REFERRER_NAME).orEmpty()
        val dataStr = intent?.dataString.orEmpty()
        val combined = (referrer + " " + dataStr).lowercase()
        return when {
            combined.contains("telegram") -> "Telegram"
            combined.contains("whatsapp") -> "WhatsApp"
            combined.contains("chrome") -> "Browser"
            else -> "External Share"
        }
    }

    suspend fun parseIncomingIntent(context: Context, intent: Intent?): IncomingVirtualInstall? =
        withContext(Dispatchers.IO) {
            if (intent == null) return@withContext null
            val action = intent.action ?: return@withContext null
            if (action != Intent.ACTION_SEND && action != Intent.ACTION_VIEW) return@withContext null

            val sourceLabel = extractSourceLabel(intent)
            val mime = intent.type.orEmpty().lowercase()

            // 1. Stream URI (ACTION_SEND) or Data URI (ACTION_VIEW)
            @Suppress("DEPRECATION")
            val streamUri: Uri? = if (action == Intent.ACTION_SEND) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
            } else {
                intent.data
            }

            if (streamUri != null) {
                val fileName = resolveDisplayName(context, streamUri)
                val lowerName = fileName.lowercase()
                val resolvedMime = (context.contentResolver.getType(streamUri) ?: mime).lowercase()

                return@withContext when {
                    resolvedMime.startsWith("video/") ||
                        lowerName.endsWith(".mp4") ||
                        lowerName.endsWith(".webm") ||
                        lowerName.endsWith(".mkv") ||
                        lowerName.endsWith(".mov") -> {
                        IncomingVirtualInstall.VideoMedia(
                            title = fileName,
                            uri = streamUri,
                            mimeType = resolvedMime.ifBlank { "video/mp4" },
                            sourceLabel = sourceLabel
                        )
                    }

                    resolvedMime.contains("package-archive") ||
                        lowerName.endsWith(".apk") ||
                        resolvedMime == "application/octet-stream" -> {
                        inspectApkUri(context, streamUri, sourceLabel)
                    }

                    else -> null
                }
            }

            // 2. Shared plain text / URL (e.g., Telegram link or Web App URL)
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
            val sharedSubject = intent.getStringExtra(Intent.EXTRA_SUBJECT)?.trim().orEmpty()
            if (sharedText.isNotBlank()) {
                val urlMatch = Regex("https?://[^\\s]+", RegexOption.IGNORE_CASE).find(sharedText)?.value
                if (urlMatch != null) {
                    val hostTitle = runCatching { Uri.parse(urlMatch).host?.removePrefix("www.") }.getOrNull()
                    val title = sharedSubject.ifBlank { hostTitle ?: "Web App" }
                    return@withContext IncomingVirtualInstall.WebAppLink(
                        title = title,
                        url = urlMatch,
                        sourceLabel = sourceLabel
                    )
                }
            }

            null
        }

    suspend fun inspectApkUri(
        context: Context,
        uri: Uri,
        sourceLabel: String = "Device / Telegram"
    ): IncomingVirtualInstall.ApkPackage = withContext(Dispatchers.IO) {
        val rawName = resolveDisplayName(context, uri)
        val tempApk = File(context.cacheDir, "inspect_${System.currentTimeMillis()}.apk")
        var sizeBytes = 0L

        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempApk).use { output ->
                    sizeBytes = input.copyTo(output)
                }
            }
        }

        var appLabel = rawName.removeSuffix(".apk").ifBlank { "Imported App" }
        var packageName = "com.virtual.${appLabel.lowercase().replace(Regex("[^a-z0-9]+"), ".")}"
        var versionName = "1.0"
        var permissions = emptyList<String>()

        if (tempApk.exists() && tempApk.length() > 0L) {
            runCatching {
                val pm = context.packageManager
                @Suppress("DEPRECATION")
                val flags = PackageManager.GET_PERMISSIONS
                val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageArchiveInfo(tempApk.absolutePath, PackageManager.PackageInfoFlags.of(flags.toLong()))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageArchiveInfo(tempApk.absolutePath, flags)
                }
                if (pkgInfo != null) {
                    packageName = pkgInfo.packageName ?: packageName
                    versionName = pkgInfo.versionName ?: versionName
                    permissions = pkgInfo.requestedPermissions?.toList()?.take(12).orEmpty()
                    pkgInfo.applicationInfo?.let { appInfo ->
                        appInfo.sourceDir = tempApk.absolutePath
                        appInfo.publicSourceDir = tempApk.absolutePath
                        val label = pm.getApplicationLabel(appInfo)?.toString()
                        if (!label.isNullOrBlank()) appLabel = label
                    }
                }
            }
            // Immediately remove temporary archive file; we never execute external APK bytecode.
            runCatching { tempApk.delete() }
        }

        val webCompanion = knownWebCompanions[packageName]
            ?: inferWebCompanion(appLabel, packageName)

        IncomingVirtualInstall.ApkPackage(
            displayName = appLabel,
            packageName = packageName,
            versionName = versionName,
            sizeBytes = sizeBytes,
            permissions = permissions,
            suggestedWebUrl = webCompanion,
            sourceLabel = sourceLabel
        )
    }

    private fun inferWebCompanion(label: String, packageName: String): String? {
        val hay = "$label $packageName".lowercase()
        return when {
            hay.contains("telegram") -> "https://web.telegram.org"
            hay.contains("whatsapp") -> "https://web.whatsapp.com"
            hay.contains("instagram") -> "https://www.instagram.com"
            hay.contains("youtube") -> "https://m.youtube.com"
            hay.contains("facebook") -> "https://m.facebook.com"
            hay.contains("tiktok") -> "https://www.tiktok.com"
            hay.contains("discord") -> "https://discord.com/app"
            hay.contains("spotify") -> "https://open.spotify.com"
            hay.contains("github") -> "https://github.com"
            else -> null
        }
    }

    fun resolveDisplayName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = c.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "shared_item" } ?: "shared_item"
    }

    suspend fun copyVideoUriToVirtualStorage(
        context: Context,
        uri: Uri,
        videosDir: File,
        preferredName: String? = null
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            if (!videosDir.exists()) videosDir.mkdirs()
            val rawName = preferredName?.ifBlank { null } ?: resolveDisplayName(context, uri)
            val safeBase = rawName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val finalName = if (safeBase.contains('.')) safeBase else "$safeBase.mp4"
            val target = File(videosDir, "${System.currentTimeMillis()}_$finalName")
            val input = context.contentResolver.openInputStream(uri)
                ?: error("Cannot read selected video stream")
            input.use { ins ->
                FileOutputStream(target).use { out ->
                    ins.copyTo(out)
                }
            }
            if (!target.exists() || target.length() == 0L) error("Imported video file was empty")
            target
        }
    }

    suspend fun downloadDirectVideoUrl(
        url: String,
        title: String,
        videosDir: File,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = url.trim()
            require(cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://")) {
                "Video URL must start with https:// or http://"
            }
            if (!videosDir.exists()) videosDir.mkdirs()
            val request = Request.Builder()
                .url(cleanUrl)
                .header("User-Agent", "ProEduVirtualOS/1.0 Android")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("HTTP ${response.code} downloading video")
                val body = response.body ?: error("Empty response from server")
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                if (contentType.contains("text/html")) {
                    error("URL points to a web page (HTML), not a direct MP4/WebM stream. Save it as a Web Video instead.")
                }
                val ext = when {
                    contentType.contains("webm") || cleanUrl.lowercase().contains(".webm") -> "webm"
                    contentType.contains("mkv") || cleanUrl.lowercase().contains(".mkv") -> "mkv"
                    else -> "mp4"
                }
                val safeTitle = title.ifBlank { "video" }.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(40)
                val target = File(videosDir, "${System.currentTimeMillis()}_${safeTitle}.$ext")
                val totalBytes = body.contentLength()
                var downloaded = 0L

                body.byteStream().use { ins ->
                    FileOutputStream(target).use { out ->
                        val buffer = ByteArray(16 * 1024)
                        var read: Int
                        while (ins.read(buffer).also { read = it } != -1) {
                            out.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0L) {
                                onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
                onProgress(1f)
                target
            }
        }
    }

    fun detectHostRootIndicators(): HostRootStatus {
        val suPaths = listOf("/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su")
        val suFound = suPaths.any { runCatching { File(it).exists() }.getOrDefault(false) }
        val testKeys = Build.TAGS?.contains("test-keys", ignoreCase = true) == true
        val summary = when {
            suFound -> "Host OS exposes su binary (Physical device appears rooted)."
            testKeys -> "Host build uses test-keys; no standard su binary detected."
            else -> "Physical Host Android is standard non-rooted (Virtual Root runs safely inside Pro Edu OS sandbox)."
        }
        return HostRootStatus(
            hostSuBinaryFound = suFound,
            hostTestKeysBuild = testKeys,
            summary = summary
        )
    }

    fun executeVirtualShellCommand(
        context: Context,
        command: String,
        virtualRootEnabled: Boolean,
        installedAppNames: List<String>,
        virtualFileNames: List<String>,
        videoNames: List<String>
    ): List<String> {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return emptyList()
        val parts = trimmed.split(Regex("\\s+"))
        val cmd = parts.first().lowercase()

        return when (cmd) {
            "help" -> listOf(
                "Pro Edu Virtual Shell (Superuser Mode: ${if (virtualRootEnabled) "ENABLED" else "LOCKED"})",
                "Commands: su, id, whoami, uname -a, getprop, pm list packages, ls, ls /videos, df -h, free -m, ip addr, date, clear"
            )
            "su" -> if (virtualRootEnabled) {
                listOf("root@proedu:/ # Virtual Superuser (uid=0) session active.")
            } else {
                listOf("su: Permission denied. Enable 'Virtual Device Root Access' toggle above first.")
            }
            "id" -> if (virtualRootEnabled) {
                listOf("uid=0(root) gid=0(root) groups=0(root),1004(input),1007(log),3003(inet) context=u:r:proedu_virtual_su:s0")
            } else {
                listOf("uid=1000(u0_proedu) gid=1000(u0_proedu) context=u:r:untrusted_app:s0")
            }
            "whoami" -> listOf(if (virtualRootEnabled) "root" else "u0_proedu")
            "uname" -> listOf("Linux proedu-virtual ${Build.VERSION.RELEASE} #1 SMP PREEMPT ${Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64"} Android")
            "date" -> listOf(Date().toString())
            "getprop" -> listOf(
                "[ro.product.model]: [Pro Edu Virtual Phone (${Build.MODEL})]",
                "[ro.build.version.release]: [${Build.VERSION.RELEASE}]",
                "[ro.build.version.sdk]: [${Build.VERSION.SDK_INT}]",
                "[persist.proedu.virtual_root]: [${if (virtualRootEnabled) "1" else "0"}]",
                "[ro.proedu.developer]: [Developed by Pro Edu]"
            )
            "pm" -> {
                val base = listOf("package:com.aistudio.proedu.vsmqrx (Pro Edu OS Core)")
                val extras = installedAppNames.mapIndexed { i, name ->
                    "package:virtual.app.$i ($name)"
                }
                base + if (extras.isEmpty()) listOf("(No custom virtual apps installed yet)") else extras
            }
            "ls" -> {
                val target = parts.getOrNull(1).orEmpty()
                when {
                    target.contains("video", true) -> {
                        if (videoNames.isEmpty()) listOf("/storage/emulated/0/Videos: (empty)")
                        else videoNames.map { "-rw-r--r-- root root  $it" }
                    }
                    else -> {
                        val dirs = listOf("drwxr-xr-x root root  /system", "drwxr-xr-x root root  /data/apps", "drwxr-xr-x root root  /Videos", "drwxr-xr-x root root  /Packages")
                        val userFiles = virtualFileNames.take(15).map { "-rw-rw---- proedu  $it" }
                        dirs + userFiles
                    }
                }
            }
            "df" -> {
                val stat = StatFs(context.filesDir.absolutePath)
                val totalMb = stat.totalBytes / (1024 * 1024)
                val availMb = stat.availableBytes / (1024 * 1024)
                val usedMb = (totalMb - availMb).coerceAtLeast(0)
                listOf(
                    "Filesystem         Size     Used    Avail  Mounted on",
                    "/data/proedu     ${totalMb}MB   ${usedMb}MB  ${availMb}MB  /storage/virtual"
                )
            }
            "free" -> {
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                val memInfo = ActivityManager.MemoryInfo()
                am?.getMemoryInfo(memInfo)
                val totalMb = memInfo.totalMem / (1024 * 1024)
                val availMb = memInfo.availMem / (1024 * 1024)
                listOf(
                    "              total        used        free",
                    "Mem:        ${totalMb}MB     ${(totalMb - availMb).coerceAtLeast(0)}MB     ${availMb}MB"
                )
            }
            "ip" -> {
                val addrs = runCatching {
                    NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
                        .filter { it.isUp && !it.isLoopback }
                        .flatMap { iface ->
                            iface.inetAddresses.toList().map { addr -> "${iface.name}: ${addr.hostAddress}" }
                        }
                }.getOrDefault(emptyList())
                if (addrs.isEmpty()) listOf("No active non-loopback interfaces detected.") else addrs.take(8)
            }
            else -> listOf("sh: $cmd: command not found in Pro Edu Virtual Shell (type 'help')")
        }
    }
}
