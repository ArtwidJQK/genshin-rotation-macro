package com.artwidj.genshinmacro.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.content.Intent
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import com.artwidj.genshinmacro.di.AppContainer
import com.artwidj.genshinmacro.domain.engine.GestureCommand
import java.util.concurrent.atomic.AtomicLong

/**
 * Minimal gesture-only AccessibilityService.
 *
 * Hard safety boundaries:
 * - canPerformGestures = true ONLY.
 * - Does NOT subscribe to accessibility events.
 * - Does NOT retrieve window content, inspect UI trees, or interact with game internals.
 * - Does NOT auto-start or auto-resume any rotation on connection or service restart.
 */
class GestureAccessibilityService : AccessibilityService() {
    private val mainHandler = Handler(Looper.getMainLooper())


    override fun onServiceConnected() {
        super.onServiceConnected()
        AppContainer.ensureInitialized(applicationContext)
        AppContainer.gestureDispatcher.attachService(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally ignored. This service performs user-authorized gestures only.
    }

    override fun onInterrupt() {
        AppContainer.ensureInitialized(applicationContext)
        AppContainer.gestureDispatcher.onServiceInterrupted()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        AppContainer.ensureInitialized(applicationContext)
        AppContainer.gestureDispatcher.detachService(this, reason = "Dịch vụ Trợ năng đã bị ngắt kết nối.")
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        AppContainer.ensureInitialized(applicationContext)
        AppContainer.gestureDispatcher.detachService(this, reason = "Dịch vụ Trợ năng đã dừng.")
        super.onDestroy()
    }

    /**
     * Submits one coordinated gesture to Android's Accessibility framework.
     *
     * Returns true if the framework accepted the gesture for dispatch, false if rejected.
     */
    fun submitGesture(
        command: GestureCommand,
        onCompleted: (requestId: Long) -> Unit,
        onCancelled: (requestId: Long) -> Unit
    ): Long? {
        val requestId = dispatchSequence.incrementAndGet()
        val strokes = if (command is GestureCommand.Batch) command.strokes
            else listOf(com.artwidj.genshinmacro.domain.engine.Stroke(listOf(command.point), command.durationMs))
        if (strokes.size > GestureDescription.getMaxStrokeCount() ||
            command.durationMs > GestureDescription.getMaxGestureDuration()) return null
        val builder = GestureDescription.Builder()
        strokes.forEach { stroke ->
            val path = Path().apply {
                val start = stroke.points.first()
                moveTo(start.x, start.y)
                stroke.points.drop(1).forEach { lineTo(it.x, it.y) }
            }
            builder.addStroke(GestureDescription.StrokeDescription(path, stroke.startOffsetMs, stroke.durationMs))
        }
        val description = builder.build()

        val accepted = try {
            dispatchGesture(
                description,
                object : GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        onCompleted(requestId)
                    }

                    override fun onCancelled(gestureDescription: GestureDescription?) {
                        onCancelled(requestId)
                    }
                },
                mainHandler
            )
        } catch (_: Exception) {
            false
        }

        return if (accepted) requestId else null
    }

    companion object {
        private val dispatchSequence = AtomicLong(0L)
        /**
         * Checks whether this app's AccessibilityService is enabled in Android Settings
         * by matching only our own component name.
         */
        fun isEnabledInSettings(context: Context): Boolean {
            val expected = "${context.packageName}/${GestureAccessibilityService::class.java.name}"
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            return enabledServices
                .split(':')
                .any { it.equals(expected, ignoreCase = true) }
        }
    }
}
