package com.rakshak.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsStore by preferencesDataStore(
    name = "rakshak_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

data class RakshakSettings(
    val monitoring: Boolean = false,
    val sensitivity: String = "Medium",
    val impactCountdown: Int = 30,
    val detectFreeFall: Boolean = true,
    val detectImpact: Boolean = false,
    val detectCrash: Boolean = false,
    val locationInterval: Int = 60,
    val testMode: Boolean = false,
    val emergencyNumber: String = "112",
    val simSubscriptionId: Int = -1,
)

class PreferencesRepository(private val context: Context) {
    val settings: Flow<RakshakSettings> = context.settingsStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { p ->
        RakshakSettings(
            monitoring = p[Keys.MONITORING] ?: false,
            sensitivity = p[Keys.SENSITIVITY]?.takeIf { it in setOf("Low", "Medium", "High") } ?: "Medium",
            impactCountdown = p[Keys.COUNTDOWN]?.takeIf { it in setOf(15, 30, 45) } ?: 30,
            detectFreeFall = p[Keys.FREE_FALL] ?: true,
            detectImpact = p[Keys.IMPACT] ?: false,
            detectCrash = p[Keys.CRASH] ?: false,
            locationInterval = p[Keys.LOCATION_INTERVAL]?.takeIf { it in setOf(60, 120, 300) } ?: 60,
            testMode = p[Keys.TEST_MODE] ?: false,
            emergencyNumber = p[Keys.EMERGENCY_NUMBER]?.takeIf { it in setOf("112", "108") } ?: "112",
            simSubscriptionId = p[Keys.SIM] ?: -1,
        )
    }

    suspend fun setMonitoring(value: Boolean) = context.settingsStore.edit { it[Keys.MONITORING] = value }
    suspend fun setSensitivity(value: String) = context.settingsStore.edit { it[Keys.SENSITIVITY] = value }
    suspend fun setImpactCountdown(value: Int) = context.settingsStore.edit { it[Keys.COUNTDOWN] = value }
    suspend fun setFreeFall(value: Boolean) = context.settingsStore.edit { it[Keys.FREE_FALL] = value }
    suspend fun setImpact(value: Boolean) = context.settingsStore.edit { it[Keys.IMPACT] = value }
    suspend fun setCrash(value: Boolean) = context.settingsStore.edit { it[Keys.CRASH] = value }
    suspend fun setLocationInterval(value: Int) = context.settingsStore.edit { it[Keys.LOCATION_INTERVAL] = value }
    suspend fun setTestMode(value: Boolean) = context.settingsStore.edit { it[Keys.TEST_MODE] = value }
    suspend fun setEmergencyNumber(value: String) = context.settingsStore.edit { it[Keys.EMERGENCY_NUMBER] = value }
    suspend fun setSim(value: Int) = context.settingsStore.edit { it[Keys.SIM] = value }
    suspend fun setHeartbeat(value: Long = System.currentTimeMillis()) = context.settingsStore.edit { it[Keys.HEARTBEAT] = value }
    val heartbeat: Flow<Long> = context.settingsStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { it[Keys.HEARTBEAT] ?: 0L }

    private object Keys {
        val MONITORING = booleanPreferencesKey("monitoring")
        val SENSITIVITY = stringPreferencesKey("sensitivity")
        val COUNTDOWN = intPreferencesKey("impact_countdown")
        val FREE_FALL = booleanPreferencesKey("free_fall")
        val IMPACT = booleanPreferencesKey("impact")
        val CRASH = booleanPreferencesKey("crash")
        val LOCATION_INTERVAL = intPreferencesKey("location_interval")
        val TEST_MODE = booleanPreferencesKey("test_mode")
        val EMERGENCY_NUMBER = stringPreferencesKey("emergency_number")
        val SIM = intPreferencesKey("sim")
        val HEARTBEAT = longPreferencesKey("monitoring_heartbeat")
    }
}
