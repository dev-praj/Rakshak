package com.rakshak.monitoring

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

object SafeServiceStarter {
    fun startForegroundService(
        context: Context,
        intent: Intent,
        reason: String,
        onFailure: () -> Unit,
    ): Boolean {
        val started = safeRun(
            tag = "Rakshak/Service",
            message = "Foreground service start failed: $reason",
            fallback = false,
        ) {
            ContextCompat.startForegroundService(context, intent)
            true
        }
        if (!started) {
            safeRun(
                tag = "Rakshak/Service",
                message = "Foreground service failure recovery failed: $reason",
                fallback = Unit,
                block = onFailure,
            )
        }
        return started
    }
}
