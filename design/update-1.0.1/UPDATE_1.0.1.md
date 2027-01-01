# Update 1.0.1: make it clear at first sight

A real first-time user was confused:
- First page: amount and date keep changing, he did not know what was going on.
- Today: the card said "9 January" although it was another day.
- Today: he tried to drag the line with the dot. It looks like a slider but does nothing.

Goal: somebody who hardly reads understands the app. One idea only: **every day a new amount, save that much.**
The random calendar date and the day number disappear from everything the user sees. They stay in the code.

Read `CLAUDE.md` first. `dark/` and `light/` show the wanted look of the same 15 screens (in Hinglish). Where a picture and this
text differ, the text wins; the numbers in the pictures are examples. Keep the existing style, cards, motion rules and all three
languages. One commit per part.

1.0.0 (versionCode 10) is in Google's review. This is versionName 1.0.1, versionCode 11.

## 0. Both themes

- Build every part for light and dark at the same time and look at both before its commit.
- Only colours from `Theme.kt`, `Palette.kt` and `Accent.kt`; no fixed colour in a screen. New needs (gold card, gold total, piggy)
  get a named colour there with a light and a dark value.
- The gold of the yearly total is too pale on the light page: use a dark gold there, as in `light/01-first-page.png`.
- Light: plan tiles and boxes are white with the usual thin shadow, the chosen one dark green with white text. Dark: see-through
  tiles, the chosen one mint with dark text.
- Text at least 4.5:1, icons and large figures at least 3:1 in both themes, also the names in the menu that are not chosen and the "?".
- "Same as phone" still switches at once without a blink.

## 1. First page (01)

- Replaces `DemoCard`. Remove that file and what only it used.
- Top: app name on the left, country on the right as a small button ("₹ India") that opens the country page. The country row below
  the languages goes away.
- Picture: three cards with amounts, the middle one gold with the label "Today", a small arrow, below it the piggy bank
  (`piggy.svg`, turn it into a vector drawable, no new library).
- The amounts are the units 28, 142 and 315, the yearly total is that of the Classic plan for 365 days, all in the chosen country's
  money. They change at once with the country. Long amounts shrink, they never break or get cut off.
- Below: headline, "In 1 year", the total large, one quiet line with the lock, the three languages, the button.
- Motion, played once: the cards come in, the middle one turns gold, a copy of it drops into the piggy, the piggy gives a tiny nod,
  everything stands still. About 2.5 seconds, never a loop. Coming back or changing language, country or theme does not play it again.
  With animations removed the finished picture shows at once.
- Fits without scrolling down to 640 dp: the picture shrinks first, texts and buttons keep their size. It scrolls only with very
  large fonts.
- "Language" opened from Settings shows only the languages, without the picture.
- TalkBack: the picture is one element, described by headline and total.

## 2. Plan page (02)

- Title "How much do you want to save?". The big card with the curve, "smallest", "biggest" and the four small tiles go away.
- Three tiles below each other: Light, Classic (chosen), Double. Each: name, "{min} to {max} a day", on the left "About a month" with
  the largest figure, on the right "In a year" with the total, clearly smaller than the month. A tick on the chosen one.
- Month: average, rounded to two significant digits. Total: exact, as now.
- If the challenge ends with the year, "In a year" becomes "By 31 Dec" and the figures are for that time.
- Below, two boxes side by side: "Own plan / Choose yourself" opens the existing sheet for the own maximum; "Start / Today" opens the
  start page. After an own maximum was set, that box is the chosen one and shows "Up to ₹500", and the three tiles have no tick.
  Another date shows as "5 Jan".
- "Change plan" from Settings uses the same page without the start box; its figures count as they do now, with "By {end date}".
- Long currencies and large fonts: the two figures go below each other, never cut off. Scrolling is allowed here, the button stays at
  the bottom.

## 3. Today card (03, 04, 06)

- No calendar date of the number on the card and no "Day x of the year". Today's real date below the page title stays.
- The line with the dot and its two end amounts are removed from the closed, opened and "starting soon" card. The green progress bar
  with the total on the saved card stays.
- Closed: below "₹ ?" stands "A new amount every day, ₹1 to ₹365" with the limits of the plan. Button "Open today's amount".
- Opened: label "Today's amount", button "Change" (pen) on the right, the amount, the same line with the limits, then "Where did you
  keep it?" above Bank / UPI / Cash, then the white button.
- Saved: the button "Undo" becomes "Remove" and asks first with the existing dialog (`Panel.RemoveDay`), also on Today. At the bottom
  "Next amount opens tomorrow", without hours.
- The free room is used by the gaps. The card keeps its size and place in all states, as the rules in `TodayScreen.kt` say; nothing
  may jump, also with an ad and on short phones.
- The colour of the page may still follow the month of the number.

## 4. Change the amount (05)

Replaces "Smaller (3)".

What the user sees:
- "Change" opens a sheet: "How much did you save today?", a large amount between − and +, the line "The card said ₹192", and the
  button "I saved ₹100".
- It starts with the amount of the card. − and + move in sensible round steps for that size (holding repeats). A tap on the amount
  opens the number keyboard. Use `Money.parse`.
- Smallest amount: one unit of the country. Empty or 0: the button is off.
- Above the daily maximum and above three times the card's amount: the first tap on the button asks once in the same sheet
  "₹9,600, is that right?", the second tap saves. No extra dialog.
- The same button is in the sheet of a pending day in Calendar; there the title is without "today".
- After saving, Today and the calendar show the real amount.

What it means:
- The day is complete, its number is used up, the streak goes on.
- Only the yearly total changes, by the difference. **The amounts of the coming days never change.** Nothing is spread over other days.
  Example, Classic, card ₹96: saved ₹50 makes the total ₹66,749, saved ₹150 makes it ₹66,849.
- Removing takes the whole entry back; the day shows the card's amount again.
- Goal date, estimate, average, biggest day, chart, months, places, share card, widget, CSV and progress use the real amount.
- One very large amount must not make all other days of the heat map and the calendar pale: cap the shade at the plan's daily maximum.
- Change of country: these amounts move to the new scale together with the extras, with the same rounding rule, and per place the sum
  still fits.
- If the last 5 saved days were all less than half of the card's amount, the existing "lighter plan" panel may come, under its 14-day
  rule and with its own text. Not when the plan is already Light.

Data:
- `day` gets one nullable column for the own amount. Database version 2 with a real migration, no destructive fallback. Export
  schema 2, never touch `1.json`.
- Backup version 6. Versions 1 to 5 must still restore. Check the new value like all others; an own amount on a day that is not saved
  is refused.
- Put the own amount into `Challenge.amountAt`, so that every sum follows by itself, and check all users of `amountAt`,
  `Engine.amount` and `day.number`.

Removed with it:
- Swapping of days, the counter of three, the video offer with its panel, texts, events and `Video.kt`. Old backups with the counter
  still restore. Days that were swapped in 1.0.0 keep their numbers. `smaller_amount_rewarded` and `rewarded_ads_enabled` in Remote
  Config are then unknown keys and are ignored; do not change anything in Firebase or AdMob. Banner and app open ad stay as they are.
- New event when an own amount is saved, with only `less` or `more`. Never the amount.

## 5. Reminder question (07)

- After the very first saving as now, but only: bell, "Remind you every day?", one large time (8:00 PM) that opens the phone's time
  picker, "Yes, remind me", "Not now".
- No preview of the notification, no four times of day, no separate row for the own time.
- Opened from Settings: the same, with "Turn off" when it is on, and there also "Show the notification" and "Phone's notification
  settings" as now.

## 6. True figures on Calendar and Progress (12, 13)

- The largest figure is always real money. While nothing is saved: "₹0" large, below it small "₹66,795 is possible in a year" on
  Progress and "₹5,756 is possible this month" on Calendar. The same for each month in which nothing was saved.
- The button on Progress says "Open your first amount" / "Open today's amount".

## 7. Goal (14, 15)

- "Yours by 18 Apr" sounds as if the app gives the phone. New: "You will have this much by 18 Apr 2027". Also in the goal sheet.
- The slider "extra a day" goes away. In its place one quiet line: "Next milestone: ₹1,274 to go". "Extra saving" stays.
- "Edit" gets a small red "Remove goal" at its bottom. It asks: "Remove this goal?", "Your savings of ₹8,726 stay safe.",
  "Remove goal", "Keep it". Afterwards the page with the choice of goals shows. Savings, streak and calendar do not change. Today's
  row and the widget handle "no goal" as for a new user. (Today `saveGoal` cannot do this, because 0 is read as nothing.)
- At 100 % a clear button "Choose a new goal" opens that choice; the old goal is replaced only when the new one is saved. All savings
  so far count for the new goal, as now.

## 8. Menu and info icon (08 to 11)

- All four items of the menu always show icon and name, the chosen one with its filled background. The height may grow a little;
  lists, banner and the Today card keep the right distance. Names shrink before they break, also with font 2.0.
- A small "?" next to the title of Today, Calendar, Progress and Goal. Touch area 48 dp, TalkBack "Help for this page".
- It opens a sheet with exactly three lines, each with a picture, and "Got it". No scrolling at normal font size.
- On the first visit to a page the icon pulses softly twice, with animations removed not at all. It never opens by itself. The mark
  is kept in `PhoneNotes`.
- "How it works" in Settings uses the new words as well.

## 9. The same words everywhere

- No random date and no "day 96 of the year" in: widget (small, wide and its preview page), the sheet of a calendar day, share card,
  notification, "How it works", saving tips, TalkBack texts. "Day 5 / 365" of the challenge stays; it is the real count. The CSV keeps
  its column "Day number"; its amount is the real one.
- Simpler words in all places, see the table: pending, streak, consistency. Consistency shows "44 of 47" instead of a percentage.

## Texts

| Where | English | Hindi | Hinglish |
|---|---|---|---|
| First page, headline | Save a new amount every day | रोज़ नई रकम बचाएँ | Roz naya amount bachao |
| First page | In 1 year | 1 साल में | 1 saal mein |
| First page, lock | You keep the money, the app keeps count | पैसा आपके पास, ऐप सिर्फ़ हिसाब रखे | Paisa aapke paas, app sirf hisaab rakhe |
| First page, button | Start | शुरू करें | Shuru karo |
| Plan, title | How much do you want to save? | कितना बचाना है? | Kitna bachana hai? |
| Plan, range | {0} to {1} a day | रोज़ {0} से {1} | Roz {0} se {1} |
| Plan | About a month | महीने में लगभग | Mahine mein lagbhag |
| Plan | In a year | साल में | Saal mein |
| Plan, own | Own plan / Choose yourself | अपना प्लान / खुद चुनें | Apna plan / Khud chuno |
| Plan, start | Start / Today | शुरू / आज से | Shuru / Aaj se |
| Card label | Today's amount | आज की रकम | Aaj ka amount |
| Card line | A new amount every day, {0} to {1} | रोज़ नई रकम, {0} से {1} | Roz naya amount, {0} se {1} |
| Closed card, button | Open today's amount | आज की रकम खोलें | Aaj ka amount kholo |
| Places | Where did you keep it? | पैसा कहाँ रखा? | Paisa kahan rakha? |
| Change button | Change | रकम बदलें | Amount badlo |
| Change sheet | How much did you save today? | आज कितना बचाया? | Aaj kitna bachaya? |
| Change sheet, pending day | How much did you save? | कितना बचाया? | Kitna bachaya? |
| Change sheet | The card said {0} | कार्ड में {0} था | Card mein {0} tha |
| Large amount | {0}, is that right? | {0}, क्या यह सही है? | {0}, kya ye sahi hai? |
| Lighter plan, own amounts | You often save less than the card says. Switch to a lighter plan from tomorrow? | आप अक्सर कार्ड से कम बचा रहे हैं। कल से हल्का प्लान कर दें? | Aap aksar card se kam bacha rahe ho. Kal se halka plan kar dein? |
| Saved card, button | Remove | हटाएँ | Hatao |
| Dialog for it | Remove this saving? | यह बचत हटानी है? | Ye bachat hatani hai? |
| Saved card, bottom | Next amount opens tomorrow | अगली रकम कल खुलेगी | Agla amount kal khulega |
| Reminder | Remind you every day? | रोज़ याद दिलाएँ? | Roz yaad dilayein? |
| Reminder, button | Yes, remind me | हाँ, याद दिलाएँ | Haan, yaad dilao |
| Progress, nothing saved | {0} is possible in a year | साल में {0} बन सकता है | Saal mein {0} ban sakta hai |
| Calendar, nothing saved | {0} is possible this month | इस महीने {0} बन सकता है | Is mahine {0} ban sakta hai |
| Progress, button | Open your first amount | पहली रकम खोलें | Pehla amount kholo |
| Goal, date | You will have this much by {0} | {0} तक इतना पैसा जुड़ जाएगा | {0} tak itna paisa jud jayega |
| Goal, line | Next milestone: {0} to go | अगला पड़ाव: {0} और | Agla padaav: {0} aur |
| Goal | Remove goal | लक्ष्य हटाएँ | Goal hatao |
| Goal, question | Remove this goal? | लक्ष्य हटाएँ? | Goal hatayein? |
| Goal, question | Your savings of {0} stay safe. | आपकी {0} बचत सुरक्षित रहेगी। | Aapki {0} bachat safe rahegi. |
| Goal, question | Keep it | रहने दें | Rehne do |
| Goal, 100 % | Choose a new goal | नया लक्ष्य चुनें | Naya goal chuno |
| Pending | Still to do | बाकी | Baaki |
| Streak | Days in a row | लगातार दिन | Lagataar din |
| Consistency | Days saved | दिन पूरे | Din poore |
| Info, Today 1 | Open the card, a new amount comes every day | रोज़ कार्ड खोलें, एक नई रकम आएगी | Roz card kholo, ek naya amount aayega |
| Info, Today 2 | Put that much in the bank, UPI or cash | उतना पैसा बैंक, UPI या कैश में रखें | Utna paisa bank, UPI ya cash mein rakho |
| Info, Today 3 | Tap "I saved". Done for today! | "बचा लिए" दबाएँ। बस, आज का काम पूरा! | "Bacha liye" dabao. Bas, aaj ka kaam poora! |
| Info, Calendar 1 | Filled with colour: saved | रंग भरा: पैसा बचा लिया | Rang bhara: paisa bacha liya |
| Info, Calendar 2 | Broken border: still to do | टूटा बॉर्डर: अभी बाकी है | Toota border: abhi baaki hai |
| Info, Calendar 3 | Tap such a day to fill it in | बाकी दिन पर टैप करके भर दें | Baaki din par tap karke bhar do |
| Info, Progress 1 | What you have saved so far | अब तक कितना बचाया | Ab tak kitna bachaya |
| Info, Progress 2 | What you could have by the end | अंत तक कितना हो सकता है | End tak kitna ho sakta hai |
| Info, Progress 3 | Add extra savings or money you took out | अतिरिक्त बचत या निकाला पैसा यहाँ लिखें | Extra bachat ya nikala paisa yahan likho |
| Info, Goal 1 | Choose what you want to buy | जो लेना है, वह चुनें | Jo lena hai, wo chuno |
| Info, Goal 2 | The picture fills up as you save | बचत बढ़ेगी तो तस्वीर भरेगी | Bachat badhegi to tasveer bharegi |
| Info, Goal 3 | See when you can reach it | कब तक पूरा होगा, यहाँ दिखेगा | Kab tak poora hoga, yahan dikhega |

Where UPI is not offered, name the places that are. Use the existing words on the buttons ("I saved {0}"). Write the remaining texts
in the same simple style.

## Check

- Tests: migration 1 to 2 with real old data, backups of versions 1 to 6, `LedgerTest` with random own amounts (less, more, removed,
  pending days, change of plan and country), the two totals of the example, removing and replacing a goal, CSV, the cap of the shade,
  no date in the widget texts. All old tests pass or are changed for a stated reason.
- Emulator, not the owner's phone: install 1.0.0 with the six-month file, save a day, install 1.0.1 over it: nothing is lost.
- All changed pages in three languages, light and dark, 640 dp and tall, font 1.0 and 2.0, animations removed, India, USA and
  Indonesia, with a test banner. Look at every screenshot yourself and compare it with `dark/` and `light/`. Put the final screenshots
  of both themes into `reports/update-1.0.1/`.
- The owner's phone holds his real challenge. Never uninstall, never clear data there. Ask before installing.
- Do not build a signed bundle and do not upload anything. Never ask for the key or its password. No file with a key in the project.
- Update `CLAUDE.md`, `design/UI_SPEC.md` and `design/GROWTH_SPEC.md`. Write `reports/update-1.0.1.md`: what changed, what was checked
  and how, what is open. Commit and push.

If something here does not fit the code or looks wrong, say so in the report with your reason and choose the simplest way that keeps
the goal. The exception is anything that could lose a user's data: stop and ask first.
