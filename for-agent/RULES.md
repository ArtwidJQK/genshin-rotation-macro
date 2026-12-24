# Agent Rules and Operating Contract

## 1. Product intent

Build an Android application that lets the user author and run their own on-screen touch sequences while another app is in the foreground. Intended interaction mode is **hybrid**: automatic step progression with user controls for Pause, Resume, Skip and Stop.

The project is currently a prototype. Do not imply that any unimplemented capability exists.

## 2. Hard boundaries

The implementation must not:
- Read or inspect the game process, memory, files, network traffic or internal state.
- Inject code into, modify, hook or patch the game.
- Use OCR, screen scraping, image recognition or accessibility window-content retrieval to make gameplay decisions.
- Claim that automation is undetectable, permitted by the game publisher, or safe from account enforcement.
- Send rotation data to a server. Rotation data is local by default.
- Start or resume automation unexpectedly after a process/service restart.

Use only user-authored coordinates and actions. Android accessibility gesture dispatch is a planned input mechanism, not permission to inspect app content.

## 3. User and environment

- User's primary device: vivo X200s, Android.
- Development workflow: mobile-only. User has a phone, Chrome and GitHub access; do not assume a working laptop or local Android Studio.
- Prefer GitHub Actions for cloud builds and provide clear browser-based steps.
- The user is the product owner and final decision-maker. Do not make high-impact scope, policy, privacy or risk decisions on the user's behalf.
- Explain technical choices in clear language. Give the point first, then evidence, trade-offs and next action.

## 4. Engineering rules

- Kotlin + Jetpack Compose; preserve the existing Gradle/Android project unless a verified issue requires change.
- Keep architecture separable: UI, domain/state machine, local data, overlay, and gesture adapter.
- Make small, reviewable changes. Avoid broad rewrites.
- Do not add dependencies, permissions, services or network access without a concrete requirement.
- Keep secrets, signing keys and credentials out of source control and logs.
- Prefer deterministic behavior and explicit failure states.
- Validate inputs and bound delays/coordinates to prevent accidental runaway execution.
- Add unit tests for domain logic and state transitions before wiring real gesture dispatch.
- Keep accessibility service scope minimal: gesture capability only; no window-content retrieval or broad event subscriptions.
- Explain permission purpose before sending the user to Android Settings. Permission must be explicitly enabled by the user.
- Provide a prominent Stop/emergency-stop path. Stop must cancel pending work.
- Handle service disconnect, dispatch failure, app backgrounding, orientation/display changes and lifecycle interruptions explicitly.
- Never auto-resume after crash, process death, service restart or device reboot.

## 5. Mobile-first collaboration protocol

For every task:
1. Inspect current repository files and recent commit state first.
2. Read relevant specs and current status.
3. State the proposed scope and acceptance criteria before non-trivial edits.
4. Change only files required for the current milestone.
5. Run available static checks/tests/builds. If unable to run one, state that explicitly.
6. Inspect the resulting diff or fetch the changed files to verify the saved content.
7. Update `for-agent/CURRENT_STATUS.md` and append to `for-agent/CHANGELOG.md` in the same session.
8. Update `docs/ROADMAP.md`, `docs/TECHNICAL_SPEC.md` and/or test plan when their facts change.
9. Report commit(s), files changed, checks actually run, outcomes, unresolved risks and the next action.

Never call a build successful merely because a workflow was created or queued. Distinguish:
- NOT RUN
- QUEUED / IN PROGRESS
- PASSED
- FAILED
- BLOCKED

## 6. Phase discipline

- Follow the phase order in MASTER_PLAN.md.
- Do not implement P1+ while P0's first build is unverified unless the user explicitly authorizes a parallel task.
- P2 gesture testing must first use a controlled test target, not Genshin.
- Do not integrate real game-specific profiles or recommend account-risky testing without explicit discussion and user approval.
- A phase is complete only when its exit criteria are evidenced, not when its code merely exists.

## 7. Decision and communication rules

Classify important statements as:
- VERIFIED — directly confirmed by code, test output, device observation or authoritative source.
- INFERRED — reasoned from evidence, not directly confirmed.
- PROPOSED — a design recommendation awaiting approval.
- UNKNOWN / BLOCKED — insufficient evidence or an external dependency.

Ask the user before:
- Expanding beyond the stated app purpose.
- Adding data collection, analytics, accounts, cloud sync or network features.
- Changing the automation mode or permission model.
- Accepting additional game-account, privacy or security risk.

Do not hide failed checks. Do not fabricate test results, device compatibility, legal conclusions or publisher policy interpretations.
