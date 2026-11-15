package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Bitmap
import android.graphics.Path
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import androidx.annotation.RequiresApi
import com.example.system.ClickTargetPoint
import com.example.system.OverlayBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "VanFlowA11y"

class VanFlowAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var clickerJob: Job? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        OverlayBridge.setAccessibilityConnected(true)
        observeAutoClicker()
        Log.d(TAG, "VanFlowAccessibilityService connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Not inspecting window text content; gestures & global actions only.
    }

    override fun onInterrupt() {
        OverlayBridge.setAutoClickerRunning(false)
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        OverlayBridge.setAccessibilityConnected(false)
        OverlayBridge.setAutoClickerRunning(false)
        serviceScope.cancel()
    }

    private fun observeAutoClicker() {
        serviceScope.launch {
            OverlayBridge.isAutoClickerRunning.collect { running ->
                clickerJob?.cancel()
                if (running) {
                    clickerJob = launch {
                        while (isActive && OverlayBridge.isAutoClickerRunning.value) {
                            val targets = OverlayBridge.autoClickerTargets.value
                            val interval = OverlayBridge.clickerIntervalMs.value
                            if (targets.isEmpty()) {
                                OverlayBridge.setAutoClickerRunning(false)
                                break
                            }
                            for (target in targets) {
                                if (!isActive || !OverlayBridge.isAutoClickerRunning.value) break
                                performTargetGesture(target)
                                delay(interval)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun performTargetGesture(target: ClickTargetPoint) {
        val path = Path()
        val duration: Long
        if (target.isSwipe && target.endXPx != null && target.endYPx != null) {
            path.moveTo(target.xPx.coerceAtLeast(1f), target.yPx.coerceAtLeast(1f))
            path.lineTo(target.endXPx.coerceAtLeast(1f), target.endYPx.coerceAtLeast(1f))
            duration = 280L
        } else {
            path.moveTo(target.xPx.coerceAtLeast(1f), target.yPx.coerceAtLeast(1f))
            duration = 45L
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, duration)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, null)
    }

    fun executeAction(action: Int): Boolean {
        return performGlobalAction(action)
    }

    @RequiresApi(Build.VERSION_CODES.R)
    fun captureScreenSilently(
        allowRetry: Boolean = true,
        onResult: (Bitmap?) -> Unit
    ) {
        try {
            takeScreenshot(
                Display.DEFAULT_DISPLAY,
                mainExecutor,
                object : TakeScreenshotCallback {
                    override fun onSuccess(screenshot: ScreenshotResult) {
                        val softBitmap = try {
                            val buffer = screenshot.hardwareBuffer
                            val hwBitmap = Bitmap.wrapHardwareBuffer(buffer, screenshot.colorSpace)
                            buffer.close()
                            val copy = hwBitmap?.copy(Bitmap.Config.ARGB_8888, false)
                            hwBitmap?.recycle()
                            copy
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed converting Accessibility screenshot HardwareBuffer", e)
                            null
                        }
                        onResult(softBitmap)
                    }

                    override fun onFailure(errorCode: Int) {
                        Log.w(TAG, "takeScreenshot failed with errorCode=$errorCode")
                        if (allowRetry && errorCode == ERROR_TAKE_SCREENSHOT_INTERVAL_TIME_SHORT) {
                            Handler(Looper.getMainLooper()).postDelayed({
                                captureScreenSilently(allowRetry = false, onResult = onResult)
                            }, 750L)
                        } else {
                            onResult(null)
                        }
                    }
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "takeScreenshot threw exception", e)
            onResult(null)
        }
    }

    companion object {
        @Volatile
        var instance: VanFlowAccessibilityService? = null
            private set

        fun performBack(): Boolean = instance?.executeAction(GLOBAL_ACTION_BACK) ?: false
        fun performHome(): Boolean = instance?.executeAction(GLOBAL_ACTION_HOME) ?: false
        fun performRecents(): Boolean = instance?.executeAction(GLOBAL_ACTION_RECENTS) ?: false
        fun performNotifications(): Boolean = instance?.executeAction(GLOBAL_ACTION_NOTIFICATIONS) ?: false
        fun performQuickSettings(): Boolean = instance?.executeAction(GLOBAL_ACTION_QUICK_SETTINGS) ?: false
        fun performPowerDialog(): Boolean = instance?.executeAction(GLOBAL_ACTION_POWER_DIALOG) ?: false
        fun performSplitScreen(): Boolean = instance?.executeAction(GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN) ?: false

        fun performLockScreen(): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                instance?.executeAction(GLOBAL_ACTION_LOCK_SCREEN) ?: false
            } else {
                false
            }
        }

        fun performScreenshot(): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                instance?.executeAction(GLOBAL_ACTION_TAKE_SCREENSHOT) ?: false
            } else {
                false
            }
        }
    }
}
