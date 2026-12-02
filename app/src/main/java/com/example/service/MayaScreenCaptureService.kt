package com.example.service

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
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MayaScreenCaptureService : Service() {

    companion object {
        private const val CHANNEL_ID = "maya_screen_vision_channel"
        private const val NOTIFICATION_ID = 2002
        const val ACTION_CAPTURE_FRAME = "com.example.action.CAPTURE_SCREEN_FRAME"
        const val ACTION_STOP_PROJECTION = "com.example.action.STOP_SCREEN_PROJECTION"
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_DATA_INTENT = "extra_data_intent"

        private val _isCaptureActive = MutableStateFlow(false)
        val isCaptureActive: StateFlow<Boolean> = _isCaptureActive.asStateFlow()

        private val _capturedBitmap = MutableStateFlow<Bitmap?>(null)
        val capturedBitmap: StateFlow<Bitmap?> = _capturedBitmap.asStateFlow()

        private val _captureError = MutableStateFlow<String?>(null)
        val captureError: StateFlow<String?> = _captureError.asStateFlow()

        fun startFrameCapture(context: Context, resultCode: Int, data: Intent) {
            val intent = Intent(context, MayaScreenCaptureService::class.java).apply {
                action = ACTION_CAPTURE_FRAME
                putExtra(EXTRA_RESULT_CODE, resultCode)
                putExtra(EXTRA_DATA_INTENT, data)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopCapture(context: Context) {
            context.startService(
                Intent(context, MayaScreenCaptureService::class.java).setAction(ACTION_STOP_PROJECTION)
            )
        }

        fun clearCapturedBitmap() {
            _capturedBitmap.value = null
            _captureError.value = null
        }
    }

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_PROJECTION -> {
                releaseProjection()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            ACTION_CAPTURE_FRAME -> {
                createChannel()
                startForeground(NOTIFICATION_ID, buildNotification())
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                @Suppress("DEPRECATION")
                val data: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_DATA_INTENT, Intent::class.java)
                } else {
                    intent.getParcelableExtra(EXTRA_DATA_INTENT)
                }
                if (resultCode == Activity.RESULT_OK && data != null) {
                    captureSingleFrame(resultCode, data)
                } else {
                    _captureError.value = "Screen capture permission was not granted."
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun captureSingleFrame(resultCode: Int, data: Intent) {
        try {
            val manager = getSystemService(MediaProjectionManager::class.java)
            val projection = manager.getMediaProjection(resultCode, data)
            if (projection == null) {
                _captureError.value = "Unable to obtain MediaProjection session."
                stopSelf()
                return
            }
            mediaProjection = projection
            _isCaptureActive.value = true

            val metrics = resources.displayMetrics
            val width = metrics.widthPixels.coerceAtLeast(360)
            val height = metrics.heightPixels.coerceAtLeast(640)
            val density = metrics.densityDpi

            val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
            imageReader = reader

            projection.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() {
                    releaseProjection()
                }
            }, Handler(Looper.getMainLooper()))

            virtualDisplay = projection.createVirtualDisplay(
                "MayaScreenVisionCapture",
                width,
                height,
                density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.surface,
                null,
                null
            )

            Handler(Looper.getMainLooper()).postDelayed({
                try {
                    val image = reader.acquireLatestImage()
                    if (image != null) {
                        val planes = image.planes
                        val buffer = planes[0].buffer
                        val pixelStride = planes[0].pixelStride
                        val rowStride = planes[0].rowStride
                        val rowPadding = rowStride - pixelStride * width
                        val bitmap = Bitmap.createBitmap(
                            width + rowPadding / pixelStride,
                            height,
                            Bitmap.Config.ARGB_8888
                        )
                        bitmap.copyPixelsFromBuffer(buffer)
                        val cropped = Bitmap.createBitmap(bitmap, 0, 0, width, height)
                        bitmap.recycle()
                        image.close()
                        _capturedBitmap.value = cropped
                        _captureError.value = null
                    } else {
                        _captureError.value = "No frame available yet. Try picking a screenshot or retrying capture."
                    }
                } catch (e: Exception) {
                    _captureError.value = e.localizedMessage ?: "Screen frame capture failed."
                } finally {
                    releaseProjection()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }, 450L)
        } catch (e: Exception) {
            _captureError.value = e.localizedMessage ?: "Failed to start screen capture."
            releaseProjection()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun releaseProjection() {
        _isCaptureActive.value = false
        runCatching { virtualDisplay?.release() }
        runCatching { imageReader?.close() }
        runCatching { mediaProjection?.stop() }
        virtualDisplay = null
        imageReader = null
        mediaProjection = null
    }

    override fun onDestroy() {
        releaseProjection()
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.vision_service_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Maya Screen Vision Active")
            .setContentText("Capturing a single user-approved screen frame for OCR & AI analysis.")
            .setContentIntent(openIntent)
            .setOngoing(true)
            .build()
    }
}
