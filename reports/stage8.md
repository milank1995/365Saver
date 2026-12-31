# Stage 8: ads (off), rating question, updates

31 December 2026. Tested only on the Android 16 emulator of this PC, with Google's test ads. The owner's phone was not touched, nothing was
pushed or uploaded, and nothing was changed in Firebase, AdMob or Play Console.

**For the user nothing changes yet.** `ads_enabled` is false, so there are no ads, no consent question and no empty space.

## Done

| Step | What |
|---|---|
| 1 | AdMob 25.5.0 and the consent question (Google UMP 4.0.0), built in and switched off |
| 2 | Banner below the menu on Today, Calendar, Progress, Goal and Settings, with a shimmer while loading and a saving tip without an ad |
| 3 | Video for one more smaller amount |
| 4 | Events `banner_result`, `smaller_used` with "video", and the new pages and buttons |
| 5 | Google's rating question and updates through Google Play |
| 6 | Debug menu: in the debug build hold the version line at the end of Settings. The release build does not contain it |
| Extra | With a font of 130% Today scrolled a little on 392 x 814 phones, also without an ad. Now the gaps give way and it fits |

## Where the three real AdMob IDs go

[app/build.gradle.kts](../app/build.gradle.kts), lines 19 to 21, between the quotes:

```
val adMobApp = ""      // ca-app-pub-...~...
val adMobBanner = ""   // ca-app-pub-.../...
val adMobRewarded = "" // ca-app-pub-.../...
```

While one of them is empty, every build shows test ads. Debug and check builds always do.

## Checks of section 7

| Check | Result |
|---|---|
| 1 Aeroplane mode, fresh install | **Passed** with the release-like build: setup, open, save, reminder question |
| 2 `ads_enabled` false | **Passed.** No start of the ads SDK and no request in the log. All 13 page pictures are identical to the version of stage 7 this stage, pixel by pixel, in both themes |
| 3 `ads_enabled` true, test ads | **Passed** in both themes: banner, video, no ad, error, no internet, and the question of Google's consent test region (both answers, and "Privacy choices" in Settings) |
| 4 Sizes, languages, fonts | **Passed with one exception** in 24 combinations (360 x 640, 360 x 740, 392 x 814, 412 x 915; three languages; 100% and 130%). The exception is below |
| 5 No amounts or typed text in events | **Passed**, read in the log and in the code: every value comes from a fixed list |
| 6 Switch off | **Passed** with the release-like build and internet on: 0 bytes sent, 0 received |
| 7 Every button once | **Passed** for the new ones that were tapped: "Privacy choices" and "Restart now". The others are unchanged since stage 7 |
| 8 Test crash | Not repeated, see below |

Also passed:
- Nothing moves: the page above the ad was compared pixel by pixel while loading, with an ad, without an ad and after an error, on all five pages.
- After a walk through all pages the ad is still there and Today is exactly the same as before.
- The place for the banner is decided once: no internet at the start means no place, also when internet comes back later. Internet lost later: the ad stays.
- Fewer than 7 saved days: no banner. From 7 on: banner. A page that is switched off in Remote Config has no place for it.
- No answer for 10 seconds: the shimmer ends and the tip comes.
- Celebration, panels: they cover the ad, and it cannot be tapped behind them.
- Video: watched to the end, ₹300 became ₹115, and the button was gone for that day. App closed in the middle: nothing changed.
- Rating question: at the save that makes 7 days in a row, not at 6 days, not again within 60 days (Google's stand-in for tests).
- Updates (Google's stand-in for tests): an optional one is offered once per version, then "The update is ready"; a demanded one comes back at every start.
- 73 unit tests pass.

## Not passed or not tested

- **360 x 640 with a font of 130%:** Today still scrolls by about 50 dp, as before this stage. The content does not fit there.
  At 100% it never scrolls.
- **Real ads, the real rating window and real updates** need Google Play services, the real AdMob IDs and an app in the store. The emulator has none
  of them.
- The debug view of the Firebase console was not opened, it needs the owner's login. The events were read from the log of the emulator.
- Check 8 (readable crash) stays as in stage 7: seen in the log, not in the console. No new test crash was sent.

## Choices I made

- The banner comes from the second start on. At the very first start with ads the consent is not known yet, and a page must not jump later.
- With "Share usage data" off the app does not ask Remote Config, so there are **no ads and no demanded update** for these users. In Europe the
  switch is off by default. The owner should know this before counting on income from Europe.
- The app has no celebration for 7 days in a row, only for 30 days and so on. So the rating question comes after that save, when nothing covers the page.
  No new celebration was added.
- On small phones (360 x 640), on some Hindi pages and with large fonts Today has no banner, as the spec wants: the page wins.
- The video is explained in a small panel first. The button in the card says "Smaller: video".
- The day of the last video and of the last rating question are kept on the phone, not in the backup file.
- The ads library is 25.5.0; newer ones need Kotlin 2.3, like the newest Firebase.
- Google calls the standard adaptive banner outdated and prefers a larger one. The spec asks for the standard one.

## Correction to stage 7

The comparison "every page before and after" of stage 7 had photographed the Calendar page twice and never the Progress page. It was done again
now in the light theme, with Progress: only the new row in Settings differs.

## Pictures in `reports/stage8/`

`<page>-<shimmer, ad, tip, off>-<light, dark>.png` for the five pages, and the consent question, the video panel and the update panel.
