# Stage 13: preparing the release

1 January 2027. No signing key and no .aab was made, nothing was pushed, and no setting in Firebase, AdMob or Play Console was changed.
The one thing sent to Firebase is the names file of step 3. Unit tests: 87 run, 0 failed.

## 1. Settings

`load_timeout_ms` is 3000 again, in the app, in `ads_config.json` and in the template. `hide_when_empty` stays.

**Differences between the defaults of the app and `design/remote-config`: none.** All 55 values were compared by a unit test, and the template holds the same as the four files.

What is different from the files as they were first made in stage 11. If Firebase still has those, this is also the difference to Firebase; we cannot look into it.

| Value | Then | Now | Reason |
|---|---|---|---|
| `hide_when_empty` of the five banners | not there | true | Came with the new banner. A missing key counts as true, so Firebase needs no change |

With 3 seconds the ad at the start comes less often: the count begins with the start of the app, and in the debug build Google's SDK alone once took about 2.4 seconds.
It is off anyway. Without an ad in time the app simply opens.

## 2. What is in the release build

Looked up in the finished, unsigned release APK:

| Point | Result |
|---|---|
| Debug menu | Not in it. Times in the log and the test crash are not in it either |
| AdMob | Real app ID and the three real ad units. Google's test units are not in it |
| Ads, ad at the start, strict online | Off in the defaults. Firebase can switch them on |
| Privacy link | `https://sites.google.com/view/365-saver/home` |
| Version | 1.0.0, versionCode 9 (was 8), target API 36 |

## 3. Signed bundle and readable crash reports

- Every release build now sends the names file (R8 mapping) to Crashlytics. Before, this needed an extra option that Android Studio does not give.
- The upload task ran without a signing key and reported "Mapping file uploaded". It is part of `bundleRelease`, the task behind Generate Signed App Bundle.
- The signed bundle itself was not built. A readable crash report in the Firebase console was not checked.
- The build needs internet, because it stops when the upload fails. `-PnoUpload` leaves the upload out for a build that is only looked at.
- Android Studio must use Java 21 for Gradle, not its own Java 25. This project is already set to 21. The setting is in Settings > Build, Execution, Deployment > Build Tools > Gradle > Gradle JDK.

## 4. The phone

- The release-like build (versionCode 9) was installed over the old one. Nothing was uninstalled or cleared.
- The first installation date is still 30 December 2026. The app opens on Today and not on the setup, so the challenge is there. No crash in two starts.
- Time from the start command to a page that can be used: 1.4 and 1.3 seconds.
- This build has no Version menu. It shows only test ads, and ads are off. It sends usage data and crash reports to Firebase while "Share usage data" is on.

## 5. Was the app uninstalled or its data cleared on the phone today?

**No.** All commands of this project were searched: both happened only on emulators. The phone also still shows the first installation date of 30 December.

## Still open

- Not checked by us: the menu staying in its place on the five pages (light, dark, gestures, three buttons, ad place on and off), and the picture not jumping at the start.
- Open points of `reports/stage12.md`, the signed bundle, store text and screenshots, and the closed test.
