package com.artwidj.genshinmacro

import com.artwidj.genshinmacro.domain.model.*
import com.artwidj.genshinmacro.domain.storage.*
import org.junit.Assert.*
import org.junit.Test

class MarkerTest {
    @Test
    fun movePathPreservingIdentityAndTiming() {
        val g = newGroup()
        val a = g.actions.single().edit(Kind.JOYSTICK, duration = 300).withId("path")
        val r =
            Rotation(
                name = "Test",
                steps = listOf(RotationStep(label = "s", groups = listOf(g))),
                free = listOf(a),
            )
        val moved = r.without(a.id).place(a, g.id)
        assertEquals(r.markers().last().key, moved.markers().last().key)
        assertEquals(a, moved.markers().last().action)
        val result =
            RotationJsonCodec.decodeRotations(RotationJsonCodec.encodeSingle(r))
                as DecodeResult.Success
        assertEquals(r, result.value.single())
    }

    @Test
    fun quickPlacementAppendsRunnableStepsIncludingRepeatedPoints() {
        val point = NormalizedPoint(.25f, .75f)
        val one = RotationAction.Tap(point = point, delayAfterMs = 300)
        val two = RotationAction.Hold(point = point, durationMs = 500)
        val rotation = Rotation(name = "Quick").appendPointStep(one).appendPointStep(two)
        assertTrue(rotation.validateForExecution().isEmpty())
        assertEquals(listOf(one, two), rotation.steps.map { it.groups.single().actions.single() })
        assertEquals(listOf("Bước 1", "Bước 2"), rotation.steps.map { it.label })
        assertTrue(rotation.free.isEmpty())
        assertEquals(2, rotation.steps.map { it.id }.distinct().size)
    }

    @Test
    fun rightAndBottomStayInsideScreen() {
        val v = ViewportInfo(120, 240, ScreenOrientation.PORTRAIT, insetBottomPx = 20)
        assertNull(v.normalize(120f, 220f))
        assertEquals(219f, v.denormalize(NormalizedPoint(1f, 1f))!!.y)
    }
}
