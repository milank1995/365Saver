# 365Saver

Android app for a 365-day savings challenge. Each day the user opens one random day of the year and saves that amount:
26 January is day 26, so 26 rupees. Every day comes up once. In India the full challenge adds up to ₹66,795.

The owner is not a developer. Talk to them in simple Hinglish, in short steps. Keep all code, file names, comments and
text keys in English. Before a big change to the design or the rules, say what you think and ask.

## Status

- Version 1.0.3 (versionCode 4). Not on Google Play yet.
- Builds without errors; all 34 unit tests pass (savings rules, backup file, dates and money, the six-month test file). The code is in git, branch `main`.
- On 30 December 2026 the checklist below passed on an Android 16 emulator. On the owner's phone only the first pages,
  the language change, backup with restore and the share card up to WhatsApp were checked,
  and the vibration switch. Opening and saving a day with the new animations was checked only on the emulator.
- The release build (R8 shrinks the code) was checked on the emulator, signed with the debug key for the test only: dates, restart,
  backup, totals, notification, widget, and the pages on a small screen with the largest font. On the phone it was only looked at.
- The owner's phone holds their real challenge. Test there only what cannot change it; use an emulator for the rest.

## Build and run (Windows)

- `gradlew.bat testDebugUnitTest` runs the tests of the savings rules and the backup file.
- `gradlew.bat installDebug` builds and installs on the connected phone or emulator.
- `JAVA_HOME` must be Java 21, on this PC `C:\Users\milan\.jdks\jbr-21.0.11`. The `jbr` folder of Android Studio is Java 25,
  and Gradle 8.13 stops with only "25.0.2" as the message.
- `test-data/365Saver-test-6-months.json` is a made-up backup to try the app with much data. `SixMonthsFileTest.kt` makes and checks it.
- `gradlew.bat assembleRelease` builds the release version, unsigned. Run it alone, not together with the tests: once that hung.
- `adb` is in the Android SDK under `platform-tools`. `adb exec-out screencap -p` takes a screenshot to check the UI.
- `adb shell pm clear com.saver365.app` gives a fresh start. It erases the test data, so ask the owner before using it
  on their own phone.

## Checklist for a device

1. Fresh start, change the language on the first page: nothing may blink. The owner reported a blink on the first
   change after a fresh install; with 1.0.3 no blink was found on the emulator. The phone was
   checked too, but not right after a fresh install.
2. Choose a plan and start: the Today page opens at once, with no flash of the first page.
3. Open today, save it: the reminder question comes up after the very first save.
4. Settings > Try the notification: amount, streak and both buttons work, also with the app closed.
5. Light and dark theme, all three languages: no cut-off or unreadable text.
6. Settings > Home screen widget: it is added and follows changes.
7. Calendar: a tap opens the details; removing asks first.
8. Extra saving, withdrawal, goal, export to a spreadsheet, delete all data.
9. Settings > Save backup file, change something, Restore from file: everything is as before. A cut-off or wrong file
   shows a message and changes nothing.
10. Progress > Share your progress, also from a celebration: three colours, amount on and off, a small screen with large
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
- Late start: 365 days across two years, or only until 31 December.
- A missed day becomes pending and can be filled later. A smaller amount can be taken 3 times a month.
- Only two pages before the app starts: language with country, then plan with start date.
- Bottom sheets for choices and details. Centre dialogs only for confirming a deletion and for celebrations.
- Calm colours with fixed meanings, see `Accent.kt`. Main buttons stay green.
- The app only tracks. It never holds money, has no server, login, ads or internet permission.

- Backup file: JSON with a version number, made and checked in `Backup.kt`. It holds the challenge, days, plans, entries,
  goal and settings, but not the language, which Android stores. The user saves it where they like.
- Restore replaces everything after a centre dialog, and only when the whole file is valid. If the phone does not allow
  notifications, the reminder comes back switched off.
- Share card (`ShareScreen.kt`): a 1080 x 1350 PNG in the cache folder, shared through FileProvider, no permission. The
  amount is hidden by default. Its % counts saved days, like the figures below it; the Today page counts money.
- Motion (`Motion.kt`): page turn 340 ms, tick 300, total 500, ring and chart 600. Each plays once, because the view model
  hands out a `Moment` only once. Vibration goes through Compose haptics, with no permission; the phone's own touch
  feedback setting must also be on. Saving uses Confirm, a celebration LongPress.
- Dates: the open app follows midnight, a new date and a new time zone (`MainActivity`). When the date is set back, days already
  saved still count and keep their amounts; a new plan starts after them (`lastFixed`).
- A new country keeps the units and rounds the extras to whole units, so that the total is right (`rescaleAll`). Paise that a
  country does not have are lost for good, also after changing back.
- Known limits: a reminder is skipped when the phone is off at that time, a snoozed one is lost on a restart, and with the app
  closed the widget can be up to 30 minutes late after midnight.

## Rules to keep

- Money is a `Long` in minor units (paise, cents), never Double.
- The random order is stored once and never made again for a running challenge.
- After a database change, raise the version in `Db.kt` and add a migration.
- A new column or setting also goes into `Backup.kt` and `BackupTest.kt`. When the file format changes, raise
  `BackupFile.VERSION` and keep reading the older versions.
- Every text needs all three: `values`, `values-hi`, `values-b+hi+Latn`.
- In `ui/`, use the app's own `stringResource` from `Texts.kt`, not the Compose one, or the language change breaks.
- Text next to text goes through `ButtonPair`, `Segments`, `InfoRow` or `FitText` in `Components.kt`, or checks `isTight()`, so that
  it still fits with the largest font. Counted days use `countResource` ("1 day", "2 days").
- New animations go through `Motion.kt`: one `Moment` each, and nothing moves when `LocalMotion` is false.
- Never put the signing key or its password in this folder.

## Next

1. The rest of the checklist on the phone, also the reminder after a restart (Xiaomi may block it until autostart is allowed).
2. Signed release bundle for Google Play, targeting API 36.
3. Store text, screenshots, and a privacy policy page with a public link.
4. Closed test. New personal developer accounts need 12 testers for 14 days in a row before release.
5. Later: restore from a file on the first page (now a challenge must be started first), backup to Google Drive, more languages (Spanish, Portuguese, Indonesian), feedback email.
