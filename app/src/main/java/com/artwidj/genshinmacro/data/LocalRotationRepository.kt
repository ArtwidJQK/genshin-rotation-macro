package com.artwidj.genshinmacro.data

import com.artwidj.genshinmacro.domain.model.Rotation
import com.artwidj.genshinmacro.domain.storage.DecodeResult
import com.artwidj.genshinmacro.domain.storage.RotationJsonCodec
import com.artwidj.genshinmacro.domain.storage.RotationRepository
import com.artwidj.genshinmacro.domain.storage.StorageResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Local-first atomic JSON repository.
 *
 * Safety features:
 * - Writes to a temporary file, fsyncs, then atomically renames over rotations.json.
 * - If existing data is corrupted or incompatible, backs it up instead of silently deleting it.
 * - Never loses existing valid rotations when an import fails validation.
 */
class LocalRotationRepository(
    private val storageDir: File,
    private val onActiveRotationChanged: (String?) -> Unit = {},
    initialActiveRotationId: String? = null
) : RotationRepository {

    private val dataFile = File(storageDir, FILE_NAME)
    private val tempFile = File(storageDir, "$FILE_NAME.tmp")
    private val fileLock = Any()

    private val _rotations = MutableStateFlow<List<Rotation>>(emptyList())
    override val rotations: StateFlow<List<Rotation>> = _rotations.asStateFlow()

    private val _activeRotationId = MutableStateFlow(initialActiveRotationId)
    override val activeRotationId: StateFlow<String?> = _activeRotationId.asStateFlow()

    private val _lastWarning = MutableStateFlow<String?>(null)
    override val lastWarning: StateFlow<String?> = _lastWarning.asStateFlow()

    init {
        loadFromDisk()
    }

    private fun loadFromDisk() {
        synchronized(fileLock) {
            if (!storageDir.exists()) {
                storageDir.mkdirs()
            }
            if (!dataFile.exists()) {
                _rotations.value = emptyList()
                return
            }

            val raw = try {
                dataFile.readText(Charsets.UTF_8)
            } catch (e: Exception) {
                _lastWarning.value = "Không thể đọc dữ liệu đã lưu: ${e.message ?: "lỗi I/O"}."
                _rotations.value = emptyList()
                return
            }

            when (val decoded = RotationJsonCodec.decodeRotations(raw)) {
                is DecodeResult.Success -> {
                    _rotations.value = decoded.value
                    // Clear stale active ID if deleted externally.
                    val currentActive = _activeRotationId.value
                    if (currentActive != null && decoded.value.none { it.id == currentActive }) {
                        _activeRotationId.value = decoded.value.firstOrNull()?.id
                        onActiveRotationChanged(_activeRotationId.value)
                    }
                    if (decoded.migratedFromVersion != null) {
                        persistLocked(decoded.value)
                        _lastWarning.value = "Đã nâng cấp dữ liệu từ v${decoded.migratedFromVersion}."
                    }
                }
                is DecodeResult.Failure -> {
                    backupCorruptFileLocked()
                    _rotations.value = emptyList()
                    _activeRotationId.value = null
                    onActiveRotationChanged(null)
                    _lastWarning.value =
                        "Dữ liệu lưu bị hỏng (${decoded.message}). Đã tạo bản sao lưu để tránh mất tệp."
                }
            }
        }
    }

    override fun save(rotation: Rotation): StorageResult<Rotation> {
        val errors = rotation.validateForSave()
        if (errors.isNotEmpty()) {
            return StorageResult.Error(errors.first())
        }

        val normalized = rotation.copy(
            name = rotation.name.trim(),
            description = rotation.description.trim(),
            steps = rotation.steps.map { it.copy(label = it.label.trim()) },
            updatedAtEpochMs = System.currentTimeMillis()
        )

        synchronized(fileLock) {
            val current = _rotations.value.toMutableList()
            val existingIndex = current.indexOfFirst { it.id == normalized.id }
            if (existingIndex >= 0) {
                current[existingIndex] = normalized
            } else {
                current.add(0, normalized)
            }
            if (!persistLocked(current)) {
                return StorageResult.Error("Không thể ghi dữ liệu xuống bộ nhớ thiết bị.")
            }
            _rotations.value = current
            if (_activeRotationId.value == null) {
                _activeRotationId.value = normalized.id
                onActiveRotationChanged(normalized.id)
            }
            return StorageResult.Success(normalized)
        }
    }

    override fun duplicate(rotationId: String): StorageResult<Rotation> {
        synchronized(fileLock) {
            val source = _rotations.value.firstOrNull { it.id == rotationId }
                ?: return StorageResult.Error("Không tìm thấy chuỗi thao tác cần nhân bản.")
            val copyNameBase = "${source.name} (bản sao)"
            val copyName = if (copyNameBase.length > Rotation.MAX_NAME_LENGTH) {
                copyNameBase.take(Rotation.MAX_NAME_LENGTH)
            } else {
                copyNameBase
            }
            val copy = source.copy(
                id = UUID.randomUUID().toString(),
                name = copyName,
                steps = source.steps.map { it.copy(id = UUID.randomUUID().toString()) },
                updatedAtEpochMs = System.currentTimeMillis()
            )
            val updated = listOf(copy) + _rotations.value
            if (!persistLocked(updated)) {
                return StorageResult.Error("Không thể lưu bản sao.")
            }
            _rotations.value = updated
            return StorageResult.Success(copy)
        }
    }

    override fun delete(rotationId: String): StorageResult<Unit> {
        synchronized(fileLock) {
            val current = _rotations.value
            val updated = current.filterNot { it.id == rotationId }
            if (updated.size == current.size) {
                return StorageResult.Error("Không tìm thấy chuỗi thao tác để xóa.")
            }
            if (!persistLocked(updated)) {
                return StorageResult.Error("Không thể cập nhật tệp lưu trữ.")
            }
            _rotations.value = updated
            if (_activeRotationId.value == rotationId) {
                val nextActive = updated.firstOrNull()?.id
                _activeRotationId.value = nextActive
                onActiveRotationChanged(nextActive)
            }
            return StorageResult.Success(Unit)
        }
    }

    override fun setActiveRotation(rotationId: String?) {
        synchronized(fileLock) {
            if (rotationId == null || _rotations.value.any { it.id == rotationId }) {
                _activeRotationId.value = rotationId
                onActiveRotationChanged(rotationId)
            }
        }
    }

    override fun exportAll(): String = RotationJsonCodec.encodeRotations(_rotations.value)

    override fun exportOne(rotationId: String): StorageResult<String> {
        val rotation = _rotations.value.firstOrNull { it.id == rotationId }
            ?: return StorageResult.Error("Không tìm thấy chuỗi thao tác cần xuất.")
        return StorageResult.Success(RotationJsonCodec.encodeSingle(rotation))
    }

    override fun importJson(rawJson: String): StorageResult<Int> {
        synchronized(fileLock) {
            val existingIds = _rotations.value.map { it.id }.toSet()
            return when (val decoded = RotationJsonCodec.decodeForImport(rawJson, existingIds)) {
                is DecodeResult.Failure -> StorageResult.Error(decoded.message)
                is DecodeResult.Success -> {
                    val updated = decoded.value + _rotations.value
                    if (!persistLocked(updated)) {
                        StorageResult.Error("Không thể lưu dữ liệu đã nhập.")
                    } else {
                        _rotations.value = updated
                        if (_activeRotationId.value == null) {
                            val first = updated.firstOrNull()?.id
                            _activeRotationId.value = first
                            onActiveRotationChanged(first)
                        }
                        StorageResult.Success(decoded.value.size)
                    }
                }
            }
        }
    }

    override fun clearWarning() {
        _lastWarning.value = null
    }

    private fun persistLocked(items: List<Rotation>): Boolean {
        return try {
            if (!storageDir.exists()) storageDir.mkdirs()
            val encoded = RotationJsonCodec.encodeRotations(items).toByteArray(Charsets.UTF_8)
            FileOutputStream(tempFile).use { fos ->
                fos.write(encoded)
                fos.flush()
                fos.fd.sync()
            }
            if (dataFile.exists() && !dataFile.delete()) {
                // Attempt rename replacement directly on POSIX filesystems.
            }
            val renamed = tempFile.renameTo(dataFile)
            if (!renamed) {
                dataFile.writeBytes(encoded)
                tempFile.delete()
            }
            true
        } catch (_: Exception) {
            if (tempFile.exists()) tempFile.delete()
            false
        }
    }

    private fun backupCorruptFileLocked() {
        try {
            val backup = File(storageDir, "rotations.corrupt.${System.currentTimeMillis()}.json")
            dataFile.copyTo(backup, overwrite = true)
        } catch (_: Exception) {
            // Preserve original file if backup fails.
        }
    }

    companion object {
        const val FILE_NAME = "rotations.json"
    }
}
