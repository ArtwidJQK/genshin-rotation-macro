package com.artwidj.genshinmacro

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class OverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private var overlayView: View? = null
    private var currentX = 24
    private var currentY = 180

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_COLLAPSE -> {
                if (!Settings.canDrawOverlays(this)) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                promoteToForeground()
                showOverlay(collapsed = true)
                return START_NOT_STICKY
            }
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        promoteToForeground()
        showOverlay(collapsed = false)
        return START_NOT_STICKY
    }

    private fun promoteToForeground() {
        val stopIntent = Intent(this, OverlayService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("Rotation Macro overlay")
            .setContentText("Floating controls are active. No macro is running.")
            .setOngoing(true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopPendingIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun showOverlay(collapsed: Boolean) {
        removeOverlay()

        val params = WindowManager.LayoutParams(
            if (collapsed) dp(64) else dp(248),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = currentX
            y = currentY
        }

        val view = if (collapsed) createBubble(params) else createPanel(params)
        try {
            windowManager.addView(view, params)
            overlayView = view
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun createPanel(params: WindowManager.LayoutParams): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = roundedBackground(Color.rgb(29, 36, 48), dp(18).toFloat())
        }

        val header = TextView(this).apply {
            text = "GENSHIN ROTATION MACRO  ·  DRAG"
            setTextColor(Color.WHITE)
            textSize = 12f
            setPadding(dp(4), dp(6), dp(4), dp(10))
        }
        attachDrag(header, params)
        root.addView(header)

        val description = TextView(this).apply {
            text = "P1 floating panel\nMacro execution is not implemented."
            setTextColor(Color.LTGRAY)
            textSize = 13f
            setPadding(dp(4), 0, dp(4), dp(10))
        }
        root.addView(description)

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val minimize = Button(this).apply {
            text = "Minimize"
            isAllCaps = false
            setOnClickListener { showOverlay(collapsed = true) }
        }
        val close = Button(this).apply {
            text = "Close"
            isAllCaps = false
            setOnClickListener { stopSelf() }
        }
        controls.addView(minimize, LinearLayout.LayoutParams(0, dp(48), 1f))
        controls.addView(close, LinearLayout.LayoutParams(0, dp(48), 1f))
        root.addView(controls)

        return root
    }

    private fun createBubble(params: WindowManager.LayoutParams): View {
        val bubble = TextView(this).apply {
            text = "GRM"
            textSize = 13f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = roundedBackground(Color.rgb(32, 110, 190), dp(32).toFloat())
            contentDescription = "Rotation Macro floating panel. Tap to expand or drag to move."
        }

        var downRawX = 0f
        var downRawY = 0f
        var startX = 0
        var startY = 0
        var moved = false

        bubble.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = params.x
                    startY = params.y
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (kotlin.math.abs(dx) > dp(5) || kotlin.math.abs(dy) > dp(5)) {
                        moved = true
                    }
                    if (moved) updatePosition(params, startX + dx.toInt(), startY + dy.toInt())
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) showOverlay(collapsed = false)
                    true
                }
                else -> true
            }
        }
        return bubble
    }

    private fun attachDrag(view: View, params: WindowManager.LayoutParams) {
        var downRawX = 0f
        var downRawY = 0f
        var startX = 0
        var startY = 0

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = params.x
                    startY = params.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    updatePosition(
                        params,
                        startX + (event.rawX - downRawX).toInt(),
                        startY + (event.rawY - downRawY).toInt()
                    )
                    true
                }
                else -> true
            }
        }
    }

    private fun updatePosition(params: WindowManager.LayoutParams, x: Int, y: Int) {
        val metrics = resources.displayMetrics
        val view = overlayView ?: return
        currentX = x.coerceIn(0, (metrics.widthPixels - view.width).coerceAtLeast(0))
        currentY = y.coerceIn(0, (metrics.heightPixels - view.height).coerceAtLeast(0))
        params.x = currentX
        params.y = currentY
        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun roundedBackground(color: Int, radius: Float) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
        }

    private fun removeOverlay() {
        overlayView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (_: Exception) {
                // The system may already have detached the overlay window.
            }
        }
        overlayView = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Floating overlay",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps the user-requested floating controls available."
            }
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        removeOverlay()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_COLLAPSE = "com.artwidj.genshinmacro.action.COLLAPSE"
        const val ACTION_STOP = "com.artwidj.genshinmacro.action.STOP"
        private const val CHANNEL_ID = "rotation_macro_overlay"
        private const val NOTIFICATION_ID = 41
    }
}
