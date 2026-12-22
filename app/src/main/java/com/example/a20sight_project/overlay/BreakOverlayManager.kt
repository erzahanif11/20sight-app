package com.example.a20sight_project.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager

class BreakOverlayManager(
    private val context: Context,
    private val onStartBreakClick: () -> Unit,
    private val onSkipBreakClick: () -> Unit
) {
    private val windowManager =
        context.applicationContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var overlayView: BreakOverlayView? = null

    fun canDrawOverlays(): Boolean = Settings.canDrawOverlays(context)

    fun isShowing(): Boolean = overlayView != null

    /**
     * Shows or updates the full-screen break overlay.
     * Returns true if the overlay is currently visible, false if overlay permission is missing
     * or window attachment failed.
     */
    fun showOrUpdate(
        remainingSeconds: Int,
        totalSeconds: Int,
        waitingToStart: Boolean
    ): Boolean {
        if (!canDrawOverlays()) {
            dismiss()
            return false
        }

        val current = overlayView
        if (current != null) {
            current.update(remainingSeconds, totalSeconds, waitingToStart)
            return true
        }

        val view = BreakOverlayView(
            context = context.applicationContext,
            onStartBreakClick = onStartBreakClick,
            onSkipBreakClick = onSkipBreakClick
        )
        view.update(remainingSeconds, totalSeconds, waitingToStart)

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            // Do NOT set FLAG_NOT_FOCUSABLE so KEYCODE_BACK is captured and blocked
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        val added = runCatching {
            windowManager.addView(view, layoutParams)
            view.requestFocus()
        }.isSuccess

        if (added) {
            overlayView = view
        }
        return added
    }

    fun dismiss() {
        val view = overlayView ?: return
        overlayView = null
        runCatching {
            windowManager.removeView(view)
        }
    }
}
