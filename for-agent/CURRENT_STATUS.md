# Current Project Status

**Last updated:** 2026-12-24  
**Repository:** [ArtwidJQK/genshin-rotation-macro](https://github.com/ArtwidJQK/genshin-rotation-macro)  
**Current milestone:** P1 — App Shell & Floating Overlay  
**Overall status:** P0 COMPLETE / P1 UI REFRESH IMPLEMENTED IN SOURCE; BUILD AND DEVICE VERIFICATION PENDING

## 2026-12-24 — Vietnamese FE/UI refresh (source committed; validation pending)\n\n- Reworked the home screen into a Vietnamese, light, calm multi-tone layout with clearer hierarchy, slightly stronger typography, rounded cards, status pills and subtle gradients.\n- Fixed the permission-revoked UX: the primary action remains enabled and opens Android overlay settings when permission is missing; it starts the overlay only when permission is granted.\n- Reworked the floating panel into a larger, glass-inspired translucent gradient panel with a Dynamic-Island-inspired compact control; bubble size increased to 96×56dp.\n- Added short alpha/scale entrance animation. The visual treatment is layered translucency, not guaranteed system backdrop blur; this avoids depending on API 31+ blur behavior.\n- Panel drag now works from header, title, description and empty panel space; interactive buttons retain their own click actions.\n- Localized panel, bubble accessibility description, foreground notification and notification action to Vietnamese.\n- No gesture execution, AccessibilityService, persistence or macro features were added. Build and vivo X200s verification are pending.\n\n## Product intent snapshot

Build a local-first Android touch-rotation app with hybrid automatic execution and Pause / Resume / Skip / Stop controls. The app must not inspect game content or internals, read process memory, inject code or modify game files. See RULES.md.

## Verified repository and device state

P0 is complete: the user downloaded, installed and opened the debug APK on vivo X200s.

P1 implementation is committed in source. GitHub Actions run #18 (run ID 51595647444) completed successfully for commit 30a218986bbc0b77544ef8a5a70384a04dffbabe. The debug APK artifact exists (artifact ID 17772241604; not expired at the time checked).

User-reported P1 device observations on vivo X200s:
- Overlay permission is Granted.
- App opens normally without crashing.
- Expanded floating panel appears and shows its P1 placeholder text plus Minimize and Close buttons.
- User can make the panel appear and disappear.
- OriginOS Control Center/notification shade shows an active background service while the overlay is running.
- In portrait orientation, the phone's front camera/display cutout obscures part of the app's text.
- Landscape orientation has not been tested.

The above are user-reported device observations, not independent instrumentation results.

## P1 implementation inventory

- Compose home screen with overlay-permission explanation and explicit Settings handoff.
- Overlay foreground service using `TYPE_APPLICATION_OVERLAY`.
- Draggable expanded panel and minimized draggable bubble.
- Minimize, expand, Close, and notification Stop actions.
- Overlay window is non-focusable and non-touch-modal; touches outside its visible bounds are intended to pass through.
- Foreground service declares `specialUse` on API 34+ with a subtype describing the user-requested floating controls.
- MainActivity applies Compose `safeDrawingPadding()` to keep app content within safe drawing insets; Android Build #19 passed for this code correction, but device verification remains pending.

## Batch testing workflow

The Android Build workflow has two modes:
- Relevant Android source/build/workflow changes pushed to main: run Gradle compilation validation but do not upload a downloadable APK. Documentation-only changes do not trigger a build.
- Manual workflow dispatch: builds and uploads a uniquely named APK artifact, genshin-rotation-macro-test-batch-run-<run number>, retained for 30 days.

Batch procedure: accumulate related changes, confirm the intended commit is on main, open Actions → Android Build → Run workflow, wait for SUCCESS, download that run's artifact, then test the full relevant checklist in one session. Push-triggered builds are compile validation only, not the APK selected for device testing.

Workflow validation is VERIFIED PASS:
- Push validation: Android Build #29, run ID `51600337264`, event `push`, conclusion SUCCESS. Gradle build succeeded; APK upload was correctly skipped.
- Manual batch: Android Build #30, run ID `51601174010`, event `workflow_dispatch`, conclusion SUCCESS. Gradle build and APK upload both succeeded.
- Artifact: `genshin-rotation-macro-test-batch-run-30`, artifact ID `17774277449`, size 9,055,567 bytes, expires 2027-01-23 14:08:15 UTC, not expired at verification.
- SHA-256: `9421f82a22f5dac3ce77b3d90b569e1f25290f6d72eccc8497253f6a144eecd8`.
- Run URL: https://github.com/ArtwidJQK/genshin-rotation-macro/actions/runs/51601174010

The workflow is operational for both validation modes. The artifact is available for the next consolidated P1 device-test batch.

## Not yet verified on device

- Dragging the expanded panel.
- Minimize and tap-to-expand behavior.
- Notification Stop action.
- Touch pass-through to the app underneath.
- Permission revocation and service lifecycle behavior.
- Portrait cutout correction in the new APK.
- Landscape layout and rotation behavior.

## P0 evidence

- Android Build #15, run ID `51592542555`, commit `9903fe2d79454f65e417b4c387e091d680393244`, conclusion SUCCESS.
- User confirmed install and launch on vivo X200s.

## P1 build evidence

- Android Build #19, run ID `51598477612`, commit `6c5b9fc2996cc85cd78f9c6293a0d5da538666a1`, conclusion SUCCESS; includes the safe-inset source correction.
- Android Build #23, run ID `51598506049`, commit `f2abc97a87a44ef1b1f59f10162969868f19a0e4`, conclusion SUCCESS; validates the pre-batch-workflow repository state.
- Android Build #29 validates push-triggered compilation without artifact upload (SUCCESS).
- Android Build #30 validates manual dispatch and artifact upload (SUCCESS); artifact ID `17774277449`.

- Android Build #18, run ID `51595647444`, commit `30a218986bbc0b77544ef8a5a70384a04dffbabe`, conclusion SUCCESS.
- Artifact: `genshin-rotation-macro-debug`, artifact ID `17772241604`, size 9,055,510 bytes, not expired at time checked.
- Artifact URL: https://github.com/ArtwidJQK/genshin-rotation-macro/actions/runs/51595647444/artifacts/17772241604

## Implemented vs not implemented

| Capability | State |
|---|---|
| Android project skeleton and Compose activity | IMPLEMENTED |
| P0 cloud build, APK artifact, user install/launch | COMPLETE |
| P1 overlay permission onboarding | DEVICE-TESTED: permission granted and app opens |
| P1 foreground overlay service | DEVICE-TESTED: panel appears |
| Panel show/hide | USER-REPORTED PASS |
| Drag / minimize / restore / close individual actions | NOT FULLY VERIFIED |
| Touch pass-through outside overlay bounds | CONFIGURED; NOT DEVICE-VERIFIED |
| Portrait safe-inset correction | CODE UPDATED; BUILD PASSED; DEVICE TEST PENDING |
| Batch build workflow | VERIFIED: push validation and manual APK artifact upload both PASS |
| GitHub Releases distribution | NOT STARTED; deferred to Phase B |
| Accessibility gesture service | NOT IMPLEMENTED |
| TAP / HOLD dispatcher | NOT IMPLEMENTED |
| Hybrid state machine | SPECIFIED ONLY |
| Rotation editor and local persistence | NOT IMPLEMENTED |
| Coordinate calibration | SPECIFIED ONLY |

## Known environment constraints

- User develops from a vivo X200s phone using Chrome and GitHub.
- Assume no functioning laptop or local Android Studio.
- Prefer GitHub Actions for cloud builds and browser-based instructions.

## P1 acceptance checklist

- [x] GitHub Actions build passes for the original P1 commit.
- [x] User installs and opens the original P1 APK on vivo X200s.
- [x] Overlay permission is granted and panel appears.
- [ ] Panel drag, minimize, expand and close are individually verified.
- [ ] Notification Stop action works.
- [ ] Touches outside overlay bounds reach the underlying app.
- [ ] Permission revocation and service lifecycle behavior are verified.
- [x] Portrait safe-inset correction builds successfully.
- [ ] Portrait safe-inset correction is verified on vivo X200s.
- [ ] Landscape layout is tested.

## Scope boundary

P1 contains no AccessibilityService, gesture dispatch, TAP/HOLD execution, rotation editor or game-specific integration. Do not add these before P1 acceptance.

## Next action

Validate the new workflow with a push-triggered run and one manual batch run. Then use only the manual-run artifact for the next consolidated P1 device test. Do not mark P1 complete until acceptance criteria are met.
