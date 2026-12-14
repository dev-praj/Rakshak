package com.rakshak.alerts

import com.rakshak.detection.TriggerType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AlertUiState(
    val active: Boolean = false,
    val type: TriggerType = TriggerType.FREE_FALL,
    val secondsRemaining: Int = 10,
    val dryRun: Boolean = false,
    val previewText: String? = null,
    val complete: Boolean = false,
    val followUpActive: Boolean = false,
    val dialNumber: String? = null,
)

object AlertState {
    private val mutable = MutableStateFlow(AlertUiState())
    val state = mutable.asStateFlow()
    fun update(value: AlertUiState) { mutable.value = value }
}
