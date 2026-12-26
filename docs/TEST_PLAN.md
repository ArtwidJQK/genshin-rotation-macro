# v0.4.2 device check (addendum)
- Export existing rotations first; install the CI artifact for v0.4.2. Check existing v2 data survives migration and no auto-play.
- Open floating + Chuỗi, name the first step Mavuika, place E; + Bước, name Bennett, place Q; + Bước, name Xilonen, place E and TAP ×2. Add Citlali with E then Q. Verify action order, counts, names, and exact coordinates after reopening. Repeat delay applies per repetition.
- Create a ∥ group with TAP and HOLD at different positions. Use Gesture Test to confirm both start together and HOLD continues after TAP ends. Set TAP start to +250 ms and confirm it begins during HOLD; test Stop (Android can finish an accepted batch, including delayed starts, but no subsequent batch runs). Repeat must be in a sequential group. Confirm Stop and pause/resume remain safe.
- Thao tác tay, move to another screen, resume with pencil; verify selected step/group/settings retained. Check marker halo, overlapping markers, dock top/bottom, keyboard and reduced motion.
- Import Mavuika from the sample card, compare its 16 steps/17 actions and delays against the original export. Existing rotations unchanged; calibration is still required.
- Observe ocean theme in both app and floating capture, with motion off and on; verify legible controls and no background blur. Check actual Android performance on vivo.

# v0.4 acceptance · vivo X200s / OriginOS

**DEVICE ACCEPTANCE PENDING**. Use one debug build. Record SHA, Android and OriginOS versions, font and display scale, orientation, actual result and reproduction steps. Stop at any unexpected dispatch or data loss. Disable the gesture service through Android Settings if controls become unavailable. Start on the controlled **Thử cử chỉ** screen. Keep all test coordinates inside its targets. No third-party app is needed.

## Critical preparation

1. **Install and launch**. Export all rotations and save the JSON outside the app before attempting installation. Sign into GitHub in Chrome, open the candidate run, download its test-batch artifact, extract the ZIP and open app-debug.apk. A different debug certificate may require uninstalling the previous build, which erases local data. Only uninstall after checking the backup. Expect v0.4.1, idle, no unexpected overlay, no automated touches.
2. **Migration**. On a same-key upgrade compare legacy names, labels, orientation, coordinates, HOLD and delay values with the export. Otherwise import the v1 export in the library. Expect one sequential group per old step and v2 re-export. Import twice and try malformed JSON. Expect distinct copies and no changes from rejected input. A fresh import cannot prove in-place upgrade.
3. **Builder**. Create a portrait rotation. Rename, describe, add steps, duplicate, reorder, edit, remove, save. Duplicate the rotation, select it and delete only the duplicate. Expect original timing and order to survive reopening. Try a 100-step import and scroll to the last step.
4. **Actions**. Add all six kinds. Set durations, post-delays, endpoints and intermediate points. Duplicate and reorder actions and groups. Expect simultaneous rows to share a start time, sequential rows to advance time, invalid bounds and parallel DELAY or nonzero post-delay to be rejected.
5. **Draft and history**. Undo, redo, undo then edit. Expect redo to clear. Wait for “Đã lưu nháp”, force-stop, reopen the same rotation (Tạo mới for a new draft). Expect the draft back. Hủy nháp retains the last commit. Xong commits and selects the rotation.
6. **Activate calibration**. First enable the gesture service manually from Thử cử chỉ after reading its disclosure. From the editor choose Đặt điểm trên màn hình, grant overlay permission if needed and open the placement button. Switch to the in-app test region. Before activation, only the small button accepts overlay touches. Tap Đặt điểm. Expect the bubble hidden and no target counter increment from calibration touches. Hold the activation button to exit before capture, or use Tắt bảng nổi in the notification during capture.
7. **Markers**. Place free and group points on the test zones. Select overlapping numbers from the list. Drag, edit X/Y, move the sheet, duplicate, move between groups, reorder, undo and redo. Check pixels at center and near safe edges. A path moves as one action. Hủy restores the commit. Repeat and choose Xong. Expect matching profile, stored positions and no remaining interception.

## Quick placement regression (v0.4.1)

- On the controlled Thử cử chỉ screen with overlay running and idle, tap its name to expand. Tap + Chuỗi; expect capture to open directly without using the main app. Tap three points (including twice at the same location); expect three ordered runnable steps, no touch delivered below. Choose Đặt HOLD; set duration and delay defaults via Chi tiết, then add one.
- Tap Thao tác tay: expect the compact controller and ordinary touch pass-through. Interact manually with the controlled screen, tap pencil to resume, and verify the same four markers remain. Add another step. While draft is pending, old rotation must not start.
- Switch to Sửa điểm; select or drag a marker and refine timing. Switch back to Đặt TAP to append rather than moving a marker. Xong should commit/select the new rotation and restore ordinary compact playback; Hủy must discard changes and restore the previous committed rotation. Orientation mismatch/permission revocation must never leave capture active.

## Critical dispatch and stop

8. **Controlled target**. On Thử cử chỉ keep both targets fully visible. Try TAP then HOLD. Expect one tap and one hold near 800 ms and matching callback logs. Do not continue on offset. Move the controller clear of these targets. Check Stop and the notification before loops. Android may finish an already submitted gesture.
9. **Sequential and parallel**. Try Thử đồng thời. Expect both zones to react in one gesture. Create a saved test rotation with the calibrated targets, a sequential pair separated by 500 ms, a parallel pair, then a delay. Reopen the same test screen at the same scroll position. Start from the floating panel. Expect separate then overlapping contacts and no extra actions.
10. **Paths**. Keep short SWIPE, DRAG and JOYSTICK paths inside the test zone. Inspect movement using Android developer pointer location if available. Expect continuous travel in the configured direction for the chosen stroke duration. Try diagonal preset and custom target. Android completion alone does not prove target behavior.
11. **Loops**. Run twice with 1000 ms between passes. Expect 1/2, 2/2 and no trailing interval. Then run infinite with a long interval and stop after two passes. Expect n/∞, no restart and no new dispatch after Stop.
12. **Transport**. Pause in a post-delay, resume, then pause during a long stroke. Expect the interrupted wait consumed and an interrupted gesture retried on explicit resume. Expand manually and skip one step while paused and running. Expect one step skipped, no earlier group replay. Stop during an interval, then explicitly restart at 1/1 or 1/N.
13. **Emergency stop**. Test ■, Dừng chuỗi and Tắt bảng nổi separately during a slow infinite test. Expect no later groups. The last action also removes the overlay. Verify notification availability in OriginOS before relying on that path.
14. **Compact controller**. Start compact, drag its name, expand by tapping it, minimize and restore. Expect short name, status, progress, Pause/Resume and Stop without auto-expansion. Touch outside passes through. Enter editing and expect playback stopped and the controller hidden.

## Lifecycle and design

15. **Rotation**. Rotate during calibration and playback. Expect capture to close with draft retained and playback to stop. A mismatched profile blocks Start. Repeat calibration in landscape with cutout on each side. Check clamping and inset toggle on Android 11+.
16. **Permission**. Revoke overlay access while armed and while running. Expect safe teardown, no automatic restart on restoration. Revoke accessibility mid-run. Expect error and no restart on reconnection.
17. **Background**. Switch apps only while idle or waiting in a long delay, lock and unlock, force-stop, and check battery restrictions. Expect no autonomous restart. Run a longer test confined to the controlled screen and watch for thermal issues or missed stops.
18. **Appearance**. Cycle light, dark and system, three accents, opacity endpoints, motion intensities and haptics. Reopen app and overlay. Expect persistence, readable text and system vibration preferences honored.
19. **Usability**. Try larger fonts, TalkBack, keyboard, dense points and both orientations. Expect reachable actions, readable hierarchy, visible focus and no animation delay on Stop. Verify no broad blur over underlying video with playback idle.
20. **Regression**. Export, reimport, compare group order, free markers and loop values. Close the overlay, disable the service, relaunch. Expect no overlay or playback. Report any missing notification, blocked capture, clipping or offset with step number.

## Automation

Use JDK 17, Gradle 8.9, SDK 35. Run `gradle testDebugUnitTest assembleDebug lintDebug`. Review XML under app/build/test-results/testDebugUnitTest, the lint report, merged manifest and packaged permission list. The JVM fake records batches and virtual time. It does not exercise Android touch delivery, UI geometry, OEM task killing or notification visibility.
