# Technical Specification — v0.3

**Last updated:** 2026-12-24  
**App version:** `0.2.0` (`versionCode = 2`)

## Product

Local-first Android application for creating, calibrating, and executing user-authored on-screen TAP/HOLD touch sequences through Android accessibility gesture APIs in **hybrid mode**: automatic step progression with Start, Pause, Resume, Skip, and Stop controls.

## Non-goals & Hard Safety Boundaries

- No game memory/process access.
- No code injection, hooking, or modification of game files.
- No screen scraping, OCR, screenshot analysis, or accessibility window-content retrieval.
- No broad accessibility event subscriptions.
- No network permission or server-side storage of rotations.
- No claim of undetectability, publisher permission, or account safety.
- Never auto-resume execution after crash, process death, screen lock, service restart, or reboot.

## Architecture

Package root: `com.artwidj.genshinmacro`

- `di/AppContainer.kt` — lightweight manual dependency container (no Hilt/KSP overhead).
- `GenshinMacroApp.kt` — initializes `AppContainer` without starting any automation.
- `domain/model/`
  - `RotationModels.kt` — immutable `Rotation`, `RotationStep`, `ActionType` (`TAP`, `HOLD`), `ScreenOrientation`, `NormalizedPoint`, bounds validation.
  - `CalibrationModels.kt` — `ViewportInfo`, `CalibrationProfile`, `CalibrationValidator` (tolerance `2px` dimensions / `4px` insets).
- `domain/engine/`
  - `GestureDispatcher.kt` — pure-Kotlin contract for `TAP`/`HOLD`, `GestureResult`, `ServiceConnectionState`.
  - `ExecutionState.kt` — `ExecutionPhase`, `StepSubPhase`, `ExecutionError`, `ExecutionSnapshot`.
  - `ExecutionCoordinator.kt` — single-loop coroutine-safe state machine (`DefaultExecutionCoordinator`).
- `domain/storage/`
  - `RotationJsonCodec.kt` — versioned JSON schema (`v1`) using `org.json` with strict validation and ID-collision remapping on import.
  - `RotationRepository.kt` — repository contract and `StorageResult`.
- `data/`
  - `LocalRotationRepository.kt` — atomic temp-file + `fsync` + rename persistence (`filesDir/rotations.json`), corruption backup (`rotations.corrupt.<ts>.json`).
  - `LocalCalibrationRepository.kt` — per-orientation calibration profile persistence (`filesDir/calibration_profiles.json`).
  - `ViewportHelper.kt` — `WindowMetrics` (API 30+) / `DisplayMetrics` (API 26–29) viewport & inset reader.
- `accessibility/`
  - `GestureAccessibilityService.kt` — minimal `AccessibilityService` (`canPerformGestures="true"`, `canRetrieveWindowContent="false"`, zero event types, `onAccessibilityEvent` is a no-op).
  - `AccessibilityGestureDispatcher.kt` — thread-safe bridge with early-callback race guard, timeout guard (`durationMs + 2500ms`), and disconnect propagation.
- `OverlayService.kt` — P1 foreground overlay service (`specialUse`) hosting draggable panel + `104×48dp` GRM capsule + P3 Start/Pause/Resume/Skip/Stop controls + notification emergency stop.
- `ui/` — Compose screens sharing the P1 dark-first Liquid Glass visual theme (`ui/theme/Theme.kt`, `ui/components/GlassComponents.kt`):
  - `dashboard/DashboardScreen.kt`
  - `gesturetest/GestureTestScreen.kt` (P2 controlled test targets)
  - `editor/RotationListScreen.kt` & `RotationEditorScreen.kt` (P4)
  - `calibration/CalibrationScreen.kt` (P5)
  - `settings/HardeningInfoScreen.kt` (P6/P7)

## P1 Overlay Window Decision (Blur Regression Fix)

- **Do NOT reintroduce `FLAG_BLUR_BEHIND` or `setBlurBehindRadius`.** They caused broad background blur across the entire overlay window on OriginOS (vivo X200s).
- Keep the translucent navy gradient, 1dp specular border, elevation, `FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCH_MODAL | FLAG_LAYOUT_IN_SCREEN`, and `PixelFormat.TRANSLUCENT`.
- `onConfigurationChanged` re-clamps overlay coordinates within current screen bounds.
- `onDestroy` cancels active gestures and stops `ExecutionCoordinator` on an independent cleanup scope so execution never continues headless after the overlay disappears.

## Hybrid Execution State Machine (P3)

States: `IDLE`, `PREPARING`, `RUNNING`, `PAUSED`, `STOPPING`, `STOPPED`, `COMPLETED`, `ERROR`.

Transitions:
- `IDLE / STOPPED / COMPLETED / ERROR -> PREPARING -> RUNNING | ERROR`
- `RUNNING -> PAUSED -> RUNNING`
- `RUNNING / PAUSED -> SKIP (single step) -> RUNNING | PAUSED | COMPLETED`
- `PREPARING / RUNNING / PAUSED -> STOPPING -> STOPPED`
- `RUNNING -> COMPLETED`
- `PREPARING / RUNNING -> ERROR` (dispatch failure, calibration mismatch, out-of-bounds coordinate, or service disconnect)

Rules:
- Single execution loop enforced by `Mutex` + monotonic `activeRunId` + single `Job`.
- Pause during `DISPATCHING_GESTURE`: invalidates current run, calls `cancelActive()`, and **Resume retries the interrupted step**.
- Pause during `WAITING_DELAY`: cancels remaining delay and **Resume advances cleanly to the next step** (or completes if final step).
- Skip advances strictly one step and ignores rapid double-skip for the same step generation.
- `STOP` cancels pending delays and gestures and joins the active loop before settling to `STOPPED`.
- Service disconnection immediately transitions active execution to `ERROR (SERVICE_DISCONNECTED)` without auto-resume on reconnection.

## Coordinate Normalization & Calibration (P5)

- `usableWidthPx = widthPx - insetLeftPx - insetRightPx`
- `usableHeightPx = heightPx - insetTopPx - insetBottomPx`
- `xNormalized = (rawX - insetLeftPx) / usableWidthPx`
- `yNormalized = (rawY - insetTopPx) / usableHeightPx`
- Out-of-bounds coordinates return `null` and block execution.
- User controls `includeSystemInsets` (persisted in `SharedPreferences` so `CalibrationScreen` and `OverlayService` always compute matching viewports).
- Any missing profile, orientation mismatch, dimension drift `> 2px`, or inset drift `> 4px` blocks execution from the overlay.

## Permissions Inventory

| Permission | Reason |
|---|---|
| `SYSTEM_ALERT_WINDOW` | User-requested draggable floating control overlay |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Keep user-requested overlay panel alive across apps (API 34+) |
| `BIND_ACCESSIBILITY_SERVICE` | System-only binding for gesture-only `GestureAccessibilityService` (`canPerformGestures=true`) |

Zero `INTERNET`, storage, camera, microphone, or location permissions are declared. `android:allowBackup="false"`.

## Known Platform Limitations

1. Android's `AccessibilityService.dispatchGesture` provides no safe per-gesture abort handle once submitted without risking injecting a cancelling synthetic touch. `cancelActive()` immediately detaches callbacks and blocks all subsequent steps without emitting fake touches.
2. Gesture delivery completion only confirms Android dispatched the stroke; it does not guarantee a third-party app interprets it as expected.
3. On OriginOS (vivo X200s), aggressive background restrictions or accessibility service unbinding may require toggling the service off/on in Android Settings or relaxing battery optimization.
4. `FOREGROUND_SERVICE_SPECIAL_USE` requires separate Google Play policy review if ever distributed via Play Store.


## v0.4 product and UX direction

The user-approved product contract is [PRODUCT_UX_SPEC_v0.4.md](PRODUCT_UX_SPEC_v0.4.md). It defines the Hybrid Rotation/Step/Action Builder, real-screen calibration overlay, stable numbered markers, sequential/parallel action groups, joystick path, fixed/infinite loops, compact floating controller, and Elegant Liquid Glass visual/motion system.

The current v1 data model is single-action-per-step and must be migrated losslessly to a versioned v2 schema. The current calibration pad is simulated and must be replaced as the primary picker by an explicit full-screen touch-capture overlay. Calibration must not inspect the target app's content. Parallel actions must be represented as coordinated multi-stroke gesture groups where supported; separate dispatch calls must not be presented as simultaneous.

Implementation is planned in reviewable phases V0.4-A through V0.4-F. Product scope is approved, but implementation and device acceptance are not yet verified. Preserve the minimal gesture-only AccessibilityService boundary and never reintroduce window-level blur-behind.

### Schema v2 (V0.4-A)

`Rotation(loop) -> RotationStep -> ActionGroup(mode) -> RotationAction`. `delayAfterMs` is per action and must be 0 in parallel groups. Limits: 20 groups per step, 20 actions per group, 10 per parallel group. v1 IDs migrate as `<stepId>-g` / `<stepId>-a`. A migrated TAP preserves its dormant `holdDurationMs` for lossless round-trip and future editing; it has no effect on TAP execution. The runner only executes single TAP/HOLD steps without looping until V0.4-D.
