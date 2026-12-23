# 01. Executive summary

Lucento growth audit, December 2026. Live version reviewed: 0.5.24.

## The answer

**People can't find Lucento yet, and that comes before everything else.** The app is good enough to compete. It shows up when someone types its name and not when they search for what it does. Improve the title, text and screenshots first.

Production figures are **not in this copy**, by Jerald's choice. They are in the private project files. What can be checked by anyone: Lucento was absent from all 44 category searches tried on 23 December ([06](06_COMPETITOR_AND_ASO_RESEARCH.md)).

## What changed in the app

All of it is on the branch `claude/project-thread-30x8la`. **No app version is released.** The new Google Play listing Jerald approved is in Google's review.

- **Getting started is one page.** A first expense takes 5 taps and one typed message, down from 23 taps and four typed fields. The full setup is still one tap away.
- **The billing crash reported by Play is fixed.**
- **The currency someone searches for can now be seen.** In the live setup, the keyboard hides it behind Continue, and tapping Continue keeps the other currency for good.
- **Setup can be measured for the first time,** only for people who agree, with no amounts or text collected.
- **Examples use amounts that make sense** in the person's currency.

Lumi, the mascot Jerald chose, is in the app on a separate branch kept on Jerald's computer, waiting for approval.

## What needs Jerald first

1. **Merge the live version's fixes into `main`** (pull requests 186, 187, 188). Otherwise the next release could bring back the setup crash.
2. **Check the new title for trademarks.** The listing Jerald approved is in Google's review, and no trademark search has been done for "Lucento: Voice Expense Tracker".
3. **Look at the quick start.** It reverses a choice made in October, so it should not ship without a yes.

All thirteen decisions are in [14](14_OWNER_DECISIONS_REQUIRED.md).

## The twelve questions

**1. Is the main problem being found, the listing, getting started, or staying?**
Being found. Lucento appears first for its own name and in none of the 44 category searches checked. The listing comes second.

**2. Is there enough data to be sure?**
Enough to name the first problem, not the later ones. Too few people have used the public version to judge staying or paying.

**3. Is setup making people leave?**
Nobody can know yet. Setup could not be measured. It was long, with 23 taps before a first expense, so it is now shorter because that is better design, not because a loss was proven.

**4. What should count as activation?**
The first saved expense. A second entry on another day is the stronger sign. This is a reasoned choice, not yet proven by data.

**5. Should the icon and screenshots change?**
Change the screenshots, yes: the first one is generic and the best feature is blurred. The icon fades a little on white, but the options tried were not different enough to matter, and Jerald decided to keep today's.

**6. Is the mascot helping or hurting?**
Neither can be proven. As a design judgement it hurts a little: its detail blurs at the sizes used, and it has no link to the brand's colours. Jerald chose Lumi to replace it, and it is built on its own branch, waiting for approval.

**7. Is the interface competitive?**
Yes in finish, less so in focus. It has one visual language, real dark mode and plain words. Net worth fills Home before the daily answer, Safe to spend, is visible.

**8. Which features are underused?**
By how hard they are to find: home-screen widgets, voice, scanning, scheduled bills, Milestones and Lucento Shared. Real use can't be ranked, because it is not measured.

**9. What are the five highest-impact improvements?**
1. The title Jerald chose and text that match real searches. 2. New screenshots that show recording by voice or typing early. 3. The live version's fixes merged into the main code. 4. The one-page quick start. 5. Asking, once and plainly, to count setup steps.

**10. What should be left alone?**
Offline use without an account, the entry screen, how money is calculated, calm wording, no streaks, the full step-by-step setup, prices and plans.

**11. What is finished and tested?**
The quick start, the billing crash fix, a currency search that the keyboard no longer hides, examples that fit the currency, and usage counts that can see setup. All automated checks pass, and it was tried by hand on a clean phone with no internet and as an upgrade. It is on a review branch. Nothing is released.

**12. What should be measured for the next 30 days?**
Search positions weekly, listing conversion for one country and source, crashes twice a week, next-day return once there are 60 new users, and the share of agreeing people who save a first expense.

## Limits of this audit

- The public launch was two weeks before the audit. Later steps have too few people to judge.
- Competitors were studied from their public pages, not by installing them.
- No users were interviewed. The six user types in 04 are reasoned, not observed.
- No improvement here is promised to raise installs or retention.
