# 365Saver

Android app for a 365-day savings challenge. Each day the user opens one random day of the year and saves that amount:
26 January is day 26, so 26 rupees. Every day comes up once. In India the full challenge adds up to ₹66,795.

The owner is not a developer. Talk to them in simple Hinglish, in short steps. Keep all code, file names, comments and
text keys in English. Before a big change to the design or the rules, say what you think and ask.

## Status

- Version 1.0.3 (versionCode 4). Not on Google Play yet.
- The code was written without an Android SDK: it was compiled only against stand-ins, and the 15 unit tests of the
  savings rules passed. The owner has run earlier versions on their own phone.
- Do first: a real build, fix any errors or warnings, then go through the checklist below on an emulator or phone.

## Build and run (Windows)

- `gradlew.bat testDebugUnitTest` runs the tests of the savings rules.
- `gradlew.bat installDebug` builds and installs on the connected phone or emulator.
- If Java is not found, set `JAVA_HOME` to the `jbr` folder inside the Android Studio install folder.
- `adb` is in the Android SDK under `platform-tools`. `adb exec-out screencap -p` takes a screenshot to check the UI.
- `adb shell pm clear com.saver365.app` gives a fresh start. It erases the test data, so ask the owner before using it
  on their own phone.

## Checklist for a device

1. Fresh start, change the language on the first page: nothing may blink. The owner reported a blink on the first
   change after a fresh install; 1.0.3 should fix it, not confirmed yet.
2. Choose a plan and start: the Today page opens at once, with no flash of the first page.
3. Open today, save it: the reminder question comes up after the very first save.
4. Settings > Try the notification: amount, streak and both buttons work, also with the app closed.
5. Light and dark theme, all three languages: no cut-off or unreadable text.
6. Settings > Home screen widget: it is added and follows changes.
7. Calendar: a tap opens the details; removing asks first.
8. Extra saving, withdrawal, goal, export to a spreadsheet, delete all data.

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

## Rules to keep

- Money is a `Long` in minor units (paise, cents), never Double.
- The random order is stored once and never made again for a running challenge.
- After a database change, raise the version in `Db.kt` and add a migration.
- Every text needs all three: `values`, `values-hi`, `values-b+hi+Latn`.
- In `ui/`, use the app's own `stringResource` from `Texts.kt`, not the Compose one, or the language change breaks.
- Never put the signing key or its password in this folder.

## Next

1. The checklist above.
2. Signed release bundle for Google Play, targeting API 36.
3. Store text, screenshots, and a privacy policy page with a public link.
4. Closed test. New personal developer accounts need 12 testers for 14 days in a row before release.
5. Later: a "back up now" button with Google Drive, more languages (Spanish, Portuguese, Indonesian), feedback email.
