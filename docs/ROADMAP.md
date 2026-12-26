# Roadmap

## P0 — Bootstrap (**COMPLETE — USER CONFIRMED**)
- [x] Android project skeleton
- [x] Compose placeholder home screen
- [x] GitHub Actions debug build workflow
- [x] Successful cloud build and downloadable APK artifact
- [x] User installs and opens APK on vivo X200s

## P1 — App shell and floating overlay (**COMPLETE — USER CONFIRMED**)
- [x] Vietnamese dark Liquid Glass-inspired dashboard and compact status/permission cards
- [x] Contextual show/stop control and overlay permission Settings handoff
- [x] Foreground service hosting a `TYPE_APPLICATION_OVERLAY` window
- [x] Draggable expanded panel and 104×48dp GRM capsule
- [x] Minimize, restore, Close and notification Stop actions
- [x] Non-focusable/non-touch-modal window behavior for touch pass-through
- [x] Translucent glass gradient and fine border without window-level blur
- [x] User-reported device acceptance PASS on vivo X200s (interaction, blur removal, permission revocation/recovery, portrait/landscape)

## Build and test workflow (**COMPLETE**)
- [x] Push-triggered Gradle validation (`testDebugUnitTest assembleDebug`) for Android source/build/workflow changes; docs-only pushes excluded
- [x] Manual `workflow_dispatch` uploads a uniquely named APK artifact with 30-day retention
- [x] Optional `release_unsigned` manual input for P7 packaging checks
- [x] Build #45 (push) and Build #46 (manual APK) verified SUCCESS on commit `5fb691e`
- [ ] Phase B: configure signed GitHub Releases only after device acceptance and user approval

## P2 — Gesture test harness (**BUILD VERIFIED — device test pending**)
- [x] Dedicated controlled in-app test screen (`GestureTestScreen`)
- [x] Minimal `GestureAccessibilityService` (`canPerformGestures=true`, `canRetrieveWindowContent=false`, zero event subscriptions)
- [x] TAP and HOLD dispatch via `AccessibilityGestureDispatcher`
- [x] Result callbacks, timeout guard, cancellation and failure reporting
- [x] Consent/privacy disclosure before Settings handoff
- [ ] Device acceptance on vivo X200s against controlled target screen

## P3 — Hybrid execution engine (**UNIT TESTED 10/10 & BUILD VERIFIED — device test pending**)
- [x] Explicit state machine (`IDLE`, `PREPARING`, `RUNNING`, `PAUSED`, `STOPPING`, `STOPPED`, `COMPLETED`, `ERROR`)
- [x] Pause / Resume / Skip / Stop semantics & overlay control buttons
- [x] Single-loop `Mutex` + `activeRunId` & double-skip guard
- [x] Disconnect-to-ERROR without auto-resume
- [x] Unit tests for transitions, cancellation, race conditions, and disconnect (10/10 PASSED)
- [ ] Device acceptance on vivo X200s

## P4 — Rotation editor and local storage (**UNIT TESTED 5/5 & BUILD VERIFIED — device test pending**)
- [x] Create / edit / duplicate / delete rotations
- [x] Add / edit / reorder / remove ordered steps (TAP/HOLD, hold duration, delay)
- [x] Input and bounds validation
- [x] Atomic JSON local persistence (`v1` schema) with corruption backup
- [x] JSON import/export with validation and ID-collision remapping
- [x] Unit tests for round-trip, validation, CRUD, corruption recovery, import safety (5/5 PASSED)
- [ ] Device acceptance on vivo X200s (including persistence across force-close/restart)

## P5 — Coordinate calibration (**UNIT TESTED 3/3 & BUILD VERIFIED — device test pending**)
- [x] Normalized coordinate storage `[0..1]`
- [x] Viewport dimensions, orientation profiles, and optional system/cutout insets
- [x] Mismatch detection & execution blocking
- [x] Visual preview & tap-to-pick calibration pad
- [x] Unit tests for normalization, bounds, and validator (3/3 PASSED)
- [ ] Device acceptance on vivo X200s (portrait + landscape profile check)

## P6 — vivo X200s device hardening (**SOURCE IMPLEMENTED — device test pending**)
- [x] `onConfigurationChanged` overlay clamping
- [x] `onDestroy` independent-scope execution stop (no headless execution)
- [x] Notification emergency stop action (`Dừng chuỗi`)
- [x] In-app OriginOS guidance & safety summary (`HardeningInfoScreen`)
- [ ] Full vivo X200s device matrix (battery optimization, screen off/on, long run, low memory, emergency stop)

## P7 — Release readiness (**BUILD VERIFIED — user release approval pending**)
- [x] `versionCode = 2`, `versionName = "0.2.0"`, `BuildConfig` enabled
- [x] Manifest permission audit (zero `INTERNET`, zero storage permissions, `allowBackup="false"`)
- [x] Baseline `proguard-rules.pro` and env-var signing config (no committed secrets)
- [x] Mobile-friendly installation & release guide ([RELEASE_GUIDE.md](RELEASE_GUIDE.md))
- [ ] Optional signed release build (requires user-provided keystore secrets)
- [ ] Final user acceptance & explicit approval before any public GitHub Release

Game testing, if ever considered, remains subject to third-party game terms and account risk.


## v0.4 — Elegant Rotation Builder redesign (V0.4-A build verified; device acceptance pending)

- [x] V0.4-A: v2 domain model, loop settings, sequential/parallel action groups, lossless v1 migration and unit tests (implemented; Build #47 PASS, 26/26 unit tests; device acceptance pending)
- [ ] V0.4-B: Hybrid Rotation/Step/Action Builder with exact editing, reorder, duplicate, delete, Undo/Redo and draft/commit
- [ ] V0.4-C: Real-screen calibration overlay, numbered markers, free/step placement, reassignment, drag and exact X/Y editing
- [ ] V0.4-D: Coordinated multi-stroke gesture compiler, joystick path, fixed/infinite loops and inter-loop delay
- [ ] V0.4-E: Elegant Liquid Glass design system, restrained palette, consistent motion, adaptive layouts, compact overlay and curated personalization
- [ ] V0.4-F: Unit/CI regression and physical vivo X200s acceptance

Authoritative product contract: [PRODUCT_UX_SPEC_v0.4.md](PRODUCT_UX_SPEC_v0.4.md). Existing v1 rotations must migrate losslessly. Do not reintroduce window-level blur-behind. The full-screen calibration overlay may capture touches only while the user explicitly enters Calibration; no screen-content inspection is permitted.

