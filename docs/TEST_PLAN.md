# Test Plan

## P0
- App installs and launches.
- Home screen renders without crash.
- GitHub Actions produces a debug APK artifact.
- User confirms launch on vivo X200s.

## P1 — App shell and overlay
- Overlay permission denied: app explains why permission is needed and remains usable.
- Permission grant: returning from Settings updates the permission status without restarting the app.
- Show panel: user action starts the foreground service and displays the panel.
- Drag header: panel moves and remains within the visible display bounds.
- Minimize: panel becomes a compact bubble.
- Expand: tapping the bubble restores the panel.
- Close: removes the overlay and stops the service.
- Notification Stop action: removes the overlay and stops the service.
- Touch outside overlay bounds: underlying app receives the touch.
- Permission revoked while app is running: app disables Show until permission is restored; service must stop safely if it next attempts to create a window.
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
