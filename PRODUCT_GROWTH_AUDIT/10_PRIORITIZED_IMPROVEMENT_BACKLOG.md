# 10. Prioritized improvement backlog

**How to read it.** *Verified* means seen in the code, in a capture, or in Play's own records. *Hypothesis* means a reasoned bet that needs data. Impact is on the growth problem, not on taste. Effort: S is under a day, M is one to three days, L is more. Status is as of 22 December 2026.

## P0: do first

| # | Improvement | Problem and evidence | Files | Impact / confidence / effort / risk | Success metric and check | Status |
|---|---|---|---|---|---|---|
| 1 | Be found for what the app does: new title and listing text | Verified: Lucento appears in no category search we tried (06) | Play Console | High / medium / S / low | A position for "voice expense tracker" within 6 weeks | **Approved.** In Google's review |
| 2 | New screenshots and feature graphic | Verified: the first image is generic and the best feature is blurred (07) | Play Console, `docs/play/graphics` | High / medium / S / low | Listing conversion, same country and source, before and after | **Approved.** Phone images are in Google's review |
| 3 | Bring the live version's fixes into `main` | Verified: the live build was made from branches never merged. A release from `main` would bring back the setup crash | Pull requests 186, 187, 188 | High / high / S / low | `main` contains 0.5.24 | **Needs Jerald.** The audit branch already contains them |
| 4 | Stop the billing crash | Verified: listed in Play for the live build | `data/billing/AwaitOnce.kt`, `PlayPurchaseSource.kt` | Medium / high / S / low | No new reports on the next build | **Done on the branch** |
| 4b | Show the currency someone searches for | Verified on 0.5.24: in setup, the keyboard hides the match behind Continue. Tapping Continue keeps the suggested currency, and it cannot be changed later. How often it happens is not known | `CurrencyPicker.kt` | Medium / medium / S / low | An automatic test on every build | **Done on the branch** |

## P1: next release

| # | Improvement | Problem and evidence | Files | Impact / confidence / effort / risk | Success metric and check | Status |
|---|---|---|---|---|---|---|
| 5 | Quick start | Verified: 12 or more pages and 20 or more taps before a first expense. Hypothesis: fewer steps means more people record something | `feature/onboarding/QuickStartPage.kt`, `domain/QuickStart.kt` | Medium / medium / M / medium | Share of opted-in people who save a first entry | **Done on the branch** |
| 6 | Ask about usage counts during setup, off by default | Verified: the only switch was in Settings, after setup, so setup could never be seen | `QuickStartPage.kt`, `domain/UsageCounts.kt` | High for learning / high / S / low | Opt-in share; first real setup events | **Done on the branch** |
| 7 | Keep later counts when one is refused | Verified: the upload stops at the first refused event | Pull request 153 | Medium / high / M / medium | Events after a refused one still arrive | **Needs Jerald** (conflicts, and a Data safety step) |
| 8 | Examples that fit the currency | Verified: dollar users saw "salary 35000" | `domain/capture/EntryExamples.kt` | Low / high / S / low | None needed | **Done on the branch** |
| 9 | Safe to spend first on Home | Verified: below the fold. Hypothesis: a daily answer brings people back | `HomeScreen.kt` | Medium / low / S / medium | Next-day return | **Needs Jerald** |
| 10 | Tell signed-in people that sync is included and off | Hypothesis: people who sign in may not know that sync has its own switch | `SettingsScreen.kt`, sync onboarding | Medium / low / S / low | Accounts with synced data | Proposed |

## P2: worthwhile

| # | Improvement | Problem and evidence | Files | Impact / confidence / effort / risk | Success metric | Status |
|---|---|---|---|---|---|---|
| 11 | New mascot, Lumi | Verified: today's mascot blurs at the sizes used (08) | `Lumi.kt`, `LucentoMascot.kt` and the screens that show it | Medium / low / L / medium | Recognizable at 32 dp; no slower, no larger install | **Chosen by Jerald.** Built on its own local branch, waiting for approval (12) |
| 11b | New app icon | Verified: the store icon fades on white (08) | none | Medium / low / S / medium | None | **Decided: keep today's icon** |
| 12 | Drop 28 unused mascot pictures | Verified: no screen asks for them | `res/drawable-nodpi`, `Mascot.kt` | Low / high / S / low | Install size | With 11 |
| 13 | Optional reminder the person sets | Hypothesis: people forget to record. The widget covers this only for those who add it | new, needs notification permission | Medium / low / M / medium | Second entry on another day | Proposed, opt-in only |
| 14 | Calmer Scheduled and Transactions tops | Verified: up to five rows of controls before content | `feature/plan`, `feature/transactions` | Low / medium / S / low | None | Proposed |
| 15 | Loan page actions in one menu | Verified: densest page | `feature/wallets` | Low / medium / S / low | None | Proposed |
| 16 | Shorter store video, opening on typing | Verified: Play autoplays 30 of 98 seconds | lucento-studio | Low / medium / M / low | None at this traffic | **Needs Jerald** |

## P3: later or not at all

| # | Idea | Why it waits |
|---|---|---|
| 17 | Store A/B tests | Too few visitors to reach a result (03) |
| 18 | Spreadsheet import for switchers | Real need for one persona, no request on record. Check with users first |
| 19 | Paywall and session events | Premium questions can't be answered at this size |
| 20 | Streaks, badges for daily use, "come back" messages | Rejected. They press people without helping them |

## Discovery or new feature?

Lucento already has voice, scanning, widgets, recurring items, goals, monthly recaps and sharing. **The gap is discovery, not features.** Nothing in this backlog adds a large new capability.
