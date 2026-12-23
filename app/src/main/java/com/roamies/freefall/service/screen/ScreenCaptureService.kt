package com.roamies.freefall.service.screen

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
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
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.roamies.freefall.feature.screen.FrameGuard
import com.roamies.freefall.feature.screen.FrameGuardDecision
import com.roamies.freefall.feature.screen.FrameGuardState
import com.roamies.freefall.feature.screen.FrameRing
import com.roamies.freefall.feature.screen.MlKitOcrProcessor
import com.roamies.freefall.feature.screen.OcrResult
import com.roamies.freefall.feature.screen.fitSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream

sealed class ScreenCaptureStatus {
    data object Idle : ScreenCaptureStatus()
    data object Capturing : ScreenCaptureStatus()
    data class Held(val reason: String) : ScreenCaptureStatus()
    data class Error(val message: String) : ScreenCaptureStatus()
}

/**
 * User-consented MediaProjection foreground service.
 *
 * Privacy guarantees:
 * - Only starts after an explicit Android system consent Intent.
 * - Shows a persistent ongoing notification with a Stop action.
 * - Never writes screenshots to disk; clears FrameRing on stop/destroy.
 * - Stops immediately if consent is revoked or the user taps Stop Capture.
 */
class ScreenCaptureService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val frameRing = FrameRing()
    private val ocrProcessor = MlKitOcrProcessor()

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var seqCounter = 0L

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            stopAndCleanup("Screen capture stopped.")
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopAndCleanup("Screen capture stopped by user.")
            return START_NOT_STICKY
        }

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
            ?: Activity.RESULT_CANCELED
        val data: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent?.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra(EXTRA_RESULT_DATA)
        }

        if (resultCode != Activity.RESULT_OK || data == null) {
            _status.value = ScreenCaptureStatus.Error("Screen capture permission was denied.")
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(NOTIFICATION_ID, buildNotification())
        beginProjection(resultCode, data)
        return START_NOT_STICKY
    }

    private fun beginProjection(resultCode: Int, data: Intent) {
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val projection = mpm.getMediaProjection(resultCode, data)
        if (projection == null) {
            _status.value = ScreenCaptureStatus.Error("Could not start MediaProjection session.")
            stopAndCleanup(null)
            return
        }

        mediaProjection = projection
        projection.registerCallback(projectionCallback, Handler(Looper.getMainLooper()))

        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealMetrics(metrics)
        val scaled = fitSize(metrics.widthPixels, metrics.heightPixels, maxLongEdge = 1280)
        val density = metrics.densityDpi

        val reader = ImageReader.newInstance(
            scaled.width.coerceAtLeast(1),
            scaled.height.coerceAtLeast(1),
            PixelFormat.RGBA_8888,
            2
        )
        imageReader = reader
        _status.value = ScreenCaptureStatus.Capturing

        virtualDisplay = projection.createVirtualDisplay(
            "RoamiesScreenHelper",
            scaled.width.coerceAtLeast(1),
            scaled.height.coerceAtLeast(1),
            density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface,
            null,
            null
        )

        // Capture a single user-requested frame for OCR review, then immediately release.
        Handler(Looper.getMainLooper()).postDelayed({
            captureSingleFrameForOcr()
        }, 450L)
    }

    private fun captureSingleFrameForOcr() {
        val guardDecision = FrameGuard.evaluate(FrameGuardState(userConsentActive = true))
        if (guardDecision is FrameGuardDecision.Hold) {
            _status.value = ScreenCaptureStatus.Held(guardDecision.reason)
            stopAndCleanup(null)
            return
        }

        val reader = imageReader ?: return
        val image = try {
            reader.acquireLatestImage()
        } catch (_: Exception) {
            null
        }

        if (image == null) {
            _status.value = ScreenCaptureStatus.Error("No screen frame available yet. Try again.")
            stopAndCleanup(null)
            return
        }

        val bitmap = try {
            val plane = image.planes[0]
            val buffer = plane.buffer
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            val rowPadding = rowStride - pixelStride * image.width
            val padded = Bitmap.createBitmap(
                image.width + rowPadding / pixelStride,
                image.height,
                Bitmap.Config.ARGB_8888
            )
            padded.copyPixelsFromBuffer(buffer)
            Bitmap.createBitmap(padded, 0, 0, image.width, image.height).also {
                if (it !== padded) padded.recycle()
            }
        } finally {
            image.close()
        }

        serviceScope.launch {
            try {
                val baos = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 75, baos)
                val bytes = baos.toByteArray()
                seqCounter++
                frameRing.push(
                    seq = seqCounter,
                    timestampMs = System.currentTimeMillis(),
                    width = bitmap.width,
                    height = bitmap.height,
                    payload = bytes
                )
                val result = ocrProcessor.recognize(bitmap)
                _latestOcr.value = result
                _status.value = ScreenCaptureStatus.Idle
            } catch (_: Exception) {
                _status.value = ScreenCaptureStatus.Error("OCR processing failed on captured frame.")
            } finally {
                bitmap.recycle()
                stopAndCleanup(null)
            }
        }
    }

    private fun stopAndCleanup(statusNotice: String?) {
        try {
            virtualDisplay?.release()
            imageReader?.close()
            mediaProjection?.unregisterCallback(projectionCallback)
            mediaProjection?.stop()
        } catch (_: Exception) {
            // Safe idempotent cleanup
        } finally {
            virtualDisplay = null
            imageReader = null
            mediaProjection = null
            frameRing.clear()
            if (statusNotice != null) {
                _status.value = ScreenCaptureStatus.Idle
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onDestroy() {
        stopAndCleanup(null)
        ocrProcessor.close()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun buildNotification(): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Screen Helper Capture",
                NotificationManager.IMPORTANCE_LOW
            )
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }

        val stopIntent = Intent(this, ScreenCaptureService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            0,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("Roamies Screen Helper active")
            .setContentText("One-shot OCR capture. Tap Stop to end immediately.")
            .setOngoing(true)
            .addAction(android.R.drawable.ic_media_pause, "Stop Capture", stopPending)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "roamies_screen_capture"
        const val NOTIFICATION_ID = 4102
        const val ACTION_STOP = "com.roamies.freefall.ACTION_STOP_CAPTURE"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"

        private val _status = MutableStateFlow<ScreenCaptureStatus>(ScreenCaptureStatus.Idle)
        val status: StateFlow<ScreenCaptureStatus> = _status.asStateFlow()

        private val _latestOcr = MutableStateFlow<OcrResult?>(null)
        val latestOcr: StateFlow<OcrResult?> = _latestOcr.asStateFlow()

        fun clearLatestOcr() {
            _latestOcr.value = null
            _status.value = ScreenCaptureStatus.Idle
        }

        fun reportPermissionDenied() {
            _status.value = ScreenCaptureStatus.Error("Screen capture permission denied by user.")
        }

        fun stop(context: Context) {
            val intent = Intent(context, ScreenCaptureService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
