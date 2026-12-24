# Device Test Plan

## P1 — vivo X200s acceptance

### Already reported PASS by user
- [x] App launches without crashing.
- [x] Show/hide floating panel.
- [x] Drag expanded panel and minimized bubble.
- [x] Minimize, then tap bubble to restore.
- [x] Close button stops overlay service.
- [x] Foreground notification Stop action stops overlay service.
- [x] Touch outside overlay bounds reaches the underlying app.
- [x] Blur-removal build does not cause the previously reported broad background blur.
- [x] Overlay permission revocation/recovery test reported completed without issue.
- [x] Android Build #42 push validation completed SUCCESS for commit `7c13e09e9d2723ce90f3522213ff0b2c61823814`.

These are user-reported physical-device results. Build success is CI evidence only and is not a substitute for device acceptance.

### Orientation and safe layout — user-reported PASS
- [x] Portrait layout and safe placement.
- [x] Floating panel visibility and positioning.
- [x] Rotation to landscape while overlay is visible.
- [x] Dashboard and floating controls remain usable/on-screen.
- [x] Panel/bubble interaction and minimize/restore in the tested orientation flow.
- [x] Return to portrait and confirm normal operation.

The user summarized the complete orientation check as okay. Detailed sub-check results above reflect the checklist that was presented and the user's overall PASS response; no independent device telemetry was collected.

### P1 exit criteria
- [x] Permission revocation and re-grant lifecycle reported PASS.
- [x] Portrait/landscape layout and overlay behavior reported PASS.
- [x] No new orientation defect reported.
- [x] CURRENT_STATUS, CHANGELOG and ROADMAP updated in the same session; P1 marked complete.

## P2 controlled gesture harness — DESIGN PENDING; IMPLEMENTATION NOT AUTHORIZED
P1 acceptance is complete. Before implementation, present the P2 design, permission rationale, safety boundaries and acceptance criteria to the user for explicit approval. After approval:
- Use a dedicated controlled test screen/app.
- AccessibilityService must request gesture dispatch only (`canPerformGestures=true`).
- Do not retrieve window content, inspect game UI, subscribe to broad accessibility events, read process memory, inject code or modify game files.
- Test TAP/HOLD, callback results, cancellation and service lifecycle against the controlled target first.
