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
            .setContentText("Bảng điều khiển đang hoạt động.")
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

        val blurSupportedByApi = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val params = WindowManager.LayoutParams(
            if (collapsed) dp(104) else dp(286),
            if (collapsed) dp(48) else WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = currentX
            y = currentY
            if (blurSupportedByApi) {
                flags = flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                setBlurBehindRadius(dp(22))
            }
        }

        val view = if (collapsed) createBubble() else createPanel()
        val attached = try {
            windowManager.addView(view, params)
            true
        } catch (_: Exception) {
            if (blurSupportedByApi) {
                // Some OEM builds do not allow blur-behind for application overlays.
                // Retry with the translucent glass surface and no blur flag.
                params.flags = params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
                params.setBlurBehindRadius(0)
                try {
                    windowManager.addView(view, params)
                    true
                } catch (_: Exception) {
                    false
                }
            } else {
                false
            }
        }

        if (!attached) {
            stopSelf()
            return
        }

        overlayView = view
        isRunning = true
        view.alpha = 0f
        view.scaleX = if (collapsed) 0.94f else 0.97f
        view.scaleY = if (collapsed) 0.94f else 0.97f
        view.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(210L)
            .start()
    }

    private fun createPanel(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(17), dp(12), dp(17), dp(16))
            background = glassBackground(isBubble = false)
            elevation = dp(18).toFloat()
            clipToOutline = true
        }

        val dragIndicator = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(3).toFloat()
                setColor(Color.argb(155, 230, 244, 250))
            }
        }
        root.addView(
            dragIndicator,
            LinearLayout.LayoutParams(dp(34), dp(4)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                bottomMargin = dp(13)
            }
        )
        attachDrag(dragIndicator)

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val titleGroup = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val title = TextView(this).apply {
            text = "Rotation Macro"
            setTextColor(Color.WHITE)
            textSize = 17f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            letterSpacing = -0.015f
            maxLines = 1
        }
        val subtitle = TextView(this).apply {
            text = "BẢNG NỔI  ·  P1"
            setTextColor(Color.rgb(174, 192, 208))
            textSize = 10f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            letterSpacing = 0.075f
            maxLines = 1
            setPadding(0, dp(3), 0, 0)
        }
        titleGroup.addView(title)
        titleGroup.addView(subtitle)
        attachDrag(titleGroup)
        header.addView(
            titleGroup,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )

        val minimize = iconButton("−", "Thu gọn bảng nổi") {
            showOverlay(collapsed = true)
        }
        val close = iconButton("×", "Đóng bảng nổi") {
            stopSelf()
        }
        header.addView(minimize, LinearLayout.LayoutParams(dp(38), dp(38)).apply {
            marginStart = dp(7)
        })
        header.addView(close, LinearLayout.LayoutParams(dp(38), dp(38)).apply {
            marginStart = dp(7)
        })
        root.addView(header)
        attachDrag(root)
        attachDrag(header)
        return root
    }

    private fun iconButton(symbol: String, description: String, action: () -> Unit): TextView {
        return TextView(this).apply {
            text = symbol
            textSize = if (symbol == "×") 25f else 22f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            contentDescription = description
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(100, 235, 245, 250))
                setStroke(dp(1), Color.argb(48, 255, 255, 255))
            }
            elevation = dp(4).toFloat()
            isClickable = true
            isFocusable = false
            setOnClickListener { action() }
        }
    }

    private fun createBubble(): View {
        val bubble = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(16), 0, dp(16), 0)
            background = glassBackground(isBubble = true)
            elevation = dp(16).toFloat()
            contentDescription = "Bảng nổi Rotation Macro. Chạm để mở hoặc kéo để di chuyển."
        }
        val dot = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.rgb(101, 230, 208))
            }
            elevation = dp(4).toFloat()
        }
        bubble.addView(dot, LinearLayout.LayoutParams(dp(7), dp(7)).apply {
            marginEnd = dp(9)
        })
        val label = TextView(this).apply {
            text = "GRM"
            textSize = 13f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            letterSpacing = 0.11f
            setTextColor(Color.WHITE)
            maxLines = 1
        }
        bubble.addView(label)
        attachDrag(bubble)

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

    private fun glassBackground(isBubble: Boolean) = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        if (isBubble) {
            intArrayOf(Color.argb(226, 20, 33, 48), Color.argb(222, 26, 49, 61))
        } else {
            intArrayOf(Color.argb(232, 17, 27, 42), Color.argb(224, 28, 43, 59))
        }
    ).apply {
        cornerRadius = dp(if (isBubble) 26 else 27).toFloat()
        setStroke(dp(1), Color.argb(38, 255, 255, 255))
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
        isRunning = false
        removeOverlay()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        @Volatile
        var isRunning: Boolean = false
            private set

        const val ACTION_COLLAPSE = "com.artwidj.genshinmacro.action.COLLAPSE"
        const val ACTION_STOP = "com.artwidj.genshinmacro.action.STOP"
        private const val CHANNEL_ID = "rotation_macro_overlay"
        private const val NOTIFICATION_ID = 41
    }
}
