## P1 device retest — blur regression fix (2026-12-24)

User reports the six core interactions passed on the previous test APK. A separate visual regression was reported: the content behind the overlay was heavily blurred while the overlay was visible. The source cause (`FLAG_BLUR_BEHIND` / `setBlurBehindRadius`) has been removed in commit `7c13e09e9d2723ce90f3522213ff0b2c61823814`.

Retest the newly built APK:
- [x] User confirms the expanded panel / GRM bubble no longer cause the reported broad background blur.
- [x] User previously confirmed touch pass-through, drag, minimize/restore, Close and notification Stop.
- [x] Android Build #42 push validation completed SUCCESS.

