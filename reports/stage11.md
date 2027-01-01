# Stage 11: JSON settings, splash, ad at the start, strict online

1 January 2027. Tested on emulators with Android 8, 11, 12 and 16, with Google's test ads. Ads, the ad at the start and strict online are off by default.
Pictures and recordings are in `reports/stage11/`.

## Passed

1. **Everything off:** all main pages open; no ads SDK files, no ad request (Android 16).
2. **Real fetch:** with "Share usage data" on, all four settings arrived once and equal `design/remote-config/`. To prove that stored values count after a restart,
   the stored file on the emulator was changed; Firebase was not.
3. **Aeroplane mode from a fresh install:** set up, open and save a day, all pages, restart (Android 8).
4. **Splash:** frames looked at on Android 8, 11, 12 and 16 in both themes; slow start, from the reminder and the widget.
5. **Ad at the start:** shown and closed; no ad, no answer, too late, offline, second start on the same day, from reminder and widget, coming back, back from sharing.
6. **Strict online:** both modes at the start; `hard` in use; short gap; longer loss with typed text; save at the last moment; clock set back; switched off again;
   reminder button while covered.
7. **Click limit:** 2 clicks, an hour later, 3 clicks, next day. 2 real clicks on test ads; the third click and the times were set in the stored counters.
8. **Unit tests:** 86 run, 0 failed.

Also: broken, empty and wrong JSON; announcement once per id; own unit per page; video limit 0 and 2.

## Found and fixed

- With animations off the splash picture stayed until the screen was touched (Android 8 and 16). After the fix 32 of 32 starts showed the page.
- On a small screen with the largest font the navigation bar covered "Try again".

## Changed on the owner's wish

The page "Internet is needed" has a Wi-Fi icon and "Open Wi-Fi settings", after a picture of another app. It comes only when `strict_online` is on in Firebase.

## Not tested, or open

- On the owner's phone the app was only updated and opened once: the Today page came, no crash, the reminder is set for 20:00. Nothing was tapped there. On the slow emulator a start takes about 4 to 5 seconds from the icon and 2 to 4 from the reminder.
- Real ads: only the IDs in the release build were checked.
- TalkBack. The announcement was looked at in English only.
- On Android 12 the splash was not recorded again after the last fix, and the new internet page was not opened on Android 11 and 12.

## Choices made

- Android's own splash is only the plain colour; our animation follows.
- `medium` is checked at the start and when the app comes to the front. If the last time online is unknown, counting starts then.
- From 2 ad clicks the ad at the start is held back too.
- `support_email` is read but not shown anywhere yet.
- Firebase fetches at most every 12 hours, so a change can take that long plus one restart.
- The steps overlap in the same files, so the main code is one commit and not one per step.
