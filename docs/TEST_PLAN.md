## P1 device retest — blur regression fix (2026-12-24)

User reports the six core interactions passed on the previous test APK. A separate visual regression was reported: the content behind the overlay was heavily blurred while the overlay was visible. The source cause (`FLAG_BLUR_BEHIND` / `setBlurBehindRadius`) has been removed in commit `7c13e09e9d2723ce90f3522213ff0b2c61823814`.

Retest the newly built APK:
- [ ] Expanded panel visible: underlying app content remains sharp; no broad blur or dimming.
- [ ] Minimized GRM bubble visible: underlying app content remains sharp; no broad blur or dimming.
- [ ] Touches outside panel/bubble still reach the underlying app.
- [ ] Panel drag, bubble drag, minimize and restore still work.
- [ ] Close and notification Stop still stop the service.

