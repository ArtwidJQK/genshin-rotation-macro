# Roadmap

## P0 — Bootstrap
- [x] Android project skeleton
- [x] Compose placeholder home screen
- [x] GitHub Actions debug build workflow
- [x] Confirm successful cloud build and downloadable APK artifact
- [x] User installs and opens APK on vivo X200s

## P1 — App shell and floating overlay
- [x] Dark Liquid Glass-inspired dashboard source implementation
- [x] One contextual start/stop toggle and compact permission card
- [x] One-line permission/status pills with explicit no-wrap constraints
- [x] Dark glass floating panel with drag indicator and circular icon controls
- [x] 104×48dp capsule bubble with status dot
- [x] Translucent glass gradient and fine border without window-level blur
- [ ] GitHub Actions build validation for the blur-removal fix
- [ ] vivo X200s visual retest confirms sharp background behind panel and bubble
- [x] Vietnamese home-screen FE refresh committed (build/device validation pending)
- [x] Permission-missing primary action remains actionable and opens overlay settings
- [x] Dark glass panel and 104×48dp capsule bubble source implementation
- [x] Drag from non-interactive panel areas while preserving button interaction
- [ ] Verify dark Liquid Glass FE/UI and drag behavior on vivo X200s, including no background blur
- [x] Main screen explains the overlay permission and current feature boundary
- [x] Request overlay permission through Android Settings after explicit user action
- [x] Foreground service hosts a user-requested overlay
- [x] Draggable expanded panel and minimized bubble
- [x] Close overlay and stop foreground service
- [x] Restrict overlay touch handling to its own window bounds
- [x] Original P1 build succeeds on GitHub Actions
- [x] User confirms permission Granted, app launch without crash, and panel appearance on vivo X200s
- [x] Build portrait safe-inset source correction successfully on GitHub Actions
- [ ] Verify portrait safe-inset correction on vivo X200s
- [ ] User verifies remaining overlay interactions on vivo X200s
- [ ] Verify touches outside overlay pass through to the app underneath
- [ ] Verify permission revocation and app/service lifecycle behavior

P1 device observation: the user reports that portrait app text is partly obscured by the front camera/display cutout. MainActivity has been updated with Compose safeDrawingPadding(); the source correction builds successfully, but the corrected layout still requires device verification. Landscape remains untested.

P1 implementation note:
- The overlay service uses Android's `specialUse` foreground-service type on API 34+ because the overlay must remain available after the Activity leaves the foreground. The subtype is explicitly documented in the manifest. Play distribution would require separate foreground-service policy review.

## Build and test workflow
- [x] Keep push-triggered Gradle compilation validation for Android source/build/workflow changes on main; skip docs-only pushes
- [x] Make downloadable APK upload opt-in through manual workflow dispatch
- [x] Give each manual batch artifact a unique run-number-based name and 30-day retention
- [x] Validate push-validation behavior: Build #29 SUCCESS, no APK artifact uploaded
- [x] Validate manual-dispatch behavior: Build #30 SUCCESS, APK artifact uploaded (ID `17774277449`)
- [ ] Complete one consolidated P1 device-test batch on vivo X200s
- [ ] Phase B: configure GitHub Releases for selected builds after Phase A is validated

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
