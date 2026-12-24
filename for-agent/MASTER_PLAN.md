# Master Plan — 0% to 100%

**Plan version:** 1.0  
**Status:** Proposed end-to-end delivery plan; only milestones evidenced in CURRENT_STATUS.md count as complete.

## Definition of the product

A local-first Android app for creating, calibrating and running user-authored screen-touch rotations. It runs an automatic sequence but leaves the user in control through a compact overlay with Pause, Resume, Skip and Stop.

This is a touch automation utility. It does not understand the game, inspect its screen, read its internal state or guarantee compatibility with any game.

## Completion standard (100%)

The project reaches 100% when all required milestones P0–P7 meet their exit criteria, the release candidate passes the test plan on the target vivo X200s, and the user explicitly accepts the release. A successful APK build alone is not 100%.

## Phase map

| Phase | Focus | Main purpose | Exit evidence |
|---|---|---|---|
| P0 | Bootstrap | Establish reproducible Android project and cloud build | CI debug build passes; APK artifact exists and is downloadable; user installs and opens it |
| P1 | App shell + overlay | Establish app navigation and safe floating control surface | Permission onboarding works; overlay appears, drags, and does not block unrelated touches; lifecycle tested |
| P2 | Gesture test harness | Prove Android gesture dispatch in a controlled environment | User explicitly enables service; TAP/HOLD tests pass in a dedicated test screen; failures are surfaced |
| P3 | Execution engine | Implement reliable hybrid rotation execution | State machine, cancellation, skip/pause semantics and race-condition tests pass |
| P4 | Rotation editor + storage | Let user author and manage rotations | Create/edit/duplicate/delete; ordered steps/delays; persistence and import/export tests pass |
| P5 | Coordinate calibration | Make coordinates resilient to screen/layout differences | Calibration workflow, normalized coordinates, viewport profile and mismatch blocking tested |
| P6 | Device hardening | Validate on the actual phone and Android/OEM lifecycle | Vivo X200s test matrix passes; battery/lifecycle interruptions and emergency stop validated |
| P7 | Release readiness | Package, document and hand over a usable build | Versioned APK, release notes, privacy/permission explanation, known-limitations list and user acceptance |

## P0 — Bootstrap and reproducible build

**Purpose:** Prove the repository can produce an installable Android package before adding complex features.

Tasks:
- Maintain valid Gradle settings, app module, manifest and minimal Compose activity.
- Maintain a GitHub Actions workflow for debug builds.
- Trigger a workflow from repository changes or manual dispatch.
- Inspect workflow result and logs.
- Download the APK artifact and install it on vivo X200s.
- Confirm the app launches.

Exit criteria:
- [ ] CI run status is PASSED.
- [ ] Debug APK artifact is present.
- [ ] User downloads and installs APK.
- [ ] User confirms app launches on vivo X200s.

Do not begin implementation of gesture automation in P0.

## P1 — App shell and floating overlay

**Purpose:** Establish the visible control surface and permission/lifecycle foundation without executing gestures.

Tasks:
- Implement app navigation and a clear onboarding screen.
- Explain overlay permission and why it is needed.
- Request overlay permission only after a user action.
- Implement a compact draggable overlay with placeholder controls.
- Ensure overlay controls are touchable while the rest of the game/app surface is not intercepted.
- Review foreground-service requirements for the selected Android target version; do not add a service type or permission speculatively.
- Handle overlay permission revoked, app background/foreground and service teardown.

Exit criteria:
- [ ] Overlay permission flow is clear and recoverable.
- [ ] Overlay can be shown, moved and dismissed.
- [ ] Touches outside controls pass through as intended.
- [ ] Lifecycle and permission-revocation tests pass.
- [ ] No gesture automation is enabled yet.

## P2 — Isolated gesture test harness

**Purpose:** Validate the platform input mechanism independently from the target game.

Tasks:
- Build a dedicated in-app test surface with clearly marked target zones and event feedback.
- Add an AccessibilityService whose declared capability is limited to gesture dispatch.
- Do not request window-content retrieval or broad accessibility event subscriptions.
- Explain the service's powerful permission and require explicit user enablement.
- Implement TAP and HOLD through dispatchGesture.
- Observe dispatch completion/cancellation and surface errors.
- Test service disconnect, permission revocation, rapid repeated requests and cancellation.

Exit criteria:
- [ ] Controlled test surface reliably registers expected tap/hold interactions.
- [ ] Dispatch callback success/failure is handled.
- [ ] Service disconnect stops execution safely.
- [ ] No game-specific behavior is involved.
- [ ] Permission/privacy explanation is reviewed.

## P3 — Hybrid execution engine

**Purpose:** Make sequence execution deterministic and user-controllable.

Tasks:
- Define immutable rotation/step/action models.
- Implement a single execution coordinator and explicit state machine:
  IDLE → PREPARING → RUNNING; RUNNING ↔ PAUSED; RUNNING/PAUSED → STOPPED; RUNNING → COMPLETED.
- Add Pause, Resume, Skip and Stop semantics.
- Ensure only one execution loop exists.
- Ensure Stop cancels pending delays and gestures.
- Pause prevents the next step from starting; define behavior for an in-flight gesture and test it.
- Skip advances exactly one step, never double-skips.
- Treat service disconnection and dispatch failure as explicit errors.
- Never resume automatically after process/service restart.

Exit criteria:
- [ ] Transition unit tests pass.
- [ ] Cancellation and race-condition tests pass.
- [ ] Pause/Resume/Skip/Stop behavior matches written spec.
- [ ] No duplicate loops or unintended restart observed.

## P4 — Rotation editor and local persistence

**Purpose:** Allow the user to create and maintain rotations without editing code.

Tasks:
- Create, rename, edit, duplicate and delete rotations.
- Add, reorder, edit and remove steps.
- Configure action type (TAP/HOLD), coordinates and delays.
- Validate required fields and reasonable bounds.
- Persist locally.
- Add versioned JSON import/export with schema validation and safe failure behavior.

Exit criteria:
- [ ] CRUD and reorder flows work.
- [ ] Data survives process/device restart.
- [ ] Invalid import is rejected without corrupting existing data.
- [ ] Export/import round-trip tests pass.

## P5 — Coordinate calibration

**Purpose:** Map user-selected screen positions to the actual usable app viewport.

Tasks:
- Capture coordinate input from a calibration screen/overlay controlled by the user.
- Store normalized x/W and y/H rather than relying only on raw pixels.
- Record viewport dimensions, orientation and relevant insets/profile metadata.
- Detect display, orientation or viewport mismatch.
- Block execution or require explicit recalibration when the profile is stale.
- Provide a visual test preview so the user can verify points.

Exit criteria:
- [ ] Normalization and conversion tests pass.
- [ ] Orientation/inset changes are detected.
- [ ] Stale calibration cannot silently execute.
- [ ] User can visually verify mapped points.

## P6 — vivo X200s device hardening

**Purpose:** Validate behavior under the real target device's Android and OEM lifecycle.

Tasks:
- Test overlay positioning and touch behavior.
- Test AccessibilityService enable/disable and disconnect.
- Test screen lock, app switching, rotation, display-size changes and low-memory conditions.
- Evaluate battery optimization/OEM background restrictions; document user-visible settings only when necessary.
- Verify emergency Stop remains accessible and safe.
- Test long sequences, delayed steps, cancellation and error recovery.

Exit criteria:
- [ ] Device test matrix is complete with recorded outcomes.
- [ ] No known critical lifecycle or emergency-stop defect remains.
- [ ] Known limitations are documented.
- [ ] User explicitly accepts device behavior.

## P7 — Release readiness and handoff

**Purpose:** Deliver a traceable, installable build with accurate limitations.

Tasks:
- Set app version and package metadata.
- Review manifest permissions and privacy footprint.
- Produce a release/debug artifact as appropriate; signing secrets must never be committed.
- Write installation/update instructions and release notes.
- Document tested Android/device versions and unsupported conditions.
- Confirm no accidental network/data collection has been introduced.
- Obtain user acceptance.

Exit criteria:
- [ ] Final CI build passes.
- [ ] APK artifact is accessible.
- [ ] Installation and launch verified by user.
- [ ] Documentation and known limitations are current.
- [ ] User accepts release.

## Cross-phase quality gates

Every phase must include:
- A written purpose and acceptance criteria.
- Small changes with reviewable commits.
- Tests appropriate to the risk.
- A clear distinction between implemented, tested and device-verified.
- Updated CURRENT_STATUS.md and CHANGELOG.md.
- No silent scope expansion.

## Risk register

| Risk | Why it matters | Mitigation |
|---|---|---|
| Game terms/account enforcement | Third-party game may prohibit automation | No safety guarantee; user owns decision; do not market as undetectable |
| Accessibility permission | Broad and sensitive Android capability | Minimal gesture-only service; clear disclosure; explicit enablement |
| Gesture delivery variability | Target app may ignore or interpret input differently | Controlled test harness first; no assumptions about game compatibility |
| OEM lifecycle/battery policy | Service/overlay may be stopped or restricted | Validate on vivo X200s; fail safe; never auto-resume |
| Coordinate drift | Resolution, insets or orientation changes alter target points | Normalized coordinates and calibration invalidation |
| Mobile-only development | No local IDE/device build workflow | Cloud CI, downloadable artifacts, browser-based repo workflow |
