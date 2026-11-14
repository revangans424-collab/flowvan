package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.DisplayMetrics
import android.util.Log
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.system.CapturePurpose
import com.example.system.FloatingToolMode
import com.example.system.OverlayBridge

private const val TAG = "ScreenCaptureService"
private const val CHANNEL_ID = "vanflow_capture_channel"
private const val NOTIF_ID = 2042

class ScreenCaptureService : Service() {

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var hasCompleted = false

    private val timeoutRunnable = Runnable {
        if (!hasCompleted) {
            hasCompleted = true
            Log.w(TAG, "Single-frame capture timed out; stopping MediaProjection")
            stopProjectionAndService()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createNotificationChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIF_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(NOTIF_ID, notification)
        }

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, -1) ?: -1
        val resultData: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent?.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra(EXTRA_RESULT_DATA)
        }

        if (resultCode != -1 && resultData != null) {
            val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            mediaProjection = mgr.getMediaProjection(resultCode, resultData)
            mediaProjection?.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() {
                    cleanupHardware()
                }
            }, mainHandler)
            mainHandler.postDelayed(timeoutRunnable, 3_500L)
            mainHandler.postDelayed({ captureSingleFrame() }, 280L)
        } else {
            stopProjectionAndService()
        }

        return START_NOT_STICKY
    }

    private fun captureSingleFrame() {
        if (hasCompleted) return
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealMetrics(metrics)
        val width = metrics.widthPixels.coerceAtLeast(1)
        val height = metrics.heightPixels.coerceAtLeast(1)
        val density = metrics.densityDpi

        imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        virtualDisplay = mediaProjection?.createVirtualDisplay(
            "VanFlowSingleFrame",
            width,
            height,
            density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader?.surface,
            null,
            mainHandler
        )

        imageReader?.setOnImageAvailableListener({ reader ->
            if (hasCompleted) return@setOnImageAvailableListener
            val image = reader.acquireLatestImage() ?: return@setOnImageAvailableListener
            hasCompleted = true
            mainHandler.removeCallbacks(timeoutRunnable)
            reader.setOnImageAvailableListener(null, null)

            var resultBitmap: Bitmap? = null
            try {
                val plane = image.planes[0]
                val buffer = plane.buffer
                val pixelStride = plane.pixelStride
                val rowStride = plane.rowStride
                val rowPadding = rowStride - pixelStride * width
                val fullBitmap = Bitmap.createBitmap(
                    width + rowPadding / pixelStride,
                    height,
                    Bitmap.Config.ARGB_8888
                )
                fullBitmap.copyPixelsFromBuffer(buffer)
                resultBitmap = Bitmap.createBitmap(fullBitmap, 0, 0, width, height)
                if (fullBitmap != resultBitmap) fullBitmap.recycle()
            } catch (e: Exception) {
                Log.e(TAG, "Failed capturing single screen frame", e)
            } finally {
                image.close()
                // Immediately release MediaProjection & stop foreground so status bar icon disappears right away
                stopProjectionAndService()
            }

            if (resultBitmap != null) {
                OverlayBridge.setCapturedScreenBitmap(resultBitmap)
                val targetMode = when (OverlayBridge.pendingCapturePurpose) {
                    CapturePurpose.CROP_TO_AI -> FloatingToolMode.CROP_TO_AI
                    CapturePurpose.CROP_TO_TRANSLATE -> FloatingToolMode.CROP_TO_TRANSLATE
                    CapturePurpose.CROP_TO_SEARCH -> FloatingToolMode.CROP_TO_SEARCH
                    CapturePurpose.COLOR_PICKER -> FloatingToolMode.COLOR_PICKER
                }
                OverlayBridge.setActiveTool(targetMode)
            }
        }, mainHandler)
    }

    private fun stopProjectionAndService() {
        OverlayBridge.setCapturingScreen(false)
        cleanupHardware()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun cleanupHardware() {
        runCatching { imageReader?.setOnImageAvailableListener(null, null) }
        runCatching { virtualDisplay?.release() }
        runCatching { imageReader?.close() }
        runCatching { mediaProjection?.stop() }
        virtualDisplay = null
        imageReader = null
        mediaProjection = null
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(timeoutRunnable)
        OverlayBridge.setCapturingScreen(false)
        cleanupHardware()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.capture_notification_title),
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.capture_notification_title))
            .setContentText(getString(R.string.capture_notification_text))
            .setOngoing(false)
            .build()
    }

    companion object {
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"
    }
}
