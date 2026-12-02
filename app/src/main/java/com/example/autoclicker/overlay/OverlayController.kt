package com.example.autoclicker.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.graphics.PointF
import android.os.Build
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.core.content.ContextCompat
import com.example.autoclicker.R
import com.example.autoclicker.data.ClickPreferences
import com.example.autoclicker.data.ScreenBoundsClamper
import com.example.autoclicker.data.SpeedPreset
import com.example.autoclicker.databinding.OverlayControlsBinding
import com.example.autoclicker.databinding.OverlayTargetBinding
import kotlin.math.abs

/**
 * Manages the floating target crosshair and Start/Stop control pill via [WindowManager].
 */
class OverlayController(
    context: Context,
    private val onToggleClicking: () -> Unit
) {

    private val themedContext = ContextThemeWrapper(context, R.style.Theme_ClickForMe)
    private val windowManager = context.getSystemService(WindowManager::class.java)
    private val prefs = ClickPreferences(context)

    private var targetBinding: OverlayTargetBinding? = null
    private var controlsBinding: OverlayControlsBinding? = null
    private var targetParams: WindowManager.LayoutParams? = null
    private var controlsParams: WindowManager.LayoutParams? = null

    private var isShowing = false
    private var currentSpeed: SpeedPreset = prefs.getSpeedPreset()

    fun show() {
        if (isShowing || !Settings.canDrawOverlays(themedContext) || windowManager == null) {
            return
        }

        val inflater = LayoutInflater.from(themedContext)
        val tBinding = OverlayTargetBinding.inflate(inflater)
        val cBinding = OverlayControlsBinding.inflate(inflater)

        val (screenW, screenH) = getScreenDimensions()
        val crosshairSizePx = dpToPx(TARGET_SIZE_DP)
        val savedTarget = prefs.getTargetPosition()
        val initialTarget = if (savedTarget != null) {
            ScreenBoundsClamper.clamp(
                x = savedTarget.x,
                y = savedTarget.y,
                viewWidth = crosshairSizePx,
                viewHeight = crosshairSizePx,
                screenWidth = screenW,
                screenHeight = screenH
            )
        } else {
            ScreenBoundsClamper.centered(
                viewWidth = crosshairSizePx,
                viewHeight = crosshairSizePx,
                screenWidth = screenW,
                screenHeight = screenH
            )
        }

        val tParams = createBaseLayoutParams().apply {
            x = initialTarget.x
            y = initialTarget.y
        }

        val cParams = createBaseLayoutParams().apply {
            x = dpToPx(CONTROLS_DEFAULT_MARGIN_DP)
            y = (screenH * CONTROLS_DEFAULT_Y_RATIO).toInt()
        }

        attachTargetDragListener(tBinding.targetRoot, tParams)
        attachControlsListeners(cBinding, cParams)
        updateSpeedButton(cBinding)

        try {
            windowManager.addView(tBinding.root, tParams)
            windowManager.addView(cBinding.root, cParams)
            targetBinding = tBinding
            controlsBinding = cBinding
            targetParams = tParams
            controlsParams = cParams
            isShowing = true
        } catch (_: WindowManager.BadTokenException) {
            safeRemoveView(tBinding.root)
            safeRemoveView(cBinding.root)
        } catch (_: SecurityException) {
            safeRemoveView(tBinding.root)
            safeRemoveView(cBinding.root)
        }
    }

    fun hide() {
        if (!isShowing) {
            return
        }
        safeRemoveView(targetBinding?.root)
        safeRemoveView(controlsBinding?.root)
        targetBinding = null
        controlsBinding = null
        targetParams = null
        controlsParams = null
        isShowing = false
    }

    /**
     * Switches the crosshair between draggable and touch-passthrough (`FLAG_NOT_TOUCHABLE`),
     * and updates the Start/Stop button appearance.
     */
    fun setClickingState(isClicking: Boolean) {
        val tBinding = targetBinding ?: return
        val tParams = targetParams ?: return
        val cBinding = controlsBinding ?: return

        if (isClicking) {
            tParams.flags = tParams.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            tBinding.targetRoot.setBackgroundResource(R.drawable.bg_target_crosshair_active)
            cBinding.btnStartStop.setText(R.string.overlay_stop)
            cBinding.btnStartStop.setBackgroundColor(
                ContextCompat.getColor(themedContext, R.color.red_stop)
            )
        } else {
            tParams.flags = tParams.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            tBinding.targetRoot.setBackgroundResource(R.drawable.bg_target_crosshair)
            cBinding.btnStartStop.setText(R.string.overlay_start)
            cBinding.btnStartStop.setBackgroundColor(
                ContextCompat.getColor(themedContext, R.color.green_ready)
            )
        }

        if (isShowing && tBinding.root.isAttachedToWindow) {
            try {
                windowManager?.updateViewLayout(tBinding.root, tParams)
            } catch (_: IllegalArgumentException) {
                // View was detached concurrently.
            }
        }
    }

    fun getIntervalMs(): Long = currentSpeed.intervalMs

    /**
     * Returns the exact raw screen coordinates of the crosshair center.
     */
    fun getTargetScreenPoint(): PointF? {
        val root = targetBinding?.root ?: return null
        if (!isShowing || !root.isAttachedToWindow) {
            return null
        }
        val location = IntArray(2)
        root.getLocationOnScreen(location)
        val centerX = location[0] + root.width / 2f
        val centerY = location[1] + root.height / 2f
        return PointF(centerX, centerY)
    }

    private fun createBaseLayoutParams(): WindowManager.LayoutParams {
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachTargetDragListener(
        view: View,
        params: WindowManager.LayoutParams
    ) {
        var startX = 0
        var startY = 0
        var touchStartX = 0f
        var touchStartY = 0f

        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchStartX = event.rawX
                    touchStartY = event.rawY
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val (screenW, screenH) = getScreenDimensions()
                    val clamped = ScreenBoundsClamper.clamp(
                        x = startX + (event.rawX - touchStartX).toInt(),
                        y = startY + (event.rawY - touchStartY).toInt(),
                        viewWidth = v.width,
                        viewHeight = v.height,
                        screenWidth = screenW,
                        screenHeight = screenH
                    )
                    params.x = clamped.x
                    params.y = clamped.y
                    updateLayoutSafely(v, params)
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    prefs.saveTargetPosition(params.x, params.y)
                    true
                }

                else -> false
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachControlsListeners(
        binding: OverlayControlsBinding,
        params: WindowManager.LayoutParams
    ) {
        binding.btnStartStop.setOnClickListener {
            onToggleClicking()
        }

        binding.btnSpeed.setOnClickListener {
            currentSpeed = currentSpeed.next()
            prefs.saveSpeedPreset(currentSpeed)
            updateSpeedButton(binding)
        }

        var startX = 0
        var startY = 0
        var touchStartX = 0f
        var touchStartY = 0f
        var isDragging = false
        val touchSlopPx = dpToPx(DRAG_SLOP_DP)

        binding.dragHandle.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchStartX = event.rawX
                    touchStartY = event.rawY
                    isDragging = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - touchStartX
                    val dy = event.rawY - touchStartY
                    if (!isDragging && (abs(dx) > touchSlopPx || abs(dy) > touchSlopPx)) {
                        isDragging = true
                    }
                    if (isDragging) {
                        val (screenW, screenH) = getScreenDimensions()
                        val clamped = ScreenBoundsClamper.clamp(
                            x = startX + dx.toInt(),
                            y = startY + dy.toInt(),
                            viewWidth = binding.root.width,
                            viewHeight = binding.root.height,
                            screenWidth = screenW,
                            screenHeight = screenH
                        )
                        params.x = clamped.x
                        params.y = clamped.y
                        updateLayoutSafely(binding.root, params)
                    }
                    true
                }

                else -> false
            }
        }
    }

    private fun updateSpeedButton(binding: OverlayControlsBinding) {
        binding.btnSpeed.setText(currentSpeed.labelResId)
    }

    private fun updateLayoutSafely(view: View, params: WindowManager.LayoutParams) {
        if (!isShowing || !view.isAttachedToWindow) {
            return
        }
        try {
            windowManager?.updateViewLayout(view, params)
        } catch (_: IllegalArgumentException) {
            // View was detached concurrently.
        }
    }

    private fun safeRemoveView(view: View?) {
        if (view != null && view.isAttachedToWindow) {
            try {
                windowManager?.removeViewImmediate(view)
            } catch (_: IllegalArgumentException) {
                // Already removed.
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun getScreenDimensions(): Pair<Int, Int> {
        val wm = windowManager ?: return 1080 to 1920
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            val metrics = DisplayMetrics()
            wm.defaultDisplay.getRealMetrics(metrics)
            metrics.widthPixels to metrics.heightPixels
        }
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * themedContext.resources.displayMetrics.density).toInt()
    }

    companion object {
        private const val TARGET_SIZE_DP = 56
        private const val CONTROLS_DEFAULT_MARGIN_DP = 16
        private const val CONTROLS_DEFAULT_Y_RATIO = 0.2f
        private const val DRAG_SLOP_DP = 6
    }
}

