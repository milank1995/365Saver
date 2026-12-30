# 365Saver

Android app: open a random day, save that amount, and finish 365 days.
Everything stays on the phone. There is no server, no login and no internet permission.

## Run it
1. Android Studio > Open > choose this folder.
2. Wait for "Gradle sync" to finish (the first time downloads a lot).
3. Choose a phone or emulator at the top and press Run.

## Check the savings rules
`./gradlew testDebugUnitTest`

## Where things are
| Folder | What it does |
|---|---|
| `logic/` | Random order, plan amounts, totals, streaks, money. No Android code, fully tested. |
| `data/` | Room database, settings, repository. |
| `reminder/` | Daily notification with "Saved" and "In 1 hour" buttons. |
| `widget/` | Home screen widget. |
| `ui/` | Screens (Jetpack Compose) and the view model. |
| `res/values*/strings.xml` | English, Hindi and Hinglish text. |

## Rules to keep
- Money is always a `Long` in minor units (paise, cents). Never use Double for it.
- The random order is stored once. Never create it again for a running challenge.
- After a database change, raise the version in `Db.kt` and add a migration, or users lose their data.
- `applicationId` can never change after the first Play Store release.
- Keep the signing key (`.jks`) safe and outside this folder.

Icons: Google Material Symbols, Apache License 2.0.
