package com.artwidj.genshinmacro.data

import android.content.Context
import androidx.compose.runtime.*
import com.artwidj.genshinmacro.di.AppContainer
import com.artwidj.genshinmacro.domain.model.*
import com.artwidj.genshinmacro.domain.storage.*
import java.util.concurrent.Executors

/** One workspace shared by the activity and explicitly armed calibration window. */
class Draft(context: Context, original: Rotation?) {
    private val savedId = original?.id
    private val prefs = context.getSharedPreferences("drafts", Context.MODE_PRIVATE)
    private val key = original?.let { "saved-" + it.id } ?: "new"
    private val base =
        original
            ?: Rotation(
                name = "Chuỗi mới",
                orientation = ViewportHelper.currentOrientation(context),
            )
    private val history = History(base)
    var value by mutableStateOf(base)
        private set

    var message by mutableStateOf("Bản nháp")
    var captureStepId by mutableStateOf<String?>(null)
    var captureGroupId by mutableStateOf<String?>(null)
    var captureMode by mutableStateOf(ExecutionMode.SEQUENTIAL)
    var captureStepName by mutableStateOf("")
    var captureKind by mutableStateOf(Kind.TAP)
    var captureDelay by mutableStateOf(0L)
    var captureHold by mutableStateOf(500L)
    var captureRepeat by mutableStateOf(1)
    var captureOffset by mutableStateOf(0L)
    var captureFree by mutableStateOf(false)

    var closed by mutableStateOf(false)
        private set

    val canUndo
        get() = history.canUndo

    val canRedo
        get() = history.canRedo

    init {
        prefs.getString(key, null)?.let { json ->
            val restored =
                (RotationJsonCodec.decodeRotations(json) as? DecodeResult.Success)
                    ?.value
                    ?.singleOrNull()
            if (
                restored != null &&
                    restored.canRestoreOver(
                        original,
                        AppContainer.rotationRepository.rotations.value,
                    )
            ) {
                history.push(restored)
                value = restored
                message = "Đã khôi phục bản nháp"
            } else message = "Bản nháp cũ không khớp"
        }
    }

    fun update(next: Rotation) {
        if (closed) return
        val error = next.validateForSave().firstOrNull()
        if (error != null) {
            message = error
            return
        }
        history.push(next)
        publish()
    }

    fun undo() {
        history.undo()
        publish()
    }

    fun redo() {
        history.redo()
        publish()
    }

    private fun publish() {
        if (closed) return
        val snapshot = history.current
        value = snapshot
        message = "Đang lưu nháp…"
        writer.execute {
            if (closed || value !== snapshot) return@execute
            val saved =
                runCatching {
                        prefs
                            .edit()
                            .putString(key, RotationJsonCodec.encodeSingle(snapshot))
                            .commit()
                    }
                    .getOrDefault(false)
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                if (!closed && value === snapshot && message == "Đang lưu nháp…")
                    message = if (saved) "Đã lưu nháp" else "Không thể lưu nháp"
            }
        }
    }

    fun finish(save: Boolean): Boolean {
        if (closed) return false
        if (save) {
            val saved = AppContainer.rotationRepository.rotations.value.find { it.id == value.id }
            if ((savedId != null && saved != base) || (savedId == null && saved != null)) {
                message = "Chuỗi đã thay đổi. Hãy mở lại."
                return false
            }
            val result = AppContainer.rotationRepository.save(value)
            if (result is StorageResult.Error) {
                message = result.message
                return false
            }
            AppContainer.rotationRepository.setActiveRotation(value.id)
        }
        closed = true
        writer.execute { prefs.edit().remove(key).commit() }
        return true
    }

    companion object {
        private val writer = Executors.newSingleThreadExecutor()
        var active: Draft? = null
            private set

        fun open(context: Context, original: Rotation?): Draft {
            val existing = active
            if (
                existing != null &&
                    !existing.closed &&
                    existing.key == (original?.let { "saved-" + it.id } ?: "new") &&
                    (original == null || existing.base == original)
            )
                return existing
            return Draft(context, original).also { active = it }
        }
    }
}
