package com.example.capture

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.example.service.VanFlowAccessibilityService
import com.example.system.CapturePurpose
import com.example.system.FloatingToolMode
import com.example.system.OverlayBridge

object ScreenCaptureCoordinator {

    private val mainHandler = Handler(Looper.getMainLooper())

    tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    fun launchCapture(
        context: Context,
        purpose: CapturePurpose,
        minimizeCurrentApp: Boolean = false,
        forceMediaProjection: Boolean = false
    ) {
        val appContext = context.applicationContext
        OverlayBridge.pendingCapturePurpose = purpose

        if (minimizeCurrentApp) {
            context.findActivity()?.moveTaskToBack(true)
        }

        val a11y = VanFlowAccessibilityService.instance
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (a11y != null) {
                OverlayBridge.setActiveTool(FloatingToolMode.NONE)
                OverlayBridge.setCapturingScreen(true)
                val waitMs = if (minimizeCurrentApp) 360L else 180L
                mainHandler.postDelayed({
                    val activeA11y = VanFlowAccessibilityService.instance
                    if (activeA11y == null) {
                        ScreenCaptureActivity.launch(appContext, purpose)
                        return@postDelayed
                    }
                    activeA11y.captureScreenSilently { bitmap ->
                        if (bitmap != null) {
                            OverlayBridge.setCapturedScreenBitmap(bitmap)
                            OverlayBridge.setCapturingScreen(false)
                            OverlayBridge.setActiveTool(targetModeFor(purpose))
                        } else {
                            // DRM / system restriction fallback to MediaProjection single frame
                            ScreenCaptureActivity.launch(appContext, purpose)
                        }
                    }
                }, waitMs)
                return
            }

            if (!forceMediaProjection && !OverlayBridge.preferMediaProjectionThisSession) {
                val delayMs = if (minimizeCurrentApp) 250L else 0L
                if (delayMs > 0L) {
                    mainHandler.postDelayed({
                        OverlayBridge.setActiveTool(FloatingToolMode.CAPTURE_PERMISSION_GUIDE)
                    }, delayMs)
                } else {
                    OverlayBridge.setActiveTool(FloatingToolMode.CAPTURE_PERMISSION_GUIDE)
                }
                return
            }
        }

        val fallbackDelay = if (minimizeCurrentApp) 280L else 80L
        mainHandler.postDelayed({
            ScreenCaptureActivity.launch(appContext, purpose)
        }, fallbackDelay)
    }

    fun targetModeFor(purpose: CapturePurpose): FloatingToolMode {
        return when (purpose) {
            CapturePurpose.CROP_TO_AI -> FloatingToolMode.CROP_TO_AI
            CapturePurpose.CROP_TO_TRANSLATE -> FloatingToolMode.CROP_TO_TRANSLATE
            CapturePurpose.CROP_TO_SEARCH -> FloatingToolMode.CROP_TO_SEARCH
            CapturePurpose.COLOR_PICKER -> FloatingToolMode.COLOR_PICKER
        }
    }
}
