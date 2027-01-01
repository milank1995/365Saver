# Fixes for 1.0.1, after the owner tried it on a phone

Still versionName 1.0.1, versionCode 11: nothing was uploaded yet. The pictures in this folder (in Hinglish) show the plan page and the
first page. Where a picture and this text differ, the text wins. Everything in light and dark, in three languages, with the colours of the app's palette.

## 1. Plan page: one large card for the chosen plan

Replaces part 2 of `UPDATE_1.0.1.md`. Three equal tiles with four figures each give the eye no place to rest, and the own plan shows
neither what a month costs nor the total.

- On top one large card in the style of the other large cards. It always shows the **chosen** plan: name, "Each month, about" with the
  month as by far the largest figure, a thin line, below it on the left "₹1 to ₹365 a day", on the right "1 year ₹66,795".
- Below, a grid of four equal boxes: Light, Classic, Double, Own. Each has only its name, the amount of a month and "each month". The
  chosen one has a border and a tick. Nothing moves when another one is chosen.
- A tap on a box changes the large card at once; its figures may change softly, without delay.
- Own, before an amount was set: "Choose yourself", "your amount" and a pen. A tap opens the existing sheet. Cancelling keeps the plan that
  was chosen before.
- Own, after that: the box shows its month amount like the others. When it is chosen, the large card shows all its figures and a button
  "Change" that opens the sheet again. A tap on the box itself only chooses it.
- **The own amount stays when another plan is tapped.** Now it disappears from the box, although `PlanChoice.typed` still has it.
- At the start, below the boxes: one row "Start / Today" that opens the start page.
- If the challenge ends with the year, "1 year" becomes "By 31 Dec" and the figures are for that time.
- Long currencies, font 2.0, 640 dp: the line of the card becomes two lines, amounts shrink and are never cut off, the page may scroll,
  the button stays at the bottom. With large fonts the boxes may go below each other.
- TalkBack reads a box as one choice: name, amount each month, chosen or not.

## 2. The own plan in Settings

`PlanScreen` is used for both, so the same card and boxes appear in "Change plan". In addition:
- Whoever has an own plan sees "Own" chosen, its figures on the large card and "Change" to set another amount.
- The own amount is still in its box after a change to Light, Classic or Double and after closing the app, so that going back is one tap.
  Keep it in a simple way without a change of the database. It follows a change of country like the plan itself and goes away with
  "Delete everything" and with a new challenge.
- Instead of "1 year": "By 31 Dec 2027", the end of this challenge, with past savings as they are, as now.
- No start row. The line "Past savings stay as they are." stays visible.
- The button "Apply from tomorrow" is off while the chosen plan is the one that already counts.
- The row "Plan" in Settings says "Own, up to ₹4,500" instead of "Daily max ₹4,500".
- Amounts of days that are already open or saved never change.

## 3. Sheet for the own amount

- As soon as the amount is valid: first and large "Each month, about ₹69,000", below it smaller the total. ₹4,500 as a daily maximum sounds
  harmless, but it means ₹69,000 a month. That must be seen before saving.
- Amount too small or too large: the line says it in the warning colour, "At least ₹10" or "At most ₹5,000". Empty: the quiet line as now.
- All amount fields of the app (own plan, goal, extra, withdrawal, change amount) show separators while typing: 4,500, 1,00,000. Only the
  display changes, the cursor stays in the right place and `Money.parse` gets the same value as before. Follow the grouping of the country.

## 4. Small things

- Today: "Reminder set for 8:00 PM" covers half of the row "What are you saving for?", so that "Wh" looks out. Make the message as wide as the
  row and lay it exactly over it, or place it where it covers no text. No half-covered text on any page, also with an ad.
- Calendar: a saved day with a small amount is hardly coloured (`strength` .34), yet the help says "Filled with colour: saved". Raise the
  lowest step so that saved days are clearly different from empty ones in both themes. Three steps stay. Check the contrast of the text.
- Calendar: the days appear row by row, and the card looks empty for a moment. All rows are to be complete after about 200 ms, or come at once.
- Goal: with 1 to 10 % only a thin broken line shows at the bottom of the picture. Show a visible filling from the first saving on, at least
  about 10 % of the height of the shape. The percentage stays exact.

## 5. First page: smaller picture, a coin that keeps falling

Replaces the size and the motion of part 1 of `UPDATE_1.0.1.md`. Pictures 07 and 08, motion in `first-page-motion.mp4`.

- The picture (cards and piggy) at about 80 % of its present size, the side cards no longer touch the edges of the page. The room goes to the texts:
  more space between headline, "In 1 year", total and lock line, and a slightly larger total. The headline stays in one line.
- The arrow goes away. Instead a gold coin with the sign of the country's currency comes out from behind the gold card and falls into the slot of the piggy. It
  disappears in the slot, not in front of the piggy. Then the piggy gives its tiny nod. The falling copy of the card goes away.
- First time: the cards come in and the middle one turns gold as now, then the first coin. After that **only the coin and the nod repeat**, one coin about every
  3 seconds, most of that time everything stands still. **The amounts, the cards and the texts never change or move**, because changing amounts confused the first user.
- The repeating stops while the page is not visible or the app is in the background, and costs nothing then. It must not redraw the texts.
- Animations removed on the phone: still picture with the coin half in the slot, as in 07 and 08. TalkBack does not notice the coin.
- Coming back or changing language, country or theme does not play the entrance again; the coin just goes on.

## Texts

| Where | English | Hindi | Hinglish |
|---|---|---|---|
| Large card, month | Each month, about | हर महीने लगभग | Har mahine lagbhag |
| Large card, total | 1 year | 1 साल | 1 saal |
| Box | each month | हर महीने | har mahine |
| Box of the own plan, name | Own | अपना | Khud ka |
| Box of the own plan, empty | Choose yourself / your amount | खुद चुनें / अपनी रकम | Khud chuno / apna amount |
| Button on the card | Change | बदलें | Badlo |
| Settings row | Own, up to {0} | अपना, {0} तक | Khud ka, {0} tak |
| Sheet, too small | At least {0} | कम से कम {0} | Kam se kam {0} |
| Sheet, too large | At most {0} | ज़्यादा से ज़्यादा {0} | Zyada se zyada {0} |

"About a month" goes away everywhere; in English it also means "roughly one month".

## Check

- Tests: own amount kept after choosing another plan and after a restart, change of country, new challenge, delete everything; figures of an own plan
  for a new and a running challenge; separators for India, USA and Indonesia, with deleting and typing in the middle. All old tests pass.
- Emulator, not the owner's phone. Plan page at the start and from Settings with Light, Classic, Double, Own unset and Own set: both themes, three languages,
  640 dp and tall, font 1.0 and 2.0, Indonesia. The four small things and the first page in both themes, also with animations removed. Look at every screenshot and compare it with the pictures here.
- Also look at what the last report left open: largest font on Calendar, Progress and Goal.
- Never uninstall or clear data on the owner's phone. No signed bundle, no upload, no key.
- Add a section "Fixes" to `reports/update-1.0.1.md`, update the documents, one commit per part, push.
