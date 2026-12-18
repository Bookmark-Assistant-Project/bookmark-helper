package com.yunqian.bookmark.ui.util

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AppLogger {
    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())
    val logs: StateFlow<List<LogEntry>> = _logs
    private var logFile: File? = null
    private val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())

    data class LogEntry(
        val timestamp: Long = System.currentTimeMillis(),
        val level: String,
        val tag: String,
        val message: String
    )

    fun init(context: Context) {
        if (logFile != null) return
        logFile = File(context.cacheDir, "app_runtime.log")
        // Load existing logs from file
        try {
            if (logFile!!.exists()) {
                val lines = logFile!!.readLines()
                val entries = lines.mapNotNull { line ->
                    try {
                        val parts = line.split(" ", limit = 4)
                        if (parts.size >= 4) {
                            val ts = sdf.parse("${parts[0]} ${parts[1]}")?.time ?: System.currentTimeMillis()
                            LogEntry(ts, parts[2].removeSurrounding("[", "]"), parts[3].substringBefore(":"), parts[3].substringAfter(":").trim())
                        } else null
                    } catch (_: Exception) { null }
                }
                _logs.value = entries.takeLast(500)
            }
        } catch (_: Exception) { }
    }

    fun d(tag: String, message: String) { add(LogEntry(level = "DEBUG", tag = tag, message = message)) }
    fun i(tag: String, message: String) { add(LogEntry(level = "INFO", tag = tag, message = message)) }
    fun w(tag: String, message: String) { add(LogEntry(level = "WARN", tag = tag, message = message)) }
    fun e(tag: String, message: String) { add(LogEntry(level = "ERROR", tag = tag, message = message)) }

    private fun add(entry: LogEntry) {
        _logs.update { current ->
            val updated = current.toMutableList()
            updated.add(entry)
            if (updated.size > 500) updated.removeAt(0)
            updated
        }
        // Persist to file
        try {
            logFile?.appendText("${sdf.format(Date(entry.timestamp))} [${entry.level}] ${entry.tag}: ${entry.message}\n")
        } catch (_: Exception) { }
    }

    fun clear() {
        _logs.value = emptyList()
        try { logFile?.delete() } catch (_: Exception) { }
    }

    fun exportLogs(): String {
        return _logs.value.joinToString("\n") {
            "${sdf.format(Date(it.timestamp))} [${it.level}] ${it.tag}: ${it.message}"
        }
    }
}
