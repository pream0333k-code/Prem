package com.example.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class LogSeverity { INFO, WARNING, ERROR }
enum class LogCategory { SYSTEM, NETWORK, AUTH, FIRESTORE, BROWSER, APP }

data class DiagnosticLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestampMs: Long = System.currentTimeMillis(),
    val severity: LogSeverity,
    val category: LogCategory,
    val component: String,
    val message: String,
    val possibleCause: String = "",
    val recommendedFix: String = ""
) {
    val formattedTime: String
        get() = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(timestampMs))
}

data class NetworkRequestRecord(
    val id: String = UUID.randomUUID().toString(),
    val timestampMs: Long = System.currentTimeMillis(),
    val method: String,
    val url: String,
    val statusCode: Int?,
    val latencyMs: Long,
    val error: String? = null
)

/**
 * Centralized debugging and error monitoring hub for Pro Edu Virtual Smartphone OS.
 * Records real runtime exceptions, auth events, Firestore rejections, WebView errors,
 * and network probes without hiding failures.
 */
object ErrorMonitor {
    private const val MAX_LOGS = 250
    private const val MAX_NET_RECORDS = 100

    private val _logs = MutableStateFlow<List<DiagnosticLogEntry>>(emptyList())
    val logs: StateFlow<List<DiagnosticLogEntry>> = _logs.asStateFlow()

    private val _networkRequests = MutableStateFlow<List<NetworkRequestRecord>>(emptyList())
    val networkRequests: StateFlow<List<NetworkRequestRecord>> = _networkRequests.asStateFlow()

    private val _lastBannerError = MutableStateFlow<DiagnosticLogEntry?>(null)
    val lastBannerError: StateFlow<DiagnosticLogEntry?> = _lastBannerError.asStateFlow()

    fun logInfo(category: LogCategory, component: String, message: String) {
        append(
            DiagnosticLogEntry(
                severity = LogSeverity.INFO,
                category = category,
                component = component,
                message = message
            )
        )
    }

    fun logWarning(
        category: LogCategory,
        component: String,
        message: String,
        possibleCause: String = "",
        recommendedFix: String = ""
    ) {
        append(
            DiagnosticLogEntry(
                severity = LogSeverity.WARNING,
                category = category,
                component = component,
                message = message,
                possibleCause = possibleCause,
                recommendedFix = recommendedFix
            )
        )
    }

    fun logError(
        category: LogCategory,
        component: String,
        message: String,
        possibleCause: String = "Unexpected runtime or external service failure.",
        recommendedFix: String = "Inspect Diagnostics Center and retry when safe.",
        surfaceBanner: Boolean = false
    ) {
        val entry = DiagnosticLogEntry(
            severity = LogSeverity.ERROR,
            category = category,
            component = component,
            message = message,
            possibleCause = possibleCause,
            recommendedFix = recommendedFix
        )
        append(entry)
        if (surfaceBanner) {
            _lastBannerError.value = entry
        }
    }

    fun recordNetworkRequest(
        method: String,
        url: String,
        statusCode: Int?,
        latencyMs: Long,
        error: String? = null
    ) {
        val rec = NetworkRequestRecord(
            method = method,
            url = url,
            statusCode = statusCode,
            latencyMs = latencyMs,
            error = error
        )
        _networkRequests.update { (listOf(rec) + it).take(MAX_NET_RECORDS) }
        if (error != null) {
            logError(
                category = LogCategory.NETWORK,
                component = "HTTP Client",
                message = "$method $url failed: $error",
                possibleCause = "Network disconnected, DNS failure, TLS handshake issue, or remote endpoint rate limit.",
                recommendedFix = "Verify device internet access in Diagnostics Center and retry."
            )
        }
    }

    fun dismissBannerError() {
        _lastBannerError.value = null
    }

    fun clearLogs() {
        _logs.value = emptyList()
        _networkRequests.value = emptyList()
        _lastBannerError.value = null
    }

    private fun append(entry: DiagnosticLogEntry) {
        _logs.update { (listOf(entry) + it).take(MAX_LOGS) }
    }
}
