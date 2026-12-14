package com.rakshak.alerts

import java.util.concurrent.ConcurrentHashMap

data class SmsPartProgress(val total: Int, var sentOk: Int = 0, var sentFail: Int = 0, var delivered: Int = 0)

object SmsPartTracker {
    private val rows = ConcurrentHashMap<Long, SmsPartProgress>()

    fun begin(rowId: Long, parts: Int) {
        rows[rowId] = SmsPartProgress(total = parts.coerceAtLeast(1))
    }

    @Synchronized
    fun onSent(rowId: Long, ok: Boolean): String? {
        val progress = rows[rowId] ?: return if (ok) "Sent" else "Failed: check SIM service or balance"
        if (ok) progress.sentOk++ else progress.sentFail++
        return when {
            progress.sentFail > 0 && progress.sentOk + progress.sentFail >= progress.total ->
                "Failed: check SIM service or balance"
            progress.sentOk >= progress.total -> "Sent"
            else -> "Sending"
        }
    }

    @Synchronized
    fun onDelivered(rowId: Long, ok: Boolean): String? {
        val progress = rows[rowId] ?: return if (ok) "Delivered" else null
        if (ok) progress.delivered++
        return when {
            progress.sentFail > 0 -> "Failed: check SIM service or balance"
            progress.delivered >= progress.total -> {
                rows.remove(rowId)
                "Delivered"
            }
            progress.sentOk >= progress.total -> "Sent"
            else -> "Sending"
        }
    }
}
