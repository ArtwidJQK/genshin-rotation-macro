# Current Project Status

**Last updated:** 2026-12-24  
**Repository:** [ArtwidJQK/genshin-rotation-macro](https://github.com/ArtwidJQK/genshin-rotation-macro)  
**Current milestone:** P1 — App Shell & Floating Overlay  
**Overall status:** P0 COMPLETE / P1 CORE INTERACTIONS AND BLUR-REGRESSION RETEST USER-REPORTED PASS; REMAINING ACCEPTANCE ITEMS TRACKED

## 2026-12-24 — Dark Liquid Glass redesign (source committed; validation pending)

- Replaced the previous light dashboard with a dark-first Compose dashboard: deep navy background, restrained cyan/teal ambient glow, translucent glass cards, 1dp specular borders and a single cyan/teal accent.
- Dashboard hierarchy is now compact: Rotation Macro + P1 pill, one hero status card with a single contextual toggle, a compact overlay-permission card with a one-line pill, and a one-line roadmap footer.
- Permission badge text is constrained to one line with `maxLines = 1`, `softWrap = false`, and sufficient horizontal padding.
- The contextual toggle starts the foreground overlay when off and stops the service when on. When overlay permission is missing, it routes to Android Settings and does not attempt to show an overlay.
- Floating panel is now a dark translucent glass surface with 27dp corners, a slim drag handle, short title/P1 status, and circular minimize/close icon controls. Removed legacy rectangular system-style buttons and verbose panel copy.
- Minimized control is a 104×48dp dark capsule with a cyan status dot and GRM label.
- Android 12+ blur-behind is requested through `WindowManager.LayoutParams.FLAG_BLUR_BEHIND` / `setBlurBehindRadius`; translucent gradient and fine border remain the fallback when the device/OEM does not render blur; if adding a blur-behind window is rejected, the service retries without the blur flag.
- Overlay service exposes a minimal in-process running flag for dashboard state. Existing foreground notification Stop, drag, minimize/reopen, close, touch pass-through and permission checks remain in place.
- No AccessibilityService, gesture dispatch, macro execution, or new dependencies were added.
- Source has not yet passed the current GitHub Actions build or vivo X200s visual/interaction acceptance. Do not mark FE or P1 complete.

## 2026-12-24 — P1 device acceptance and full-screen blur regression

- User reports all six P1 interaction checks pass on the installed manual-run APK: app launch; show/hide; panel and bubble drag; minimize/restore; Close and notification Stop; touch pass-through outside the overlay.
- Visual regression: the content behind the floating panel/bubble was heavily blurred while the overlay was visible. The issue cleared after leaving and returning to the app.
- Source inspection identified the direct cause: `FLAG_BLUR_BEHIND` with `setBlurBehindRadius(dp(22))` on the application overlay window. This requests blur of content behind the overlay window, not a blur clipped to the panel surface; it can therefore affect a much larger region than intended. No explicit background dim amount was configured.
- Fix committed: removed blur-behind flag/radius and the now-unneeded OEM retry path. The translucent navy gradient, fine border, elevation, panel/bubble geometry, non-focusable/non-touch-modal flags and all existing interactions remain unchanged.
- Fix commit: `7c13e09e9d2723ce90f3522213ff0b2c61823814`.
- User subsequently confirmed the corrected build is now visually acceptable ("ok ổn r"). Treat the reported broad-background blur regression as resolved on the tested device build.
- Android Build #42 (run ID `51614500413`) completed SUCCESS for the blur-removal commit. The user-reported device result is separate from this CI evidence.
- Do not reintroduce window-level blur-behind. If local blur is reconsidered later, it must be clipped strictly to the panel surface and independently tested on OriginOS.

## P1 latest user acceptance update

- User reports all six previously requested interaction checks pass on vivo X200s.
- User confirms the blur-removal build is now visually acceptable; the reported full-background blur is considered resolved for the tested build.
- Build #42 push validation passed. P1 remaining checklist items (if any) are tracked below; do not infer untested landscape or permission-revocation behavior.

## Product intent snapshot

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
