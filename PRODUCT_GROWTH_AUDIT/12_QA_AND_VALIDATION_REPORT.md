# 12. QA and validation report

22 December 2026. Builds compared: 0.5.24, the live version, and the audit branch. Demo data only. Some checks ran on earlier builds of the branch. The first run and the pictures were repeated on the last one.

## Verdict

**The audit branch is ready for review, not yet for release.** Everything that could be checked on an emulator and on GitHub passed. Three things still need a real phone and real accounts: sync, Lucento Shared with two people, and a real Google Play purchase.

## Results

| Check | Result | What was done |
|---|---|---|
| GitHub checks on the last change | Passed | Unit tests, code checks, debug and release builds, database upgrades, phone tests and the server security tests |
| Choosing a currency in the longer setup | Passed | The match someone searches for now shows above the keyboard. In 0.5.24 it is hidden behind Continue |
| Unit tests on this computer | Passed | 2,011 tests, none failed, on the branch with Lumi |
| Clean install with no internet | Passed | From install to a saved expense in flight mode |
| Upgrade from 0.5.24 | Passed | Accounts, transactions, budgets and settings kept. The quick start does not appear |
| People already using Lucento | Passed | Two full screen tours with demo data, pesos and dollars |
| Light and dark | Passed | First run and main screens |
| Small phone, 360 dp | Passed | First run |
| Large text, up to 200% | Passed | Everything on the setup page can be reached and read, upright and sideways, with the keyboard up and with an error |
| Interrupted setup | Passed | Back, double tap, rotation and a forced close. No duplicate account |
| Start-up speed | Passed | No slower than 0.5.24, 20 starts each |
| Database | Passed | No change to it. The existing upgrade tests pass |
| Privacy of usage counts | Passed | Read in code, server rules and policy. No amounts or text |
| Free plan | Passed | The first run and the main tour |
| Pro | Partly | Pro screens seen in the test build. No real purchase |
| Tablets and foldables | Partly | Automatic layout tests only |
| TalkBack | Partly | Labels and reading order checked in code and in the screen tree. Not listened to |
| Cloud sync with a real account | **Not tested** | Sync code is unchanged, and its tests pass |
| Lucento Shared with two people | **Not tested** | Shared code is unchanged, and its server tests pass |
| A real phone | **Not tested** | Emulator only |

## Getting to a first expense, measured

| | Live version | Audit branch |
|---|---|---|
| Taps to a saved expense | 23 | 5 |
| Fields typed | 4 | 1 |
| Setup pages | 12 to 14 | 1 |

Walked by hand on the same emulator, clean install, main path. A person who reads every page would take longer on both.

## Start-up

Twenty cold starts of each release build, in alternating rounds, on the same emulator.

| | Live version | Audit branch |
|---|---|---|
| Middle value | 2.1 s | 2.1 s |
| Memory after opening | 53 to 54 MB | 54 MB |

Two early starts of the live version took about 0.6 seconds, before it had finished settling. An emulator is slower than a phone, so read this as "no slower", not as what people see.

## Lumi, on its own branch

Built and checked on the same emulator, beside today's mascot. The code for both is otherwise nearly the same.

| Check | Today's mascot | Lumi |
|---|---|---|
| Unit tests | Pass | 2,011 passed, none failed |
| Pictures in the app | 3.2 MB | 1.3 MB |
| Memory, message box open | 126 to 131 MB | 125 to 129 MB |
| Memory, after a reply | 179 to 182 MB | 186 to 189 MB |
| Frames drawn during a reply | 166 and 170 | 69 and 71 |
| Usual time per frame during a reply | 65 ms | 65 to 69 ms |
| Frames in 12 seconds of doing nothing in the message box | 117 and 143 | 139 and 163 |

Two rounds each, alternating, in test builds, which are much slower than a release. Read them as a comparison only.

- **Rest:** with animations on, Lumi moves gently after a screen opens and then stops. In an earlier check no frame was drawn for 15 seconds once it had settled.
- **Animations turned off on the phone:** Lumi stands still and draws nothing while idle.
- **Themes and sizes:** 87 screens walked in dark and 87 in light. Lumi is recognizable beside chat replies, its smallest place. It does not appear on transactions, wallets, budgets or scheduled items.
- **TalkBack:** described once where it greets someone, silent where it is decoration. Checked in the screen tree, not listened to.
- **Design review:** the flame's tip faded into dark blue surfaces, and the setup summary left it little room at the top. Both fixed.
- **Left as they are:** Lumi sits about 1.5 dp right of centre beside replies, and its flat drawing differs from the painted objects on the Pro cards.
- **Not checked:** a real low-end or high-end phone, and battery use.


## Independent reviews

| Reviewer | Looked at | Outcome |
|---|---|---|
| Engineering | The code of the branch | Every finding rated medium or higher fixed. One low one left: turning sharing off can take a moment to reach the server |
| Quality and money handling | The same code and its tests | Same. New tests added |
| Design | Ten captures of the first run | Asked for changes. Two major findings, and most of the smaller ones, fixed (11) |
| Design, second round | Lumi in dark and light, and the finished first run | Asked for changes. The privacy sentence and Lumi's edge on dark blue were fixed and looked at again. A few small points are left (11) |

Each reviewer was a separate agent that had not written the change.

## Privacy of usage counts

- Off by default, and nothing is stored or sent before someone agrees.
- Only an event name, a step, a duration, a day number and a count, with a random number for the install.
- No amount, note, account name, receipt, recording or name. No new event was added.
- What the app says matches the code, the database rules and the privacy policy.

## Before a release

1. Try the build on a real phone, signed in, with sync on.
2. Try Lucento Shared with two phones.
3. Buy and restore Pro with a Play test account, since the billing code changed.
4. Listen to the setup page once with TalkBack.
