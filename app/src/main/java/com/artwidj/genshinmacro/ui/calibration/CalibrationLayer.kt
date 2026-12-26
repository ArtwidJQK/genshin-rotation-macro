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
    val markers = remember(r) { r.markers() }
    var selected by remember { mutableStateOf<Pair<String, Int>?>(null) }
    val marker = markers.find { it.key == selected }
    var target by remember { mutableStateOf<String?>(null) }
    var freePlacement by remember { mutableStateOf(false) }
    var placing by remember { mutableStateOf(true) }
    var placementKind by remember { mutableStateOf(Kind.TAP) }
    var placementDelay by remember { mutableStateOf(0L) }
    var placementHold by remember { mutableStateOf(500L) }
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
    val destination = r.steps.flatMap { it.groups }.find { it.id == target }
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
                            if (moving && m != null) {
                                drag?.let {
                                    change(
                                        m,
                                        m.action.edit(path = m.action.points.replace(m.vertex, it)),
                                    )
                                }
                            } else if (p != null && placing && !cancelledGesture) {
                                val latest = draft.value
                                val activeGroup = latest.steps.flatMap { it.groups }.find { it.id == target }
                                val delay = if (activeGroup?.mode == ExecutionMode.PARALLEL) 0L else placementDelay
                                val a = if (placementKind == Kind.HOLD)
                                    RotationAction.Hold(point = p, durationMs = placementHold, delayAfterMs = delay)
                                else RotationAction.Tap(point = p, delayAfterMs = delay, holdDurationMs = placementHold)
                                val next = when {
                                    activeGroup != null -> latest.place(a, activeGroup.id)
                                    freePlacement -> latest.place(a, null)
                                    else -> latest.appendPointStep(a)
                                }
                                draft.update(next)
                                if (draft.value.markers().any { it.action.id == a.id }) selected = a.id to 0
                            }
                            drag = null
                            moving = false
                            expanded = !placing && selected != null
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
                drawCircle(
                    if (active) accent else Color.White,
                    (if (active) 19f * emphasis else 14f) * density,
                    at,
                )
                drawCircle(Color(0xED142537), (if (active) 16 else 13) * density, at)
                paint.color = android.graphics.Color.WHITE
                drawIntoCanvas {
                    it.nativeCanvas.drawText(
                        (index + 1).toString(),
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
            val limit = maxHeight * .65f
            Surface(
                Modifier.align(if (top) Alignment.TopCenter else Alignment.BottomCenter)
                    .widthIn(max = 520.dp)
                    .heightIn(max = limit),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface.copy(alpha = .97f),
            ) {
                Column(Modifier.padding(horizontal = 12.dp)) {
                    // Keep the exit and capture controls in a fixed rail; the detail form alone scrolls.
                    Tools {
                        Tool("Xong", selected = true) { finish(true) }
                        Tool("Thao tác tay") { exit() }
                        Tool(if (top) "Xuống" else "Lên") { top = !top }
                        Tool("Hủy") { finish(false) }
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
                            expanded = true
                        }
                        Tool("Trễ ${placementDelay}ms") { expanded = true }
                        Tool("Hoàn tác", draft.canUndo) { draft.undo() }
                        Tool(if (expanded) "Gọn" else "Chi tiết") { expanded = !expanded }
                    }
                    Column(
                        Modifier.weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .animateContentSize(tween(AppPalette.style.duration))
                    ) {
                        val px = marker?.let { point(it) }
                        Text(
                            if (placing)
                                "${r.steps.size} bước · Chạm nền để thêm " +
                                    (destination?.let { "vào nhóm" } ?: if (freePlacement) "điểm tự do" else "bước mới")
                            else if (px == null) "Chạm số để chọn hoặc kéo điểm"
                            else "#${markers.indexOf(marker)+1} · ${marker?.step?.label ?: "Tự do"} · ${px.x.toInt()}, ${px.y.toInt()} px"
                        )
                        if (draft.message !in listOf("Bản nháp", "Đang lưu nháp…", "Đã lưu nháp"))
                            Text(draft.message, color = AppPalette.Info)
                        if (expanded) {
                            if (placementKind == Kind.HOLD)
                                Field("Giữ điểm mới (ms)", placementHold, true) { raw ->
                                    val value = raw.toLongOrNull()
                                    if (value != null && value in GestureCommand.MIN_HOLD_DURATION_MS..GestureCommand.MAX_HOLD_DURATION_MS) {
                                        placementHold = value
                                        true
                                    } else false
                                }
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
                            Tools {
                                Tool("Hoàn tác", draft.canUndo) { draft.undo() }
                                Tool("Làm lại", draft.canRedo) { draft.redo() }
                                Tool("+ Bước") {
                                    val a =
                                        marker?.action
                                            ?: RotationAction.Tap(point = NormalizedPoint(.5f, .5f))
                                    val g = ActionGroup(actions = listOf(a))
                                    val base = r.without(a.id)
                                    draft.update(
                                        base.copy(
                                            steps =
                                                base.steps +
                                                    RotationStep(
                                                        label = "Bước ${r.steps.size+1}",
                                                        groups = listOf(g),
                                                    )
                                        )
                                    )
                                    target = g.id
                                    freePlacement = false
                                }
                            }
                            Text("Đặt mới vào")
                            Tools {
                                Tool("Bước mới", selected = destination == null && !freePlacement) {
                                    target = null
                                    freePlacement = false
                                }
                                Tool("Tự do", selected = destination == null && freePlacement) {
                                    target = null
                                    freePlacement = true
                                }
                                r.steps.forEach { s ->
                                    s.groups.forEachIndexed { i, g ->
                                        Tool("${s.label} · ${i+1}", selected = g == destination) {
                                            target = g.id
                                            freePlacement = false
                                        }
                                    }
                                }
                            }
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
                                        "Cả tác vụ · nhóm ${marker.step?.groups?.indexOf(marker.group)?.plus(1) ?: "tự do"}"
                                    )
                                    Tools {
                                        Tool("Chuyển", destination != marker.group || (destination == null && !freePlacement)) {
                                            val base = r.without(a.id)
                                            draft.update(when {
                                                destination != null -> base.place(a, destination.id)
                                                freePlacement -> base.place(a, null)
                                                else -> base.appendPointStep(a)
                                            })
                                        }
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
                                    ActionFields(
                                        a,
                                        marker.group?.mode == ExecutionMode.PARALLEL,
                                        markerOnly = true,
                                    ) {
                                        change(marker, it)
                                    }
                                }
                        }
                    }
                }
            }
        }
    }
}
