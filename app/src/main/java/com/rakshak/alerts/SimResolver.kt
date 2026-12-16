package com.rakshak.alerts

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import androidx.core.content.ContextCompat
import com.rakshak.RakshakApplication
import com.rakshak.monitoring.RakshakLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext

object SimResolver {
    fun subscriptionId(context: Context, savedId: Int): Int {
        val defaultId = runCatching { SubscriptionManager.getDefaultSmsSubscriptionId() }.getOrDefault(-1)
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            return if (savedId >= 0) savedId else defaultId
        }
        val active = runCatching {
            context.getSystemService(SubscriptionManager::class.java).activeSubscriptionInfoList.orEmpty()
        }.getOrDefault(emptyList())
        if (savedId >= 0 && active.any { it.subscriptionId == savedId }) return savedId
        if (savedId >= 0) {
            RakshakLog.alert("Saved SIM $savedId is gone; using default SMS SIM $defaultId")
        }
        return if (defaultId >= 0) defaultId else (active.firstOrNull()?.subscriptionId ?: -1)
    }

    fun carrierName(context: Context, savedId: Int): String {
        if (savedId < 0) return "System default SMS SIM"
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            return "Selected SIM"
        }
        val info = runCatching {
            context.getSystemService(SubscriptionManager::class.java).activeSubscriptionInfoList.orEmpty()
                .firstOrNull { it.subscriptionId == savedId }
        }.getOrNull()
        val name = info?.carrierName?.toString()?.ifBlank { info.displayName?.toString() }
        return name ?: "Saved SIM was removed. Using default SMS SIM."
    }

    fun smsManager(context: Context, savedId: Int): SmsManager {
        val id = subscriptionId(context, savedId)
        return if (id >= 0 && Build.VERSION.SDK_INT >= 31) SmsManager.getSmsManagerForSubscriptionId(id)
        else if (Build.VERSION.SDK_INT >= 31) context.getSystemService(SmsManager::class.java)
        else @Suppress("DEPRECATION") SmsManager.getDefault()
    }

    suspend fun persistIfChanged(context: Context, savedId: Int): Int = withContext(Dispatchers.IO) {
        val resolved = subscriptionId(context, savedId)
        if (savedId >= 0 && resolved != savedId) {
            try {
                (context.applicationContext as RakshakApplication).preferences.setSim(-1)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                RakshakLog.error("Rakshak/Alert", "Could not persist resolved SMS SIM", error)
            }
        }
        resolved
    }
}
