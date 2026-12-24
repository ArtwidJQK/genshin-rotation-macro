package com.artwidj.genshinmacro

import com.artwidj.genshinmacro.domain.model.CalibrationProfile
import com.artwidj.genshinmacro.domain.model.CalibrationValidationResult
import com.artwidj.genshinmacro.domain.model.CalibrationValidator
import com.artwidj.genshinmacro.domain.model.NormalizedPoint
import com.artwidj.genshinmacro.domain.model.ScreenOrientation
import com.artwidj.genshinmacro.domain.model.ViewportInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalibrationModelsTest {
    @Test
    fun `normalize and denormalize round trip respects insets`() {
        val viewport = ViewportInfo(
            widthPx = 2400,
            heightPx = 1080,
            orientation = ScreenOrientation.LANDSCAPE,
            insetLeftPx = 100,
            insetTopPx = 40,
            insetRightPx = 100,
            insetBottomPx = 40
        )
        assertEquals(2200, viewport.usableWidthPx)
        assertEquals(1000, viewport.usableHeightPx)

        val normalized = viewport.normalize(1200f, 540f)
        assertNotNull(normalized)
        assertEquals(0.5f, normalized!!.x, 0.001f)
        assertEquals(0.5f, normalized.y, 0.001f)

        val screen = viewport.denormalize(normalized)
        assertNotNull(screen)
        assertEquals(1200f, screen!!.x, 0.5f)
        assertEquals(540f, screen.y, 0.5f)
    }

    @Test
    fun `out of bounds raw coordinates return null`() {
        val viewport = ViewportInfo(
            widthPx = 1000,
            heightPx = 2000,
            orientation = ScreenOrientation.PORTRAIT,
            insetTopPx = 100
        )
        assertNull(viewport.normalize(500f, 50f))
        assertNull(viewport.normalize(1050f, 500f))
        assertNull(viewport.denormalize(NormalizedPoint(-0.1f, 0.5f)))
    }

    @Test
    fun `validator detects missing orientation dimension and inset mismatch`() {
        val viewport = ViewportInfo(2400, 1080, ScreenOrientation.LANDSCAPE)

        val missing = CalibrationValidator.validate(null, ScreenOrientation.LANDSCAPE, viewport)
        assertTrue(missing is CalibrationValidationResult.Missing)

        val validProfile = CalibrationProfile(ScreenOrientation.LANDSCAPE, viewport)
        assertTrue(
            CalibrationValidator.validate(validProfile, ScreenOrientation.LANDSCAPE, viewport).isValid
        )

        val wrongOrientation = CalibrationValidator.validate(
            validProfile,
            ScreenOrientation.PORTRAIT,
            viewport
        )
        assertTrue(wrongOrientation is CalibrationValidationResult.OrientationMismatch)

        val resized = ViewportInfo(2340, 1080, ScreenOrientation.LANDSCAPE)
        val dimMismatch = CalibrationValidator.validate(
            validProfile,
            ScreenOrientation.LANDSCAPE,
            resized
        )
        assertTrue(dimMismatch is CalibrationValidationResult.DimensionMismatch)

        val insetChanged = ViewportInfo(2400, 1080, ScreenOrientation.LANDSCAPE, insetLeftPx = 80)
        val insetMismatch = CalibrationValidator.validate(
            validProfile,
            ScreenOrientation.LANDSCAPE,
            insetChanged
        )
        assertTrue(insetMismatch is CalibrationValidationResult.InsetsMismatch)
    }
}
