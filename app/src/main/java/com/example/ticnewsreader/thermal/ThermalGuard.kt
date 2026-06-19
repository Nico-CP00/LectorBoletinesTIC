package com.example.ticnewsreader.thermal

import android.content.Context
import android.os.Build
import android.os.PowerManager

// Interfaces with the Android Dynamic Performance Framework (ADPF).
// Monitors the System-on-Chip (SoC) thermal state to prevent
// sustained CPU/modem load from overheating the device during
// the nightly download window.
class ThermalGuard(context: Context) {

    private val powerManager =
        context.getSystemService(Context.POWER_SERVICE) as PowerManager

    fun shouldRetryForThermalPressure(): Boolean {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                // getThermalHeadroom(30) predicts the SoC thermal state 30 seconds
                // into the future. A value >= 0.8f means the chip is approaching
                // severe throttling — we abort now to allow passive heat dissipation.
                val forecast = powerManager.getThermalHeadroom(30)
                !forecast.isNaN() && forecast >= THERMAL_RETRY_THRESHOLD
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                // Fallback for Android 10-11: use current thermal status directly.
                powerManager.currentThermalStatus >= PowerManager.THERMAL_STATUS_SEVERE
            }
            else -> false
        }
    }

    companion object {
        private const val THERMAL_RETRY_THRESHOLD = 0.8f
    }
}