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
import android.graphics.Typeface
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
import kotlin.math.abs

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
            .setContentTitle("Rotation Macro · Bảng nổi")
            .setContentText("Bảng điều khiển đang hoạt động. Chưa chạy tự động hóa.")
            .setOngoing(true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Tắt bảng nổi", stopPendingIntent)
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
            if (collapsed) dp(96) else dp(292),
            if (collapsed) dp(56) else WindowManager.LayoutParams.WRAP_CONTENT,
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

        val view = if (collapsed) createBubble() else createPanel()
        try {
            windowManager.addView(view, params)
            overlayView = view
            view.alpha = 0f
            view.scaleX = if (collapsed) 0.88f else 0.96f
            view.scaleY = if (collapsed) 0.88f else 0.96f
            view.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(190L)
                .start()
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun createPanel(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(17), dp(15), dp(17), dp(15))
            background = glassBackground()
            elevation = dp(12).toFloat()
        }

        val header = TextView(this).apply {
            text = "◉  BẢNG ĐIỀU KHIỂN"
            setTextColor(Color.rgb(205, 232, 239))
            textSize = 12f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            letterSpacing = 0.06f
            setPadding(dp(3), dp(5), dp(3), dp(12))
        }
        attachDrag(header)
        root.addView(header)

        val title = TextView(this).apply {
            text = "Rotation Macro"
            setTextColor(Color.WHITE)
            textSize = 20f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(dp(3), 0, dp(3), dp(5))
        }
        attachDrag(title)
        root.addView(title)

        val description = TextView(this).apply {
            text = "Bản thử nghiệm P1\nChưa có chức năng tự động chạm hoặc giữ."
            setTextColor(Color.rgb(213, 225, 233))
            textSize = 13.5f
            setLineSpacing(dp(3).toFloat(), 1f)
            setPadding(dp(3), 0, dp(3), dp(15))
        }
        attachDrag(description)
        root.addView(description)

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val minimize = Button(this).apply {
            text = "Thu gọn"
            isAllCaps = false
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setOnClickListener { showOverlay(collapsed = true) }
        }
        val close = Button(this).apply {
            text = "Đóng"
            isAllCaps = false
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setOnClickListener { stopSelf() }
        }
        controls.addView(minimize, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
            marginEnd = dp(6)
        })
        controls.addView(close, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
            marginStart = dp(6)
        })
        root.addView(controls)

        attachDrag(root)
        return root
    }

    private fun createBubble(): View {
        val bubble = TextView(this).apply {
            text = "◉  GRM"
            textSize = 15f
            typeface = Typeface.create("sans-serif-bold", Typeface.NORMAL)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(64, 151, 177), Color.rgb(66, 153, 133))
            ).apply {
                cornerRadius = dp(28).toFloat()
                setStroke(dp(1), Color.argb(170, 220, 248, 248))
            }
            elevation = dp(12).toFloat()
            contentDescription = "Bảng Rotation Macro. Chạm để mở rộng hoặc kéo để di chuyển."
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
                    startX = currentX
                    startY = currentY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (abs(dx) > dp(5) || abs(dy) > dp(5)) moved = true
                    if (moved) updatePosition(startX + dx.toInt(), startY + dy.toInt())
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

    private fun attachDrag(view: View) {
        var downRawX = 0f
        var downRawY = 0f
        var startX = 0
        var startY = 0
        var moved = false

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = currentX
                    startY = currentY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (abs(dx) > dp(3) || abs(dy) > dp(3)) moved = true
                    if (moved) updatePosition(startX + dx.toInt(), startY + dy.toInt())
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> true
                else -> true
            }
        }
    }

    private fun updatePosition(x: Int, y: Int) {
        val metrics = resources.displayMetrics
        val view = overlayView ?: return
        currentX = x.coerceIn(0, (metrics.widthPixels - view.width).coerceAtLeast(0))
        currentY = y.coerceIn(0, (metrics.heightPixels - view.height).coerceAtLeast(0))
        val params = view.layoutParams as? WindowManager.LayoutParams ?: return
        params.x = currentX
        params.y = currentY
        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun glassBackground() = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(Color.argb(246, 31, 53, 70), Color.argb(242, 43, 83, 94))
    ).apply {
        cornerRadius = dp(25).toFloat()
        setStroke(dp(1), Color.argb(190, 190, 229, 232))
    }

    private fun removeOverlay() {
        overlayView?.let { view ->
            try {
                view.animate().cancel()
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
                "Bảng điều khiển nổi",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Duy trì bảng điều khiển nổi theo yêu cầu của người dùng."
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
