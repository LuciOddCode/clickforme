package com.example.autoclicker.service

/**
 * Action decided for an incoming TYPE_WINDOW_STATE_CHANGED event.
 */
enum class WindowAction {
    SHOW,
    SCHEDULE_HIDE,
    IGNORE
}

/**
 * Pure filter for window-state events so system UI, keyboards, and our own app
 * do not accidentally hide the floating overlay.
 */
object WindowEventFilter {

    private const val SYSTEM_UI_PACKAGE = "com.android.systemui"

    fun evaluate(
        eventPackage: String?,
        targetPackage: String,
        ownPackage: String,
        activeImePackages: Set<String>
    ): WindowAction {
        if (eventPackage.isNullOrBlank()) {
            return WindowAction.IGNORE
        }
        if (eventPackage == ownPackage ||
            eventPackage == SYSTEM_UI_PACKAGE ||
            eventPackage in activeImePackages
        ) {
            return WindowAction.IGNORE
        }
        return if (eventPackage == targetPackage) {
            WindowAction.SHOW
        } else {
            WindowAction.SCHEDULE_HIDE
        }
    }
}

