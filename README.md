# Genshin Rotation Macro

Local-first Android application (Kotlin + Jetpack Compose) for authoring, calibrating, and executing user-configured on-screen TAP/HOLD touch sequences through a floating overlay and a minimal gesture-only `AccessibilityService`.

## Current status

**App version:** `0.2.0` (`versionCode = 2`)

- **P0 — Bootstrap:** COMPLETE (USER CONFIRMED on vivo X200s)
- **P1 — App Shell & Floating Overlay:** COMPLETE (USER CONFIRMED on vivo X200s)
- **P2 — Gesture Test Harness:** SOURCE IMPLEMENTED / BUILD VERIFIED (device test pending)
- **P3 — Hybrid Execution Engine:** SOURCE IMPLEMENTED / UNIT TESTED (10/10) / BUILD VERIFIED (device test pending)
- **P4 — Rotation Editor & Local Storage:** SOURCE IMPLEMENTED / UNIT TESTED (5/5) / BUILD VERIFIED (device test pending)
- **P5 — Coordinate Calibration:** SOURCE IMPLEMENTED / UNIT TESTED (3/3) / BUILD VERIFIED (device test pending)
- **P6 — vivo X200s Device Hardening:** SOURCE HARDENED (in-app checklist, lifecycle cleanup, orientation clamping) — physical device test matrix pending
- **P7 — Release Readiness:** SOURCE CONFIGURED (versioning, ProGuard rules, env-var signing config, optional unsigned release build, [release guide](docs/RELEASE_GUIDE.md)) — final release approval pending

**v0.4 (in progress):** V0.4-A data model and migration implemented; CI and device verification pending.

## Hard safety & privacy boundaries

- No game-process memory access.
- No code injection, hooking, or modification of game files.
- No screen scraping, OCR, or UI-tree / window-content retrieval.
- No broad accessibility event subscriptions (`canPerformGestures="true"` only).
- No `INTERNET` permission; all rotation data stays local (`android:allowBackup="false"`).
- Never auto-resumes execution after crash, process death, screen lock, or service restart.

## Build & Download APK

- Pushes affecting Android source/build/workflow files run `gradle testDebugUnitTest assembleDebug` on GitHub Actions (docs-only pushes do not trigger CI).
- Manual `workflow_dispatch` builds and uploads a downloadable APK artifact (30-day retention).
- See [docs/RELEASE_GUIDE.md](docs/RELEASE_GUIDE.md) for mobile-friendly installation and signing instructions.

## Risk notice

Using automation with third-party games may violate their terms or trigger account enforcement. This project does not claim compatibility, undetectability, or account safety.

## Agent handoff & documentation

- [for-agent/README.md](for-agent/README.md) — handoff protocol
- [for-agent/CURRENT_STATUS.md](for-agent/CURRENT_STATUS.md) — authoritative current state
- [for-agent/CHANGELOG.md](for-agent/CHANGELOG.md) — project history
- [docs/TECHNICAL_SPEC.md](docs/TECHNICAL_SPEC.md) — architecture & v0.3 spec
- [docs/ROADMAP.md](docs/ROADMAP.md) — milestone status
- [docs/TEST_PLAN.md](docs/TEST_PLAN.md) — unit test & vivo X200s acceptance plan
- [docs/RELEASE_GUIDE.md](docs/RELEASE_GUIDE.md) — installation, signing & release guide
