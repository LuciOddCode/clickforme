package com.example.autoclicker.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Persists the target crosshair position and selected [SpeedPreset] across sessions.
 */
class ClickPreferences(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun getTargetPosition(): ScreenBoundsClamper.Point? {
        if (!prefs.contains(KEY_TARGET_X) || !prefs.contains(KEY_TARGET_Y)) {
            return null
        }
        return ScreenBoundsClamper.Point(
            x = prefs.getInt(KEY_TARGET_X, 0),
            y = prefs.getInt(KEY_TARGET_Y, 0)
        )
    }

    fun saveTargetPosition(x: Int, y: Int) {
        prefs.edit()
            .putInt(KEY_TARGET_X, x)
            .putInt(KEY_TARGET_Y, y)
            .apply()
    }

    fun getSpeedPreset(): SpeedPreset {
        return SpeedPreset.fromNameOrDefault(prefs.getString(KEY_SPEED_PRESET, null))
    }

    fun saveSpeedPreset(preset: SpeedPreset) {
        prefs.edit()
            .putString(KEY_SPEED_PRESET, preset.name)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "click_for_me_prefs"
        private const val KEY_TARGET_X = "target_x"
        private const val KEY_TARGET_Y = "target_y"
        private const val KEY_SPEED_PRESET = "speed_preset"
    }
}

