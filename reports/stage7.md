# Stage 7: icon, Firebase, events, privacy text

31 December 2026. Tested only on emulators: Android 16 (own data), Android 10 and Android 8. The owner's phone was not touched,
so it still has the version from before stage 7. Nothing was pushed.

## Done

| Commit | What |
|---|---|
| Navigation bar | Dark buttons in the light theme, light ones in the dark theme, from the first moment on |
| Rules | `CLAUDE.md` now follows `GROWTH_SPEC.md` |
| Icon | Launcher, start screen, share card, notification |
| Firebase | Analytics, Crashlytics, Remote Config and the switch "Share usage data" |
| Events | 33 pages, panels and dialogs, 75 buttons, all moments of the table except the ad events |
| Privacy text | Three languages, no link yet |

61 unit tests pass (52 before). A test fails when somebody adds a button that is not reported or a value that is not in a fixed list.

## Checks of section 7

| Check | Result |
|---|---|
| 1 Aeroplane mode, fresh install | **Passed.** Setup, open, smaller amount, save, undo, all pages, reminder, theme, languages. Later, with internet, the waiting events went out by themselves |
| 5 No amounts or typed text | **Passed, read from the log of the phone** (346 different log lines, also with a typed goal name). The debug view in the Firebase console was not opened, it needs the owner's login |
| 6 Switch off | **Passed.** Bytes of the app counted by Android: 0 sent, 0 received, also after a restart. Data still waiting on the phone is deleted |
| 7 Every button once | **Passed** for 74 of 75 names, each tapped and counted. The switch "Share usage data" itself is never reported, because nothing may be sent before it is on |
| 8 Test crash | **Half.** The crash was caught and handed over for sending, and the file for readable names was uploaded. If it shows up readable in the Crashlytics console was not seen, it needs the owner's login |

Also checked:
- Every page before and after, pixel by pixel, both themes: only the new row in Settings differs. (The Privacy panel changed on purpose.)
- Navigation buttons, measured on all pages, panels and dialogs: Android 8 with buttons, Android 10 with buttons and gestures, Android 16
  with gestures: all readable. In dialogs the page behind is dark grey, so light buttons are the readable ones there.
- Backup file is version 5 now; files of versions 1 to 4 can still be read (tests), a new one was saved and restored on the emulator.

## Not passed or not tested

- **Android 16 with three buttons:** the app asks for the right colour on every page, but the buttons stay white in this emulator. It does the
  same in Android's own app list (`icon-app-list-android16.png`), so it is the emulator. A look at a real phone is still needed.
- The themed (one colour) icon was not seen on a home screen; this emulator has no setting for it. The notification uses the same shape.
- A fully round icon was not seen, only an almost round one.
- The default "off" for Europe is covered by unit tests, not by a phone set to a European region.
- Emulators here have no Google Play services. On a real phone Analytics sends through them; that path was not tested.

## Good to know

- While checks 5 to 8 ran, the emulator sent real test events and one test crash to the owner's Firebase project.
  They are marked as debug events. After the new rule "do not upload" the emulator stays offline or the switch off.
- With the switch off Remote Config is not asked either. So in Europe, where it is off by default, ads and the smallest allowed version cannot be
  steered from outside.
- When one single event queue of Google got stuck after swapping the debug and the check build, the events came through after the next start.
- Firebase is on 34.19.0, not 35: the newest Analytics needs Kotlin 2.3.
- `app/google-services.json` is in git. It is no secret, every published app contains it.

## Pictures in `reports/stage7/`

Icon on Android 8, 10 and 16, Settings in both themes and three languages, the Privacy text, Today after saving ₹2 in both themes, and a
light page with three buttons (Android 10).
