# v0.4.2 (6) · redesign/v0.4-elegant-builder

**DEVICE ACCEPTANCE PENDING** on vivo X200s / OriginOS. Use the [one-install plan](../docs/TEST_PLAN.md) only after checking that the Android Build artifact is from the intended commit. Debug keys can differ. Export all rotations outside the app before any uninstall.

## v0.4.2 · named multi-action steps and Ocean Glass
- User asked for named character steps (Mavuika, Bennett, Xilonen, Citlali), multiple actions per step, repeat counts, simultaneous placement, animated selected marker and elegant blue ocean visual treatment.
- Floating capture now defaults to adding subsequent points to the same named step. + Bước starts a new named step; select step/group chips to add or edit. New groups and steps materialize only on the first point. Sequential groups support per-action repeat ×1–20; parallel groups dispatch all strokes in one batch (no independent repeat or post-delay). Per-action start offset 0–5000 ms allows e.g. TAP during an active HOLD, batch latest end ≤60s. Android may complete the accepted batch after Stop, including delayed starts; no further batch is dispatched. Conversion to simultaneous explicitly removes post-delays; repeated actions must remain sequential. Hand-through keeps the current step, group and placement settings.
- Schema v3 preserves repeat counts, accepts v1/v2 with default ×1 and backs up migrated stored data. Mavuika sample is an explicit, non-overwriting import: 16 steps, 17 actions, original coordinates/delays and HOLD timings. No automatic execution or new permissions.
- Ocean Glass: blue gradients, moving caustic curves, horizon silhouettes, virtual drizzle and mist particles on main screens; translucent glass cards, press motion, marker halo/pulse and depth. No real weather simulation, full-screen game blur or 3D engine. Motion-off respected.
- Added six named-step/repeat/parallel/overlap/sample migration tests. **Build #52 SUCCESS: 48/48 JVM tests passed, 0 failed, Android debug compile and packaging passed.** [Run](https://github.com/ArtwidJQK/genshin-rotation-macro/actions/runs/52017289580) · [APK ZIP](https://github.com/ArtwidJQK/genshin-rotation-macro/actions/runs/52017289580/artifacts/17938353208), head 908611b7dec373aeddd4af711d523d600f99dfa9. Physical device UX and Android touch timing acceptance pending. Main unchanged.

## v0.4.1 · quick setup UX
- Build #48 (v0.4.0, f9577ea) passed 41/41 JVM tests and generated an APK. Physical feedback: playback worked, but creating/editing was cumbersome and placement required revisiting the app.
- New direct entry from expanded floating controller: Đặt điểm and + Chuỗi. Quick placement adds a runnable sequential step per tap, including repeated positions; TAP/HOLD and post-delay defaults can be chosen.
- Thao tác tay suspends touch capture, restores the compact controller, and retains the draft. Its pencil resumes placement. Xong commits, Hủy discards; playback is blocked while a placement draft is open. No screen inspection or auto-dispatch added.
- CI Build #49 SUCCESS: 42/42 JVM tests passed, debug APK uploaded for commit 256593ef828c8adddf5d32a4d7958431b446ea71. [Run](https://github.com/ArtwidJQK/genshin-rotation-macro/actions/runs/52004401621) · [APK ZIP](https://github.com/ArtwidJQK/genshin-rotation-macro/actions/runs/52004401621/artifacts/17932953952). Real-device acceptance pending. Focus on the new quick placement and multi-screen editing path, portrait/landscape and safe exit. Main unchanged.

## Baseline and delivery

The starting tip was 337f3c9, five commits ahead of main and one behind. The main-only merge 1b5c31e had no file delta from the merge base. No integration was needed. The GitHub job log for [Build 47](https://github.com/ArtwidJQK/genshin-rotation-macro/actions/runs/51993413810) contained 26 passing tests on d1aa536. The later tip only recorded evidence.

The owner authorized A through F together, superseding earlier requests to wait between phases. The [approved product spec](../docs/PRODUCT_UX_SPEC_v0.4.md) supersedes the historical single-action and simulated picker plans. Main and release signing remain untouched.

| Phase | Implementation | Evidence and remaining checks |
|---|---|---|
| A · 0a64a36 | RotationModels, RotationJsonCodec, LocalRotationRepository | SchemaV2Test and RotationStorageTest cover v1/v2, malformed values, bounds, backup, CRUD and interrupted temporary writes. Confirm device upgrade. |
| B · 0a994b5 | RotationListScreen, RotationEditorScreen, Editing, Draft | EditingTest covers 100 steps, stable IDs, conversions, bounded undo, branching and stale draft protection. Verify keyboard, scrolling and actual process recovery. |
| C · 308ebcc | CalibrationScreen, CalibrationLayer, Markers, CalibrationModels, ViewportHelper, OverlayService | MarkerTest and CalibrationModelsTest cover identity, free paths, coordinates, insets and mismatch. Verify touch capture/release and display offsets in both orientations. |
| D · d9ef12e | Compiler, ExecutionCoordinator, ExecutionState, AccessibilityGestureDispatcher, GestureAccessibilityService | ExecutionCoordinatorTest covers fake dispatch, batch timing, controls, loops and disconnection. Verify Android delivery, active-stroke behavior and interruption. |
| E · aa420bc | Theme, GlassComponents, DashboardScreen, MainActivity, OverlayService | Source and build checks. Physical interaction, contrast, motion, large type and bubble placement still need review. |
| F · 8cb0d5c and review commits | HardeningInfoScreen, GestureTestScreen, tools/check-debug.sh, docs | Test report and packaged permissions checked separately. No running emulator or device. No release. |

## Verification

JDK 17, Gradle 8.9 and Android SDK 35 were installed in the workspace. The first build required proxy configuration, the full JDK for jlink and the environment trust store. A missing dashboard import and lint findings were corrected. Run `gradle testDebugUnitTest assembleDebug lintDebug` then `tools/check-debug.sh` with ANDROID_HOME set. The repository workflow runs JVM checks and assembleDebug on redesign source pushes and uploads a test-batch ZIP. Verify each final SHA in GitHub Actions. A green check on an earlier commit is insufficient.

Local JVM XML reports show 41 passed, zero skipped or failed (10 schema, 5 storage, 4 editing, 3 viewport, 2 marker and 17 engine). Debug build and packaged capability check passed. No new Gradle dependencies. No runtime permission additions. ADB listed no devices and the host had no KVM acceleration.

## Review and limitations

- The review identified coercive legacy parsing, out-of-window endpoint mapping, old cancellation callbacks, a scrollable exit row and stale draft collision risk. The fixes include bounded coordinates, detached request isolation, pinned exits, stale-write checks and extra regression tests.
- Android can finish an accepted stroke. Explicit Resume retries an interrupted gesture, consuming an interrupted wait. Skip removes one step, unavailable during loop intervals. Stop, disconnection, configuration changes and screen lock do not auto-resume.
- The controller and dashboard provide Stop. Notification actions depend on OS visibility. Android 13+ may hide foreground notifications in the drawer. No notification permission was added. Check OriginOS battery and overlay restrictions before long loops.
- Paths are indivisible when assigning markers. Free paths never execute. Draft history is in memory. Reopen the same workspace to recover a flushed snapshot. Calibration and rotation are separate atomic files. Read [technical details](../docs/TECHNICAL_SPEC.md) before changing their commit order.
- Emulated optical depth uses color and elevation only. No window blur. No inspection of target content. Game terms and enforcement risk remain with the user.

## Candidate local gate

**AUTOMATED TEST VERIFIED** 41/41. **BUILD VERIFIED** debug and lintDebug successful, 0 errors and 4 warnings (three dependency updates available and a tools constructor suggestion for the programmatically created capsule). Local signed debug APK 10,264,122 bytes. No emulator verification. Final Actions evidence belongs to the run for this source commit, separate from local verification.
