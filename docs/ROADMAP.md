# Lucento Roadmap

Principle: each milestone ships a working, tested APK. Money stays in `Long` minor units; every calculation gets
JVM tests; every Room schema change ships a `Migration` and a migration test.

## Done — M0 Foundation (v0.1.0)
- Gradle (AGP 8.7.3, Kotlin 2.0.21, KSP, Compose BOM 2024.12.01 — 2025.02.00 since the widgets), wrapper 8.11.1, GitHub Actions CI → debug APK artifact.
- Design system: palette, Inter typography, shapes/spacing, components (buttons, cards, empty states, amount text,
  currency picker, brand mark), light/dark themes, splash screen, adaptive + themed launcher icon.
- Onboarding (welcome → principles → main currency), DataStore preferences, bottom navigation.
- Wallets CRUD (Room v1) + net worth per currency. Unit tests for Money, MoneyParser, MoneyFormatter, NetWorthCalculator.

## M1 — Transactions (income & expense)  ← done (`b55d7a2`, CI verified)
Implemented:
- Room v2: `categories`, `transactions` with explicit `MIGRATION_1_2` (also seeds 20 default categories on upgrade and,
  via a database callback, on fresh install). Foreign keys: wallet `RESTRICT`, category `SET NULL`.
- Design decision: `occurred_on` is an **epoch day** (calendar date), not a timestamp, so a transaction never shifts
  day when the user changes time zone. `client_uuid` has a unique index → idempotent creates (double-tap safe).
- Wallet balance = opening balance ± transactions (SQL aggregate; credit cards track amount owed). Wallets with
  transactions cannot be deleted, and their currency is locked.
- Activity tab (now **Transactions**): day-grouped history, search (note / category / wallet / amount), filters (date preset, type, wallet,
  category), add / edit / delete sheet with date picker. Home shows this month's income and spending per currency.
- Tests: `WalletBalanceCalculator`, `TransactionQueries` (ranges, filters, grouping, totals), default categories,
  and repository rules via in-memory DAO fakes (validation, idempotency, balances, wallet/category guards).

Still open in M1:
- Category management UI (the repository supports create / rename / archive and is tested; no screen yet).
- Custom numeric keypad (the system decimal keyboard is used for now).
- Instrumented migration test (`app/src/androidTest/.../MigrationTest.kt`) exists but needs `app/schemas/**/1.json` and
  `2.json` committed, and an emulator run (`connectedDebugAndroidTest`). It has not been run.
- Room DAO tests against a real database (Robolectric or emulator).
- Filtering is done in memory over all transactions; revisit with paging/SQL if lists reach tens of thousands.

## Done — UI/UX redesign (v0.2.0, pending CI)
Presentation-layer only: no schema, entity, DAO or repository changes. See `docs/DESIGN.md`.
- Refined pine/brass/ivory palette with semantic tokens (positive, negative, statement panel, chart, wallet tones),
  AA-checked in light and dark; editorial overline labels; tabular amount scale; signed amounts everywhere.
- Navigation: Home · Transactions · Wallets; Settings moved behind Home's gear (pushed screen, bottom bar hidden).
  One app-wide transaction editor (activity-scoped `TransactionEditorViewModel`) with snackbar confirmation.
- Home: first-run setup panel; pine net-worth statement; Expense/Income quick actions; this month's in/out with
  spend-to-income ratio; recent transactions; 6-month spending bars; top categories this month.
- Transaction editor: amount-first (large, auto-focused, shrinking), Expense/Income toggle, wallet pills,
  category icon grid, Today/Yesterday/Other date, note. Validation unchanged.
- Transactions: filled search, filter pills, in/out/net for what's shown, sticky day headers with daily net,
  animated rows.
- Wallets: net worth split (have / owe + ratio), Assets and Liabilities sections with per-currency subtotals,
  wallet-type tiles; editor with type grid.
- Settings: theme previews, main currency, honest privacy facts (and the current lack of backup), about.
- New pure logic with JVM tests: `Insights` (monthly totals, category breakdown, daily net, percentages),
  `TransactionQueries.totalsByCurrency` (unbounded), `MoneyFormatter.formatSigned` / `fractionSpan`,
  `HomeStateBuilder`.

## Done — v0.3.0 design-led refactor (pending CI)
- Identity: blue/yellow/cream palette + midnight dark theme (AA-checked), L+leaf mark and launcher icon, original
  vector Sun/Moon mascots. Navigation: Home · Transactions · Add · Insights · More.
- Room v3 (`MIGRATION_2_3`, additive): `transactions.transfer_group`, `budgets`, `goals`, `goal_contributions`,
  `recurring`. Instrumented migration tests for 2→3 and 1→3 written (need schemas + emulator; not run).
- Transfers (M2, same currency), loans as liability accounts, Budgets (M3, monthly, no rollover), Goals (M4),
  Recurring (M8, user-confirmed; no WorkManager auto-posting), Insights (M9 subset), CSV export (M10 part).
- Natural-language entry (M6, offline English parser) + system speech recogniser; receipt OCR (M7, ML Kit bundled
  model, system camera / photo picker — no camera permission).
- Feature toggles + personalised onboarding. Safe to spend / burn rate / net flow per `docs/CALCULATIONS.md`.

## Done — v0.4.0 integrity, schemas, CI, mockup UI, Lottie (not yet compiled — see docs/QUALITY.md)
- Integrity: `WalletChangePolicy` (asset ↔ liability and currency locks incl. recurring schedules), category archive
  instead of delete when budgets/schedules/transactions use it (+ `restore`), date-keyed recurring idempotency (fixes a
  swallowed payment after editing a schedule's timing), race-safe transaction/transfer inserts, crash-free write
  failures, OWASP-style CSV formula neutralisation, currency-aware receipt amounts (0/2/3 decimals, integer totals,
  masking dates/phones/IDs/quantities, currency detection that never converts). 69 new JVM tests (215 total).
- Room: authentic schemas 1–3 committed from CI artifacts; offline migration checker; stronger instrumented tests.
- CI: blocking lint policy, schema drift check, release APK + AAB with `aapt2` permission/debuggable checks, optional
  signing from secrets, emulator migration job. `tools/verify.ps1` for local runs.
- UI from the reference mockup: category hues, Home actions/net-flow layout, Transactions type tabs, richer empty
  states; Lottie: mascot expressions, onboarding, empty states, scan, saved, milestones (goal halfway/reached, month
  kept within budget — once).

## Done — v0.5.0 UI/UX refinement (JVM-tested; compile pending CI)
Dock navigation + More + profile menu, + Add sheet (Manual/Scan/Speak/Type it), budget hero with Sun moods, net flow
glyph, burn bar, savings level, upcoming payments, category-derived budget, preset category onboarding, Budget tab
with category management, focused Insights, screenshot tour in CI.

## Done — conversational transaction composer (JVM-tested; compile pending CI)
One composer replaces the Add sheet and the Scan / Speak / Type it screens: several transactions per message,
inferred type/category/date/account, inline correction, receipts and speech through the same review, atomic batch
save. Chat layout with a pinned wallet bar (default wallet, picker, one-tap transfers) and all-or-nothing saving.
Next: on-device learning from corrections (M5), optional opt-in remote interpreter (docs/CAPTURE.md).

## In progress — optional cloud sync (Supabase + Google Sign-In; built and tested locally, see docs/SYNC.md)
Done: Room v6 sync bookkeeping (emulator-tested migration), push/pull/merge engine with tombstones and
last-write-wins, WorkManager scheduling, Settings → Cloud sync, Supabase schema + RLS applied and verified.
Remaining: Google OAuth clients + Supabase Google provider (blocks real sign-in), an end-to-end two-device test,
recurring-schedule sync. Syncing preferences: built 2026-11-22 (settings follow the account, docs/SYNC.md "Settings";
needs `20261122090000_user_settings.sql` on each project).

## In progress — dashboard refresh (`feature/dashboard-refresh`)
- Home: working header (brand, sync status, disabled notifications placeholder, profile, month selector); Budget pace
  card (budget used vs month elapsed, verdict in words, mascot); Net worth card (assets − liabilities with shortcuts);
  featured savings goal; Scheduled transactions.
- Manually valued assets (`OTHER_ASSET`): valuation only, counted in net worth, refused by every money write path.
- App-wide hierarchy (`Hierarchy`, `SectionHeader`, `CardHeader`, `FieldHeader`); rounded floating dock
  Home · Transactions · (+) · Insights · Budgets; Wallets, goals, scheduled transactions and debts open from Home's Quick links; categories from Budgets.
- Wallets redesign: brand-blue Net worth hero (net worth left; Assets on sunlight / Liabilities on tangerine pills
  right), Assets and Liabilities as separate tinted sections of carded rows (Debts & loans beside Liabilities), each
  wallet page opening on a bank-card style face per type (`walletCard` tokens), balance flags with tooltips and a reconcile note (Scan shortcut), and Adjust balance from
  Edit wallet (ADJUSTMENT_IN/OUT rows; no schema change — `type` is TEXT).
- Debts & loans: optional interest rate, one-time / monthly repayment (months + amortization with a suggestion) and a
  payment reminder that opens a prefilled recurring debt payment; payments split (user input) into principal (transfer)
  and interest (expense under the auto-created "Debt interest"); Recurring payments redesigned (brand hero, carded rows,
  Bill / Income / Debt payment). DB v8 (`debt_terms`, `recurring.to_wallet_id` / `interest_minor`), not synced yet.
- Credit card billing (DB v11, 2026-11-03): credit limit, statement day and due day per card (`debt_terms`, synced on
  the wallet row, backup format 3); available credit and amount due on the card; a derived payment reminder on Home
  (excluded from Safe to spend). Instalment loans show Principal / Paid / Remaining and paid instalments.
- Owner review round 3 (2026-11-03): Scheduled page rebuilt (`ScheduleOutlook`: month hero, 3-month projection,
  filtered agenda with a From–To range); Bills due counts every scheduled bill whatever its category; Safe to spend
  always shown (0 in red when nothing is left); scheduled amounts coloured by flow; category required on scheduled bills
  and income; one sheet header and confirm dialog style across the app; New wallet draws the real wallet card live;
  profile photo (photo picker, or the Google picture on request).
- Owner review round 4 (2026-11-03): **Ask Lucento** (docs/ASK.md) — Insights hero, preset questions and four reports
  calculated on the phone with PDF export, opt-in AI answers through the Gemini proxy with summaries only; Scheduled page
  without the hero and projection, transfers apart from net flow; transaction view and editor redesigned (wallet
  dropdown with real wallet icons); wallet editor in onboarding's field style; wallet page reconcile card and month
  cards; Insights restyled; composer chat restyled with shared chat components.
- Owner review round 5 (2026-11-04): sheets keep a fast scroll inside; bars and rings grow in; the composer needs a
  category on income and expenses; Wallets opens in card view; compact Budget rows; Goals redesigned with preset icons
  and archiving of reached goals (Active / Archived toggle).
- Owner review rounds 6–7 (2026-11-04), **financial integrity milestone**: a month's spending is one figure on Home,
  Transactions (which now opens on This month) and Budget, all in one focus currency (`MonthSpendingReconciliationTest`,
  device `ReconciliationTest` in CI); the sync chip says how fresh it is and what's waiting, syncs run in the app while
  it's open and can't hang; Hide amounts (phone unlock to show) masks money on every read/view page, editors excepted;
  the Transfer sheet follows the other sheets' style.
- Owner review round 8 (2026-11-04): a card's payment reminder (bell, Upcoming, the card's Payment) opens the transfer
  that pays it, filled in from the statement; scans tell a receipt (one payment for its "Amount due" or total) from a
  statement or an app's transaction history (one row per transaction, money in or out from the running balance,
  CR/DR or +/− marks); Ask Lucento becomes an adviser — advice, projections and calculations worked out on the phone
  (`[[= … ]]`), goals and transaction-level answers — under a new consent that covers recent transactions.
- Owner review round 9 (2026-11-04): Ask Lucento speaks as an adviser (direct recommendations and plans; the app's own
  "AI advice can be inaccurate" note under every AI answer instead of a disclaimer inside it); AI requests refresh a
  stale sign-in token and retry once after a 401; the proxy tries Gemini models that were just busy last; "Ask Gemini
  again" after a busy or slow answer.
- Owner review round 10 (2026-11-04): Receivable wallets (a loan in reverse: terms, instalment schedules as collections,
  Record payment); the Scheduled page's card payment opens the filled-in transfer; Wallets drops the type chips and the
  "Net worth = assets − liabilities" line; Home in the dock opens at the top; Ask Lucento projects with the user's own
  amounts and assumed market rates (`PHP 5000`, `7%`, `^` in calculations; request version 3).
- Sync v9: recurring schedules (incl. debt payments) and debt terms sync (`public.recurring`, wallet term columns);
  email + password accounts beside Google; onboarding asks to connect sync (first sync after setup). Budgets, Goals and
  Insights adopt the brand hero and carded sections.
- Polish: rising-logo launch animation (the approved symbol's own paths, staged) and the same mark as the sign-in
  indicator; 30 s sync request timeout with one retry; loan history shows each payment's principal and its interest
  apart (`DebtPaymentLink`); New wallet live card preview; type icons on every wallet pill; compact goal cards;
  smaller dashboard hero and raised Quick links; themed onboarding text in dark mode.
- First run is welcome, currency, a starting balance and the composer. Debts, goals and recurring payments start on.
  Home includes an in-memory example preview (labelled, not saved). The older guided setup (including the
  two-budget gate) is no longer started for new installs; someone already part-way through it resumes without that gate.
- Guided setup after onboarding (accounts → cards & loans → two budget amounts → a goal → first transactions →
  welcome); Wallets in the dock, Budgets in Quick links; Add actions in the top bar (sunlight at night); duplicate
  categories from two setups on one sync account merge automatically; opt-in Smarter reading with Gemini through the
  website proxy, with a per-user daily limit (docs/CAPTURE.md).
- Open: notifications/reminders behind the header bell; older installs read `OTHER_ASSET` as Cash after a sync pull. Older installs also read balance adjustments as expenses after a sync pull.

## Done — Theme system (2026-11-05, `feature/theme-system`, merged to `main` by PR)
- Five curated themes (Sunrise, Midnight dark-only, Grove, Mono, Aurora) from the Theme Studio exploration
  (https://claude.ai/artifact/3xambaCBLTQPEbwcb6bYnX): `ThemeSpec` registry, brand tokens over fixed financial
  semantics, DataStore `theme_id`, picker in the profile menu, 250 ms cross-fade, per-theme landscapes (hero horizon
  strip, empty-state vignette, onboarding welcome), and a themed Home balance card (face, inks, chip, printed
  landscape). Gates: `ThemeContrastTest` (every theme × mode),
  `ThemeInvarianceTest`, `DataSeriesTest`. Follow-ups: NEXT_TASKS TS-1…TS-7. Details: docs/DESIGN.md › Themes.

## Built, awaiting the two-device test — Lucento Shared invite codes (2026-11-30, `feature/shared-qr-invite`)
- Inviting is a code instead of a typed email (owner decision 2026-11-30, before launch): the Owner shows a QR code or
  sends a link; whoever scans signs in and asks to join; the Owner sees their name and email and lets them in, or "Not
  them" (a new code). Google's code scanner (Play services, no camera permission) and the phone's camera both work;
  new phones join from the welcome screen. One additive migration (`20261130120000_shared_join_codes.sql`, 46 new SQL
  checks), App Links for www.lucentoapp.com/join and a fallback page on the website. Docs: docs/shared/JOIN_CODES.md.

## Built, awaiting product testing — Lucento Shared (2026-11-05, `feature/lucento-shared`, uncommitted)
- One Owner's ledger shared with a Partner on their own account. The Partner has full transaction collaboration; the
  Owner keeps the structure. The design supports several Partners but is limited to one (`max_partners`); there is no
  billing. Invitations go through the share sheet, and the database stamps who added and edited each transaction.
  Wallets carry Shared / personal labels. The Partner's own data comes back when they leave or are removed.
- Room v12; two additive Supabase migrations, verified on Postgres 17 (`tools/sql-verify`, 69/69) and **applied to
  `lucento-test`** (owner, 2026-11-05); production after the two-device test (NEXT_TASKS OT-8, OT-9). Docs: docs/shared/ (start with SECURITY_MODEL.md and
  TWO_DEVICE_TEST.md). Follow-ups: NEXT_TASKS LS-1…LS-6.

## Built, awaiting Google Play setup — Lucento Pro (2026-11-06 → 11-07, `feature/lucento-pro-*`)
- Three plans: Free, Pro Subscription and Pro Lifetime (docs/MONETIZATION.md, approved 2026-11-06). Phase 1, the
  entitlement architecture, is merged (PR #22).
- Phase 2: gates, sync pause, Insights, PDF, themes and the AI allowance.
- Phase 3: the Lucento Pro page, one inline lock pattern, the plan-ended notice and the test-build plan simulator.
- Phase 4: Google Play Billing 9.1.0 with on-phone signature checks, server verification and acknowledgement, buy
  buttons, and the website's `verify`, `rtdn` and `voided` endpoints.
- No Room change. Two additive Supabase migrations: the first is applied to `lucento-test`; the second is checked
  offline (`tools/sql-verify`, 30/30).
- Before the first sale: target SDK 36 (`chore/target-sdk-36`), release signing, and Play Console products
  (docs/monetization/PLAY_CONSOLE_SETUP.md). Then Phase 5: the device matrix, website pricing pages and legal pages.
- 2026-11-12 (`feature/pro-welcome`): Welcome to Pro after a confirmed purchase (docs/MONETIZATION.md §6.5). It is a
  tour of up to ten stops over the real screens Pro opened, including Gemini (AI answers, Smarter reading) and Lucento
  Shared. Then a summary of limits and online services, the Lucento Pro award on a Membership shelf, and the Pro badge
  on the profile picture. "Replay the Pro tour" is on the Pro page. Version 0.5.4 (vc 9).
- 2026-11-12 (`fix/refund-guards`): refund guards on the phone.
  - A purchase the server revoked stays revoked even while Play's copy still lists it.
  - Anything bought through Google Play (Lifetime or subscription) needs one check a month, from Google Play or the
    server (MONETIZATION §5.3 L-2).
  - The server's refund checks are switched on by the owner (OT-24).
- 2026-11-13 (`fix/refund-stays-off`, #61; `feature/purchase-check`): a refund stays off on every phone.
  - A purchase the server called expired (how a Play Console refund arrives) stays off after signing out, like a
    revoked one.
  - The purchase check needs no account: signed out, cleared or reinstalled, the phone asks Lucento's site about each
    Google Play purchase (`/api/billing/check`). Play's word alone carries a purchase for 3 days from buying it, then
    for 90 days after each confirmation (MONETIZATION §5.3 L-6). Mandatory sign-in was declined in its place.
- 2026-11-13 (`fix/refunded-lifetime-rebuy`): Pro Lifetime can be bought again after a refund. A Play Console refund
  without Remove entitlement leaves the purchase in Google Play, which then refused a new one ("You already own this
  item"). Buy Lifetime now first releases a Lifetime that Lucento's server reported refunded or charged back
  (MONETIZATION §5.3 L-7, KNOWN_ISSUES PB-8).
- 2026-11-12 (`fix/pro-tour-real-taps`): the Pro welcome's buttons work on real phones. Its touch blocker wrapped the
  cards, so a finger's small drift cancelled every press (KNOWN_ISSUES PW-1). Finger-tap tests now cover the tour and
  the curtain in CI. Held: the owner chose an unboxing reveal to replace the tour, and both ship in one release.
- 2026-11-12 (`feature/pro-reveal`): the Pro welcome becomes a deck of cards. The owner picked "Deck, unwrapped" with
  "Scenes" art.
  - One card per thing Pro opened, each with an illustrated scene, what changed, until when an online service is
    included, and where it lives in the app.
  - Then the collection, the award and the badge.
  - The spotlight tour, its curtain and the summary are retired, and "See your Pro cards" on the Pro page replays the
    deck (MONETIZATION §6.5).
  - After critic round 3 (REJECT, 3.1):
    - the dark plan title is readable;
    - the buttons stay whole and in place at any text size (they stack when a label won't fit);
    - the band stays on the card; the scene fills the card instead of leaving a gap;
    - the stage is solid; there is one TalkBack announcement per card;
    - a fifth chapter, "Beyond this phone".
    - App-wide: a button label that doesn't fit now wraps instead of being cut off.

## M2 — Transfers between wallets (same-currency done in v0.3.0)
- Transfer = one DB transaction writing two linked legs (`transfer_group_id`); excluded from income/expense totals.
- Same-currency transfers first; cross-currency transfers record both amounts explicitly (user-entered rate, no guessing).
- Tests: balances conserved, no double counting, deleting one leg deletes both.

## M3 — Budgets
- Monthly overall + per-category limits, rollover option, progress bars, "safe to spend per day", 80%/100% states.
- Deterministic period math (calendar months in user time zone, custom start day). Tests for edge months.
  Calendar months are built. The custom start day and other budget periods (payday, weekly, biweekly) are planned as
  Pro after launch: audited 2026-11-16, rules and outline in `docs/handover/NEXT_TASKS.md` › "Custom budget periods".

## M4 — Goals
- Target amount/date, contributions (optionally linked to a savings wallet), progress, projected completion date
  from contribution pace. Tests for projections.

## M5 — Local categorization rules
- Merchant/keyword → category rules learned from user edits; deterministic priority order; tested.

## M6 — Natural-language entry (offline first)
- Deterministic on-device parser: "coffee 4.50 yesterday from cash" → amount, date, wallet, category (via M5 rules).
  Always shows an editable preview before saving. Extensive parser tests across locales/decimal separators.
- Optional remote LLM provider behind explicit opt-in, user-supplied key stored in EncryptedSharedPreferences/Keystore;
  adds INTERNET permission only in that build flavor or with clear consent.

## M7 — Receipt scanning (on-device OCR)
- CameraX + ML Kit Text Recognition (bundled model, works offline). Extract total, date, merchant with heuristics;
  editable result screen; images never leave the device and are discarded after save unless the user keeps them.

## Done — Lucento Scan, financial document intelligence (2026-11-22, `feature/scan-document-intelligence`)
- Audit and roadmap phases 0–3 (owner-approved 2026-11-22): Document Scanner, PDF import (text layer, password,
  OCR fallback), several pages and several receipts per scan, global currency/date/terminology, US and PH
  statement layouts, reconciliation against the ledger, merchant dictionaries (~1,950 entities, 7 regions) and
  learning from the person's own ledger. Independent 112-document benchmark in CI. docs/SCAN.md.
- Next: consented photo corpus and phone test; phase 4 (optional AI reading) and phase 5 (line items) await owner
  decisions (NEXT_TASKS SC-N1…N6).

## M8 — Recurring transactions
- Rules (daily/weekly/monthly/yearly, end date/count); WorkManager materializes due items idempotently
  (unique key per occurrence) so reboots or double runs never duplicate.

## M9 — Insights
- Local analytics: month-over-month by category, top merchants, unusual spend, cash-flow trend. Only charts that answer
  a question; accessible text equivalents.

## M10 — Export, backup & restore
- CSV export (RFC 4180, ISO dates, minor→decimal exact) via Storage Access Framework.
- JSON backup and restore (schema version 1, Storage Access Framework). The file holds wallets, categories,
  transactions, budgets, goals, contributions, schedules, debt terms, unpushed deletions and the device preferences
  that belong in a backup. Amounts are integer minor units. Restore previews counts and the transaction date range,
  then merges by stable id (newer `updatedAt` wins) or replaces the ledger inside one Room transaction. Older files
  migrate forward. Password encryption and a checksum are not included.

## Built, awaiting owner steps — Google Play readiness (2026-11-07, `feature/play-readiness`)
- In-app account deletion (Settings › Cloud sync › Delete account) on a new server function, plus the public
  `www.lucentoapp.com/delete-account` page (docs/ACCOUNT_DELETION.md).
- Terms and Privacy Policy cover Lucento Pro and account deletion, name a contact address, and are generated onto the
  website from the app's text. The account-onboarding work (legal sheet, email verification) is folded in.
- Play Console answers (Data safety, App content, listing, Google sign-in SHA-1s, testing tracks):
  docs/play/PLAY_STORE_SUBMISSION.md. Website refresh with pricing, terms and deletion pages (`feature/site-refresh`).
- Owner: OT-15 (migration), OT-16 (Play Console), legal review.
- 2026-11-16 (`fix/edge-to-edge-deprecated-apis`): Play Console flagged 0.5.10 for edge-to-edge APIs Android 15
  deprecated (`setStatusBarColor`, `setNavigationBarColor`, `LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES`), all inside
  androidx.activity's `enableEdgeToEdge`. Lucento now draws edge to edge itself (`SystemBars.kt` + themes), and CI fails
  a release that calls them again (docs/QUALITY.md).

## Built — Home-screen widgets (2026-11-12, `feature/home-widgets`)
- Owner chose widgets only, both free (after exploring a Quick Settings tile, a type-in-the-shade notification and
  sharing into Lucento; those stay parked). Spec: docs/WIDGETS.md.
- **Quick add** (4×1 → 2×1): the composer's scan · mic · field bar; taps open the composer in that mode.
  **Safe to spend** (4×2 → 3×2): Home's figure, "a day · days left", "After … bills due", bar and verdict chip, or Home's
  Net flow with Budgets off; Hide amounts, App lock and the theme apply; home screen only (`not_keyguard`).
- Jetpack Glance 1.2.0 (Compose BOM moved to 2025.02.00 to keep Compose on one patch, 1.7.8). No new permission.
- Settings › Home-screen widgets places either one (pin request). The widgets redraw after every data or preference
  change, on text-size or dark-mode changes, and just after midnight, including inside an open Glance session.
- Every row's height is planned (`WidgetFit.kt`), so nothing is cut at any size from 85 % to 200 % text (a test sweeps
  6 widths × 7 heights × 7 text sizes). From a widget, Speak and Scan start in an already open composer, and the
  microphone and camera wait for the launch logo and App lock.

## Built — Fast capture by default, voice in Ask Lucento (2026-11-15, `feature/fast-capture-ask-voice`)
- Owner: speech in the composer is fast, Smarter reading made every message wait for Gemini, and new users expect fast
  input. The composer's Smarter reading switch is gone; it is turned on only in Settings › Privacy & security, whose row
  and consent dialog now say first that adding transactions gets slower. While it is on, the composer's note and its
  "Gemini is reading…" reply say so (docs/CAPTURE.md). Without a plan that includes it (Free, a Lifetime after its
  year) the switch is locked with a Pro note and messages are never sent to be refused.
- Ask Lucento has the composer's microphone (`VoiceInput`, one implementation for both screens; Voice entry shows or
  hides both). A spoken question is asked when listening ends; words that can't be asked yet wait in the field
  (docs/ASK.md "Speaking a question").

## Built — Ask Lucento's AI answers on by default, confirmed once (2026-11-17, `feature/ai-answers-on-by-default`)
- Owner: AI answers should be enabled, on Free too (10 questions a month; Pro 50 a day); Smarter reading stays Pro-only.
  They are on for every signed-in account, and the first question shows what would be sent: nothing leaves the phone
  until **Ask Gemini**; **Keep answers on this phone** turns them off (docs/ASK.md "Consent (v3)").
- The allowance wording follows the plan ("N left this month" on Free, "N left today" with Pro). Privacy Policy and Terms
  2026-11-17; the website's /privacy, privacy table and FAQ go live with the release that ships it.

## Built — Tester round (2026-11-17, PRs #98–#101)
- **Show cents** (#98): Settings › Money; off rounds every amount people read to whole units, never what they type.
- **Shortcut palette** (#99): Home's shortcut tiles take each theme's own hues, measured to stay clear of the money colours.
- **Account picker** (#100): Transfer, the transaction editor and the composer choose accounts from one picker, grouped
  into four families with balances.
- **Investments, spending money, two-figure Safe to spend, scheduled transfers** (#101, Room v14, waits for OT-38):
  docs/CALCULATIONS.md "Safe to spend", "Money on hand", "Investments", "Scheduled outlook".

## Built — Tester round 2026-11-18 (`feature/card-default-wallet` #107, `feature/scheduled-bulk-edit` #108, `feature/free-limits-pro-dialog` #109)
- **A credit card can be the default wallet** (#107): expenses go to it; income and transfers go to cash, a bank or an
  e-wallet. Home's hero reads "Assets"; the composer's picker "Select wallet to use".
- **Scheduled bulk edit**: All schedules has a Select mode (Select all; Change day, Change amount, Pause / Resume,
  Delete), each change in one step (docs/CALCULATIONS.md "Scheduled outlook").
- **A second payment plan for one debt**: the scheduled-payment editor warns, with "Adjust existing" (Select mode with
  that debt's plans selected) and "Add another".
- **Free limits while setting up**: at 3 money wallets or 2 cards or loans the guided setup hides its add options and
  says "You can edit these any time in Wallets.", with no mention of Pro; setup carries on.
- **One Pro dialog at the tap**: every Pro wall (Add on a full count, a locked wallet type or currency, 6 / 12 months,
  PDF statements, themes, sync, Smarter reading, Shared invites, the free AI allowance) is one dialog saying what the
  Free plan includes, with **See Lucento Plan** and **Not now**; the inline lock notes are gone (docs/MONETIZATION.md §6.1).

## Built — Pro experience: walls met again, previews (owner, 2026-11-19, `feature/pro-repeat-taps-previews`)
- **A wall met again** in the same session is a short message with Unlock, in the app or inside the open sheet; the
  first tap is still the dialog (#109).
- **Insights 6 and 12 months**: a preview of the person's own months with the figures hidden, under the plan fact.
- **Themes**: a Pro theme can be tried on in the profile sheet, never saved.
- Audit and decisions: docs/monetization/PRO_EXPERIENCE_AUDIT_2026-11-19.md (no Home card, the dialog kept as built).

## Built — Monthly budget card in three parts (2026-11-18, `feature/budget-card-constraints`)
- Home's card: how much of the budget is spent (a half gauge), then Budget remaining and Spendable wallets side by side,
  then Safe to spend, the lower of them, with the sentence that says which one set it. "To watch" has its own card.
- The Budget tab shows the same two limits and Safe to spend under its hero, with Safe per day. The calculation is
  the tester round's, unchanged (docs/CALCULATIONS.md "Home budget card and the Budget tab").

## Built — Monthly check-in, Progress, Follow Lucento (owner, 2026-11-23, `feature/month-close`)
- **Monthly check-in** (a tester: some costs aren't the same every month): a Home card from a month's last 3 days to the
  7th of the next; the plan page is that month's budget with hints (yearly costs due, the same month last year, last
  month's overspending), "Add something" for one-off amounts, and changes that start as that month's only. The Budget
  tab plans up to 12 months ahead. Never a notification (that waits for opt-in reminders).
- **Progress** replaces the awards sheet (a tester: awards were an outlier, a reward page with no function): a month's
  recap from the app's own calculators, the 12-month year view (Pro, like Insights' 12 months) and the award cabinet with
  Steady Month, Goal Reached and Loan Cleared (past progress recorded quietly on update).
- **Follow Lucento** in the profile menu: Facebook, Instagram, TikTok and YouTube, opened by a tap; the Community group
  stays for questions and ideas.
- docs/CALCULATIONS.md "Monthly check-in" and "Progress recap" (now "Milestones recap"); no Room or Supabase change (two ledger settings in the
  account document).

## Built — AI allowance per month; Gemini is for Ask Lucento (owner, 2026-11-23, `feature/ai-allowance-monthly`)
- Owner: $2 a month of AI per Pro account was too much against the subscription; "Gemini is generally for Ask use and
  not for simple add transaction work". Every plan now runs per calendar month: **Free 5, Pro 45** (was 10 a month and
  50 a day under a 400 monthly ceiling), at most about $0.23 a Pro account on Gemini 3.5 Flash-Lite, production's model
  since the same day (docs/MONETIZATION.md §4.5).
- Smarter reading stays a Pro opt-in in Settings, now with the caveat that each message uses one of the same AI
  questions; the composer no longer mentions it, and everyone who had it on is asked again (docs/CAPTURE.md). A reply
  Gemini read says how many AI questions are left; Ask says "N left this month" on every plan.
- Server: `supabase/migrations/20261123120000_ai_allowance_monthly.sql`; website wording in lucento-website
  `copy/ai-allowance-monthly`.

## Built — Milestones: the budget year, Awards on their own page (owner, 2026-11-23, `feature/milestones-budget-year`)
- Progress is now **Milestones**. Its year is the **budget year**: January to December as 12 flat colour squares in the
  Budget tab's levels (on track, getting close, over, no budget), each with its month and the share of the budget used
  ("so far" for the running month, an outline for months to come), the title and the year switcher on one line, and
  the year's totals as a bulleted outline with its figures in bold. Pro, previewed on Free with the person's own months
  in grey. Owner review the same day: the year on top; a month's recap moved to its own page, opened from its square
  (Free too) and from Home's check-in card.
- **Awards** has its own page, from the card at the top of Milestones (three small medals on its right) and from an
  award ceremony's "See all awards".
- docs/CALCULATIONS.md "Milestones recap"; no Room or Supabase change.

## Built — Money received or lent when a debt is added (tester round, 2026-11-27, `feature/loan-proceeds`)
- A tester asked to record a new loan's proceeds: the account they went into, and any charges or deductions, kept on
  the new loan. The wallet editor now has an optional **Money received** section for a new loan: the account (the
  likeliest spending account is filled in), the charges and deductions, and the day, with a short ledger (amount
  owed − charges = what goes into the account). The owner added the mirror for a new **receivable**: **Money lent**,
  with the account the money came from.
- Saved in one database transaction with the wallet, which opens at zero. The proceeds are a transfer out of the loan,
  never income. The charges are spending on the loan under "Loan fees" (owner: like interest). Money lent is a transfer
  into the receivable.
- Loan progress now counts money borrowed after a loan was added (its proceeds and their charges) as principal, so a
  loan opened this way shows Principal and Paid correctly. Receivables count money lent after they were added. The
  card's "Borrowed"/"Lent" and the loan history's note follow.
- docs/CALCULATIONS.md "Debt rules", "Receivables" and "Instalment loan progress"; no Room or Supabase change.
- Owner follow-ups (2026-11-30): type the **amount received** or the charges, whichever is known (the other is worked
  out); large-text and layout fixes across shared components: history rows wrap from 1.5× text, sheets stop below the
  status bar, card figures and account actions stack instead of breaking words, the loan page explains its signs.

## M11 — Polish & release readiness
- ~~Lottie animations for key moments~~ — done in v0.4.0 (original assets, reduced-motion aware).
- Accessibility audit (TalkBack, font scale 200%, contrast), large-screen layouts, baseline profiles, R8 release build,
  stable signing via GitHub secrets, Play-ready release workflow.

## In progress — Launch marketing (2026-11-14, `docs/launch-marketing`)
- Strategy and rules: `docs/marketing/launch/` (PLAYBOOK, TRUTH_RULES, CHANNEL_KIT, OWNER_STEPS). ₱0 budget, faceless
  shorts on TikTok, Reels and YouTube Shorts, a weekly ready pack the owner schedules, borrowed audiences, and the
  KlaroPH bridge (Klaro's Page, in-app banner, tools card and one batched email point to Lucento).
- The Facebook Page and Group kit (`docs/community/facebook/`) comes in with this branch.
- Next: the shorts template family and first weekly batch (lucento-studio), the Launch Board, scheduled jobs; the LS-7
  invite message with the Play link; a klaroph-app PR (banner, tools card, per-send cap for the campaign sender).
- Done on `feature/help-and-feedback` (2026-11-25, after the closed test's report): the in-app review prompt
  (`ReviewPromptPolicy`, off until the listing is public), Settings › Help & feedback with Rate and Share Lucento, and
  the tagged Play link for "Tell a friend" (docs/HELP_AND_FEEDBACK.md).
- Gate: Google Play production access (closed test of 12+ testers for 14 days, then the application).

## Next recommended milestone
1. Push v0.4.0 (or run `tools/verify.ps1`), fix any compile errors CI reports, confirm the migration job is green.
2. Device QA against `docs/design-reference/lucento-mock.png`: light/dark, small phones, font scale 200%, TalkBack,
   reduced motion; Lottie on lottie-android; receipts in PHP/JPY/KWD/EUR; speech without Google services.
3. Opt-in reminders. JSON backup and restore is in Settings (see docs/BACKUP.md).

## Known gaps
- The authoring environment (cloud + device VM) has no Android SDK or Maven access, so Compose/Android code is
  verified only by GitHub Actions (or a local run). Never treat a change as working until CI is green.
- No UI/screenshot tests; DAO behaviour is tested with in-memory fakes, real SQLite only in the migration job.
- Debug APK signing key varies per CI runner (see README); release signing needs repository secrets.
