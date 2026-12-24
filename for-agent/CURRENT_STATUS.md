# Current Project Status

**Last updated:** 2026-12-24  
**Repository:** https://github.com/ArtwidJQK/genshin-rotation-macro  
**Current milestone:** P1 — App Shell & Floating Overlay  
**Overall status:** P0 COMPLETE / P1 CORE DEVICE CHECKS PASS; PERMISSION-REVOCATION AND LANDSCAPE CHECKS OPEN

## Current verified state

### P0 — COMPLETE
- Android project skeleton and Compose app build through GitHub Actions.
- User downloaded, installed and launched the APK on vivo X200s.

### P1 — implementation and core device checks

Implemented:
- Vietnamese dark-first Compose dashboard with restrained navy/cyan glass styling.
- Overlay permission onboarding and contextual show/stop control.
- Foreground overlay service using `TYPE_APPLICATION_OVERLAY`.
- Draggable expanded panel and 104×48dp GRM capsule.
- Minimize/restore, Close, notification Stop and touch pass-through.
- No AccessibilityService, gesture dispatch or macro execution in P1.

User-reported device PASS on vivo X200s:
1. App opens without crashing.
2. Floating panel can be shown and hidden.
3. Expanded panel and bubble can be dragged.
4. Minimize and tap-bubble-to-reopen work.
5. Close and notification Stop both stop the service.
6. Touches outside the overlay pass through to the underlying app.
7. The blur-removal build no longer causes the previously reported broad background blur; user confirmed it is visually acceptable.

Build evidence:
- Android Build #42, run ID `51614500413`, completed SUCCESS for blur-removal commit `7c13e09e9d2723ce90f3522213ff0b2c61823814`.
- This is push-triggered build validation, not evidence of a manual APK artifact upload.
- The user's device observations are user-reported, not independently instrumented.

### P1 — remaining device acceptance

Only these P1 device checks remain open:
- Revoke overlay permission while the service/panel is active; confirm the overlay disappears or is safely stopped, the app does not crash, and the dashboard reflects permission loss correctly. Re-grant permission and confirm the overlay can be started again.
- Test portrait and landscape orientation; confirm the dashboard and floating controls remain visible, correctly positioned, usable and do not overlap critical system UI. Return to portrait and confirm normal behavior.

Do not mark P1 complete until these two checks are reported PASS or a concrete defect is documented and fixed.

## Blur regression decision

- Do not reintroduce `FLAG_BLUR_BEHIND` or `setBlurBehindRadius` on the overlay window. They blurred content behind the whole window rather than only the panel surface.
- Keep the translucent navy gradient, fine border and elevation. Any future local blur must be clipped to the panel surface and separately tested on OriginOS.

## Build and batch workflow

- Pushes affecting Android source/build/workflow run Gradle validation; they do not upload an APK.
- Manual `workflow_dispatch` builds and uploads a uniquely named APK artifact with 30-day retention.
- Workflow behavior was validated: Build #29 push validation SUCCESS; Build #30 manual dispatch and artifact upload SUCCESS.
- Build #30 artifact: `genshin-rotation-macro-test-batch-run-30`, artifact ID `17774277449`, SHA-256 `9421f82a22f5dac3ce77b3d90b569e1f25290f6d72eccc8497253f6a144eecd8`.
- Build #42 is a later push validation and must not be described as a manual artifact run.

## Capability boundary

P1 contains no AccessibilityService, TAP/HOLD dispatcher, macro execution, rotation editor or game integration. Do not begin P2 until P1 acceptance is complete.

The product remains local-first. Do not inspect game content or internals, read process memory, inject code or modify game files. Do not claim the tool is safe, undetectable or permitted by HoYoverse; game use may carry account-enforcement risk.

## Environment constraints

- User develops from a vivo X200s using Android, Chrome and GitHub.
- Assume no functioning laptop or local Android Studio.
- Prefer GitHub Actions and mobile-browser instructions.

## Next action

Complete the two remaining P1 device checks: overlay permission revocation/re-grant lifecycle, then landscape orientation. Record results before changing milestone status.
