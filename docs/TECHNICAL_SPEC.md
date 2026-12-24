# Technical Specification — v0.1

## Product

Android app for creating and executing user-authored screen-touch sequences through Android accessibility gesture APIs. Execution is planned in hybrid mode: automatic progression with Pause, Resume, Skip, and Stop controls.

## Non-goals

- No game memory/process access.
- No code injection or modification of game files.
- No screen scraping, OCR, or accessibility-window content retrieval.
- No server-side storage of rotations.

## Architecture

- Presentation: Jetpack Compose screens and floating controls.
- Domain: rotation models, validation, execution state machine.
- Data: local persistence and JSON import/export (later milestone).
- Automation adapter: AccessibilityService gesture dispatcher (later milestone).
- Overlay: compact draggable floating controller (later milestone).

## Rotation model

A rotation contains ordered steps. Each step contains one or more actions and a delay after completion.

Initial action types:
- TAP
- HOLD

Coordinates are normalized against a calibrated game viewport:
xNormalized = x / viewportWidth
yNormalized = y / viewportHeight

The calibration profile must record viewport dimensions, orientation, and relevant display insets. A mismatch must block execution or require recalibration.

## Hybrid execution states

IDLE -> PREPARING -> RUNNING
RUNNING -> PAUSED -> RUNNING
RUNNING -> STOPPED
PAUSED -> STOPPED
RUNNING -> COMPLETED

Rules:
- Only one execution loop may exist.
- Stop cancels pending work.
- Pause prevents the next step from starting.
- Skip advances exactly one step.
- Service disconnection is a fatal execution error.
- Never auto-resume after process or service restart.

## Safety and privacy

Accessibility permission is powerful. If implemented, the service must request only gesture dispatch capability; it must not request window-content retrieval or broad event subscriptions. Explain its purpose before directing the user to Settings. Provide a prominent emergency stop.

No network permission is required for macro execution. Rotation data remains local.

## Platform caveats

Android AccessibilityService.dispatchGesture is available from API 24 and requires the service metadata capability canPerformGestures. Gesture dispatch success does not guarantee the target app will interpret the input as intended. Test in a controlled app before any game testing.

Foreground-service behavior and overlay permission requirements vary by Android version and OEM. Validate on the target Vivo device.
