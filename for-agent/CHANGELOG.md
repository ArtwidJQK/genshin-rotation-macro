## 2026-12-27 — v0.4.2 · named steps, repeat, Ocean Glass
- Named step capture, pinned step selector, multiple TAP/HOLD actions within a step, sequential or simultaneous group creation, repeat per sequential action, optional start offsets in simultaneous groups (0–5000ms), explicit group conversion and animated marker selection.
- Schema v3 with v1/v2 read and migration backup; Mavuika sample import (16 steps, 17 actions), non-overwriting.
- Ocean-blue palette, animated atmospheric background with horizon silhouettes and virtual drizzle, gradient glass surfaces and press animation. No added permissions, no true 3D/weather engine.
- Build #52 SUCCESS, 48/48 tests passed, Android debug APK built on 908611b. [APK ZIP](https://github.com/ArtwidJQK/genshin-rotation-macro/actions/runs/52017289580/artifacts/17938353208). Physical device acceptance pending.

## 2026-12-27 — v0.4.1 build evidence
- Build #49 SUCCESS: 42/42 JVM tests including quick placement repeated-coordinate regression, Android compile and debug APK packaging. [APK ZIP](https://github.com/ArtwidJQK/genshin-rotation-macro/actions/runs/52004401621/artifacts/17932953952) from 256593e; physical UX acceptance pending.

## 2026-12-27 — v0.4.1 quick setup UX
- User reported difficult setup, repeated app navigation to enter calibration, and cumbersome step assignment in actual testing.
- Direct floating controller entry, one TAP/HOLD placement = one runnable step, separate edit mode for overlapping markers, selectable defaults, and manual touch pass-through with draft resume.
- Added quick placement regression test. Android build and physical device acceptance pending.
- Existing precise editor, free/group markers, calibration safety, and Stop controls preserved.

## 2026-12-27 — V0.4-A CI verification
- Build #47 passed `testDebugUnitTest assembleDebug` on redesign commit `d1aa536d83c426304a7708e0ba731eabbfd645d9`; 26/26 JVM tests passed (including all 10 engine tests). APK artifact `17929822746` uploaded. No physical device verification yet.
- [Workflow run](https://github.com/ArtwidJQK/genshin-rotation-macro/actions/runs/51993413810) | [Debug APK ZIP](https://github.com/ArtwidJQK/genshin-rotation-macro/actions/runs/51993413810/artifacts/17929822746)

## 2026-12-27 — Redesign branch CI
- Run Android Build on redesign source/workflow pushes and upload a debug test APK on that branch, without changing main push behavior. Local Gradle plugin dependency resolution was blocked by cloud network; CI remains the build gate.

## 2026-12-27 — V0.4-A review
- Preserve v1 TAP hold timing as optional v2 TAP metadata; it does not change TAP execution.
- Keep full Float coordinate precision in editor fields; reject fractional/string schema version and out-of-range integer fields.
- Report backup failure accurately. Extend migration/round-trip/schema rejection tests and reconcile stale status.
- Standalone Kotlin/JUnit verification: all 26 JVM tests passed, including 10 ExecutionCoordinator tests. Android build, CI, and physical device acceptance pending.

## 2026-12-27 — V0.4-A: schema v2, v1 migration, safer storage

- v2 model: steps hold ordered action groups (SEQUENTIAL/PARALLEL); actions TAP, HOLD, SWIPE, DRAG, JOYSTICK, DELAY; stable IDs; rotation loop settings.
- Codec writes v2 with strict field checks and migrates v1 with deterministic group/action IDs. A TAP's unused v1 `holdDurationMs` is dropped.
- Storage: backup before upgrading v1; no overwrite while a required backup is missing; atomic replace (previously delete-then-rename).
- Editor preserves loop settings; complex steps are shown but not editable yet. The runner rejects complex steps and loops until V0.4-D.
- Verification: 16/16 JVM tests (SchemaV2, RotationStorage, CalibrationModels) with kotlinc 2.0.21 and Android org.json, plus a temporary engine smoke check. ExecutionCoordinatorTest, Gradle build, Compose compile, CI and device: NOT RUN.
- Deferred: calibration marker model (V0.4-C), Undo/Redo (V0.4-B).

## 2026-12-27 — v0.4 product direction approved; redesign branch and specification created

- User clarified that the current app's main failure is product UX, not merely a few defects: the simulated coordinate pad is not acceptable; calibration must happen directly over the real foreground app.
- Confirmed Hybrid Builder: rotation overview, step workspace and detailed action editor.
- Confirmed numbered markers with free placement or step assignment, marker reassignment, drag and exact numeric coordinate editing, all markers visible/manageable, continuous draft save, Undo/Redo, Done/Cancel.
- Confirmed steps support multiple actions with sequential, parallel or mixed groups; action types include TAP, HOLD, SWIPE/DRAG, joystick path and DELAY.
- Confirmed fixed/infinite loops with inter-loop delay and compact loop progress.
- Confirmed Compact Glass floating control, Elegant Liquid Glass art direction, restrained pastel accents, spacious depth, consistent motion and curated appearance settings.
- Created branch redesign/v0.4-elegant-builder from main commit 56fbfb164bcfe402069ceb4ae72a19ab7a34b7c1.
- Added docs/PRODUCT_UX_SPEC_v0.4.md as the approved product and acceptance contract.
- No application source code changed in this documentation-only step. Implementation, tests, CI and device acceptance remain NOT STARTED / NOT VERIFIED for v0.4.

## 2026-12-24 — P2–P7 implementation, unit tests, CI Build #45/#46 verified; docs reconciled

- Implemented **P2 (Gesture Test Harness)**:
  - Minimal `GestureAccessibilityService` (`canPerformGestures="true"`, `canRetrieveWindowContent="false"`, zero event subscriptions, `onAccessibilityEvent` no-op).
  - Thread-safe `AccessibilityGestureDispatcher` with early-callback race guard, timeout guard (`durationMs + 2500ms`), and disconnect propagation.
  - Controlled in-app `GestureTestScreen` with explicit consent disclosure, live TAP/HOLD target zones measuring actual press duration, and callback log.
- Implemented **P3 (Hybrid Execution Engine)**:
  - Explicit state machine (`IDLE`, `PREPARING`, `RUNNING`, `PAUSED`, `STOPPING`, `STOPPED`, `COMPLETED`, `ERROR`) in `DefaultExecutionCoordinator`.
  - Single-loop `Mutex` + `activeRunId` guarantees, immediate `skippedSteps` emission on skip, pause-in-gesture vs pause-in-delay semantics, double-skip guard, disconnect-to-ERROR with no auto-resume.
  - Integrated Start / Pause / Resume / Skip / Stop controls and dynamic status dot into `OverlayService` (preserving P1 flags, no `FLAG_BLUR_BEHIND`).
  - Added `Notification.Action.Builder` (eliminating deprecated `addAction` warnings).
- Implemented **P4 (Rotation Editor & Local Storage)**:
  - Immutable `Rotation` / `RotationStep` / `NormalizedPoint` models with strict bounds validation.
  - Versioned JSON schema (`v1`) codec (`org.json`) with validation and ID-collision remapping on import.
  - Atomic temp-file + `fsync` + rename `LocalRotationRepository` with corruption backup (`rotations.corrupt.<ts>.json`).
  - `RotationListScreen` and `RotationEditorScreen` (CRUD, duplicate, reorder, import/export JSON via clipboard).
  - Preserved unsaved editor draft when opening the Calibration picker.
- Implemented **P5 (Coordinate Calibration)**:
  - `ViewportInfo`, `CalibrationProfile`, `CalibrationValidator` (tolerance `2px` dimensions / `4px` insets).
  - `ViewportHelper` (`WindowMetrics` API 30+ / `DisplayMetrics` API 26–29) and persisted `includeSystemInsets` preference shared between `CalibrationScreen` and `OverlayService`.
  - Visual tap-to-pick coordinate pad and active rotation step marker preview.
- Implemented **P6 (Hardening) & P7 (Release Readiness)**:
  - `OverlayService.onConfigurationChanged` coordinate re-clamping, `onDestroy` independent-scope engine stop, notification emergency stop action.
  - `HardeningInfoScreen` (OriginOS/vivo X200s checklist, permissions inventory, version info, safety disclaimer).
  - Bumped `versionCode = 2`, `versionName = "0.2.0"`, enabled `BuildConfig`, added `proguard-rules.pro`, env-var `releaseEnv` signing config, optional `release_unsigned` CI input, and `docs/RELEASE_GUIDE.md`.
- Updated `.github/workflows/android-build.yml` to run `gradle testDebugUnitTest assembleDebug` on every build while keeping APK uploads manual-dispatch only.
- Added 18 JVM unit tests (`CalibrationModelsTest`, `RotationStorageTest`, `ExecutionCoordinatorTest`).
- CI results:
  - Build #44 (`51620522737`, commit `0642484`): FAILURE (17/18 passed; caught missing synchronous `skippedSteps` emission on `RUNNING` skip).
  - Fixed in commit `5fb691e`.
  - Build #45 (`51621111527`, push): **SUCCESS** (1m21s, 18/18 tests passed, 0 warnings).
  - Build #46 (`51621156929`, `workflow_dispatch`): **SUCCESS** (1m20s, 18/18 tests passed, 0 warnings). Artifact `genshin-rotation-macro-test-batch-run-46` (ID `17783051334`, 9,346,827 bytes, expires `2027-01-23T16:07:25Z`).
- Reconciled stale discrepancies in `README.md`, `docs/TECHNICAL_SPEC.md` (removed stale `FLAG_BLUR_BEHIND` note), `docs/ROADMAP.md`, `docs/TEST_PLAN.md`, and `for-agent/CURRENT_STATUS.md`.
- Physical device acceptance for P2–P6 on vivo X200s remains **NOT VERIFIED** pending user test.

## 2026-12-24 — P1 orientation acceptance reported PASS; P1 closed

- User completed the final portrait/landscape orientation check on vivo X200s and reported it was okay.
- Recorded the orientation acceptance as user-reported PASS, including the checklist flow: portrait layout, floating panel, rotation to landscape, on-screen/tappable controls, drag/minimize/restore, and return to portrait.
- Updated CURRENT_STATUS, ROADMAP and TEST_PLAN; P1 exit criteria are now complete.
- P1 is closed. P2 Gesture Test Harness has not started; prepare its design and acceptance criteria for user review. Do not implement P2 without explicit user approval.

## 2026-12-24 — P1 permission lifecycle test reported PASS

- User reports the overlay permission revocation/recovery check completed without issue.
- Updated CURRENT_STATUS, ROADMAP and TEST_PLAN to record this as user-reported device PASS.
- P1 now has one remaining device acceptance item: portrait/landscape layout and floating overlay behavior.
- P1 remains open; P2 is not started or authorized until orientation acceptance passes.

## 2026-12-24 — P1 handoff and acceptance checklist reconciled

- Reconciled stale contradictory P1 entries in CURRENT_STATUS, ROADMAP and TEST_PLAN.
- Recorded the six core interaction checks and blur-removal visual retest as user-reported PASS on vivo X200s; kept Android Build #42 as separate CI evidence.
- Clarified that Build #42 is push validation, not a manual APK artifact upload.
- Reduced remaining P1 device acceptance to overlay permission revocation/re-grant lifecycle and portrait/landscape behavior.
- P1 remains open; P2 is not started or authorized until the remaining P1 checks pass.

## 2026-12-24 — P1 blur regression retest accepted by user

- User confirmed the blur-removal build is now acceptable on device ("ok ổn r").
- The previously reported broad blur behind the expanded panel / GRM bubble is treated as resolved for the tested build.
- Android Build #42 (run ID `51614500413`) completed SUCCESS for source commit `7c13e09e9d2723ce90f3522213ff0b2c61823814`.
- Together with the user's earlier report that all six interaction checks passed, the core P1 interaction and visual-regression retests are user-reported PASS.
- Do not reintroduce window-level blur-behind. Remaining untested acceptance items stay open.

## 2026-12-24 — P1 full-window blur regression fixed in source

- User reports all six P1 interaction checks passed on vivo X200s, including touch pass-through.
- Investigated the reported heavy blur behind the overlay. Source inspection confirmed `FLAG_BLUR_BEHIND` and `setBlurBehindRadius(dp(22))` were requesting blur behind the entire application-overlay window rather than only the visible panel/bubble surface.
- Removed blur-behind and the OEM retry branch. Kept the translucent gradient glass surface and all interaction/window flags unchanged.
- Commit: `7c13e09e9d2723ce90f3522213ff0b2c61823814`.
- Build validation and device retest of the corrected APK are pending; P1 remains open until both pass.

## 2026-12-24 — Dark Liquid Glass UI/UX redesign committed (validation pending)

- Replaced the light dashboard with a dark-first Liquid Glass-inspired Compose design, ambient navy/cyan lighting, translucent surfaces, fine specular borders and a single cyan/teal accent.
- Simplified dashboard to title/P1 badge, live overlay status and one contextual start/stop toggle, compact permission card with one-line pill and a one-line roadmap footer.
- Fixed badge wrapping with explicit one-line constraints and sufficient horizontal padding.
- Replaced rectangular overlay buttons with circular glass-inspired minimize and close controls; reduced panel copy to a drag indicator, title and P1 label.
- Redesigned the minimized bubble as a 104×48dp capsule with a cyan status dot and GRM label.
- Requested Android 12+ blur-behind with a translucent gradient fallback. Preserved non-focusable/non-touch-modal overlay flags and existing actions.
- Added a minimal in-process service-running state for the dashboard toggle. No macro, AccessibilityService, gesture-dispatch or dependency changes.
- Build validation and vivo X200s acceptance are pending.

## 2026-12-24 — Vietnamese FE/UI refresh implemented in source (validation pending)

- Rebuilt the Compose home screen with Vietnamese copy, a calm multi-tone palette, clearer hierarchy, slightly fuller typography, rounded cards and restrained motion.
- Kept the primary action enabled when overlay permission is missing; it now routes to Android overlay settings instead of presenting a disabled control.
- Redesigned the floating panel and 96×56dp bubble with a glass-inspired translucent gradient treatment and a short scale/fade entrance.
- Enabled dragging from non-interactive panel content and empty space while preserving Minimize/Đóng button clicks.
- Localized overlay and foreground-notification copy.
- No macro execution or AccessibilityService work was introduced. GitHub build and vivo X200s verification remain pending.

## 2026-12-24 — Batch workflow validation passed

- Verified push-triggered Build #29 (run ID `51600337264`): Gradle build SUCCESS; artifact upload correctly SKIPPED.
- Verified manual-dispatch Build #30 (run ID `51601174010`): Gradle build and artifact upload SUCCESS.
- Confirmed artifact `genshin-rotation-macro-test-batch-run-30` (artifact ID `17774277449`, 9,055,567 bytes, expires 2027-01-23 14:08:15 UTC).
- SHA-256: `9421f82a22f5dac3ce77b3d90b569e1f25290f6d72eccc8497253f6a144eecd8`.
- Batch workflow Phase A validation is complete. Next: use this artifact for one consolidated P1 device-test session. P1 itself remains incomplete.

## 2026-12-24 — Batch testing workflow configured

- Pushes to main continue to run Gradle compilation validation but no longer upload downloadable APK artifacts.
- Manual workflow dispatch builds the debug APK and uploads a uniquely named artifact using the run number, with 30-day retention.
- Documented the batch device-test procedure and the distinction between push validation and a device-test APK.
- GitHub Releases are deferred to Phase B. No application functionality, permissions, dependencies or runtime behavior changed.
- Post-change workflow validation is pending; do not claim the workflow is operational until a manual run succeeds and its artifact is inspected.

# Agent Handoff Changelog

## 2026-12-24 — P1 device observations recorded; portrait safe-inset correction

- User confirmed on vivo X200s: overlay permission Granted; app launches without crashing; expanded floating panel appears with P1 placeholder copy and Minimize/Close controls; panel can be shown and hidden.
- User observed an active background service in the OriginOS Control Center/notification shade while the overlay is active.
- User reported that the front camera/display cutout obscures part of the app text in portrait orientation. Landscape has not been tested.
- Updated MainActivity Compose content to apply `safeDrawingPadding()` before the existing 24dp content padding, so app content should avoid display cutouts and system-bar unsafe areas.
- This layout correction is source-level only until GitHub Actions succeeds and the new APK is checked on the physical device.
- Drag, minimize/restore, notification Stop, touch pass-through, permission revocation, lifecycle, and landscape behavior remain unverified. P1 is not complete.

## 2026-12-24 — P1 overlay prototype implemented; validation pending

- Replaced the P0 placeholder screen with a P1 home screen that explains overlay permission and provides explicit Grant / Show / Stop actions.
- Added `OverlayService`, a foreground service hosting a `TYPE_APPLICATION_OVERLAY` window.
- Added draggable expanded panel, minimize-to-bubble, tap-to-expand, Close action, and notification Stop action.
- Configured the overlay window as non-focusable and non-touch-modal so touches outside its bounds can reach the underlying app.
- Declared `SYSTEM_ALERT_WINDOW`, `FOREGROUND_SERVICE`, and `FOREGROUND_SERVICE_SPECIAL_USE`; documented the special-use subtype in the service manifest entry.
- Updated technical specification, roadmap and P1 test plan.
- CI build and vivo X200s runtime behavior are NOT YET VERIFIED. Do not mark P1 complete until the user tests the new APK and acceptance checklist.

## 2026-12-24 — P0 device installation and launch confirmed

- User downloaded, installed and opened the debug APK on vivo X200s.
- User observed the expected P0 placeholder screen: “Genshin Rotation Macro”, “P0 project bootstrap”, and the notice that overlay controls and macro execution are not implemented yet.
- Clarified that “Coming in next milestone” is static placeholder copy, not an interactive control.
- Independently checked Android Build #15 (run ID `51592542555`): conclusion SUCCESS.
- Independently checked run #15 artifact `genshin-rotation-macro-debug` (artifact ID `17771165961`): artifact exists, approximately 8.6 MB, not expired at check time.
- Marked P0 COMPLETE: cloud build, artifact upload, and user-confirmed installation/launch on vivo X200s.

## 2026-12-24 — P0 cloud build confirmed by user

- User reports all five GitHub Actions build workflows completed successfully.
- Updated P0 cloud-build checklist to PASSED (user-confirmed).

## 2026-12-24 — Agent handoff documentation added

- Added `for-agent/README.md` with mandatory reading order and handoff protocol.
- Added `for-agent/RULES.md` with product boundaries, engineering constraints, mobile-first workflow and reporting standards.
- Added `for-agent/MASTER_PLAN.md` with P0–P7 end-to-end roadmap, purpose, tasks and exit criteria.
- Added `for-agent/CURRENT_STATUS.md` with implementation inventory and explicit build uncertainty.
- Updated the root README to direct future agents to this handoff folder.

## Initial bootstrap — 2026-12-24

- Added Android Gradle project skeleton and minimal Compose placeholder activity.
- Added GitHub Actions debug build workflow.
- Added technical specification, roadmap and test plan.
- These commits establish project structure only; they do not establish a successful build or device compatibility.
- V0.4-A Reject coercive migration and trailing input, sync backups and test interrupted writes. Device acceptance pending.
- V0.4-B Add hierarchical builder, timing view and recoverable draft history. Device acceptance pending.
- V0.4-C Replace simulated picker with explicit foreground marker and path calibration. Device acceptance pending.
- V0.4-D Compile coordinated strokes and run cancellable operation cursors across loops. Device acceptance pending.
- V0.4-E Refocus workspace, introduce adaptive glass tokens and compact execution controls. Device acceptance pending.
- V0.4-F Persist appearance, extend controlled targets, cover lifecycle gates and document acceptance. Device acceptance pending.

## v0.4 review · debug only

- Re-ran local JVM, assembleDebug and lintDebug after fixing import and lint errors. 41 passing JVM tests, no lint errors. Added a packaged permission and signature audit in tools/check-debug.sh.
- Guard against stale draft commits. Pin calibration exits above the scrollable controls, lazily render the marker list, move actions between groups, surface an emergency stop on the dashboard and release service references. Formatted changed Kotlin components with ktfmt 0.54.
- Final gate after explicit backup exclusions, accessible capsule click handling and overlay strings. 41/41 passed, debug assembled, lint 0 errors / 4 warnings, tools/check-debug.sh passed. Pending OriginOS device acceptance.
