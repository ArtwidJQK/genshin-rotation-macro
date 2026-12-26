# Genshin Rotation Macro

Android rotation editor and floating gesture controller for user-authored local sequences. **v0.4.0 (4) · DEVICE ACCEPTANCE PENDING** on vivo X200s. This branch is for debug testing only.

Open **Thư viện chuỗi** to create or edit steps, groups and paths. Use **Hiệu chỉnh** to arm real-screen placement. Switch to **Thử cử chỉ** before activating the overlay. Use Xong to save and Hủy to discard. The floating control starts compact. Tap its name for step skip and expanded controls. Stop prevents further commands. Android can finish a current stroke.

[One-install checklist](docs/TEST_PLAN.md) · [Engineering handoff](for-agent/CURRENT_STATUS.md). Export all saved rotations before replacing any debug build. Signing keys can differ.

## Hard safety & privacy boundaries

- No game-process memory access.
- No code injection, hooking, or modification of game files.
- No screen scraping, OCR, or UI-tree / window-content retrieval.
- No broad accessibility event subscriptions (`canPerformGestures="true"` only).
- No `INTERNET` permission; all rotation data stays local (`android:allowBackup="false"`).
- Never auto-resumes execution after crash, process death, screen lock, or service restart.

## Build & Download APK

- Pushes affecting Android source/build/workflow files run `gradle testDebugUnitTest assembleDebug` on GitHub Actions (docs-only pushes do not trigger CI).
- Redesign code pushes and manual `workflow_dispatch` builds and uploads a downloadable APK artifact (30-day retention).
- See [docs/RELEASE_GUIDE.md](docs/RELEASE_GUIDE.md) for mobile-friendly installation and signing instructions.

## Risk notice

Using automation with third-party games may violate their terms or trigger account enforcement. This project does not claim compatibility, undetectability, or account safety.

## Agent handoff & documentation

- [for-agent/README.md](for-agent/README.md) — handoff protocol
- [for-agent/CURRENT_STATUS.md](for-agent/CURRENT_STATUS.md) — authoritative current state
- [for-agent/CHANGELOG.md](for-agent/CHANGELOG.md) — project history
- [docs/TECHNICAL_SPEC.md](docs/TECHNICAL_SPEC.md) — architecture & v0.4 spec
- [docs/ROADMAP.md](docs/ROADMAP.md) — milestone status
- [docs/TEST_PLAN.md](docs/TEST_PLAN.md) — unit test & vivo X200s acceptance plan
- [docs/RELEASE_GUIDE.md](docs/RELEASE_GUIDE.md) — installation, signing & release guide
