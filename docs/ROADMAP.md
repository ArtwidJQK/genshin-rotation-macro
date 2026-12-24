# Roadmap

## P0 — Bootstrap
- [x] Android project skeleton
- [x] Compose home screen
- [x] GitHub Actions debug build workflow
- [ ] Confirm first successful cloud build
- [ ] Install APK on Vivo X200s

## P1 — Overlay prototype
- [ ] Explain and request overlay permission
- [ ] Compact draggable overlay
- [ ] Foreground-service lifecycle review for target Android version
- [ ] Overlay does not intercept game touch outside its controls

## P2 — Gesture test harness
- [ ] Dedicated test screen/app target
- [ ] Accessibility service with gesture capability only
- [ ] TAP and HOLD
- [ ] Gesture result callbacks and failure handling
- [ ] No game integration in this phase

## P3 — Hybrid execution engine
- [ ] State machine
- [ ] Pause / Resume / Skip / Stop
- [ ] Cancellation and single-loop guarantees
- [ ] Unit tests for transitions and race conditions

## P4 — Rotation editor and local storage
- [ ] Create / edit / duplicate / delete rotations
- [ ] Ordered steps and delays
- [ ] Local persistence
- [ ] Import/export

## P5 — Coordinate calibration
- [ ] Normalized coordinates
- [ ] Viewport and orientation profile
- [ ] Recalibration warning
- [ ] Calibration test view

## P6 — Device validation
- [ ] Vivo X200s overlay behavior
- [ ] Accessibility service lifecycle
- [ ] Battery-management behavior
- [ ] Failure and emergency-stop tests

Game testing, if ever considered, remains subject to third-party game terms and account risk.
