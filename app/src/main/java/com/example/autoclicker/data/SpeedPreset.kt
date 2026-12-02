package com.example.autoclicker.data

import androidx.annotation.StringRes
import com.example.autoclicker.R

/**
 * Plain-English click speed presets persisted in SharedPreferences.
 */
enum class SpeedPreset(
    val intervalMs: Long,
    @StringRes val labelResId: Int
) {
    NORMAL(150L, R.string.speed_normal),
    FAST(60L, R.string.speed_fast),
    TURBO(25L, R.string.speed_turbo);

    fun next(): SpeedPreset {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }

    companion object {
        fun fromNameOrDefault(name: String?): SpeedPreset {
            return entries.firstOrNull { it.name == name } ?: NORMAL
        }
    }
}

