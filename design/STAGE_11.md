# Stage 11: everything by remote, splash, app open ad, strict online

Read `CLAUDE.md`, `design/GROWTH_SPEC.md` and the last report in `reports/` first. If `design/STAGE_10.md` has not been done yet
(no `reports/stage10.md`), do it first, with the IDs below. Where this file differs from `GROWTH_SPEC.md`, this file wins;
update `GROWTH_SPEC.md` section "Remote Config" and `CLAUDE.md` to match. One commit per step.

## IDs

- AdMob app ID (in the app, cannot be changed by remote): `ca-app-pub-8262479902787896~6322629366`
- `main_banner`: `ca-app-pub-8262479902787896/5301191732`
- `smaller_amount_rewarded`: `ca-app-pub-8262479902787896/8815620282`
- `splash_appopen`: `ca-app-pub-8262479902787896/1361946723`

Only release builds use these. Debug and `check` builds always use Google's test IDs, whatever Remote Config says.

## 1. Four JSON settings

The old single keys (`ads_enabled`, `ads_banner_today` and so on) go away. The Firebase project already has four published JSON
parameters: `ads_config`, `app_config`, `announcement_config`, `strict_online`. Their exact content is in
`design/remote-config/*.json`. Put the same content into the app as defaults. Do not change anything in Firebase.

Reading them:
- Each JSON is read on its own. Broken JSON, a wrong type or a missing key uses the app's default for that key, never a crash.
  Unknown keys are ignored. Numbers are kept in sensible limits (for example days 0 to 365, seconds 0 to 60).
- A `unit_id` counts only if it starts with `ca-app-pub-8262479902787896/`. Otherwise the built-in ID is used.
- The last good values are kept on the phone. New values are used from the next app start, except `strict_online` switched off,
  which helps at once.
- The app never waits for Firebase, not on the first start either.
- "Share usage data" off: nothing is fetched, as today. Then the built-in defaults count, so ads and strict mode are off.

`ads_config`
- `ads_enabled` is the main switch, then the switch of the format, then the switch of the place. All must be true. If no ad can
  appear in this session, the ads SDK does not start.
- `min_saved_days`: no ad of any kind before this many saved days.
- Each page has its own banner entry with its own unit id. Pages with the same unit id share one banner view, so changing pages
  does not reload it. Pages with a different id get their own. All "Banner layout" rules stay.
- `shimmer` false: the place shows a still box while loading.
- `click_cap`: counts ad clicks per day on this phone. At `soft_limit` banners are hidden for one hour, at `hard_limit` no ads at all
  until the next day. The page does not jump: a hidden banner leaves the quiet saving tip until the next app start.
- `smaller_amount_rewarded.max_per_day`.

`app_config`: `min_version_code` above the installed version opens the immediate update. If Play has no update to offer, the app
opens normally. `review_*` rule the rating question.

`announcement_config`: a small panel in the app's style, in the app's language, English if that text is empty. Shown once per
`id`, never in setup, over another panel or on the splash. No title and no message: nothing is shown. Plain text only.

## 2. Splash

- The app icon's own picture: the calendar piggy bank settles in softly, the gold coin drops in from above, a tiny bounce, then
  Today. About one second in all. Use the vector files in `design/app-icon/`, no new picture and no library.
- One splash only: the system splash of Android 12 and newer hands over to ours without a jump, blink or colour change. Same look on
  Android 8 to 11.
- If the app needs longer, the picture breathes slowly until it is ready. If it is ready sooner, the animation still ends first.
  No spinner, no text, no artificial waiting.
- Opened from the reminder or the widget, or coming back while the app is still in memory: no animation.
- Light and dark colours follow the theme chosen in the app. "Remove animations" in the phone: a still picture, half a second.
- TalkBack says the app name once.

## 3. App open ad (off)

- Order: splash, then the ad if it is allowed and loaded, then Today. Loading starts with the splash animation. After
  `load_timeout_ms` from the start the app opens, and an ad that arrives later is never shown.
- Only if all three switches are true, `min_saved_days` of this entry is reached, less than `max_per_day` were shown today, consent
  is settled, and the click cap is not reached.
- Never from the reminder or widget (as the two switches say), never when coming back from sharing, a file picker, the browser,
  another app or an ad. There is no ad on coming back at all.
- While it is off it is not loaded and the splash is not one moment longer.

## 4. Strict online (off)

- `enabled` false: the app works without internet as now. This is the default.
- `medium`: works offline for `offline_days_allowed` days after the last time internet was really there, then it asks for internet.
- `hard`: needs internet at the start and while in use.
- "Internet" means a connection that Android has checked, not only Wi-Fi switched on.
- At the start: the splash picture stays and under it "Internet is needed", "Your savings are safe on this phone" and the button "Try
  again". It opens by itself when internet returns.
- While in use (`hard`): wait `grace_seconds`, then cover the page with the same message. A save that has begun is finished first. Open
  panels and typed text are still there afterwards. Back closes the app as usual.
- The reminder and widget go on working. A clock that was set back does not lock anyone out.
- Texts in English, Hindi and Hinglish. Events: `offline_blocked` with `mode`, no other data.

## 5. Checks

Use the debug menu to load any of these settings without Firebase: everything off, everything on, each place alone, broken JSON,
empty JSON, wrong types, a foreign unit id.

1. Everything off: all pages and the start look and feel as before, apart from the splash. No ads SDK, no ad request.
2. Real fetch once on an emulator: the four settings arrive from Firebase and are used after a restart.
3. Aeroplane mode from a fresh install with default settings: the app works fully.
4. Splash: Android 8, 11, 12 and the newest, both themes, slow start, from the icon, reminder and widget. Record it and look at the
   frames: no double splash, no white flash.
5. App open ad with test ads: shown, no ad, slow ad, second start on the same day, from the reminder, back from sharing.
6. Strict online: each mode at the start and in use, net lost during a save, lost for 5 seconds, clock set back, switched off again.
7. Click cap with test ads: 2 and 3 clicks, next day.
8. All unit tests, with new ones for reading the settings, the offline days and the click cap.

Write `reports/stage11.md` (passed, failed, not tested) and put screenshots and the splash recording in `reports/stage11/`. End with a
short summary in simple Hinglish for the owner.

## Working rules

- Work only on an emulator. Do not install on, uninstall from or clear data on the owner's phone.
- Do not wait for an answer. For a small choice take the simplest option that follows the spec and write it down. If a step
  cannot be done safely without the owner, skip it, write it down and go on.
- Commit locally after each step. Do not push, publish, upload or send anything, and do not change anything in Firebase,
  AdMob or Play Console.
- Do not build an `.aab` and do not create a signing key.
- Never delete the owner's files. Never write passwords or keys into the project.
- Never call something passed that was not really run.
