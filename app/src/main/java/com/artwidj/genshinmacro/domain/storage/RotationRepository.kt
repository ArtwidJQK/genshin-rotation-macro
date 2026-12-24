package com.artwidj.genshinmacro.domain.storage

import com.artwidj.genshinmacro.domain.model.Rotation
import kotlinx.coroutines.flow.StateFlow

sealed interface StorageResult<out T> {
    data class Success<T>(val value: T) : StorageResult<T>
    data class Error(val message: String) : StorageResult<Nothing>
}

interface RotationRepository {
    val rotations: StateFlow<List<Rotation>>
    val activeRotationId: StateFlow<String?>
    val lastWarning: StateFlow<String?>

    fun save(rotation: Rotation): StorageResult<Rotation>
    fun duplicate(rotationId: String): StorageResult<Rotation>
    fun delete(rotationId: String): StorageResult<Unit>
    fun setActiveRotation(rotationId: String?)
    fun exportAll(): String
    fun exportOne(rotationId: String): StorageResult<String>
    fun importJson(rawJson: String): StorageResult<Int>
    fun clearWarning()
}
