package com.artwidj.genshinmacro.domain.model

import com.artwidj.genshinmacro.domain.engine.GestureCommand
import java.util.UUID

enum class ActionType(val displayName: String) {
    TAP("Chạm (TAP)"),
    HOLD("Giữ (HOLD)")
}

enum class ScreenOrientation(val displayName: String) {
    PORTRAIT("Dọc"),
    LANDSCAPE("Ngang")
}

/**
 * Coordinates normalized in [0f, 1f] relative to a calibrated usable viewport.
 */
data class NormalizedPoint(
    val x: Float,
    val y: Float
) {
    fun isInBounds(): Boolean =
        x.isFinite() && y.isFinite() && x in 0f..1f && y in 0f..1f
}

enum class ExecutionMode { SEQUENTIAL, PARALLEL }

enum class LoopMode { FIXED, INFINITE }

data class LoopSettings(
    val mode: LoopMode = LoopMode.FIXED,
    val count: Int = 1,
    val intervalMs: Long = 0L
) {
    fun validate(): List<String> = buildList {
        if (count !in 1..MAX_COUNT) add("Số vòng lặp phải từ 1 đến $MAX_COUNT.")
        if (intervalMs !in 0L..MAX_INTERVAL_MS) add("Nghỉ giữa vòng phải từ 0 đến $MAX_INTERVAL_MS ms.")
    }

    val isSingleRun: Boolean
        get() = mode == LoopMode.FIXED && count == 1

    companion object {
        const val MAX_COUNT = 9_999
        const val MAX_INTERVAL_MS = 600_000L
    }
}

/**
 * One user-authored action. [delayAfterMs] is the pause after the action completes and is
 * only meaningful in sequential groups. New subtypes must be additive.
 */
sealed interface RotationAction {
    val id: String
    val delayAfterMs: Long
    val points: List<NormalizedPoint>
    val repeatCount: Int
    val startOffsetMs: Long

    data class Tap(
        override val id: String = UUID.randomUUID().toString(),
        val point: NormalizedPoint,
        override val delayAfterMs: Long = 0L,
        // Preserve dormant HOLD timing from v1 for lossless migration and later editing.
        val holdDurationMs: Long = GestureCommand.MIN_HOLD_DURATION_MS,
        override val repeatCount: Int = 1,
        override val startOffsetMs: Long = 0L
    ) : RotationAction {
        override val points get() = listOf(point)
    }

    data class Hold(
        override val id: String = UUID.randomUUID().toString(),
        val point: NormalizedPoint,
        val durationMs: Long,
        override val delayAfterMs: Long = 0L,
        override val repeatCount: Int = 1,
        override val startOffsetMs: Long = 0L
    ) : RotationAction {
        override val points get() = listOf(point)
    }

    data class Swipe(
        override val id: String = UUID.randomUUID().toString(),
        val path: List<NormalizedPoint>,
        val durationMs: Long,
        override val delayAfterMs: Long = 0L,
        override val repeatCount: Int = 1,
        override val startOffsetMs: Long = 0L
    ) : RotationAction {
        override val points get() = path
    }

    data class Drag(
        override val id: String = UUID.randomUUID().toString(),
        val path: List<NormalizedPoint>,
        val durationMs: Long,
        override val delayAfterMs: Long = 0L,
        override val repeatCount: Int = 1,
        override val startOffsetMs: Long = 0L
    ) : RotationAction {
        override val points get() = path
    }

    /** A timed stroke from [center] towards [target]. */
    data class Joystick(
        override val id: String = UUID.randomUUID().toString(),
        val center: NormalizedPoint,
        val target: NormalizedPoint,
        val durationMs: Long,
        override val delayAfterMs: Long = 0L,
        override val repeatCount: Int = 1,
        override val startOffsetMs: Long = 0L
    ) : RotationAction {
        override val points get() = listOf(center, target)
    }

    data class Delay(
        override val id: String = UUID.randomUUID().toString(),
        val durationMs: Long,
        override val repeatCount: Int = 1,
        override val startOffsetMs: Long = 0L
    ) : RotationAction {
        override val delayAfterMs get() = 0L
        override val points get() = emptyList<NormalizedPoint>()
    }

    fun withId(newId: String): RotationAction = when (this) {
        is Tap -> copy(id = newId)
        is Hold -> copy(id = newId)
        is Swipe -> copy(id = newId)
        is Drag -> copy(id = newId)
        is Joystick -> copy(id = newId)
        is Delay -> copy(id = newId)
    }

    fun withRepeat(count: Int): RotationAction = when (this) {
        is Tap -> copy(repeatCount = count)
        is Hold -> copy(repeatCount = count)
        is Swipe -> copy(repeatCount = count)
        is Drag -> copy(repeatCount = count)
        is Joystick -> copy(repeatCount = count)
        is Delay -> copy(repeatCount = count)
    }

    fun withStartOffset(offset: Long): RotationAction = when (this) {
        is Tap -> copy(startOffsetMs = offset)
        is Hold -> copy(startOffsetMs = offset)
        is Swipe -> copy(startOffsetMs = offset)
        is Drag -> copy(startOffsetMs = offset)
        is Joystick -> copy(startOffsetMs = offset)
        is Delay -> copy(startOffsetMs = offset)
    }

    fun validate(): List<String> = buildList {
        if (startOffsetMs !in 0L..MAX_START_OFFSET_MS) add("Lệch bắt đầu phải từ 0 đến $MAX_START_OFFSET_MS ms.")
        if (repeatCount !in 1..MAX_REPEAT) add("Số lần lặp thao tác phải từ 1 đến $MAX_REPEAT.")
        if (id.isBlank()) add("Mã thao tác không được để trống.")
        if (points.any { !it.isInBounds() }) add("Tọa độ phải nằm trong khoảng 0.0 đến 1.0.")
        if (delayAfterMs !in RotationStep.MIN_DELAY_MS..RotationStep.MAX_DELAY_MS) {
            add("Độ trễ sau thao tác phải từ ${RotationStep.MIN_DELAY_MS} đến ${RotationStep.MAX_DELAY_MS} ms.")
        }
        fun duration(value: Long, range: LongRange, name: String) {
            if (value !in range) add("Thời lượng $name phải từ ${range.first} đến ${range.last} ms.")
        }
        when (val a = this@RotationAction) {
            is Tap -> Unit
            is Hold -> duration(
                a.durationMs,
                GestureCommand.MIN_HOLD_DURATION_MS..GestureCommand.MAX_HOLD_DURATION_MS,
                "HOLD"
            )
            is Swipe -> {
                if (a.path.size !in 2..MAX_PATH_POINTS) add("SWIPE cần từ 2 đến $MAX_PATH_POINTS điểm.")
                duration(a.durationMs, MIN_STROKE_MS..MAX_STROKE_MS, "SWIPE")
            }
            is Drag -> {
                if (a.path.size !in 2..MAX_PATH_POINTS) add("DRAG cần từ 2 đến $MAX_PATH_POINTS điểm.")
                duration(a.durationMs, MIN_STROKE_MS..MAX_STROKE_MS, "DRAG")
            }
            is Joystick -> {
                if (a.center == a.target) add("JOYSTICK cần hướng khác tâm.")
                duration(a.durationMs, MIN_STROKE_MS..MAX_STROKE_MS, "JOYSTICK")
            }
            is Delay -> duration(a.durationMs, 1L..RotationStep.MAX_DELAY_MS, "DELAY")
        }
    }

    companion object {
        const val MIN_STROKE_MS = 10L
        const val MAX_STROKE_MS = 60_000L
        const val MAX_PATH_POINTS = 100
        const val MAX_REPEAT = 20
        const val MAX_START_OFFSET_MS = 5_000L
    }
}

data class ActionGroup(
    val id: String = UUID.randomUUID().toString(),
    val mode: ExecutionMode = ExecutionMode.SEQUENTIAL,
    val actions: List<RotationAction>
) {
    fun validate(): List<String> = buildList {
        if (id.isBlank()) add("Mã nhóm không được để trống.")
        if (actions.isEmpty()) add("Nhóm thao tác đang trống.")
        if (actions.size > MAX_ACTIONS) add("Mỗi nhóm tối đa $MAX_ACTIONS thao tác.")
        if (mode == ExecutionMode.PARALLEL) {
            if (actions.size > MAX_PARALLEL) add("Nhóm song song tối đa $MAX_PARALLEL thao tác.")
            if (actions.any { it is RotationAction.Delay }) add("Nhóm song song không được chứa DELAY.")
            if (actions.any { it.startOffsetMs + it.ms > 60_000L }) add("Nhóm đồng thời tối đa 60000 ms.")
            if (actions.any { it.repeatCount != 1 }) add("Nhóm đồng thời không hỗ trợ lặp riêng. Dùng nhóm nối tiếp.")
            if (actions.any { it.delayAfterMs != 0L }) add("Thao tác song song không được có độ trễ riêng.")
        } else if (actions.any { it.startOffsetMs != 0L }) add("Lệch bắt đầu chỉ dùng trong nhóm đồng thời.")
        actions.forEach { addAll(it.validate()) }
    }

    companion object {
        const val MAX_ACTIONS = 20
        /** Conservative stroke limit for one GestureDescription. */
        const val MAX_PARALLEL = 10
    }
}

/** Flat view of a step holding exactly one sequential TAP or HOLD. */
data class SimpleAction(
    val actionType: ActionType,
    val point: NormalizedPoint,
    val holdDurationMs: Long,
    val delayAfterMs: Long
)

data class RotationStep(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val groups: List<ActionGroup>
) {
    fun asSimple(): SimpleAction? {
        val group = groups.singleOrNull() ?: return null
        if (group.mode != ExecutionMode.SEQUENTIAL || group.actions.any { it.repeatCount != 1 }) return null
        return when (val a = group.actions.singleOrNull()) {
            is RotationAction.Tap ->
                SimpleAction(ActionType.TAP, a.point, a.holdDurationMs, a.delayAfterMs)
            is RotationAction.Hold ->
                SimpleAction(ActionType.HOLD, a.point, a.durationMs, a.delayAfterMs)
            else -> null
        }
    }

    /** Replaces the content of a simple step, keeping step, group and action IDs. */
    fun withSimple(label: String, simple: SimpleAction): RotationStep {
        check(asSimple() != null) { "Only simple steps can be edited this way." }
        val group = groups.single()
        return copy(
            label = label,
            groups = listOf(group.copy(actions = listOf(simpleToAction(group.actions.single().id, simple))))
        )
    }

    fun withFreshIds(): RotationStep = copy(
        id = UUID.randomUUID().toString(),
        groups = groups.map { group ->
            group.copy(
                id = UUID.randomUUID().toString(),
                actions = group.actions.map { it.withId(UUID.randomUUID().toString()) }
            )
        }
    )

    fun validate(): List<String> = buildList {
        if (id.isBlank()) add("Mã bước không được để trống.")
        if (label.isBlank()) add("Tên bước không được để trống.")
        if (label.length > MAX_LABEL_LENGTH) add("Tên bước tối đa $MAX_LABEL_LENGTH ký tự.")
        if (groups.isEmpty()) add("Bước chưa có nhóm thao tác nào.")
        if (groups.size > MAX_GROUPS) add("Mỗi bước tối đa $MAX_GROUPS nhóm.")
        groups.forEach { addAll(it.validate()) }
    }

    companion object {
        const val MAX_LABEL_LENGTH = 60
        const val MIN_DELAY_MS = 0L
        const val MAX_DELAY_MS = 60_000L
        const val MAX_GROUPS = 20

        /** Group and action IDs derive from the step ID so v1 migration is deterministic. */
        fun single(
            id: String = UUID.randomUUID().toString(),
            label: String,
            actionType: ActionType,
            point: NormalizedPoint,
            holdDurationMs: Long = GestureCommand.MIN_HOLD_DURATION_MS,
            delayAfterMs: Long = 300L
        ): RotationStep {
            val simple = SimpleAction(actionType, point, holdDurationMs, delayAfterMs)
            return RotationStep(
                id = id,
                label = label,
                groups = listOf(
                    ActionGroup(id = "$id-g", actions = listOf(simpleToAction("$id-a", simple)))
                )
            )
        }

        private fun simpleToAction(actionId: String, s: SimpleAction): RotationAction =
            when (s.actionType) {
                ActionType.TAP -> RotationAction.Tap(actionId, s.point, s.delayAfterMs, s.holdDurationMs)
                ActionType.HOLD -> RotationAction.Hold(actionId, s.point, s.holdDurationMs, s.delayAfterMs)
            }
    }
}

data class Rotation(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val orientation: ScreenOrientation = ScreenOrientation.LANDSCAPE,
    val steps: List<RotationStep> = emptyList(),
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val loop: LoopSettings = LoopSettings(),
    val free: List<RotationAction> = emptyList()
) {
    fun withFreshIds(): Rotation =
        copy(id = UUID.randomUUID().toString(), steps = steps.map { it.withFreshIds() },
            free = free.map { it.withId(freshId()) })

    fun validateForSave(): List<String> = buildList {
        if (id.isBlank()) add("Mã chuỗi thao tác không được để trống.")
        if (name.isBlank()) add("Tên chuỗi thao tác không được để trống.")
        if (name.length > MAX_NAME_LENGTH) add("Tên chuỗi thao tác tối đa $MAX_NAME_LENGTH ký tự.")
        if (description.length > MAX_DESCRIPTION_LENGTH) {
            add("Mô tả tối đa $MAX_DESCRIPTION_LENGTH ký tự.")
        }
        if (steps.size > MAX_STEPS) add("Mỗi chuỗi tối đa $MAX_STEPS bước.")
        addAll(loop.validate())
        if (steps.sumOf { step -> step.groups.sumOf { group -> group.actions.sumOf { it.repeatCount.toLong() } } } > 20_000) add("Mỗi vòng tối đa 20000 thao tác sau khi tính lặp.")
        val seenIds = mutableSetOf<String>()
        val seenGroupIds = mutableSetOf<String>()
        val seenActionIds = mutableSetOf<String>()
        free.forEach {
            if (it.points.isEmpty() || !seenActionIds.add(it.id)) add("Điểm tự do không hợp lệ.")
            addAll(it.validate())
        }
        steps.forEachIndexed { index, step ->
            if (!seenIds.add(step.id)) {
                add("Bước #${index + 1} bị trùng mã định danh.")
            }
            step.groups.forEach { group ->
                if (!seenGroupIds.add(group.id)) add("Bước #${index + 1} có nhóm trùng mã định danh.")
                group.actions.forEach { action ->
                    if (!seenActionIds.add(action.id)) add("Bước #${index + 1} có thao tác trùng mã định danh.")
                }
            }
            step.validate().forEach { err ->
                add("Bước #${index + 1}: $err")
            }
        }
    }

    fun validateForExecution(): List<String> = buildList {
        addAll(validateForSave())
        if (steps.isEmpty()) add("Chuỗi thao tác chưa có bước nào để chạy.")
    }

    companion object {
        const val MAX_NAME_LENGTH = 80
        const val MAX_DESCRIPTION_LENGTH = 240
        const val MAX_STEPS = 200
    }
}
