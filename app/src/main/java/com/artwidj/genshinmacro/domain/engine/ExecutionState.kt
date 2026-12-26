package com.artwidj.genshinmacro.domain.engine

enum class ExecutionPhase(val displayName: String) {
    IDLE("Chờ"),
    PREPARING("Chuẩn bị"),
    RUNNING("Đang chạy"),
    PAUSED("Tạm dừng"),
    STOPPING("Đang dừng"),
    STOPPED("Đã dừng"),
    COMPLETED("Hoàn tất"),
    ERROR("Lỗi");

    val isActive: Boolean
        get() = this == PREPARING || this == RUNNING || this == PAUSED || this == STOPPING

    val canStart: Boolean
        get() = this == IDLE || this == STOPPED || this == COMPLETED || this == ERROR

    val canPause: Boolean
        get() = this == RUNNING

    val canResume: Boolean
        get() = this == PAUSED

    val canSkip: Boolean
        get() = this == RUNNING || this == PAUSED

    val canStop: Boolean
        get() = this == PREPARING || this == RUNNING || this == PAUSED
}

enum class ExecutionErrorCode {
    INVALID_ROTATION,
    SERVICE_DISCONNECTED,
    CALIBRATION_MISMATCH,
    OUT_OF_BOUNDS_COORDINATE,
    DISPATCH_FAILED,
    UNEXPECTED_ERROR
}

data class ExecutionError(
    val code: ExecutionErrorCode,
    val message: String,
    val stepIndex: Int? = null
)

enum class StepSubPhase {
    NONE,
    DISPATCHING_GESTURE,
    WAITING_DELAY
}

data class ExecutionSnapshot(
    val phase: ExecutionPhase = ExecutionPhase.IDLE,
    val rotationId: String? = null,
    val rotationName: String? = null,
    val currentStepIndex: Int = 0,
    val loop: Long = 1,
    val totalLoops: Int? = 1,
    val betweenLoops: Boolean = false,
    val totalSteps: Int = 0,
    val currentStepLabel: String? = null,
    val subPhase: StepSubPhase = StepSubPhase.NONE,
    val completedSteps: Int = 0,
    val skippedSteps: Int = 0,
    val error: ExecutionError? = null,
    val statusMessage: String = "Sẵn sàng."
) {
    val loopText get() = "$loop/${totalLoops ?: "∞"}"
    val progressText: String
        get() = if (totalSteps <= 0) "0/0" else "${(currentStepIndex + 1).coerceAtMost(totalSteps)}/$totalSteps"
}
