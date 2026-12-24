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
- [x] Android Build #42 push validation completed SUCCESS for commit `7c13e09e9d2723ce90f3522213ff0b2c61823814`.

These are user-reported physical-device results. Build success is CI evidence only and is not a substitute for device acceptance.

### Remaining — permission revocation and recovery
1. Start the overlay and leave the floating panel visible.
2. Open Android Settings → Apps → Special app access → Display over other apps (wording may vary by OriginOS).
3. Disable this app's overlay permission.
4. Return to the app/launcher and observe the panel, notification and dashboard. Confirm there is no crash or persistent invalid “running” state.
5. Reopen the app and confirm it accurately reflects that permission is missing.
6. Re-grant overlay permission, return to the app and start the panel again.
7. Confirm the panel appears and Close/Stop still work.

Record any difference between expected and observed behavior. Do not assume Android/OEM automatically stops the service in a particular way.

### Remaining — orientation and safe layout
1. In portrait, inspect dashboard title, status card, permission card and footer; confirm none are obscured by the camera cutout or system bars.
2. Start the floating panel and inspect its position and controls.
3. Rotate to landscape while the panel is visible.
4. Confirm dashboard content and panel/bubble remain on-screen, controls remain tappable, and no critical content overlaps system UI.
5. Drag the panel and bubble in landscape; minimize and restore.
6. Return to portrait and confirm the overlay remains usable.

### P1 exit criteria
- [ ] Permission revocation and re-grant lifecycle passes without crash or stale UI state.
- [ ] Portrait/landscape layout and overlay behavior pass.
- [ ] Any discovered defects are fixed, built and retested.
- [ ] Update CURRENT_STATUS, CHANGELOG and ROADMAP in the same session before marking P1 complete.

## P2 controlled gesture harness — NOT AUTHORIZED YET
After P1 acceptance only:
- Use a dedicated controlled test screen/app.
- AccessibilityService must request gesture dispatch only (`canPerformGestures=true`).
- Do not retrieve window content, inspect game UI, subscribe to broad accessibility events, read process memory, inject code or modify game files.
- Test TAP/HOLD, callback results, cancellation and service lifecycle against the controlled target first.
