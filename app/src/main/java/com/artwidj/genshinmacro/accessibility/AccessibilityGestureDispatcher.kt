package com.artwidj.genshinmacro.accessibility

import android.os.SystemClock
import kotlinx.coroutines.*
import com.artwidj.genshinmacro.domain.engine.GestureCommand
import com.artwidj.genshinmacro.domain.engine.GestureDispatcher
import com.artwidj.genshinmacro.domain.engine.GestureFailureReason
import com.artwidj.genshinmacro.domain.engine.GestureResult
import com.artwidj.genshinmacro.domain.engine.ServiceConnectionState
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume

/**
 * Thread-safe bridge between the pure-Kotlin ExecutionCoordinator and Android's
 * GestureAccessibilityService.
 *
 * Design note on cancellation:
 * Android's AccessibilityService.dispatchGesture does not expose a per-gesture abort handle
 * without risking injecting a synthetic cancelling touch. When cancelActive() is invoked, this
 * dispatcher immediately marks the in-flight request cancelled, releases the waiting coroutine,
 * and ignores late callbacks so no subsequent step can run.
 */
class AccessibilityGestureDispatcher(
    private val clockMs: () -> Long = { SystemClock.elapsedRealtime() },
    private val wallClockMs: () -> Long = { System.currentTimeMillis() },
    private val timeoutPaddingMs: Long = DEFAULT_TIMEOUT_PADDING_MS
) : GestureDispatcher {

    private data class InFlightRequest(
        val requestId: Long,
        val command: GestureCommand,
        val startedAtMs: Long,
        val continuation: CancellableContinuation<GestureResult>
    )

    private val serviceRef = AtomicReference<GestureAccessibilityService?>(null)
    private val inFlightRef = AtomicReference<InFlightRequest?>(null)
    private val disconnectListeners = mutableListOf<() -> Unit>()
    private val listenerLock = Any()

    private val _connectionState = MutableStateFlow(ServiceConnectionState())
    override val connectionState: StateFlow<ServiceConnectionState> = _connectionState.asStateFlow()

    fun addDisconnectListener(listener: () -> Unit) {
        synchronized(listenerLock) {
            disconnectListeners.add(listener)
        }
    }

    fun attachService(service: GestureAccessibilityService) {
        serviceRef.set(service)
        _connectionState.value = ServiceConnectionState(
            connected = true,
            lastEventMessage = "Dịch vụ Trợ năng đã kết nối (chỉ gửi thao tác chạm).",
            lastChangedEpochMs = wallClockMs()
        )
    }

    fun detachService(service: GestureAccessibilityService, reason: String) {
        // Only clear if the detaching instance is still the active reference.
        if (serviceRef.compareAndSet(service, null)) {
            _connectionState.value = ServiceConnectionState(
                connected = false,
                lastEventMessage = reason,
                lastChangedEpochMs = wallClockMs()
            )
            failInFlight(GestureFailureReason.SERVICE_DISCONNECTED, reason)
            val listeners = synchronized(listenerLock) { disconnectListeners.toList() }
            listeners.forEach { it.invoke() }
        }
    }

    fun onServiceInterrupted() {
        _connectionState.value = _connectionState.value.copy(
            lastEventMessage = "Hệ thống đã tạm ngắt dịch vụ Trợ năng.",
            lastChangedEpochMs = wallClockMs()
        )
        synchronized(listenerLock) { disconnectListeners.toList() }.forEach { it() }
        failInFlight(
            GestureFailureReason.GESTURE_CANCELLED,
            "Hệ thống đã ngắt thao tác chạm đang chạy."
        )
    }

    private var release: CompletableDeferred<Unit>? = null
    private var deadline = 0L
    private val serial = kotlinx.coroutines.sync.Mutex()

    override suspend fun dispatch(command: GestureCommand): GestureResult = withContext(Dispatchers.Main.immediate) {
        if (!serial.tryLock()) return@withContext GestureResult.Failed(
            GestureFailureReason.DISPATCH_REJECTED, "Một cử chỉ khác đang chạy.")
        try {
            // Cancellation detaches a waiter, but Android might still own the stroke.
            release?.let { gate -> withTimeoutOrNull((deadline - clockMs()).coerceAtLeast(1)) { gate.await() } }
            ensureActive()
            send(command)
        } finally {
            serial.unlock()
        }
    }

    private suspend fun send(command: GestureCommand): GestureResult {
        val service = serviceRef.get()
            ?: return GestureResult.Failed(
                reason = GestureFailureReason.SERVICE_DISCONNECTED,
                message = "Dịch vụ Trợ năng chưa được bật hoặc đã ngắt kết nối."
            )

        val gate = CompletableDeferred<Unit>()
        release = gate
        deadline = clockMs() + command.durationMs + timeoutPaddingMs

        val timeoutMs = command.durationMs + timeoutPaddingMs
        val result = withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine<GestureResult> { continuation ->
                val startedAt = clockMs()
                val callbackLock = Any()
                var assignedId: Long? = null
                var earlyResult: GestureResult? = null
                var registered = false

                fun deliverOrBuffer(id: Long, result: GestureResult) {
                    gate.complete(Unit)
                    val shouldResumeDirectly = synchronized(callbackLock) {
                        if (!registered) {
                            earlyResult = result
                            false
                        } else {
                            true
                        }
                    }
                    if (shouldResumeDirectly) {
                        completeRequest(id, result)
                    }
                }

                val requestId = service.submitGesture(
                    command = command,
                    onCompleted = { id ->
                        deliverOrBuffer(
                            id = id,
                            result = GestureResult.Completed(
                                command = command,
                                elapsedMs = (clockMs() - startedAt).coerceAtLeast(0L)
                            )
                        )
                    },
                    onCancelled = { id ->
                        deliverOrBuffer(
                            id = id,
                            result = GestureResult.Failed(
                                reason = GestureFailureReason.GESTURE_CANCELLED,
                                message = "Thao tác chạm đã bị hệ thống hủy."
                            )
                        )
                    }
                )

                if (requestId == null) {
                    gate.complete(Unit)
                    if (continuation.isActive) {
                        continuation.resume(
                            GestureResult.Failed(
                                reason = GestureFailureReason.DISPATCH_REJECTED,
                                message = "Android từ chối thực hiện thao tác chạm."
                            )
                        )
                    }
                    return@suspendCancellableCoroutine
                }

                val buffered: GestureResult? = synchronized(callbackLock) {
                    assignedId = requestId
                    if (earlyResult != null) {
                        earlyResult
                    } else {
                        registered = true
                        inFlightRef.set(
                            InFlightRequest(
                                requestId = requestId,
                                command = command,
                                startedAtMs = startedAt,
                                continuation = continuation
                            )
                        )
                        null
                    }
                }

                if (buffered != null) {
                    if (continuation.isActive) {
                        continuation.resume(buffered)
                    }
                    return@suspendCancellableCoroutine
                }

                continuation.invokeOnCancellation {
                    val active = inFlightRef.get()
                    if (active != null && active.requestId == assignedId) {
                        inFlightRef.compareAndSet(active, null)
                    }
                }
            }
        }

        if (result == null) {
            // Timed out waiting for AccessibilityService callback.
            failInFlight(
                GestureFailureReason.TIMEOUT,
                "Quá thời gian chờ phản hồi thao tác chạm (${timeoutMs} ms)."
            )
            return GestureResult.Failed(
                reason = GestureFailureReason.TIMEOUT,
                message = "Quá thời gian chờ phản hồi thao tác chạm (${timeoutMs} ms)."
            )
        }

        return result
    }

    override fun cancelActive() {
        failInFlight(
            reason = GestureFailureReason.GESTURE_CANCELLED,
            message = "Thao tác chạm đã bị hủy theo yêu cầu."
        )
    }

    private fun completeRequest(requestId: Long, result: GestureResult) {
        val current = inFlightRef.get() ?: return
        if (current.requestId != requestId) return
        if (inFlightRef.compareAndSet(current, null) && current.continuation.isActive) {
            current.continuation.resume(result)
        }
    }

    private fun failInFlight(reason: GestureFailureReason, message: String) {
        val current = inFlightRef.getAndSet(null) ?: return
        if (current.continuation.isActive) {
            current.continuation.resume(GestureResult.Failed(reason, message))
        }
    }

    companion object {
        const val DEFAULT_TIMEOUT_PADDING_MS = 2_500L
    }
}
