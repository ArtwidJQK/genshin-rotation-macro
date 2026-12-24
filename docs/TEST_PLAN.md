# Test Plan

## P0
- App installs and launches.
- Home screen renders without crash.
- GitHub Actions produces a debug APK artifact.

## P1
- Overlay permission denied: app explains and remains usable.
- Overlay permission granted: overlay appears.
- Overlay can be moved and dismissed.
- Overlay controls do not accidentally block unrelated screen regions.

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
