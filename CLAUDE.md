# 365Saver

Android app for a 365-day savings challenge. Each day the user opens one random day of the year and saves that amount:
26 January is day 26, so 26 rupees. Every day comes up once. In India the full challenge adds up to ₹66,795.

The owner is not a developer. Talk to them in simple Hinglish, in short steps. Keep all code, file names, comments and
text keys in English. Before a big change to the design or the rules, say what you think and ask.

## Status

- Version 1.0.1 (versionCode 11), the update of `design/update-1.0.1/`. Keep raising versionCode.
- Builds without errors; all 115 unit tests pass (savings rules, start dates, chart, backup file, money, names sent to Firebase, ads and updates, the JSON
  settings, the six-month test file). `LedgerTest.kt` plays whole challenges with random taps and counts every figure a second time.
  The code is in git, branch `main`.
- In December 2026 the whole UI was rebuilt after `design/`, and checked on an Android 16 emulator: three languages, light and dark,
  small and tall screens, the largest font, Indonesia, no animations, and the release build (R8) signed with the debug key for the test.
- After that a real light theme and a calmer dark theme came in (stage 6): checked on the emulator in both themes and all three languages.
- Stage 7 brought the new app icon, Firebase and the switch "Share usage data". What was checked is in `reports/stage7.md`.
- Stage 8 built in AdMob (switched off), the rating question and updates through Google Play. See `reports/stage8.md`.
- Stage 9 checked everything before Google Play on Android 8, 11 and 16. What is open and what is needed from the owner is in `reports/stage9.md`.
- Stage 10 put the real AdMob IDs in (release build only) and prepared the web page with the privacy policy. See `reports/stage10.md`.
- Stage 11: four JSON settings in Remote Config, own splash, ad at the start, strict online, announcement, click limit. See `reports/stage11.md`.
- Stage 12: bar icons, no internet page on small screens, new policy address. Written and built, but not looked at on a screen; `reports/stage12.md`
  lists what to check.
- Stage 13 prepared the release: names file for Crashlytics, 3 seconds for the ad at the start. See `reports/stage13.md`.
- Update 1.0.1: simpler pages and words, own amount for a day, a goal can be removed, help icon. What was checked is in `reports/update-1.0.1.md`, also for the
  fixes after the owner's first try (`design/update-1.0.1/fixes/`).
- On the owner's phone the new pages were only looked at. Opening and saving a day was not tried there.
- The owner's phone holds their real challenge. Test there only what cannot change it; use an emulator for the rest.

## Build and run (Windows)

- `gradlew.bat testDebugUnitTest` runs the tests of the savings rules and the backup file.
- `gradlew.bat installDebug` builds and installs on the connected phone or emulator.
- `JAVA_HOME` must be Java 21, on this PC `C:\Users\milan\.jdks\jbr-21.0.11`. The `jbr` folder of Android Studio is Java 25,
  and Gradle 8.13 stops with only "25.0.2" as the message.
- `test-data/365Saver-test-6-months.json` is a made-up backup to try the app with much data. `SixMonthsFileTest.kt` makes and checks it.
- `gradlew.bat assembleRelease -PnoUpload` builds the release version, unsigned. Run it alone, not together with the tests: once that hung.
- The build type `check` is the release build with the debug key: `gradlew.bat assembleCheck`. It sends to Firebase, so keep the emulator offline or
  the switch off unless Firebase itself is tested. Debug builds never send. `am start ... --ez test_crash true` makes a test crash, only in `check`.
- Every release build sends the R8 mapping file to Crashlytics, also the one that Android Studio signs; without internet it stops. `-PnoUpload` leaves it out.
  The `check` build sends it only with `-PuploadMapping`.
- When the PC is short of memory (emulator and Android Studio open) a build dies with "daemon disappeared". Then add
  `"-Dorg.gradle.jvmargs=-Xmx1800m -XX:MaxMetaspaceSize=700m" -Pkotlin.compiler.execution.strategy=in-process --max-workers=3`.
- Debug menu, only in the debug build: hold the version line at the end of Settings. Ads, JSON settings, strict online, announcement, slow start, consent region, "no ad", rating, updates.
  "Restart the app now" in it first gets the consent answer, so that ads come right after it. Two lines show a test ad at once.
- `adb` is in the Android SDK under `platform-tools`. `adb exec-out screencap -p` takes a screenshot to check the UI.
- `adb shell pm clear com.saver365.app` gives a fresh start. It erases the test data, so ask the owner before using it
  on their own phone.

## Checklist for a device

1. Fresh start, change the language on the first page: nothing may blink. The owner reported a blink on the first
   change after a fresh install; with 1.0.3 no blink was found on the emulator. The phone was
   checked too, but not right after a fresh install.
2. Choose a plan and start: the Today page opens at once, with no flash of the first page. With a later start it says "Starting soon".
3. Open today, save it: the reminder question comes up after the very first save.
4. Settings > Reminder > Try the notification: amount, streak and both buttons work, also with the app closed.
5. Light and dark theme, all three languages: no cut-off or unreadable text, no unreadable icon, also in the status and navigation bar.
   Change the theme in the app, and in the phone with "Same as phone": it changes at once, without a blink or a restart.
6. Settings > Widget: it is added, follows changes, and shows the total when it is made wide.
7. Calendar: a tap opens the details; removing asks first.
8. Extra saving, withdrawal, goal, export to a spreadsheet, delete all data.
9. Settings > Backup and data > Save file, change something, Restore: everything is as before. A cut-off or wrong file
   shows a message and changes nothing.
10. Progress > Share your progress, also from a celebration: five colours, "Challenge %" and "Amount", a small screen with large
    font. Look at the shared picture itself, not only the preview: the card must fill all of it.
11. Open and save a day: the page turns, the tick is drawn, the total counts up, the phone vibrates. With "Remove
    animations" on in the phone settings everything shows at once. Coming back from Settings plays nothing again.
12. Dates, on an emulator: midnight with the app open, date forward and back, another time zone, 29 February, last day and the
    day after. After a phone restart the reminder still comes.
13. `wm size 720x1280`, `wm density 360` and `font_scale 2.0`: no text cut off or broken into single letters, widget too.
14. Total after an extra, a withdrawal, a new plan and a new country: the same as the sum of the saved days and extras.

## Decisions already made

- Name 365Saver, package `com.saver365.app` (permanent after the first release). Store title "365Saver: Savings Challenge".
- The store is global, English is the default, Hindi and Hinglish are included. Marketing starts in India.
- Plans by daily maximum: 183, 365 (default), 730 or the user's own from 10 to 5000. They are multiples of one unit.
- One unit is ₹1 in India, 1 cent in the USA, UK, Canada, Australia, Singapore, Germany and France. See `Money.kt`.
- The amounts are random, not 1, 2, 3 in order. The first 7 days use only day numbers up to 100.
- Plan page (`PlanScreen`, also "Change plan"): one large card for the chosen plan, four boxes below it, nothing moves when another one is chosen. The own
  plan stays in its box while a standard one counts (`Settings.ownPlan`, `Challenge.ownPlan`) until a new challenge or "Delete all data".
- Amount fields show separators while typing (`Money.typed`). The stored text stays as typed, so `Money.parse` does not change.
- Messages lie exactly over the menu, so they never cover half of a text.
- First page: the cards come in once, then only the coin and the nod repeat. The coin state is read only while drawing and rests in the background.
- Late start: 365 days across two years, or only until 31 December.
- A missed day becomes pending and can be filled later.
- Own amount (`Day.ownMinor`): a day can be saved with less or more than its card, as often as wanted. Total, chart, calendar, export and share use the real
  amount (`amountAt`); the card's own amount is `cardAt`. The steps of - and + are in `logic/Steps.kt`. It replaced the smaller amounts and the video.
- The random date behind an amount is shown nowhere, only the amount. `WordsTest.kt` checks the widget and that no text is unused.
- The largest figure on a page is always real money, also when it is 0. What is possible stands in the line under it.
- The four main pages have a "?" (`Panel.Help`). It opens only on a tap and beats twice on the first visit (`PhoneNotes`).
- A goal can be removed or, at 100%, replaced (`withoutGoal`, `pickGoal`). The old one stays until the new one is saved. Savings never change.
- Only two pages before the app starts: language with country, then plan with start date.
- Bottom sheets for choices and details. Centre dialogs only for confirming a deletion and for celebrations.
- Calm colours with fixed meanings, see `Accent.kt`. The look is described under "Design" below.
- The app only tracks. It never holds money and has no login and no server of its own.
- Internet (`design/GROWTH_SPEC.md`, it replaces the older rules "no internet permission" and "no ads"): only for AdMob and Google Firebase, that is
  Analytics, Crashlytics and Remote Config. Everything works without it and no page waits for it.
- Amounts, totals, the goal amount, typed names, entries, custom plan amounts, day numbers and chosen dates never leave the phone:
  not in events, user properties, crash reports or log messages. No account and no user ID.
- Settings from Firebase: four JSON parameters, see `design/GROWTH_SPEC.md` and `design/remote-config/`. `RemoteValues.kt` holds the same content
  as defaults. New values count from the next start; only switching strict online off helps at once.
- Ads (`ads/`): AdMob is built in but switched off (`ads_enabled` in `ads_config`). While it is off, nothing of the ads SDK is touched. The real
  app ID is only in the release build, the real units come from `ads_config`; every other build shows test ads (`Units.kt`, `REAL_ADS`).
- Ad at the start (`AppOpen.kt`, off): only from the icon after a fresh start, when it is loaded in time. Never from the reminder or the widget.
- Click limit (`ClickCap.kt`): after 2 ad clicks a day no banner and no ad at the start for an hour, after 3 no ads until the next day.
- Strict online (`online/`, `OfflineMessage` in `Splash.kt`, off): only when it is switched on in Firebase the page "Internet is needed" comes, with
  a Wi-Fi icon, "Try again" and "Open Wi-Fi settings". The owner asked for this look. Reminder and widget go on working.
- Splash (`Splash.kt`): Android's own first picture (`splash_still.xml`, Android 12 and newer) is our icon without the coin, in the middle; ours lies exactly on it
  and the coin falls in. The page is drawn below it (`pageReady`) before the coin falls. Change place, size or colours in both. At the end it is made
  invisible before it is taken away; without that the picture stayed on the screen when animations were off.
- Start: Firebase, the ads SDK, WorkManager and updates start after the page (`startRest` in `AppViewModel.kt`), only an ad at the start asks earlier. The four
  settings of Firebase come from a copy on the phone (`remote` in `FirebaseGrowth.kt`), which is erased when usage data is off. Each part of a start
  is in the log: `adb logcat -s Start365`, not in the release build. `assembleCheck -PnoUsage` makes a build to measure that sends nothing.
- Privacy policy: the owner keeps it online at https://sites.google.com/view/365-saver/home, its text is `design/store/privacy-policy.html`. The app opens
  `PRIVACY_POLICY_URL`. Nothing is deployed from this project.
- Order: consent (UMP), start of the SDK, first request. Which kinds of ads can appear is decided once when the app opens (`Ads.open`). Opened
  offline, the ads start when the internet is back (`FollowInternet`). Opened without a challenge, it is decided when the setup ends (`openAfterSetup`).
- The banner has space only while an ad shows or the first one loads (`needsSpace`). On Today and below a panel the space never comes, only goes
  (`bannerOpen`). Sheets stand on the ad (`aboveAd` in `Panels.kt`).
- One banner for all main pages with the same unit id, below the menu, also while the page changes. Today has none by default. A saving tip only with `hide_when_empty` false. Today gives up gaps and
  then card height for it (never below 294 dp), then it takes the sizes of a shorter phone; if that is not enough, Today has no banner (`divide` in `TodayScreen.kt`).
- There is no rewarded video any more. `rewarded_ads_enabled` and `smaller_amount_rewarded` may stay in Firebase; the app ignores them.
- Rating question: after the save that makes the streak 7 days, at most once in 60 days. Optional updates are offered once per version.
- When Android closed the app in the background, the same page, panel and typed text come back (`whereWeAre` in `AppViewModel.kt`). A new `Panel`
  goes into `PlainPanels` or `panelToText`, if it should come back.
- The phone's Google backup holds only `saver.db` and the settings file (`res/xml`), none of Firebase's files.
- `PhoneNotes.kt` holds such marks of the phone. They are not in the backup and stay after "Delete all data".

- Backup file: JSON with a version number, made and checked in `Backup.kt`. It holds the challenge, days, plans, entries,
  goal and settings, but not the language, which Android stores. Version 7 is the newest (6 own amounts, 7 the kept own plan); older apps cannot read it. The user saves it where they like.
- Restore replaces everything after a centre dialog, and only when the whole file is valid. If the phone does not allow
  notifications, the reminder comes back switched off.
- Usage data (`growth/`): off by default when the phone's region or the chosen country is in the EEA, the UK or Switzerland. Off means that nothing
  at all is sent, so Remote Config is not fetched then either. A choice that was made stays after "Delete all data" and wins over a backup file.
- The switch "Share usage data" is hidden since January 2027, because the owner asked for it. The region decides (`sharesUsage`); a choice made before still counts.
  `design/store/privacy-policy.html` says so too; the owner must put that text online.
- `streak_7` and the like are sent once per phone (`Settings.counted`), `challenge_complete` once per challenge.
- Share card (`ShareScreen.kt`): a 1080 x 1350 PNG in the cache folder, shared through FileProvider, no permission. The
  amount is hidden by default. Its % counts saved days, like the figures below it, with one decimal so that the first days are
  not 0%; the Today page counts money.
- Motion (`Motion.kt`): most changes 300 ms, numbers 900, the chart 600. Each plays once, because the view model
  hands out a `Moment` only once. Loops run only on the first page, the closed card, the chart dot and the celebration. Vibration goes
  through Compose haptics, with no permission; the phone's own touch feedback setting must also be on.
- Start date: never in the past. The estimate is what is saved plus the coming days times the part saved until now (`Engine.kt`).
- Android does not tell an app whether Google backup is on, so the backup panel shows no state for it.
- Dates: the open app follows midnight, a new date and a new time zone (`MainActivity`). When the date is set back, days already
  saved still count and keep their amounts; a new plan starts after them (`lastFixed`).
- A new country keeps the units and rounds the extras to whole units, so that the total is right (`rescaleAll`). Paise that a
  country does not have are lost for good, also after changing back.
- The alarms of the reminder are set again whenever the app comes to the front, after a restart, an update and a clock change (`Reminder.restore`, times in
  `reminder/Times.kt`). A reminder that is up to an hour late, as Android allows itself, rings at once instead of moving to tomorrow, a snoozed one for the whole day.
- While the phone does not allow notifications, the reminder row in Settings says "Off" and a tap asks for them (`reminderRow`, `rememberAllowNotifications`).
  The stored setting and time stay, so it is on again as soon as they are allowed.
- Known limits: a daily reminder is skipped when the phone is off at that time, and with the app
  closed the widget can be up to 30 minutes late after midnight.

## Design

`design/UI_SPEC.md` and `design/prototype.html` are the approved look; `design/screens-*.png` show it. When code and spec differ, ask.

- Two full themes, "Same as phone" is the default. Dark: dark green page, see-through boxes. Light: pale page, white boxes, dark text.
- All colours of pages and sheets are in `Palette.kt`: `DarkPage`, `LightPage`, `DarkSheet`, `LightSheet`. A screen takes them from `colors`,
  `palette` and `Accent`, never fixed ones. Own colours have only the share card, the picture on the widget page and the celebration.
- The main card is dark green in both themes. `GlassCard` gives its content the dark-page colours (`PageTheme(dark = true)`).
- White is only for the main button. A selected choice is mint on dark (also in a dark sheet) and green on a pale page.
- The celebration, the share card and the widget look the same in both themes.
- One `GlassCard` per page for the main thing. Everything else is a flat box (`Outlined`, `TitledBox`, `Tile`, `flatBox`).
- No blur. Glow and glass are plain gradients (`Frame.kt`), so that cheap phones stay smooth.
- One main button per page or panel: white on a dark page and in the main card, otherwise green, red when it erases something. The second choice is plain text.
- Every panel has the same frame (`Panels.kt`): `PanelHead` or `PanelTitle`, content, one main button. Sheets for choices, a dialog only
  to confirm (removing a goal is a sheet, as in the approved picture), the celebration covers the whole screen (`Celebration.kt`).
- While banners are on, the swipe line at the bottom is hidden (`LocalLineHidden`, each window through `BarIcons`), so that the ad touches the edge.
  Phones with three buttons keep them, and the ad stands above them. The space at the bottom is decided before the first frame: use `bottomBar` and
  `bottomBarPadding` from `Theme.kt`, never `navigationBarsPadding`, or the page moves while Android hides the line.
- Calendar never scrolls either: the days get the height that is left (`Heights` in `CalendarScreen.kt`), with an ad less. When the rows would get
  too low, the ad goes first.
- Today never scrolls at normal font size, and its card never changes size or place when a day is opened or saved.
- Sliding on the Progress chart redraws only the number, the line and the chart (`Charts.kt`).
- Big amounts go through `FittedNumber`. It shrinks to fit, and must not pull Hindi letters closer together.
- The widget is always dark green. `WidgetTexts` makes its texts for the real widget and for the preview on the widget page.
- Icons come from the prototype as 960 x 960 vectors; `_fill` is the filled one.

## Rules to keep

- Money is a `Long` in minor units (paise, cents), never Double.
- The random order is stored once and never made again for a running challenge.
- After a database change, raise `DB_VERSION` in `Db.kt`, add a migration and commit the new file in `app/schemas`. Never change the file of an older version.
- A new column or setting also goes into `Backup.kt` and `BackupTest.kt`. When the file format changes, raise
  `BackupFile.VERSION` and keep reading the older versions.
- Every text needs all three: `values`, `values-hi`, `values-b+hi+Latn`. With a counted noun it is a plural, used through `countResource`.
- In `ui/`, use the app's own `stringResource` from `Texts.kt`, not the Compose one, or the language change breaks.
- Text next to text goes through `ButtonPair`, `Segments`, `TileRow` or `FitText` in `Components.kt`, or checks `isTight()`, so that
  it still fits with the largest font. Counted days use `countResource` ("1 day", "2 days").
- New animations go through `Motion.kt`: one `Moment` each, and nothing moves when `LocalMotion` is false.
- Every window (sheet, dialog) needs `BarIcons` from `Theme.kt`, or the icons of Android's bars may not fit the theme of the app.
- `uiMode` stays in `configChanges` of the manifest and `TellAndroid` in `Theme.kt`, or a theme change restarts the app and the first window has
  the wrong colour.
- Everything that can be tapped goes through `Taps.kt` (`tappable`, `choosable`, `switchable`, `reported`) with a name from `Tap`; a test looks for others.
- Names for Firebase stand only in `growth/Names.kt`. Only `growth/` may import Firebase; screens use `Growth`. A choice that shows an amount or a
  date has one name for all its values.
- `src/noMenu` is the empty debug menu of the release and check builds. A change to `DebugTools` goes into both.
- `play-services-ads` stays on 25.5.0 until Kotlin 2.3, like Firebase.
- Firebase stays on 34.x until the project moves to Kotlin 2.3 or newer; Analytics from 35 on needs it.
- Never put the signing key or its password in this folder.

## Next

1. The rest of the checklist on the phone, with opening and saving a real day, also the reminder after a restart (Xiaomi may block it until autostart is allowed).
2. Signed release bundle for Google Play, targeting API 36.
3. Store text and screenshots.
4. Closed test. New personal developer accounts need 12 testers for 14 days in a row before release.
5. Later: restore from a file on the first page (now a challenge must be started first), backup to Google Drive, more languages (Spanish, Portuguese, Indonesian), feedback email.
