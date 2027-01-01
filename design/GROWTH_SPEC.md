# 365Saver: icon, analytics, crash reports, remote switches, ads

Goal: learn where people stop, fix crashes, and be able to switch ads on later without an update. Ads are built in but OFF.

## 1. Promises that must stay true

- The amounts saved, the total, the goal amount, a goal name typed by the user, entries, notes, custom plan amounts and the
  chosen dates never leave the phone. Not in events, not in user properties, not in crash logs, not in log messages.
- The challenge works fully without internet. No screen waits for the network. If Firebase or ads fail, nobody notices.
- No account, no user ID.

## 2. App icon

Use the three files in `design/app-icon/` as the adaptive icon: background, foreground, monochrome (themed icons).
Replace the old icon everywhere: launcher, splash screen, share card logo, notification (small icon stays a plain white
shape made from the monochrome file). Check it round, square and themed.

## 3. Firebase

Libraries through the Firebase BoM: Analytics, Crashlytics, Remote Config. Look up current versions and setup steps in the
official documentation, do not rely on memory. Hide them behind one small interface in its own package (for example `growth/`),
so screens never call Firebase directly and tests use a fake.

- The advertising ID is not collected by Analytics: switch it off, and switch ad personalisation signals off.
- Crashlytics: upload the R8 mapping file for release builds. Debug builds send nothing.
- Settings gets one new switch "Share usage data" (all three languages) with one line: "Helps fix problems. Never includes
  your amounts." It controls Analytics and Crashlytics.
  Default: on. Default off when the phone's region or the country chosen in the app is in the EEA, the UK or Switzerland.

### Events

Collected by Firebase without code, do not build them again: `first_open` (install), `app_remove` (uninstall), `app_update`,
`session_start`. With AdMob also `ad_impression` and `ad_click`.

**Every page and panel:** `screen_view`, sent by hand because this is Compose. `screen_name`: a fixed English name such as
`today`, `calendar`, `progress`, `goal`, `settings`, `setup_plan`, `panel_bank`.

**Every button:** one event `button_tap` with `button` (fixed English name, such as `open_day`, `save`, `share`) and `page`.
Send it from one shared button component or modifier, so no button is forgotten. Do not make a separate event per button.
Calendar cells send `calendar_day` WITHOUT the day number, because the day number is the amount. The same for any choice that
shows an amount. Typing in a field sends nothing.

**Important moments:**

| Event | When | Parameters |
|---|---|---|
| `setup_complete` | Start pressed | `plan`: light, classic, double, custom. `start`: today, future |
| `day_opened` | a day is opened | none |
| `first_day_saved` | first day saved | none |
| `day_saved` | any day saved | `kind`: today, late. `place`: bank, upi, cash, other |
| `day_undone` | a save is undone | none |
| `smaller_used` | smaller amount taken | `by`: free, video |
| `streak_7`, `streak_30`, `streak_100` | reached for the first time | none |
| `streak_lost` | a streak of 3 or more ends | none |
| `goal_created` | goal saved the first time | `kind`: phone, trip, bike, home, study, wedding, safe, other |
| `reminder_set` | reminder switched | `state`: on, off |
| `reminder_opened` | app opened from the reminder | none |
| `widget_set` | widget placed or removed | `state`: on, off |
| `share_sent` | share sheet opened | `mode`: percent, amount |
| `backup_made`, `backup_restored` | file saved, file read | `type`: file, sheet |
| `challenge_complete`, `challenge_restarted` | last day saved, new challenge started | none |
| `banner_result` | first answer for the banner in a session | `result`: shown, empty, error |

User properties: `app_language`, `plan`, `theme`. Nothing else.

Keep all names in one Kotlin file, so a name is never typed twice. A test checks that every parameter value comes from a
fixed list.

### Remote Config

Four JSON parameters. Their content in Firebase is in `design/remote-config/*.json`, and the app has the same content as defaults
(`RemoteValues.kt`; a test compares them). Each JSON is read on its own: broken JSON, a wrong type or a missing key gives the
default of that key, a number outside of its range the nearest allowed one. The last values are kept on the phone and new ones
count from the next app start. Only `strict_online` switched off helps at once. The app never waits for Firebase. With "Share
usage data" off nothing is fetched and the defaults count.

`ads_config` (an ad needs the main switch, the switch of its kind and the switch of its place)

| Key | Default | Meaning |
|---|---|---|
| `ads_enabled` | false | main switch for every ad |
| `banner_ads_enabled`, `rewarded_ads_enabled` | true | switch of the kind |
| `app_open_ads_enabled` | false | switch of the kind |
| `min_saved_days` | 7 | no ad of any kind before this many saved days (0 to 365) |
| `click_cap` | on, 2, 3 | clicks a day on this phone: from `soft_limit` no banner and no ad at the start for an hour, from `hard_limit` no ads until the next day (1 to 100) |
| `today_`, `calendar_`, `progress_`, `goal_`, `setting_bottom_banner` | on, Today off | `enabled`, `unit_id`, `shimmer` (show it while the first ad loads), `hide_when_empty` (no space without an ad), both true. Pages with the same unit id share one banner |
| `smaller_amount_rewarded` | on, 1 | `enabled`, `unit_id`, `max_per_day` (0 to 20) |
| `splash_appopen` | off | `enabled`, `unit_id`, `min_saved_days` 14, `max_per_day` 1, `load_timeout_ms` 3000 (0 to 10000, counted from the start of the app; on a slow phone or connection the ad then often comes too late and is left out), `skip_from_reminder`, `skip_from_widget` |

A `unit_id` counts only if it starts with `ca-app-pub-8262479902787896/`. Only release builds use it; all others ask for test ads.

`app_config`: `support_email`, `min_version_code` (below it the update must be accepted), `review_enabled`, `review_min_streak` 7
(1 to 365), `review_cooldown_days` 60 (0 to 365).

`announcement_config`: `active`, `id`, `title` and `message`, each with `en`, `hi`, `hi-Latn`. Shown once per `id`.

`strict_online`: `enabled` false, `mode` `medium` or `hard`, `offline_days_allowed` 3 (0 to 365), `grace_seconds` 10 (0 to 60).
Event `offline_blocked` with `mode`, when the app starts to ask for internet.

## 4. Ads (AdMob)

- While no ad can appear in this start: the ads SDK is not started, no ad is requested, no consent question appears, no empty space is
  left on any page.
- When on, the order is: consent (Google UMP) where it is needed, then start the SDK, then request ads. Settings then shows
  "Privacy choices" where UMP says it is required.
- Banner: on the five main pages (Today, Calendar, Progress, Goal, Settings). See "Banner layout" below.
- Rewarded: only when the three smaller amounts of the month are used up. The button says clearly that a video follows and what
  it gives: one more smaller amount today. Reward only after the video is finished. At most `max_per_day`.
- At the start (off): splash, ad if it is loaded in time, Today. Only from the icon and after a fresh start, never on coming back.
- Never: in setup, in panels or dialogs, on celebrations, other full screen ads.
- Debug builds always use Google's official test ad units. Real IDs come from the owner. Ad content rating: G.

### Banner layout

- Place: the very bottom of the screen, full width, UNDER the app's navigation bar and above the system gesture area. Not
  between the page and the navigation bar: Google names that as a discouraged place. No line, no gap, no rounded corners and no
  side margins on the ad. The navigation bar keeps its own 16 dp distance to it.
- Size: anchored adaptive banner for the full window width. Use the standard one, not the large one. Ask the SDK for its height
  before loading and reserve exactly that height. Never use a fixed number.
- One banner view shared by all five pages, kept in the app frame outside the page content. Changing pages must not reload it
  or make it blink. Refresh time is set in AdMob, the app has no own refresh timer.
- It takes its own space: it never covers content and never floats. Lists end above it. When the keyboard, a panel, a dialog
  or a celebration is open, no ad can be tapped behind it, and with the keyboard open the slot is hidden.
- **The space is there only when an ad is showing or the first one can load.** Offline, without an ad or before the consent the page
  has the full height. An ad that is showing stays when the internet drops. "Internet" means a connection that Android has checked.
- When the space comes back, it does so at once on a quiet page. On Today and below an open panel it waits for the next page,
  so that nothing moves under the finger. It goes away at once everywhere.
- Opened offline: the consent and the ads start when the internet is back, without a restart, but not on Today or below a panel.
- Sheets stand on the ad and do not cover or dim it. Centre dialogs and the celebration lie over the whole screen.
- On phones with swipe navigation the system's line is hidden while banners are on, so that the ad touches the bottom edge. Phones with
  three buttons keep them.
- Calendar fits without scrolling, with and without the ad. If its rows would get below 32 dp, it shows no banner.
- Page switches: if a page's own entry is off, that page has no slot and uses the full height.

**Shimmer while loading**

- Exactly the size of the ad, straight on the page colour: 7% white with a band of 20% that moves from left to right in 1.3 seconds at an
  even speed. On a pale page the dark text colour does the same. No text, no border, nothing that looks like a real ad.
- Only while the first ad loads and there is internet. The ad comes with a 150 ms fade. The size does not change.
- With "remove animations" switched on in the phone it stands still. TalkBack ignores it.
- No ad: the space goes away. New requests in the background after 30 s, 60 s, 2, 4 and then every 10 minutes, and at once when the
  internet comes back. Only with `hide_when_empty` false the space stays and shows one quiet saving tip (three languages, not tappable).

**Today with a banner**

Today still never scrolls and the card still keeps one size and place in closed, open and saved state. Measured in the
prototype with 76 dp taken away, the page as it is overflows: up to 24 dp on normal phones and up to 76 dp on small ones.
So:

- The height for Today is the space above the navigation bar AFTER the slot is taken. Calculate the card from that height, once,
  for all three states.
- Give up space in this order: gaps between blocks (never below 12 dp), then card height (never below 294 dp). In this step
  text sizes and the main button stay as they are.
- If that is not enough, the page takes the sizes of a shorter phone (smaller number, no "First week" line), one step after the other.
- If it still does not fit, for example on a small phone or with large system text, Today shows no banner. The page wins, not
  the ad. The other four pages keep theirs.

## 5. Rating question and updates

- Play In-App Review, asked after the 7 day streak celebration is closed, at most once in 60 days. No own "Do you like the
  app?" question before it. Settings > Rate app opens the store page.
- Play In-App Updates: a flexible update by default; an immediate one only below `min_version_code`.

## 6. Also change

- The Privacy text inside the app and `CLAUDE.md` said there is no internet permission and nothing is sent. Rewrite both to
  match this file. The in-app Privacy tile shows the short text and links to the privacy policy page (address from the owner).
- `versionCode` goes up.

## 7. Checks

1. Aeroplane mode, fresh install: setup, open, save, all pages work.
2. `ads_enabled` false: log shows no ads SDK start and no ad request.
3. `ads_enabled` true with test ads: banner, rewarded video, no ad filled, no internet, consent question (use the UMP test
   region), both themes.
4. Banner on all five pages at 360 x 640, 360 x 740, 392 x 814 and 412 x 915 dp, in three languages and with system text at 100%
   and 130%: Today does not scroll, nothing is covered or cut, the card has the same size closed, open and saved, and nothing moves
   when the ad arrives, fails or the page changes.
5. Read every event in the Analytics debug view: no amount and no typed text anywhere.
6. "Share usage data" off: nothing is sent.
7. Every button in the app sends `button_tap` once, and only once.
8. A test crash in a test build arrives in Crashlytics with readable names.
