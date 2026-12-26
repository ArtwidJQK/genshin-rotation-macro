package com.artwidj.genshinmacro.ui.calibration

import android.content.Context
import android.graphics.Paint
import android.view.MotionEvent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import androidx.savedstate.*
import com.artwidj.genshinmacro.data.*
import com.artwidj.genshinmacro.di.AppContainer
import com.artwidj.genshinmacro.domain.engine.GestureCommand
import com.artwidj.genshinmacro.domain.model.*
import com.artwidj.genshinmacro.ui.editor.*
import com.artwidj.genshinmacro.ui.theme.*
import kotlin.math.hypot

class LayerOwner : SavedStateRegistryOwner, ViewModelStoreOwner {
    override val lifecycle = LifecycleRegistry(this)
    override val viewModelStore = ViewModelStore()
    private val controller = SavedStateRegistryController.create(this)
    override val savedStateRegistry
        get() = controller.savedStateRegistry

    fun view(context: Context, draft: Draft, exit: () -> Unit): ComposeView {
        controller.performRestore(null)
        lifecycle.currentState = Lifecycle.State.RESUMED
        return ComposeView(context).apply {
            setViewTreeLifecycleOwner(this@LayerOwner)
            setViewTreeSavedStateRegistryOwner(this@LayerOwner)
            setViewTreeViewModelStoreOwner(this@LayerOwner)
            setContent { GenshinMacroTheme { Layer(draft, exit) } }
        }
    }

    fun destroy() {
        lifecycle.currentState = Lifecycle.State.DESTROYED
        viewModelStore.clear()
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun Layer(draft: Draft, exit: () -> Unit) {
    val context = LocalContext.current
    fun viewport() = ViewportHelper.currentViewport(context, AppContainer.includeSystemInsets.value)
    val v = remember { viewport() }
    val r = draft.value
    val activeStep = r.steps.find { it.id == draft.captureStepId }
    val markers = remember(r, activeStep?.id) {
        r.markers().filter { it.step?.id == activeStep?.id }
    }
    var selected by remember { mutableStateOf<Pair<String, Int>?>(null) }
    val marker = markers.find { it.key == selected }
    var target by remember { mutableStateOf(draft.captureGroupId) }
    var freePlacement by remember { mutableStateOf(draft.captureFree) }
    var pendingName by remember { mutableStateOf(activeStep?.label ?: draft.captureStepName.ifBlank { "Bước ${r.steps.size + 1}" }) }
    var mode by remember { mutableStateOf(draft.captureMode) }
    var placementRepeat by remember { mutableStateOf(draft.captureRepeat) }
    var placementOffset by remember { mutableStateOf(draft.captureOffset) }
    var placing by remember { mutableStateOf(true) }
    var placementKind by remember { mutableStateOf(draft.captureKind) }
    var placementDelay by remember { mutableStateOf(draft.captureDelay) }
    var placementHold by remember { mutableStateOf(draft.captureHold) }
    var expanded by remember { mutableStateOf(false) }
    var top by remember { mutableStateOf(v.orientation == ScreenOrientation.LANDSCAPE) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var drag by remember { mutableStateOf<NormalizedPoint?>(null) }
    var moving by remember { mutableStateOf(false) }
    var cancelledGesture by remember { mutableStateOf(false) }
    val density = LocalDensity.current.density
    val paint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = 13 * density
        }
    }
    val accent = AppPalette.Accent
    val emphasis by
        animateFloatAsState(
            if (moving) 1.2f else 1f,
            animationSpec = tween(AppPalette.style.duration),
            label = "Marker emphasis",
        )
    val destination = activeStep?.groups?.find { it.id == target }
    val actualMode = destination?.mode ?: mode
    fun chooseStep(s: RotationStep?) {
        draft.captureStepId = s?.id
        target = s?.groups?.lastOrNull()?.id
        draft.captureGroupId = target
        mode = s?.groups?.lastOrNull()?.mode ?: ExecutionMode.SEQUENTIAL
        draft.captureMode = mode
        pendingName = s?.label ?: "Bước ${r.steps.size + 1}"
        draft.captureStepName = pendingName
        freePlacement = false
        selected = null
        placing = true
    }
    fun chooseGroup(g: ActionGroup?) {
        target = g?.id
        draft.captureGroupId = target
        if (g != null) mode = g.mode
        draft.captureMode = mode
        selected = null
        placing = true
    }
    val pulseState = if (AppPalette.style.duration > 0 && marker != null) {
        val transition = rememberInfiniteTransition(label = "Ocean marker")
        transition.animateFloat(
            0f, 1f, infiniteRepeatable(tween(1350, easing = LinearEasing)),
            label = "Halo phase"
        )
    } else null
    fun change(m: Marker, a: RotationAction) =
        draft.update(r.modify(m) { list, i -> list.replace(i, a) })
    fun point(m: Marker) = v.denormalize(if (selected == m.key) drag ?: m.point else m.point)!!
    fun finish(save: Boolean) {
        if (save) {
            if (!v.isValid() || viewport() != v || r.orientation != v.orientation) {
                expanded = true
                draft.message = "Sai vùng đo hoặc hướng. Thoát và mở lại."
                return
            }
            if (
                !AppContainer.calibrationRepository.saveProfile(
                    CalibrationProfile(v.orientation, v)
                )
            ) {
                draft.message = "Không thể lưu vùng đo"
                return
            }
        }
        if (draft.finish(save)) exit()
    }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(.09f))) {
        Canvas(
            Modifier.fillMaxSize()
                .onGloballyPositioned { origin = it.positionOnScreen() }
                .pointerInteropFilter { event ->
                    val x = event.rawX
                    val y = event.rawY
                    val p = v.normalize(x, y)
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            drag = null
                            cancelledGesture = false
                            val hit =
                                if (placing) null else markers
                                    .minByOrNull { hypot(point(it).x - x, point(it).y - y) }
                                    ?.takeIf {
                                        hypot(point(it).x - x, point(it).y - y) <= 24 * density
                                    }
                            selected = hit?.key
                            moving = hit != null
                            expanded = false
                        }
                        MotionEvent.ACTION_MOVE -> if (moving && p != null) drag = p
                        MotionEvent.ACTION_CANCEL,
                        MotionEvent.ACTION_POINTER_DOWN -> {
                            moving = false
                            drag = null
                            cancelledGesture = true
                            return@pointerInteropFilter true
                        }
                        MotionEvent.ACTION_UP -> {
                            val m = markers.find { it.key == selected }
                            val didDrag = drag != null
                            if (moving && m != null) {
                                drag?.let {
                                    change(
                                        m,
                                        m.action.edit(path = m.action.points.replace(m.vertex, it)),
                                    )
                                }
                            } else if (p != null && placing && !cancelledGesture) {
                                val latest = draft.value
                                val step = latest.steps.find { it.id == draft.captureStepId }
                                val activeGroup = step?.groups?.find { it.id == target }
                                val groupMode = activeGroup?.mode ?: mode
                                val delay = if (groupMode == ExecutionMode.PARALLEL) 0L else placementDelay
                                val repeat = if (groupMode == ExecutionMode.PARALLEL) 1 else placementRepeat
                                val offset = if (groupMode == ExecutionMode.PARALLEL) placementOffset else 0L
                                val a = if (placementKind == Kind.HOLD)
                                    RotationAction.Hold(point = p, durationMs = placementHold, delayAfterMs = delay, repeatCount = repeat, startOffsetMs = offset)
                                else RotationAction.Tap(point = p, delayAfterMs = delay, holdDurationMs = placementHold, repeatCount = repeat, startOffsetMs = offset)
                                val next = if (freePlacement) latest.place(a, null)
                                    else latest.appendToStep(a, step?.id, activeGroup?.id, pendingName, groupMode)
                                draft.update(next)
                                val placed = draft.value.markers().find { it.action.id == a.id }
                                if (placed != null) {
                                    draft.captureStepId = placed.step?.id
                                    target = placed.group?.id
                                    draft.captureGroupId = target
                                    selected = a.id to 0
                                }
                            }
                            drag = null
                            moving = false
                            expanded = !placing && selected != null && !didDrag
                        }
                    }
                    true
                }
        ) {
            var previous = Offset.Zero
            markers.forEach { m ->
                val p = point(m)
                val at = Offset(p.x, p.y) - origin
                if (m.vertex > 0) drawLine(Color.White, previous, at, 2 * density)
                previous = at
            }
            fun drawMarker(index: Int, m: Marker) {
                val p = point(m)
                val at = Offset(p.x, p.y) - origin
                val active = selected == m.key
                val radius = (if (active) 19f * emphasis else 14f) * density
                if (active) {
                    val pulse = pulseState?.value ?: 0f
                    drawCircle(Brush.radialGradient(listOf(accent.copy(.38f), Color.Transparent),
                        center = at, radius = radius * 2.6f), radius * 2.6f, at)
                    drawCircle(accent.copy(.6f * (1f - pulse)), radius * (1.15f + pulse * .9f), at,
                        style = Stroke(2f * density))
                }
                drawCircle(Brush.radialGradient(listOf(Color(0xFFBDF3FF), accent.copy(.9f), Color(0xFF274B73)),
                    center = at - Offset(radius * .25f, radius * .3f), radius = radius * 1.6f), radius, at)
                drawCircle(Color(0xE5143551), radius - 2 * density, at)
                drawCircle(Color.White.copy(.22f), radius - 3 * density, at, style = Stroke(density))
                paint.color = android.graphics.Color.WHITE
                drawIntoCanvas {
                    it.nativeCanvas.drawText(
                        if (m.action.repeatCount > 1) "×${m.action.repeatCount}" else (index + 1).toString(),
                        at.x,
                        at.y + 4 * density,
                        paint,
                    )
                }
            }
            markers.forEachIndexed { i, m -> if (m != marker) drawMarker(i, m) }
            if (marker != null) drawMarker(markers.indexOf(marker), marker)
        }
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
            val keyboard = WindowInsets.ime.getBottom(LocalDensity.current) > 0
            val limit = if (expanded) maxHeight * .92f else maxHeight * .65f
            Surface(
                Modifier.align(if (top) Alignment.TopCenter else Alignment.BottomCenter)
                    .widthIn(max = 520.dp)
                    .heightIn(max = limit),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface.copy(alpha = .90f),
                border = BorderStroke(1.dp, AppPalette.Accent.copy(.32f)),
            ) {
                Column(Modifier.padding(horizontal = 12.dp)) {
                    // On keyboard open reserve space for the fields, not the control rails.
                    if (!keyboard) {
                    Tools {
                        Tool("Xong", selected = true) { finish(true) }
                        Tool("Thao tác tay") {
                            draft.captureKind = placementKind
                            draft.captureDelay = placementDelay
                            draft.captureHold = placementHold
                            draft.captureRepeat = placementRepeat
                            draft.captureOffset = placementOffset
                            draft.captureGroupId = target
                            draft.captureMode = actualMode
                            draft.captureStepName = pendingName
                            draft.captureFree = freePlacement
                            exit()
                        }
                        Tool(if (top) "Xuống" else "Lên") { top = !top }
                        Tool("Hủy") { finish(false) }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Tool("+ Bước", selected = activeStep == null && !freePlacement) { chooseStep(null); expanded = true }
                        LazyRow(Modifier.weight(1f)) {
                            items(r.steps, key = { it.id }) { s ->
                                Tool(s.label, selected = s.id == activeStep?.id) { chooseStep(s); expanded = false }
                            }
                        }
                        Tool(if (expanded) "Gọn" else "Tên") { if (expanded) expanded = false else { placing = true; expanded = true } }
                    }
                    Tools {
                        Tool("Đặt TAP", selected = placing && placementKind == Kind.TAP) {
                            placing = true
                            placementKind = Kind.TAP
                            expanded = false
                        }
                        Tool("Đặt HOLD", selected = placing && placementKind == Kind.HOLD) {
                            placing = true
                            placementKind = Kind.HOLD
                            expanded = false
                        }
                        Tool("Sửa điểm", selected = !placing) {
                            placing = false
                            expanded = !expanded && marker != null
                        }
                        Tool(if (actualMode == ExecutionMode.PARALLEL) "∥ +${placementOffset}ms" else "→ Nối tiếp · ×$placementRepeat") { expanded = true }
                        Tool("Hoàn tác", draft.canUndo) { draft.undo() }
                        Tool(if (expanded) "Gọn" else "Chi tiết") { expanded = !expanded }
                    }
                    }
                    Column(
                        Modifier.weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .animateContentSize(tween(AppPalette.style.duration))
                    ) {
                        val px = marker?.let { point(it) }
                        Text(
                            if (placing)
                                "${activeStep?.label ?: pendingName} · ${activeStep?.groups?.sumOf { it.actions.size } ?: 0} action · " +
                                    (if (freePlacement) "Tự do" else if (actualMode == ExecutionMode.PARALLEL) "Cùng lúc" else "Nối tiếp") +
                                    " · Chạm để thêm"
                            else if (px == null) "Chạm số để chọn hoặc kéo điểm"
                            else "#${markers.indexOf(marker)+1} · ${marker?.step?.label ?: "Tự do"} · ${px.x.toInt()}, ${px.y.toInt()} px"
                        )
                        if (draft.message !in listOf("Bản nháp", "Đang lưu nháp…", "Đã lưu nháp"))
                            Text(draft.message, color = AppPalette.Info)
                        if (expanded) {
                            if (!placing) {
                            LazyRow(Modifier.fillMaxWidth()) {
                                itemsIndexed(
                                    markers,
                                    key = { _, m -> "${m.action.id}:${m.vertex}" },
                                ) { i, m ->
                                    Tool("#${i+1}", selected = m == marker) {
                                        selected = m.key
                                        placing = false
                                    }
                                }
                            }
                            if (marker != null)
                                key(marker.action.id) {
                                    val a = marker.action
                                    val list = marker.group?.actions ?: r.free
                                    val index = list.indexOf(a)
                                    Text(
                                        "Action · nhóm ${marker.step?.groups?.indexOf(marker.group)?.plus(1) ?: "tự do"}"
                                    )
                                    Tools {
                                        Tool("Sao") {
                                            val copy = a.withId(freshId())
                                            draft.update(r.place(copy, marker.group?.id))
                                            selected = copy.id to marker.vertex
                                        }
                                        Tool("Xóa") { draft.update(r.without(a.id)) }
                                        for (d in listOf(-1, 1)) Tool(
                                            if (d < 0) "Trước" else "Sau",
                                            index + d in list.indices,
                                        ) {
                                            draft.update(
                                                r.modify(marker) { actions, i ->
                                                    actions.move(i, i + d)
                                                }
                                            )
                                        }
                                    }
                                    Text("Chuyển action tới", color = AppPalette.Info)
                                    Tools {
                                        Tool("Tự do", marker.group != null && a.startOffsetMs == 0L) {
                                            draft.update(r.without(a.id).place(a, null))
                                            chooseStep(null)
                                            freePlacement = true
                                            placing = false
                                            selected = a.id to marker.vertex
                                        }
                                        r.steps.forEach { step ->
                                            step.groups.forEachIndexed { i, g ->
                                                val fits = (g.mode == ExecutionMode.SEQUENTIAL && a.startOffsetMs == 0L) ||
                                                    (g.mode == ExecutionMode.PARALLEL && a.repeatCount == 1 && a.delayAfterMs == 0L && a !is RotationAction.Delay)
                                                Tool("${step.label} · ${i+1}", g.id != marker.group?.id && fits) {
                                                    val next = r.without(a.id).place(a, g.id)
                                                    draft.update(next)
                                                    if (draft.value == next) {
                                                        chooseStep(step)
                                                        chooseGroup(g)
                                                        placing = false
                                                        selected = a.id to marker.vertex
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    ActionFields(
                                        a,
                                        marker.group?.mode == ExecutionMode.PARALLEL,
                                        markerOnly = true,
                                    ) {
                                        change(marker, it)
                                    }
                                }
                            } else {
                            if (r.steps.isEmpty()) Field("Tên chuỗi", r.name) { raw ->
                                (raw.isNotBlank() && raw.length <= Rotation.MAX_NAME_LENGTH).also { ok ->
                                    if (ok) draft.update(r.copy(name = raw))
                                }
                            }
                            key(activeStep?.id) {
                                Field("Tên bước / nhân vật", activeStep?.label ?: pendingName) { raw ->
                                    (raw.isNotBlank() && raw.length <= RotationStep.MAX_LABEL_LENGTH).also { ok ->
                                        if (ok) {
                                            pendingName = raw
                                            draft.captureStepName = raw
                                            activeStep?.let { step ->
                                                draft.update(r.copy(steps = r.steps.map { if (it.id == step.id) it.copy(label = raw) else it }))
                                            }
                                        }
                                    }
                                }
                            }
                            Text("Nhóm chạy trong bước", color = AppPalette.Info)
                            Tools {
                                activeStep?.groups?.forEachIndexed { i, g ->
                                    Tool("${i+1} ${if (g.mode == ExecutionMode.PARALLEL) "∥" else "→"}", selected = g.id == destination?.id) { chooseGroup(g) }
                                }
                                Tool("+ Nhóm →", selected = destination == null && mode == ExecutionMode.SEQUENTIAL && !freePlacement) {
                                    mode = ExecutionMode.SEQUENTIAL; chooseGroup(null); freePlacement = false
                                }
                                Tool("+ Nhóm ∥", selected = destination == null && mode == ExecutionMode.PARALLEL && !freePlacement) {
                                    mode = ExecutionMode.PARALLEL; chooseGroup(null); freePlacement = false
                                }
                            }
                            Text("∥ = chạm/giữ cùng lúc. → = từng action theo thứ tự. Nhóm mới tạo khi đặt điểm đầu tiên.", style = MaterialTheme.typography.labelSmall)
                            if (destination != null) Tools {
                                Tool("Nhóm → (bỏ lệch)", selected = actualMode == ExecutionMode.SEQUENTIAL) {
                                    draft.update(r.changeGroupMode(destination.id, ExecutionMode.SEQUENTIAL))
                                }
                                Tool("Nhóm ∥ (bỏ nghỉ)", destination.actions.none { it.repeatCount != 1 || it is RotationAction.Delay } && destination.actions.size <= ActionGroup.MAX_PARALLEL, actualMode == ExecutionMode.PARALLEL) {
                                    draft.update(r.changeGroupMode(destination.id, ExecutionMode.PARALLEL))
                                }
                            }
                            if (actualMode == ExecutionMode.SEQUENTIAL) {
                                Field("Lặp điểm mới · 1–20", placementRepeat, true) { raw ->
                                    raw.toIntOrNull()?.takeIf { it in 1..RotationAction.MAX_REPEAT }?.let { placementRepeat = it } != null
                                }
                                Tools {
                                    listOf(1, 2, 3, 5, 10).forEach { n -> Tool("×$n", selected = placementRepeat == n) { placementRepeat = n } }
                                }
                            }
                            if (actualMode == ExecutionMode.PARALLEL) {
                                Field("Bắt đầu điểm mới · 0–5000 ms", placementOffset, true) { raw ->
                                    raw.toLongOrNull()?.takeIf { it in 0..RotationAction.MAX_START_OFFSET_MS }?.let { placementOffset = it } != null
                                }
                                Tools {
                                    listOf(0L, 100L, 250L, 500L, 1000L).forEach { ms ->
                                        Tool("+${ms}ms", selected = placementOffset == ms) { placementOffset = ms }
                                    }
                                }
                                Text("0 ms = cùng lúc; 250 ms = chạm trễ hơn 0,25 giây. Android có thể hoàn tất nhóm đã nhận dù bấm Dừng.", style = MaterialTheme.typography.labelSmall, color = AppPalette.Info)
                            }
                            if (placementKind == Kind.HOLD)
                                Field("Giữ điểm mới (ms)", placementHold, true) { raw ->
                                    val value = raw.toLongOrNull()
                                    if (value != null && value in GestureCommand.MIN_HOLD_DURATION_MS..GestureCommand.MAX_HOLD_DURATION_MS) {
                                        placementHold = value
                                        true
                                    } else false
                                }
                            if (actualMode == ExecutionMode.SEQUENTIAL) {
                            Field("Nghỉ sau điểm mới (ms)", placementDelay, true) { raw ->
                                val value = raw.toLongOrNull()
                                if (value != null && value in RotationStep.MIN_DELAY_MS..RotationStep.MAX_DELAY_MS) {
                                    placementDelay = value
                                    true
                                } else false
                            }
                            Tools {
                                listOf(0L, 100L, 300L, 500L, 1000L).forEach { ms ->
                                    Tool("$ms ms", selected = placementDelay == ms) { placementDelay = ms }
                                }
                            }
                            }
                            Tools {
                                Tool("Làm lại", draft.canRedo) { draft.redo() }
                                Tool("Điểm tự do", selected = freePlacement) { chooseStep(null); freePlacement = true }
                            }

                            }
                        }
                    }
                }
            }
        }
    }
}
