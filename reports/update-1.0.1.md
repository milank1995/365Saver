# Update 1.0.1 (versionCode 11)

Done after `design/update-1.0.1/UPDATE_1.0.1.md`, one commit per part. Part 4 came first, because the other parts build on it.
Pictures: `update-1.0.1/light.png` and `update-1.0.1/dark.png`.

## What changed

| Part | Change |
|---|---|
| 1 | New first page: three cards, piggy bank, one headline, total of a year, languages, country as a button |
| 2 | Plan page with three large tiles: amount a month and a year |
| 3 | Today without random date, day number and the line that looked like a slider |
| 4 | "Change": save less or more than the card, as often as wanted. The three smaller amounts a month and the video are gone |
| 5 | Reminder: one question, one time, two answers |
| 6 | Calendar and Progress show 0 while nothing is saved, and below it what is possible |
| 7 | A goal can be removed, and replaced at 100%. The slider is gone |
| 8 | Menu with all four names. "?" on the four main pages |
| 9 | The same simple words everywhere, and no random date. Unused texts and icons removed |

## Data

- The database goes from version 1 to 2: one new, empty column for the own amount. Nothing is rewritten or deleted.
- The backup file is version 6. Files of versions 3 to 5 can still be read. An older app cannot read a version 6 file.
- Tested on the emulator: 1.0.0 (built from commit `31b8bcf`) with the six-month test file and one more day saved, then 1.0.1 installed over it.
  The database was compared before and after: all 365 days (166 saved), the challenge, the plans and the entries are the same. The total stayed ₹47,854.

## Checked

- All 106 unit tests pass.
- The release build (R8, signed with the debug key, offline) installs over the debug build, keeps the data and opens; Today, Calendar, Progress and help work.
- Emulator, Android 16, each new page looked at once. In both themes: first page, plan, Today, change amount, reminder, help on Today, Calendar and
  Progress without savings. In one theme only: Goal, removing and replacing a goal, a day in the calendar, share card, widget page, reminder from Settings.
- Small screen (720 x 1280) in Hindi, largest font on the first page, plan, Today and help, Indonesia with its long amounts, test banner.

## Not checked

- The owner's phone. Nothing was installed there.
- On a screen: restoring and saving a backup file with 1.0.1, the spreadsheet, the notification itself, the real widget on the home screen, TalkBack,
  other Android versions, the two beats of the "?". The backup formats are covered by unit tests.
- The largest font on Calendar, Progress and Goal.

## Small decisions, please say if you want them otherwise

1. Double shows about ₹11,000 a month. The text of the spec asks for two digits, its picture shows ₹11,100.
2. Removing a goal asks in a panel from below, like the picture. Other deletions ask in the middle.
3. On the share card the label "Days" became "Challenge", or the same Hindi word would stand there twice.
4. In the light theme the three phone buttons look white on the emulator. The app asks Android for dark ones; this emulator does not follow
   (see stage 12). A real phone with three buttons was not checked.

## Open

- `rewarded_ads_enabled` and `smaller_amount_rewarded` are still in Firebase and in `design/remote-config/`. The app ignores them. Nothing was changed
  in Firebase or AdMob.
- `design/365Saver-1.0.1-final.zip` (20 MB) is not in git.
- No signed bundle was made and nothing was uploaded to Google Play.
