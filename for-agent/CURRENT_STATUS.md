# Current Project Status

**Last updated:** 2026-12-24  
**Repository:** https://github.com/ArtwidJQK/genshin-rotation-macro  
**App version:** `0.2.0` (`versionCode = 2`)  
**Current phase:** P0 & P1 COMPLETE (USER CONFIRMED); P2–P7 SOURCE IMPLEMENTED / UNIT TESTED / BUILD VERIFIED — **awaiting vivo X200s device testing**

## Milestone status summary

| Phase | Focus | Verification Level | Notes |
|---|---|---|---|
| P0 | Bootstrap | **USER CONFIRMED** | Cloud build, APK install, and launch verified on vivo X200s |
| P1 | App Shell & Floating Overlay | **USER CONFIRMED** | All interaction, blur-removal, permission lifecycle, and portrait/landscape checks passed on vivo X200s |
| P2 | Gesture Test Harness | **BUILD VERIFIED** (device: **NOT VERIFIED**) | Minimal `GestureAccessibilityService` (`canPerformGestures="true"` only), `AccessibilityGestureDispatcher`, and controlled `GestureTestScreen` implemented |
| P3 | Hybrid Execution Engine | **UNIT TESTED (10/10)** / **BUILD VERIFIED** (device: **NOT VERIFIED**) | Full state machine (`IDLE`..`ERROR`), single-loop `Mutex` + `activeRunId`, Pause/Resume/Skip/Stop, disconnect safety, overlay controls wired |
| P4 | Rotation Editor & Local Storage | **UNIT TESTED (5/5)** / **BUILD VERIFIED** (device: **NOT VERIFIED**) | CRUD, duplicate, reorder, TAP/HOLD config, validation, versioned JSON v1 codec, atomic disk writes, corruption backup, clipboard JSON import/export |
| P5 | Coordinate Calibration | **UNIT TESTED (3/3)** / **BUILD VERIFIED** (device: **NOT VERIFIED**) | Normalized coords, viewport/inset profiles, mismatch blocking, visual tap picker & step preview, persisted `includeSystemInsets` preference |
| P6 | vivo X200s Device Hardening | **SOURCE IMPLEMENTED** (device: **NOT VERIFIED**) | Overlay `onConfigurationChanged` re-clamping, `onDestroy` engine stop, notification emergency stop, in-app OriginOS checklist (`HardeningInfoScreen`) |
| P7 | Release Readiness | **BUILD VERIFIED** (signing/release: **PENDING USER APPROVAL**) | `versionCode = 2`, `versionName = "0.2.0"`, `BuildConfig`, `proguard-rules.pro`, env-var signing config, optional `release_unsigned` CI input, `docs/RELEASE_GUIDE.md` |

## Latest CI & APK artifact evidence

Commit: `5fb691ec01adb30b18bf9f16d30ca5a811bc158f`

- **Build #45** (`push`, run ID `51621111527`): **SUCCESS** — `gradle testDebugUnitTest assembleDebug` (1m21s)
  - URL: https://github.com/ArtwidJQK/genshin-rotation-macro/actions/runs/51621111527
- **Build #46** (`workflow_dispatch`, `build_target=debug`, run ID `51621156929`): **SUCCESS** (1m20s)
  - URL: https://github.com/ArtwidJQK/genshin-rotation-macro/actions/runs/51621156929
  - Unit tests: **18/18 PASSED** (`CalibrationModelsTest` 3/3, `RotationStorageTest` 5/5, `ExecutionCoordinatorTest` 10/10)
  - Kotlin compiler warnings: **0**
  - **Artifact:** `genshin-rotation-macro-test-batch-run-46`
  - **Artifact ID:** `17783051334`
  - **Size:** `9,346,827` bytes (~8.91 MB)
  - **Expires:** `2027-01-23T16:07:25Z`

Prior failed run (resolved in `5fb691e`):
- **Build #44** (`push`, run ID `51620522737`, commit `0642484`): **FAILURE** — 17/18 tests passed; `rapid double skip while running does not double skip` failed (`expected:<1> but was:<0>`) because `skippedSteps` was not emitted synchronously before the next coroutine loop started. Fixed in `5fb691e`.

Historical P1 evidence:
- Build #42 (`51614500413`, commit `7c13e09`): push validation SUCCESS (blur-removal build).
- Build #43 (`51614825809`, commit `04532a8`): manual `workflow_dispatch` SUCCESS (`genshin-rotation-macro-test-batch-run-43`, artifact ID `17779207842`).
- P1 user-reported device acceptance on vivo X200s: **ALL PASS** (including orientation check & permission revocation/recovery).

## Decisions & constraints preserved

- **Blur regression:** Do NOT reintroduce `FLAG_BLUR_BEHIND` or `setBlurBehindRadius`.
- **Safety boundaries:** Zero `INTERNET` permission, zero storage permissions, `android:allowBackup="false"`, `canPerformGestures="true"` only (`canRetrieveWindowContent="false"`, zero event subscriptions).
- **No fabricated device claims:** None of P2–P7 have been run on the physical vivo X200s yet. Do not mark P2–P7 complete until the user executes the checklist in `docs/TEST_PLAN.md` and confirms results.
- **No external release:** Do not publish a GitHub Release or sign with production keys without explicit user approval.

## Known limitations

1. `AccessibilityService.dispatchGesture` has no safe mid-stroke abort handle without injecting a cancelling synthetic touch; `cancelActive()` detaches callbacks and prevents subsequent steps immediately.
2. `FOREGROUND_SERVICE_SPECIAL_USE` requires separate Google Play review if ever distributed via Play Store.
3. No automated instrumented UI tests or physical OriginOS testing run inside this cloud environment.

## Next action

User downloads artifact **`genshin-rotation-macro-test-batch-run-46`** (Build #46), installs `v0.2.0` on vivo X200s, and runs the consolidated **P2–P6** device test checklist in [docs/TEST_PLAN.md](../docs/TEST_PLAN.md) (starting with the controlled in-app P2 Gesture Test screen — **not** Genshin Impact).
