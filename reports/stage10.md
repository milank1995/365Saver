# Stage 10: privacy policy page and AdMob IDs

1 January 2027. Tested only on emulators. Nothing was pushed or uploaded, and nothing was changed in Firebase, AdMob or Play Console.

## Result

| Step | State |
|---|---|
| Compare policy and Play answers with the app | Done by reading the code and the merged release manifest. No untrue statement found |
| Web page for Firebase Hosting | Files are ready (`web/`, `firebase.json`, hosting only). **Not online:** the Firebase login waits for the owner |
| Public address | Will be `https://saver-d94a3.web.app/privacy.html`. **Not opened or checked yet** |
| Privacy panel with a link to the policy | Looked at in English, Hindi and Hinglish. The link leads nowhere until the page is online |
| Real AdMob IDs | Only in the release build. Checked in its merged manifest; check and debug builds have Google's test ID |
| Phone | **Not updated:** at the end it was no longer connected |

Unit tests: 86 run, 0 failed.

## Differences between the two files and the app

The two files were not changed.

1. "Uninstalling does the same" is true for the phone. A copy in the user's Google backup can come back after a new install; the policy names that copy in another place.
2. "Delete all data" keeps a few marks of the phone: the choice for usage data, ad counters, the last time online. They hold no savings.
3. The policy names Remote Config only for "features on or off". It also brings announcements and can make the app ask for internet.
4. The app also reports the country picked in the app as a user property. The policy names only a rough place from the internet address.
5. Play answers, "Contains ads: Yes": ads are built in but off. Yes is the safe answer.
6. Play answers, location and IDs "Required": with "Share usage data" off and ads off nothing is sent, so they are optional today. With ads on, Required is right.
7. The release manifest has `AD_ID`, `ACCESS_ADSERVICES_AD_ID` and `ACCESS_ADSERVICES_TOPICS` from the ads SDK, also while ads are off. This fits the answer "Advertising ID: Yes".
   Analytics itself has the advertising ID switched off.
