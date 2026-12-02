package com.example.autoclicker.util

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.provider.Settings

/**
 * Helpers for checking whether our AccessibilityService is enabled in system settings.
 */
object AccessibilityServiceUtils {

    /**
     * Checks whether [serviceClass] is enabled by parsing [Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES]
     * as a colon-separated list of flattened [ComponentName] entries.
     */
    fun isServiceEnabled(
        context: Context,
        serviceClass: Class<out AccessibilityService>
    ): Boolean {
        val enabledServicesSetting = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )
        val expectedComponent = ComponentName(context, serviceClass)
        return isComponentEnabledInSetting(enabledServicesSetting, expectedComponent)
    }

    /**
     * Pure helper that compares each colon-separated entry via [ComponentName.unflattenFromString]
     * against [expectedComponent] rather than using naive substring matching.
     */
    internal fun isComponentEnabledInSetting(
        enabledServicesSetting: String?,
        expectedComponent: ComponentName
    ): Boolean {
        if (enabledServicesSetting.isNullOrBlank()) {
            return false
        }
        return enabledServicesSetting
            .split(':')
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { ComponentName.unflattenFromString(it) }
            .any { it == expectedComponent }
    }
}

