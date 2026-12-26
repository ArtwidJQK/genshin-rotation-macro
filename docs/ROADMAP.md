# Roadmap

P0–P7 below are historical. The v0.4 section tracks current work.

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


## v0.4 · implementation and acceptance

- [x] A · schema, migration, backups and regression coverage
- [x] B · hybrid workspace, group and action editing, draft history
- [x] C · explicit overlay activation, free and assigned paths, numeric editing
- [x] D · coordinated gesture batches, loops, pause, skip, stop and failure handling
- [x] E · adaptive appearance, compact controller, navigation and editing motion
- [ ] F · personalization and automated checks implemented. Physical acceptance pending.

See [contract](PRODUCT_UX_SPEC_v0.4.md), [current evidence](../for-agent/CURRENT_STATUS.md) and [acceptance plan](TEST_PLAN.md).

## v0.4.1 — quick setup usability
- [x] Direct placement/new rotation from controller, append a runnable step per tap, selectable timing defaults, manual touch mode retaining draft, explicit edit mode for overlaps.
- [x] CI Build #49 PASS (42/42 tests, APK generated).
- [ ] vivo X200s quick setup acceptance; preserve all v0.4 feature and safety regression tests.
