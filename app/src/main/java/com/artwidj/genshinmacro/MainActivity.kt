package com.artwidj.genshinmacro

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.artwidj.genshinmacro.accessibility.GestureAccessibilityService
import com.artwidj.genshinmacro.data.ViewportHelper
import com.artwidj.genshinmacro.di.AppContainer
import com.artwidj.genshinmacro.domain.model.NormalizedPoint
import com.artwidj.genshinmacro.domain.model.Rotation
import com.artwidj.genshinmacro.ui.calibration.CalibrationScreen
import com.artwidj.genshinmacro.ui.dashboard.DashboardScreen
import com.artwidj.genshinmacro.ui.editor.RotationEditorScreen
import com.artwidj.genshinmacro.ui.editor.RotationListScreen
import com.artwidj.genshinmacro.ui.gesturetest.GestureTestScreen
import com.artwidj.genshinmacro.ui.settings.HardeningInfoScreen
import com.artwidj.genshinmacro.ui.theme.AppPalette
import com.artwidj.genshinmacro.ui.theme.GenshinMacroTheme

private sealed interface AppRoute {
    data object Dashboard : AppRoute
    data object GestureTest : AppRoute
    data object RotationList : AppRoute
    data class RotationEditor(val rotation: Rotation?) : AppRoute
    data class Calibration(val returnToEditor: Boolean = false) : AppRoute
    data object HardeningInfo : AppRoute
}

class MainActivity : ComponentActivity() {
    private var overlayPermissionGranted by mutableStateOf(false)
    private var overlayRunning by mutableStateOf(false)
    private var accessibilityEnabledInSettings by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppContainer.ensureInitialized(applicationContext)
        refreshPlatformStates()

        setContent {
            val connectionState by AppContainer.gestureDispatcher.connectionState.collectAsState()
            val rotations by AppContainer.rotationRepository.rotations.collectAsState()
            val activeRotationId by AppContainer.rotationRepository.activeRotationId.collectAsState()
            val storageWarning by AppContainer.rotationRepository.lastWarning.collectAsState()
            val executionState by AppContainer.executionCoordinator.state.collectAsState()
            val profiles by AppContainer.calibrationRepository.profiles.collectAsState()
            val includeSystemInsets by AppContainer.includeSystemInsets.collectAsState()

            var route by remember { mutableStateOf<AppRoute>(AppRoute.Dashboard) }
            var editingTarget by remember { mutableStateOf<Rotation?>(null) }
            var pickedPoint by remember { mutableStateOf<NormalizedPoint?>(null) }

            val activeRotation = rotations.firstOrNull { it.id == activeRotationId }
            val currentViewport = ViewportHelper.currentViewport(
                this,
                includeSystemInsets = includeSystemInsets
            )

            BackHandler(enabled = route !is AppRoute.Dashboard) {
                route = when (val r = route) {
                    is AppRoute.RotationEditor -> AppRoute.RotationList
                    is AppRoute.Calibration ->
                        if (r.returnToEditor) AppRoute.RotationEditor(editingTarget) else AppRoute.Dashboard
                    else -> AppRoute.Dashboard
                }
            }

            GenshinMacroTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = AppPalette.Background) {
                    when (val current = route) {
                        is AppRoute.Dashboard -> DashboardScreen(
                            overlayPermissionGranted = overlayPermissionGranted,
                            overlayRunning = overlayRunning,
                            accessibilityConnected = connectionState.connected,
                            accessibilityEnabledInSettings = accessibilityEnabledInSettings,
                            activeRotation = activeRotation,
                            rotationCount = rotations.size,
                            executionState = executionState,
                            versionLabel = "v${BuildConfig.VERSION_NAME}",
                            onPermissionClick = { openOverlaySettings() },
                            onToggleOverlay = { toggleOverlay() },
                            onOpenGestureTest = { route = AppRoute.GestureTest },
                            onOpenRotations = { route = AppRoute.RotationList },
                            onOpenCalibration = { route = AppRoute.Calibration(returnToEditor = false) },
                            onOpenHardeningInfo = { route = AppRoute.HardeningInfo }
                        )

                        is AppRoute.GestureTest -> GestureTestScreen(
                            connectionState = connectionState,
                            enabledInSettings = accessibilityEnabledInSettings,
                            gestureDispatcher = AppContainer.gestureDispatcher,
                            onOpenAccessibilitySettings = { openAccessibilitySettings() },
                            onBack = { route = AppRoute.Dashboard }
                        )

                        is AppRoute.RotationList -> RotationListScreen(
                            rotations = rotations,
                            activeRotationId = activeRotationId,
                            storageWarning = storageWarning,
                            onClearWarning = { AppContainer.rotationRepository.clearWarning() },
                            onCreateNew = {
                                editingTarget = null
                                pickedPoint = null
                                route = AppRoute.RotationEditor(null)
                            },
                            onEdit = { target ->
                                editingTarget = target
                                pickedPoint = null
                                route = AppRoute.RotationEditor(target)
                            },
                            onDuplicate = { AppContainer.rotationRepository.duplicate(it) },
                            onDelete = { AppContainer.rotationRepository.delete(it) },
                            onSelectActive = { AppContainer.rotationRepository.setActiveRotation(it) },
                            onExportAll = { AppContainer.rotationRepository.exportAll() },
                            onExportOne = { AppContainer.rotationRepository.exportOne(it) },
                            onImportJson = { AppContainer.rotationRepository.importJson(it) },
                            onBack = { route = AppRoute.Dashboard }
                        )

                        is AppRoute.RotationEditor -> RotationEditorScreen(
                            initialRotation = current.rotation,
                            pickedPoint = pickedPoint,
                            onClearPickedPoint = { pickedPoint = null },
                            onOpenCalibrationPicker = { draft ->
                                editingTarget = draft
                                route = AppRoute.Calibration(returnToEditor = true)
                            },
                            onSave = { AppContainer.rotationRepository.save(it) },
                            onBack = { route = AppRoute.RotationList }
                        )

                        is AppRoute.Calibration -> CalibrationScreen(
                            currentViewport = currentViewport,
                            includeSystemInsets = includeSystemInsets,
                            onIncludeInsetsChange = { AppContainer.setIncludeSystemInsets(it) },
                            profiles = profiles,
                            activeRotation = activeRotation,
                            onSaveProfile = { AppContainer.calibrationRepository.saveProfile(it) },
                            onClearProfile = { AppContainer.calibrationRepository.clearProfile(it) },
                            onPickPointForEditor = { pt ->
                                pickedPoint = pt
                                route = AppRoute.RotationEditor(editingTarget)
                            },
                            onBack = {
                                route = if (current.returnToEditor) {
                                    AppRoute.RotationEditor(editingTarget)
                                } else {
                                    AppRoute.Dashboard
                                }
                            }
                        )

                        is AppRoute.HardeningInfo -> HardeningInfoScreen(
                            onBack = { route = AppRoute.Dashboard }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPlatformStates()
    }

    private fun refreshPlatformStates() {
        overlayPermissionGranted = Settings.canDrawOverlays(this)
        overlayRunning = OverlayService.isRunning
        accessibilityEnabledInSettings = GestureAccessibilityService.isEnabledInSettings(this)
    }

    private fun openOverlaySettings() {
        startActivity(
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
        )
    }

    private fun openAccessibilitySettings() {
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun toggleOverlay() {
        if (overlayRunning || OverlayService.isRunning) {
            stopService(Intent(this, OverlayService::class.java))
            overlayRunning = false
            return
        }

        if (!Settings.canDrawOverlays(this)) {
            overlayPermissionGranted = false
            openOverlaySettings()
            return
        }

        try {
            startForegroundService(Intent(this, OverlayService::class.java))
            overlayRunning = true
        } catch (_: Exception) {
            overlayRunning = OverlayService.isRunning
        }
    }
}
