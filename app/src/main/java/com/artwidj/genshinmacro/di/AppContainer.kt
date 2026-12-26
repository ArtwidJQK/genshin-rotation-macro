package com.artwidj.genshinmacro.di

import android.content.Context
import com.artwidj.genshinmacro.accessibility.AccessibilityGestureDispatcher
import com.artwidj.genshinmacro.data.LocalCalibrationRepository
import com.artwidj.genshinmacro.data.LocalRotationRepository
import com.artwidj.genshinmacro.domain.engine.DefaultExecutionCoordinator
import com.artwidj.genshinmacro.domain.engine.ExecutionCoordinator
import com.artwidj.genshinmacro.domain.storage.RotationRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Lightweight manual dependency container.
 * Keeps Android wiring in one place without annotation-processing/DI framework overhead.
 */
object AppContainer {
    private const val PREFS_NAME = "grm_prefs"
    private const val KEY_ACTIVE_ROTATION_ID = "active_rotation_id"
    private const val KEY_INCLUDE_SYSTEM_INSETS = "include_system_insets"

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var initialized: Boolean = false

    private var appPrefs: android.content.SharedPreferences? = null

    val gestureDispatcher: AccessibilityGestureDispatcher = AccessibilityGestureDispatcher()

    lateinit var rotationRepository: RotationRepository
        private set

    lateinit var calibrationRepository: LocalCalibrationRepository
        private set

    private val _includeSystemInsets = kotlinx.coroutines.flow.MutableStateFlow(false)
    val includeSystemInsets: kotlinx.coroutines.flow.StateFlow<Boolean> = _includeSystemInsets

    val executionCoordinator: ExecutionCoordinator = DefaultExecutionCoordinator(
        gestureDispatcher = gestureDispatcher,
        dispatcher = Dispatchers.Main.immediate,
        permitted = { com.artwidj.genshinmacro.OverlayService.allowed(it) }
    )

    fun setIncludeSystemInsets(include: Boolean) {
        _includeSystemInsets.value = include
        appPrefs?.edit()?.putBoolean(KEY_INCLUDE_SYSTEM_INSETS, include)?.apply()
    }

    fun ensureInitialized(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val appContext = context.applicationContext
            val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            appPrefs = prefs
            val savedActiveId = prefs.getString(KEY_ACTIVE_ROTATION_ID, null)
            _includeSystemInsets.value = prefs.getBoolean(KEY_INCLUDE_SYSTEM_INSETS, false)

            rotationRepository = LocalRotationRepository(
                storageDir = appContext.filesDir,
                initialActiveRotationId = savedActiveId,
                onActiveRotationChanged = { id ->
                    prefs.edit().apply {
                        if (id == null) remove(KEY_ACTIVE_ROTATION_ID)
                        else putString(KEY_ACTIVE_ROTATION_ID, id)
                    }.apply()
                }
            )
            calibrationRepository = LocalCalibrationRepository(
                storageDir = appContext.filesDir
            )

            // Propagate unexpected AccessibilityService disconnect straight to the engine.
            gestureDispatcher.addDisconnectListener {
                appScope.launch {
                    executionCoordinator.onServiceDisconnected(
                        "Dịch vụ Trợ năng đã ngắt kết nối. Chuỗi thao tác đã dừng an toàn."
                    )
                }
            }

            initialized = true
        }
    }
}
