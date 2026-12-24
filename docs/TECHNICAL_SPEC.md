# Technical Specification — v0.2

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
- Overlay: a dedicated foreground service hosting a WindowManager application-overlay window.
- Automation adapter: AccessibilityService gesture dispatcher (later milestone).

## P1 overlay design

- The app explains the permission before opening Android's overlay-permission Settings page.
- The user explicitly grants `SYSTEM_ALERT_WINDOW`; the app checks it with `Settings.canDrawOverlays()`.
- The user explicitly starts the overlay from the visible Activity.
- The overlay service uses `TYPE_APPLICATION_OVERLAY`, a non-focusable and non-touch-modal window, so it handles touches inside its own visible bounds while allowing touches outside those bounds to reach the underlying app.
- The dashboard uses a dark-first Liquid Glass-inspired visual system: deep navy ambient background, restrained cyan/teal accent, translucent glass cards, 1dp light specular borders, 24–28dp radii, and compact one-line pills.
- The dashboard exposes one contextual start/stop action reflecting the foreground overlay service state, plus a compact permission status row. If permission is absent, the action routes to Settings instead of attempting to create a window.
- The expanded panel uses a dark translucent surface, 27dp corners, a slim drag indicator, concise title/P1 status and circular minimize/close icon buttons. The minimized control is a 104×48dp capsule with a status dot and GRM label.
- On Android 12+ the overlay requests window blur-behind using `WindowManager.LayoutParams.FLAG_BLUR_BEHIND` / `setBlurBehindRadius`; a translucent dark gradient and specular border provide the fallback; if an OEM rejects the blur-behind window, the service retries attachment without blur. This is window backdrop blur, not a RenderEffect applied to the panel itself.
- All status chips and badges must remain on one line with explicit no-wrap constraints and adequate minimum width.
- The panel has a draggable header/content surface, a Minimize action, a Close action, and a compact draggable bubble that can be tapped to expand.
- A persistent notification exposes a Stop action. Stopping the service removes the overlay.
- Permission revocation or window attachment failure stops the service safely.
- No gesture dispatch or macro execution is present in P1.

### Foreground-service note

For API 34+, the service declares the `specialUse` foreground-service type, its required permission, and a service-level subtype explaining the user-requested floating control panel. This type is intended for valid use cases not covered by other types and may be reviewed under Google Play policy if the app is distributed through Play. Sideload build success does not establish Play approval.

## Rotation model

A rotation contains ordered steps. Each step contains one or more actions and a delay after completion.

Initial action types:
- TAP
- HOLD

Coordinates are normalized against a calibrated game viewport:

`xNormalized = x / viewportWidth`
`yNormalized = y / viewportHeight`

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
