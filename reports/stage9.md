# Stage 9: the last check before Google Play

1 January 2027. Tested only on emulators of this PC: Android 16, 11 and 8, and Android 16 at tablet size. The owner's phone was not touched. Nothing was pushed,
uploaded or changed in Firebase, AdMob or Play Console. No `.aab` and no signing key were made.

## 1. Ready for release?

**The app: yes, for the closed test. The release: not yet.** No open fault in saving, totals, backup or reminders is known. What is missing can only come from
the owner: a privacy policy link, the signing key, the answers for Play Console, and a look at the app on the real phone (section 5).

## 2. Found and fixed

| Problem | Fix |
|---|---|
| Android closes apps in the background when it needs memory. After that the app always opened on Today, and typed text and the open panel were gone | Page, panel, month, plan choice and typed text come back. Checked on nine pages and panels, also in the release-like build. Two new tests |
| After undoing an early saving, with a withdrawal in between, the last point of the Progress chart could differ from the total | The chart always ends with the total. Found by the new tests |
| The phone's Google backup also took databases and settings files of Firebase | It holds only the savings and the app's settings. A real backup, uninstall and return was run on Android 11 and 16 with Android's local test storage |
| With a font of 130% Today scrolled a little on 392 x 814 phones | The gaps give way first (done in stage 8) |

## 3. Open, worst first

1. **No privacy policy link.** Google Play needs one. `design/store/privacy-policy.html` and `design/store/play-console-answers.txt`, named in `design/STAGE_9.md`,
   do not exist in the project, so the comparison with them **could not be done**. Section "What leaves the phone" below lists what they must say.
2. **Europe:** the usage switch is off there by default, and then Remote Config is not fetched. So there are no ads and no forced update for those users until they
   switch it on. This follows the rules in `CLAUDE.md`; it is a decision for later, not a fault.
3. The Privacy text in the app names phone model and country. Firebase Analytics also notes the Android version, the phone's language, a random installation number and
   a rough place taken from the internet address. The policy page should say so; the text in the app could.
4. On 360 x 640 phones with a font of 130% or more Today scrolls a little.
5. The bars for the months below the calendar are 29 to 30 dp wide (67 dp high), less than the 48 dp of the rule: 13 of them share one row. The arrows
   do the same and are big enough. With a font of 200% on a 360 dp phone the days of the calendar are 42 dp wide, because seven share the row.
6. Known limits, unchanged: a reminder is skipped when the phone is off at that time, and with the app closed the widget can be up to 30 minutes late after midnight.
7. Once, on Android 8, one picture showed the "Delete all data?" dialog only partly drawn. It was opened 20 more times and was right every time.

## 4. What was checked

**Money and dates.** 75 unit tests, 0 failures. `LedgerTest` adds every plan in 19 currencies, plays whole challenges with random actions and counts total, streak,
percent and calendar a second time; also summer time, time zones, 29 February and starts around New Year.
On the emulator: midnight with the app open, clock back to 29 December and forward again (total and saved days unchanged).

**Backup (release-like build).** Save file, delete all data, new challenge, restore: all five main pages were identical, pixel by pixel. A cut-off file, a foreign file, an empty
file and a file of a newer version each show a clear message and change nothing. The spreadsheet file is written correctly.

**Phones**

| What | Result |
|---|---|
| Every page and panel, Android 16, light and dark | Passed, names and touch areas too, except point 5 |
| Every page and panel from a fresh install, Android 11 (gestures) and Android 8 (three buttons) | Passed, light theme |
| Font 200%: 360 x 640, 392 x 814, 412 x 915, three languages, main pages; every panel in English on 360 x 640 | Nothing cut off or covered |
| Tablet 800 x 1280 and 1280 x 800, font 100% and 200%, English and Hindi, main pages | Passed. The page stays in the middle, 560 dp wide |
| Font 100% and 130%, all sizes and languages | Done in stage 8 with an ad place |
| Reminder at 20:00, new time zone, saved day stays quiet, no permission | Passed (Android 16). After a restart: passed on Android 11 and 8 |
| Widget: opened, saved, dark theme, new day after midnight with the app open and closed | Passed |
| Aeroplane mode from the first start | Passed (stage 8, release-like build) |

**Release-like build** (`check`: the release build with the debug key)

- versionName 1.0.0, versionCode 7, target API 36. Google Play asks for API 36 for new apps since 31 August 2026
  ([Play Console Help](https://support.google.com/googleplay/android-developer/answer/11926878?hl=en)).
- Holding the version line does nothing, and no text of the debug menu is in the file. The log of a normal use has no amounts.
- Size 5.3 MB (2.3 MB before the ads library). All libraries in `app/build.gradle.kts` are used.
- Cold start, 7 times on the emulator: 1.0 to 1.7 seconds. The slowest page is Progress: one frame took about 0.7 seconds when it was first opened. The emulator is much slower
  than a phone, so smoothness must be judged on the phone.

**Permissions in the finished app**

| Permission | Why |
|---|---|
| INTERNET, ACCESS_NETWORK_STATE | Firebase and AdMob |
| AD_ID | AdMob. Play Console asks about it. Analytics does not collect the ID |
| POST_NOTIFICATIONS | The reminder |
| RECEIVE_BOOT_COMPLETED | Sets the reminder again after a restart |
| ACCESS_ADSERVICES_AD_ID, ACCESS_ADSERVICES_TOPICS | Added by the ads library |
| WAKE_LOCK | Added by Firebase Analytics |
| FOREGROUND_SERVICE | Added by WorkManager, which came with the ads library |
| BIND_GET_INSTALL_REFERRER_SERVICE | Added by Firebase Analytics: from where the app was installed |
| DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION | Android's own library, only inside the app |

**What leaves the phone**

- Usage switch off: nothing. Measured in stage 8 with internet on: 0 bytes.
- Usage switch on: names of pages, buttons and options from the fixed lists in `growth/Names.kt`, crash reports, and what Firebase adds by itself (point 3 above).
- Amounts, day numbers, dates and typed text: none, by reading the code, the events and the log.
- With ads on, later: the advertising ID and a rough place, to Google AdMob. The Privacy panel has a text for it that shows only then.
- The phone's Google backup and a file that the user saves or shares: only when the user has it on or does it.

**Not tested**

- The owner's phone, and other makers' battery savers (Xiaomi may stop reminders).
- Real ads, the real rating window and real updates: they need the real IDs and the app on Google Play. Google's test ads and stand-ins were used.
- Google backup into a real Google account. Only Android's local test storage was used.
- Listening with TalkBack. Names and touch areas were read by a program.
- Whether events and readable crash names arrive in the Firebase console.
- The panels in Hindi and Hinglish at 200%, and Android 8 and 11 in the dark theme.
- The final signed bundle.

## 5. Needed from the owner

| What | Where |
|---|---|
| Three AdMob IDs, when ads should start | `app/build.gradle.kts`, lines 19, 20 and 21, between the quotes. Then `ads_enabled` in Firebase Remote Config |
| Privacy policy page with a public link | Play Console, App content. The app has no place for a link now; it only shows its own Privacy text |
| The two files of `design/store` | Put them into `design/store/`, then they can be compared |
| Signing key | Made and kept by the owner, never in this folder. Not set up yet in `app/build.gradle.kts` |
| Real release build with readable crash names | `gradlew.bat bundleRelease -PuploadMapping`. It sends the names file to Firebase |
| A look at the phone | Install over the old version, open and save a real day, wait for one reminder, restart the phone |
| A look into the Firebase console | Events and crash reports arrive |

Pictures: `reports/stage9/`. Every page in English in both themes, the five main pages in Hindi (`hi`) and Hinglish (`hi-Latn`).

## Owner ke liye, chhote mein

- App closed test ke liye taiyaar hai. Paise, tareekh, backup, reminder aur widget ke test pass hue.
- Chaar kamiyan mili aur theek ho gayi. Sabse badi: phone app ko peeche se band kare to ab wahi page wapas khulta hai.
- Release se pehle aapse chahiye: privacy policy ka link, signing key, aur apne phone par ek baar check.
- Ads abhi band hain. AdMob ke teen ID milne par hi chalu honge.
