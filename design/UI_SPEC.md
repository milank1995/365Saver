# 365Saver UI spec

Changed by update 1.0.1 and its fixes: where `design/update-1.0.1/` (`fixes/` counts most) and this file or the prototype differ, the update counts.

The approved design. `prototype.html` is the source of truth for look, texts and motion: when this file and the prototype
disagree, follow the prototype and tell the owner. `screens-1` to `screens-4` show every page and panel in the dark theme, `screens-5` the main pages in the light theme.

How to read the prototype: styles are in the `<style>` blocks (later rules win), texts in `const T` as
`[Hinglish, English, Hindi]`, pages in `const V`, panels in `const SH`, icon paths in `const IC` (viewBox `0 -960 960 960`).
Sizes in px are dp (sp for text). The phone frame, the side panel, "Phone ka size" and the demo buttons are not part of the app.

## 1. What must not change

- Money logic, database, order of days, reminders, backup file, export, delete, share, widget updates and tests keep working.
  This is a UI job. The only logic changes are in section 7.
- All rules in `CLAUDE.md` still hold: money is `Long` in minor units, texts in all three languages, the app's own
  `stringResource`, English for code and file names.
- Features the prototype only pretends to have keep their real code; only their place and look change.

## 2. Look

Two full themes: dark, light, and "Same as phone" (default). A change applies at once, without a blink and without restarting.
In the light theme the page is pale and the boxes are white, but the one main card stays deep green glass. In the prototype
the light rules start with `.lite`; everything else is the dark theme.

| | Dark | Light |
|---|---|---|
| Page | `#0D2A22`, glows 62% and 50% | `#F0F5F2`, glows 24% and 16% |
| Text, muted text | `#FFFFFF`, `#C3D8D0` | `#14211C`, `#51605A` |
| Main card | glass on the page | solid `#12382D` with the two glows (62%, 46%) and a white 14% to 3% gradient on top; inside it all dark-page colours apply |
| Cards behind the Today card | faint white edges | `#5D8577`, `#A3BDB3` |
| Flat boxes, tiles, rows | white 8% | `#FFFFFF`, 1 dp line `#DFE8E4`, very soft shadow |
| Dividers | white 18% | `#DBE5E0` |
| Main button in the card | white, text `#0D2A22` | the same |
| Main button outside the card | white, text `#0D2A22` | `#1F6652`, white text |
| Selected choice in the card | mint `#A9E0CD`, text `#0D2A22` | the same |
| Selected choice outside the card | mint `#A9E0CD`, text `#0D2A22` | `#1F6652`, white text |
| Menu | `#17392F`, active mint with dark text | `#FFFFFF`, active `#1F6652` with white text |
| Saved day in the week | mint, dark tick | `#1F6652`, white tick |
| Accents outside the card | dark-page column below | light-sheet column below, but orange `#A8520D` |
| Status and navigation bar icons | light | dark |

White is only for the one main button (dark theme) and never for a selected choice. The celebration, the share card and the
home screen widget look the same in both themes.

**Page background**: the page colour with two soft glows drawn as radial gradients behind the header: left top in the page colour
(62%), right side about 250 dp down (50%). Strengths are for dark; light is in the table above. Both are plain gradients. No blur anywhere (`Modifier.blur`, `RenderEffect`):
cheap phones must stay fast. 

| Token | On dark pages | On light sheets | On dark sheets | Glow |
|---|---|---|---|---|
| green (saved) | `#A9E0CD` | `#1F6652` | `#86C5B1` | `#2F8F70` |
| orange (streak, pending) | `#FFC78F` | `#B85C12` | `#F0A765` | `#B8622A` |
| blue | `#A9D2F7` | `#2868A8` | `#8DBBE8` | `#2F74B8` |
| rose | `#FFB3C4` | `#B23F5C` | `#EE9BAE` | `#A83C5C` |
| violet | `#CFC3FF` | `#6253A3` | `#B8ABEA` | `#6654B0` |
| teal | `#98E2E8` | `#0F7480` | `#7CCBD3` | `#17808C` |

Muted text on dark pages `#C3D8D0`. Sheets: light `#FFFFFF`, dark `#14322A`.

**Colour meanings** (`MK`, `PK`, `GK`, `LK` in the prototype)
- Months Jan to Dec: blue, rose, green, orange, teal, violet, blue, green, orange, rose, violet, teal
- Places: Bank blue, UPI violet, Cash green, Other teal
- Goals: phone blue, trip teal, bike orange, home green, studies violet, wedding rose, emergency rose, other orange
- Plans: Light blue, Classic green, Double orange, Custom violet
- Glow of a page: Today = month of the opened day (green while closed), Calendar = shown month, Goal = goal, Plan = plan,
  Start date = chosen month, Language green, everything else teal

**Glass card**: gradient at 140 degrees from white 19% to white 7%, 1 dp border white 22%, radius 20, soft shadow.
One glass card per page, the main one. Every other box is flat, radius 20.

**Text**: the phone's font. Main tab titles 24 bold, other titles 20 bold. Big number 52 to 64 bold, tight letter spacing,
smaller when the currency is long so it never wraps or leaves the card. Body 15, small 13, nothing below 12.

**Spacing**: page sides 16. Between boxes 12. Between groups 20. Inside a card 20.

**Controls**: main button is a full pill, 52 high, colours in the table above, green on sheets. One main button
per page or panel; the second choice is plain text. Touch targets at least 44 where there is room. Switches 50 x 30.


**Menu**: floating pill, 16 from the edges, 68 high, four tabs of the same width (home, calendar, bars, flag), each with its icon above its name. The active
one has a coloured pill and the filled icon. It shows on Today, Calendar, Progress and Goal.

**Help**: a "?" beside the title of the four main pages opens three large lines about the page. It never opens by itself.

**Icons**: Google Material Symbols Rounded. One icon, one meaning: plan `tune`, change the amount `edit`, new challenge
`restart_alt`-like arrow, how it works `help`, "you could save" `trending_up`, starting soon `event_upcoming`.
The phone goal icon is custom: copy `g_phone` and `g_phoneF` from `IC`. Goals use filled icons in tiles.

## 3. Scrolling

- **Today never scrolls**, on any normal phone height. Its card shrinks on short phones and stops growing on tall ones, so
  it never has a big empty area inside:
  - Screen height 770 dp or more: card at most 408 high, number 76/84 (56 when the text is longer than 8 characters), 16
    above the number, 26 above the scale, week circles 40, 44 between card and week.
  - 700 to 770 dp: number 58/64. Below 700 dp: number 48/52, week circles 32, "First week" label hidden.
  - Height left over goes between the week and the row under it, never into the card.
- All other pages keep one natural size and scroll when the phone is short. Do not stretch or squeeze them.
- With a very large system font Today may scroll rather than cut text.

## 4. Nothing jumps

The owner is strict about this.

- **Today**: the card has the same size and place before opening, after opening and after saving. The row under the week
  always keeps its place, even when it is empty. Only the content of the card changes.
- **Progress chart**: while a finger slides, only the big number, the line under it and the dot change. The line under the
  number is one line with a fixed height. Do not recompose or resize the card. In the prototype this once made the card
  blink small and large, because that line wrapped to two lines.
- **Calendar**: 4, 5 or 6 weeks, the card keeps the same height; the rows change instead.

## 5. Pages

1. **First page** (step 1 of 2). Three amount cards, a coin that falls into a piggy bank about every 3 seconds, one headline, the total of a year, three language
   tiles, Start. The country is a button at the top. With animations off the coin stands half in the slot.
2. **Plan** (step 2 of 2). One large card with the chosen plan: the amount of a month is by far the largest figure, below it the daily range and
   the total of the year. Under it four equal boxes (Light, Classic, Double, Own), then the start row. "Change plan" from Settings is the same
   page with the end of the challenge instead of the year and without the start row.
3. **Country**: search, own region first, then all, each with its currency symbol in a coloured tile.
4. **Start date**: own calendar in the card, buttons Today and Tomorrow, then "Full 365 days" or "Only until 31 December".
   Rules in section 7.
5. **Today**: states `waiting`, `closed`, `opened`, `saved`, `saved on the last day`.
   - closed: "?" and "A new amount every day" with the smallest and biggest amount, one button. The whole card is the button.
   - The save button says "I saved 261", not "Saved 261", which reads as already done.
   - The total and the goal row show whole rupees (total rounded down, what is missing rounded up) for currencies whose unit is
     1 or more. Entries, export and calculations keep the exact paise.
   - Goal row near the end: "Only 1,820 to go" instead of "1,820 more to reach 100%".
   - opened: the number flips in, no date, no day number, no line. Bank/UPI/Cash and the save button are
     inside the card, "Change" in the corner (own amount, - and +).
   - saved: in the same place the total counts up from the old to the new value, the bar grows, "Remove" in the corner (asks first),
     "Next amount opens tomorrow" at the bottom. After about 1.7 seconds the reminder question or a celebration may come.
   - under the card: the week, then one row: pending days when closed, nothing when opened, the goal when saved.
     In the first week the days are 1 to 7 with "First week: n / 7".
6. **Calendar**: month total, bar, saved and pending counts, the days (three strengths of the month colour by amount, pending
   dashed orange, today ringed, future "?"), then a strip of the months that fills up; tap to jump, swipe to change month.
   A month without savings shows 0 and under it what is possible. Tapping today before it is opened goes to Today.
7. **Progress**: total, chart with So far / Full year / Months, slide to read any day (future days show the estimate),
   Extra saving, Withdrawal, four figures, 365 days in month colours, Kept in, extra entries. Everything stays visible.
   With nothing saved: 0, under it what is possible in a year, a dotted line with the dot at the start, one button
   (open, or save today's amount when it is already open), and "Already saved some? Add it".
8. **Goal**: without a goal eight tiles; a tap opens the amount panel. With a goal the goal icon fills from the bottom,
   percent, amount, date, four steps, the next milestone, Extra saving. "Remove goal" is in the edit panel; at 100% "Choose a new goal".
9. **Settings**: card with Day n / N, dates, Plan, New challenge. Box: Reminder (switch, tapping the row opens the panel),
   Widget, Backup and data. Box: Language, Country, Theme, Vibration. Four tiles: How it works, Share app, Rate app, Privacy.
   Then only "Version x". No goal row, no big "365".
10. **Share card**: five looks, switch "Challenge %" (by days, default) or "Amount". The exported picture is the card itself.
11. **Widget**: preview on a home screen, button "Add to home screen" pins the real widget. The real widget gets the same
    dark green look.

## 6. Panels

One frame for all: handle, close cross, soft glow in the panel's colour, coloured badge with an icon, title, at most one line,
content, one main button, plain text for the second choice. Swipe down closes. Sheets for choices, a centred dialog only for
confirming, the celebration takes the whole screen.

- **Reminder**: one question, one time (a tap changes it), "Yes, remind me" and "Not now". Only from Settings also "Turn off",
  "Show the notification" and "Phone's notification settings".
- **Day** (from Calendar): the day as a coloured leaf. Still to do: place, save, Change. Saved: Remove, which asks first.
- **Extra saving / Withdrawal**: big amount, live line "8,465 → 8,965" or what is available, quick amounts, place. The button
  is off until the amount is above zero.
- **Goal amount** and **Custom plan**: live line with the date or the year total. Off until the amount is valid.
- **Backup and data**: status, switch, Save file, Restore, Spreadsheet, and Delete all data as quiet red text. If automatic
  backup cannot be switched off by the app, show its state instead of a fake switch.
- **Theme**: three small previews that show the real look: page, green card, box.
- **Confirm** (remove, new challenge): red main button, Cancel as text.
- **Help when heavy**: old and new maximum side by side.
- **Celebration**: rays, falling confetti behind the text, trophy or goal icon, the total counting up, Share it, Continue.

## 7. Small logic changes

1. **Start date**: no past days. Latest is the next 1 January, but at least 60 days ahead. Default is today; when the next
   1 January is 7 days away or less, it is 1 January. "Only until 31 December" shows only when 30 days or more are left in
   the year, and not for 1 January.
2. **Waiting**: when the start is in the future, Today shows "Starting soon" with the days left and "Start today instead".
   Nothing can be opened or saved before the start and no reminder is sent. Existing challenges are not touched.
3. **Last day saved**: the bottom button is "New challenge", no "next day" text, no reminder question. Progress says
   "Challenge complete, n of N days".
4. **Estimate** = saved so far + (amounts of the days not yet saved, from today to the end) x (saved days / past days,
   at most 1). It can never be lower than what is saved. Integer math in minor units; add unit tests.
5. **Back from New challenge** returns to where the user came from, not to the language page.
6. English says "1 day", not "1 days": use plurals.
7. `versionName` becomes `1.0.0`, because nothing is released yet. Keep raising `versionCode`, otherwise it will not install
   over the version already on the phone.

## 8. Motion

Short and calm: 200 to 400 ms, ease out. Numbers run for about 0.9 s. Loops only on the first page, the closed or waiting card, the
chart dot and the celebration, and they stop when the page is not visible. When the phone has animations switched off, show
the final state at once.
