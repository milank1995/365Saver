# Stage 10: privacy policy page and AdMob IDs

1 January 2027. Tested on emulators; the phone got only the update. Nothing was pushed. Apart from Hosting (below) nothing was changed in Firebase, AdMob or Play Console.

## Result

| Step | State |
|---|---|
| Compare policy and Play answers with the app | Done by reading the code and the merged release manifest. No untrue statement found |
| Web page for Firebase Hosting | Files are ready (`web/`, `firebase.json`, hosting only). They were online for a few minutes and equal to the policy file; then the owner decided to do this step, so Hosting was switched off again. **Not online** |
| Public address | None now. The app links to `https://saver-d94a3.web.app/privacy.html`, which answers 404. Another address must be changed in the app |
| Privacy panel with a link to the policy | Looked at in English, Hindi and Hinglish. Opening the link was not tested |
| Real AdMob IDs | Only in the release build. Checked in its merged manifest; check and debug builds have Google's test ID |
| Phone | Updated from versionCode 7 to 8 over the old app, debug build. The savings file was identical before, after and once the app was opened |

Unit tests: 86 run, 0 failed.

## Differences between the two files and the app

The two files were not changed.

1. "Uninstalling does the same" is true for the phone. A copy in the user's Google backup can come back after a new install; the policy names that copy in another place.
2. "Delete all data" keeps a few marks of the phone: the choice for usage data, ad counters, the last time online. They hold no savings.
3. The policy names Remote Config only for "features on or off". It also brings announcements and can make the app ask for internet.
4. The app also reports the chosen theme and the kind of plan (not its amount). The policy names the app language, but not these two.
5. Play answers, "Contains ads: Yes": ads are built in but off. Yes is the safe answer.
6. Play answers, location and IDs "Required": with "Share usage data" off and ads off nothing is sent, so they are optional today. With ads on, Required is right.
7. The release manifest has `AD_ID`, `ACCESS_ADSERVICES_AD_ID` and `ACCESS_ADSERVICES_TOPICS` from the ads SDK, also while ads are off. This fits the answer "Advertising ID: Yes".
   Analytics itself has the advertising ID switched off.
