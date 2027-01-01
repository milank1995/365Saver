# Stage 10: privacy page and real ad IDs

Small stage. Read `CLAUDE.md` and `reports/stage9.md` first. One commit per step.

1. **Compare.** Read `design/store/privacy-policy.html` and `design/store/play-console-answers.txt` against what the app and its
   SDKs really do, including the merged manifest. List every difference in `reports/stage10.md`. Do not change those two files.
2. **Web page.** Put the policy online with Firebase Hosting, in the Firebase project of `app/google-services.json`. Use a
   folder `web/` that holds only `privacy.html` (a copy of the policy) and a plain `index.html` with the app name and a link to it.
   Only deploy hosting, nothing else in Firebase. If a sign-in is needed, stop and tell the owner exactly what to type and click;
   the owner signs in. If step 1 found a statement in the policy that is not true, do not deploy: report it first.
   Open the public address without being signed in and check that it loads.
3. **In the app.** The Privacy panel gets a link "Full privacy policy" (three languages) that opens this page in the browser.
   Without internet the panel's own text still works. Keep the address in one place.
4. **Privacy text in the app.** Add what stage 9 found missing, in plain words: Android version, phone language, a random
   installation number, a rough place from the internet address, where the app was installed from. Keep it short.
5. **AdMob IDs.** Put in the three real IDs if the owner gave them in the message. Release builds use them, debug and `check`
   builds keep Google's test IDs. `ads_enabled` stays false. Never tap a real ad. If the IDs were not given, skip this and say so.
6. **Phone.** If the owner's phone is connected: install as an update over the old version, so the savings stay. If Android
   refuses because the signature is different, stop. Never uninstall and never clear data.

At the end: run all unit tests, and write in `reports/stage10.md` what passed, what failed and the public address of the policy.
No `.aab` and no signing key in this stage. Nothing is uploaded to Play Console.
End with a short summary in simple Hinglish for the owner.
