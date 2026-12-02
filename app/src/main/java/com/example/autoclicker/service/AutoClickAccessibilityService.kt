package com.example.autoclicker.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Path
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.example.autoclicker.BuildConfig
import com.example.autoclicker.R
import com.example.autoclicker.overlay.OverlayController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * AccessibilityService that automatically shows/hides the floating overlay for [BuildConfig.TARGET_PACKAGE_NAME]
 * and executes callback-driven single-point tap gestures.
 */
class AutoClickAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val engineState = ClickEngineState()

    private lateinit var overlayController: OverlayController

    private val _isClicking = MutableStateFlow(false)
    val isClicking: StateFlow<Boolean> = _isClicking.asStateFlow()

    private var hideDebounceJob: Job? = null
    private var nextTapJob: Job? = null
    private var gestureInFlight = false
    private var screenOffReceiverRegistered = false

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                hideAndStop()
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        overlayController = OverlayController(
            context = this,
            onToggleClicking = { toggleClicking() }
        )
        registerReceiver(screenOffReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF))
        ContextCompat.registerReceiver(
            this,
            screenOffReceiver,
            IntentFilter(Intent.ACTION_SCREEN_OFF),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        screenOffReceiverRegistered = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return
        }

        val eventPackage = event.packageName?.toString()
        val action = WindowEventFilter.evaluate(
            eventPackage = eventPackage,
            targetPackage = BuildConfig.TARGET_PACKAGE_NAME,
            ownPackage = packageName,
            activeImePackages = getActiveImePackages()
        )

        when (action) {
            WindowAction.SHOW -> {
                hideDebounceJob?.cancel()
                hideDebounceJob = null
                overlayController.show()
                overlayController.setClickingState(_isClicking.value)
            }

            WindowAction.SCHEDULE_HIDE -> {
                if (hideDebounceJob?.isActive == true) {
                    return
                }
                hideDebounceJob = serviceScope.launch {
                    delay(HIDE_DEBOUNCE_MS)
                    hideAndStop()
                }
            }

            WindowAction.IGNORE -> Unit
        }
    }

    override fun onInterrupt() {
        hideAndStop()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        hideAndStop()
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        hideAndStop()
        if (screenOffReceiverRegistered) {
            try {
                unregisterReceiver(screenOffReceiver)
            } catch (_: IllegalArgumentException) {
                // Receiver was already unregistered.
            }
            screenOffReceiverRegistered = false
        }
        serviceScope.cancel()
        instance = null
        super.onDestroy()
    }

    fun toggleClicking() {
        if (_isClicking.value) {
            stopClicking()
        } else {
            startClicking()
        }
    }

    fun startClicking() {
        if (_isClicking.value) {
            return
        }
        engineState.reset()
        _isClicking.value = true
        if (::overlayController.isInitialized) {
            overlayController.setClickingState(true)
        }
        dispatchNextTap()
    }

    fun stopClicking() {
        _isClicking.value = false
        nextTapJob?.cancel()
        nextTapJob = null
        gestureInFlight = false
        engineState.reset()
        if (::overlayController.isInitialized) {
            overlayController.setClickingState(false)
        }
    }

    /**
     * Dispatches a single-point tap gesture and schedules the next tap only after
     * [GestureResultCallback] reports completion or cancellation.
     */
    fun performTap(x: Float, y: Float, durationMs: Long = DEFAULT_TAP_DURATION_MS) {
        if (gestureInFlight || !_isClicking.value) {
            return
        }

        val path = Path().apply {
            moveTo(x, y)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs)
        val gesture = GestureDescription.Builder()
            .addStroke(stroke)
            .build()

        gestureInFlight = true
        val callback = object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                gestureInFlight = false
                engineState.onTapCompleted()
                scheduleNextTapIfRunning()
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                handleTapFailure()
            }
        }

        val dispatched = dispatchGesture(gesture, callback, null)
        if (!dispatched) {
            handleTapFailure()
        }
    }

    private fun handleTapFailure() {
        gestureInFlight = false
        val shouldAutoStop = engineState.onTapFailed()
        if (shouldAutoStop) {
            stopClicking()
            Toast.makeText(
                this,
                getString(R.string.auto_stopped_failures),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        scheduleNextTapIfRunning()
    }

    private fun scheduleNextTapIfRunning() {
        if (!_isClicking.value) {
            return
        }
        val intervalMs = overlayController.getIntervalMs()
        nextTapJob?.cancel()
        nextTapJob = serviceScope.launch {
            delay(intervalMs)
            dispatchNextTap()
        }
    }

    private fun dispatchNextTap() {
        if (!_isClicking.value || !::overlayController.isInitialized) {
            return
        }
        val point = overlayController.getTargetScreenPoint()
        if (point == null) {
            stopClicking()
            return
        }
        performTap(point.x, point.y)
    }

    private fun hideAndStop() {
        hideDebounceJob?.cancel()
        hideDebounceJob = null
        stopClicking()
        if (::overlayController.isInitialized) {
            overlayController.hide()
        }
    }

    private fun getActiveImePackages(): Set<String> {
        val packages = mutableSetOf<String>()
        val imm = getSystemService(InputMethodManager::class.java)
        imm?.enabledInputMethodList?.forEach { info ->
            packages.add(info.packageName)
        }
        val defaultIme = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.DEFAULT_INPUT_METHOD
        )
        if (!defaultIme.isNullOrBlank()) {
            ComponentName.unflattenFromString(defaultIme)?.packageName?.let { pkg ->
                packages.add(pkg)
            }
        }
        return packages
    }

    companion object {
        private const val HIDE_DEBOUNCE_MS = 300L
        private const val DEFAULT_TAP_DURATION_MS = 10L

        @Volatile
        var instance: AutoClickAccessibilityService? = null
            private set
    }
}

