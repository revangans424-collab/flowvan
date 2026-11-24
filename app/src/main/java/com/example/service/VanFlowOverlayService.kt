package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.ai.VanFlowAiRepository
import com.example.capture.ScreenCaptureCoordinator
import com.example.data.preferences.OverlaySettings
import com.example.data.repository.VanFlowRepository
import com.example.system.CapturePurpose
import com.example.overlay.AutoClickerControlBar
import com.example.overlay.AutoClickerTargetBadge
import com.example.overlay.ColorPickerLoupeOverlay
import com.example.overlay.DrawOnScreenOverlay
import com.example.overlay.FloatingAiBrowserWindow
import com.example.overlay.FloatingAskAiWindow
import com.example.overlay.FloatingBubbleButton
import com.example.overlay.FloatingCapturePermissionCard
import com.example.overlay.FloatingCalculatorWindow
import com.example.overlay.FloatingCommandMenu
import com.example.overlay.FloatingNotesWindow
import com.example.overlay.FloatingTranslateWindow
import com.example.overlay.FullScreenCropOverlay
import com.example.overlay.OverlayLifecycleOwner
import com.example.system.ClickTargetPoint
import com.example.system.FloatingToolMode
import com.example.system.OverlayBridge
import com.example.ui.theme.VanFlowTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val OVERLAY_CHANNEL_ID = "vanflow_overlay_channel"
private const val OVERLAY_NOTIF_ID = 1041

class VanFlowOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var repository: VanFlowRepository
    private val aiRepository by lazy { VanFlowAiRepository() }
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var bubbleView: ComposeView? = null
    private var bubbleOwner: OverlayLifecycleOwner? = null
    private var bubbleParams: WindowManager.LayoutParams? = null

    private var panelView: ComposeView? = null
    private var panelOwner: OverlayLifecycleOwner? = null
    private var panelParams: WindowManager.LayoutParams? = null

    private val targetViews = mutableMapOf<Int, Pair<ComposeView, OverlayLifecycleOwner>>()
    private val targetParams = mutableMapOf<Int, WindowManager.LayoutParams>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        repository = VanFlowRepository(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                OVERLAY_NOTIF_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(OVERLAY_NOTIF_ID, notification)
        }

        OverlayBridge.setOverlayRunning(true)
        if (bubbleView == null) {
            attachBubble()
            observeState()
        }
        return START_STICKY
    }

    private fun overlayWindowType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    private fun attachBubble() {
        val owner = OverlayLifecycleOwner().also { it.onCreate() }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 320
        }

        val view = ComposeView(this).apply {
            owner.attachToView(this)
            setContent {
                val settings by repository.settings.collectAsState(initial = OverlaySettings())
                val currentSettings by rememberUpdatedState(settings)
                VanFlowTheme {
                    FloatingBubbleButton(
                        settings = settings,
                        onTap = {
                            val next = if (OverlayBridge.activeTool.value == FloatingToolMode.NONE) {
                                FloatingToolMode.MENU
                            } else {
                                FloatingToolMode.NONE
                            }
                            OverlayBridge.setActiveTool(next)
                        },
                        onDoubleTap = {
                            executeQuickAction(currentSettings.bubbleDoubleTapAction)
                        },
                        onLongPress = {
                            executeQuickAction(currentSettings.bubbleLongPressAction)
                        },
                        onDrag = { dx, dy ->
                            params.x += dx.roundToInt()
                            params.y += dy.roundToInt()
                            runCatching { windowManager.updateViewLayout(this, params) }
                        },
                        onDragEnd = {
                            if (currentSettings.snapToEdge || currentSettings.bubbleStyle == "EDGE_HANDLE") {
                                val margin = if (currentSettings.bubbleStyle == "EDGE_HANDLE") 0 else 16
                                val dm = resources.displayMetrics
                                val targetX = if (params.x + width / 2 < dm.widthPixels / 2) {
                                    margin
                                } else {
                                    dm.widthPixels - width - margin
                                }
                                params.x = targetX.coerceAtLeast(0)
                                runCatching { windowManager.updateViewLayout(this, params) }
                            }
                        }
                    )
                }
            }
        }

        windowManager.addView(view, params)
        bubbleView = view
        bubbleOwner = owner
        bubbleParams = params
    }

    private fun executeQuickAction(action: String) {
        when (action) {
            "CROP_TO_AI" -> ScreenCaptureCoordinator.launchCapture(this, CapturePurpose.CROP_TO_AI)
            "BROWSER" -> OverlayBridge.setActiveTool(FloatingToolMode.BROWSER)
            "SCREEN_TRANSLATE" -> ScreenCaptureCoordinator.launchCapture(this, CapturePurpose.CROP_TO_TRANSLATE)
            "HIDE_BUBBLE" -> stopSelf()
            "HOME" -> {
                if (!VanFlowAccessibilityService.performHome()) {
                    Toast.makeText(this, "Aktifkan Aksesibilitas R Space terlebih dahulu", Toast.LENGTH_SHORT).show()
                }
            }
            "SCREENSHOT" -> {
                if (!VanFlowAccessibilityService.performScreenshot()) {
                    Toast.makeText(this, "Aktifkan Aksesibilitas R Space terlebih dahulu", Toast.LENGTH_SHORT).show()
                }
            }
            "NONE" -> Unit
        }
    }

    private fun observeState() {
        serviceScope.launch {
            OverlayBridge.isCapturingScreen.collect { capturing ->
                if (capturing) {
                    bubbleView?.visibility = View.GONE
                } else if (OverlayBridge.activeTool.value == FloatingToolMode.NONE) {
                    bubbleView?.visibility = View.VISIBLE
                }
            }
        }
        serviceScope.launch {
            OverlayBridge.activeTool.collect { mode ->
                updatePanelForMode(mode)
                if (mode != FloatingToolMode.AUTO_CLICKER) {
                    clearTargetBadges()
                }
            }
        }
        serviceScope.launch {
            combine(
                OverlayBridge.activeTool,
                OverlayBridge.autoClickerTargets,
                OverlayBridge.isAutoClickerRunning
            ) { mode, targets, running ->
                Triple(mode, targets, running)
            }.collect { (mode, targets, running) ->
                if (mode == FloatingToolMode.AUTO_CLICKER) {
                    syncTargetBadges(targets, running)
                } else {
                    clearTargetBadges()
                }
            }
        }
    }

    private fun updatePanelForMode(mode: FloatingToolMode) {
        removePanel()
        if (mode == FloatingToolMode.NONE) {
            bubbleView?.visibility = if (OverlayBridge.isCapturingScreen.value) View.GONE else View.VISIBLE
            return
        }

        val isFullScreen = mode in listOf(
            FloatingToolMode.CROP_TO_AI,
            FloatingToolMode.CROP_TO_TRANSLATE,
            FloatingToolMode.CROP_TO_SEARCH,
            FloatingToolMode.COLOR_PICKER,
            FloatingToolMode.DRAW_ON_SCREEN
        )
        val needsKeyboard = mode in listOf(
            FloatingToolMode.ASK_AI,
            FloatingToolMode.SCREEN_TRANSLATE,
            FloatingToolMode.NOTES,
            FloatingToolMode.BROWSER
        )

        bubbleView?.visibility = if (isFullScreen || OverlayBridge.isCapturingScreen.value) View.GONE else View.VISIBLE

        val blurBehind = !isFullScreen && mode != FloatingToolMode.AUTO_CLICKER &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

        val baseFlags = when {
            isFullScreen -> WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
            needsKeyboard -> WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
            else -> WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        val flags = if (blurBehind) {
            baseFlags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
        } else {
            baseFlags
        }

        val params = WindowManager.LayoutParams(
            if (isFullScreen) WindowManager.LayoutParams.MATCH_PARENT else WindowManager.LayoutParams.WRAP_CONTENT,
            if (isFullScreen) WindowManager.LayoutParams.MATCH_PARENT else WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = if (isFullScreen) Gravity.TOP or Gravity.START else Gravity.CENTER
            if (blurBehind && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                blurBehindRadius = 36
            }
            if (isFullScreen && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            if (mode == FloatingToolMode.AUTO_CLICKER) {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = 90
            }
        }

        val owner = OverlayLifecycleOwner().also { it.onCreate() }
        val view = ComposeView(this).apply {
            owner.attachToView(this)
            setContent {
                val settings by repository.settings.collectAsState(initial = OverlaySettings())
                val notes by repository.notes.collectAsState(initial = emptyList())
                val captured by OverlayBridge.capturedScreenBitmap.collectAsState()
                val croppedForAi by OverlayBridge.pendingCroppedAiBitmap.collectAsState()
                val latestCropUri by OverlayBridge.latestCropCacheUri.collectAsState()
                val cropAttachVersion by OverlayBridge.cropAttachVersion.collectAsState()
                val browserQuery by OverlayBridge.pendingBrowserQuery.collectAsState()
                val isClickerRunning by OverlayBridge.isAutoClickerRunning.collectAsState()
                val clickerInterval by OverlayBridge.clickerIntervalMs.collectAsState()
                val clickerTargets by OverlayBridge.autoClickerTargets.collectAsState()

                val dragWindow: (Float, Float) -> Unit = { dx, dy ->
                    params.x += dx.roundToInt()
                    params.y += dy.roundToInt()
                    runCatching { windowManager.updateViewLayout(this, params) }
                }

                VanFlowTheme {
                    when (mode) {
                        FloatingToolMode.MENU -> FloatingCommandMenu(
                            settings = settings,
                            onClose = { OverlayBridge.setActiveTool(FloatingToolMode.NONE) },
                            onOpenMainApp = { route -> openMainApp(route) },
                            onStopOverlay = { stopSelf() }
                        )

                        FloatingToolMode.CAPTURE_PERMISSION_GUIDE -> FloatingCapturePermissionCard(
                            onDrag = dragWindow,
                            onClose = { OverlayBridge.setActiveTool(FloatingToolMode.NONE) }
                        )

                        FloatingToolMode.ASK_AI -> FloatingAskAiWindow(
                            aiRepository = aiRepository,
                            initialBitmap = croppedForAi,
                            onDrag = dragWindow,
                            onClose = {
                                OverlayBridge.setPendingCroppedAiBitmap(null)
                                OverlayBridge.setActiveTool(FloatingToolMode.NONE)
                            }
                        )

                        FloatingToolMode.SCREEN_TRANSLATE -> FloatingTranslateWindow(
                            aiRepository = aiRepository,
                            initialBitmap = captured,
                            subtitleMode = false,
                            defaultLanguage = settings.targetLanguage,
                            onDrag = dragWindow,
                            onClose = {
                                OverlayBridge.setCapturedScreenBitmap(null)
                                OverlayBridge.setActiveTool(FloatingToolMode.NONE)
                            }
                        )

                        FloatingToolMode.SUBTITLE_TRANSLATE -> FloatingTranslateWindow(
                            aiRepository = aiRepository,
                            initialBitmap = captured,
                            subtitleMode = true,
                            defaultLanguage = settings.targetLanguage,
                            onDrag = dragWindow,
                            onClose = {
                                OverlayBridge.setCapturedScreenBitmap(null)
                                OverlayBridge.setActiveTool(FloatingToolMode.NONE)
                            }
                        )

                        FloatingToolMode.CROP_TO_AI,
                        FloatingToolMode.CROP_TO_TRANSLATE,
                        FloatingToolMode.CROP_TO_SEARCH -> {
                            val label = when (mode) {
                                FloatingToolMode.CROP_TO_TRANSLATE -> "Crop Translate"
                                FloatingToolMode.CROP_TO_SEARCH -> "Crop & Kirim ke Google"
                                else -> "Crop to AI"
                            }
                            captured?.let { bmp ->
                                FullScreenCropOverlay(
                                    capturedBitmap = bmp,
                                    purposeLabel = label,
                                    onAskMiniBrowserAi = { cropped, uri ->
                                        OverlayBridge.setCapturedScreenBitmap(null)
                                        OverlayBridge.setLatestCropResult(cropped, uri)
                                        OverlayBridge.setActiveTool(FloatingToolMode.BROWSER)
                                    },
                                    onTranslateCrop = { cropped ->
                                        OverlayBridge.setCapturedScreenBitmap(cropped)
                                        OverlayBridge.setActiveTool(FloatingToolMode.SCREEN_TRANSLATE)
                                    },
                                    onDismiss = {
                                        OverlayBridge.setCapturedScreenBitmap(null)
                                        OverlayBridge.setActiveTool(FloatingToolMode.NONE)
                                    }
                                )
                            }
                        }

                        FloatingToolMode.BROWSER -> FloatingAiBrowserWindow(
                            aiRepository = aiRepository,
                            initialQuery = browserQuery,
                            croppedBitmap = croppedForAi,
                            cropUri = latestCropUri,
                            cropAttachVersion = cropAttachVersion,
                            customBookmarks = settings.customBookmarks,
                            onToggleBookmark = { title, url ->
                                serviceScope.launch { repository.toggleCustomBookmark(title, url) }
                            },
                            onMinimizedChange = { minimized ->
                                params.flags = if (minimized) {
                                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                                } else {
                                    val expandedFlags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        expandedFlags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                                    } else {
                                        expandedFlags
                                    }
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    params.blurBehindRadius = if (minimized) 0 else 36
                                }
                                runCatching { windowManager.updateViewLayout(this@apply, params) }
                            },
                            onDrag = dragWindow,
                            onClose = {
                                OverlayBridge.setPendingBrowserQuery(null)
                                OverlayBridge.setActiveTool(FloatingToolMode.NONE)
                            }
                        )

                        FloatingToolMode.CALCULATOR -> FloatingCalculatorWindow(
                            onDrag = dragWindow,
                            onClose = { OverlayBridge.setActiveTool(FloatingToolMode.NONE) }
                        )

                        FloatingToolMode.NOTES -> FloatingNotesWindow(
                            repository = repository,
                            notes = notes,
                            onDrag = dragWindow,
                            onClose = { OverlayBridge.setActiveTool(FloatingToolMode.NONE) }
                        )

                        FloatingToolMode.COLOR_PICKER -> {
                            captured?.let { bmp ->
                                ColorPickerLoupeOverlay(
                                    capturedBitmap = bmp,
                                    repository = repository,
                                    onClose = {
                                        OverlayBridge.setCapturedScreenBitmap(null)
                                        OverlayBridge.setActiveTool(FloatingToolMode.NONE)
                                    }
                                )
                            }
                        }

                        FloatingToolMode.DRAW_ON_SCREEN -> DrawOnScreenOverlay(
                            onClose = { OverlayBridge.setActiveTool(FloatingToolMode.NONE) }
                        )

                        FloatingToolMode.AUTO_CLICKER -> AutoClickerControlBar(
                            isRunning = isClickerRunning,
                            intervalMs = clickerInterval,
                            targetCount = clickerTargets.size,
                            onToggleRun = {
                                OverlayBridge.setAutoClickerRunning(!isClickerRunning)
                            },
                            onAddTap = {
                                val dm = resources.displayMetrics
                                OverlayBridge.addClickTarget(
                                    xPx = dm.widthPixels * 0.5f,
                                    yPx = dm.heightPixels * 0.55f,
                                    isSwipe = false
                                )
                            },
                            onAddSwipe = {
                                val dm = resources.displayMetrics
                                OverlayBridge.addClickTarget(
                                    xPx = dm.widthPixels * 0.5f,
                                    yPx = dm.heightPixels * 0.65f,
                                    isSwipe = true
                                )
                            },
                            onClear = { OverlayBridge.clearClickTargets() },
                            onChangeInterval = { OverlayBridge.setClickerIntervalMs(it) },
                            onDrag = dragWindow,
                            onClose = {
                                OverlayBridge.setAutoClickerRunning(false)
                                OverlayBridge.setActiveTool(FloatingToolMode.NONE)
                            }
                        )

                        FloatingToolMode.NONE -> Unit
                    }
                }
            }
        }

        windowManager.addView(view, params)
        panelView = view
        panelOwner = owner
        panelParams = params
    }

    private fun syncTargetBadges(targets: List<ClickTargetPoint>, running: Boolean) {
        val activeIds = targets.map { it.id }.toSet()
        val toRemove = targetViews.keys.filter { it !in activeIds }
        toRemove.forEach { id ->
            targetViews.remove(id)?.let { (v, o) ->
                runCatching { windowManager.removeView(v) }
                o.onDestroy()
            }
            targetParams.remove(id)
        }

        val flags = if (running) {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        } else {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }

        targets.forEach { target ->
            val existing = targetViews[target.id]
            if (existing == null) {
                val owner = OverlayLifecycleOwner().also { it.onCreate() }
                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    overlayWindowType(),
                    flags,
                    PixelFormat.TRANSLUCENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.START
                    x = (target.xPx - 54).roundToInt()
                    y = (target.yPx - 54).roundToInt()
                }
                val view = ComposeView(this).apply {
                    owner.attachToView(this)
                    setContent {
                        VanFlowTheme {
                            AutoClickerTargetBadge(
                                target = target,
                                onDrag = { dx, dy ->
                                    params.x += dx.roundToInt()
                                    params.y += dy.roundToInt()
                                    runCatching { windowManager.updateViewLayout(this, params) }
                                    OverlayBridge.updateClickTargetPosition(
                                        id = target.id,
                                        xPx = params.x + 54f,
                                        yPx = params.y + 54f
                                    )
                                }
                            )
                        }
                    }
                }
                windowManager.addView(view, params)
                targetViews[target.id] = view to owner
                targetParams[target.id] = params
            } else {
                val params = targetParams[target.id]
                if (params != null && params.flags != flags) {
                    params.flags = flags
                    runCatching { windowManager.updateViewLayout(existing.first, params) }
                }
            }
        }
    }

    private fun clearTargetBadges() {
        targetViews.values.forEach { (v, o) ->
            runCatching { windowManager.removeView(v) }
            o.onDestroy()
        }
        targetViews.clear()
        targetParams.clear()
    }

    private fun removePanel() {
        panelView?.let { runCatching { windowManager.removeView(it) } }
        panelOwner?.onDestroy()
        panelView = null
        panelOwner = null
        panelParams = null
    }

    private fun openMainApp(route: String?) {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            if (route != null) putExtra(EXTRA_START_ROUTE, route)
        }
        startActivity(intent)
    }

    override fun onDestroy() {
        OverlayBridge.setOverlayRunning(false)
        clearTargetBadges()
        removePanel()
        bubbleView?.let { runCatching { windowManager.removeView(it) } }
        bubbleOwner?.onDestroy()
        bubbleView = null
        bubbleOwner = null
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                OVERLAY_CHANNEL_ID,
                getString(R.string.overlay_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, VanFlowOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, OVERLAY_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.overlay_notification_title))
            .setContentText(getString(R.string.overlay_notification_text))
            .setContentIntent(openIntent)
            .addAction(0, "Stop", stopIntent)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val ACTION_STOP = "com.example.vanflow.ACTION_STOP_OVERLAY"
        const val EXTRA_START_ROUTE = "extra_start_route"

        fun start(context: Context) {
            val intent = Intent(context, VanFlowOverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, VanFlowOverlayService::class.java))
        }
    }
}
