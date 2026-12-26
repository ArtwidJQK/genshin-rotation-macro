package com.artwidj.genshinmacro

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.Icon
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import com.artwidj.genshinmacro.data.Draft
import com.artwidj.genshinmacro.data.ViewportHelper
import com.artwidj.genshinmacro.di.AppContainer
import com.artwidj.genshinmacro.domain.engine.ExecutionPhase
import com.artwidj.genshinmacro.domain.engine.ExecutionSnapshot
import com.artwidj.genshinmacro.ui.calibration.LayerOwner
import com.artwidj.genshinmacro.ui.theme.AppPalette
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Foreground overlay service hosting the draggable floating control panel and GRM capsule.
 *
 * Preserves P1 window decisions strictly:
 * - Surface-only lighting, without window blur.
 * - Non-focusable, non-touch-modal window so touches outside pass straight through.
 * - Translucent navy gradient, subtle specular border, and elevation.
 * - START_NOT_STICKY; never auto-resumes execution on restart.
 */
class OverlayService : Service() {
    private val windowContext by lazy {
        if (Build.VERSION.SDK_INT >= 30) {
            val screen =
                getSystemService(android.hardware.display.DisplayManager::class.java)
                    .getDisplay(android.view.Display.DEFAULT_DISPLAY)
            createDisplayContext(screen)
                .createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null)
        } else this
    }
    private lateinit var windowManager: WindowManager
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var overlayView: View? = null
    private var isCollapsed: Boolean = true
    private var compactName: TextView? = null
    private var compactControl: TextView? = null
    private var currentX = 24
    private var currentY = 180

    // Live UI references updated from ExecutionCoordinator StateFlow
    private var statusTextView: TextView? = null
    private var detailTextView: TextView? = null
    private var renderedStyle = AppPalette.style
    private var renderedDark = AppPalette.dark
    private var startBtn: TextView? = null
    private var pauseResumeBtn: TextView? = null
    private var skipBtn: TextView? = null
    private var stopBtn: TextView? = null
    private var placeBtn: TextView? = null
    private var newBtn: TextView? = null
    private var placementDraft: Draft? = null
    private var latestSnapshot: ExecutionSnapshot = ExecutionSnapshot()

    private val screenOff =
        object : android.content.BroadcastReceiver() {
            override fun onReceive(context: android.content.Context, intent: Intent) {
                if (intent.action == Intent.ACTION_SCREEN_OFF) {
                    serviceScope.launch {
                        AppContainer.executionCoordinator.stop("Màn hình đã tắt.")
                    }
                    stopSelf()
                }
            }
        }

    private fun permits(v: com.artwidj.genshinmacro.domain.model.ViewportInfo): Boolean =
        isRunning &&
            owner == null &&
            placementDraft?.closed != false &&
            overlayView?.isAttachedToWindow == true &&
            Settings.canDrawOverlays(this) &&
            getSystemService(android.os.PowerManager::class.java).isInteractive &&
            !getSystemService(android.app.KeyguardManager::class.java).isKeyguardLocked &&
            ViewportHelper.currentViewport(windowContext, AppContainer.includeSystemInsets.value) ==
                v

    override fun onCreate() {
        super.onCreate()
        AppContainer.ensureInitialized(applicationContext)
        windowManager = windowContext.getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
        instance = java.lang.ref.WeakReference(this)
        registerReceiver(screenOff, android.content.IntentFilter(Intent.ACTION_SCREEN_OFF))
        serviceScope.launch {
            while (true) {
                kotlinx.coroutines.delay(500)
                if (
                    !Settings.canDrawOverlays(this@OverlayService) ||
                        (isRunning && overlayView?.isAttachedToWindow != true)
                ) {
                    stopSelf()
                    break
                }
            }
        }
        observeExecutionState()
    }

    private fun observeExecutionState() {
        serviceScope.launch {
            AppContainer.executionCoordinator.state.collectLatest { snapshot ->
                latestSnapshot = snapshot
                bindExecutionState(snapshot)
            }
        }
        serviceScope.launch {
            AppContainer.rotationRepository.activeRotationId.collectLatest {
                bindExecutionState(latestSnapshot)
            }
        }
        serviceScope.launch {
            AppContainer.rotationRepository.rotations.collectLatest {
                bindExecutionState(latestSnapshot)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            CALIBRATE -> {
                promoteToForeground()
                val draft = Draft.active
                if (draft == null || draft.closed || !Settings.canDrawOverlays(this)) stopSelf()
                else if (!latestSnapshot.phase.isActive) arm(draft)
                return START_NOT_STICKY
            }
            ACTION_STOP -> {
                serviceScope.launch {
                    AppContainer.executionCoordinator.stop("Đã dừng từ thông báo.")
                    stopSelf()
                }
                return START_NOT_STICKY
            }
            ACTION_EMERGENCY_STOP_EXECUTION -> {
                if (owner != null || !isRunning) stopSelf()
                serviceScope.launch {
                    AppContainer.executionCoordinator.stop("Đã dừng khẩn cấp từ thông báo.")
                }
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
        showOverlay(collapsed = true)
        return START_NOT_STICKY
    }

    private var owner: LayerOwner? = null

    private fun arm(draft: Draft) {
        placementDraft = draft
        removeOverlay()
        val params =
            WindowManager.LayoutParams(
                    -2,
                    -2,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                    PixelFormat.TRANSLUCENT,
                )
                .apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL }
        val prompt =
            android.widget.Button(this).apply {
                text = getString(R.string.place)
                setOnLongClickListener {
                    stopSelf()
                    true
                }
                setOnClickListener { openPlacement(draft) }
            }
        attachLayer(prompt, params)
    }

    private fun toast(message: String) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show()
    }

    /** Open or resume an explicitly requested draft without leaving the foreground screen. */
    private fun quickPlacement(createNew: Boolean = false) {
        if (latestSnapshot.phase.isActive || owner != null) {
            toast("Dừng chuỗi trước khi đặt điểm.")
            return
        }
        val pending = placementDraft?.takeUnless { it.closed || it !== Draft.active }
        if (pending != null) {
            if (createNew) toast("Lưu hoặc hủy nháp đang đặt trước khi tạo chuỗi mới.")
            openPlacement(pending)
            return
        }
        val repo = AppContainer.rotationRepository
        val active = if (createNew) null else (
            repo.rotations.value.firstOrNull { it.id == repo.activeRotationId.value }
                ?: repo.rotations.value.firstOrNull()
        )
        val draft = Draft.open(windowContext, active)
        placementDraft = draft
        if (!openPlacement(draft)) {
            placementDraft = null
            bindExecutionState(latestSnapshot)
        }
    }

    private fun openPlacement(draft: Draft): Boolean {
        if (draft.closed || draft !== Draft.active || latestSnapshot.phase.isActive ||
            !Settings.canDrawOverlays(this)) {
            toast("Không thể đặt điểm lúc này.")
            return false
        }
        val v = ViewportHelper.currentViewport(windowContext, AppContainer.includeSystemInsets.value)
        if (!v.isValid() || v.orientation != draft.value.orientation) {
            toast("Cần màn hình " + draft.value.orientation.displayName)
            return false
        }
        // Capture only on explicit user action; removing the layer restores touch pass-through.
        placementDraft = draft
        removeOverlay()
        val params = WindowManager.LayoutParams(
            -1, -1, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            if (Build.VERSION.SDK_INT >= 30) {
                setFitInsetsTypes(0)
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
        }
        val layer = LayerOwner().also { owner = it }
        attachLayer(layer.view(windowContext, draft) {
            if (draft.closed) placementDraft = null
            showOverlay(collapsed = true)
        }, params)
        return true
    }

    private fun attachLayer(view: View, params: WindowManager.LayoutParams) {
        runCatching { windowManager.addView(view, params) }
            .onSuccess {
                overlayView = view
                isRunning = true
            }
            .onFailure {
                android.widget.Toast.makeText(
                        this,
                        "Không thể mở lớp phủ",
                        android.widget.Toast.LENGTH_LONG,
                    )
                    .show()
                stopSelf()
            }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (owner != null) {
            stopSelf()
            return
        }
        if (statusTextView == null) return
        serviceScope.launch { AppContainer.executionCoordinator.stop("Cấu hình màn hình đã đổi.") }
        // Re-clamp overlay position so it never stays off-screen after rotation.
        overlayView?.post { updatePosition(currentX, currentY) }
    }

    private fun promoteToForeground() {
        val stopIntent = Intent(this, OverlayService::class.java).apply { action = ACTION_STOP }
        val stopPendingIntent =
            PendingIntent.getService(
                this,
                1,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        val emergencyIntent =
            Intent(this, OverlayService::class.java).apply {
                action = ACTION_EMERGENCY_STOP_EXECUTION
            }
        val emergencyPendingIntent =
            PendingIntent.getService(
                this,
                2,
                emergencyIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        val emergencyAction =
            Notification.Action.Builder(
                    Icon.createWithResource(this, android.R.drawable.ic_media_pause),
                    "Dừng chuỗi",
                    emergencyPendingIntent,
                )
                .build()
        val stopAction =
            Notification.Action.Builder(
                    Icon.createWithResource(this, android.R.drawable.ic_menu_close_clear_cancel),
                    "Tắt bảng nổi",
                    stopPendingIntent,
                )
                .build()

        val notification =
            Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .setContentTitle("Rotation Macro · Bảng nổi")
                .setContentText("Bảng điều khiển đang hoạt động. Chạm Dừng để ngừng ngay.")
                .setOngoing(true)
                .addAction(emergencyAction)
                .addAction(stopAction)
                .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun showOverlay(collapsed: Boolean) {
        removeOverlay()
        isCollapsed = collapsed
        renderedStyle = AppPalette.style
        renderedDark = AppPalette.dark

        val params =
            WindowManager.LayoutParams(
                    dp(if (collapsed) 228 else 292)
                        .coerceAtMost(resources.displayMetrics.widthPixels),
                    if (collapsed) dp(60) else WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT,
                )
                .apply {
                    gravity = Gravity.TOP or Gravity.START
                    x = currentX
                    y = currentY
                }

        val view = if (collapsed) createBubble() else createPanel()
        val attached =
            try {
                windowManager.addView(view, params)
                true
            } catch (_: Exception) {
                false
            }

        if (!attached) {
            stopSelf()
            return
        }

        overlayView = view
        isRunning = true
        view.visibility = if (editing) View.GONE else View.VISIBLE
        bindExecutionState(latestSnapshot)
        view.alpha = 0f
        view.scaleX = if (collapsed) 0.94f else 0.97f
        view.scaleY = if (collapsed) 0.94f else 0.97f
        view
            .animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(AppPalette.style.duration.toLong())
            .start()
        view.post { updatePosition(currentX, currentY) }
    }

    private fun createPanel(): View {
        val root =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(12), dp(16), dp(14))
                background = glassBackground(isBubble = false)
                elevation = dp(18).toFloat()
                clipToOutline = true
            }

        val dragIndicator =
            View(this).apply {
                background =
                    GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = dp(3).toFloat()
                        setColor(Color.argb(155, 230, 244, 250))
                    }
            }
        root.addView(
            dragIndicator,
            LinearLayout.LayoutParams(dp(34), dp(4)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                bottomMargin = dp(10)
            },
        )
        attachDrag(dragIndicator)

        val header =
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

        val titleGroup = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val title =
            TextView(this).apply {
                text = getString(R.string.app_name)
                setTextColor(AppPalette.PrimaryText.toArgb())
                textSize = 16f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                letterSpacing = -0.015f
                maxLines = 1
            }
        val subtitle =
            TextView(this).apply {
                text = getString(R.string.idle)
                setTextColor(Color.rgb(130, 221, 255))
                textSize = 10f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                letterSpacing = 0.08f
                maxLines = 1
                setPadding(0, dp(2), 0, 0)
            }
        statusTextView = subtitle
        titleGroup.addView(title)
        titleGroup.addView(subtitle)
        attachDrag(titleGroup)
        header.addView(
            titleGroup,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
        )

        val minimize = iconButton("−", "Thu gọn bảng nổi") { showOverlay(collapsed = true) }
        val close =
            iconButton("×", "Đóng bảng nổi") {
                serviceScope.launch {
                    AppContainer.executionCoordinator.stop("Đã đóng bảng nổi.")
                    stopSelf()
                }
            }
        header.addView(
            minimize,
            LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginStart = dp(6) },
        )
        header.addView(
            close,
            LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginStart = dp(6) },
        )
        root.addView(header)

        val detail =
            TextView(this).apply {
                text = getString(R.string.ready)
                setTextColor(AppPalette.SecondaryText.toArgb())
                textSize = 11f
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setPadding(0, dp(8), 0, dp(10))
            }
        detailTextView = detail
        attachDrag(detail)
        root.addView(detail)

        // Hybrid execution controls row: Start | Pause/Resume | Skip | Stop
        val controls =
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

        val start = controlChip("▶", "Chạy chuỗi", accent = true) { triggerStartFromOverlay() }
        val pauseResume =
            controlChip("❚❚", "Tạm dừng / Tiếp tục") {
                val phase = latestSnapshot.phase
                serviceScope.launch {
                    if (phase.canPause) {
                        AppContainer.executionCoordinator.pause()
                    } else if (phase.canResume) {
                        AppContainer.executionCoordinator.resume()
                    }
                }
            }
        val skip =
            controlChip("⏭", "Bỏ qua 1 bước") {
                serviceScope.launch { AppContainer.executionCoordinator.skip() }
            }
        val stop =
            controlChip("■", "Dừng khẩn cấp", danger = true) {
                serviceScope.launch {
                    AppContainer.executionCoordinator.stop("Đã dừng từ bảng nổi.")
                }
            }

        startBtn = start
        pauseResumeBtn = pauseResume
        skipBtn = skip
        stopBtn = stop

        val chipLp = { marginEndDp: Int ->
            LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(marginEndDp) }
        }
        controls.addView(start, chipLp(6))
        controls.addView(pauseResume, chipLp(6))
        controls.addView(skip, chipLp(6))
        controls.addView(stop, chipLp(0))
        root.addView(controls)
        val setup = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        placeBtn = controlChip("Đặt điểm", "Đặt điểm trên màn hình", accent = true) {
            quickPlacement()
        }.also { setup.addView(it, chipLp(6)) }
        newBtn = controlChip("+ Chuỗi", "Tạo chuỗi mới trên màn hình") {
            quickPlacement(createNew = true)
        }.also { setup.addView(it, chipLp(0)) }
        root.addView(setup, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })

        attachDrag(root)
        attachDrag(header)
        return root
    }

    private fun triggerStartFromOverlay() {
        if (placementDraft?.closed == false) {
            quickPlacement()
            return
        }
        val repo = AppContainer.rotationRepository
        val activeId = repo.activeRotationId.value
        val rotation =
            repo.rotations.value.firstOrNull { it.id == activeId }
                ?: repo.rotations.value.firstOrNull()
        if (rotation == null) {
            android.widget.Toast.makeText(
                    this,
                    "Hãy tạo và chọn chuỗi.",
                    android.widget.Toast.LENGTH_SHORT,
                )
                .show()
            detailTextView?.text = getString(R.string.empty)
            return
        }
        val includeInsets = AppContainer.includeSystemInsets.value
        val viewport =
            ViewportHelper.currentViewport(windowContext, includeSystemInsets = includeInsets)
        val profile = AppContainer.calibrationRepository.getProfile(rotation.orientation)

        serviceScope.launch {
            AppContainer.executionCoordinator.start(
                rotation = rotation,
                viewport = viewport,
                calibrationProfile = profile,
                requireCalibrationMatch = true,
            )
        }
    }

    private fun bindExecutionState(snapshot: ExecutionSnapshot) {
        val pending = placementDraft?.takeUnless { it.closed || it !== Draft.active }
        if (pending == null) placementDraft = null
        val phaseColor =
            when (snapshot.phase) {
                ExecutionPhase.RUNNING -> Color.rgb(130, 221, 255)
                ExecutionPhase.PAUSED -> Color.rgb(255, 193, 125)
                ExecutionPhase.ERROR -> Color.rgb(255, 125, 135)
                ExecutionPhase.COMPLETED -> Color.rgb(140, 215, 224)
                else -> Color.rgb(174, 192, 208)
            }

        val statusLabel =
            if (snapshot.totalSteps > 0 && snapshot.phase.isActive) {
                "${snapshot.phase.displayName.uppercase()}  ·  ${snapshot.progressText}"
            } else {
                snapshot.phase.displayName.uppercase()
            }
        compactControl?.apply {
            text = if (pending != null) "✎" else if (snapshot.phase.canPause) "Ⅱ" else "▶"
            contentDescription =
                when {
                    pending != null -> "Tiếp tục đặt điểm"
                    snapshot.phase.canPause -> "Tạm dừng"
                    snapshot.phase.canResume -> "Tiếp tục"
                    else -> "Chạy chuỗi"
                }
            isEnabled =
                snapshot.phase.canStart || snapshot.phase.canPause || snapshot.phase.canResume
        }
        statusTextView?.text =
            if (snapshot.phase.isActive || snapshot.phase == ExecutionPhase.COMPLETED)
                "${snapshot.loopText} · ${snapshot.phase.displayName}"
            else statusLabel
        statusTextView?.setTextColor(
            if (AppPalette.dark) phaseColor else AppPalette.Accent.toArgb()
        )

        val activeName =
            AppContainer.rotationRepository.let { repo ->
                val id = repo.activeRotationId.value
                repo.rotations.value.firstOrNull { it.id == id }?.name
            }
        compactName?.text =
            if (snapshot.phase.isActive) snapshot.rotationName else activeName ?: "Chưa chọn"
        if (pending != null) {
            compactName?.text = "Nháp · ${pending.value.name}"
            statusTextView?.text = "${pending.value.steps.size} bước · Tiếp tục đặt"
        }
        if (pending == null && snapshot.phase == ExecutionPhase.ERROR && isCollapsed)
            compactName?.text = getString(R.string.view_error)
        detailTextView?.text =
            if (pending != null) "Nháp · ${pending.value.steps.size} bước · Đặt tiếp, Xong hoặc Hủy"
            else when (snapshot.phase) {
                ExecutionPhase.IDLE ->
                    if (activeName != null) "Đã chọn: $activeName" else "Chưa chọn chuỗi thao tác."
                else -> snapshot.statusMessage
            }

        // Update button enabled states and opacity.
        placeBtn?.text = if (pending != null) "Đặt tiếp" else "Đặt điểm"
        updateChipState(placeBtn, !snapshot.phase.isActive)
        updateChipState(newBtn, !snapshot.phase.isActive && pending == null)
        updateChipState(startBtn, snapshot.phase.canStart && pending == null)
        pauseResumeBtn?.text = if (snapshot.phase.canResume) "▶" else "❚❚"
        updateChipState(pauseResumeBtn, snapshot.phase.canPause || snapshot.phase.canResume)
        updateChipState(skipBtn, snapshot.phase.canSkip && !snapshot.betweenLoops)
        updateChipState(stopBtn, snapshot.phase.canStop)
    }

    private fun updateChipState(view: TextView?, enabled: Boolean) {
        view ?: return
        view.isEnabled = enabled
        view.alpha = if (enabled) 1f else 0.36f
    }

    private fun controlChip(
        label: String,
        description: String,
        accent: Boolean = false,
        danger: Boolean = false,
        action: () -> Unit,
    ): TextView {
        val fillColor =
            when {
                danger -> AppPalette.Danger.copy(.25f).toArgb()
                accent -> AppPalette.Accent.copy(.24f).toArgb()
                else -> AppPalette.PrimaryText.copy(.12f).toArgb()
            }
        return TextView(this).apply {
            text = label
            textSize = 14f
            setTextColor(AppPalette.PrimaryText.toArgb())
            gravity = Gravity.CENTER
            contentDescription = description
            background =
                GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(12).toFloat()
                    setColor(fillColor)
                    setStroke(dp(1), Color.argb(77, 153, 221, 255))
                }
            isClickable = true
            isFocusable = true
            setOnClickListener {
                if (AppPalette.style.haptic)
                    performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                if (AppPalette.style.duration > 0) {
                    animate().cancel()
                    scaleX = .94f
                    scaleY = .94f
                    animate().scaleX(1f).scaleY(1f).setDuration(AppPalette.style.duration.toLong()).start()
                }
                action()
            }
        }
    }

    private fun iconButton(symbol: String, description: String, action: () -> Unit): TextView {
        return TextView(this).apply {
            text = symbol
            textSize = if (symbol == "×") 23f else 20f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setTextColor(AppPalette.PrimaryText.toArgb())
            gravity = Gravity.CENTER
            contentDescription = description
            background =
                GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.argb(105, 98, 174, 220))
                    setStroke(dp(1), Color.argb(48, 255, 255, 255))
                }
            elevation = dp(4).toFloat()
            isClickable = true
            isFocusable = true
            setOnClickListener {
                if (AppPalette.style.haptic)
                    performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                if (AppPalette.style.duration > 0) {
                    animate().cancel()
                    scaleX = .94f
                    scaleY = .94f
                    animate().scaleX(1f).scaleY(1f).setDuration(AppPalette.style.duration.toLong()).start()
                }
                action()
            }
        }
    }

    private fun createBubble(): View {
        val bubble =
            LinearLayout(this).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), 0, dp(6), 0)
                background = glassBackground(true)
                elevation = dp(8).toFloat()
            }
        val labels =
            CapsuleHandle(this) { showOverlay(false) }.apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                contentDescription = "Mở bảng điều khiển hoặc kéo để di chuyển"
                isClickable = true
                isFocusable = true
            }
        compactName =
            TextView(this).apply {
                textSize = 13f
                setTextColor(AppPalette.PrimaryText.toArgb())
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                labels.addView(this)
            }
        statusTextView =
            TextView(this).apply {
                textSize = 11f
                maxLines = 1
                labels.addView(this)
            }
        bubble.addView(labels, LinearLayout.LayoutParams(0, -1, 1f))
        compactControl =
            controlChip("▶", "Chạy") {
                    when {
                        placementDraft?.closed == false -> quickPlacement()
                        latestSnapshot.phase.canStart -> triggerStartFromOverlay()
                        latestSnapshot.phase.canPause ->
                            serviceScope.launch { AppContainer.executionCoordinator.pause() }
                        latestSnapshot.phase.canResume ->
                            serviceScope.launch { AppContainer.executionCoordinator.resume() }
                    }
                }
                .also { bubble.addView(it, dp(48), dp(48)) }
        stopBtn =
            controlChip("■", "Dừng khẩn cấp", danger = true) {
                    serviceScope.launch { AppContainer.executionCoordinator.stop() }
                }
                .also { bubble.addView(it, dp(48), dp(48)) }

        var downRawX = 0f
        var downRawY = 0f
        var startX = 0
        var startY = 0
        var moved = false

        labels.setOnTouchListener { touched, event ->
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
                    if (!moved) touched.performClick()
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

        view.setOnTouchListener { touched, event ->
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
                MotionEvent.ACTION_UP -> {
                    if (!moved) touched.performClick()
                    true
                }
                MotionEvent.ACTION_CANCEL -> true
                else -> true
            }
        }
    }

    private fun updatePosition(x: Int, y: Int) {
        val metrics = ViewportHelper.currentViewport(windowContext, true)
        val view = overlayView ?: return
        currentX =
            x.coerceIn(
                metrics.insetLeftPx,
                (metrics.widthPx - metrics.insetRightPx - view.width).coerceAtLeast(
                    metrics.insetLeftPx
                ),
            )
        currentY =
            y.coerceIn(
                metrics.insetTopPx,
                (metrics.heightPx - metrics.insetBottomPx - view.height).coerceAtLeast(
                    metrics.insetTopPx
                ),
            )
        val params = view.layoutParams as? WindowManager.LayoutParams ?: return
        params.x = currentX
        params.y = currentY
        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun glassBackground(isBubble: Boolean) =
        GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    androidx.compose.ui.graphics.lerp(AppPalette.SurfaceGlass, AppPalette.Accent, .13f).toArgb(),
                    AppPalette.SurfaceGlass.toArgb(),
                    androidx.compose.ui.graphics
                        .lerp(AppPalette.SurfaceGlass, AppPalette.Accent, .07f)
                        .toArgb(),
                ),
            )
            .apply {
                cornerRadius = dp(if (isBubble) 26 else 27).toFloat()
                setStroke(dp(1), Color.argb(90, 153, 221, 255))
            }

    private fun removeOverlay() {
        compactName = null
        compactControl = null
        statusTextView = null
        detailTextView = null
        startBtn = null
        pauseResumeBtn = null
        skipBtn = null
        stopBtn = null
        placeBtn = null
        newBtn = null
        overlayView?.let { view ->
            try {
                view.animate().cancel()
                windowManager.removeView(view)
            } catch (_: Exception) {
                // The system may already have detached the overlay window.
            }
        }
        overlayView = null
        owner?.destroy()
        owner = null
    }

    private fun createNotificationChannel() {
        val channel =
            NotificationChannel(
                    CHANNEL_ID,
                    "Bảng điều khiển nổi",
                    NotificationManager.IMPORTANCE_LOW,
                )
                .apply { description = "Duy trì bảng điều khiển nổi theo yêu cầu của người dùng." }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        instance = null
        unregisterReceiver(screenOff)
        isRunning = false
        // Guarantee no execution continues headless after the overlay service is destroyed.
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).launch {
            AppContainer.executionCoordinator.stop(
                "Bảng nổi đã dừng; chuỗi thao tác đã ngắt an toàn."
            )
        }
        serviceScope.cancel()
        removeOverlay()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private val live = kotlinx.coroutines.flow.MutableStateFlow(false)
        val running: kotlinx.coroutines.flow.StateFlow<Boolean> = live
        var isRunning: Boolean
            get() = live.value
            private set(value) {
                live.value = value
            }

        private var editing = false

        fun editorVisible(visible: Boolean) {
            editing = visible
            instance?.get()?.let { service ->
                if (service.owner == null && service.statusTextView != null) {
                    if (visible)
                        service.serviceScope.launch {
                            AppContainer.executionCoordinator.stop("Đã mở trình sửa.")
                        }
                    if (
                        !visible &&
                            (service.renderedStyle != AppPalette.style ||
                                service.renderedDark != AppPalette.dark)
                    ) {
                        service.showOverlay(service.isCollapsed)
                    } else
                        service.overlayView?.visibility = if (visible) View.GONE else View.VISIBLE
                }
            }
        }

        private var instance: java.lang.ref.WeakReference<OverlayService>? = null

        fun allowed(v: com.artwidj.genshinmacro.domain.model.ViewportInfo) =
            instance?.get()?.permits(v) == true

        const val CALIBRATE = "calibrate"
        const val ACTION_COLLAPSE = "com.artwidj.genshinmacro.action.COLLAPSE"
        const val ACTION_STOP = "com.artwidj.genshinmacro.action.STOP"
        const val ACTION_EMERGENCY_STOP_EXECUTION =
            "com.artwidj.genshinmacro.action.EMERGENCY_STOP_EXECUTION"
        private const val CHANNEL_ID = "rotation_macro_overlay"
        private const val NOTIFICATION_ID = 41
    }
}

/** Use the same expansion path for taps and accessibility click actions. */
private class CapsuleHandle(context: android.content.Context, private val expand: () -> Unit) :
    LinearLayout(context) {
    override fun performClick(): Boolean {
        super.performClick()
        expand()
        return true
    }
}
