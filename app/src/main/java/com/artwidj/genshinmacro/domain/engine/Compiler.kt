package com.artwidj.genshinmacro.domain.engine

import com.artwidj.genshinmacro.domain.model.*

data class Stroke(val points: List<ScreenPoint>, val durationMs: Long, val startOffsetMs: Long = 0L)

data class Operation(val gesture: GestureCommand? = null, val waitMs: Long = 0)

fun RotationStep.compile(viewport: ViewportInfo): List<Operation> = buildList {
    require(validate().isEmpty() && viewport.isValid())
    fun stroke(a: RotationAction): Stroke {
        val path = a.points.map { requireNotNull(viewport.denormalize(it)) }
        require(path.size == 1 || path.any { it != path.first() }) {
            "Đường đi cần hai vị trí khác nhau."
        }
        return Stroke(path, a.ms, a.startOffsetMs)
    }
    groups.forEach { g ->
        if (g.mode == ExecutionMode.PARALLEL) {
            add(Operation(GestureCommand.Batch(g.actions.map(::stroke))))
        } else
            g.actions.forEach { a ->
                repeat(a.repeatCount) {
                when (a) {
                    is RotationAction.Delay -> add(Operation(waitMs = a.ms))
                    is RotationAction.Tap ->
                        add(Operation(GestureCommand.Tap(stroke(a).points.first())))
                    is RotationAction.Hold ->
                        add(Operation(GestureCommand.Hold(stroke(a).points.first(), a.ms)))
                    else -> add(Operation(GestureCommand.Batch(listOf(stroke(a)))))
                }
                if (a.delayAfterMs > 0) add(Operation(waitMs = a.delayAfterMs))
                }
            }
    }
}
