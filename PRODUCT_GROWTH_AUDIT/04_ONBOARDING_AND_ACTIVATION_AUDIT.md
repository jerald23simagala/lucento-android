# 04. Onboarding and activation audit

Reviewed: 0.5.24, the live build, walked on a clean install (Android 15 emulator, US dollars). The new flow is on the branch `claude/project-thread-30x8la`. Measured results for both are in [12_QA_AND_VALIDATION_REPORT.md](12_QA_AND_VALIDATION_REPORT.md).

## Verdict

**Onboarding asked for too much before giving anything back.** The app's best moment, typing "coffee 5" and seeing it filed, came after a dozen pages. Whether that made people leave **is not known**: setup could not be measured. The change is justified as good usability, not as a cure for a proven drop-off.

## What a new person went through

| # | Page | Decision asked | Needed for a first expense? |
|---|---|---|---|
| 1 | Welcome | Start, or bring an account | Yes |
| 2 | Where records live | Phone, account or file | No, it can be one sentence |
| 3 | What matters to you | Pick goals | No |
| 4 | How you pay | Pick account types | Partly: one account |
| 5 | Categories | Pick from presets | No, 12 defaults are enough |
| 6 | Review | Confirm | No |
| 7 | Currency and look. Searching for a currency hid the match behind Continue, under the keyboard (fixed on the branch) | Currency, theme | Currency only |
| 8 | Summary | Confirm | No |
| 9 | Accounts | Name at least one account | Partly |
| 10 | Budget | Two amounts before the button works | No |
| 11 | Goals and scheduled items, when chosen | Optional | No |
| 12 | Try it now | Type a message | This is the value |
| 13 | All set, then Home | Find "Record now" | No |

## Answers to the brief's questions

| Question | Answer |
|---|---|
| How long until someone gets value? | Before: 23 taps and four typed fields as walked. After: 5 taps and one typed message |
| Too much configuration? | Yes. Six pages of preferences came before any use |
| Is the value clear? | On the welcome page, yes. After that the app talks about setup, not about money |
| Overwhelming? | Each page is calm. The number of them is the problem |
| Is the first dashboard empty? | It was. Now the first expense is saved first |
| Account friction? | None. No account is needed, and still isn't |
| Premium too early? | No. No paywall appears in setup, before or after |
| A reason to return tomorrow? | Weak. Safe to spend is the natural daily answer, but sits low on Home (09) |

## Six kinds of new user

| Person | Before | After | Still open |
|---|---|---|---|
| Tracking for the first time | Must choose categories and budgets without knowing what is normal | Types one expense, sees it filed | Learning voice and scan |
| Moving from a spreadsheet | Setup suits them, but no import exists | "Set up step by step" keeps the full setup | No spreadsheet import. Ask users before building it |
| Switching from another app | Looks for wallets, budgets and debts early | Same full setup, one tap away | Same |
| Wants simple tracking, no budget | Had to enter two budget amounts or find the way past | Never asked | None |
| Sharing money with a partner | Finds Lucento Shared only after setup | Same | A mention on Home's getting started card could help. Not built |
| Fully offline | Works | Works. The page needs no connection | None |

## The new first run

1. **Welcome**, unchanged. "Get started".
2. **One page.** What do you usually pay from (Cash, Bank account or E-wallet), the main currency, and an optional balance. All have a default. One sentence says records stay on the phone and what that means if it is lost.
3. **The first expense.** The message box opens by itself, with examples sized for the chosen currency.
4. **Saved.** Home's getting started card then offers accounts and budgets, when the person wants them. If the account was opened without a balance, Home offers to add one, because spending from zero shows a total below zero.

"Set up step by step" on that page opens the whole earlier setup, unchanged.

### Why these choices

- **Cash by default:** it needs no bank name and no balance to look up.
- **The currency is always seen:** it can't be changed later. On a small or sideways screen, where it starts out of view, it is named beside the button until it has been on screen.
- **No sign-in and no premium offer.**
- **An optional switch for anonymous usage counts, off by default.** It says what is counted and how to stop (05).

### What it does not do

It does not promise better retention. It removes known friction, and for the first time lets us see, among people who agree, where setup stops.

**History to weigh.** In October Jerald reverted an earlier, shorter first run that also created a Cash account, and later asked for the storage choice right after Get started. This version keeps the storage message and the full setup, but it is still a reversal of that choice, so it sits in its own commit and waits for a decision (14).

## Activation event

**First transaction saved. A second entry on another day is the stronger sign.** This is a hypothesis: it fits what the app is for, and there is not enough data to test it. The app already records the first one, for people who opt in. The second needs a new event name, which touches the database and the privacy policy, so it is proposed rather than added.
