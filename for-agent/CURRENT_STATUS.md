# Current Project Status

**Last updated:** 2026-12-24  
**Repository:** [ArtwidJQK/genshin-rotation-macro](https://github.com/ArtwidJQK/genshin-rotation-macro)  
**Current milestone:** P1 — App Shell & Floating Overlay  
**Overall status:** P0 COMPLETE / P1 BUILD VERIFIED; PARTIAL DEVICE TEST PASSED; CUTOUT FIX BUILD PENDING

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
- MainActivity now applies Compose `safeDrawingPadding()` to keep app content within safe drawing insets; this cutout-layout correction is awaiting a new build and device verification.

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
| Portrait safe-inset correction | CODE UPDATED; BUILD/DEVICE TEST PENDING |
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
- [ ] Portrait safe-inset correction is built and verified.
- [ ] Landscape layout is tested.

## Scope boundary

P1 contains no AccessibilityService, gesture dispatch, TAP/HOLD execution, rotation editor or game-specific integration. Do not add these before P1 acceptance.

## Next action

Build the safe-inset correction, then have the user verify portrait text placement and complete the remaining P1 overlay interaction tests. Do not mark P1 complete until acceptance criteria are met.
