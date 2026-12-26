# Product & UX Specification — v0.4 Elegant Rotation Builder

**Status:** User-approved product direction; implementation not yet verified  
**Target device:** vivo X200s / Android  
**Platform:** Kotlin + Jetpack Compose  
**Design direction:** Elegant Liquid Glass

This is the product contract for the v0.4 redesign. It supersedes the old single-action-per-step interaction model where the requirements below conflict. It does not authorize weakening privacy, permission, or safety boundaries.

## 1. Product intent

Build a mobile-first visual rotation authoring tool. A user creates a rotation, places any number of touch points directly over the real foreground app, groups those points into editable steps, configures one or more actions per step, and runs the rotation for a selected number of loops or indefinitely.

The app must feel like a carefully art-directed premium mobile product. It must not look like generic AI-generated dashboard UI.

## 2. Confirmed product decisions

| Area | Decision |
|---|---|
| Builder structure | Hybrid: rotation overview + step workspace + detailed action editor |
| Calibration | Real-screen overlay, not a simulated phone/screen preview |
| Point management | Numbered markers; all markers can be shown together; select, drag, edit, duplicate, delete |
| Marker grouping | Free placement and placement inside a selected step; markers can move between steps |
| Step composition | A step contains multiple actions |
| Action ordering | Sequential, parallel, or mixed groups within a step |
| Looping | Fixed N loops or infinite; configurable interval between loops |
| Floating control | Compact Glass capsule by default; no automatic expansion when execution starts |
| Appearance | Elegant Liquid Glass; restrained pastel accents, depth, spacious layout, rounded geometry |
| Personalization | Curated theme/accent, glass opacity, animation intensity, light/dark appearance, optional haptics |
| Draft safety | Continuous draft save, Undo/Redo; explicit Done commits changes to the rotation |

## 3. Information architecture

### 3.1 Rotation overview

The overview must expose:
- Rotation name and description.
- Orientation/profile compatibility and validation state.
- Ordered step list with compact action summaries.
- Add, edit, duplicate, delete, reorder and move-step operations.
- Loop mode: fixed count or infinite.
- Inter-loop delay.
- Total estimated duration when determinable; clearly mark estimates when parallel or indefinite timing makes exact duration unavailable.
- Save/draft state and Undo/Redo.

The overview must remain usable with long rotations (at least 100 steps). Avoid rendering every editor expanded at once.

### 3.2 Step workspace

A step is a container of action groups:
- Sequential group: actions execute in order.
- Parallel group: actions begin together as one coordinated gesture group.
- Mixed composition: sequential groups can contain parallel action groups, followed by later sequential groups.

Users can add, remove, duplicate, reorder and edit groups/actions. The UI must make execution order and simultaneity visually unambiguous. Never imply that independent dispatchGesture calls are simultaneous.

### 3.3 Action editor

Each action has a stable ID and editable properties appropriate to its type:
- TAP: target point.
- HOLD: target point and hold duration.
- SWIPE / DRAG: start point, end/path points, duration.
- JOYSTICK: center/control point, direction vector or target position, hold duration; joystick must be represented as a path/stroke, not as a fake single tap.
- DELAY: duration in milliseconds; no coordinate.
- Future action types must be additive without corrupting existing saved rotations.

All numeric values require validation, sensible bounds, direct editing, and clear units. Coordinate values are normalized against the active calibrated viewport and must be editable precisely.

## 4. Real-screen calibration overlay

### 4.1 Core flow

1. User opens a rotation and enters Calibration.
2. App explains that Calibration temporarily places an interactive overlay above the foreground app.
3. User switches to the target app if required, then activates the full-screen calibration layer.
4. Tapping the real screen creates a numbered marker at the actual touch location.
5. Markers can be selected, dragged, re-numbered/reordered, duplicated, deleted, and assigned to a step/action.
6. Selecting a marker opens an elegant bottom sheet with exact X/Y values, action type, duration, delay, group, and step assignment.
7. Draft edits are saved continuously; Undo/Redo is available.
8. Done commits the draft to the rotation. Cancel restores the last committed state.

### 4.2 Marker behavior

- Every marker has a stable ID; display number is derived from current presentation order and must not be used as persistent identity.
- Show all markers at once by default, with clear numbered labels and touch targets large enough to select.
- Selected marker is emphasized; non-selected markers are subdued but remain visible.
- Dense marker sets need collision-aware labels, zoom/pan or a selectable marker list. Do not silently hide points.
- Dragging a marker updates normalized coordinates and displayed pixel coordinates immediately.
- Provide numeric X/Y entry for precision; dragging alone is insufficient.
- Free markers may remain unassigned. Show this state explicitly.
- Moving a marker between steps must preserve its stable ID and action configuration unless the user explicitly chooses to reset it.

### 4.3 Android implementation boundary

Use a dedicated, transparent, full-screen TYPE_APPLICATION_OVERLAY calibration window with an explicit touch-capture mode. During calibration it is expected to intercept touches; outside Calibration, preserve existing non-focusable/non-touch-modal floating controller behavior.

- Derive coordinates from actual pointer event raw screen coordinates and convert through the same viewport/inset normalization used by execution.
- Do not use MediaProjection, screenshots, OCR, image recognition, accessibility node/window-content retrieval, game memory or process inspection.
- Calibration overlay must have an unmistakable Exit/Done affordance and a fail-safe exit path.
- Hide, relocate, or temporarily disable the compact GRM bubble while calibration is active so it cannot cover the target app or markers.
- Prevent accidental dispatch of gameplay gestures while editing. Calibration taps create/edit markers only.
- Revalidate viewport dimensions, orientation and insets when entering and committing calibration.
- Test Android version and OriginOS behavior on vivo X200s. If the OS prevents safe full-screen overlay touch capture, report the limitation rather than falling back silently to a simulated preview.

## 5. Action execution semantics

### 5.1 Sequential

Actions execute one after another. Each action's completion and any configured delay are explicit. A delay is a first-class action/group or a clearly defined post-action delay; do not make delay semantics ambiguous.

### 5.2 Parallel

Parallel actions must be compiled into a coordinated multi-stroke gesture where the Android API supports it. Joystick movement is a timed path stroke; simultaneous button presses are separate strokes in the same gesture description where feasible.

- Do not dispatch parallel members as unrelated calls and label them simultaneous.
- Validate unsupported combinations before execution.
- Define group duration as the maximum required stroke duration, with explicit handling for shorter strokes.
- Account for Android AccessibilityService.dispatchGesture behavior: a new dispatch can cancel an in-progress gesture. Serialize top-level gesture groups and never overlap independent dispatch calls accidentally.
- Cancellation, pause, skip, stop and service disconnect must invalidate pending groups and prevent subsequent groups from starting.
- Gesture completion callback means Android completed dispatch, not that the target app accepted the input.

### 5.3 Joystick

Joystick is a continuous path/stroke, not a button tap. The editor must let users choose direction/target and duration. Support a small set of clear presets (cardinal/diagonal) plus custom direction where the UI can express it precisely. Do not promise analog game-state awareness; it is a user-authored touch path.

### 5.4 Loop engine

Rotation settings:
- Fixed loop count N (N >= 1, with a validated upper bound).
- Infinite loop until user Stop.
- Configurable inter-loop delay in milliseconds.
- Current loop / total loops progress for fixed mode; current loop / infinity for infinite mode.

Execution semantics:
- Start begins at loop 1, step 1.
- Pause preserves a deterministic resume point. Document whether an in-flight gesture group is retried or advanced; choose one behavior and test it.
- Skip advances exactly one defined unit (the current action group or step) and the UI must label which unit is being skipped.
- Stop cancels delays and prevents future groups/loops. Never auto-resume after process death, service restart, screen lock or unexpected disconnection.
- Infinite mode must have clear user control and a persistent emergency Stop path.
- Loop counters and state must be reflected in the compact overlay without forcing it to expand.

## 6. Data model and migration

The current v1 model is single-action-per-step (RotationStep owns one actionType, point, holdDurationMs, delayAfterMs). It cannot represent the approved product requirements.

Introduce a versioned v2 schema with stable IDs and explicit nested structure, conceptually:
- Rotation: metadata, orientation/profile reference, ordered steps, loop settings.
- Step: stable ID, label, ordered action groups.
- ActionGroup: stable ID, execution mode (SEQUENTIAL or PARALLEL), ordered actions.
- Action: stable ID, type, optional point/path, duration, delay/configuration.
- Calibration marker: stable ID, normalized point, optional step/group/action association, label/order metadata.

Exact Kotlin types are an implementation decision, but they must preserve the above semantics.

Migration requirements:
- Import existing v1 JSON without data loss.
- Convert each old RotationStep into one v2 step containing one sequential group with one action.
- Preserve rotation IDs, step IDs where possible, labels, points, orientation, hold durations and delays.
- Export/import round-trip v2.
- Reject malformed/unsupported schemas safely; never overwrite existing rotations on failed import.
- Add unit tests for v1 migration, v2 round-trip, duplicate IDs, bounds, empty groups, invalid parallel groups and loop validation.

## 7. UX and visual design system

### 7.1 Art direction

Elegant Liquid Glass: premium, calm, spacious, luminous and restrained. The interface should have depth and materiality without looking like a neon gaming dashboard or a generic AI-generated card collection.

Palette direction:
- Deep neutral/navy base with layered tonal surfaces.
- Soft ice blue, muted cyan, pale lavender and restrained pearl highlights.
- Accent colors are pale and low-saturation by default.
- Use stronger color only for active selection, execution state, warnings and destructive actions.
- Avoid rainbow gradients, excessive glow, saturated neon, uniform pill shapes and excessive card nesting.

### 7.2 Material and depth

- Layered translucent surfaces with controlled opacity and subtle tonal separation.
- Fine specular edge highlights, restrained inner/outer shadows and localized light.
- Real blur only when clipped to the actual surface and proven stable on OriginOS. Never reintroduce FLAG_BLUR_BEHIND or setBlurBehindRadius; previous implementation blurred the whole overlay window on vivo X200s.
- Create depth through elevation, gradients, border light, spacing and overlap—not by putting blur behind the entire screen.
- Large radius for major surfaces; smaller radii for controls; avoid making every element a capsule.

### 7.3 Motion language

Create one motion system and use it consistently:
- Shared-axis/container transforms for navigation and editor expansion.
- Spring-based but restrained motion for sheet opening, marker selection and draggable controls.
- Short press feedback, subtle scale/brightness response and haptics where enabled.
- Marker add/remove and reorder transitions with stable identity.
- Undo/Redo feedback and save-state transitions.
- Loading/progress/error states that communicate actual state, never decorative indefinite animation.
- Respect system Reduce Motion and user-selected Reduced/Normal/Expressive intensity.
- Animations must not delay access to Stop or essential controls.

### 7.4 Layout and accessibility

- Mobile-first for vivo X200s; support portrait and landscape.
- Respect safe drawing insets and cutouts.
- Prevent floating bubble from covering navigation, headings, primary buttons, text fields or touch targets. Prefer screen-aware docking/clamping and hide/reposition on conflicting routes.
- No clipped labels. Use adaptive wrapping or scrolling where appropriate.
- Maintain contrast, scalable text, minimum touch targets and clear focus/pressed/disabled states.
- Provide useful empty, error, loading, validation and unsaved-draft states.
- Keep the Compact Glass overlay compact at all times unless the user explicitly expands it.

### 7.5 Personalization

Provide a curated set of appearance controls:
- Light / dark / system appearance.
- A small selection of low-saturation accent palettes.
- Glass opacity with safe contrast bounds.
- Animation intensity: Reduced / Normal / Expressive.
- Optional haptic feedback.

Default theme must be excellent without configuration. Settings must not become a design-system playground.

## 8. Existing functionality to preserve

- Local-first storage; no network permission or remote rotation data.
- Existing overlay permission onboarding and foreground service behavior.
- Minimal gesture-only AccessibilityService: canPerformGestures=true, canRetrieveWindowContent=false, no broad event subscriptions.
- No game memory/process access, injection, hooking, game-file modification, OCR, screenshots, screen scraping or UI-tree inspection.
- Existing Stop/emergency-stop behavior and no automatic resume.
- Do not reintroduce window-level blur-behind.
- Keep existing P1 overlay touch pass-through behavior outside Calibration.

## 9. Delivery phases

Do not attempt a single high-risk rewrite. Use reviewable phases:

### V0.4-A — Product foundation and data migration
- Implement v2 domain models and v1-to-v2 migration.
- Add loop settings and validation.
- Add sequential/parallel action-group semantics and tests.
- Preserve old rotations and current execution behavior through migration.

### V0.4-B — Rotation and Step Builder
- Implement rotation overview, step workspace, group/action editing, reorder, duplicate, delete, undo/redo, draft/commit.
- Support at least 100 steps without UI degradation.
- Add accessibility and responsive-layout tests where feasible.

### V0.4-C — Real-screen calibration
- Implement full-screen touch-capture overlay and marker model.
- Support free placement, step placement, marker reassignment, all-marker view, drag, exact numeric editing, undo/redo and Done/Cancel.
- Hide/reposition GRM bubble during calibration.
- Verify raw-to-normalized coordinate mapping on vivo X200s; do not use a simulated screen as the primary picker.

### V0.4-D — Gesture compiler and execution
- Compile sequential and parallel groups into deterministic dispatch operations.
- Implement joystick path gestures and supported swipe/drag.
- Implement fixed/infinite loops and inter-loop delay.
- Add pause/resume/skip/stop race and cancellation tests.
- Keep emergency stop accessible.

### V0.4-E — Elegant Liquid Glass redesign
- Establish design tokens, surface primitives, typography, spacing, elevation, localized lighting and motion tokens.
- Redesign all app screens, editor, calibration controls and floating overlay as one coherent system.
- Fix bubble overlap, clipping, navigation and landscape behavior.
- Add curated personalization and reduced-motion support.
- Do not use decoration to obscure poor information hierarchy.

### V0.4-F — Device acceptance and release
- Run JVM tests, build and static checks.
- User tests on vivo X200s in portrait and landscape.
- Verify calibration against a controlled test target first.
- Test accessibility service lifecycle, screen lock, app switching, long-running loops, emergency stop and OriginOS battery behavior.
- Only mark complete with actual evidence. No public release or production signing without explicit user approval.

## 10. Acceptance criteria

The redesign is not accepted until all are true:

1. A user can create a rotation and add at least 100 steps without structural limitation.
2. A step can contain multiple sequential and parallel action groups.
3. TAP, HOLD, SWIPE/DRAG, JOYSTICK path and DELAY have explicit, validated semantics.
4. Existing v1 rotations migrate and remain editable.
5. User can choose fixed N loops or infinite and set inter-loop delay.
6. Current loop/total is visible in the compact floating control.
7. User can place points on the real foreground screen; no simulated phone frame is required for primary calibration.
8. All markers remain manageable, numbered, selectable and editable; exact numeric coordinate editing is available.
9. Markers can be free or assigned to steps and moved between steps without losing identity.
10. Calibration draft supports Undo/Redo, continuous draft save, Done and Cancel.
11. Parallel execution is implemented as coordinated multi-stroke gesture groups where supported, not fake concurrency.
12. Floating bubble does not cover critical navigation or editor controls.
13. All screens share the Elegant Liquid Glass design system with consistent motion and restrained pastel color.
14. No window-level blur-behind regression, no new data collection/network access, no relaxation of safety boundaries.
15. CI, unit tests and physical vivo X200s acceptance are reported separately and accurately.
