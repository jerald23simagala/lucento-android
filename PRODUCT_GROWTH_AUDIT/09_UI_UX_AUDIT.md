# 09. UI and UX audit

Version reviewed: 0.5.24 (the live build), from 82 screens captured by the automated tour on GitHub, light and dark, plus a hand walk of a clean install on an Android 15 emulator. Demo data only.

## Verdict

**The interface is competitive in finish and weaker in focus.** It has one visual language, real dark mode, large touch targets and plain words. Its two real weaknesses are how much a new person meets before the app is useful, and how much each finance screen shows at once. A redesign isn't justified. Fewer steps at the start and a clearer first screenful are.

"Changed" means the change is on the audit branch. "Proposed" waits for Jerald. Severity: high blocks or confuses many people, medium slows them, low is polish.

## Screen by screen

| Screen | What works | What gets in the way | Severity | Action |
|---|---|---|---|---|
| Welcome | One promise, one button | Get started led to 10 to 12 pages | High | **Changed:** one page, then the first expense |
| Storage choice | Honest about where data lives | A decision with one option when sync isn't available | Medium | **Changed:** one sentence on the quick start; the page stays in the step-by-step setup |
| Focus, payment types, categories, review, currency, summary | Clear steps, good defaults | Six pages of preferences before any value | High | **Changed:** sensible defaults first, choices kept behind "Set up step by step" |
| Accounts setup | Suggested types, "No bank login needed" | Tapping Cash opened a form that failed until you typed a name | Medium | **Changed:** Cash arrives named |
| Budget setup | Running total and count | Main button stays grey until two amounts are set | Medium | Kept. Jerald had this rule put back. It is no longer in the way of a first expense |
| Home, first run | Calm | A nearly empty page, or a zero net worth card | Medium | **Changed:** the first expense comes before Home, so Home opens with something on it |
| Home, in use | Strong cards, clear status words | Net worth fills the first screenful. Safe to spend, the daily answer, is below the fold | High | **Proposed** (see below) |
| Add transaction | The best screen in the app. Text, voice and scan in one place, everything checked before saving | Examples said "Lunch 250" and "salary 35000" to people using dollars | Medium | **Changed:** examples sized for the currency |
| Transaction rows before saving | Every field can be fixed in place | "Fix 1 first" on the button is terse | Low | Keep. The red line above it says what is wrong |
| Transactions | Search, filters, day totals | Four rows of controls before the first record | Low | Proposed: fold the three totals into one line |
| Transaction detail and edit | Clear hierarchy | None found | None | Keep |
| Budget | Spent, pace and Safe to spend agree with Home | Two limit boxes, then Safe to spend, need reading | Low | Keep. This layout is a recent decision |
| Wallets | Card look is distinctive | Net worth, assets, debts, ratio bar and filters all come before the wallets | Medium | Proposed: drop the ratio bar when there are no debts |
| Loan and card pages | Correct and complete | Densest pages in the app | Medium | Proposed: put statement, interest and fee actions in one menu |
| Scheduled | Overdue first, plain dates | Five rows of filters and totals before the first bill | Medium | Proposed: start on the list, put filters behind one button |
| Goals | Pace and date in words | None found | None | Keep |
| Debts | Clear amounts owed | Opens only from Home's shortcuts | Low | Keep, watch use |
| Insights and Ask Lucento | Questions in plain words | Reports list comes before the charts | Low | Proposed: charts first |
| Milestones | Calm, no streaks | Empty squares for months before joining | Low | Keep |
| Lucento Shared | Explains roles | Two-person use not tested in this audit | Unknown | See 12 |
| Settings and profile | Grouped, searchable by eye | Two entrances (profile menu and Settings) overlap | Low | Keep |
| Pro page and limits | Says what Free includes; limits appear only when reached | None found that comes too early: no paywall in setup | None | Keep |

## The one layout proposal worth deciding

**Put the monthly budget card, with Safe to spend, above net worth on Home.**

- *Problem:* the question people open the app with daily is "can I spend?". The first screenful answers "what am I worth?".
- *Evidence:* screen captures at 1080 x 2400 show Safe to spend cut off below the fold. There is no usage data on it.
- *Why it isn't done:* Jerald recently decided both the card and Home's order. It is a two-line change once agreed.

## Common patterns

| Area | Finding |
|---|---|
| Spacing and type | Consistent. One scale, one font, shared components |
| Color | Status is always in words too. Amounts carry signs |
| Navigation | Five places in the bar. Goals, Insights, Debts, Scheduled and Milestones are one level down, on Home only |
| Empty states | Say what to do and have a button |
| Errors | Say what to fix. Two setup buttons looked broken while they waited; both are now off the main path |
| Mascot | 56 dp beside text, where its detail blurs. See 08 |
| Unused art | 28 of 35 mascot pictures can never appear. About 1.5 MB of the install |
| Large text | Works to 200 percent by rule; checked again for the new page (see 12) |

## What the first-run change replaces

| | Before | After |
|---|---|---|
| Pages before the first expense | 12 to 14 | 1 |
| Choices required | Storage, focus, payment types, categories, currency, account name, two budget amounts | None. All have a default that can be changed |
| First Home | Zero balances | The first expense, plus a short list of what is left to set up |

Pictures: `before-after/`.
