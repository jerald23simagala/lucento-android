# Lucento Android — Known Issues Register

**Updated:** 2026-10-31 by Claude. Each item was revalidated against `7928c63` (see
`CLAUDE_INITIAL_AUDIT.md` §4–§5 and §14–§19 for the evidence). The original PDF-derived list is folded in;
resolved items are kept at the bottom for traceability.

**Evidence labels:**

| Label | Meaning |
|---|---|
| **Verified** | Run or observed this session |
| **Verified (CI)** | Seen in GitHub Actions logs |
| **Code-only** | Read in source, not run |
| **Inferred** | Reasoned, not observed |
| **Unverified** | Not checked |
| **Blocked** | Attempted, but denied by permissions or tooling |

## Receipts: "TOTAL" read as a shop (2026-12-23)
- **RC-K1 (Verified, open).** A plain receipt headed "CORNER MARKET" with a line "TOTAL 13.75" was read as the shop
  "TotalEnergies", category Public transportation. The amount and date were right, and the person can correct the row
  before saving.

## Play Billing answering twice (2026-12-22, `claude/project-thread-30x8la`)
- **PB-K1 (fixed, ships in 0.5.25).** Play vitals lists a background crash in 0.5.24, "Already resumed", at
  `PlayPurchaseSource.owned` (Galaxy S8, Android 9). Play's library can call a listener again for the same request, and
  resuming a coroutine twice throws. Every billing callback now goes through `awaitOnce`, which keeps the first answer
  (`AwaitOnceTest`). Not reproduced on a device: the double answer comes from Play.

## Narrow phones: Home layout (2026-12-08, `fix/compact-phone-home`)

- **NP-K1 (Verified).** Before this branch, every 360 dp phone (a Huawei nova 5T in a tester's photo) stacked the net
  worth card's Assets and Debts & loans (fixed 330 dp limit) and wrapped the five shortcuts 3 + 2 (fixed 340 dp limit),
  so Home looked unlike the 411 dp store screenshots. Both now measure their text; at 115 % text "Dashboard" was cut to
  "Dashboa…", now the sync chip drops its words first. Checked on the API 35 emulator at 411 dp and at 360 dp with
  100 / 115 / 130 / 200 % text; not yet seen on a real 360 dp phone. The tester's real nova 5T (on 0.5.22, without this
  fix) still wrapped at its 115 % "Large" text: 0.5.23 also fit only from 100 %, because "Milestones" needs 68 dp of a
  60 dp label there. 0.5.24 lets the labels shrink to 95 % of the small label (10.5 sp) below 130 % text; one row at
  100 / 115 %, 3 + 2 at 130 % (API 28 emulator, 360 dp).
- **NP-K4 (Verified, fixed in 0.5.24).** 0.5.22 closed on a HUAWEI nova 5T (Android 10) as guided setup began
  (Play vitals: `IllegalStateException: You must call setGraph() before calling getGraph()` from `MainScaffold`'s guide
  effect, `LucentoRoot.kt`). The NavHost is composed inside `BoxWithConstraints` (at layout), so on a slow phone the
  effect pushed `GuideRoute` before the graph was set. The guide, join-code and widget effects now wait for the first
  back-stack entry. Fresh install → onboarding → setup → Home ran in one process on the API 28 emulator; the crash
  itself is timing-dependent and was not reproduced there, so the real-phone check is the tester's nova 5T.
- **NP-K2 (Verified, emulator).** `FittingText` (AmountText.kt) can stay undrawn ("ready" never set) when an amount's text
  and its row's layout change in the same frame: an interim version of the card that chose its icon size from the
  hidden amounts left Assets and Debts & loans blank after Hide → Show. The card now measures the real amounts, so its
  layout never changes on Hide / Show; the underlying `FittingText` behaviour is not fixed or understood yet.
- **NP-K3 (Inferred).** On a 360 dp phone everything is still ~14 % larger relative to the screen than in the 411 dp store
  shots (same sp/dp sizes, narrower screen). That is standard Android behaviour; a smaller type step for narrow phones
  would be a separate design decision.

## Lucento Shared invite codes (2026-11-30, `feature/shared-qr-invite`)

- **QR-K1 (Resolved 2026-12-01).** Seen end to end with two signed-in accounts on two phones: the owner's run on 0.5.21
  (Mission Control OT-72, "It worked"). Production's counts that morning, read-only: two codes used and two requests
  admitted, nothing left pending. No request was turned away, so Not them wasn't tried on the phones; the 57 SQL checks
  and `SharedSpaceRepositoryTest` cover it, and `JoinCodeScreensTest` reads the QR back from the screen.
- **QR-K2 (Verified, live check).** www.lucentoapp.com publishes `/.well-known/assetlinks.json` with both Play
  app-signing keys, classical and post-quantum (OT-71, website #55), and Google's Digital Asset Links check reports both
  linked, so Android opens Lucento straight from a scanned link. Where a phone hasn't verified the link, it opens
  lucentoapp.com/join, whose Open in Lucento button opens the app. Debug builds (`com.lucento.app.debug`) are never verified: test them with
  the in-app scanner, or `adb shell am start -a android.intent.action.VIEW -d "https://www.lucentoapp.com/join#<code>"
  com.lucento.app.debug`.
- **QR-K3 (Inferred).** Google's code scanner needs Google Play services and downloads its module the first time (a
  connection once). Without it the button says the scanner can't open and suggests asking for the link.
- **QR-K4 (Code-only).** Someone new with an email invitation from an older app version reaches it only through "I
  already have Lucento" (the welcome's invited link now scans codes), which signs in to existing email accounts (Google
  creates one). Affects testers only: new versions can't send email invitations.
- **QR-K5 (Code-only).** Ended codes aren't listed (the Owner's history lists email invitations only), and there is no
  deferred deep link: after installing from the /join page the person scans or taps again (NEXT_TASKS LS-10).
- **QR-K7 (Code-only).** An older app version can still send an email invitation while a code is out, or accept one
  while its account has a code out with people waiting; nothing exceeds the Partner limit (admission withdraws a waiting
  invitation), but in the second case the account's space closes and the people waiting see their request disappear
  without a reason. Testers only.
- **QR-K8 (Not tested).** The admission races (two admits into one space, admit against cancel or a new code) are
  reasoned through and locked like `accept_space_invite`, but `tools/sql-verify/concurrency.mjs` has no Shared Space
  races yet (NEXT_TASKS LS-10).
- **QR-K6 (By design).** While a code or a waiting request is on screen and the app is in front, the screen asks the
  server every 4 s for about five minutes, then every 15 s; the code screen stays bright and awake for five minutes.

## Money received or lent when a debt is added (2026-11-27, `feature/loan-proceeds`)

- **TR5-K1 One currency only (Code-only).** The account must be in the loan's or receivable's currency. Accounts in other
  currencies stay listed in the picker, dimmed, with the reason. Money that arrived in another currency can be recorded
  afterwards as a transfer between currencies in the composer, which asks for the amount received.
- **TR5-K2 Charges are linked only at setup (Code-only).** Loan progress counts a release's charges as principal through
  their key (`<transfer group>-charges`). Charges typed later in the composer have no such key, so they count as fees
  (Interest & fees) and keep "Paid" lower by their amount until they are repaid.
- **TR5-K3 Existing loans with money borrowed later (Verified by JVM tests).** Principal now also counts transfers out of a
  loan, and into a receivable, recorded after it was added. A loan whose proceeds were recorded that way before this
  change now shows them as Principal or Borrowed rather than its opening balance. This is the intended fix; nothing
  stored changes.
- **TR5-K4 Older app versions (Inferred).** A phone still on a version before this change (a Shared Space partner, or a
  second phone not yet updated) shows a loan opened this way as Principal ₱0 and Paid ₱0, and its card as "Owed at start
  ₱0". The amounts owed and every balance are right there too; only those start figures read low.
- **TR5-K5 No undo as one (Code-only).** The proceeds and the charges are two ordinary rows. Taking a release back means
  deleting the transfer and the charges row; until then the loan can't be deleted and its currency or type stays
  locked. Deleting only the transfer leaves a loan that owes just the charges.
- **TR5-K6 Another currency (Code-only).** A receivable's money takes the account's average value, so the rate typed for
  the receivable doesn't value it. An account in another currency that never got a rate stays out of main-currency
  totals while the debt is valued, which skews them, as any transfer from such an account does.

## Wide windows: rail and two panes (2026-11-26, `feature/foldable-split`)

- **WW-1 (Code-only, older than this work).** Folding, unfolding, rotating or resizing recreates the activity (the
  manifest handles no configuration changes). The full-page transaction editor's draft (`editorDraft`) and the transfer
  sheet's (`transferDraft`) are plain `remember` in `LucentoRoot`, so an open editor closes itself and unsaved edits are
  lost. The composer keeps its rows (they are in its ViewModel). Fix: hold both drafts in the activity-scoped
  `TransactionEditorViewModel`, and keep the editor's fields in saved state.
- **WW-2 (Verified on the emulator).** At 200 % text in a ~383dp pane, some titles and tiles end in "…" (Add
  transactions, a wallet's name, Wallet view's Transfer tile), as on a narrow phone. Nothing overlaps; every control works.
- **WW-3 (Code-only).** The wallets card grid doesn't mark the wallet open beside it (the rows view does). The detail
  pane has no `paneTitle`, so TalkBack doesn't announce that the right pane changed (each page's heading is read when
  reached).
- **WW-4 (Inferred).** Picking Insights on Home (or Scheduled on Budget) while it is already the default pane opens a
  second copy with a back arrow; Back returns to the default. Harmless.
- **WW-5 (Width verified on real Galaxy Z Folds; posture not checked).** Half-open (tabletop/book) posture: Lucento
  doesn't read the hinge, so the split line ignores it; not tried on a real device. Galaxy Z Folds are under 840dp both
  ways (Samsung lists them as medium width), so since 2026-11-26 the split starts at 804dp (owner): held in landscape
  they split, upright they keep one pane. **Read on real phones** (Samsung Remote Test Lab, 2026-11-27, default screen
  zoom; Chrome's `screen` size, device pixel ratio 2.625 = 420dpi):
  - Galaxy Z Fold8 (SM-F971N, Android 17): unfolded 933 × 704dp in its natural landscape orientation (it unfolds
    landscape-first), 704 × 933 upright.
  - Galaxy Z Fold7 (SM-F966U, Android 16): 832 × 750dp in landscape, 750 × 832 upright.
  - Lucento (debug build of main after #160) installed on the Fold7: the rail and two panes in landscape (Dashboard,
    Insights), the rail and one pane upright. Its window keeps the full width in landscape: the theme draws into the
    camera cutout (`windowLayoutInDisplayCutoutMode` always from API 30).
  - Not read on hardware: Fold5 and Fold6. Chrome DevTools' device list gives 829 and 860dp in landscape (690 and 744
    upright) at the same 420dpi, so they split the same way. The Pixel 9 Pro Fold (836 × 842) splits either way.
  - A larger screen zoom raises the density and lowers the width; at Samsung's default zoom all the above hold. The store
    screenshots say "held in landscape", which is true for every Fold read.
  - Emulators: Pixel 9 Pro Fold and Pixel Tablet (both orientations, and a 7-inch size, 2026-11-26). A real tablet is
    still to try.

## DataStore can miss a write for a reader that starts at the same moment (found 2026-11-25)

- **DS-K1 (Verified, local probe and CI).**
  - **Symptom:** `AppViewModelThemeTest` hung on CI on 2026-11-23 (`chore/settings-sync-followups`) and in 2 of 3 runs
    on 2026-11-25 (#150).
  - **Cause:** with DataStore 1.1.1, a reader of `preferences` that starts while a write is landing can miss that write.
    The value is stored, and a fresh read shows it, but that reader waits for the next change.
  - **Evidence:** a local probe repeating the test's case hung within 148 and then 31 repeats. With fresh reads it ran
    300 of 300.
  - **Test fix:** the test now waits with fresh reads (`themeBecomes`). No other test waits that way.
  - **In the app:** a screen that starts reading preferences in the same instant as a write could show the previous
    value until the next change. Nothing is lost.
  - **Follow-up:** when DataStore is upgraded (it waits for the compileSdk 37 work), check its release notes for this
    race.

## Help & feedback and the rating card (2026-11-25, `feature/help-and-feedback`)

- **HF-K1 The rating card hasn't been seen on a phone yet.** `LucentoLinks.PLAY_LISTING_PUBLIC` is on from 0.5.22 (the
  launch build, on internal testing until production), debug builds aren't on Play, and Google Play never says whether
  the card showed. Only the rule and the record are tested (JVM). An internal tester on 0.5.22 could see it after a week
  and 20 records; the first real check after launch: NEXT_TASKS HF-5.
- **HF-K2 Contact support's details depend on the email app.** The subject and the version lines go as Android's
  standard email extras; an email app that ignores them opens a blank email to the right address. Nothing is lost: the
  person writes as usual.
- **HF-K3 Two "Help" places until PR #77 is rebased.** The draft Contact support form adds its own "Help" section to
  Settings; rebasing it onto this one is NEXT_TASKS HF-4.

## Tester round (2026-11-24, `feature/tester-round-2026-11-24`)

- **TR4-K1 Card statement skips are kept on this phone.** "Skip this statement" is stored in this phone's
  preferences (not synced, not in the backup), so another phone on the same account, or a Shared Space partner,
  still sees the reminder and sets the amount aside. Follow-up TR4-2 in NEXT_TASKS.

## Milestones and the budget year (2026-11-23, `feature/milestones-budget-year`)

| ID | Issue | Evidence | Next |
|---|---|---|---|
| ML-K1 | A month spent exactly to its budget is red like an over month, as the Budget tab colours "Fully used": its square says 100 % and TalkBack says "fully used", but the legend's red reads "Over budget" | Code (`squareTone`, `healthTone`) | Owner call if testers ask |
| ML-K2 | The squares read the main currency's budget only, as the recap does (MCI-K4) | Code (`MonthRecaps.calendarYear`) | — |
| ML-K3 | A month with a budget but nothing recorded is an outline with a dash ("nothing recorded"), never 0 % used, so a quiet month doesn't read as a perfect one | Code; `MonthRecapTest` | By design |

## Monthly check-in, Progress, Follow Lucento (2026-11-23, `feature/month-close`)

| ID | Issue | Evidence | Next |
|---|---|---|---|
| MCI-K1 | The check-in shows only while Lucento is open: nothing reminds anyone on the 1st (by design for now; a reminder would be the app's first notification permission) | Code (`MonthCheckIn`) | NEXT_TASKS MCI-N2 |
| MCI-K2 | No switch turns the card off: a new setting would need backup schema 7 (unknown fields make a file invalid, and older builds refuse newer files), so "Not this month" is the only way to hide it | Code; docs/BACKUP.md | NEXT_TASKS MCI-N3 |
| MCI-K3 | The check-in's months aren't in the JSON backup: a restore during the card's days can bring the card back (one tap); with sync on they return from the account | `AccountSettingsPreferencesTest` | — |
| MCI-K4 | Progress reads the main currency only, as Home does; a budget in another currency is on the Budget tab, not in the recap | Code (`MonthRecaps`) | Owner call if multicurrency testers need per-currency recaps |
| MCI-K5 | A one-off amount has no label of its own: it is a category's amount for that month only | Code | NEXT_TASKS MCI-N4 |
| MCI-K6 | The year view's lock covers the 12-month overview only: every month's recap is free, as every month's report is free beside Insights' Pro trends | docs/MONETIZATION.md §3.4 | — |
| MCI-K7 | Steady Month looks back 24 months: a kept month older than that doesn't earn it | `ProgressAwardsTest` | — |
| MCI-K8 | Not yet run at a real turn of the month on a phone; checked on an emulator with its clock set | `MonthCloseCaptureTest` | NEXT_TASKS MCI-N1 |
| MCI-K9 | A plan hint shows as acted on only when the month has its own amount for its category. After an “onward” change from the plan page it is offered again, with a suggestion from the new usual amount; two bills due in one category each suggest only their own amount | `MonthPlanCopyTest` | — |
| MCI-K10 | Steady Month and the budget moment need dated amounts: a ledger whose every amount predates creation dates (pre-0.5 rows) earns neither until an amount is set again, as before; its recap can't say when its budget began | `BudgetMilestonesTest` | — |
| MCI-K11 | ~~One figure, two names~~ — resolved 2026-11-23: the owner chose “Net worth” on Home's card too | Owner answer | — |
| MCI-K12 | ~~The Follow sheet's brand marks tinted Lucento blue~~ — resolved 2026-11-23: one colour, the text ink, on a neutral tile (the owner's choice; the platforms allow plain black or white) | Owner answer | — |
| MCI-K13 | Seen by the critic, outside this change: Home's “+0% vs last month” shows a rising arrow; the compact segmented toggle (pinned headers) is 40 dp tall. (Fixed here: the card's label, now “Net worth”, is no longer cut at 200 %, and “Dashboard” stays whole at 130 % on a 360 dp phone) | Critics r2, r3 | Next Home pass |
| MCI-K14 | No fourth design round: after r3 REVISE 3.5 the owner chose “fix all, then PR”, so the round-3 fixes (card at 360 dp, save messages, year tap, plan-page order, toggle labels, P3s) were checked by recaptures and tests, not by the critic | Studio critic/reports/2026-11-23-month-close-r3-response.md | Owner review of the PR |

## Security and anti-tampering audit (2026-11-23)

The findings are kept in the private `lucento-studio` repository (`docs/security/2026-11-23/`), not here: this
repository is public, and the audit describes problems that are still open. Owner steps are in Mission Control ›
Tasks.

## Settings that follow the account (2026-11-22, PR #130 merged as `96e6287` on 2026-11-23)

| Id | Issue | Evidence | Next step |
|---|---|---|---|
| SS-K1 | **Applied on production**: the security audit's read-only check on 2026-11-23 found the table's three policies and the history row `20261122090000`. Was: not on production yet (lucento-test had it since 2026-11-23, OT-54), so release builds skipped the settings step every cycle (records synced as before; settings waited on the phone, nothing lost) | `AccountSettingsSyncTest` ("a project without the settings table…"); `user_settings_suite.sql` 23/23 on PGlite; production read-only, 2026-11-23: policies and history row present | — (OT-55 done) |
| SS-K2 | Not run on a phone or emulator, and never against a real Supabase project: the PostgREST upsert path (`on_conflict=user_id`, the skipped update returning no row) is only checked as the equivalent SQL on PGlite | JVM tests and SQL suites only | NEXT_TASKS SS-3, SS-6 |
| SS-K3 | After the update, phones of one account that were set up differently stay different until a setting is changed on one (by design: updating restyles no phone); a restore or a new phone gets the first updated phone's values for settings nobody changed since | `AccountSettingsSyncTest` ("updating Lucento changes nothing…") | — (documented, docs/SYNC.md "Known limitations") |
| SS-K4 | The sign-out dialog counts only records: a settings change made offline and not yet uploaded doesn't make it say "unsynced". It isn't lost: the same account signing back in gets it and uploads it; another account never receives it | `AccountSettingsSyncTest` ("the same account signing back in…"), `AccountSettingsPreferencesTest` | — |
| SS-K5 | A settings step that fails (no table, a refused save, offline) leaves no trace for support; the settings just stay waiting on the phone | Code reading (architecture review F11) | Add a safe "last settings problem" to sync status if support needs it |
| SS-K6 | A Partner on the Free plan can't save their personal settings (the row needs their own CLOUD): they stay on that phone while the space's records sync on the Owner's plan | `AccountSettingsSyncTest`; `user_settings_suite.sql` U17–U18 | Owner call if Partners should save settings on the Owner's plan |
| SS-K7 | Backup files made by this version (schema 6) are refused by older builds as "from a newer Lucento" | `BackupTest` | Release notes (NEXT_TASKS SS-4) |
| SS-K8 | Fixed before merge (QA and architecture reviews, 2026-11-22): a restore uploading defaults as the newest choices (Merge applied settings at all; Replace wrote defaults explicitly); a previous account's leftovers seeded into the next account; the first updated phone restyling the others; a file switching Smarter reading on (since 0.5.1); no Pro-theme check on the sync path; a Partner's ledger settings waiting forever; a second change of a waiting setting not triggering an upload; the join lost between retries | JVM tests named after each case; mutation runs (removing a rule fails its tests) | — |
| SS-K9 | **Pro-gate audit, 2026-11-23** (owner: can the new feature bypass the Pro gates?). It was an independent read-only review by lucento-architect, and the main session checked its findings in the code. Result: no way for settings sync or backup v6 to give a Free phone a Pro benefit, or to keep one after Pro ends, beyond the documented rule that a Pro theme already chosen stays (MONETIZATION §6.3 rule 4). Why: the colour theme is the only synced or restored value any gate reads, and every write of it checks this phone's own plan (picker, merge, Replace restore). A Merge restore writes no preferences. Saving settings needs the caller's own CLOUD, in the app and in the database, and the row is read only inside a sync cycle the plan allows. Hardened on `chore/settings-sync-followups`: **F1** the plan checks have no "allowed" defaults (SyncRepository's deny unless given, the others are required parameters); **F2** a refused Pro theme no longer says "changed on another device"; **F3** settings that can't be saved no longer make every return to the app sync; **PE-3** the theme picker checks the plan at the tap, so a plan that ends while the app stays open unlocks nothing; **PE-4** Settings' Sync now checks the plan in the ViewModel too, not only on screen. Older gaps it found: LP-K16 to LP-K18 | `AccountSettingsSyncTest` ("a sync built without the plan checks…"), `AccountSettingsPreferencesTest` ("a refused Pro theme…"), `ForegroundSyncUpToDateTest`, `AppViewModelThemeTest`, `SyncNowStepTest` | — |

## Lucento Scan — document intelligence (2026-11-22, `feature/scan-document-intelligence`)

| Id | Issue | Evidence | Next step |
|---|---|---|---|
| SC-1 | Accuracy is measured on OCR-like **text** (the independent corpus), not photos. Held-out set (39 documents, never tuned on): statement recall 99 %, direction 99 %, currency 97 %, receipt total 82 % (89 % with the one-tap choice), category 61 %, payment instrument 75 %, two receipts in one image 50 %. Real photos (glare, creases, fading, misreads) will score lower. | Verified (benchmark, `app/build/reports/scan-benchmark/holdout.md`) | Consented photo corpus (NEXT_TASKS SC-N1); phone test |
| SC-2 | Japanese, Korean and Chinese **photos** lose their words: only ML Kit's Latin model is bundled. Amounts, `¥`/`₩` and dates still read; PDFs with a text layer read CJK fine. | Code-only (design) | Owner decision: bundle the script models (APK +~4 MB each) or download them through Play services (a new download to disclose) |
| SC-3 | Locked PDFs can't be opened on Android 11 and older, nor on 12–14 without the platform PDF update (SDK extension 13); the person is told to save an unlocked copy. Text layers are read only on 15+ (and 12–14 with the update); elsewhere pages are OCR'd. | Code-only; device test on API 35 | Device check on an Android 12–14 phone |
| SC-4 | The Document Scanner needs Google Play services and ≥ 1.7 GB RAM; it downloads its module on first use (the first scan can wait). Without it the camera opens and says so. | Code-only (ML Kit docs) | Phone test on a low-end Android (e.g. Transsion) |
| SC-5 | ML Kit (text recognition, already shipped, and the scanner) sends Google technical diagnostics (device model, OS and app version, latency, error codes; never image or text content) — listed in the Privacy Policy from 2026-11-22. The website's /privacy page doesn't list it yet. | Verified (ML Kit data-disclosure page, 2026-11-22) | Website privacy update (NEXT_TASKS SC-N3); Play Data safety form |
| SC-6 | Side-by-side and stacked receipts split only when each part has its own labelled total; bills and confirmations photographed together stay one document. | Verified (benchmark) | Photo corpus will show how often this matters |
| SC-7 | A merchant no dictionary knows and no cue explains gets no category (the row asks, as before); a payee's habits need two saved transactions with the same name. | Verified (benchmark) | Grow the dictionaries (data only; docs/SCAN.md) |
| SC-8 | The reconciler's balance check uses the wallet's opening balance; a wallet created after the statement period is skipped, and backfilled history before a wallet's creation can make the balance differ (explained, never adjusted). | Code-only | — |
| SC-9 | Run on a real phone only by the owner: OT-53 on 0.5.15 (Document Scanner flow, PDF picker and password dialog, "Add anyway", the reconciliation panel's layout at 200 % font) was marked done on 2026-11-23 with no problems noted. No phone without Google Play services or with < 2 GB RAM has been tried | Owner's phone test, no notes | Tester reports on 0.5.16 |
| SC-10 | 0.5.15 (vc 20) requires a portrait screen: the document scanner's activity is locked to portrait, which Play reads as required hardware, so Play Console warned that 23 devices supported by the previous release (landscape-only, mostly Chromebooks) lose the app. The owner chose to publish it anyway and fix it in the next build (2026-11-22). | Fixed for the next build | `uses-feature android.hardware.screen.portrait required="false"` plus a CI check that fails on any required feature but faketouch (`fix/scanner-portrait-not-required`) |

## Pro experience: walls met again, previews (2026-11-19, `feature/pro-repeat-taps-previews`)

| Id | Issue | Evidence | Next step |
|---|---|---|---|
| PX-1 | Insights' preview draws its bars on the same scale as the free 3 months, so older months can be told apart by proportion (the owner's "real shape without readable figures"); below Android 12 only transparency softens them, as blur needs 12 (QA R8) | Code reading | Owner call, if wanted: a stronger veil or each period on its own scale |
| PX-2 | The session's memory of walls met is process-wide: it survives an account switch or a sign-out wipe (QA R6) | Code reading | — (a dialog seen is a dialog seen) |
| PX-3 | With money wallets and cards both full, the combined wall is remembered as money wallets: someone who met the money-wallet dialog first gets the combined one as the short message (QA R7) | Code reading | — |
| PX-4 | Not seen on a phone yet: the keyboard closing before a repeat message (Lucento Shared, Ask; QA H1, fixed in code), the sheet's message on gesture navigation, TalkBack on the message, the preview card and the try-on note | Emulator (3-button navigation) only | NEXT_TASKS "Pro experience — follow-ups" |

## Free limits and the Pro dialog (2026-11-19, `feature/free-limits-pro-dialog`)

| Id | Issue | Evidence | Next step |
|---|---|---|---|
| FL-1 | In the Compose test only: recreating the activity while the guided setup is pending (the text size changed right after "Continue to set up") threw "You must call setGraph() before calling getGraph()" from `MainScaffold`'s guide effect (`LucentoRoot.kt`), which pushes the guide while `currentDestination` is null. On a phone the effect runs after the first layout, when the NavHost has set its graph; the test runs effects early. Older than this change | Verified (emulator, `FreeLimitsShotsTest` at 200 %, 2026-11-19); code reading for the phone | Harden: skip the push while the destination is null (the effect re-runs once the graph is set), with a recreation test |
| FL-2 | A wallet whose stored type this version can't read shows as Cash and counts as a money wallet on screen, while the save's count skips it: with 2 money wallets and 1 of a newer version's type, Add shows the dialog where the save would accept (QA L7) | Code reading | Rare (needs a newer version's type); count it apart if it is ever seen |
| FL-3 | Cold start: the plan reads Free until its cache loads, while the repository waits for the cache; a Pro person's very first tap in that moment could meet a dialog (QA L9). The launch animation covers the window | Code reading; not seen | Hold the dialogs until `EntitlementManager.ready` if it is ever seen |
| FL-4 | Home's sync sheet, when paused, stays a status sheet with its own button rather than the dialog (it explains a state, customer copy D-4b; QA L6). Its button now reads "See Lucento Plan" and a Lifetime owner without Lucento Cloud reads "Cloud sync comes with Lucento Cloud" | Verified: JVM (`SyncPausedByPlanTest`) | — (by design) |
| FL-6 | Older than this change, seen by the design critic: the New wallet sheet's header starts about 17 dp from the top, under the status bar; at 200 % its title touches the clock, and a phone with a cutout could overlap them. Also: Skip on the cards step does what Continue does even with cards added; setup's rows can't be tapped to fix a balance; the goal sheet's Name label bites into its field | Verified (emulator, `fl-06`, `fl-xl-06`, `fl-02b`) | NEXT_TASKS "Free limits — follow-ups" |
| FL-5 | Older than this change: at 200 % text on a 360 dp phone the wallet editor's live card shows "Your credi…" and "PHP · Ph…"; the fields under it show both in full | Verified (emulator, `fl-xl-06`) | NEXT_TASKS "Free limits — follow-ups" |

## Scheduled bulk edit (2026-11-19, `feature/scheduled-bulk-edit`)

| Id | Issue | Evidence | Next step |
|---|---|---|---|
| SB-1 | Moving to a day of the month that the waiting date's month lacks (the 31st from November) anchors the plan on an earlier month that has it, so the editor's "First date" then shows that earlier date (Oct 31) though the plan never had it as an occurrence. Its waiting date and every later one are right | Verified: JVM (`ScheduleBulkTest`, "the 31st survives short months") | — (the editor shows the first date the dates are computed from) |
| SB-2 | Change day restarts the occurrence count, as an edit of the timing in the editor does; anything recorded keeps its own key and date. A weekly plan's "same week" is the phone's week (the sheet names it, e.g. "Sun to Sat") | By design; Verified: JVM (`ScheduleBulkTest`, "a weekday move stays in the week the phone shows") | — |
| SB-3 | The duplicate warning compares by the debt only: two plans paying one loan from different accounts (half from each) also warn, and "Add another" carries on | By design | — |
| SB-4 | Schedules sync whole rows, last writer wins (`SyncRepository`). If one phone marks November paid offline while another, not yet synced, moves the plan's day, the moved row can win and November's occurrence is due again under a new date key, so it could be paid twice. Editor edits have the same risk; bulk changes make it likelier | Code-only (QA, 2026-11-19) | A merge rule for `next_index` (keep the higher) would close it; not in this change |
| SB-5 | Rotating the phone in the moment a bulk change is being written can lose its confirmation (the change is saved; the sheet stays open). Mark paid has the same window | Code-only (QA, 2026-11-19) | — |

## Monthly budget card redesign (2026-11-18, `feature/budget-card-constraints`)

| Id | Issue | Evidence | Next step |
|---|---|---|---|
| BC-1 | The brief defined Spendable wallets as the selected wallets less upcoming transfers that aren't expenses, and asked that no upcoming obligation come off both limits. Lucento's figure subtracts upcoming bills and loan and card payments too (the money-on-hand rule since the tester round), so bills come off both limits. That is deliberate: the verdict takes the lower figure, never the sum, so nothing is taken twice, and leaving bills out would let Safe to spend promise money they are about to take. Example: ₱20,000 in the wallets, ₱6,000 of bills and ₱4,000 to savings due leave ₱10,000; the brief's formula would show ₱16,000. The sheet lists the bills under both | Verified: JVM (`SpendingCapacityTest`, "an upcoming bill comes off both limits…") | **Decided** (owner, 2026-11-18, OT-40): keep bills in both |
| BC-2 | A bill paid from a wallet that isn't spending money (savings, say) lowers Budget remaining but not Spendable wallets: the budget counts every expense, the wallets only what leaves them | Code-only (`MoneyOnHandCalculator`: deductions come from spending wallets only) | By design |
| BC-3 | The widget's reasons are short forms of the card's sentences, in its words since QA round 1 (2026-11-18), which also fixed a wrong one: a budget spent to the last peso said "Bills due take what’s left" with nothing left before the bills. With equal limits the widget gives no reason (Home says "Both…") | Verified: JVM (`SafeToSpendCaptionTest`) | — |
| BC-4 | With Show cents off, a limit's two parts may not add up to its figure by a peso: each rounds on its own (TR-3) | By design (TR-3) | — |
| BC-5 | Seen in the design review, older than this change: To watch colours a category by its exact share while the percentage is rounded, so 79.95 % shows "80 %" in green beside a real 80 % in amber; "days elapsed" and the days left both count today | Design review 2026-11-18 (w411/03, w411/06) | NEXT_TASKS "Monthly budget card — follow-ups" |

## Tester round (2026-11-17, PRs #98–#101)

| Id | Issue | Evidence | Next step |
|---|---|---|---|
| TR-1 | Until `20261119090000_wallet_kinds_and_spending_money.sql` is on a project, that project refuses an investment wallet, a wallet with a kind, an icon or a spending choice, a card's counted credit and a scheduled transfer from a v14 build. A refusal holds back the whole upload batch it is in, and transfers into a refused wallet wait with it. Nothing is lost: it uploads once the migration is applied | Code-only (QA N8; `SyncRepository` sends the keys only in batches that use them); the paste file passed 19 checks on PGlite | **Resolved 2026-11-18**: applied to both projects (OT-38); production checked |
| TR-2 | A second phone still on an older version skips a pulled investment or scheduled transfer, but transfers into that investment still arrive. That phone keeps them under a placeholder "Restored account" (cash), which counts in its Safe to spend. Editing the placeholder there could overwrite the investment's type on the server. Receivables have had the same exposure since round 10. After the update, the placeholder stays until the investment changes on another phone | Code-only (QA F6; `SyncRepository.resolveWallet`) | Every phone on an account should be updated; a server guard and a one-time re-pull are in NEXT_TASKS |
| TR-3 | With Show cents off, rounded lines may not add up to a rounded total (₱10.50 + ₱10.50 shows ₱11 + ₱11, total ₱21) | Verified: JVM (`MoneyFormatterTest`); by design: totals round the exact sum | — (the Settings note says so; a transaction's own view stays exact) |
| TR-4 | When a type change clears a wallet's kind or spending choice, the clearing isn't sent if nothing else in that upload batch carries the new keys. It is harmless, because every phone re-checks a kind against the type. In a batch that carries the keys, an edited wallet sends what this phone holds: last writer wins per row, as for every other column | Code-only (QA N4) | — |
| TR-5 | A credit card in another currency can't count part of its credit, even when its wallet has a rate | Code-only (`MoneyOnHandCalculator.contribution` needs the limit and the chosen amount in the card's currency) | Only if a tester asks |
| TR-6 | Already there before the round, seen at 200 % text: the Home hero label is cut ("NET WALLET …"); the bell badge is clipped; full-height sheets have no status-bar scrim, so the clock overlaps titles; the transaction editor's filled dropdown labels are cut ("From · Bank account · P…"). Also seen: dark sheets on a light phone hid their status bar icons (fixed in #102, checked on API 35) | Design review round 1 (pre-existing list); screenshots in `artifacts/tester-round-2026-11-17/font200/` (local) | Polish: 150–200 % looks never block, clipping does (owner rule 2026-11-12) |
| TR-7 | At 0, Safe to spend doesn't say how large the shortfall is (owner decision 2026-11-03); the critic suggests "₱2,340 short for what's due" | Design review round 1 | Owner call |
| TR-8 | A ledger of expenses alone leaves Safe to spend to the budget until money is recorded in a spending wallet (a starting balance, income, a transfer in or an adjustment). A ledger that records some income but not every outflow can read 0 with "Your spending wallets show no money"; the (i) explains, and Adjust balance fixes the balances | Verified: JVM (`MoneyOnHandTest`, `SafeToSpendCaptionTest`) | By design; watch tester feedback |
| TR-9 | **Fixed 2026-11-17** (QA audit of #101). Counted card credit was never used up, and marking a card bill paid raised Safe to spend (F2). New and expenses-only ledgers fell to 0 with an untrue reason (F1). A foreign wallet's bills weren't set aside (F3). A card couldn't be saved once its limit was cleared (F4). A Partner saw a button that couldn't save (F5). Overdue debt payments could take more than was owed (F7). A synced transfer schedule into a card was counted twice (F8). **Fixed 2026-11-18** (QA re-check): paying the card as you go counted the charges twice (N-A), a refund after the statement counted twice (N-B), and a statement paid from savings dropped its charges from the counted credit (N-C). Payments and refunds now settle what was owed when the month opened first | Verified: JVM (`MoneyOnHandTest` +12, `ValuedSchedulesTest`, `SafeToSpendCaptionTest`, `CardSpendingTest`, `TesterRoundSyncTest`, `SharedSpaceGuardsTest`); 1,564 tests pass | — |
| TR-10 | A card without billing days whose bill from last month is marked paid this month is recorded on its due date, last month. That charge then sits outside this month's counted credit, so Safe to spend rises by the bill (QA N-D) | Code-only | Accepted for now; default the paid date to today for overdue occurrences if testers trip on it |
| TR-12 | After "Change" on a card in the spending money sheet and Save, the card's editor closes back to Home rather than to the sheet; at 360 dp the five Home shortcuts wrap 3 + 2 with the short row left-aligned | Design review round 3 | Polish, if testers notice |
| TR-11 | The "money recorded" rule is all or nothing: one inflow in any spending wallet brings every expenses-only wallet into the figure. That can move Safe to spend from the budget's figure to 0 the day the first income is recorded (QA N-G). It is defensible, because a negative cash wallet often offsets unrecorded withdrawals, but there is no one-time explanation when the money first sets the figure | Verified: JVM (`MoneyOnHandTest`) | Owner call: a one-time notice, or keep as is |

## Ask Lucento's AI answers on by default (2026-11-17, `feature/ai-answers-on-by-default`)

| Id | Issue | Evidence | Next step |
|---|---|---|---|
| AI-1 | **Fixed 2026-11-17**: on the free plan Ask said "N left today", and its consents said "a daily allowance, shared with Smarter reading", though Free gets 10 AI questions a month and no Smarter reading. The count and every allowance sentence now follow the plan (`AskAiCopy`; the server's `plan` in the reply, else `ProGates.aiAllowancePerDay`) | Verified: JVM tests (`AskAiCopyTest`, `ProxyCallTest.askLucentoReadsHowTheAllowanceRuns`, `ProGatesTest`); on API 35 the card says "The free plan includes 10 AI questions a month" | — |
| AI-2 | **Owner decision 2026-11-17**: AI answers are on by default for a signed-in account (Free included) and confirmed once. The first question shows a card; nothing is sent before **Ask Gemini**, and **Keep answers on this phone** turns them off. Smarter reading stays Pro-only and opt-in. Privacy Policy 2026-11-17 | Verified: JVM tests (`AskAiRouteTest`, `AskAiPreferencesTest`, `SettingsHubTest`); `AskAiConfirmTest` on API 35 at 100 % and 200 % text, 6 passing runs: no token is requested before Ask Gemini; Keep sends nothing and turns the switch off. Screenshots in `artifacts/ai-answers-default/` | CI runs `AskAiConfirmTest` on API 30 |
| AI-3 | **Closed 2026-11-19**: the owner saw the whole path with a real Gemini answer on a release build (0.5.14 vc 19, OT-36), including "9 left this month". Debug builds still have no AI proxy | — | OT-36 done |
| AI-4 | The website's /privacy, homepage privacy table and FAQ describe the new default, so they go live with the release that has it, not before | lucento-website PR #36, merged with 0.5.12 (owner's choice) | — |

## AI allowance per month (2026-11-23, `feature/ai-allowance-monthly`)

| Id | Issue | Evidence | Next step |
|---|---|---|---|
| AI-5 | Builds before this change (0.5.17 and older) still say "50 AI questions a day" and call Pro's count "N left today" until they are updated; the server's monthly limit (Free 5, Pro 45) applies to them as soon as `20261123120000_ai_allowance_monthly.sql` runs | Code-only | Release the next build soon after the migration (testers only before launch) |
| AI-6 | **Decided 2026-11-23** (owner: "Remove the card"): the Pro welcome deck no longer deals the Smarter reading card. `ProWelcome.stops` leaves it out; the enum value, copy and art stay, so progress saved on phones still reads and the card can come back | Verified: `ProWelcomeTest` | — |
| AI-7 | Smarter reading is turned off for everyone without a message (the consent's key moved to `smart_reading_v2`); someone who used it finds messages read on the phone until they turn it on again in Settings | Verified: `SmartReadingConsentTest` (by design, owner: "We turn off Smarter Reading") | Say so in the release notes |

## Play Console edge-to-edge warnings on 0.5.10 (2026-11-16, `fix/edge-to-edge-deprecated-apis`)

| Id | Issue | Evidence | Next step |
|---|---|---|---|
| E2E-1 | **Fixed 2026-11-16**: "Your app uses deprecated APIs or parameters for edge-to-edge" (`Window.setStatusBarColor`, `setNavigationBarColor`, `LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES`; starting in `s12.b`, `v12.b`, `n2.p`). The 0.5.10 AAB's R8 map resolves them to androidx.activity's `EdgeToEdgeApi26`/`EdgeToEdgeApi29.setUp` and an API outline that `EdgeToEdgeApi28` uses, so all of them come from `enableEdgeToEdge()`. activity 1.13.0 still calls them (its new `EdgeToEdgeApi35` too), so upgrading the library is not a fix. `core/designsystem/theme/SystemBars.kt` replaces it, and the themes set the bars' transparency and the cutout mode (`values-v28` shortEdges, `values-v30` always) | Verified: `dexdump` of the 0.5.10 AAB found 2× `setStatusBarColor`, 2× `setNavigationBarColor`, 1× `setStatusBarContrastEnforced` and 2 cutout writes, all in activity's classes; the new release APK has none of them and no `EdgeToEdge` class (R8 drops it). CI now fails a release that has them | In 0.5.11 (vc 16): the owner uploads it and checks Play Console (OT-35) |
| E2E-2 | "Edge-to-edge may not display for all users" is Play's general advice for apps targeting SDK 35+. Lucento has drawn edge to edge with insets handled since before targetSdk 36 (CI's API 30 tour, API 35/36 website shots) | Inferred from the wording; Play gives no more detail | Check whether it clears after the next upload; if it stays, it needs no app change |
| E2E-3 | Device coverage: API 28 and API 35 checked by hand; Android 11–14 only through CI's API 30 tour | Verified (`artifacts/edge-to-edge/`): the old `enableEdgeToEdge` build vs the new one on the same seeded data. API 28: dark theme over a light system identical in both bar strips (pixel diff 0), light theme gets dark icons, a tall-notch emulation fills beside the notch in landscape as before (the window reports cutout mode 1 from the theme). API 35: dark identical (the only status-bar diff is the emulator's signal icon), light theme gets dark icons, no scrim behind 3-button navigation. Verified (CI) on PR #92's API 30 tour: 77 of 78 shots have bar strips identical to `main`'s run; `07a-awards-cabinet` caught the Dashboard before the Awards sheet had drawn (it waits for the sheet's text in the Compose tree, not on screen), and `07b` shows the sheet open | — (the `07a` timing could wait for the sheet to settle if it recurs) |

## Budget tab with foreign-currency wallets (2026-11-16, `fix/budget-screen-multicurrency`)

| Id | Issue | Evidence | Next step |
|---|---|---|---|
| BF-1 | **Fixed 2026-11-16**: the Budget hero's "Safe per day" left out spending from wallets in other currencies, which the hero's own Spent and Remaining, and Home, count at its value (₱200 remaining beside ₱266.66 safe per day). `BudgetScreen` passed the untranslated lists to `budgetDailyFigure`; it now takes the `TranslatedLedger`, so they can't be passed | Found Code-only by the custom-budget-periods audit; fix Verified by JVM tests (`BudgetDailyFigureTest`: foreign spending within budget equals Home's safe to spend; over budget leaves nothing per day) | A look on a phone with a multicurrency ledger when convenient |
| BF-2 | **Fixed 2026-11-16**: "You stayed within <month>'s budget" read the untranslated transactions, so a month that foreign-wallet spending took over budget could still be celebrated. `BudgetMilestones.monthToAcknowledge` now takes the `TranslatedLedger` | Found Code-only; fix Verified by JVM test (`BudgetMilestonesTest`: over → no celebration, under → celebrated) | — |

## Mission Control V1 (2026-11-15, `feature/mission-control-db`, `lucento-mission-control`)

| Id | Issue | Evidence | Next step |
|---|---|---|---|
| MC-1 | **Resolved 2026-11-15**: after the local end-to-end run (6 Playwright tests, a 72-screen tour per privacy state), the owner deployed parts A–D on lucento-test; sign-in through Supabase's own Auth and gateway, a grant and its revoke work | `lucento-mission-control` `npm run local`, `npx playwright test` (CURRENT_STATUS) | OT-27 on lucento-test (DEPLOYMENT.md D) |
| MC-2 | Revenue counts subscription **first** payments only: renewals' order ids are never stored (tokens aren't kept, only hashes) | `public.purchase_links.order_id` is the first order; Orders API has no list | Website records `latestSuccessfulOrderId` on re-verification before the first renewals (NEXT_TASKS) |
| MC-3 | **Resolved 2026-11-15**: the owner kept both retention rules (FOUNDER_DECISIONS IN-1, IN-2): support requests deleted 12 months after their last message (and with the account); backups kept 28 days (the design said 90; 28 keeps the delete-account page's "within 30 days"). Both are in Privacy Policy 2026-11-15 (PR #77) | `mc.daily_rollup`, `.github/workflows/backup.yml` | — |
| MC-4 | Suspension ends sessions and refuses refresh, but an access token already issued keeps working up to its expiry (1 hour); on the phone, Pro from server rows leaves (session ended → signed out) while a Google Play purchase still unlocks Pro locally | `mc_api.suspend`; `EntitlementManager.signedOut`; Supabase JWT expiry | Accepted; the suspend dialog says so |
| MC-5 | Step-up freshness reads `auth.mfa_amr_claims.updated_at` (and the JWT `amr` timestamp as a fallback). That Auth refreshes the claim's time on every re-verification is from Auth's code, not its docs | `mc.fresh_mfa` | Confirm on lucento-test (DEPLOYMENT D): a Lifetime grant right after a code works, and 11 minutes later asks again |
| MC-7 | Until the owner turns on **extended data**, Overview shows no active accounts, Revenue shows counts without amounts, and Emails counts Lucento's mail without addresses. Intended: today's privacy policy doesn't list those | `mc.settings` defaults (`extended_data_enabled` false); suite S4/S4b/S5 | Owner turns it on, then the records view, once the Contact-support release and the website's /privacy are live (DEPLOYMENT.md H) |
| MC-6 | Vercel Hobby is for non-commercial use; Mission Control and the website belong to a business selling Pro | INTEGRATION_REQUIREMENTS §4, FD-V1 | Owner checks the terms or upgrades (DEPLOYMENT C1) |
| MC-8 | **Resolved 2026-11-16, not a page defect.** The WebKit "hydration" warning came from the QA tool: Playwright's screenshots hide the text caret by writing `style="caret-color: transparent"` into every input in WebKit, and on the heavy week-47 page the first screenshot landed before React hydrated, so React saw attributes the server never sent. Confirmed both ways (450 inputs styled and 1 error with `caret: 'hide'`, none with `'initial'`). The studio's QA scripts now shoot with `caret: 'initial'` (studio `c4e9550`); WebKit capture of /marketing, week 46 and Overview: `pagesWithErrors` 0. The page also sets `formatDetection` off | console `.local/caret-probe.mjs`; studio `qa/out/mc-mkt-r3pre-webkit2` | — |
| MC-9 | **Resolved 2026-11-17:** the week 47 and week 48 pushes to TEST uploaded every video and picture to the real private Blob store through Claude's tool. Was: the real Blob API hadn't received an upload from Claude's tool yet. With progress reporting on, the SDK streams the body and sends the type in `x-content-type` and the size in `x-content-length`; the local stand-in accepts both, the real API is untested | lucento-studio `marketing/mc/test/sdk.test.mjs`; console `api/marketing/dev-blob` | The first TEST push (OT-34, DEPLOYMENT I6) |
| MC-10 | Claude's truth lines cite rule codes (T16, T19 …) with no plain-language list in any repository; the card shows only the pass/fail chip up front and the codes under "What Claude checked" | lucento-studio `marketing/weeks/*/SCHEDULE.md` | Claude writes the rule's words beside each code, or a rules list is added |
| MC-11 | Claude reads change requests only when the owner pastes the prompt (no scheduler): a request is "Saved for Claude", and the page says when Claude last checked. **By design** (owner 2026-11-16: keep pasting the prompt, no scheduled checker) | MARKETING_APPROVALS.md §2 | — |
| MC-12 | Auto-posting hasn't run against the real platforms yet: the owner's Meta, Google and TikTok apps don't exist until OT-37. Unconfirmed until then: whether the Meta app goes **Live** without App Review (posts from a development-mode app are visible only to its admins), whether YouTube keeps API uploads private (the card then says "Uploaded, but private"), and whether TikTok's sandbox takes uploads to drafts | MARKETING_AUTOPOST.md §2; console DEPLOYMENT.md J4–J9 | The first watched post (J9) |
| MC-13 | Console dependencies: `next` 16.4.3 has a moderate advisory (GHSA-mfr8-8qww-v76h: `'use cache'` called through `unstable_cache()`, which the console doesn't use; fixed in 16.4.6), and `zod` < 4.6.6 (high: memory with oversized collections) comes in through `@vercel/blob` → `@vercel/oidc`; `npm audit fix --force` would downgrade the Blob SDK. `next build` and `next dev` stop once to report it (running them again continues) | console `npm audit` (2026-11-17) | Next part fixed: 16.4.6, console PR #13 (fd3d231). Open: `zod` waits for the next `@vercel/blob` |
| MC-14 | **Resolved 2026-11-20** (console da5dcdb, Tasks PR #14). The console's automatic sign-outs now end only that browser's session (`signOut({ scope: 'local' })`): idle and 12-hour expiry, a login that isn't an admin, a cancelled sign-in. **Sign out** (the button) still ends every session, deliberately. A save refused because the session ended elsewhere now says so: the page asks `/api/session` before blaming the network. The sign-in page explains (`?reason=ended`). Was: the idle sign-out ended every session of the admin, and the other browser's dialog then said "No connection" for ever (design critic, Tasks round 3 confirmation) | console `src/proxy.ts`, `src/app/(auth)/actions.ts`, `marketing/session.ts` `safe()` | e2e `tasks.spec.ts`: an idle browser signs out only itself; after Sign out elsewhere the dialog says signed out and keeps the note |
| AC-1 | **Resolved 2026-11-21** (owner, OT-16 part 1): an Android client for `com.lucento.app` with the new Play signing key (SHA-1 `3F:DC:90:…:86:66`, "Quantum-ready (beta)") is in project Lucento, beside the previous Play key's and the upload key's. Not yet proven by a Google sign-in on a copy installed from Play. Was: the accounts audit found no client for the new key, so **Continue with Google** could fail (DEVELOPER_ERROR) on copies signed with it | `docs/ACCOUNTS.md`; Google Cloud project Lucento | Watch the first Google sign-in from a Play-installed copy (a tester or the reviewer) |
| AC-2 | The OAuth client "Lucento Android" (2026-11-03) pairs the release package `com.lucento.app` with the debug keystore's SHA-1. That is a leftover from before the upload and Play clients; it was last used 2026-11-15, probably by a locally built release-variant test | `docs/ACCOUNTS.md` | Delete it after launch, once no test build needs it |
| AC-3 | The Play billing service account's key (created 2026-11-12, in Vercel's `LUCENTO_PLAY_SERVICE_ACCOUNT_JSON` only; no key in any repository, checked 2026-11-21) never expires | Google Cloud project Lucento AI | Rotate it after launch: a new key into Vercel, then delete the old one |
| AC-4 | jerald23simagala@gmail.com's Google Cloud has unused projects: three "My First Project" and "Default Gemini Project" (two flagged "unattended"). The KlaroPH projects belong to KlaroPH | Google Cloud | Owner's optional cleanup |
| MC-19 | Tasks design-review leftovers (all P2/P3, not blocking; critic confirmation 2026-11-20). (a) Another task's "Start here" card is still the only bordered box in the list while a task is open. (b) In a 624 px task column at 130 % the bar wraps to two rows (header + bar ≈ 30 % of a 1366×657 window; it stops sticking only above a fifth of the screen). (c) After signing in from the dialog's Sign in link the page opens the task without landing on it (`#task` is lost between /login and /mfa). (d) Shell-wide: 40 px menu items with a mouse (44/48 px on touch), the page heading (22 px) only slightly larger than a task's title (20 px), and text faintly visible through the 90 %-opaque header in Firefox and WebKit. (e) One WebKit reduced-motion cell changed 5 % on the dev server (hydration): recheck on a production build | console `tasks/page.tsx`, `TaskClient.tsx`, the shell | A later design pass; (c) carry the hash through `next` |
| MC-20 | Meta now labels **Instagram API setup with Facebook login** as legacy (seen 2026-11-21 while setting up the Meta app): it still works, but only "API setup with Unified login" gets new features. Auto-posting publishes to Instagram through the Page's Facebook login (`src/lib/autopost/meta.ts`) | Mission Control auto-posting; Meta app "Lucento Mission Control" | Watch Meta's changelog; move to the Unified login setup if Meta announces an end date, ideally before auto-posting starts on production |
| MC-21 | A form left open across a redeploy can fail once: on 2026-11-21 a sign-in code sent from a page of the previous deployment was refused ("Failed to find Server Action") right after a redeploy. Reloading fixes it | Every console form (Next.js deployment skew) | Vercel's Skew Protection (paid plans) would prevent it; otherwise reload after a redeploy |
| MC-22 | Vercel flags `MC_SESSION_SECRET` as a readable secret (type Encrypted, not Sensitive), seen 2026-11-21 | Vercel › lucento-mission-control › Environment Variables | Owner, later: re-enter it as Sensitive (every session ends once) |
| MC-23 | **Resolved 2026-11-22** (console #16): the owner was signed out after 30 minutes while using Mission Control, because only requests counted as activity (reading, scrolling or typing didn't), and the limit couldn't be changed. Now every page tells the server about activity at most once a minute, and Settings › You chooses the idle limit per browser (30 minutes to 8 hours; 12 hours absolute) | `src/components/shell/SessionKeeper.tsx`, `src/lib/session-cookie.ts` | — |
| MC-24 | Auto-posting can't set the platforms' AI labels (Facebook and Instagram "AI info", YouTube's "Altered or synthetic content", TikTok's AI-generated content), so narrated videos are posted by hand on Reels and YouTube, and finished in the TikTok drafts (found 2026-12-01 while building the launch pack). Meta Business Suite's own post and Reel composers have no AI label either (2026-12-03): the launch week's two narrated videos say so in their captions, and Claude adds Facebook's and Instagram's label after they are out where those apps offer it; YouTube Studio and TikTok Studio set theirs when scheduling | console `src/lib/autopost/*`, `docs/marketing/launch/TRUTH_RULES.md` T41, T45 | By design for now; YouTube's API has `status.containsSyntheticMedia`, a later console change could set it |
| MC-25 | Production's `MC_INGEST_SECRET` (Vercel) didn't match the database's app secret after the move to production (OT-28, 2026-11-21), so every app-secret call was refused `bad_secret`: no Resend delivery event was ever stored (`mc.email_events` empty), and the first Marketing push (launch pack 2026-W50, 2 Dec) couldn't mark its 12 files ready; auto-posting's results would have been refused too. Found 2 Dec from `mc.rate_counters` (refused:bad_secret) | console `/api/marketing/uploaded`, `/api/webhooks/resend`, `/api/autopost/tick`; `mc.ingest_secret('app')` | Owner: OT-37 part 3 (`select mc.rotate_ingest_secret('app');`, paste into the Production `MC_INGEST_SECRET`, redeploy); then Claude re-runs `mc.mjs push 2026-W50`, which records the files already in the store |
| MC-15 | **Resolved 2026-11-21** (OT-28): before the switch Claude saved the TEST list (every task, state and history: `%USERPROFILE%\.lucento\mc-tasks-copy-TEST-2026-11-21.json`), then pushed the 19 tasks to production and replayed each state with a note carrying its TEST history. Was: nothing copied the list to production, and after the switch the TEST list is reachable only through protected previews | OWNER_TASKS.md §7 | A reusable `tasks.mjs copy` would help a future move; none is planned |
| MC-16 | Claude reads the owner's task marks only when the owner pastes "Check my Mission Control tasks" or when a session works on something a task touches (no scheduler), as for Marketing (MC-11) | OWNER_TASKS.md §5–§6; the page shows when Claude last read | By design; notifications are DESKTOP_APP.md step 2 |
| MC-17 | A task's step ticks live in that browser only (localStorage, per task and write-up version): another device, a private window or a cleared browser starts unticked, and Claude never sees them | OWNER_TASKS.md §5 | By design; a note on the task tells Claude where the owner stopped |
| MC-18 | "Vercel deployments" on Infrastructure says Not connected: `VERCEL_TOKEN` and `VERCEL_PROJECT_IDS` (in `.env.example`) aren't set by any DEPLOYMENT.md part (found while writing OT-28) | console `.env.example`, DEPLOYMENT.md | Add an optional part (or a step in OT-30) |

## Found while verifying the launch film (2026-11-14, re-checked on 0.5.14 on 2026-11-19)

All **Code-only** (first read on `main` `0679ccf`, re-read on `c4458d9`); details in
`docs/marketing/LAUNCH_VIDEO_FEATURE_DISCOVERY.md` §6.

- **Free users could spend Ask Lucento allowance on Smarter reading.** In the local website repo the interpret proxy counts a request before rejecting non-Pro users (`src/pages/api/interpret.ts` ~154–166, `consume_ai_request`). **0.5.14: not reachable from the app** (Smarter reading is Pro-gated on the phone, `ProGates.smartReadingAllowed`); the server's order wasn't re-checked.
- ~~Home's info tooltip still says "Nothing is converted between currencies."~~ Fixed in #116 (merged 2026-11-19 as `6949bd1`; not in a release build yet): it explains foreign wallets' main-currency value; TalkBack also reads "Assets" now.
- ~~The Ask Lucento hero types "What's my top 5 spending categories?"~~ Fixed in #116: "What are my top 5…", like the chip.
- ~~The AI counter says "N left today" although Free's allowance is per month.~~ Fixed: "N left this month" on Free (`feature/ask/AskAiCopy.kt:21`).
- Onboarding's "Never miss a bill" relies on in-app reminders only (no notifications). The owner accepts the wording
  (2026-11-14); the launch film uses it for Scheduled transactions.
- ~~The onboarding summary's "Synced with your account" doesn't say sync is Pro.~~ Fixed in #116: it says synced only when the plan includes sync (`StorageSummary`).
- ~~The plan page says debts are "free on every plan, with no limits".~~ Fixed in #116: debts left out of that sentence.
- ~~The editor allows "No category"; the composer requires one.~~ Confirmed on 0.5.14, fixed in #116: income and expenses need a category in the editor too.
- ~~Rows beyond 30 in one composer message are dropped silently.~~ Fixed in #116: the reply says what was read (`CaptureLimits`), also past 2,000 characters and with Smarter reading.
- ~~README and CHANGELOG are stale.~~ Fixed in #116: README "What works today" is 0.5.14; CHANGELOG marks the reverted first run and says it stopped on 2026-11-01.

## Sign out (2026-11-12, `feature/sign-out`)

- **Not run with a real account** (Code-only + unit tests; the owner chose to merge on CI, 2026-11-14). The dialogs, the profile row and the Account page ran on the
  API 28 emulator at 100 % and 200 %; Keep them here, Remove and sign out, Save a backup and the welcome note have JVM
  tests for their logic but no device pass with a signed-in account on lucento-test yet.
- **The welcome note is lost if the app dies between the wipe and onboarding reading it** (Inferred). It is read once
  when onboarding starts; harmless, it only explains what happened.
- **After Save a backup the person signs out again by hand** (by design): the dialog closes, the file is saved, and the
  result shows under the account.

## Fast capture and voice in Ask Lucento (2026-11-15, `feature/fast-capture-ask-voice`)

| ID | Issue | Evidence | Next step |
|---|---|---|---|
| FC-1 | The microphone moved into `VoiceInput`, shared by the composer and Ask Lucento. The composer is meant to behave as before (one deliberate change: words heard when leaving mid-sentence now follow typed text instead of being dropped), and Ask's microphone is new. No spoken words have gone through either yet | JVM tests (`SpeechRequestTest`), the debug build, and an API 35 emulator pass of the paths around speech (permission, refused permission → the speech service's window, also after a rotation, listening sheet, offline note, online-voice consent, silence timeout, 200 % text). The emulator's speech service produced no text, so a spoken question or transaction was never sent | Owner, with 0.5.10 (NEXT_TASKS OT-32): speak in Add transactions and in Ask Lucento, offline and with online voice; refuse the microphone once to see the speech service's window |
| FC-2 | Settings' Smarter reading switch has no Pro lock, although MONETIZATION.md's feature table says "consent switch shows the lock". A Free user who turns it on waits for the proxy's `403 pro_required` on every message, then gets on-phone reading ("Read on this phone — Smarter reading is part of Lucento Pro"): slower, with nothing gained. See also "Free users can spend Ask Lucento allowance on Smarter reading" above | Code (`SettingsScreen.SmartReadingSection`, `HybridTransactionInterpreter`); not reproduced on a device | **Fixed 2026-11-15** (owner chose the lock): `ProGates.smartReadingAllowed` (the phone's plan, as every other Pro gate) locks the Settings switch with a Pro note, and the interpreter and the composer skip Gemini without it. An earlier consent is paused and can still be turned off. Not seen on a device: debug builds hide Smarter reading |

## Voice input (2026-11-13, `fix/voice-online-fallback`, PR #60)

| ID | Issue | Evidence | Next step |
|---|---|---|---|
| VI-1 | Lucento's own listening (`VoiceSession`/`VoiceCapture`) restarts the speech service after each stretch. On some phones a restart may beep, or clip a first word spoken during the ~0.5 s gap | Inferred (Android docs, developer reports). **Owner's phone, 2026-11-13: the listening test build (0.5.5-debug) worked, and no beep or cut-off word was reported** | Watch for reports from other phones; if one beeps or clips, restart only before the first words and rely on the silence hints after them |
| VI-2 | Which error a speech service reports for "no offline language pack" differs by phone. Offline, any language, network or unknown error is treated as "can't listen offline" and offers online voice | Code (`VoiceSession.failureFor`); on the owner's phone, which has no offline English pack, voice worked with the test build (2026-11-13) | Note the error on other real phones (logcat) and narrow the mapping if it misfires |
| VI-3 | The website's `/privacy` doesn't have the new "Voice input" section yet | Verified (not exported) | **Re-exported for 0.5.8** (Privacy Policy 2026-11-14) in lucento-website #29, together with an "Online voice" row in the homepage's short privacy list |
| VI-4 | Owner test round 1 (#37) adds "a code to reset your password when you ask for one" to the Privacy Policy's account emails. The website still publishes the 0.5.8 text (2026-11-14) | Verified (text diff, 2026-11-14) | **Re-exported for 0.5.9** (released 2026-11-14, so the version stays 2026-11-14) in lucento-website, with the 0.5.9 release |

## Home-screen widgets (2026-11-12, `feature/home-widgets`)

- **Android 9–11: square corners** (Verified, API 28). Glance's `cornerRadius` needs Android 12; older launchers draw
  the widget as a rectangle. Accepted.
- **Text fitting is estimated** (Verified on one emulator; Code-only elsewhere). Glance can't measure text, so
  `WidgetFit.kt` plans from measured line boxes and generous character widths. Nothing can overflow, because each text
  gets exactly its planned lines, but an unusually wide phone font could end a line in "…" a little early.
- **A widget tap made under App lock waits for the unlock** (Inferred). Tap Speak, leave at the lock screen and unlock
  later: the composer then opens listening. Harmless, since nothing is recorded without speaking, but late.
- **Layout after a settings change while Lucento isn't running** (Inferred). A text-size or dark-mode change made while
  Lucento's process is stopped shows on the next redraw: the next start, data change or midnight. The home screen can't
  choose a layout itself. On Android 12+ the launcher switches day/night colours without Lucento.

## Large text (owner rule 2026-11-12: works to 200 %, polished to 130 %)

| ID | Issue | Evidence | Next step |
|---|---|---|---|
| LT-1 | At 200 % text on a 360 dp phone, Home cuts the net-worth label ("NET WALL…") and clips the notification bell's count. Under the owner's large-text rule, cut-off text up to 200 % is a defect. | **Verified**: emulator capture `w360-*-text200-22-ring` (Pro welcome run, Home behind the badge), seen by design critic round 4. | Its own Home check: shorten or wrap the label, size the bell's badge from its text. Not part of release 0.5.5. |

## Pro welcome on real phones (2026-11-12, `fix/pro-tour-real-taps`)

| ID | Issue | Evidence | Next step |
|---|---|---|---|
| PW-1 | On a real phone no button of the Pro welcome answered a tap: Next, Back and End tour on the tour's cards, Show me and Skip the tour on the curtain. Only the system Back key worked, and the curtain still moved on by itself. The overlay's touch blocker wrapped the cards and consumed every pointer change. A finger always drifts a pixel or two between down and up, and Compose cancels a click when something else consumes that movement. `performClick` and still down-up injections never move, so every emulator run had passed | Verified: owner's Galaxy S8 (Android 9, 0.5.4 vc 9), first run and a replay, 2026-11-12. Reproduced on the API 28 emulator with an injected finger (down, two 1–2 px moves, up): the tour stopped at Next, and the curtain's Skip the tour counted 0 presses | **Fixed on `fix/pro-tour-real-taps`**: the blocker sits on the scrim, under the cards, never around them. `ProWelcomeRealTapTest` (the tour over the real app) and `ProTourCurtainFingerTest` (the curtain) press with a finger, pass on the fix and run in CI. **Replaced** (owner, 2026-11-12): the spotlight tour is retired for a deck of cards (`feature/pro-reveal`, MONETIZATION §6.5). The deck's touch blocker lies beside its cards, and `ProWelcomeRealTapTest` and `ProRevealDeckFingerTest` press it with a finger in CI. 0.5.4 (vc 9) keeps the bug until the next release. Any future overlay with buttons: put the blocker beside the content, never around it |

## Play billing licence key (2026-11-11, `fix/play-licence-key-check`)

| ID | Issue | Evidence | Next step |
|---|---|---|---|
| PB-1 | 0.5.2 (vc 7) and earlier Play-signed builds carry a SHA-1 certificate fingerprint as `PLAY_LICENSE_KEY` (GitHub secret `LUCENTO_PLAY_LICENSE_KEY`, set 2026-11-09). Prices and payment work, but every purchase fails `PurchaseSignature`, so the Play reading is discarded: no Pro, no `/api/billing/verify` call, no acknowledgement, and Google refunds the order (minutes for testers, 3 days for real buyers). Owner's trial and yearly test purchases on 2026-11-11 hit this | Verified: `const-string` in the 0.5.2 AAB's dex (dexdump); production has no `purchase_links` and no Play `entitlements` rows | **Fixed in 0.5.3 (vc 8)**: the secret was replaced on 2026-11-11 22:27Z. The build now refuses a key that isn't an RSA public key, and the 0.5.3 AAB carries a 2048-bit RSA key. The owner's Restore purchases on 0.5.3 granted Pro (2026-11-12). **Never promote vc 7 or older to a public track** |
| PB-2 | Production can't verify Play purchases. Vercel env `LUCENTO_PLAY_SERVICE_ACCOUNT_JSON` isn't a service-account key file, so every `/api/billing/verify` logs `LUCENTO_PLAY_SERVICE_ACCOUNT_JSON is not a service account key` (6 calls, 2026-11-12 02:23–02:24Z). The phone still grants Pro and acknowledges the purchase (`EntitlementManager.confirm`), so there's no refund. But production has no `purchase_links` or Play `entitlements` rows, and the server-enforced perks (AI allowance, sync on the plan, Lucento Shared) still see the free plan | Vercel runtime logs; read-only query of production | Owner pastes the whole JSON key file into the variable and redeploys production (PLAY_CONSOLE_SETUP step 6, now worded for this), then taps Restore purchases. Check the logs and `purchase_links` afterwards. If verification then fails with 401/403, the service account lacks the Play Console permissions |
| PB-3 | **Resolved 2026-11-13** (NEXT_TASKS OT-24, verified on production read-only): refund checks are on, and a refunded test purchase was marked `REVOKED`. Was: the server's refund checks were built but switched off (no `LUCENTO_RTDN_PUSH_TOKEN`, Pub/Sub topic or `CRON_SECRET` in Vercel) | Vercel production variables; `/api/billing/rtdn`, `/api/billing/voided` | — |
| PB-4 | A refund in Play Console without **Remove entitlement** leaves the buyer owning the purchase. Google keeps it out of its voided-purchases list ("If a developer refunds a purchase without setting the revoke option, the order will not be returned by the API"), and the Console offers no way to remove it afterwards. Since PB-6, Lucento ends such a Lifetime anyway (Play's server says `CANCELLED`); the purchase left in Play then blocks buying again (PB-8). A subscription refunded this way carries on, and Pro with it | The owner's test Lifetime, refunded 2026-11-12, was still listed by Play on the phone afterwards: verify calls at 08:02–08:03Z, and a purchase check at 2026-11-13 22:41Z | By design (Google). Refund runbook in PLAY_CONSOLE_SETUP "Refunding an order" (tick Remove entitlement); limit who has Manage orders |
| PB-5 | A server-verified **subscription** is honoured until its paid period ends (+3 days) on a phone that stops reaching the server. A refunded annual subscriber who blocks Lucento's server keeps the on-phone Pro features for up to a year (Play's own reading drops the purchase, but the cached server row stays) | Code review 2026-11-12 (`EntitlementMerge`, `Entitlement.covers`) | **Fixed on `fix/refund-guards`** (PR #55): the owner chose the monthly check for subscriptions too (2026-11-12). Unheard of for a month, a subscription is paused until Play or the server answers |
| PB-6 | A refunded Lifetime came back on the phone after **signing out** (owner's test, 2026-11-13). Play's server answers `CANCELLED` for a Play Console refund of a one-time product, which the server stores as `EXPIRED`. PR #55's same-token guard only kept a `REVOKED` purchase off, so Play's stale copy on the phone replaced the `EXPIRED` row whenever the server didn't answer: signed out, offline, or on a Play push. The daily voided check never marked it `REVOKED` (unknown whether it ran on 2026-11-13; Vercel Hobby keeps an hour of logs) | Production, read-only: the Lifetime test purchase (token `a322b4f2…`) is `EXPIRED` with `verified_at` 2026-11-13 04:43Z. `EntitlementManagerTest.a_refunded_lifetime_stays_off_after_signing_out_while_plays_copy_still_lists_it` failed before the fix (`FREE` expected, `LIFETIME_WITH_SERVICES` found) | **Fixed in PR #61** (`c118576`): `EXPIRED` joins `REVOKED` as an ending that Play's copy of the same token can't undo (a re-purchase after expiry is a new token; hold and pause keep the old rule). The second half, a phone signed out **with its data cleared** (or reinstalled, or switched Play profiles) that had no server answer at all, is **fixed by PR #63** (`3d5f075`). That's the purchase check that needs no account (owner decisions 2026-11-13: check the purchase, not the person, so no mandatory sign-in; and a 90-day cap). Both fixes reach phones in 0.5.7 (vc 12). MONETIZATION §5.3 L-6, SERVER_CONTRACT §3b, `PurchaseCheckTest` |
| PB-7 | Limits of the purchase check (L-6), accepted 2026-11-13. (1) A purchase confirmed before its refund, on a phone kept away from Lucento's server (fully offline, or Lucento's internet blocked), keeps the on-phone Pro features until Google Play's copy catches up, or 90 days at most. (2) If Lucento's site or Play's API is down for more than 3 days, a new purchase not yet confirmed pauses until it's back; a purchase restored on a fresh install pauses until one check succeeds. (3) Signed out, each Pro purchase sends its signed Play record to the site every few hours while online (Privacy Policy updated, version 2026-11-13) | Design | Watch `/api/billing/check` errors in Vercel after release; the Play Data safety form needs "Fraud prevention, security and compliance" added for Purchase history (docs/play/PLAY_STORE_SUBMISSION.md §3.2) |
| PB-8 | **Pro Lifetime couldn't be bought again after a refund** (owner's test, 2026-11-13, 0.5.7 vc 12). Buying Lifetime showed Google Play's "Error: You already own this item" while Lucento correctly showed the free plan. In that state Restore purchases says "No purchase found" (read from the code, not reported). The 2026-11-12 refund didn't remove the purchase in Play (PB-4). Play kept it owned while Lucento ended it, and nothing in the app ever released it. The app's own already-owned text ("Tap Restore purchases to bring it back") led nowhere | Verified, production read-only: Lifetime token `a322b4f2…` `EXPIRED` (Play: `CANCELLED`), and a purchase check for it at 22:41Z, which the phone only sends for a purchase Play lists. The monthly test `400c3170…` was `REVOKED` at 22:53Z, as expected (owner's Test 1) | **Fixed on `fix/refunded-lifetime-rebuy`**: Buy Lifetime first consumes a Lifetime that Play still holds and Lucento's server ended (same token, `REVOKED`/`EXPIRED`), after asking the purchase check again, then opens Play's sheet. "Already owned" re-reads Play and the server once per attempt, then explains. Restore says the Lifetime was refunded. MONETIZATION §5.3 L-7; `LifetimeReleaseTest`, `LifetimeRebuyTest`, `ProRebuyFlowTest`. **Not yet seen on a device**: Google documents consuming as what makes an item buyable again, but whether Play consumes a purchase it refunded is only reported by other developers. The owner's internal-track test settles it |
| PB-9 | Signed in, buying a product again whose earlier purchase the server holds as ended: if `/api/billing/verify` fails at that moment while the server is still reachable, the next refresh drops Play's reading of the new purchase (`EntitlementMerge.reconcileServer` drops every Play row whose key the server has, whatever its token). The page shows the free plan until a later refresh verifies it. It heals on its own at the next launch or return to the app, but the buyer sees Free right after paying. Applies to re-subscribing after an expiry too, and to the Lifetime re-purchase PB-8 now allows | Code review 2026-11-13, confirmed by the QA review the same day (high: PB-8 makes it reachable for Lifetime) | **Fixed on `fix/refunded-lifetime-rebuy`**: `EntitlementMerge.reconcileServer` keeps Play's reading of a different purchase (another token) of a product whose server row no longer counts, so the purchase check and the next verification still see it. Rows without a token, the same token, and a server row that still counts stay the server's, as before. `EntitlementMergeTest.a_new_purchase_the_server_hasnt_recorded_survives_its_answer_about_an_earlier_one`, `LifetimeRebuyTest.signed_in_a_new_lifetime_counts_before_the_server_has_recorded_it` |
| PB-10 | Low, accepted for now. Restore purchases' "Google Play reports your Pro Lifetime as refunded or cancelled" reads every ended Lifetime row on the phone. That includes the server rows of an account that was signed in before, because the entitlement cache is device-level (§5.3) and keeps them after sign-out. Also, the purchase check counts Google's `410 gone` as `EXPIRED`, so such a purchase can be released (L-7). Google answers 410 for a purchase it dropped long after it ended | QA review 2026-11-13 (code) | Revisit if a signed-out Restore shows the line to someone it doesn't fit. A check reply with a reason would let 410 be told apart (website change) |
| PB-11 | **A Pro purchase made while signed out goes to the first account that signs in on that phone, for good.** Owner's test (2026-11-14, 0.5.8 internal): Monthly bought with no account, then a second account signed in and got it. The person who paid can't move it back without support. If they later sign in with their own account, the Plan page says the purchase is linked to a different account, but Google Play's reading still shows Pro with cloud sync on the phone, and uploads then pause ("cloud sync isn't part of this account's plan") because the server refuses | Verified, production read-only: `lucento_pro` bought 06:29Z, linked 06:32Z to the second account (`obfuscated_account_id` null), ended 06:36Z by a voided notice (the owner's refund or chargeback) | **Accepted as the rule, with warnings** (owner, 2026-11-14: "Its our rule so they should stick with it… they are not supposed to share"). Branch `fix/signed-out-purchase-warning` warns on the Lucento Plan page before buying signed out, and on the sign-in panel while Google Play holds such a purchase (MONETIZATION §5.4, customer copy D-13). Support moves a purchase by hand (Google Play order number). Asking before linking was designed and set aside as too complex for now |
| PB-12 | Found 2026-11-14. **An account's server plan stayed on the phone after it signed out.** Sign-out keeps the entitlement snapshot whole, and signed out the server is never asked, so a grant (exempt from the monthly check) keeps unlocking Pro on that phone until its end date. A linked subscription does the same until its period ends or the monthly check (`LucentoApplication`'s comment "server rows lose at the next successful fetch" never happens signed out). Switching accounts can also show "your plan has ended" when the new account has no plan, because `PlanNotices` compares plans only | Code review 2026-11-14 | **Fixed on `fix/sign-out-takes-plan`**: `AuthRepository.observeSignedOut` (Supabase `NotAuthenticated` only) → `EntitlementManager.signedOut` removes the account's non-ended server rows, carries the server's last confirmation onto Google Play's reading of the same purchase, and records the plan it leaves before showing it (no "plan ended" notice). It also clears stale rows left on phones by earlier versions at their next start. `SignOutPlanTest`. Lesson from the earlier attempt (QA review 2026-11-14): `auth.currentUserOrNull()` is null whenever the session status isn't `Authenticated`, offline token-refresh failures (`RefreshFailure`) included (supabase-kt 3.1.4 `Auth.currentSessionOrNull`). So "signed out" must come from `NotAuthenticated`, never from a null user id. Otherwise an offline start after the token expired drops a paying account's Pro. Keep the server's ended rows as the refund guard (PB-6), and carry the server's last confirmation onto Google Play's reading of the same purchase |

## Security remediation (2026-11-10, `security/release-remediation`)

| ID | Issue | Evidence | Next step |
|---|---|---|---|
| SR-1 | The four `20261111*` migrations are not on lucento-test or production; until they are, F-01/F-02/F-03/F-07/F-12/F-13 stay open in practice | `docs/security/MIGRATION_MANIFEST_2026-11-10.md` | OWNER_ACTIONS §13–§14 |
| SR-2 | Installed builds older than this branch upload unchunked (a ledger with > 1,000 pending rows of one table gets LU002 until updated) and insert usage counts directly (now refused, silently) | Code | Internal testers only; update the build |
| SR-3 | PostgREST's HTTP status for 42501/LU001 and the app's refusal path aren't seen on a device yet | Unit + SQL only | Debug build against lucento-test after §13 |
| SR-4 | `lintDebug` fails locally on this PC's `local.properties` (`sdk.dir` needs `C\:`); CI unaffected | Lint report | Owner may escape the colon |

## Open — P0

| ID | Issue | Evidence | Next step |
|---|---|---|---|
| CD-1 | Dock tabs expose their name twice to accessibility: the tab's `contentDescription` (kept for the icon-only, large-font case and used by `ScreenshotTourTest` / `ReconciliationTest`) sits on a child node beside the visible label's text node, so TalkBack may read "Home, Home". Pre-existing (seen on `origin/main` `15e7a46`) | Verified (`uiautomator` dump on API 28, both builds); TalkBack speech not checked | Check with TalkBack; if doubled, set the description only when labels are hidden and point the tests at the tab's text or a test tag |
| N-01 | ~~Local debug builds target **production** Supabase~~. **Fixed locally 2026-10-31, uncommitted, awaiting review:** debug reads `LUCENTO_DEBUG_SUPABASE_*` (lucento-test), release keeps `LUCENTO_SUPABASE_*`; the build fails if the debug URL is production | Verified (BuildConfig and APK dex for both variants) | Owner review |
| N-24 | ~~CI release builds carry no Supabase config (sync disabled)~~. **Fixed locally (master run):** the release step reads GitHub secrets; with repo variable `LUCENTO_REQUIRE_RELEASE_CONFIG=true` a release missing the Supabase URL, publishable key or Google web client id fails | Verified (Gradle guard executed locally) | Owner added the repository variables 2026-11-02; confirm with the first Actions run |
| N-02 | ~~`MoneyParser` accepts ambiguous separators: `"12,50"` → $1,250.00; `"12.50"` (comma locale) → €1,250.00~~. **Fixed locally in P0-3 (uncommitted):** one rule set, `Ambiguous` result, composer/AI/receipt aligned; device-verified (en-US, de-DE) | Verified (unit + device) | Owner review |
| P0-3-DATA | ~~Historical review of amounts typed before P0-3~~. **Cancelled by the owner** (QA-Cash is test data; left unmodified) | — | — |
| P0-3-L1 | ~~`ReceiptParser` keeps its own OCR heuristics~~. **Aligned:** a parity test proves every receipt reading is one `MoneyParser` allows (now asserts at least 30 comparisons); the one receipt convention ("Rp 25.000" = 25,000) is documented | Verified (unit) | — |
| P0-3-L2 | The wallet sheet's header preview shows $0.00 while the amount is ambiguous or invalid (pre-existing); the field's message explains | Verified (device) | P3 polish |
| P0-3-L3 | Lakh/crore or "bn" scales aren't read by the composer (it asks instead) | Code-only | Product decision |
| N-03 | ~~Sign-out runs in a cancellable `viewModelScope`~~. **Fixed locally:** NonCancellable wipe; the session is recorded and cleared on the confirm tap | Verified (unit + device kill test) | Owner review |
| R10-01 | ~~Server session not revoked after interrupted sign-out; no retry~~. **Fixed locally:** `PendingRevoke` record (by JWT `session_id`) + `RevokeWorker` (network constraint, backoff), now also queued at tap time | Verified (device: offline revoke 204, kill mid sign-out 204) | Owner review |
| N-04 | ~~The revoke uses a possibly expired access token~~. **Fixed locally:** raw-HTTP refresh first when expired; GoTrue "gone" codes end the record | Verified (unit) | Owner review |
| — | ~~Auto-refresh can re-persist a session; the launch resume path doesn't clear it~~. **Fixed locally:** auto-refresh is stopped first; launch `dropIfEnded` removes a stored session that was recorded for revoking | Verified (unit) | Owner review |
| — | ~~Offline sign-out never revokes~~. **Fixed locally** (WorkManager retry) | Verified (device) | Owner review |
| P0-2.1-A | ~~Account detection ignored transactions, schedules and budgets; the restore read active wallets only~~. **Fixed locally in P0-2.1:** detection covers wallets (archived included), active expense categories, transactions, schedules and budgets; the restore applies the same rule | Verified (unit tests + device O-02/O-03/O-09) | Owner review |
| F-2 | ~~On a never-synced phone, the sign-out prompt says it removes "the account's wallets…", but they are the phone's own never-uploaded records; "Sign out anyway" deletes them (the unsynced count is shown)~~. Worse on a free plan: "Sync first" only closed the dialog ("Cloud sync is part of Lucento Pro"), leaving "Sign out anyway" as the only way out. **Fixed on `feature/sign-out`** (owner decision 2026-11-12): such records are "only on this phone"; the dialog offers Keep them here (no wipe) or Remove and sign out. A plan that can't upload offers Save a backup instead of Sync first | Unit-tested (`SignOutTest`, `AccountBoundaryTest`); device pass in CURRENT_STATUS | Owner review |
| F-3 | The guided-setup welcome says the data stays only on this phone while sync is on | Verified (device, shot A-25) | P3 copy |
| C-1 / P1-8 | ~~The combine fold keeps an arbitrary budget amount~~. **Fixed locally (owner: keep the latest edit):** a set amount beats 0, the latest `updated_at` wins, a tie goes to the smaller sync id; order-independent, also for 3+ copies (QA note 1) | Verified (unit) | Owner review |
| P0-2-RISK-1 | **Accepted validation limitations** for the P0-2 closure (`P0_2_FINAL_ACCEPTANCE_REPORT.md` §7, §8, §4):<br>• physical-device background (saved-state) restore: **DEFERRED** (emulators restart the system process; no physical device);<br>• Settings account-check failure: **NOT VERIFIED** on device, automated coverage accepted;<br>• empty account after a switch: automated only (a third QA account isn't authorized);<br>• a second phone's typed, unused category: automated only.<br>Passed on device: E-2, O-10, F-7 returning account, process death during a restore (emulator), upgrade install. | Accepted limitation | Run the saved-state restore on the first physical device |
| QA-N1 | ~~A failed wipe marker crashed the sign-out~~. **Fixed:** the session is cleared only after the marker is written; otherwise a message | Code-only (QA re-review PASS) | — |
| QA-N2 | Pre-existing: if the synchronous launch resume of an interrupted wipe throws, its fallback (LucentoApplication ~84) can race an onboarding saved-state restore. The result is a confusing return to onboarding; no data loss | Code-only (QA review) | Low |
| QA-N3 | A cancelled or failed onboarding restore leaves the sync switch on until `finish()` normalises it. Harmless: background sync waits for onboarding | Code-only (QA review) | Low |
| QA-N4 | No ViewModel-level tests for `OnboardingViewModel` and `SettingsViewModel`; their glue is code-reviewed only | Code-only (QA review) | P1/P2 test debt |
| F-7 | ~~After a sign-out wipe, onboarding stays complete, so a newly signed-in empty account starts with 0 spending categories~~. **Fixed locally (uncommitted):** the wipe resets the account's setup, so the next account goes through onboarding (restore, setup or Try again) | Verified (unit + device returning-account path); empty account unit-only | Owner review |
| F-8 | Auth email links redirected to `localhost:3000`. **Owner configured** Site URL/redirect `https://www.lucentoapp.com/auth/confirmed` on both projects (2026-11-01). **Not independently verified** | Owner statement | One QA confirmation email per project before release |
| AUTH-B | ~~QA account B had 5 live sessions~~. **Done with owner approval:** all signed out (no account or data deleted) | Verified (SQL) | — |
| F7-L1 | Earlier generations' Activity-scoped ViewModels (onboarding, app, editor) stay in memory until the Activity ends | Code-only | Low; idle, no writes after a finished run |
| F7-L2 | The anonymous usage-count install id (opt-in) is device-level, so two accounts on one phone share it | Code-only | Low; documented |
| ENV-1 | Emulator 37.2.12 with fresh API 36.1 images aborts on GPU readback (`hasReadColorBufferDma`): compositor, `screencap`, task snapshots. Not Lucento. Workaround: `-gpu host`, 3-button navigation, host screenshots | Verified | Tooling |
| O-03 | ~~Normal onboarding path doesn't detect an existing cloud account~~. **Fixed locally in P0-2 (2026-11-01, uncommitted):** account check on sign-in, at start-up and as a gate in `finish()`; returning accounts are restored | Verified (unit tests); device run pending | Owner review |
| P0-2-A | ~~Launch/background sync could run mid-onboarding, letting onboarding's category choices tombstone the account's categories~~. **Fixed locally in P0-2:** `backgroundSyncAllowed` gate, plus `applySelection(keepAccountCategories)` | Verified (unit tests) | Owner review |

## Open — P1

| ID | Issue | Evidence | Next step |
|---|---|---|---|
| G-01 / P1-1 | Google one-tap shows `NoCredentialException` [28433] on the emulators. **Corrected diagnosis (2026-11-02):** neither QA emulator has a Google account (`dumpsys account`: 0), which alone produces 28433; the earlier "SHA-1 not registered" conclusion was not proven. The owner confirms the debug Android OAuth client (com.lucento.app.debug, SHA-1 49:AF:…:8C:75) is registered. Code reviewed: `setFilterByAuthorizedAccounts(false)`, Web client id as server client id, hashed nonce — correct | Verified (device accounts, code) | Test one-tap on a device that has a Google account (owner's Samsung); NOT TESTED on emulators |
| N-16 / O-11 | ~~First sign-in deletes unused, uniquely named local categories~~. **Fixed locally in P0-2:** user-typed names are never dropped | Verified (unit tests) | Owner review |
| O-05 | ~~Retry after a failed first sync skips the first-sign-in branch~~. **Fixed locally in P0-2:** separate `initialPullDoneFor` marker (claim unchanged, legacy rule for existing installs) | Verified (unit tests) | Owner review |
| — | ~~`remoteHasData` probes three tables and counts soft-deleted rows~~. **Fixed locally in P0-2:** live rows only, all tables | Verified (unit tests) | Owner review |
| P0-2-B | New in P0-2: "Use Lucento without this account" removes a partially downloaded copy during onboarding (confirmed by the user; uses the existing sign-out wipe) | Code-only | Owner decision |
| P0-2-C | Goal-only cloud accounts count as empty for onboarding (the restore's own rule); goals arrive with the first sync | Code-only (by design) | — |
| N-05 | ~~Pull not transactional~~. **Fixed locally (P1-5):** per-row Room transaction; queued deletes re-check `updated_at` | Verified (unit) | Owner review |
| N-07 | Production migration versions differ from repo filenames for the last three migrations | Verified | P1-6 |
| N-25 | ~~At 2.0x font / 360dp: dock labels overlap, amounts truncate~~. **Fixed locally (P1-7):** icon-only dock when labels don't fit; amounts shrink (never wrap or clip); Home stacks figures and uses font-scaled breakpoints | Verified (emulator 2.0x, 360dp at 1.0x/1.3x; `artifacts/p1-7-accessibility/`) | TalkBack pass still open |
| — | Two-device sync never validated on device | Unverified | P1-3 |
| — | Release build never run against production | Unverified | P1-6 |
| — | TalkBack, voice, receipt OCR, debt flows untested | Unverified | P1-7 / device pass |
| — | Cross-user RLS probe not performed (repo policies look correct; RLS enabled on all 9 production tables) | Verified (flags) / Unverified (probe) | P2-11 |
| O-08 | Onboarding state uses `SavedStateHandle` and is lost on force-stop. **Mitigated in P0-2:** the start-up check and the finish gate recompute the route; `finish()` never sets up as new on top of a partial restore | Code-only | Device run pending |
| N-18 | ~~CI ignores screenshot-tour failures~~. Already fixed on `main` (`exit 1`) | Verified (workflow) | — |
| — | Process: intermediate `main` merge CI runs were cancelled on 2026-10-29; PR #10 still open | Verified (`gh`) | P1-6 |

## Residual risks from the QA review of the master run (PASS WITH NOTES)

| ID | Issue | Evidence | Next step |
|---|---|---|---|
| QA-R5 | `AMOUNT_UNVERIFIED` (a remote amount not found in the text) is a warning, not blocking | Code-only | Product decision |
| QA-R6 | The 8 s inline revoke cap can't interrupt a blocking `HttpURLConnection` (its timeouts bound it at about 30 s; the worker retries) | Code-only | Low |
| QA-R7 | If writing the revoke record itself fails (disk full), the session is still cleared locally but not revoked on the server | Code-only | Low |
| QA-R8 | Rotated tokens from a refresh that succeeded before a failed logout aren't saved; the retry relies on GoTrue's refresh-token reuse handling | Code-only | Low |
| QA-R13 | `RevokeScheduler` uses KEEP, so a new record can wait behind an existing backoff; the inline drain usually covers it | Code-only | Low |
| QA-R14 | Dismissing a switch prompt runs in a cancellable coroutine (pre-existing) | Code-only | Low |
| P1-7-L1 | Transactions type tabs are tight at 360dp/1.3x (still readable) | Verified (screen) | P3 polish |

## Found and fixed in the stabilization cycle (2026-11-02, two-emulator QA)

| ID | Issue | Evidence |
|---|---|---|
| SQ-C2 | ~~An offline delete uploaded later beat a newer edit from another device (violated D3)~~: tombstones were pushed with the upload time. **Fixed:** they carry the time of the delete | Verified (device retest, unit, mutation-checked) |
| SQ-C3 | ~~Two phones budgeting the same category kept two budget rows; each phone could show a different budget~~. **Fixed:** sync folds them (latest edit, same row everywhere) | Verified (device retest + server, unit) |
| SQ-NAV | ~~Back from a Settings page skipped the hub~~ (launchSingleTop replaced it). **Fixed** | Verified (device) |
| SQ-COPY | ~~Delete dialog said "from this device" with sync on; stale Google error stayed after switching to email; guide said "only on this phone" with sync on~~. **Fixed** | Code-only (build) |

## QA review of the stabilization cycle (read-only agent, 2026-11-02) — outcome

Fixed (high/medium): H1 pgTAP "move a row" tests now expect the sync trigger's P0001 ('user_id cannot change');
M1 the sheet's Try again uses `SyncScheduler.retryNow` (REPLACE when nothing runs) so WorkManager backoff can't swallow
it; M2 account-mismatch has its own copy and goes to Account & sync, and "keeps retrying" is gone; M3 Settings pages
reuse the hub's ViewModel (one account check, one prompt); M4 Home's module offers can be hidden ("Hide these");
M5 the budget-fold notice counts only an unsynced amount that Budget was showing (never a 0 row, never an archived
category); M6 the fold keeps the winning edit's own time; M7 a never-synced row being adopted is not "replaced".
Fixed (low): L1 no "Set up cloud sync" in builds without sync; L2 privacy summary counts Smarter reading only where it
is offered; L3 dismissing the notice subtracts only what was shown; L4 stray comments; L9 "Spendable now" only when it
differs from net worth. Tests: SyncEngineTest (fold notice rule, fold time, M7), SyncTransparencyTest (mismatch,
unconfigured), HomeOnTrackTest (L9).

## Open after the stabilization cycle

| ID | Issue | Evidence | Next step |
|---|---|---|---|
| SQ-F4 | A local row the server rules refuse (e.g. a corrupt amount) stays queued and the sync sheet says "1 change waiting … upload by themselves shortly", though it never will until fixed. Valid rows are not blocked | Verified (device F-4) | Name the held-back rows in the sheet (P2-2 follow-up) |
| SQ-F3 | Expired/revoked session on a device not exercised on device | NOT TESTED | Revoke one device's session on test and wait out the token (about 1 h) |
| SQ-TB | Full spoken TalkBack focus order not walked (adb can't drive TalkBack reliably on the emulator); label/target audit of 10 screens clean | Emulator only | Walk with TalkBack by hand on a device |
| SQ-RLS | pgTAP suite `supabase/tests/rls_test.sql` written but not executed (no Docker here); a write-path probe on test was declined by the session's permission system. Read-only cross-user REST probe PASS | Partly verified | Run `supabase test db` locally or in CI |
| SQ-IDX | Test-project advisor lists 10 unused indexes; FK indexes should stay; the old `*_user_updated` cursor indexes look superseded by the `server_updated_at` cursor | Advisor (test) | Decide on production with real statistics |
| QA-L6 | The server clamps a fast clock's `updated_at` but not `deleted_at`, and the client compares remote deletes on `deleted_at`, so a delete from a phone whose clock runs fast can beat newer edits on devices that pull before they push | Code-only (QA) | Compare on `updated_at`, or clamp `deleted_at` in a new migration (test first) |
| QA-L7 | The same deleted row can arrive by id (rejected) and in a page, queueing two deletes; the second adds a spurious conflict count (the P2-6 count is correct) | Code-only (QA) | De-duplicate queued deletes by table + id |
| QA-L8 | CSV export reads the shared transactions flow, which can replay the value from just before a save lands | Code-only (QA) | Read the DAO directly for one-shot exports |
| QA-L10 | An overpaid liability is announced as "minus liabilities −X" | Code-only (QA) | Word negative liabilities as credit |
| QA-T | No instrumented Room test for the three new DAO queries; ScreenshotTourTest doesn't visit the Settings hub, sync sheet or module offers | Code-only (QA) | Add tests |
| RD-C1 | **Rollout order (budget lifecycle, DB v10).** v10 always sends `budgets.month`/`effective_from`; a project without migration `20261102120000_budget_lifecycle_and_institutions.sql` rejects budget uploads (rows stay pending, nothing lost). Applied by the owner on `lucento-test` 2026-11-02 (columns + 4 CHECKs verified read-only) and **on production 2026-11-03** with `production-migration-2026-11-03.sql` (together with 20261101120000/180000) | Test verified; production owner-reported | Closed. Confirm the migration history was recorded (`supabase migration repair`) |
| RD-C2 | **High for mixed-version accounts.** A pre-v10 client on the same account treats all of a category's budget rows as one budget: it shows the oldest row (maybe a month-only or onward amount), its edit changes that row's amount, and its duplicate-category fold can merge rows of different scopes. Upserts from it never clear the new columns | Design; confirmed by code review (QA 2026-11-03) | Owner decision 2026-11-03: document only — every phone on an account must run v10 before using month-only/onward amounts (release notes, docs/SYNC.md, PRODUCTION_MIGRATION.md) |
| RD-C3 | ~~Two-device budget lifecycle~~ **PASS** on two emulators against `lucento-test` (month-only change, onward change with confirmation, earlier months unchanged on both phones and the server) | `artifacts/budget-lifecycle/two-device-log.txt` | Closed |
| RD-A1 | 16 institution slots fall back (14 SVGs use mask/filter/pattern/text/symbol/switch; 1 invalid colour; 1 path over AAPT's 32 KB string limit) — card shows the monogram, list the app icon or monogram | `docs/design/INSTITUTION_ASSETS.md` | Ask the asset researcher for flattened SVGs, then rerun the pipeline |
| RD-A2 | Wallet rows truncate long names and subtitles at 200% font (pre-existing row layout; institution names make subtitles longer) | Emulator (`partA-8`) | Let the subtitle wrap to two lines in `WalletRow` |
| RD-A3 | Dark theme not checked on device for the avatar hairline; TalkBack reading of the merged card label not listened to (text verified in the UI tree) | Emulator only | Check in the next device pass |
| RD-A4 | `CardNetworkIndicator` not built: wallets store no card network, and the design rules forbid network marks on the card face | Design decision | Only if a network field is wanted (new column + migration) |
| RD-A5 | APK grows by about 1.47 MB compressed (logos 0.68, app icons 0.68, vector icons 0.10, registry 0.02) | Measured with aapt2 on the release APK | Acceptable; 96px icons would save about 0.25 MB if needed |
| RD-B1 | ~~"Restore a backup file" during onboarding not run end to end on a device~~ **PASS**: tested by the owner 2026-11-03 | Owner device test | Closed |
| RD-B2 | A backup taken mid-guide restores its guide step, so that user resumes the guided setup (their own saved state) rather than landing on Home | Design | Acceptable; revisit if confusing |
| RD-DE1 | ~~Spotlight, Getting started and "You’re ready" not seen on a device for a new user~~ **PASS** in the 2026-11-03 fresh-install pass (ring, spotlight, Getting started 2 of 3, You’re ready with 3 milestones, First Step after the first save) | `artifacts/fresh-install-2026-11-03/` | Closed |
| RD-DE2 | The Home budget card no longer has the mascot or its speech; the mascot remains on onboarding, empty states and the guide | Design decision (remove narrative) | — |
| RD-DE3 | Emulator system_server restarted several times during this pass (host memory, ENV-1); one Lucento DeadSystemException, caused by the system dying, no app crash | Crash buffer | Tooling |
| RD-E2-1 | Month-end balances leave out wallets created after that month and archived wallets; months before any wallet existed are not plotted (the history shows only when ≥ 2 months exist) | Design (`BalanceHistory`) | — |
| RD-E2-2 | Figma MCP rate limit (Starter plan): only the header and the balance card came with full design context; the budget card, shortcuts and lists were matched from frame metadata and the reference image | Tool limit | Re-check against Figma when more MCP calls are available |
| RD-E2-3 | ~~Balance card without chip~~ The owner asked for a more realistic card: the dashboard card now has a gold chip and a contactless glyph (decorative, hidden from TalkBack), as do wallet cards (decision D3) | Design decision | — |
| RD-E2-4 | Every APK install on emulator-5556 now triggers a system_server restart (host memory pressure, ENV-1); device screenshots for this pass were taken between restarts | Environment | Free host memory or use a real device |
| RD-QA-1 | ~~Category fold compared budget amounts across scopes (every-month amount could overwrite a November amount)~~ **Fixed**: fold key includes the scope | Unit (`SyncEngineTest` scope fold) | Closed |
| RD-QA-2 | ~~A pulled `institution_id` outside the client pattern hid the whole wallet~~ **Fixed**: read as none, wallet kept. Server CHECK stays length-only (1–128) | Unit (`SyncEngineTest`, `PulledRowRulesTest`) | Closed |
| RD-QA-3 | ~~Backup format still version 1 with new keys~~ **Fixed**: version 2 with a 1→2 step; older apps now say "from a newer Lucento" | Unit (`BackupTest`) | Closed |
| RD-QA-4 | ~~TalkBack read an unsigned amount on institution cards~~; ~~a month removed on its own said "has its own amount"~~ and "Remove from <month> on" was unreachable there; ~~guide edit could be hidden by a month-only amount~~; `setMonthAmount` outside the transaction runner; pulled rows didn't check single scope; sheet amount lost on rotation; "Getting Consistent" copy said spending — **all fixed** | Unit (`BudgetChangeTest`, `PulledRowRulesTest`) + code | Closed |
| RD-QA-5 | ~~"Vs last month" % counted a new wallet's opening balance as growth~~ **Fixed**: no % when a wallet in that currency was added in between | Unit (`BalanceHistoryTest`) | Closed |
| RD-QA-6 | Milestones baseline: if Home records the silent baseline before a sync download or restore lands, later milestones may celebrate data that arrived from the account. New users see their setup milestones on "You’re ready" (verified), not as toasts. **Mitigated 2026-11-08**: everything that lands together is presented in one award ceremony ("Also earned"), never as a queue of modals | Code-only (QA risk) | Baseline again after the first pull completes |
| RD-QA-7 | About 305 bank logos and 304 official app icons are bundled for display | `docs/design/INSTITUTION_ASSETS.md` | Trademark/licensing review skipped by owner decision 2026-11-03 |
| RD-QA-8 | Two phones stopping the same category from the same month: "a set amount beats 0" lets an older amount win over a newer stop | Code-only (QA risk) | Revisit the fold rule for recurring 0 rows |
| RD-QA-9 | ~~The guide's wallet list showed a card's amount owed unsigned ("Visa Card $300.00")~~ **Fixed**: signed (−$300.00) | Fresh-install pass; code | Closed (device recheck in the next pass) |
| SQ-ENV | Emulator ANRs ("failed to complete startup", launcher and permission controller) right after guest restarts on API 36.1 images; Lucento itself recovered every time | Verified (load average ~25 after boot) | Tooling (ENV-1) |

## Core screens refinement (2026-11-03, `feature/core-screens-refinement`)

| ID | Issue | Evidence | Next step |
|---|---|---|---|
| CS-1 | ~~`ScreenshotTourTest` had been failing since the Part B onboarding (waited for "Get started"; also stale "days left", "gently concerned", "Insights" / "Debts and loans" descriptions)~~ **Repaired** with this work | Passes end to end on the API 28 emulator (`artifacts/core-screens/tour-411dp/`) | Confirm in CI on the next push (API 30 emulator) |
| CS-2 | emulator-5556 (`Lucento_P0_QA_ReturningUser`, API 36.1) crash-looped `system_server` every 4–5 min (task-snapshot GPU readback abort, host 1.7 GB free): ENV-1 / RD-E2-4. It was **stopped** to free memory; its data is on disk and it was not restarted. Validation used a new AVD `Lucento_CoreScreens_API28` (API 28, local data only, never signed in) | Verified (logcat crash buffer) | Restart it when needed with `-gpu host`; free host memory first |
| CS-3 | Pre-existing: screen titles truncate at font 2.0 / 320dp ("Dashb…", "Transact…") in `HomeHeader` / `LucentoTopBar`; the debug TEST badge overlaps the navigation buttons at font 2.0 | Emulator (`w320-f20-*`) | P3: let titles shrink or wrap at very large text |
| CS-4 | Pre-existing nit: a sticky day header on Transactions lets the day card's side borders show beside it while scrolling | Emulator | P3 |
| CS-5 | Not validated on device: ≥ 600dp windows (`screenGutter()` 560dp column, three-column card grid), live TalkBack traversal of the new tiles/charts (descriptions verified in the UI tree only), a physical phone | — | Next device pass |
| CS-7 | **API 36 emulators unusable here** (owner's primary test target). A fresh `Lucento_Stepper_API36` (android-36.1 google_apis_playstore r4, emulator 37.2.12) aborts SurfaceFlinger's RegionSampling thread every 20–60 s (`Assertion failed: !rcEnc->featureInfo()->hasReadColorBufferDma`), also with `-gpu swiftshader_indirect` and `-feature -GLDMA,-GLDMA2`; installs and in-guest `screencap` trigger it too. Same root cause as ENV-1 / CS-2, not host memory (6 GB free) | Verified (crash buffer) | Owner: update the Android Emulator and/or the API 36 system image (or provide a working API 36 device); until then device checks run on API 28 |
| CS-9 | A card's **amount due follows recorded transactions only**. For a card added mid-cycle, what was owed when it was added counts as already on the last statement (charges after the statement belong to the next one only if recorded). No minimum payment is modelled | Design (docs/CALCULATIONS.md "Credit cards (v11)") | Adjust balance, or record the purchases since the statement; minimum due is a possible later field |
| CS-10 | A loan's **"installments paid" counts recorded repayments** (transfers into the loan), capped at the term. Two partial payments in a month count as two; a loan added part-way through its term counts only payments recorded since (its term is the months left when added) | Design (docs/CALCULATIONS.md "Instalment loan progress") | Owner review; a "payments already made" field is a possible later addition |
| CS-11 | **Profile photo from Google not tried end to end here**: needs a Google sign-in, which this machine's debug build can't do until its SHA-1 is registered (P1-1 / B4). The URL lookup, host check, size suffix and wipe are unit-tested; the download and decode are not | Not run | Owner: sign in with Google on a phone, profile menu → Use my Google photo (and setup's offer) |
| CS-12 | **Schedules saved before round 3 may have no category.** They keep working and count in Bills due; editing one now asks for a category. Nothing migrates them | Design (`RecurringRepository.SaveResult.CategoryRequired`) | Owner review; a one-time "give these a category" prompt is possible |
| CS-13 | **Safe to spend never shows below 0** (owner): when bills or overspending exceed what's left it reads 0 in red with a caption; the size of the gap is visible only from Overspent and Bills due above it | Design (docs/CALCULATIONS.md) | Owner review |
| CS-14 | **Scheduled ranges know only each card's current statement**: later card payments appear once their statements close. A custom range is capped at 366 days (round 4 removed the projection) | Design (`ScheduleOutlook`) | — |
| CS-15 | **Ask Lucento's AI answers are untested end to end**: debug builds have no AI proxy and `/api/ask` isn't deployed (OT-4). The client, the answer check and the fallbacks are unit-tested; the live Gemini path is not | Not run | OT-4 / OT-5 |
| CS-16 | **Composer on short screens with the keyboard up**: the newest message shows, but its rows sit below the keyboard until it closes or the list is scrolled (the save bar folds to one line while typing to leave room) | Layout limit (411×731dp) | Owner review |
| CS-17 | **Insights hero pill "Net · last 6 months" truncates at 360dp @ 1.3** (predates round 4) | Minor layout | Optional |
| CS-19 | **Website env names**: Vercel production variables are `LUCENTO_SUPABASE_URL`, `LUCENTO_SUPABASE_PUBLISHABLE_KEY`, `LUCENTO_SITE_URL`; the code read the unprefixed names, so the next production deploy would have answered 503 on `/api/interpret` and `/api/ask` | **Fixed and deployed** (`9471726`, accepts both names; production `e90326c`, 2026-11-04) | — |
| CS-20 | **No release signing yet**: no keystore secrets in GitHub, so CI's release APK is unsigned; OT-5 uses a locally built release signed with the debug key (test only) | Owner decision: create an upload key and add `LUCENTO_KEYSTORE_*` secrets before any store release | Owner |
| CS-21 | **Gemini model retired**: production logged `Gemini answered HTTP 404 for model gemini-2.5-flash` on `/api/ask` (2026-11-04, first OT-5 try); `/api/interpret` pinned the same default, so Smarter reading has been falling back to on-phone reading too | PR #7 deployed (`fc5d5fe`): the model is now chosen from the key's list (gemini-3.8-flash) — but Google then answered **503** (no capacity) on both owner tries. PR #8 (fallback to the next Flash model on 503 / 429 / 5xx) merged and deployed (`50c8379`); endpoints answer 401 without sign-in as expected. A real answer is unverified until the owner retries on the phone | OT-5 |
| CS-28 | **AI market rates come from the model's knowledge (round 10)**: projections with MP2, deposit or fund rates use the latest rate Gemini knows or a range, named in the answer; they can be out of date. Live rates would need Google Search grounding (cost, consent) | Known limitation — owner decision |
| CS-27 | **`ScreenshotTourTest` is sensitive to the emulator, not the app**: the composer step timed out once in CI (PR #16, passed on re-run), and locally the emulator's own "System UI isn't responding" dialog blocked input once (round 10, passed twice after). Running two instrumented classes in one Gradle call also shares app data between them | Watch; re-run once before treating it as a regression |
| CS-26 | **Receivables need the server migration and a current app (round 10)**: `20261105090000_receivable_wallets.sql` must be applied before a receivable syncs (otherwise its upload stays pending). Older app versions skip a pulled receivable and can't read its collections; a backup with a receivable can't be restored by an older version | Migration applied to production (owner, 2026-11-04) and `lucento-test` (owner, 2026-11-05). Older versions: known limitation |
| CS-25 | **Ask Lucento AI answers failed until Smarter reading was turned on (owner, round 9)**: no code ties them together. Found instead: the app sent the stored token without refreshing it (a stale token is refused as signed out), and Gemini's newest Flash models answered 429/503 on 7 of 10 calls in the hour checked, which the proxy retried in the same order every time. Both fixed in round 9 (token refresh + one retry after 401; busy models tried last, per-call timeout). The original failure wasn't observed directly (Vercel keeps one hour of logs) | Fixed, pending the owner's re-test |
| CS-24 | ~~**Adviser prompt not deployed (round 8)**~~ **Resolved 2026-11-04**: PR #9 merged (`901acf8`) and deployed. Was: the app sends `version: 2` and `[[= … ]]`-ready figures, but production's `/api/ask` still has the summaries prompt until `lucento-website` PR #9 (`feature/ask-advisor`) is merged and deployed. Meanwhile AI answers can quote transactions but won't calculate or advise in the new style | Resolved |
| CS-23 | **Statement scans are rule-based**: tested on made-up images and typical layouts (printed statement with balances, card statement, e-wallet history). Unusual layouts (descriptions split across columns, amounts on their own line, several accounts on one page) may read imperfectly; every row is still reviewed before saving, and unclear directions and dates are marked | Known limitation |
| CS-22 | **Owner's sync stalled (2026-11-04)** — on a **debug** install, which syncs with the test project (`lucento-test`); release builds use production, whose logs aren't reachable from here. Test-project logs: last upload 2026-11-03 21:17 UTC, pulls at 04:20 and 05:13 UTC on 11-04, then no request at all, although the 30-minute worker and upload-after-write should have run. No failed request reached the server, so the cause is on the phone (WorkManager deferral, a hung wait, or the app not running) | Round 6: syncs run in-app while open; every wait is bounded (auth 20 s, lock 30 s, cycle 10 min); the chip shows freshness and what's waiting. Root cause unconfirmed | Owner retest |
| CS-18 | **Ask Lucento keeps no history**: the conversation is in memory only and ends with the page; reports are rebuilt each time. By design (privacy), may be revisited | Design (docs/ASK.md) | — |
| CS-8 | (Round 3: Safe to spend is now always the formula's last line, so the left half usually matches "To watch".) Home budget card is taller than before (ring as wide as the left half plus the formula). Since review round 2, "To watch" holds up to 5 rows plus "See all", so with five categories the panel is the taller half and leaves space under the formula, more so when Safe to spend is hidden; with fewer rows they spread with generous gaps. Both follow the owner's requests | Emulator (`r2-home-card-*.png`, `r3-home-budget-dark.png`) | Owner review; options: cap the ring (e.g. 140dp), put a row's name and percentage on one line, or show 4 rows |
| CS-6 | The trend line was checked on device only with a flat series (emulator clock moved forward two months on the test AVD); non-flat scaling is covered by `TrendHeightsTest` | Emulator + unit | Look at a real account with history |

## Lucento Shared (2026-11-05, `feature/lucento-shared`, uncommitted)

| ID | Issue | Evidence | Next step |
|---|---|---|---|
| LS-K1 | ~~The two Lucento Shared migrations are not applied to `lucento-test`~~ **Resolved 2026-11-05**: the owner applied both (SQL editor). Production doesn't have them (OT-9); a v12 release build there syncs like v11 and says "Lucento Shared isn't available on the server yet" | Verified live: catalog check, SECURITY_MODEL.md §8 | NEXT_TASKS OT-8, then OT-9 |
| LS-K2 | ~~`20261105090000_receivable_wallets.sql` is on production only~~ **Resolved 2026-11-05**: the owner applied it to `lucento-test` | Verified live: `wallets_type_known` accepts `RECEIVABLE` | — |
| LS-K3 | Collaboration, conflicts, revocation and the Partner push were tested against `FakeSyncServer` (JVM) and the database rules on PGlite. Neither was tested against a live Supabase project, PostgREST's upsert path, or two real phones | Inferred | OT-8 |
| LS-K4 | Backups don't carry wallet labels or attribution. A restored file shows every wallet as Shared until sync brings the server's labels back | Code-only | NEXT_TASKS LS-4 |
| LS-K5 | A removed Partner's phone keeps its copy of the shared ledger until it next connects (then it is removed); exported backups can't be revoked. By design, disclosed in the Owner's Remove confirmation; no remote wipe is promised | Code-only | — |
| LS-K6 | A Partner account signing in through Settings on a phone already set up gets its own (parked) ledger first. Home and Settings › Lucento Shared then offer "Switch this phone". Onboarding switches automatically | Unit (`SharedSpaceRepositoryTest`) | — |
| LS-K7 | If a name was never learned (offline from the first moment), screens say "the Owner" / "someone else" instead of a name | Unit | — |
| LS-K8 | Not run: `MigrationTest.migrate11To12…` (emulator), `ScreenshotTourTest`, TalkBack, font scaling and both themes on the new screens | — | NEXT_TASKS LS-2 |
| LS-K9 | Performance advisor on `lucento-test`: `multiple_permissive_policies` (WARN) for the nine table/action pairs that gained a Partner policy. Accepted: the Partner policies sit beside the untouched owner policies, so the change stays additive and the owner's path is unchanged. Cost per statement: one indexed membership lookup (initplan), then one array comparison per row | Advisor, 2026-11-05 | Merge each owner/Partner pair into one policy only if query plans at real volume show a cost |
| LS-K10 | ~~Owner's first two-device run (2026-11-05): the invited account created a Shared Space of its own instead of joining, and couldn't continue~~ **Fixed 2026-11-05 (uncommitted).** Three app defects. Home's card opened Settings › Lucento Shared, not the invitation. That page put a name field and a primary "Create a Shared Space" right under the invitation. An Owner's page never showed received invitations, so once a space was created the invitation vanished (the server would still have accepted: it closes an empty space on joining). Now Home's card opens the review directly, and a waiting invitation leads the page in an eye-catching card, with starting your own space as a secondary link. An Owner of an empty space sees the invitation and can join, and the review says the empty space closes | Server request log: no `accept_space_invite`, one `create_shared_space` from the invited account at 21:58 UTC. `InvitationEntryTest` (6) | Re-run OT-8 with the rebuilt APK |
| LS-K12 | ~~Lucento Shared's local cache (role, space, people's names, dismissed invitations, notice) wasn't tied to an account and survived sign-out / account switch, so the next account could see the previous one's Shared Space state for up to 5 minutes (until the next refresh)~~ **Fixed 2026-11-05 (uncommitted)**: the account wipe (`LocalLedgerReset.wipe`, used by sign-out and by switching accounts) now clears it (`SharedSpaceStore.clearAll`); switching ledgers for the same person keeps it | Code review while adding the test-build account switch; `SharedSpaceLedgerSwitchTest` (+3) | — |
| LS-K11 | The wallets reconcile note said "Open the wallet › Edit › Adjust balance"; Adjust balance moved to the wallet page in review round 2. Now "Open the wallet › Adjust balance" | Owner, 2026-11-05 | Fixed (uncommitted, on `feature/lucento-shared`) |
| LS-K13 | **Fixed 2026-11-06.** An invitation for an account that already had its own ledger showed only in Settings › Lucento Shared, not on Home: the app asked the server where the account stands only once per launch (`AppViewModel` init, at most every 5 minutes), so an account switch on the same phone, or an invitation sent while the app was open, waited for a restart. Now it also asks when the phone's account changes or finishes onboarding, and each time the app comes back to the foreground (at most once a minute) | Fixed | `SharedSpaceRepositoryTest` "after an account change…"; not re-run on two accounts |

## Multicurrency (2026-11-06, `feature/multicurrency`, uncommitted)

| ID | Issue | Evidence | Next step |
|---|---|---|---|
| MC-K1 | The migration isn't on `lucento-test` or production. A ledger with a wallet in another currency can't sync its FX values until it is (uploads stay pending; nothing is lost); one-currency ledgers sync as before | `MulticurrencySyncTest` (a one-currency ledger sends no FX keys; a project without `ledger_settings` still syncs) | NEXT_TASKS OT-10 |
| MC-K2 | Month-end revaluation isn't built: `fx_revalue` is stored, synced and backed up, but no screen sets or uses it. Carrying values move only with movements | By design for stage 1 | NEXT_TASKS MC-2 |
| MC-K3 | Movements the composer can't value at a market rate — scheduled payments, debt payments, balance adjustments, and any row while offline with "Average rate" chosen — follow the wallet's average (no FX gain or loss) | Code | MC-2 |
| MC-K4 | The composer can't transfer between currencies (its review still requires one currency); the transfer sheet can | Code | MC-2 |
| MC-K5 | Editing a transfer between two foreign wallets values it afresh (day rate, else last, else average) instead of keeping its old value; one-sided transfers (pesos ↔ dollars) always use their real amounts | Code | MC-2 |
| MC-K6 | An older build (v12) that edits a foreign movement's amount on a ledger already using v13 leaves its stored value as it was (it doesn't know the columns); the next v13 edit corrects it | Same pattern as LS-K6's columns | Keep every phone of a ledger on v13 |
| MC-K7 | Not run: on a device, against `lucento-test`, `MigrationTest.migrate12To13…`, `ScreenshotTourTest`, TalkBack and font scaling on the new fields | — | OT-11, MC-3 |

## Lucento Pro — Phase 1 (2026-11-06, `feature/lucento-pro-architecture`)

| ID | Issue | Evidence | Next step |
|---|---|---|---|
| LP-K1 | **By design, Phase 1 restricts nothing**: `AppContainer.planGate` is `EntitlementGate.Permissive`, so the `LimitReached` / `ProRequired` results and their two UI branches are unreachable until Phase 2 | Verified (`PlanGateRepositoryTest.the_permissive_gate_the_app_wires_today_never_refuses`) | LP-3 |
| LP-K2 | A Play-local **subscription** reading carries no expiry (Play's `Purchase` has none), so it is trusted for 35 days from the last successful query plus the 3-day grace; a phone that never sees Play or the server again keeps Pro that long after a lapse. The server's `expires_at` replaces it as soon as either is reachable | Code-only (`PurchaseInterpreter.LOCAL_SUBSCRIPTION_HORIZON_MILLIS`), unit-tested | Accepted (docs/MONETIZATION.md §5.3 L-1, L-4) |
| LP-K3 | A refund with revoke reaches the phone only through the server (or Play dropping the purchase from its list). While offline after a Lifetime refund, `LOCAL_PRO` stays until the next contact | Code-only; `EntitlementMergeTest.a_revoked_server_row_is_not_overridden_by_play_while_its_dates_are_current` pins the sequence | Accepted (§4.3: exposure is one lost sale) |
| LP-K4 | `KeystoreSealer` falls back to a SharedPreferences key when the Android Keystore refuses; the snapshot is then tamper-evident but not device-bound | Code-only; the fallback path is not exercised on a device | Try on the API 28 AVD and a Keystore-less emulator in Phase 3 |
| LP-K6 | ~~Sync writes are not gated on the server~~. **Fixed in code 2026-11-10** (security audit F-01): `20261111090000_cloud_write_gate_and_quotas.sql` requires CLOUD on every sync write policy (a Partner on the Owner's plan, lenient by default), bounds sizes and rows; the app pauses uploads on 42501 without retrying (`UploadRefusalTest`). **Not applied** to lucento-test or production yet | `security_remediation_suite.sql` 78/78, `concurrency.mjs` 4/4 | OWNER_ACTIONS_REQUIRED §13 |
| LP-K7 | **A release build needs the entitlement migration on production before it ships with these gates**: `SupabaseEntitlementRemote` reads a table that does not exist there yet (404 → "unreachable" → no plan → sync pauses for every signed-in release user). Debug builds use `lucento-test`, where it is applied | Code-only (`SupabaseEntitlementRemote`) | NEXT_TASKS LP-6: production migration + grants by uuid with the gated release; never a release with the gates and without the migration |
| LP-K10 | ~~Phase 2: the screenshot tour waited for "Save as PDF", which the free plan replaces with a note; a refused goal restore gave a success haptic and closed the sheet~~ **Fixed in Phase 3** (tour on a simulated Pro plan; `GoalRepository.restore` result shown in the sheet) | `ScreenshotTourTest` **PASS** on the API 28 AVD (61 shots in `artifacts/lucento-pro/tour/`, new 24a–24f: plan ended, Pro page ×3, Insights on Free ×2); two earlier runs failed on the emulator's own "System UI isn't responding" dialog and two on tour steps of mine (fixed: the Pro page's top bar scrolls away, so the tour leaves with the system back) | — |
| LP-K11 | Phase 3–4 checks not done on a device: TalkBack spoken output on the Pro page, its buy buttons and lock notes, 200% font on the comparison rows and plan cards, a large screen, the Manage subscription link (no real subscription exists yet) | Not run | Phase 5 device matrix |
| LP-K12 | **Phase 4 is not tested against Google Play.** No Play Console products, licence key or service account exist yet, so the Play purchase flow, acknowledgement, `/api/billing/verify`, notifications and the refund check have run only as JVM tests, the SQL suite, the website's unit tests and the test store | JVM + `play_purchases_suite.sql` 30/30 + website 9/9 + tour (test store) | Owner: `PLAY_CONSOLE_SETUP.md`, then the internal-testing checks at its end |
| LP-K13 | Google's Billing Library sends its own diagnostics to Google (its `datatransport` dependency), as in every app that uses Play Billing; Lucento can't turn it off and sends nothing about the person's money. The privacy policy should say purchases go through Google Play | Library dependency tree (`billing:9.1.0` → `transport-backend-cct`) | Owner: privacy policy line before the first purchase (Phase 5) |
| LP-K14 | Switching Lucento Pro between monthly and yearly isn't offered in the app (no `SubscriptionUpdateParams`); the person changes it in Google Play's subscription centre. A subscriber sees "Manage subscription in Google Play" | Code-only (`ProOffers`) | Phase 5: decide whether an in-app switch is worth it |
| LP-K15 | A release built **without** `LUCENTO_PLAY_LICENSE_KEY` doesn't bill (`UnavailablePurchaseSource`: the Pro page says Lucento Pro isn't on sale). CI writes a summary line when it is missing but doesn't fail, so a misconfigured release can't sell | `.github/workflows/android.yml` | Owner: once products exist, add the key to `LUCENTO_REQUIRE_RELEASE_CONFIG`'s list |
| LP-K8 | *(Eased in Phase 3: test builds have a plan simulator on the Lucento Pro page.)* Until Play Billing (Phase 4), a plan comes only from server GRANT rows: a signed-out phone, or a tester without a row, is Free — 3 money wallets, 2 debt accounts, 2 goals, 3-month Insights, no sync. Expected while testing; the Phase 3 test-build simulator will make Free / Pro switchable without signing out | Verified by design | Phase 3 |
| LP-K9 | `OnboardingDataSafetyTest` and the other onboarding JVM tests pass `planAllowsCloud = null` (always allowed): the restore gate's "part of Lucento Pro" path is unit-tested only through `ProGates`; the ViewModel path needs a device check with a Free account | Code-only | Phase 3 device matrix (docs/MONETIZATION.md §10) |
| LP-K5 | The entitlement migration changes `max_partners` for accounts without a SHARED entitlement (invitations only). Applying it to `lucento-test` without GRANT rows for the owner's test accounts stops their new invitations | Verified in `entitlements_suite.sql` S1 / S2 | Done on `lucento-test` 2026-11-06 with grants for all 7 accounts (NEXT_TASKS LP-2); production needs the same care |
| LP-K16 | **A backup file's own records skip the Free plan's creation limits** (Pro-gate audit 2026-11-23, PE-1; older than settings sync, Medium for revenue). Merge and Replace write wallets and goals straight to the database, and `BackupCodec` checks only the file's structure. So a hand-edited file can give a Free phone more money wallets, cards and loans, receivables, valued assets, wallets in another currency or goals than its plan allows, and §6.3 rule 1 keeps them usable. Restore is deliberately ungated (§3.5, "portability is never sold"), and a lapsed Pro user restoring their own file must keep their records | `RoomBackupStore.kt` restore paths; `BackupCodec.kt` | **Owner 2026-11-23: keep restore unlimited** (bringing your own data back never hits a paywall; lapsed Pro users keep everything). A known limit, MONETIZATION §3.5 |
| LP-K17 | An account with CLOUD but not LOCAL_PRO (a Cloud add-on still running after its Lifetime was refunded, or a CLOUD-only grant) could write records above the Free limits through the REST API. The ledger tables check only CLOUD, and sync takes rows in without limit checks (PE-2, older, Low) | `20261111090000_cloud_write_gate_and_quotas.sql`; `SyncRepository` pull | Make no CLOUD-only grants in Mission Control |
| LP-K18 | A Pro theme chosen under one account stays on that phone for the next account, Free or not, until that account brings its own theme or restores from the cloud (PE-5). By design: "a theme already chosen stays" is per phone. Settings sync narrowed it: a cloud restore resets leftovers, and they're never uploaded | `AccountSettingsPreferencesTest` (leftovers) | **Owner 2026-11-23: keep as is** (the same rule as a lapsed plan, MONETIZATION §6.3 rule 4) |

## Account onboarding (2026-11-06, `feature/account-onboarding`)

| ID | Issue | Evidence | Next step |
|---|---|---|---|
| AO-K1 | **Email sign-up fails on `lucento-test`**: Resend refuses the sender — `550 "This API key is not authorized to send emails from mail.lucentoapp.com"`. Supabase answers `unexpected_failure` ("Error sending confirmation email") and rolls the account back, so nothing is created. The owner's own test (22:51 UTC, `+test` Gmail) failed the same way. The app now says "We couldn't send the verification email just now…" instead of a generic failure | `auth_logs` on lucento-test (2026-11-06 22:51 and 2026-11-07 00:00 UTC); `auth.users` has no row for either address | **Cause (DNS + owner's Resend screenshots, 2026-11-07):** the Resend domain is `send.lucentoapp.com` (DKIM `resend._domainkey.send.lucentoapp.com`; nothing exists for `mail.lucentoapp.com`) and both keys are limited to it, but Supabase's SMTP sender address is on `mail.lucentoapp.com`. Owner: in **both** projects set Authentication › Emails › SMTP › Sender email to an address on `send.lucentoapp.com` (e.g. `noreply@send.lucentoapp.com`). The keys need no change |
| AO-K2 | ~~No contact address, no in-app account deletion~~ **Resolved 2026-11-07** (`feature/play-readiness`): contact address, Settings › Cloud sync › Delete account, web deletion page. The texts still need a legal review (AO-2) | docs/ACCOUNT_DELETION.md | Owner: OT-15, legal review |
| AO-K3 | `RestoreFlowTest` and `CloudSyncSectionTest` (androidTest) already assert text the screens no longer show ("Set up as new instead", "Connect with Google"), so they would fail; CI doesn't run them | Pre-existing, found while adding `AccountStatusDialogTest` | Bring them up to date or remove them |
| PR-K1 | Account deletion is untested end to end against a real account: the server function passed 10/10 offline checks (PGlite) and the dialog passed `DeleteAccountDialogTest`, but no signed-in phone has deleted an account yet (needs OT-15 on lucento-test) | docs/ACCOUNT_DELETION.md | After OT-15: delete a throwaway account from a debug build, check its rows are gone with a read-only query |
| PR-K2 | A purchase refunded and then restored on a new account (after deleting the old one) escapes the database's sticky-refund rule; Play's listing and the daily voided check (30 days) still end it | docs/ACCOUNT_DELETION.md "Not covered" | Accept, or keep refunded token hashes in a table that survives account deletion |
| PR-K3 | Decided 2026-11-08: production ships with Crashlytics (off until the person opts in). CI writes `app/google-services.json` from the `GOOGLE_SERVICES_JSON` secret for the release step only; Data safety answers "Crash logs: Yes (optional)" | docs/QUALITY.md "Crash reporting"; docs/play/PLAY_STORE_SUBMISSION.md §3.2 | Owner: add the secret, then confirm Crashlytics in the Firebase console (project `lucento`) after a test crash from an opted-in release build |

## Open — P2 / P3

| ID | Issue | Evidence |
|---|---|---|
| IC-1 | 19 bundled institutions (and UBS) have no vector logo, so their wallet card shows a brand-accent monogram: PSBank, DBP, Metrobank (its 2025 logo exists only as white PNGs), UNO, UnionDigital, OFBank (2025 logo), AUB, Bank of Commerce, PBB, BDO Network Bank, City Savings, CARD Bank, Sterling, PalawanPay, Veterans Bank, ShopeePay, CTBC, Taishin, LINE Bank. List icons are their official app icons except DBP, ShopeePay and BDO Network Bank (monogram; BDO Network Bank has no brand colour at all) | Verified (library + device). NEXT_TASKS IC-T2 |
| IC-2 | DBP's monogram reads "DP": the design system's initials rule skips "of", "the" and "Bank" | Verified (device). Cosmetic |
| IC-3 | Re-running `lucento-wallet-design/tools/designs.py` in full on this machine would drop white-logo detection (cairosvg not installable) and change existing cards; use `tools/institutions/expansion/design_new_institutions.py` for incremental ids | Verified (import fails) |
| IC-4 | The library's generated reports (`coverage_report.md`, `missing_assets.md`, `validation_report.md`, `master_inventory.xlsx`) predate the 2026-11-04 expansion; `master_inventory.csv` and `additions_2026-11-04.md` are current | Verified. NEXT_TASKS IC-T3 |
| IC-5 | Changing the system font size while the New wallet sheet is open recreates the screen and closes the sheet, discarding the unsaved draft (pre-existing; seen while testing the picker at 130%) | Verified (device, API 28) |
| TS-K1 | The JVM fallback harness (`tools/jvm-harness`) no longer compiles `theme/Color.kt`: its Compose stubs lack `luminance` (used since owner round 3, after the harness's last update). The new theme tests also need `Themes.kt`, `R.drawable`, `ColorScheme.copy` and `lerp` stubs. Since 2026-11-22 `domain/settings` (settings that follow the account) also needs kotlinx-serialization-json on the harness classpath, as the sync tests already did. Gradle (`testDebugUnitTest`) is unaffected and remains the authority | Code-only (stubs read; harness needs a Linux Gradle lib dir, not run). NEXT_TASKS TS-7 |
| TS-K2 | The Theme Studio exploration (2026-11-04) said every proposed chart series passed "with zero warnings"; four (Midnight, Grove light, Mono light, Aurora light) were in the validator's 6–8 colour-blind "floor" band — its scoring didn't count that state. Fixed before shipping: three re-ordered, Aurora light's rose slot replaced by blue; all nine now clear ΔE ≥ 8 (worst 11.5) and `DataSeriesTest` enforces it | Verified (JS validator + `DataSeriesTest`, which also caught a deliberately restored bad order) |
| TS-K3 | ~~Theme choice is a device setting: not in JSON backups or cloud sync. A restore on a new phone starts on Sunrise~~ **Superseded 2026-11-22** (tester feedback: a restore meant setting up again): the theme and the other customisations follow the account (`user_settings`, docs/SYNC.md "Settings") and are in backups (v6) | JVM tests (`AccountSettingsSyncTest`, `AccountSettingsPreferencesTest`, `BackupTest`); server rules in `user_settings_suite.sql`. Not device-tested; needs the migration (NEXT_TASKS) |
| TS-K6 | ~~The Home net-balance card's small muted labels (`#C9D7FF`) were 3.4:1 on its bright top-left corner (`#2768ED`), under AA~~. **Fixed with the themed card (2026-11-05):** Sunrise start `#245BD8`, muted `#DCE5FF` → 4.7:1; every theme's face is now in `ThemeContrastTest` | Verified (contrast computed; test passes) |
| TS-K4 | Grove's primary green (`#2E7D5B`) sits near the invariant positive green (`#137A53`). Meaning is never colour alone (signed amounts, words), but Grove users see green actions beside green income | Inferred (design trade-off, accepted in the Theme Studio) |
| TS-K5 | Midnight's selected-check badge in the picker sits over the preview's crescent moon (top-right) | Verified (device). Cosmetic |
| N-06 | ~~No server CHECK constraints~~. **Done on `lucento-test` only** (22 NOT VALID constraints, live rows only); pulled *and pushed* rows are checked by `PulledRowRules`, so one invalid local row no longer blocks a batch. Production needs owner approval | Verified (test: invalid live row blocked, soft delete accepted, app write accepted) |
| N-08 | Production leaked-password protection disabled (advisor) | Verified |
| N-09 | `usage_events` accepts unlimited anonymous inserts; allowlist checks names only; `onboarding_completed` not allowed; dead event names remain | Code-only |
| N-10 | Only 3 entries in `strings.xml`; no plurals. **Partly done (P2-7):** every count string checked; the three that could say "1 rows" / "1 of 1 transactions" / "in 1 months" fixed; the rest were already guarded. Moving strings to resources (localization) is not started | Verified (code audit) |
| N-11 | ~~Home loading state is blank~~. **Fixed (P2-1):** placeholder shapes ("Loading your dashboard") | Code-only (build) |
| N-12 | 13 ViewModels observed the whole `transactions` table. **Partly done (P2-8):** one shared whole-table query per change for all screens (`TransactionRepository.shareScope`), and scoped queries for Settings (count), Home usage counts (count) and the transaction page (one row + transfer leg). Paging of long lists (Paging 3) and the release startup / baseline-profile measurement (N-13) remain | Verified (unit, device detail page) |
| N-13 | Cold start 3.6–3.8 s (debug emulator); release unmeasured | Verified (debug) |
| N-14 | ~~Budget hero vs. category rows don't reconcile~~. **D1:** the Budget summary now says "Spent = $X in your plan + $Y outside it" when there is outside-plan spending | Code-only (build) |
| N-15 | ~~Last-day pace message not useful~~. **Fixed:** on the last day the line says "Last day of <month>: $X left in your budget" | Verified (unit) |
| N-17 | ~~No app lock or recents privacy~~. **Done locally (P2-10, D8):** optional lock (fingerprint/face/screen lock, 60 s grace, turns itself off if the phone loses its screen lock) and Hide in recent apps (`FLAG_SECURE`) | Verified (emulator; recents blanking verified by the window flag only, since host screenshots bypass it) |
| N-20 | Backup Replace on a synced phone deletes cloud rows not in the file (documented) | Code-only |
| N-21 | ~~Disabled modules are hard to rediscover~~. **Fixed (P2-5):** Home's Quick links list modules that are off with an inline Turn on (also turns on what they need, e.g. Multiple wallets for Debts) | Verified (unit) |
| N-22 | ~~Duplicated controls and repeated privacy copy; Settings very long~~. **Fixed (P2-4):** Settings is a hub with pages (Account & sync, Money, Your data, Privacy & security, Enabled features); one theme control (profile sheet); "what leaves this phone" said once | Verified (device) |
| N-23 | ~~Sparse Quick links card, no recent activity on Home~~. **Fixed (P2-1, P2-5):** Recent activity card (3 newest, transfers once); Quick links also offer modules that are off | Verified (device) |
| N-19 | ~~Local toolchain drift~~. **Resolved:** the foojay plugin was not needed (no project toolchains; Gradle 8.11 can't auto-provision daemon JVMs) and is removed; README documents JDK 17–21 for Gradle (Android Studio's bundled JDK 25 fails with only `25.0.3`); `gradle/gradle-daemon-jvm.properties` is a per-machine choice and gitignored. CI stays on JDK 17 | Verified (local builds with and without the file; CI #108) |
| N-26 | Main-thread `runBlocking` wipe in `Application.onCreate`. **Closed — by design:** it runs only when an interrupted sign-out wipe is pending (`finishInterruptedWipeBeforeUi` checks `isPending` first), so no screen can show the previous account's ledger (R9-02); normal launches never block | Code-only |
| S-05 / S-06 | Whole-row LWW; a newer edit resurrects a deleted record (by design) | Code-only; owner decisions D2, D3 |
| — | Device workflows not yet run on `7928c63`: onboarding-entry upload, empty-account defaults, no-income account, profile email line, amount select-all, onboarding events 1 and 9–14, backup cross-install merge | Unverified |
| — | R9-02 (marker cleared while ledger visible): fix present, not reproduced | Code-only |
| — | R6-07 false "two devices" toast | Unverified |
| — | qa1/qa2 test residue (ownership of production rows unknown) | Unverified |

## Access blockers

| Blocker | Cause | Fix |
|---|---|---|
| `lucento-test` not reachable via MCP | Project is in a Supabase org not granted to the claude.ai connector (only org "Lucento" is visible) | Move the project into "Lucento", or reconnect the connector including its org |
| Production `execute_sql` denied | Claude Code auto-mode permission classifier | Allow `mcp__claude_ai_Supabase__execute_sql` or approve per call |
| Vercel deployments and logs 403 | Connector lacks team scope `jerald23simagalas-projects` | Approve the `authorize_team_access` consent link |
| GitHub MCP | Connector failed (bad auth header); `gh` CLI works | Reconnect the GitHub connector (optional) |

## Resolved / closed

| Item | Resolution | Evidence |
|---|---|---|
| Instrumented `MigrationTest` 1→9 unverified | 12 tests pass on `main` CI (Android 11 emulator) | Verified (CI) |
| `SessionStoreTest` asserted the wrong key | Now asserts against supabase-kt's `createDefaultSettingsKey` | Code-only |
| LQA-009 tombstone prune | Not a defect: only local, already-pushed tombstones are pruned; the server keeps soft deletes | Code-only analysis |
| "Release app id `app.lucento`" | Code and CI enforce `com.lucento.app`; the doc was inaccurate (owner to confirm the store ID, D6) | Verified |

## Test data and safety notes

Never clear QA data without confirming account, project and owner approval. Never retrieve, print or commit
passwords or tokens (the handover noted a qa1 password once appeared in tool output; rotation unverified).
