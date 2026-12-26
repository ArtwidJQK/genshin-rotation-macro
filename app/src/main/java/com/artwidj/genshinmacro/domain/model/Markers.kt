package com.artwidj.genshinmacro.domain.model

// A path is an indivisible touch. Vertices are edited in place or appended/removed at the tail.
data class Marker(
    val action: RotationAction,
    val vertex: Int,
    val step: RotationStep?,
    val group: ActionGroup?,
) {
    val point
        get() = action.points[vertex]

    val key
        get() = action.id to vertex
}

fun Rotation.markers() = buildList {
    fun append(a: RotationAction, s: RotationStep? = null, g: ActionGroup? = null) {
        a.points.indices.forEach { add(Marker(a, it, s, g)) }
    }
    steps.forEach { s -> s.groups.forEach { g -> g.actions.forEach { append(it, s, g) } } }
    free.forEach { append(it) }
}

fun Rotation.without(id: String) =
    copy(
        free = free.filterNot { it.id == id },
        steps =
            steps.mapNotNull { s ->
                s.copy(
                        groups =
                            s.groups.mapNotNull { g ->
                                g.copy(actions = g.actions.filterNot { it.id == id }).takeIf {
                                    it.actions.isNotEmpty()
                                }
                            }
                    )
                    .takeIf { it.groups.isNotEmpty() }
            },
    )

fun Rotation.place(a: RotationAction, groupId: String?): Rotation {
    if (groupId == null) return copy(free = free + a)
    require(steps.any { s -> s.groups.any { it.id == groupId } })
    return copy(
        steps =
            steps.map { s ->
                s.copy(
                    groups =
                        s.groups.map {
                            if (it.id == groupId) it.copy(actions = it.actions + a) else it
                        }
                )
            }
    )
}

fun Rotation.modify(
    marker: Marker,
    change: (List<RotationAction>, Int) -> List<RotationAction>,
): Rotation {
    fun alter(list: List<RotationAction>) =
        change(list, list.indexOfFirst { it.id == marker.action.id })
    if (marker.group == null) return copy(free = alter(free))
    return copy(
        steps =
            steps.map { s ->
                if (s.id != marker.step?.id) s
                else
                    s.copy(
                        groups =
                            s.groups.map { g ->
                                if (g.id != marker.group.id) g
                                else g.copy(actions = alter(g.actions))
                            }
                    )
            }
    )
}

/** Quick placement appends a runnable sequential step, including repeated coordinates. */
fun Rotation.appendPointStep(action: RotationAction): Rotation =
    copy(steps = steps + RotationStep(
        label = "Bước ${steps.size + 1}",
        groups = listOf(ActionGroup(actions = listOf(action))),
    ))

/** Add a point to a named step, opening a group only when the user places its first action. */
fun Rotation.appendToStep(
    action: RotationAction, stepId: String?, groupId: String?, label: String, mode: ExecutionMode
): Rotation {
    val step = steps.find { it.id == stepId }
    val group = step?.groups?.find { it.id == groupId }
    if (group != null) return place(action, group.id)
    val newGroup = ActionGroup(mode = mode, actions = listOf(action))
    return if (step == null) copy(steps = steps + RotationStep(label = label, groups = listOf(newGroup)))
    else copy(steps = steps.map { if (it.id == step.id) it.copy(groups = it.groups + newGroup) else it })
}

/** Conversion is explicit: simultaneous strokes have no independent post-delay. */
fun Rotation.changeGroupMode(groupId: String, mode: ExecutionMode): Rotation =
    copy(steps = steps.map { s -> s.copy(groups = s.groups.map { g ->
        if (g.id != groupId || g.mode == mode) g else g.copy(mode = mode,
            actions = if (mode == ExecutionMode.PARALLEL) g.actions.map { it.edit(after = 0) } else g.actions.map { it.withStartOffset(0L) })
    }) })
