package com.artwidj.genshinmacro.domain.model

import com.artwidj.genshinmacro.domain.engine.GestureCommand
import com.artwidj.genshinmacro.domain.model.RotationAction.*
import java.util.UUID

fun freshId() = UUID.randomUUID().toString()

fun <T> List<T>.replace(index: Int, value: T) = toMutableList().apply { set(index, value) }.toList()

fun <T> List<T>.move(from: Int, to: Int) =
    toMutableList().apply { add(to, removeAt(from)) }.toList()

fun ActionGroup.cloneGroup() = copy(id = freshId(), actions = actions.map { it.withId(freshId()) })

fun newGroup() = ActionGroup(actions = listOf(Tap(point = NormalizedPoint(.5f, .5f))))

enum class Kind {
    TAP,
    HOLD,
    SWIPE,
    DRAG,
    JOYSTICK,
    DELAY,
}

val RotationAction.kind
    get() =
        when (this) {
            is Tap -> Kind.TAP
            is Hold -> Kind.HOLD
            is Swipe -> Kind.SWIPE
            is Drag -> Kind.DRAG
            is Joystick -> Kind.JOYSTICK
            is Delay -> Kind.DELAY
        }

val RotationAction.ms
    get() =
        when (this) {
            is Tap -> GestureCommand.DEFAULT_TAP_DURATION_MS
            is Hold -> durationMs
            is Swipe -> durationMs
            is Drag -> durationMs
            is Joystick -> durationMs
            is Delay -> durationMs
        }

fun RotationAction.edit(
    type: Kind = kind,
    path: List<NormalizedPoint> = points,
    duration: Long = if (this is Tap) holdDurationMs else ms,
    after: Long = delayAfterMs,
): RotationAction {
    val p = path.firstOrNull() ?: NormalizedPoint(.5f, .5f)
    val route =
        if (path.size >= 2) path else listOf(p, p.copy(x = p.x + if (p.x > .5f) -.1f else .1f))
    return when (type) {
        Kind.TAP -> Tap(id, p, after, duration)
        Kind.HOLD -> Hold(id, p, duration, after)
        Kind.DELAY -> Delay(id, duration)
        Kind.JOYSTICK -> Joystick(id, p, route.last(), duration, after)
        Kind.SWIPE -> Swipe(id, route, duration, after)
        Kind.DRAG -> Drag(id, route, duration, after)
    }.withRepeat(repeatCount).withStartOffset(startOffsetMs)
}

val RotationAction.totalMs get() = (ms + delayAfterMs) * repeatCount

val ActionGroup.ms
    get() =
        if (mode == ExecutionMode.PARALLEL) actions.maxOf { it.startOffsetMs + it.ms }
        else actions.sumOf { it.totalMs }
val RotationStep.ms
    get() = groups.sumOf { it.ms }
val Rotation.estimate
    get() =
        if (loop.mode == LoopMode.INFINITE) "∞"
        else "≈ ${steps.sumOf { it.ms } * loop.count + (loop.count - 1) * loop.intervalMs} ms"

class History<T>(initial: T) {
    private val past = ArrayDeque<T>()
    private val future = ArrayDeque<T>()
    var current = initial
        private set

    val canUndo
        get() = past.isNotEmpty()

    val canRedo
        get() = future.isNotEmpty()

    fun push(value: T) {
        if (value == current) return
        if (past.size == 64) past.removeFirst()
        past.addLast(current)
        future.clear()
        current = value
    }

    fun undo() {
        if (!canUndo) return
        future.addLast(current)
        current = past.removeLast()
    }

    fun redo() {
        if (!canRedo) return
        past.addLast(current)
        current = future.removeLast()
    }
}

/** Stale drafts must never overwrite a newer commit or resurrect a deleted record. */
fun Rotation.canRestoreOver(original: Rotation?, committed: List<Rotation>): Boolean =
    if (original == null) committed.none { it.id == id }
    else id == original.id && updatedAtEpochMs == original.updatedAtEpochMs && original in committed
