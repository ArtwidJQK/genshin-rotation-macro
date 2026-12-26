package com.artwidj.genshinmacro.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.artwidj.genshinmacro.data.*
import com.artwidj.genshinmacro.di.AppContainer
import com.artwidj.genshinmacro.domain.model.*
import com.artwidj.genshinmacro.ui.components.*
import com.artwidj.genshinmacro.ui.theme.AppPalette

@Composable
fun Tools(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), content = content)
}

@Composable
fun Tool(label: String, enabled: Boolean = true, selected: Boolean = false, click: () -> Unit) {
    val view = androidx.compose.ui.platform.LocalView.current
    val feedback = {
        if (AppPalette.style.haptic)
            view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
        click()
    }
    val semantics = Modifier.semantics { this.selected = selected }
    if (selected)
        FilledTonalButton(onClick = feedback, modifier = semantics, enabled = enabled) {
            Text(label)
        }
    else TextButton(onClick = feedback, enabled = enabled) { Text(label) }
}

@Composable
private fun <T> Arrange(list: List<T>, index: Int, clone: () -> T, change: (List<T>) -> Unit) {
    Tool("Lên", index > 0) { change(list.move(index, index - 1)) }
    Tool("Xuống", index < list.lastIndex) { change(list.move(index, index + 1)) }
    Tool("Sao") { change(list.toMutableList().apply { add(index + 1, clone()) }) }
    Tool("Xóa") { change(list.filterIndexed { i, _ -> i != index }) }
}

@Composable
internal fun Field(label: String, value: Any, numeric: Boolean = false, valid: (String) -> Boolean) {
    var raw by rememberSaveable { mutableStateOf(value.toString()) }
    var accepted by remember { mutableStateOf(value.toString()) }
    var error by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(value) {
        if (accepted != value.toString()) {
            raw = value.toString()
            accepted = raw
            error = false
        }
    }
    OutlinedTextField(
        raw,
        {
            raw = it
            error = !valid(it)
            if (!error) accepted = it
        },
        Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        isError = error,
        keyboardOptions =
            KeyboardOptions(keyboardType = if (numeric) KeyboardType.Decimal else KeyboardType.Text),
    )
    if (error) Text("Không hợp lệ · đang giữ $value", color = AppPalette.Danger)
}

@Composable
fun RotationEditorScreen(draft: Draft, calibrate: () -> Unit, back: () -> Unit) {
    val r = draft.value
    var stepId by rememberSaveable { mutableStateOf<String?>(null) }
    var actionId by rememberSaveable { mutableStateOf<String?>(null) }
    var timeline by rememberSaveable { mutableStateOf(false) }
    val step = r.steps.find { it.id == stepId }
    val group = step?.groups?.find { g -> g.actions.any { it.id == actionId } }
    val action = group?.actions?.find { it.id == actionId }
    fun up() {
        if (action != null) actionId = null else if (step != null) stepId = null else back()
    }
    BackHandler { up() }
    LaunchedEffect(draft.closed) { if (draft.closed) back() }
    fun steps(list: List<RotationStep>) = draft.update(r.copy(steps = list))
    fun update(s: RotationStep) = steps(r.steps.map { if (it.id == s.id) s else it })
    val profiles by AppContainer.calibrationRepository.profiles.collectAsState()
    val insets by AppContainer.includeSystemInsets.collectAsState()
    val context = LocalContext.current
    val config = androidx.compose.ui.platform.LocalConfiguration.current
    val viewport = remember(config, insets) { ViewportHelper.currentViewport(context, insets) }
    val check = CalibrationValidator.validate(profiles[r.orientation], r.orientation, viewport)
    AmbientBackground {
        Column(Modifier.safeDrawingPadding().imePadding().padding(horizontal = 16.dp)) {
            Tools {
                Tool("Trở lại") { up() }
                if (step == null) {
                    Tool("Xong", selected = true) { draft.finish(true) }
                }
                Tool("Hoàn tác", draft.canUndo) { draft.undo() }
                Tool("Làm lại", draft.canRedo) { draft.redo() }
                if (step == null) Tool("Hủy nháp") { draft.finish(false) }
            }
            Text(
                draft.message,
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = AppPalette.Info,
                style = MaterialTheme.typography.labelMedium,
            )
            key(step?.id, action?.id) {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                ) {
                    if (step == null) {
                        item {
                            Text("Biên tập chuỗi", style = MaterialTheme.typography.headlineMedium)
                            Text(
                                "${r.steps.size} bước  ·  ${r.estimate}",
                                color = AppPalette.Accent,
                            )
                            Field("Tên chuỗi", r.name) {
                                (it.isNotBlank() && it.length <= 80).also { ok ->
                                    if (ok) draft.update(r.copy(name = it))
                                }
                            }
                            Field("Mô tả", r.description) {
                                (it.length <= 240).also { ok ->
                                    if (ok) draft.update(r.copy(description = it))
                                }
                            }
                            Tools {
                                ScreenOrientation.entries.forEach {
                                    Tool(it.displayName, selected = r.orientation == it) {
                                        draft.update(r.copy(orientation = it))
                                    }
                                }
                                Tool("Đặt điểm trên màn hình") { calibrate() }
                            }
                            Text(
                                check.message,
                                color = if (check.isValid) AppPalette.Info else AppPalette.Warning,
                            )
                        }
                        item {
                            GlassCard {
                                val loop = r.loop
                                Tools {
                                    LoopMode.entries.forEach {
                                        Tool(
                                            if (it == LoopMode.FIXED) "Số vòng" else "Vô hạn",
                                            selected = it == loop.mode,
                                        ) {
                                            draft.update(r.copy(loop = loop.copy(mode = it)))
                                        }
                                    }
                                }
                                if (loop.mode == LoopMode.FIXED)
                                    Field("Vòng · 1–9999", loop.count, true) { raw ->
                                        raw.toIntOrNull()
                                            ?.takeIf { it in 1..9999 }
                                            ?.let {
                                                draft.update(r.copy(loop = loop.copy(count = it)))
                                            } != null
                                    }
                                Field("Nghỉ giữa vòng · 0–600000 ms", loop.intervalMs, true) { raw
                                    ->
                                    raw.toLongOrNull()
                                        ?.takeIf { it in 0..600000L }
                                        ?.let {
                                            draft.update(r.copy(loop = loop.copy(intervalMs = it)))
                                        } != null
                                }
                            }
                        }
                        item {
                            Tool("+ Thêm bước", r.steps.size < Rotation.MAX_STEPS, true) {
                                val s =
                                    RotationStep(
                                        label = "Bước ${r.steps.size + 1}",
                                        groups = listOf(newGroup()),
                                    )
                                steps(r.steps + s)
                                stepId = s.id
                                actionId = null
                            }
                            if (r.steps.isEmpty()) Text("Thêm bước đầu tiên hoặc đặt điểm tự do.")
                        }
                        itemsIndexed(r.steps, key = { _, s -> s.id }) { i, s ->
                            Column(
                                (if (AppPalette.style.duration == 0) Modifier
                                    else Modifier.animateItem())
                                    .fillMaxWidth()
                            ) {
                                Text(
                                    "${i+1}   ${s.label}",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    "${s.ms} ms  ·  " +
                                        s.groups.joinToString(" → ") { g ->
                                            g.actions.joinToString(
                                                if (g.mode == ExecutionMode.PARALLEL) " + "
                                                else " › "
                                            ) {
                                                it.kind.name + if (it.repeatCount > 1) " ×${it.repeatCount}" else ""
                                            }
                                        },
                                    color = AppPalette.SecondaryText,
                                    maxLines = 2,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                )
                                Tools {
                                    Tool("Sửa") {
                                        stepId = s.id
                                        actionId = null
                                    }
                                    if (r.steps.size > 3) {
                                        Tool("Đầu", i != 0) { steps(r.steps.move(i, 0)) }
                                        Tool("Cuối", i != r.steps.lastIndex) {
                                            steps(r.steps.move(i, r.steps.lastIndex))
                                        }
                                    }
                                    Arrange(r.steps, i, s::withFreshIds, ::steps)
                                }
                                HorizontalDivider()
                            }
                        }
                    } else if (action == null) {
                        item {
                            Field("Tên bước", step.label) {
                                (it.isNotBlank() && it.length <= 60).also { ok ->
                                    if (ok) update(step.copy(label = it))
                                }
                            }
                            Tools {
                                Tool("Đặt trên màn hình", selected = true) { draft.captureFree = false; draft.captureStepId = step.id; draft.captureGroupId = step.groups.lastOrNull()?.id; draft.captureMode = step.groups.lastOrNull()?.mode ?: ExecutionMode.SEQUENTIAL; calibrate() }
                                Tool("+ Nhóm") {
                                    update(step.copy(groups = step.groups + newGroup()))
                                }
                                Tool(if (timeline) "Danh sách" else "Dòng thời gian") {
                                    timeline = !timeline
                                }
                            }
                            Text("Các nhóm nối tiếp  ·  ≈ ${step.ms} ms", color = AppPalette.Info)
                        }
                        var elapsed = 0L
                        step.groups.forEachIndexed { gi, g ->
                            fun groups(gs: List<ActionGroup>) {
                                if (gs.isEmpty()) {
                                    steps(r.steps - step)
                                    stepId = null
                                } else update(step.copy(groups = gs))
                            }
                            fun set(next: ActionGroup) = groups(step.groups.replace(gi, next))
                            val parallel = g.mode == ExecutionMode.PARALLEL
                            item(key = "group-" + g.id) {
                                GlassCard(
                                    (if (AppPalette.style.duration == 0) Modifier
                                    else Modifier.animateItem()),
                                    12,
                                ) {
                                    Text(
                                        "Nhóm ${gi+1}  ·  ${g.ms} ms",
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Tools {
                                        Tool("Nối tiếp (bỏ lệch)", selected = !parallel) {
                                            draft.update(r.changeGroupMode(g.id, ExecutionMode.SEQUENTIAL))
                                        }
                                        Tool("Đồng thời (bỏ nghỉ)", g.actions.size <= ActionGroup.MAX_PARALLEL && g.actions.none { it is RotationAction.Delay || it.repeatCount != 1 }, parallel) {
                                            draft.update(r.changeGroupMode(g.id, ExecutionMode.PARALLEL))
                                        }
                                    }
                                    Tools {
                                        Tool("+ Action") {
                                            set(g.copy(actions = g.actions + newGroup().actions))
                                        }
                                        Arrange(step.groups, gi, g::cloneGroup, ::groups)
                                    }
                                }
                            }
                            g.actions.forEachIndexed { ai, a ->
                                val start = elapsed + if (parallel) a.startOffsetMs else 0L
                                item(key = "action-" + a.id) {
                                    Column(
                                        (if (AppPalette.style.duration == 0) Modifier
                                            else Modifier.animateItem())
                                            .padding(start = 12.dp)
                                    ) {
                                        Text(
                                            "${if (parallel) "∥" else ai+1}   ${a.kind} ×${a.repeatCount}  ·  ${a.ms} ms  +  ${a.delayAfterMs} ms" + if (parallel) " · lệch ${a.startOffsetMs}ms" else ""
                                        )
                                        if (timeline) {
                                            Text(
                                                "$start → ${start+a.totalMs} ms",
                                                color = AppPalette.Info,
                                            )
                                            Row(Modifier.fillMaxWidth()) {
                                                if (start > 0)
                                                    Spacer(Modifier.weight(start.toFloat()))
                                                Box(
                                                    Modifier.weight(a.totalMs.toFloat())
                                                        .height(6.dp)
                                                        .background(AppPalette.Accent)
                                                )
                                                val rest = step.ms - start - a.totalMs
                                                if (rest > 0)
                                                    Spacer(Modifier.weight(rest.toFloat()))
                                            }
                                        }
                                        Tools {
                                            Tool("Sửa") { actionId = a.id }
                                            Arrange(g.actions, ai, { a.withId(freshId()) }) {
                                                if (it.isEmpty()) groups(step.groups - g)
                                                else set(g.copy(actions = it))
                                            }
                                        }
                                    }
                                }
                                if (!parallel) elapsed += a.totalMs
                            }
                            if (parallel) elapsed += g.ms
                        }
                    } else
                        item {
                            if (step.groups.size > 1) {
                                Text("Chuyển tác vụ đến nhóm")
                                Tools {
                                    step.groups.forEachIndexed { i, destination ->
                                        Tool(
                                            "Nhóm ${i+1}",
                                            group != destination,
                                            group == destination,
                                        ) {
                                            draft.update(
                                                r.without(action.id).place(action, destination.id)
                                            )
                                        }
                                    }
                                }
                            }
                            ActionFields(action, group.mode == ExecutionMode.PARALLEL) { next ->
                                update(
                                    step.copy(
                                        groups =
                                            step.groups.map { g ->
                                                if (g.id != group.id) g
                                                else
                                                    g.copy(
                                                        actions =
                                                            g.actions.map {
                                                                if (it.id == next.id) next else it
                                                            }
                                                    )
                                            }
                                    )
                                )
                            }
                        }
                }
            }
        }
    }
}

@Composable
fun ActionFields(
    a: RotationAction,
    parallel: Boolean,
    markerOnly: Boolean = false,
    change: (RotationAction) -> Unit,
) {
    fun apply(next: RotationAction): Boolean {
        if (next.validate().isNotEmpty() || (parallel && next.startOffsetMs + next.ms > 60_000L)) return false
        change(next)
        return true
    }
    Text("Tác vụ  ·  ${a.kind}", style = MaterialTheme.typography.titleLarge)
    Tools {
        Kind.entries.forEach { k ->
            Tool(k.name, !((parallel || markerOnly) && k == Kind.DELAY), k == a.kind) {
                val next = a.edit(k)
                if (!apply(next)) apply(a.edit(k, duration = 500))
            }
        }
    }
    key(a.kind) {
        if (!parallel) {
            Field("Số lần lặp · 1–${RotationAction.MAX_REPEAT}", a.repeatCount, true) { raw ->
                raw.toIntOrNull()?.let { apply(a.withRepeat(it)) } == true
            }
            Tools {
                listOf(1, 2, 3, 5, 10).forEach { n ->
                    Tool("×$n", selected = a.repeatCount == n) { apply(a.withRepeat(n)) }
                }
            }
        } else {
            Text("Đồng thời · mỗi action chạy một lần", color = AppPalette.Info)
            Field("Bắt đầu sau · 0–5000 ms", a.startOffsetMs, true) { raw ->
                raw.toLongOrNull()?.takeIf { it in 0..RotationAction.MAX_START_OFFSET_MS && it + a.ms <= 60_000L }
                    ?.let { apply(a.withStartOffset(it)) } == true
            }
            Tools {
                listOf(0L, 100L, 250L, 500L, 1000L).forEach { ms ->
                    Tool("+${ms}ms", a.ms + ms <= 60_000L, a.startOffsetMs == ms) { apply(a.withStartOffset(ms)) }
                }
            }
        }
        val range =
            when (a) {
                is RotationAction.Hold -> "80–10000"
                is RotationAction.Delay -> "1–60000"
                else -> "10–60000"
            }
        if (a !is RotationAction.Tap)
            Field("Thời lượng · $range ms", a.ms, true) { raw ->
                raw.toLongOrNull()?.let { apply(a.edit(duration = it)) } == true
            }
        if (!parallel && a !is RotationAction.Delay)
            Field("Nghỉ sau · 0–60000 ms", a.delayAfterMs, true) { raw ->
                raw.toLongOrNull()?.let { apply(a.edit(after = it)) } == true
            }
        if (a is RotationAction.Joystick)
            Tools {
                listOf("↑", "↗", "→", "↘", "↓", "↙", "←", "↖").forEachIndexed { i, direction ->
                    val theta = i * Math.PI / 4
                    val target =
                        NormalizedPoint(
                            (a.center.x + .12f * kotlin.math.sin(theta).toFloat()).coerceIn(0f, 1f),
                            (a.center.y - .12f * kotlin.math.cos(theta).toFloat()).coerceIn(0f, 1f),
                        )
                    Tool(direction, target != a.center) { apply(a.copy(target = target)) }
                }
            }
        a.points.forEachIndexed { i, p ->
            Text("Điểm ${i+1}  ·  0–1", color = AppPalette.Info)
            listOf("X" to p.x, "Y" to p.y).forEach { (axis, value) ->
                Field(axis, value, true) { raw ->
                    raw.replace(',', '.')
                        .toDoubleOrNull()
                        ?.takeIf { it in 0.0..1.0 }
                        ?.let {
                            val q =
                                if (axis == "X") p.copy(x = it.toFloat())
                                else p.copy(y = it.toFloat())
                            apply(a.edit(path = a.points.replace(i, q)))
                        } == true
                }
            }
        }
        if (a is RotationAction.Swipe || a is RotationAction.Drag)
            Tools {
                Tool("+ Điểm", a.points.size < 100) {
                    apply(a.edit(path = a.points + a.points.last()))
                }
                Tool("Bỏ điểm cuối", a.points.size > 2) {
                    apply(a.edit(path = a.points.dropLast(1)))
                }
            }
    }
}
