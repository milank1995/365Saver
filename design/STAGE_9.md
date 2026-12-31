# Stage 9: final check before release

No new features. Find problems, fix them, and write an honest report. Read `CLAUDE.md`, `design/UI_SPEC.md` and
`design/GROWTH_SPEC.md` first. Follow the working rules at the end of this file.

## Before you start

Stage 8 must be finished and committed. If it is not, finish it first.

## 1. Money and dates (most important)

Add missing unit tests, then run all of them:
- Every plan and currency: the year total is exact, each number is used once, no rounding error.
- Save, undo, late day, smaller amount, extra saving, withdrawal: total, streak, percent and calendar always agree.
- Midnight while the app is open, a changed time zone, summer time, a phone clock set back or forward, 29 February, start on
  31 December, start in the future, last day, new challenge.
- Backup, delete all data, restore: everything is the same again. A damaged or foreign file gives a clear message and changes
  nothing.

## 2. The app on different phones

- 360 x 640, 392 x 814 and 412 x 915 dp and one tablet; Android 8, 11 and the newest version; gesture and 3-button navigation.
- Both themes, three languages, system text at 100%, 130% and 200%. Nothing cut, covered or unreadable. Today does not scroll
  at 100%.
- TalkBack: every button has a clear name. Touch areas are at least 48 dp.
- The app is closed by the system and opened again: the same page and state.
- Reminder: at the right time, after a restart, after a time zone change, not on a day already saved, permission refused.
- Widget: right amount, new day after midnight, both themes.
- Aeroplane mode from the first start.

## 3. Release version

- Test with code shrinking on. Use a separate build type copied from release, installed as an APK and signed with the normal
  debug key, only for local testing. Open every page and panel, save, back up, restore, share, use the widget.
- No debug menu, test texts, logs with user data, unused permissions or unused libraries. List every permission in the final
  merged manifest with the reason for it.
- `versionName` is 1.0.0. Target API level meets the current Play Store rule.
- Report APK size, cold start time and any slow or stuttering page.

## 4. Privacy

- Compare what the app and its SDKs really collect with `design/store/privacy-policy.html` and
  `design/store/play-console-answers.txt`. List every difference. Do not change those two files.
- Search code, events, crash reports and logs for amounts, day numbers, dates and typed text being sent. There must be none.

## 5. Report

Write `reports/stage9.md`:
1. Ready for release or not, and why
2. Fixed problems
3. Open problems, worst first
4. What could not be tested
5. "Needed from the owner": real AdMob IDs, privacy policy link and anything else, each with the exact file and line

Screenshots in `reports/stage9/`: every page in both themes in English, and the five main pages in Hindi and Hinglish.
End with a short summary in simple Hinglish for the owner, who is not a developer.

## Working rules (the owner is away)

- Work only on an emulator. Do not install on, uninstall from or clear data on the owner's phone.
- Do not wait for an answer. For a small choice take the simplest option that follows the spec and write it down. If a step
  cannot be done safely without the owner, skip it, write it down and go on.
- Commit locally after each step. Do not push, publish, upload or send anything, and do not change anything in Firebase,
  AdMob or Play Console.
- Do not build an `.aab` and do not create a signing key.
- Never delete the owner's files. Never write passwords or keys into the project.
- Never call something passed that was not really run.
