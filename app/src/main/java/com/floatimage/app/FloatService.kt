package com.floatimage.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.bumptech.glide.Glide
import java.io.File
import kotlin.math.abs

class FloatService : Service() {
    companion object {
        const val EXTRA_PATH = "path"
        const val EXTRA_ALPHA = "alpha"
        const val ACTION_ALPHA = "com.floatimage.app.ALPHA"
        private const val CHANNEL_ID = "float_image_channel"
        private const val NOTIFICATION_ID = 42
    }

    private lateinit var windowManager: WindowManager
    private var floatingView: FrameLayout? = null
    private var imageView: ImageView? = null
    private lateinit var layoutParams: WindowManager.LayoutParams
    private var downX = 0f
    private var downY = 0f
    private var startX = 0
    private var startY = 0
    private var initialDistance = 0f
    private var initialWidth = 0
    private var initialHeight = 0

    private val alphaReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val a = intent?.getFloatExtra(EXTRA_ALPHA, 1f) ?: 1f
            floatingView?.alpha = a.coerceIn(0.15f, 1f)
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val filter = IntentFilter(ACTION_ALPHA)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(alphaReceiver, filter, RECEIVER_NOT_EXPORTED)
        else @Suppress("DEPRECATION") registerReceiver(alphaReceiver, filter)
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") { stopSelf(); return START_NOT_STICKY }
        startForeground(NOTIFICATION_ID, buildNotification())
        val path = intent?.getStringExtra(EXTRA_PATH)
        if (path != null && File(path).exists()) showFloating(path, intent.getFloatExtra(EXTRA_ALPHA, 1f))
        return START_NOT_STICKY
    }

    private fun showFloating(path: String, alpha: Float) {
        removeFloating()
        val density = resources.displayMetrics.density
        val size = (180 * density).toInt()
        layoutParams = WindowManager.LayoutParams(
            size, size, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 40; y = 180 }
        val frame = FrameLayout(this)
        val image = ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_CENTER }
        val close = TextView(this).apply {
            text = "×"
            textSize = 22f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            setBackgroundColor(0x99000000.toInt())
            setOnClickListener { stopSelf() }
        }
        frame.addView(image, FrameLayout.LayoutParams(-1, -1))
        frame.addView(close, FrameLayout.LayoutParams((32 * density).toInt(), (32 * density).toInt(), Gravity.TOP or Gravity.END))
        frame.alpha = alpha.coerceIn(0.15f, 1f)
        imageView = image
        floatingView = frame
        Glide.with(this).load(File(path)).into(image)
        frame.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX; downY = event.rawY
                    startX = layoutParams.x; startY = layoutParams.y
                    true
                }
                MotionEvent.ACTION_POINTER_DOWN -> {
                    if (event.pointerCount >= 2) {
                        initialDistance = distance(event)
                        initialWidth = layoutParams.width; initialHeight = layoutParams.height
                    }
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (event.pointerCount >= 2 && initialDistance > 0f) {
                        val scale = (distance(event) / initialDistance).coerceIn(0.5f, 3f)
                        val w = (initialWidth * scale).toInt().coerceIn((72 * density).toInt(), (420 * density).toInt())
                        layoutParams.width = w
                        layoutParams.height = (initialHeight * scale).toInt().coerceIn((72 * density).toInt(), (420 * density).toInt())
                    } else if (event.pointerCount == 1) {
                        layoutParams.x = startX + (event.rawX - downX).toInt()
                        layoutParams.y = startY + (event.rawY - downY).toInt()
                    }
                    updateView()
                    true
                }
                MotionEvent.ACTION_POINTER_UP -> { initialDistance = 0f; true }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { initialDistance = 0f; true }
                else -> true
            }
        }
        windowManager.addView(frame, layoutParams)
    }

    private fun distance(event: MotionEvent): Float {
        if (event.pointerCount < 2) return 0f
        val dx = event.getX(0) - event.getX(1)
        val dy = event.getY(0) - event.getY(1)
        return kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    }

    private fun updateView() {
        floatingView?.let { view ->
            try { windowManager.updateViewLayout(view, layoutParams) } catch (_: Exception) {}
        }
    }

    private fun removeFloating() {
        floatingView?.let { view ->
            try { windowManager.removeView(view) } catch (_: Exception) {}
        }
        floatingView = null
        imageView = null
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "浮图 GIF", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("浮图 GIF 正在显示")
            .setContentText("点击关闭悬浮图片")
            .setOngoing(true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "关闭", android.app.PendingIntent.getService(
                this, 1, Intent(this, FloatService::class.java).setAction("STOP"),
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            ))
            .build()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        try { unregisterReceiver(alphaReceiver) } catch (_: Exception) {}
        removeFloating()
        super.onDestroy()
    }
}
