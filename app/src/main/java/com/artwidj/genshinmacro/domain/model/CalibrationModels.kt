package com.artwidj.genshinmacro.domain.model

import com.artwidj.genshinmacro.domain.engine.ScreenPoint
import kotlin.math.abs

/**
 * Physical window viewport and system-inset snapshot recorded during calibration.
 */
data class ViewportInfo(
    val widthPx: Int,
    val heightPx: Int,
    val orientation: ScreenOrientation,
    val insetLeftPx: Int = 0,
    val insetTopPx: Int = 0,
    val insetRightPx: Int = 0,
    val insetBottomPx: Int = 0
) {
    val usableWidthPx: Int
        get() = (widthPx - insetLeftPx - insetRightPx).coerceAtLeast(0)

    val usableHeightPx: Int
        get() = (heightPx - insetTopPx - insetBottomPx).coerceAtLeast(0)

    fun isValid(): Boolean =
        widthPx > 0 &&
            heightPx > 0 &&
            insetLeftPx >= 0 &&
            insetTopPx >= 0 &&
            insetRightPx >= 0 &&
            insetBottomPx >= 0 &&
            usableWidthPx > 0 &&
            usableHeightPx > 0

    /**
     * Converts a raw pixel coordinate inside this viewport to a normalized [0f, 1f] point.
     * Returns null if the raw coordinate is outside the usable viewport bounds.
     */
    fun normalize(rawX: Float, rawY: Float): NormalizedPoint? {
        if (!isValid() || !rawX.isFinite() || !rawY.isFinite()) return null
        val relX = rawX - insetLeftPx
        val relY = rawY - insetTopPx
        if (relX < 0f || relX >= usableWidthPx.toFloat()) return null
        if (relY < 0f || relY >= usableHeightPx.toFloat()) return null
        return NormalizedPoint(
            x = (relX / usableWidthPx.toFloat()).coerceIn(0f, 1f),
            y = (relY / usableHeightPx.toFloat()).coerceIn(0f, 1f)
        )
    }

    /**
     * Converts a normalized point into screen pixel coordinates inside this viewport.
     * Returns null if the point or viewport is invalid.
     */
    fun denormalize(point: NormalizedPoint): ScreenPoint? {
        if (!isValid() || !point.isInBounds()) return null
        val x = insetLeftPx + point.x * usableWidthPx.toFloat()
        val y = insetTopPx + point.y * usableHeightPx.toFloat()
        return ScreenPoint(x.coerceAtMost(widthPx - insetRightPx - 1f), y.coerceAtMost(heightPx - insetBottomPx - 1f))
    }
}

data class CalibrationProfile(
    val orientation: ScreenOrientation,
    val viewport: ViewportInfo,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

sealed interface CalibrationValidationResult {
    val isValid: Boolean
    val message: String

    data object Valid : CalibrationValidationResult {
        override val isValid: Boolean = true
        override val message: String = "Hiệu chỉnh khớp với màn hình hiện tại."
    }

    data class Missing(
        val orientation: ScreenOrientation
    ) : CalibrationValidationResult {
        override val isValid: Boolean = false
        override val message: String =
            "Chưa hiệu chỉnh tọa độ cho chế độ ${orientation.displayName}."
    }

    data class OrientationMismatch(
        val expected: ScreenOrientation,
        val actual: ScreenOrientation
    ) : CalibrationValidationResult {
        override val isValid: Boolean = false
        override val message: String =
            "Hướng màn hình không khớp (cần ${expected.displayName}, hiện tại ${actual.displayName})."
    }

    data class DimensionMismatch(
        val expectedWidth: Int,
        val expectedHeight: Int,
        val actualWidth: Int,
        val actualHeight: Int
    ) : CalibrationValidationResult {
        override val isValid: Boolean = false
        override val message: String =
            "Kích thước vùng hiển thị đã thay đổi (${expectedWidth}×${expectedHeight} → " +
                "${actualWidth}×${actualHeight}). Cần hiệu chỉnh lại."
    }

    data class InsetsMismatch(
        override val message: String =
            "Vùng tai thỏ / thanh hệ thống đã thay đổi. Cần hiệu chỉnh lại."
    ) : CalibrationValidationResult {
        override val isValid: Boolean = false
    }

    data class InvalidViewport(
        override val message: String = "Thông số màn hình không hợp lệ."
    ) : CalibrationValidationResult {
        override val isValid: Boolean = false
    }
}

object CalibrationValidator {
    const val DIMENSION_TOLERANCE_PX = 2
    const val INSET_TOLERANCE_PX = 4

    fun validate(
        profile: CalibrationProfile?,
        expectedOrientation: ScreenOrientation,
        currentViewport: ViewportInfo
    ): CalibrationValidationResult {
        if (!currentViewport.isValid()) {
            return CalibrationValidationResult.InvalidViewport()
        }
        if (currentViewport.orientation != expectedOrientation) {
            return CalibrationValidationResult.OrientationMismatch(
                expected = expectedOrientation,
                actual = currentViewport.orientation
            )
        }
        if (profile == null) {
            return CalibrationValidationResult.Missing(expectedOrientation)
        }
        if (profile.orientation != currentViewport.orientation ||
            profile.viewport.orientation != currentViewport.orientation
        ) {
            return CalibrationValidationResult.OrientationMismatch(
                expected = profile.orientation,
                actual = currentViewport.orientation
            )
        }
        if (abs(profile.viewport.widthPx - currentViewport.widthPx) > DIMENSION_TOLERANCE_PX ||
            abs(profile.viewport.heightPx - currentViewport.heightPx) > DIMENSION_TOLERANCE_PX
        ) {
            return CalibrationValidationResult.DimensionMismatch(
                expectedWidth = profile.viewport.widthPx,
                expectedHeight = profile.viewport.heightPx,
                actualWidth = currentViewport.widthPx,
                actualHeight = currentViewport.heightPx
            )
        }
        val insetDrift =
            abs(profile.viewport.insetLeftPx - currentViewport.insetLeftPx) > INSET_TOLERANCE_PX ||
                abs(profile.viewport.insetTopPx - currentViewport.insetTopPx) > INSET_TOLERANCE_PX ||
                abs(profile.viewport.insetRightPx - currentViewport.insetRightPx) > INSET_TOLERANCE_PX ||
                abs(profile.viewport.insetBottomPx - currentViewport.insetBottomPx) > INSET_TOLERANCE_PX
        if (insetDrift) {
            return CalibrationValidationResult.InsetsMismatch()
        }
        return CalibrationValidationResult.Valid
    }
}
