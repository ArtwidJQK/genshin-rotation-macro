# Roadmap

## P0 — Bootstrap
- [x] Android project skeleton
- [x] Compose placeholder home screen
- [x] GitHub Actions debug build workflow
- [x] Successful cloud build and downloadable APK artifact
- [x] User installs and opens APK on vivo X200s

## P1 — App shell and floating overlay

### Implementation
- [x] Vietnamese dark Liquid Glass-inspired dashboard and compact status/permission cards
- [x] Contextual show/stop control and overlay permission Settings handoff
- [x] Foreground service hosting a `TYPE_APPLICATION_OVERLAY` window
- [x] Draggable expanded panel and 104×48dp GRM capsule
- [x] Minimize, restore, Close and notification Stop actions
- [x] Non-focusable/non-touch-modal window behavior for touch pass-through
- [x] Translucent glass gradient and fine border without window-level blur

### Build and device validation
- [x] Android Build #42 push validation for blur-removal commit completed SUCCESS
- [x] User reports app launch and panel show/hide pass on vivo X200s
- [x] User reports panel and bubble dragging pass
- [x] User reports minimize/restore pass
- [x] User reports Close and notification Stop pass
- [x] User reports touch pass-through pass
- [x] User confirms broad background blur is resolved on the tested build
- [x] User reports overlay permission revocation/recovery test completed without issue
- [x] User reports portrait/landscape layout and overlay positioning are okay on vivo X200s, including return to portrait

**P1 EXIT: COMPLETE** — all listed implementation, CI and user-reported device acceptance checks are complete. This records the user's device report, not exhaustive compatibility certification.

Implementation note: the service uses Android's `specialUse` foreground-service type on API 34+ with a documented subtype. Play distribution requires a separate policy review.

## Build and test workflow
- [x] Push-triggered Gradle validation for Android source/build/workflow changes; docs-only pushes excluded
- [x] Manual workflow dispatch uploads a uniquely named APK artifact with 30-day retention
- [x] Build #29 push-validation behavior verified
- [x] Build #30 manual-dispatch APK artifact upload verified
- [ ] Phase B: configure GitHub Releases for selected builds after P1 acceptance

## P2 — Gesture test harness (design pending; implementation not authorized)
- [ ] Review and approve P2 scope, safety boundary and acceptance criteria with user
- [ ] Dedicated controlled test screen/app target
- [ ] Accessibility service with gesture capability only (`canPerformGestures=true`)
- [ ] TAP and HOLD dispatch
- [ ] Gesture result callbacks and failure handling
- [ ] No window-content retrieval, broad event subscriptions or game integration
- [ ] Validate only against a controlled test app before considering any game testing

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
- [ ] Vivo X200s overlay and AccessibilityService lifecycle
- [ ] Battery-management behavior
- [ ] Failure and emergency-stop tests

Game testing, if ever considered, remains subject to third-party game terms and account risk.
