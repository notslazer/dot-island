package com.nothing.island.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

data class CalibrationSettings(
    val serviceEnabled: Boolean = DEFAULT_SERVICE_ENABLED,
    val verticalOffsetDp: Int = DEFAULT_VERTICAL_OFFSET_DP,
    val cutoutPaddingPx: Int = DEFAULT_CUTOUT_PADDING_PX,
) {
    companion object {
        const val DEFAULT_SERVICE_ENABLED = true
        const val DEFAULT_VERTICAL_OFFSET_DP = 4
        const val DEFAULT_CUTOUT_PADDING_PX = 12
        const val MIN_VERTICAL_OFFSET_DP = -12
        const val MAX_VERTICAL_OFFSET_DP = 24
        const val MIN_CUTOUT_PADDING_PX = 4
        const val MAX_CUTOUT_PADDING_PX = 28
    }
}

class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun currentSettings(): CalibrationSettings = CalibrationSettings(
        serviceEnabled = prefs.getBoolean(KEY_SERVICE_ENABLED, CalibrationSettings.DEFAULT_SERVICE_ENABLED),
        verticalOffsetDp = prefs.getInt(KEY_VERTICAL_OFFSET, CalibrationSettings.DEFAULT_VERTICAL_OFFSET_DP),
        cutoutPaddingPx = prefs.getInt(KEY_CUTOUT_PADDING, CalibrationSettings.DEFAULT_CUTOUT_PADDING_PX),
    )

    fun setServiceEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SERVICE_ENABLED, enabled).apply()
    }

    fun setVerticalOffsetDp(offsetDp: Int) {
        val clamped = offsetDp.coerceIn(
            CalibrationSettings.MIN_VERTICAL_OFFSET_DP,
            CalibrationSettings.MAX_VERTICAL_OFFSET_DP,
        )
        prefs.edit().putInt(KEY_VERTICAL_OFFSET, clamped).apply()
    }

    fun setCutoutPaddingPx(paddingPx: Int) {
        val clamped = paddingPx.coerceIn(
            CalibrationSettings.MIN_CUTOUT_PADDING_PX,
            CalibrationSettings.MAX_CUTOUT_PADDING_PX,
        )
        prefs.edit().putInt(KEY_CUTOUT_PADDING, clamped).apply()
    }

    fun resetCalibration() {
        prefs.edit()
            .putInt(KEY_VERTICAL_OFFSET, CalibrationSettings.DEFAULT_VERTICAL_OFFSET_DP)
            .putInt(KEY_CUTOUT_PADDING, CalibrationSettings.DEFAULT_CUTOUT_PADDING_PX)
            .apply()
    }

    val settingsFlow: Flow<CalibrationSettings> = callbackFlow {
        trySend(currentSettings())
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            trySend(currentSettings())
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        awaitClose {
            prefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }.distinctUntilChanged()

    companion object {
        private const val PREFS_NAME = "dot_island_prefs"
        private const val KEY_SERVICE_ENABLED = "service_enabled"
        private const val KEY_VERTICAL_OFFSET = "vertical_offset"
        private const val KEY_CUTOUT_PADDING = "cutout_padding"
    }
}
