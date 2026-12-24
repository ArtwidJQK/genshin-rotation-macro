# Test Plan

## Build and distribution procedure

- Push validation: changes to Android source/build files or the workflow on main run Gradle compilation validation. Documentation-only changes do not trigger a build. Push runs intentionally do not upload downloadable APK artifacts.
- Device-test batch: open Actions → Android Build → Run workflow on main. Wait for conclusion SUCCESS, then download the artifact named genshin-rotation-macro-test-batch-run-<run number>. Retention is 30 days.
- Use one manually dispatched APK for a consolidated device-test session. Record the workflow run URL, run number, commit SHA and artifact name with the results.
- Report PASS / FAIL / NOT TESTED for each applicable checklist item, with a short observation for each failure.
- Workflow validation evidence (2026-12-24): push Build #29 (run ID `51600337264`) SUCCESS with APK upload correctly skipped; manual Build #30 (run ID `51601174010`) SUCCESS with APK upload successful. Artifact: `genshin-rotation-macro-test-batch-run-30`, ID `17774277449`, SHA-256 `9421f82a22f5dac3ce77b3d90b569e1f25290f6d72eccc8497253f6a144eecd8`, expires 2027-01-23 14:08:15 UTC.


## P0
- App installs and launches.
- Home screen renders without crash.
- A manually dispatched GitHub Actions test batch produces a debug APK artifact.
- User confirms launch on vivo X200s.

## P1 — App shell and overlay
- Verify all user-facing app, overlay, bubble and notification text is Vietnamese.
- Revoke overlay permission: primary action remains enabled and opens the correct Android overlay-permission settings page; it must not attempt to create an overlay until permission is granted.
- Grant permission and return: status updates and primary action starts the floating panel.
- Verify the dark Liquid Glass dashboard, typography, safe insets, scrolling and landscape layout. Check legibility/contrast on the dark glass surfaces.
- Verify dark translucent panel, blur-behind when supported, translucent fallback, fine border and entrance animation on vivo X200s; confirm no visible stutter.
- Verify the 104×48dp capsule bubble is easy to see, drag and tap.
- Drag from handle, title and blank panel area; verify circular Minimize and Close icon buttons remain clickable.
- Verify touch pass-through, minimize/expand, Close and notification Stop.

## P1 — App shell and overlay
- User-reported on vivo X200s: permission Granted; app launches without crash; expanded panel appears; panel can be shown and hidden; OriginOS indicates an active background service.
- User-reported issue: portrait app text is partly obscured by the front camera/display cutout; landscape not tested.
- MainActivity applies `safeDrawingPadding()` to avoid unsafe display areas. Android Build #19 passed for the source correction; verify the corrected layout using the selected manual batch APK.
- Overlay permission denied: app explains why permission is needed and remains usable.
- Permission grant: returning from Settings updates the permission status without restarting the app.
- Show panel: user action starts the foreground service and displays the panel.
- Drag handle/title/blank panel area: panel moves and remains within the visible display bounds. (Pending device verification.)
- Minimize: panel becomes a compact bubble. (Pending device verification.)
- Expand: tapping the bubble restores the panel. (Pending device verification.)
- Close: removes the overlay and stops the service.
- Notification Stop action: removes the overlay and stops the service.
- Touch outside overlay bounds: underlying app receives the touch.
- Permission revoked while app is running: app keeps the contextual action available and routes to overlay-permission Settings; it must not attempt to create an overlay until permission is restored; service must stop safely if it next attempts to create a window.
- Repeated Show taps: no duplicate overlay windows or crash.
- App process/service lifecycle: no automatic restart or hidden overlay after process death.

## P2
- Accessibility service disabled: execution cannot start.
- Service enabled: test harness receives a configured tap.
- Invalid coordinates are rejected.
- Gesture callback failure is surfaced.
- Service interruption cancels the run.

## P3
- Pause prevents next step.
- Resume continues from the defined current step.
- Skip advances once.
- Stop cancels pending delays and prevents further gestures.
- Repeated Start cannot create concurrent execution loops.

## Device matrix
- Primary: Vivo X200s.
- Record Android version, OriginOS version, display resolution, refresh rate, orientation, and battery settings for each test run.

Do not use a live game account as the first gesture test target.
