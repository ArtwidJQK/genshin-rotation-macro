# Current Project Status

**Last updated:** 2026-12-24  
**Repository:** [ArtwidJQK/genshin-rotation-macro](https://github.com/ArtwidJQK/genshin-rotation-macro)  
**Current milestone:** P1 — App Shell & Floating Overlay  
**Overall status:** P0 COMPLETE / P1 IMPLEMENTED IN CODE; CI AND DEVICE VALIDATION PENDING

## Product intent snapshot

Build a local-first Android touch-rotation app with hybrid automatic execution and Pause / Resume / Skip / Stop controls. The app must not inspect game content or internals, read process memory, inject code or modify game files. See RULES.md.

## Verified repository state

P0 is complete: the user downloaded, installed and opened the debug APK on vivo X200s. The P0 placeholder screen was displayed.

P1 implementation has been committed in source:
- Compose home screen with overlay-permission explanation and explicit Settings handoff.
- Overlay foreground service using `TYPE_APPLICATION_OVERLAY`.
- Draggable expanded panel and minimized draggable bubble.
- Minimize, expand, Close, and notification Stop actions.
- Overlay window is non-focusable and non-touch-modal; touches outside its visible bounds are intended to pass through.
- Foreground service declares `specialUse` on API 34+ with a subtype describing the user-requested floating controls.

**Not yet verified:** GitHub Actions build for the P1 commit, runtime permission flow, overlay rendering/dragging, pass-through touch behavior, service lifecycle and vivo X200s compatibility.

## P0 evidence

- Latest checked P0 run: Android Build #15, run ID `51592542555`, commit `9903fe2d79454f65e417b4c387e091d680393244`, conclusion `success`.
- Latest checked P0 artifact: `genshin-rotation-macro-debug`, artifact ID `17771165961`, approximately 8.6 MB.
- User confirmed install and launch on vivo X200s.

## P1 files changed

- `app/src/main/java/com/artwidj/genshinmacro/MainActivity.kt`
- `app/src/main/java/com/artwidj/genshinmacro/OverlayService.kt` (new)
- `app/src/main/AndroidManifest.xml`
- `docs/TECHNICAL_SPEC.md`
- `docs/ROADMAP.md`
- `docs/TEST_PLAN.md`

## Implemented vs not implemented

| Capability | State |
|---|---|
| Android project skeleton and Compose activity | IMPLEMENTED |
| P0 cloud build, APK artifact, user install/launch | COMPLETE |
| P1 overlay permission onboarding | IMPLEMENTED; not device-tested |
| P1 foreground overlay service | IMPLEMENTED; CI/device verification pending |
| Draggable expanded panel and minimized bubble | IMPLEMENTED; device verification pending |
| Touch pass-through outside overlay bounds | CONFIGURED; device verification pending |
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

- [ ] GitHub Actions build passes for the P1 commit.
- [ ] User installs the new APK on vivo X200s.
- [ ] Overlay permission onboarding and return flow work.
- [ ] Panel appears, drags, minimizes, expands and closes.
- [ ] Notification Stop action works.
- [ ] Touches outside overlay bounds reach the underlying app.
- [ ] Permission revocation and service lifecycle fail safely.

## Scope boundary

P1 contains no AccessibilityService, gesture dispatch, TAP/HOLD execution, rotation editor or game-specific integration. Do not add these before P1 acceptance.

## Next action

Wait for the P1 GitHub Actions run. If it passes, guide the user to download the new artifact and execute the P1 device test checklist. Do not mark P1 complete based on CI alone.
