# Stage 8: ads (off), rating question, updates

Read `CLAUDE.md` and sections 4, 5 and 7 of `design/GROWTH_SPEC.md` first. Follow the working rules at the end of this file.

## Before you start

Stage 7 must be finished and committed, with all unit tests passing. If something from stage 7 is broken, fix that first.
If Firebase could not be connected because `app/google-services.json` is missing, go on with the default values built into the
app and write it down as an open point.

## Steps, one commit each

1. AdMob and Google UMP consent. `ads_enabled` is false by default. While it is false the ads SDK does not start.
2. Full width bottom banner with shimmer on Today, Calendar, Progress, Goal and Settings, exactly as in "Banner layout".
3. Rewarded video for one more smaller amount.
4. The ad events that were left out in stage 7.
5. Play rating question and in-app updates.
6. A menu in debug builds only: switch ads on or off, skip the 7 saved days rule, choose the consent test region, force "no ad"
   and "error". It must not exist in release builds.

## Rules for this stage

- With ads off, every page looks exactly as before, with no empty space. Compare screenshots from before and after.
- With ads on, nothing jumps, blinks, overlaps or is cut. Today never scrolls. If the banner does not fit on Today, hide the
  banner, not the content.
- There are no real AdMob IDs yet. Use Google's official test IDs, keep all IDs in one place, and make a release build use test
  IDs too until the real ones are filled in. Write clearly where the three real IDs go.
- Look up current library versions and setup steps in the official documentation.

## Done when

All checks in section 7 of the spec were run. Save screenshots in `reports/stage8/`: all five pages with the shimmer, with a test
ad, with the saving tip (no ad) and with ads off, in both themes. Write `reports/stage8.md`: passed, failed, could not test.

## Working rules (the owner is away)

- Work only on an emulator. Do not install on, uninstall from or clear data on the owner's phone.
- Do not wait for an answer. For a small choice take the simplest option that follows the spec and write it down. If a step
  cannot be done safely without the owner, skip it, write it down and go on.
- Commit locally after each step. Do not push, publish, upload or send anything, and do not change anything in Firebase,
  AdMob or Play Console.
- Do not build an `.aab` and do not create a signing key.
- Never delete the owner's files. Never write passwords or keys into the project.
- Never call something passed that was not really run.
