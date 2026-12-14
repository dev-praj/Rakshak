package com.rakshak.monitoring

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object RakshakLog {
    @Volatile private var logFile: File? = null
    private val lock = Any()

    fun attach(context: Context) {
        logFile = File(context.filesDir, "rakshak-events.log")
    }

    fun service(message: String) = write("Rakshak/Service", message)
    fun detector(message: String) = write("Rakshak/Detector", message)
    fun alert(message: String) = write("Rakshak/Alert", message)
    fun error(tag: String, message: String, error: Throwable) {
        runCatching { Log.e(tag, message, error) }
        append("$tag ERROR $message ${error.javaClass.simpleName}: ${error.message}")
    }

    fun exportIntent(context: Context): Intent? {
        val file = logFile ?: File(context.filesDir, "rakshak-events.log")
        if (!file.exists()) return null
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Rakshak event log")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun write(tag: String, message: String) {
        runCatching { Log.i(tag, message) }
        append("$tag $message")
    }

    private fun append(line: String) {
        val file = logFile ?: return
        val stamp = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
        synchronized(lock) {
            runCatching {
                file.appendText("$stamp $line\n")
                if (file.length() > 120 * 1024) {
                    val kept = file.readBytes().let { bytes ->
                        bytes.copyOfRange((bytes.size - 80 * 1024).coerceAtLeast(0), bytes.size)
                    }
                    file.writeBytes(kept)
                }
            }
        }
    }
}
