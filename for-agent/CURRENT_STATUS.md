# Current Project Status

**Last updated:** 2026-12-24  
**Repository:** [ArtwidJQK/genshin-rotation-macro](https://github.com/ArtwidJQK/genshin-rotation-macro)  
**Current milestone:** P0 — Bootstrap  
**Overall status:** IN PROGRESS  
**Build status:** UNKNOWN / AWAITING USER-REPORTED RESULT

## Product intent snapshot

Build a local-first Android touch-rotation app with hybrid automatic execution and Pause / Resume / Skip / Stop controls. The app must not inspect game content or internals, read process memory, inject code or modify game files. See RULES.md.

## Verified repository state

The root README now links directly to this handoff folder. The following files were added to the default branch during the initial bootstrap:
- Root Gradle project configuration and app module configuration.
- Minimal Android manifest.
- Minimal Jetpack Compose MainActivity placeholder.
- GitHub Actions workflow at `.github/workflows/android-build.yml`.
- Technical specification, roadmap and test plan.
- Agent handoff documentation in `for-agent/`.

The current MainActivity is only a P0 placeholder. Overlay, AccessibilityService gesture dispatch, rotation editor, execution engine, persistence and calibration are **not implemented**.

## P0 checklist

- [x] Android project skeleton committed.
- [x] Minimal Compose placeholder screen committed.
- [x] GitHub Actions debug-build workflow committed.
- [ ] First cloud build confirmed PASSED.
- [ ] APK artifact confirmed available.
- [ ] User downloads and installs APK on vivo X200s.
- [ ] User confirms app launches.

## Build evidence

The workflow was triggered after the bootstrap files were committed. The exact final run conclusion has not been verified in this handoff. Do not assume it passed or failed.

**Required next step:** User will provide the GitHub Actions result (status, error log or artifact availability). Inspect that evidence, diagnose if needed, and update this file and CHANGELOG.md. Do not proceed to P1 until P0 build/install gate is resolved unless the user explicitly authorizes otherwise.

## Implemented vs not implemented

| Capability | State |
|---|---|
| Android Gradle project skeleton | COMMITTED; build not yet confirmed |
| Compose placeholder activity | COMMITTED; runtime not device-tested |
| GitHub Actions workflow | COMMITTED; outcome pending confirmation |
| Floating overlay | NOT IMPLEMENTED |
| Accessibility gesture service | NOT IMPLEMENTED |
| TAP / HOLD dispatcher | NOT IMPLEMENTED |
| Hybrid state machine | SPECIFIED ONLY |
| Rotation editor | NOT IMPLEMENTED |
| Local rotation persistence | NOT IMPLEMENTED |
| Coordinate calibration | SPECIFIED ONLY |
| vivo X200s validation | NOT STARTED |

## Known environment constraints

- User develops from a vivo X200s phone using Chrome and GitHub.
- Assume no functioning laptop or local Android Studio.
- Prefer GitHub Actions for builds and browser-based instructions.

## Handoff instruction

Start by asking for or inspecting the latest Actions run evidence. If it failed, inspect the exact failing job/log and make the smallest fix. If it passed, confirm artifact availability and guide the user through downloading/installing it. Then update status and changelog before proposing P1.
