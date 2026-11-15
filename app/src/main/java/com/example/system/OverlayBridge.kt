package com.example.system

import android.graphics.Bitmap
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class FloatingToolMode {
    NONE,
    MENU,
    CAPTURE_PERMISSION_GUIDE,
    ASK_AI,
    SCREEN_TRANSLATE,
    SUBTITLE_TRANSLATE,
    CROP_TO_AI,
    CROP_TO_TRANSLATE,
    CROP_TO_SEARCH,
    BROWSER,
    CALCULATOR,
    NOTES,
    COLOR_PICKER,
    DRAW_ON_SCREEN,
    AUTO_CLICKER
}

enum class CapturePurpose {
    CROP_TO_AI,
    CROP_TO_TRANSLATE,
    CROP_TO_SEARCH,
    COLOR_PICKER
}

data class ClickTargetPoint(
    val id: Int,
    val xPx: Float,
    val yPx: Float,
    val endXPx: Float? = null,
    val endYPx: Float? = null,
    val isSwipe: Boolean = false
)

object OverlayBridge {
    private val _isOverlayRunning = MutableStateFlow(false)
    val isOverlayRunning: StateFlow<Boolean> = _isOverlayRunning.asStateFlow()

    private val _isCapturingScreen = MutableStateFlow(false)
    val isCapturingScreen: StateFlow<Boolean> = _isCapturingScreen.asStateFlow()

    private val _activeTool = MutableStateFlow(FloatingToolMode.NONE)
    val activeTool: StateFlow<FloatingToolMode> = _activeTool.asStateFlow()

    private val _capturedScreenBitmap = MutableStateFlow<Bitmap?>(null)
    val capturedScreenBitmap: StateFlow<Bitmap?> = _capturedScreenBitmap.asStateFlow()

    private val _pendingCroppedAiBitmap = MutableStateFlow<Bitmap?>(null)
    val pendingCroppedAiBitmap: StateFlow<Bitmap?> = _pendingCroppedAiBitmap.asStateFlow()

    private val _latestCropCacheUri = MutableStateFlow<Uri?>(null)
    val latestCropCacheUri: StateFlow<Uri?> = _latestCropCacheUri.asStateFlow()

    private val _cropAttachVersion = MutableStateFlow(0)
    val cropAttachVersion: StateFlow<Int> = _cropAttachVersion.asStateFlow()

    private val _pendingBrowserQuery = MutableStateFlow<String?>(null)
    val pendingBrowserQuery: StateFlow<String?> = _pendingBrowserQuery.asStateFlow()

    private val _autoClickerTargets = MutableStateFlow(
        listOf(ClickTargetPoint(id = 1, xPx = 500f, yPx = 900f))
    )
    val autoClickerTargets: StateFlow<List<ClickTargetPoint>> = _autoClickerTargets.asStateFlow()

    private val _isAutoClickerRunning = MutableStateFlow(false)
    val isAutoClickerRunning: StateFlow<Boolean> = _isAutoClickerRunning.asStateFlow()

    private val _clickerIntervalMs = MutableStateFlow(350L)
    val clickerIntervalMs: StateFlow<Long> = _clickerIntervalMs.asStateFlow()

    private val _accessibilityConnected = MutableStateFlow(false)
    val accessibilityConnected: StateFlow<Boolean> = _accessibilityConnected.asStateFlow()

    var pendingCapturePurpose: CapturePurpose = CapturePurpose.CROP_TO_AI
    @Volatile
    var preferMediaProjectionThisSession: Boolean = false

    fun setOverlayRunning(running: Boolean) {
        _isOverlayRunning.value = running
        if (!running) {
            _activeTool.value = FloatingToolMode.NONE
            _isAutoClickerRunning.value = false
            _isCapturingScreen.value = false
        }
    }

    fun setCapturingScreen(capturing: Boolean) {
        _isCapturingScreen.value = capturing
    }

    fun setActiveTool(mode: FloatingToolMode) {
        _activeTool.value = mode
    }

    fun setCapturedScreenBitmap(bitmap: Bitmap?) {
        _capturedScreenBitmap.value = bitmap
    }

    fun setPendingCroppedAiBitmap(bitmap: Bitmap?) {
        _pendingCroppedAiBitmap.value = bitmap
    }

    fun setLatestCropResult(bitmap: Bitmap?, uri: Uri?) {
        _pendingCroppedAiBitmap.value = bitmap
        _latestCropCacheUri.value = uri
        _cropAttachVersion.value = _cropAttachVersion.value + 1
    }

    fun clearCropAttachment() {
        _pendingCroppedAiBitmap.value = null
        _latestCropCacheUri.value = null
    }

    fun setPendingBrowserQuery(query: String?) {
        _pendingBrowserQuery.value = query
    }

    fun setAccessibilityConnected(connected: Boolean) {
        _accessibilityConnected.value = connected
    }

    fun setAutoClickerRunning(running: Boolean) {
        _isAutoClickerRunning.value = running
    }

    fun setClickerIntervalMs(ms: Long) {
        _clickerIntervalMs.value = ms.coerceIn(50L, 10_000L)
    }

    fun addClickTarget(xPx: Float, yPx: Float, isSwipe: Boolean = false) {
        val nextId = (_autoClickerTargets.value.maxOfOrNull { it.id } ?: 0) + 1
        val point = if (isSwipe) {
            ClickTargetPoint(
                id = nextId,
                xPx = xPx,
                yPx = yPx,
                endXPx = xPx + 220f,
                endYPx = yPx - 280f,
                isSwipe = true
            )
        } else {
            ClickTargetPoint(id = nextId, xPx = xPx, yPx = yPx)
        }
        _autoClickerTargets.value = _autoClickerTargets.value + point
    }

    fun updateClickTargetPosition(id: Int, xPx: Float, yPx: Float) {
        _autoClickerTargets.value = _autoClickerTargets.value.map { target ->
            if (target.id == id) {
                val dx = xPx - target.xPx
                val dy = yPx - target.yPx
                target.copy(
                    xPx = xPx,
                    yPx = yPx,
                    endXPx = target.endXPx?.plus(dx),
                    endYPx = target.endYPx?.plus(dy)
                )
            } else {
                target
            }
        }
    }

    fun clearClickTargets() {
        _isAutoClickerRunning.value = false
        _autoClickerTargets.value = emptyList()
    }
}
