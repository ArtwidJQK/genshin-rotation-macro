## Active redesign — v0.4 Elegant Rotation Builder

**User-approved direction:** See [PRODUCT_UX_SPEC_v0.4.md](../docs/PRODUCT_UX_SPEC_v0.4.md).  
**Status:** V0.4-A implemented, unit tests and Android build verified; vivo X200s acceptance pending.
**Working branch:** redesign/v0.4-elegant-builder  
**Base:** main at 56fbfb164bcfe402069ceb4ae72a19ab7a34b7c1

The user reports that the current app is functionally usable but does not match the intended UX. The current calibration screen is a simulated aspect-ratio pad; the user requires real-screen overlay calibration. The prior v1 RotationStep model was single-action-per-step; v2 now represents multiple actions and parallel groups.

Approved scope:
- Hybrid rotation/step/action builder with exact editing, stable IDs, reorder, duplicate, delete, Undo/Redo and safe drafts.
- Real-screen full-screen touch-capture calibration overlay; numbered markers; free placement and step assignment; marker reassignment; drag and numeric X/Y editing; all markers visible/manageable; Done/Cancel.
- Sequential, parallel and mixed action groups; TAP, HOLD, SWIPE/DRAG, joystick path and DELAY.
- Fixed N or infinite rotation loops with inter-loop delay and compact loop progress.
- Compact Glass floating controller stays compact by default.
- Elegant Liquid Glass visual system: spacious, layered, restrained pastel accents, careful motion and curated personalization.
- Preserve all privacy/safety boundaries and P1 touch-pass-through outside Calibration.

Important implementation constraints:
- Current v1 JSON contains one action per step. Add a v2 schema and lossless v1 migration; do not discard existing user rotations.
- Parallel actions must compile into coordinated multi-stroke gestures where supported. Do not fake concurrency with independent dispatch calls.
- Calibration intentionally captures touch only while its explicit full-screen mode is active. It must not read screen content, screenshots, OCR, UI trees or game process state.
- Do not reintroduce FLAG_BLUR_BEHIND or setBlurBehindRadius; this caused broad blur on vivo X200s.
- Hide/reposition the GRM bubble during calibration and prevent it from covering navigation or editor controls.
- Device acceptance on vivo X200s is required; CI alone is not device proof.

Next implementation order: V0.4-A data model/schema migration and unit tests; V0.4-B builder; V0.4-C real-screen calibration; V0.4-D gesture compiler/loops; V0.4-E design system and motion; V0.4-F device acceptance. See the product spec for full requirements.

# Current Project Status

**Last updated:** 2026-12-27
**Repository:** https://github.com/ArtwidJQK/genshin-rotation-macro  
**App version:** `0.2.0` (`versionCode = 2`)  
**Current phase:** P0 & P1 COMPLETE (USER CONFIRMED); P2–P7 SOURCE IMPLEMENTED / UNIT TESTED / BUILD VERIFIED — **awaiting vivo X200s device testing**

## V0.4-A (branch `redesign/v0.4-elegant-builder`)

- IMPLEMENTED: schema v2, v1 migration, loop/group validation, safer storage.
- Claude reported 16/16 standalone JVM tests before review changes. Dot review preserves dormant TAP hold timing, prevents coordinate rounding in the editor, rejects non-integer/coerced schema versions, and corrects backup warnings; tests added/extended. Dot compiled the pure Kotlin domain/storage sources and ran all 26 JVM tests (SchemaV2 8, RotationStorage 5, CalibrationModels 3, ExecutionCoordinator 10): PASS. GitHub Actions independently verified all 26 tests.
- **CI #47: SUCCESS** — `testDebugUnitTest assembleDebug`, all 26 tests PASS; build commit `d1aa536d83c426304a7708e0ba731eabbfd645d9`. [Workflow run](https://github.com/ArtwidJQK/genshin-rotation-macro/actions/runs/51993413810). [Debug APK ZIP](https://github.com/ArtwidJQK/genshin-rotation-macro/actions/runs/51993413810/artifacts/17929822746) (9,370,267 bytes; expires 2027-01-25 18:58 UTC). Device not tested.
- Next: targeted V0.4-A migration/import and TAP/HOLD regression check on vivo X200s; then V0.4-B builder. The redesign-only push trigger packages the debug test APK automatically; main behavior is unchanged.
- Before installing a new debug APK, export rotations: CI debug signing may differ, forcing an uninstall.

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
- V0.4-A Reject coercive migration and trailing input, sync backups and test interrupted writes. Device acceptance pending.
- V0.4-B Add hierarchical builder, timing view and recoverable draft history. Device acceptance pending.
- V0.4-C Replace simulated picker with explicit foreground marker and path calibration. Device acceptance pending.
- V0.4-D Compile coordinated strokes and run cancellable operation cursors across loops. Device acceptance pending.
- V0.4-E Refocus workspace, introduce adaptive glass tokens and compact execution controls. Device acceptance pending.
- V0.4-F Persist appearance, extend controlled targets, cover lifecycle gates and document acceptance. Device acceptance pending.
