package com.artwidj.genshinmacro.domain.engine

import com.artwidj.genshinmacro.domain.model.CalibrationProfile
import com.artwidj.genshinmacro.domain.model.CalibrationValidator
import com.artwidj.genshinmacro.domain.model.LoopMode
import com.artwidj.genshinmacro.domain.model.Rotation
import com.artwidj.genshinmacro.domain.model.ViewportInfo
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Pure Kotlin contract for the hybrid execution engine. */
interface ExecutionCoordinator {
    val state: StateFlow<ExecutionSnapshot>

    /** Starts a rotation from step 0. Returns false if another run is already active. */
    suspend fun start(
        rotation: Rotation,
        viewport: ViewportInfo,
        calibrationProfile: CalibrationProfile?,
        requireCalibrationMatch: Boolean = true,
    ): Boolean

    /**
     * Pauses execution.
     * - During an in-flight gesture: cancels waiting for that gesture; Resume retries the same
     *   coordinated operation.
     * - During post-step delay: cancels remaining delay; Resume advances cleanly to the next step.
     */
    suspend fun pause(): Boolean

    /** Resumes from PAUSED state without creating duplicate execution loops. */
    suspend fun resume(): Boolean

    /** Skips exactly one step. Never double-skips when called rapidly. */
    suspend fun skip(): Boolean

    /** Stops execution immediately, cancelling pending delays and gestures. */
    suspend fun stop(reason: String = "Đã dừng theo yêu cầu người dùng."): Boolean

    /**
     * Handles unexpected AccessibilityService disconnection. Forces active execution to ERROR
     * without auto-resume.
     */
    suspend fun onServiceDisconnected(message: String = "Dịch vụ Trợ năng đã ngắt kết nối.")

    /** Returns STOPPED / COMPLETED / ERROR back to IDLE when no run is active. */
    suspend fun resetToIdle(): Boolean
}

/**
 * Single-loop, coroutine-safe implementation of the hybrid execution state machine.
 *
 * State transitions: IDLE / STOPPED / COMPLETED / ERROR -> PREPARING -> RUNNING | ERROR RUNNING ->
 * PAUSED -> RUNNING RUNNING / PAUSED -> SKIP (single step) -> RUNNING | PAUSED | COMPLETED
 * PREPARING / RUNNING / PAUSED -> STOPPING -> STOPPED RUNNING -> COMPLETED PREPARING / RUNNING ->
 * ERROR (on service disconnect or dispatch failure)
 */
class DefaultExecutionCoordinator(
    private val gestureDispatcher: GestureDispatcher,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val permitted: (ViewportInfo) -> Boolean = { true },
    private val delayFn: suspend (Long) -> Unit = { delay(it) },
) : ExecutionCoordinator {

    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val lock = Mutex()

    private val _state = MutableStateFlow(ExecutionSnapshot())
    override val state: StateFlow<ExecutionSnapshot> = _state.asStateFlow()

    private var job: Job? = null
    private var generation = 0L
    private lateinit var rotation: Rotation
    private lateinit var viewport: ViewportInfo
    private var plan = emptyList<List<Operation>>()
    private var step = 0
    private var operation = 0
    private var loop = 1L
    private var interval = false
    private var skipping = false

    override suspend fun start(
        rotation: Rotation,
        viewport: ViewportInfo,
        calibrationProfile: CalibrationProfile?,
        requireCalibrationMatch: Boolean,
    ): Boolean =
        lock.withLock {
            if (!_state.value.phase.canStart) {
                return@withLock false
            }

            _state.value =
                ExecutionSnapshot(
                    phase = ExecutionPhase.PREPARING,
                    totalLoops =
                        rotation.loop.count.takeIf { rotation.loop.mode == LoopMode.FIXED },
                    rotationId = rotation.id,
                    rotationName = rotation.name,
                    currentStepIndex = 0,
                    totalSteps = rotation.steps.size,
                    statusMessage = "Đang kiểm tra chuỗi thao tác...",
                )

            val validationErrors = rotation.validateForExecution()
            if (validationErrors.isNotEmpty()) {
                failLocked(
                    code = ExecutionErrorCode.INVALID_ROTATION,
                    message = validationErrors.first(),
                    stepIndex = null,
                )
                return@withLock false
            }

            if (requireCalibrationMatch) {
                val calibrationCheck =
                    CalibrationValidator.validate(
                        profile = calibrationProfile,
                        expectedOrientation = rotation.orientation,
                        currentViewport = viewport,
                    )
                if (!calibrationCheck.isValid) {
                    failLocked(
                        code = ExecutionErrorCode.CALIBRATION_MISMATCH,
                        message = calibrationCheck.message,
                        stepIndex = null,
                    )
                    return@withLock false
                }
            } else if (!viewport.isValid()) {
                failLocked(
                    code = ExecutionErrorCode.OUT_OF_BOUNDS_COORDINATE,
                    message = "Kích thước màn hình không hợp lệ.",
                    stepIndex = null,
                )
                return@withLock false
            }

            if (!gestureDispatcher.connectionState.value.connected) {
                failLocked(
                    code = ExecutionErrorCode.SERVICE_DISCONNECTED,
                    message = "Dịch vụ Trợ năng chưa được bật hoặc chưa kết nối.",
                    stepIndex = null,
                )
                return@withLock false
            }

            plan =
                try {
                    rotation.steps.map { it.compile(viewport) }
                } catch (e: IllegalArgumentException) {
                    failLocked(
                        ExecutionErrorCode.INVALID_ROTATION,
                        e.message ?: "Đường đi không hợp lệ.",
                        null,
                    )
                    return false
                }
            this.rotation = rotation
            this.viewport = viewport
            step = 0
            operation = 0
            loop = 1
            interval = false
            skipping = false
            launchLocked()
            true
        }

    private fun invalidateLocked() {
        generation++
        job?.cancel()
        job = null
        gestureDispatcher.cancelActive()
    }

    private fun publish(
        phase: ExecutionPhase,
        message: String,
        sub: StepSubPhase = StepSubPhase.NONE,
    ) {
        _state.value =
            state.value.copy(
                phase = phase,
                currentStepIndex = step,
                currentStepLabel = rotation.steps[step].label,
                loop = loop,
                betweenLoops = interval,
                subPhase = sub,
                statusMessage = message,
            )
    }

    // Returns false at the terminal boundary. An interval belongs to the completed loop.
    private fun advance(skipped: Boolean = false): Boolean {
        if (interval) {
            interval = false
            loop++
            step = 0
            return true
        }
        if (!skipped && ++operation < plan[step].size) return true
        operation = 0
        val s = state.value
        _state.value =
            if (skipped) s.copy(skippedSteps = s.skippedSteps + 1)
            else s.copy(completedSteps = s.completedSteps + 1)
        if (step < plan.lastIndex) step++
        else if (s.totalLoops == null || loop < s.totalLoops) interval = true
        else {
            publish(ExecutionPhase.COMPLETED, "Hoàn tất $loop vòng.")
            job = null
            return false
        }
        return true
    }

    override suspend fun pause() =
        lock.withLock {
            val current = state.value
            if (!current.phase.canPause) return false
            invalidateLocked()
            if (current.subPhase == StepSubPhase.WAITING_DELAY && !advance()) return true
            publish(
                ExecutionPhase.PAUSED,
                if (current.subPhase == StepSubPhase.DISPATCHING_GESTURE)
                    "Tiếp tục sẽ thử lại cử chỉ đang dở."
                else "Đang tạm dừng.",
            )
            true
        }

    override suspend fun resume() =
        lock.withLock {
            if (!state.value.phase.canResume) return false
            if (!gestureDispatcher.connectionState.value.connected) {
                failLocked(
                    ExecutionErrorCode.SERVICE_DISCONNECTED,
                    "Trợ năng đã ngắt kết nối.",
                    step,
                )
                return false
            }
            launchLocked()
            true
        }

    override suspend fun skip() =
        lock.withLock {
            val phase = state.value.phase
            if (!phase.canSkip || interval || skipping) return false
            invalidateLocked()
            skipping = phase == ExecutionPhase.RUNNING
            if (advance(skipped = true)) {
                publish(phase, "Đã bỏ qua một bước.")
                if (skipping) launchLocked()
            }
            true
        }

    override suspend fun stop(reason: String): Boolean =
        withContext(NonCancellable) {
            val old =
                lock.withLock {
                    if (!state.value.phase.canStop) return@withContext false
                    val previous = job
                    _state.value = state.value.copy(phase = ExecutionPhase.STOPPING)
                    invalidateLocked()
                    previous
                }
            old?.join()
            lock.withLock {
                _state.value =
                    state.value.copy(
                        phase = ExecutionPhase.STOPPED,
                        subPhase = StepSubPhase.NONE,
                        statusMessage = reason,
                    )
            }
            true
        }

    override suspend fun onServiceDisconnected(message: String) {
        lock.withLock {
            if (state.value.phase.canStop) {
                invalidateLocked()
                failLocked(ExecutionErrorCode.SERVICE_DISCONNECTED, message, step)
            }
        }
    }

    override suspend fun resetToIdle() =
        lock.withLock {
            if (state.value.phase.isActive) return false
            _state.value = ExecutionSnapshot()
            true
        }

    private fun launchLocked() {
        val token = ++generation
        publish(ExecutionPhase.RUNNING, "Đang chạy")
        job =
            scope.launch {
                try {
                    while (true) {
                        val op =
                            lock.withLock {
                                if (token != generation) return@launch
                                if (!permitted(viewport)) {
                                    failLocked(
                                        ExecutionErrorCode.CALIBRATION_MISMATCH,
                                        "Màn hình hoặc quyền đã thay đổi.",
                                        step,
                                    )
                                    return@launch
                                }
                                if (!gestureDispatcher.connectionState.value.connected) {
                                    failLocked(
                                        ExecutionErrorCode.SERVICE_DISCONNECTED,
                                        "Trợ năng đã ngắt kết nối.",
                                        step,
                                    )
                                    return@launch
                                }
                                skipping = false
                                val next =
                                    if (interval) Operation(waitMs = rotation.loop.intervalMs)
                                    else plan[step][operation]
                                publish(
                                    ExecutionPhase.RUNNING,
                                    if (interval) "Nghỉ giữa vòng"
                                    else
                                        "${rotation.steps[step].label} · ${operation+1}/${plan[step].size}",
                                    if (next.gesture == null) StepSubPhase.WAITING_DELAY
                                    else StepSubPhase.DISPATCHING_GESTURE,
                                )
                                next
                            }
                        ensureActive()
                        val result =
                            if (op.gesture != null) gestureDispatcher.dispatch(op.gesture)
                            else {
                                if (op.waitMs > 0) delayFn(op.waitMs)
                                else
                                    delay(
                                        1
                                    ) // yield even with a synchronous fake dispatcher and zero
                                      // interval
                                null
                            }
                        lock.withLock {
                            if (token != generation) return@launch
                            if (result is GestureResult.Failed) {
                                failLocked(
                                    if (result.reason == GestureFailureReason.SERVICE_DISCONNECTED)
                                        ExecutionErrorCode.SERVICE_DISCONNECTED
                                    else ExecutionErrorCode.DISPATCH_FAILED,
                                    result.message,
                                    step,
                                )
                                return@launch
                            }
                            if (!advance()) return@launch
                            publish(ExecutionPhase.RUNNING, "Đang chạy")
                        }
                    }
                } catch (e: Exception) {
                    withContext(NonCancellable) {
                        lock.withLock {
                            if (token == generation)
                                failLocked(
                                    ExecutionErrorCode.UNEXPECTED_ERROR,
                                    e.message ?: "Không thể chạy.",
                                    step,
                                )
                        }
                    }
                }
            }
    }

    private fun failLocked(code: ExecutionErrorCode, message: String, stepIndex: Int?) {
        job = null
        _state.value =
            state.value.copy(
                phase = ExecutionPhase.ERROR,
                subPhase = StepSubPhase.NONE,
                error = ExecutionError(code, message, stepIndex),
                statusMessage = message,
            )
    }
}
