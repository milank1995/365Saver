# Stage 12: fixes before release

1 January 2027. The four code changes are in. **The owner then asked to stop testing, so none of them has been looked at on a screen yet.**
Nothing was pushed, uploaded or deployed. Ads, the ad at the start and strict online are still off by default.

## State

| Point | Code | Checked |
|---|---|---|
| 1. Dark buttons at the bottom in the light theme | Changed | No. On our Android 16 emulator this will still look wrong, see below |
| 2. Light clock on the dark "Internet is needed" page | Changed | No |
| 3. Small screen, largest font | Changed | No |
| 4. New address of the privacy policy | Changed | The page opens without a sign-in and is the 365Saver policy. The link in the app was not tapped |
| 5. Start time with the release-like build on the phone | - | Skipped |

Unit tests: 86 run, 0 failed. Debug and release-like builds are made without errors.

## Causes

**1. White buttons.** Measured before the fix: button 255 on page 244 (0 is black, 255 is white). Android had the right order from the app
(`LIGHT_NAVIGATION_BARS`, so dark buttons) but did not follow it. On this emulator the launcher draws the buttons and keeps them white:
Android's own Settings app has white buttons there too. So the app cannot correct this picture on that emulator.
Whether a real Android 16 phone with three buttons shows them dark was not checked.

**2. Dark clock.** The old picture measures 14 on 35, so it was really dark on dark. The likely cause: while an app starts, Android 12 and newer show an empty
first screen in the theme they know for the app. The test had changed the stored theme behind Android's back, so that screen was still light, and the
clock kept its dark colour for a moment after our dark page came. It did not happen again in about 15 dark starts, so this cause is not proven.
A change of the theme inside the app is told to Android at once.

## Changes

- `BarIcons` in `Theme.kt` sets the icon colours for every window: pages, sheets, dialogs and the no internet page in use. Before, dialogs and that page
  had no setting of their own. It sets them again when Android's theme changes and when the app comes back to the front, also after an ad.
- "Internet is needed": icon and text scroll together, between the two bars. With a very large font the icon stands higher.
- `PRIVACY_POLICY_URL` is `https://sites.google.com/view/365-saver/home` for all languages. `web/`, `firebase.json` and `.firebaserc` are gone;
  both files held nothing but Hosting. The old address is no longer in the project.

## Not tested

- All theme mixes after the fix on Android 8, 11, 12 and 16: splash, setup, main pages, panel, no internet page, after an ad.
- Before the fix only phone light with app dark was measured: on Android 16 all pages right except the splash, where the first screen still had the old theme;
  on Android 8 splash and main pages right, the rest was not reached.
- The no internet page on a small screen, and that the falling coin of the splash looks as before.
- Tapping "Full privacy policy", and the Privacy panel without internet. Its text is part of the app.
- The phone: it got this version as an update (debug build); the savings file was identical before and after. The app was not opened or tested there.

Pictures in `reports/stage12/` are all from before the fixes.
