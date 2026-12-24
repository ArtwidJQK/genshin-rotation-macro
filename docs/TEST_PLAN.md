# Device & Automated Test Plan

## 1. Automated JVM unit tests (**VERIFIED — 18/18 PASSED**)

Verified in GitHub Actions Build #45 (`51621111527`) and Build #46 (`51621156929`) on commit `5fb691e`:

- `CalibrationModelsTest` (3/3 PASSED):
  - `normalize and denormalize round trip respects insets`
  - `out of bounds raw coordinates return null`
  - `validator detects missing orientation dimension and inset mismatch`
- `RotationStorageTest` (5/5 PASSED):
  - `json round trip preserves rotations and steps`
  - `rejects invalid json schema and out of bounds coordinates`
  - `local repository persists CRUD and rejects corrupt import safely`
  - `corrupted disk file is backed up with warning instead of crashing`
  - `import remaps duplicate ids without overwriting existing rotation`
- `ExecutionCoordinatorTest` (10/10 PASSED):
  - `completes all steps sequentially`
  - `prevents duplicate execution loops on concurrent start`
  - `pause during in-flight gesture cancels and resume retries same step`
  - `pause during post-step delay advances to next step on resume`
  - `skip while paused advances strictly one step`
  - `rapid double skip while running does not double skip`
  - `stop cancels pending execution and allows clean restart`
  - `service disconnect transitions active run to error without auto resume`
  - `blocks start when calibration mismatches`
  - `blocks start when service disconnected`

## 2. P1 — vivo X200s acceptance (**USER-REPORTED PASS — CLOSED**)

- [x] App launches without crashing.
- [x] Show/hide floating panel.
- [x] Drag expanded panel and minimized GRM capsule.
- [x] Minimize and tap capsule to restore.
- [x] Close button and notification Stop both stop the overlay service.
- [x] Touch outside overlay bounds passes through to underlying app.
- [x] Blur-removal build no longer causes broad background blur.
- [x] Overlay permission revocation and recovery.
- [x] Portrait/landscape orientation flow and return to portrait.

## 3. P2–P6 — vivo X200s device test checklist (**NOT VERIFIED — APK Build #46 ready**)

Install artifact **`genshin-rotation-macro-test-batch-run-46`** (`v0.2.0`) and verify in order:

### Regression (P1)
- [ ] Dashboard keeps dark Liquid Glass look; no broad background blur behind overlay.
- [ ] Drag, minimize/restore GRM capsule, Close, notification `Tắt bảng nổi`, and touch pass-through still work.

### P2 — Controlled Gesture Harness (test in-app ONLY, NOT in Genshin)
- [ ] Open **Thử cử chỉ (P2)**; read disclosure; tap **Bật dịch vụ Trợ năng** and enable manually in Android Settings.
- [ ] Return to app: status badge changes to **KẾT NỐI**.
- [ ] Tap **Thử TAP**: target counter increments by 1 and log shows `TAP OK (... ms)`.
- [ ] Tap **Thử HOLD**: target duration reads ~800 ms, counter increments, log shows `HOLD OK (... ms)`.
- [ ] Turn off AccessibilityService in Settings while returning to app: status updates to disconnected cleanly.
- [ ] Re-enable AccessibilityService: recovers cleanly without auto-running anything.

### P4 — Rotation Editor & Local Storage
- [ ] Create a new rotation with 3 steps (2 TAP, 1 HOLD) and save.
- [ ] Reorder steps (`↑` / `↓`), edit a step, duplicate rotation, and delete the duplicate.
- [ ] Force-close app from Recents and reopen: saved rotation persists.
- [ ] Export JSON → copy → Import JSON: imported copy gets new ID without overwriting original.
- [ ] Import invalid text (e.g. `abc`): rejected with error message; existing rotations untouched.

### P5 — Coordinate Calibration
- [ ] Open **Hiệu chỉnh tọa độ**: dimensions, orientation, and insets match vivo X200s.
- [ ] Toggle **Trừ tai thỏ & thanh hệ thống** and confirm values update.
- [ ] Save calibration profile for current orientation; badge shows **KHỚP**.
- [ ] Rotate phone: mismatch warning appears; starting from overlay in wrong orientation is blocked.
- [ ] Tap preview pad → verify normalized `(x, y)` and pixel preview → send point to step editor.

### P3 & P6 — Execution Engine & OriginOS Hardening
- [ ] From overlay panel, tap `▶` (Start) with a test rotation pointing at harmless empty space / test screen.
- [ ] Verify `❚❚` (Pause), `▶` (Resume), `⏭` (Skip advances 1 step), and `■` (Stop halts immediately).
- [ ] Verify notification action **`Dừng chuỗi`** halts execution while keeping panel open.
- [ ] Turn screen off during execution (or lock phone) and unlock: confirm execution does NOT auto-resume unexpectedly.
- [ ] Disable AccessibilityService mid-run: overlay moves to **Lỗi** state safely and stops without looping.
- [ ] Test switching apps and OriginOS battery restriction behavior; note any background kills in `CURRENT_STATUS.md`.
- [ ] Rotate portrait ↔ landscape while overlay is open: panel stays clamped inside visible screen bounds.
