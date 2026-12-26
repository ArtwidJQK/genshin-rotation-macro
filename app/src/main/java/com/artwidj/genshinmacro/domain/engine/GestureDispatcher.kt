package com.artwidj.genshinmacro.domain.engine

import kotlinx.coroutines.flow.StateFlow

/**
 * Coordinates for a single gesture in actual screen pixels.
 */
data class ScreenPoint(
    val x: Float,
    val y: Float
) {
    init {
        require(x.isFinite() && y.isFinite()) { "Tọa độ màn hình phải là số hữu hạn." }
        require(x >= 0f && y >= 0f) { "Tọa độ màn hình không được âm." }
    }
}

sealed interface GestureCommand {
    val point: ScreenPoint
    val durationMs: Long

    data class Tap(
        override val point: ScreenPoint,
        override val durationMs: Long = DEFAULT_TAP_DURATION_MS
    ) : GestureCommand {
        init {
            require(durationMs in MIN_DURATION_MS..MAX_TAP_DURATION_MS) {
                "Thời lượng TAP phải nằm trong $MIN_DURATION_MS..$MAX_TAP_DURATION_MS ms."
            }
        }
    }

    data class Hold(
        override val point: ScreenPoint,
        override val durationMs: Long
    ) : GestureCommand {
        init {
            require(durationMs in MIN_HOLD_DURATION_MS..MAX_HOLD_DURATION_MS) {
                "Thời lượng HOLD phải nằm trong $MIN_HOLD_DURATION_MS..$MAX_HOLD_DURATION_MS ms."
            }
        }
    }

    data class Batch(val strokes: List<Stroke>) : GestureCommand {
        init {
            require(strokes.size in 1..10)
            require(strokes.all { it.points.isNotEmpty() && it.durationMs in 1..60000L && it.startOffsetMs in 0L..5000L && it.startOffsetMs + it.durationMs <= 60000L })
        }
        override val point = strokes.first().points.first()
        override val durationMs = strokes.maxOf { it.startOffsetMs + it.durationMs }
    }

    companion object {
        const val MIN_DURATION_MS = 10L
        const val DEFAULT_TAP_DURATION_MS = 50L
        const val MAX_TAP_DURATION_MS = 250L
        const val MIN_HOLD_DURATION_MS = 80L
        const val MAX_HOLD_DURATION_MS = 10_000L
    }
}

enum class GestureFailureReason {
    SERVICE_DISCONNECTED,
    DISPATCH_REJECTED,
    GESTURE_CANCELLED,
    INVALID_COMMAND,
    TIMEOUT,
    UNEXPECTED_ERROR
}

sealed interface GestureResult {
    data class Completed(
        val command: GestureCommand,
        val elapsedMs: Long
    ) : GestureResult

    data class Failed(
        val reason: GestureFailureReason,
        val message: String
    ) : GestureResult
}

data class ServiceConnectionState(
    val connected: Boolean = false,
    val lastEventMessage: String = "Chưa kết nối dịch vụ Trợ năng.",
    val lastChangedEpochMs: Long = 0L
)

/**
 * Abstraction over Android AccessibilityService.dispatchGesture so the execution
 * engine and tests never depend directly on Android framework classes.
 */
interface GestureDispatcher {
    val connectionState: StateFlow<ServiceConnectionState>

    /**
     * Dispatches a single TAP or HOLD gesture and suspends until Android reports
     * completion, cancellation, rejection, or service disconnection.
     */
    suspend fun dispatch(command: GestureCommand): GestureResult

    /**
     * Best-effort cancellation of any in-flight gesture. Must be safe to call
     * when no gesture is active or after the service has disconnected.
     */
    fun cancelActive()
}
