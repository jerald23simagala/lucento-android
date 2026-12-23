# 11. Implementation changelog

Branch: `claude/project-thread-30x8la`. It starts from `main` and first merges the 0.5.24 release branch, because the live build's fixes were never merged. No pull request is open, nothing is released, and nothing on Google Play was changed.

Each row is a commit that can be reverted alone, newest dependencies aside.

| Commit | What changed for people | Main files | Undo |
|---|---|---|---|
| `2e6a498` | The billing crash recorded in Play can't happen: a second answer from Google Play is ignored | `data/billing/AwaitOnce.kt`, `PlayPurchaseSource.kt` | Revert alone |
| `5058d02` | Typed examples fit the currency: "lunch 12" in dollars, "lunch 250" in pesos. Cash arrives already named | `domain/capture/EntryExamples.kt`, composer, guided setup | Revert with `37872e1` |
| `ab89f5b` | Usage counts can see setup, and "started" means started | `domain/UsageCounts.kt` | Revert with the quick start |
| `401ae6d`, `969f0b7` | **The quick start:** one page, then the first expense. The earlier setup is one tap away, unchanged | `domain/QuickStart.kt`, `feature/onboarding/` | Revert these two and the review fixes |
| `37872e1` | Home's example fits the currency. Documentation updated | `HomeScreen.kt`, docs | Revert alone |
| `d1c42e7`, `1c3969f`, `386a074`, `0418e67`, `f3fe194`, `6268c34`, `2a101f6`, `33b9268` | Fixes from four independent reviews and from testing. See below | several | With the quick start |

## What the reviews changed

Two independent reviewers read the code, and a third judged the screens. Everything the code reviewers rated medium or higher was fixed, and so were the design reviewer's two major findings. A second design review, of Lumi and the finished setup page, asked for changes to both. Its major and medium findings are fixed too.

| Found | Fixed |
|---|---|
| Saving the first account could wait on Google Play or the server | Once the plan is known, it is read without waiting. Play's answers now have a time limit |
| Retrying after a half-finished save, with another currency, could leave an account that disagrees with the main currency | The leftover account is brought to the current answers, or setup stops |
| The sharing switch named only setup pages | It names everything that is counted |
| With every category removed, the main button did nothing | The everyday categories are used |
| Back worked while saving. An old balance error stayed after changing currency. A failed save wasn't read aloud | All three fixed |
| Example sizes were wrong for five currencies | Fixed |
| The main button could settle the permanent currency while the currency was out of view | The currency moved up, and is named beside the button until it has been seen |
| Starting from an empty account, the first expense made net worth read below zero with no explanation | Home says why, and one tap adds the balance |
| Long, technical notes on storage and usage counts. No check on the chosen account. A cramped page on a sideways phone | All fixed |
| On a phone turned sideways with the largest text, the buttons covered the balance while typing (found in testing) | The buttons wait until the keyboard closes |
| "Nothing to record" suggested "coffee 180" in every currency (found in testing) | The example fits the account's currency |
| The voice sheet suggested "Dinner 450, parking 90" in every currency (found while taking store pictures) | Same fix |
| In the longer setup, the keyboard hid the currency someone searched for, behind Continue. Tapping Continue kept the other currency for good (found in testing, and in the live version too) | The match scrolls into view above the keyboard, and an automatic test checks it |
| "Your records stay on this phone unless you turn on sync" left out other features that send data, such as AI answers. The live version says it too (second design review) | The welcome page, setup page, profile menu and Home note say records are kept on this phone. The setup page names sync and AI answers, and links to the Privacy Policy |
| No automatic test for the new path | View model tests, a plan test, and a device test from fresh install to a saved expense |

## On a separate branch: Lumi

`claude/lumi-mascot` is kept on Jerald's computer and not pushed. It replaces the golden character with Lumi in three commits, `8696942`, `2907b50` and `f418d7a`, that can be reverted without touching the rest. The earlier pictures stay in the repository until Lumi is approved.

## Left for later, from the design review

The first visit to the message box keeps its everyday title and does not open the keyboard by itself. The first save is confirmed by the First Step award on Home, not by a message in the box itself.

## Not changed

The database and its version, sync, Lucento Shared, prices and plans, stored amounts, the app icon, the mascot, permissions, and everything on Google Play. No dependency was added.

## Compatibility

- People already using Lucento never see the quick start. It appears only when setup isn't finished.
- No migration is needed.
- Accounts and categories made by the quick start are ordinary ones, written by the same code as before.
