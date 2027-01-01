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

# After the screen recordings of the owner

The owner asked not to test on an emulator and looks at it on their own phone. **So nothing below has been seen on a screen by us.**
Unit tests: 87 run, 0 failed. The debug and the release-like build are made without errors. The phone has the new debug build; the savings were identical before and after all updates.

## 1. Slow start

What it did before, from the code: Firebase, WorkManager and the Play update check started before the first picture. Android showed only a plain colour until then.
The animation took 1 second from the first picture, and only after it was the page made.

| Part | Before | Now |
|---|---|---|
| Android's first picture | Plain colour | Our icon without the coin, 144 dp, in the middle (Android 12 and newer) |
| Animation | 1000 ms, starts with an empty tile | 660 ms, only the coin; it starts on the picture that is already there |
| Savings | Read when the window exists | Read from the start of the app, not on the main thread |
| Today page | Made after the animation | Made below the picture, before the coin falls |
| Settings of Firebase | Waited for Firebase, at most 1 s | From a copy on the phone |
| Firebase, ads, update check | Before the first picture | 0.3 s after the page. An ad at the start, when it is switched on, still asks earlier |

The picture now stands in the middle of the screen, as Android only shows it there. For "Internet is needed" it moves up to its old place.
On Android 8 to 11 there is no first picture of Android; the home screen stays until ours is drawn, as before.

**Times on the owner's phone** (Android 16, release-like build, no ads, sending switched off, app fully closed before each start).
Milliseconds since the start command, average of 6 starts before and 5 after:

| Part | Before | Now |
|---|---|---|
| Our app begins to run | 178 | 155 |
| Window and its data holder made | 239 | 216 |
| Savings and settings read | 350 | 338 |
| First picture of ours | 348 | 340 |
| Animation over | 1355 | 1078 |
| **Page can be used** | **1622** (1593 to 1662) | **1318** (1283 to 1372) |
| Firebase started | before the window | 1653 |

The goal of less than 2 seconds is met. Animation and fading take about 1 second of it, loading about a third of a second. The time of the finger on the icon is not in it.
The 3.4 seconds of the recording did not come back in the old release-like build. They most likely belong to the debug build:
with the new code it needs about 1 second to the first picture, and with the test ad at the start 5 to 6 seconds to the page.
**So the ad at the start makes a start longer, also for users, when it is switched on: up to its `load_timeout_ms`, now 5 seconds.**
That the picture does not jump was not checked: the phone refused to record its screen.

Good to know: after this update the first start uses the built-in settings until Firebase has sent its own once. A crash before the page is shown starts
Firebase just for the report; this was not tried.

## 2. The page moved down

Cause: the page kept 16 dp free for the line at the bottom. With banners on the app hides this line, Android does that slowly, and the page followed.
Coming back to the app did the same. Now the app decides the space itself before the first frame, in all pages and sheets, with the ad place on and off.
Whether banners may come is remembered from the last start, so the place is there from the first frame.

To check on the phone: the five pages, light and dark, gestures and three buttons, ad place on and off, and coming back to the app. **None of it was compared by us.**
Still moves on purpose: when no ad comes, the empty place goes away (`hide_when_empty`).
