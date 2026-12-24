package com.artwidj.genshinmacro.data

import com.artwidj.genshinmacro.domain.model.CalibrationProfile
import com.artwidj.genshinmacro.domain.model.ScreenOrientation
import com.artwidj.genshinmacro.domain.model.ViewportInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/**
 * Persists per-orientation calibration profiles (viewport dimensions + insets) locally.
 */
class LocalCalibrationRepository(
    private val storageDir: File
) {
    private val dataFile = File(storageDir, FILE_NAME)
    private val tempFile = File(storageDir, "$FILE_NAME.tmp")
    private val lock = Any()

    private val _profiles = MutableStateFlow<Map<ScreenOrientation, CalibrationProfile>>(emptyMap())
    val profiles: StateFlow<Map<ScreenOrientation, CalibrationProfile>> = _profiles.asStateFlow()

    init {
        loadFromDisk()
    }

    fun getProfile(orientation: ScreenOrientation): CalibrationProfile? =
        _profiles.value[orientation]

    fun saveProfile(profile: CalibrationProfile): Boolean {
        if (!profile.viewport.isValid()) return false
        synchronized(lock) {
            val updated = _profiles.value.toMutableMap().apply {
                put(profile.orientation, profile)
            }
            if (!persistLocked(updated)) return false
            _profiles.value = updated
            return true
        }
    }

    fun clearProfile(orientation: ScreenOrientation): Boolean {
        synchronized(lock) {
            val updated = _profiles.value.toMutableMap().apply {
                remove(orientation)
            }
            if (!persistLocked(updated)) return false
            _profiles.value = updated
            return true
        }
    }

    private fun loadFromDisk() {
        synchronized(lock) {
            if (!storageDir.exists()) storageDir.mkdirs()
            if (!dataFile.exists()) return
            try {
                val root = JSONObject(dataFile.readText(Charsets.UTF_8))
                val map = mutableMapOf<ScreenOrientation, CalibrationProfile>()
                ScreenOrientation.entries.forEach { orientation ->
                    val obj = root.optJSONObject(orientation.name) ?: return@forEach
                    val viewport = ViewportInfo(
                        widthPx = obj.optInt("widthPx", 0),
                        heightPx = obj.optInt("heightPx", 0),
                        orientation = orientation,
                        insetLeftPx = obj.optInt("insetLeftPx", 0),
                        insetTopPx = obj.optInt("insetTopPx", 0),
                        insetRightPx = obj.optInt("insetRightPx", 0),
                        insetBottomPx = obj.optInt("insetBottomPx", 0)
                    )
                    if (viewport.isValid()) {
                        map[orientation] = CalibrationProfile(
                            orientation = orientation,
                            viewport = viewport,
                            updatedAtEpochMs = obj.optLong("updatedAtEpochMs", 0L)
                        )
                    }
                }
                _profiles.value = map
            } catch (_: Exception) {
                _profiles.value = emptyMap()
            }
        }
    }

    private fun persistLocked(map: Map<ScreenOrientation, CalibrationProfile>): Boolean {
        return try {
            if (!storageDir.exists()) storageDir.mkdirs()
            val root = JSONObject()
            map.forEach { (orientation, profile) ->
                root.put(orientation.name, JSONObject().apply {
                    put("widthPx", profile.viewport.widthPx)
                    put("heightPx", profile.viewport.heightPx)
                    put("insetLeftPx", profile.viewport.insetLeftPx)
                    put("insetTopPx", profile.viewport.insetTopPx)
                    put("insetRightPx", profile.viewport.insetRightPx)
                    put("insetBottomPx", profile.viewport.insetBottomPx)
                    put("updatedAtEpochMs", profile.updatedAtEpochMs)
                })
            }
            val bytes = root.toString(2).toByteArray(Charsets.UTF_8)
            FileOutputStream(tempFile).use { fos ->
                fos.write(bytes)
                fos.flush()
                fos.fd.sync()
            }
            if (dataFile.exists()) dataFile.delete()
            if (!tempFile.renameTo(dataFile)) {
                dataFile.writeBytes(bytes)
                tempFile.delete()
            }
            true
        } catch (_: Exception) {
            if (tempFile.exists()) tempFile.delete()
            false
        }
    }

    companion object {
        const val FILE_NAME = "calibration_profiles.json"
    }
}
