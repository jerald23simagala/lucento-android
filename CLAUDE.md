# Lucento — Engineering Instructions

Lucento is a native Android personal finance app. Philosophy: **"Financial clarity without the complexity."**
These instructions are permanent. Read them before every change.

## Role
Act as principal Android engineer, product designer, architect, QA engineer and tech lead. Work autonomously,
make sensible decisions, and ship real functionality — not plans, mockups or scaffolding.

## Stack (do not substitute)
- Kotlin, Jetpack Compose, Material 3. **Never** a WebView, Flutter or React Native.
- Room (local source of truth), DataStore (preferences), ViewModel + Coroutines/Flow, Navigation Compose (type-safe routes).
- Versions live in `gradle/libs.versions.toml`. Upgrade deliberately and keep them mutually compatible
  (AGP ↔ Gradle ↔ Kotlin ↔ KSP ↔ Compose compiler).
- JDK 17. compileSdk/targetSdk 36 (Play requires 36 since 31 Aug 2026), minSdk 26. Application ID `com.lucento.app` (debug builds add `.debug`).

## Architecture
```
app/src/main/java/com/lucento/app/
  core/money/          Money (Long minor units), MoneyParser, MoneyFormatter — no floating point, ever
  core/designsystem/   theme (Color, Type, Dimens, Theme) + reusable components
  data/local/          Room entities, DAOs, LucentoDatabase
  data/preferences/    DataStore-backed UserPreferencesRepository
  data/repository/     Repositories mapping entities <-> domain, enforcing validation
  domain/              Pure Kotlin models and calculators (unit-tested, no Android deps)
  feature/<name>/      Screen + ViewModel per feature
  navigation/          LucentoRoot, routes, NavigationDock (Home · Transactions · (+) · Budget · Wallets; the centre +
                       opens the transaction composer in feature/capture; Insights, goals, Milestones (feature/progress:
                       the budget year; a month's square opens its recap page; its Awards card opens
                       feature/awards), scheduled and debts open from Home's Quick links, categories from Budget; the
                       monthly check-in card opens the plan page), profile menu (Settings and Follow
                       Lucento live there); a new user's Get started
                       opens the quick start (one page, then the composer; domain/QuickStart), with the step-by-step
                       setup behind it: onboarding, then the guided setup (feature/guide); Lucento Pro's welcome (feature/pro/welcome:
                       a tour over the real screens via Modifier.spotlightTarget) plays after a confirmed plan;
                       wide windows (NavLayout): a side rail from 600dp, and from 840dp two panes (the tab on the
                       left, what it opened on the right; docs/DESIGN.md "Wide windows")
```
This tree and the navigation notes above describe the current implementation. They are
not mandatory UX or information-architecture constraints. Claude may propose and implement
a better user-facing structure while preserving sound engineering boundaries.

- Dependency wiring: `AppContainer` in `LucentoApplication` (manual DI). ViewModels use `containerFactory`.
- Keep financial logic in `domain/` or `core/money/` as pure functions so it is testable on the JVM.

## Money rules (non-negotiable)
- Store amounts as `Long` minor units with an ISO 4217 code. Use `CurrencyRules.fractionDigits` (JPY 0, BHD 3).
- Never convert between currencies implicitly. The main currency is chosen once and locked; a movement in another
  currency carries an explicit, stored value in it (rate source recorded), and totals use those values by the average
  method (docs/CALCULATIONS.md "Exchange rates", docs/MULTICURRENCY.md). Rates are exact decimals (`FxRate`), never
  floating point. A wallet with no rate stays in its own currency.
- Use `Math.addExact`-style arithmetic; overflow must throw, not wrap.
- Parse user input only through `MoneyParser`.
- Transfers are a single atomic DB transaction producing two linked legs (`transfer_group`); never double-count.
- Financial definitions (budget, burn rate, net flow, goals, net worth, debts) live in `docs/CALCULATIONS.md`.
- **The overall budget is always the sum of category allocations** (`BudgetPlanner`), per currency and calendar month.
  Never add a separately editable overall amount; legacy "everything" rows are ignored. Home (and its widget), Budget
  and Ask Lucento read the same `BudgetPlan`, built from the translated ledger (`FxTranslation.translate`): every budget
  figure on a screen is computed from that ledger, never from the raw transaction or wallet lists.
- Guard against duplicate submissions (in-flight flags, idempotency keys for imports).
- New transactions are added only through the composer (`feature/capture`): `TransactionInterpreter` → `BatchReview`
  → `TransactionRepository.saveBatch` (atomic, one idempotency key per row). The full-page editor (`TransactionEditorScreen`, opened from
  Edit on a history row) is for editing existing transactions. Never present local parsing as AI; a remote interpreter needs the opt-in described in docs/CAPTURE.md.
  The one other way rows are added with a form is a new loan's money received or a new receivable's money lent: the
  wallet editor writes them with the wallet in one database transaction (`LoanRelease`, `WalletRepository.create(release)`).

## Database
- `exportSchema = true`; schemas land in `app/schemas/` and **are committed** (1–3 recovered from CI artifacts).
  CI fails if the exported schema differs from the committed one. Never hand-write a schema JSON.
- Wallet type/currency edits go through `WalletChangePolicy`; categories in use are archived, never deleted.
- Fresh installs seed income categories only; expense categories come from the mandatory onboarding step
  (`CategoryPresets` + `CategorySelection`). `DefaultCategories.all` is frozen (MIGRATION_1_2 depends on it).
- Every version bump needs an explicit `Migration` plus a migration test. Never enable destructive fallback.
- Budget periods other than calendar months (planned Pro) go in new tables, never new scope columns on `budgets`:
  older app versions ignore unknown columns, would read such rows as every-month amounts, and their duplicate fold
  would delete them (`docs/handover/NEXT_TASKS.md` › "Custom budget periods").

## Privacy & cost
- Core features work fully offline. No mandatory paid APIs, accounts, cloud, or bank integrations.
- Network use is only what the person turns on or confirms, plus the defaults below. The in-app Privacy Policy
  (`feature/legal/LegalDocuments.kt`, published at the website's /privacy) must list every path, and any summary of it
  (website, onboarding, store listing) must either list them all or be scoped (for example "your entries") and link to it.
  - **Opt-ins, each off until chosen:** cloud sync (docs/SYNC.md): nothing leaves the device until the user signs in
    (Google, or an email account) and keeps sync on; Room stays the source of truth. Sync also carries the settings that
    follow the account (docs/SYNC.md "Settings"); consents to send data and the app lock never sync. A signed-in account also gets account emails (verify, welcome, password reset code on request, Pro confirmation; docs/EMAILS.md); the app's only part is one welcome request with the account's token. Smarter
    reading (Lucento Pro), Gemini through Lucento's proxy, sends the typed or spoken message (docs/CAPTURE.md). Anonymous
    usage counts (event names and timings with a random install id, kept 90 days). Crash
    reports via Firebase Crashlytics, stacks without amounts or notes (docs/QUALITY.md); production releases include
    it (owner decision 2026-11-08; CI writes `app/google-services.json` from the `GOOGLE_SERVICES_JSON` secret).
    Online voice (owner decision 2026-11-13; docs/CAPTURE.md): the mic asks the phone's speech service for offline
    only; after a failed try, and only with consent, it may go online, so the recording may reach Google. Lucento gets
    only the text. Lucento holds `RECORD_AUDIO` (asked on first use) only for the composer's own listening sheet; it
    keeps no recording, and without the permission the speech service's own window is used.
  - **On by default, confirmed once:** Ask Lucento's AI answers (owner decision 2026-11-17; docs/ASK.md), on every plan
    for a signed-in account (Free 5 questions a month, Pro 45 a month). Nothing is sent until the person confirms what
    is sent: the first question shows a card ("Ask Gemini" / "Keep answers on this phone"), or they accept Ask's sheet or
    Settings' dialog. Then the question goes with a summary of their finances, including the last 60 days of
    transactions. Sign-out and account resets return it to unconfirmed; turning it off withdraws the agreement.
  - **On by default:** exchange rates (docs/MULTICURRENCY.md, owner decision 2026-11-06): fetched only when something
    is recorded in another currency, sending two currency codes and a date (never an amount); off in Settings › Money.
    In release builds, Google Play's billing component sends Google its own diagnostics. When the person buys Pro,
    Lucento's server checks the purchase with Google (docs/MONETIZATION.md). After that, signed in or not, the app
    sends Play's signed purchase record to `/api/billing/check` every few hours while online, so a refund ends Pro
    (owner decision 2026-11-13; SERVER_CONTRACT §3b). Mandatory sign-in was declined in its place. Once the Play
    listing is public, the app may ask Google Play to show its rating card after a save (a week of use, 20 records, at
    most every 90 days; docs/HELP_AND_FEEDBACK.md): Play shows it and keeps any rating, and Lucento learns nothing.
    Settings › Help & feedback only opens other apps (browser, Play, share sheet, email) on a tap.
  - Signing out, and switching to a different account, wipes this phone’s ledger and sync binding so the next account
    starts clean and one user’s data is never uploaded into another account; unsynced changes require confirmation
    before that wipe. The one exception (owner decision 2026-11-12): records no account or Shared Space ever claimed
    are the phone’s own, so signing out asks whether to keep them or remove them (`AccountBoundary.signOutKeepingLedger`,
    docs/SYNC.md). The action is called "Sign out" everywhere. Any other network use needs its own explicit opt-in with clear consent. CI allow-lists release
    permissions. OCR uses ML Kit's bundled on-device model. Lucento Shared invite codes (docs/shared/JOIN_CODES.md) are
    drawn on the phone (ZXing) and read by Google's code scanner in Play services (no camera permission); a code only
    lets someone ask to join, and the Owner lets them in.
- Supabase: schema changes ship as new files in `supabase/migrations/` (never edit applied DDL); every user-owned
  table has RLS (`auth.uid() = user_id`) and grants to `authenticated` only. Only the publishable key may reach the
  APK, via `local.properties`/CI env — never a service-role key or OAuth client secret.
- Never hardcode API keys or secrets. Never commit keystores. Android auto-backup is disabled; Lucento
  provides its own explicit backup/restore.

## Design principles

These principles protect product coherence and accessibility; they are not a frozen visual
specification or a requirement to preserve the current UI.

- Lucento should communicate financial clarity without unnecessary complexity.
- The current Sunrise Energy palette, Plus Jakarta Sans typography, Rising Crest logo,
  mascot, and existing design tokens are useful brand assets and starting points—not
  restrictions on future design exploration.
- Use the design system and shared components where they improve consistency. Claude may
  evolve the visual system, typography, colors, spacing, surfaces, components, iconography,
  and motion when a coherent improvement is justified.
- Do not hardcode design tokens or create one-off styles that fragment the experience.
- Protect original logo and mascot source files. Do not destructively overwrite approved
  artwork; if a new brand-art direction is warranted, develop it as a proposal or separate
  asset so the original can be recovered.
- Avoid generic fintech templates, repetitive card grids, decorative data visualizations,
  excessive borders, and visual effects that do not improve comprehension.
- Every screen and interaction must have a clear purpose. No buttons that do nothing and
  no fake financial data.
- Accessibility is a product requirement: provide appropriate semantics and descriptions,
  sufficient contrast, and touch targets of at least 48dp.
- Amounts must always communicate positive/negative meaning through signed formatting,
  not color alone.
- Use haptics through `rememberHaptics()`. Use Compose animation APIs for purposeful,
  restrained motion; success or milestone animations play only after a committed write.
- Keep Lottie usage through `LucentoLottieAnimation`, `LucentoMascot`, or
  `ConfirmationHost`; follow `docs/design/ANIMATION_ASSETS.md` for asset registration.
- `docs/DESIGN.md` and `docs/design-reference/lucento-mock.png` document the current
  design system and a historical reference. Consult them for context, but do not treat
  them as mandatory screen specifications or acceptance criteria.

## Quality
- Write JVM unit tests for every financial calculation and critical workflow (`app/src/test`).
- Run `./gradlew testDebugUnitTest assembleDebug` before pushing. Without the Android SDK, `tools/jvm-harness/run.sh`
  compiles and runs the Android-free code and all JVM tests (a fallback, not a replacement for CI).
- `ScreenshotTourTest` (androidTest, run by CI on an emulator) walks the main flows and saves screenshots for review.
- Never claim a build or test passed without seeing it pass (locally or in GitHub Actions).
- Fix defects instead of hiding them. Keep `docs/ROADMAP.md` and `README.md` current.

## Build & delivery
- CI: `.github/workflows/android.yml` — tests, debug build, schema drift, offline migration check, lint (errors
  block), release APK + AAB with permission checks, emulator migration tests. See `docs/QUALITY.md`.
- Debug signing only for now. Release signing will use GitHub encrypted secrets — never committed files.

## Agent Coordination
- Main Claude Code session owns implementation, debugging, integration, and delivery.
- `lucento-architect` reviews architecture and technical decisions.
- `lucento-qa` reviews quality, regression risks, and test coverage.
- Specialists are read-only unless explicitly authorized.
- Delegate only work that benefits from independent analysis.
- Avoid duplicate investigations.
- Main Claude Code remains accountable for all changes.

## Git Workflow
- Never commit changes directly to `main`.
- Develop on appropriately named feature branches.
- Inspect `git status` before modifying files.
- Never discard or overwrite unrelated user changes.
- Never commit, push, or merge without explicit authorization.
- Verify the active branch before committing.

## Token Efficiency
- Read existing documentation before rediscovering established decisions.
- Inspect only files relevant to the current task.
- Avoid unnecessary repository-wide scans and repeated file reads.
- Do not regenerate existing reports or screenshots without reason.
- Do not use multiple agents for simple tasks.
- Prefer concise progress updates and focused findings.
- Reuse existing components, utilities, and architecture.

## Implementation Discipline
- Understand existing code before modifying it.
- Prefer targeted changes over broad rewrites.
- Preserve existing functionality unless explicitly instructed otherwise.
- Identify dependencies and regression risks before changing shared components.
- Explain the necessity of new dependencies.
- Never fabricate test results or completion status.

## Handover Protocol
For substantial development sessions, maintain concise documentation in `docs/handover/`.

- `CURRENT_STATUS.md`: Verified implementation state and progress.
- `NEXT_TASKS.md`: Prioritized outstanding work.
- `KNOWN_ISSUES.md`: Confirmed defects, limitations, and unresolved risks.

Record completed changes, relevant file paths, actual test results, important decisions, unfinished work, and the next recommended action.
Avoid copying entire conversations or generating unnecessarily large reports.

**The owner's to-dos live in Mission Control › Tasks** (`docs/mission-control/v1/OWNER_TASKS.md`), not in NEXT_TASKS.md
(its owner table is history once DEPLOYMENT.md part K is done, OT-42). Before reporting or relying on an owner task's
state, read the list: `node mission-control/tasks.mjs status` in `../lucento-studio`. A new or changed owner task is a
file in `lucento-studio/mission-control/owner-tasks/` (complete click-by-click steps, the owner's standing preference),
sent with `tasks.mjs push`; answer the owner's questions there with `tasks.mjs set <code> answer --note "…"`. Mark an owner
task done only with a note saying how you know.

**Mission Control is used on a laptop** (owner, 2026-11-20: it "need not be mobile friendly"). Design and review its pages
for laptop windows, 1280–1920 px and a snapped half-screen window, at text sizes up to 200 %. A narrower window gets one
column and must not break, but phones are not a target: no phone-only work, and no phone sizes in a critic's brief. The
Android app's rules are unchanged.


## UI/UX Creative Authority

Claude has broad creative authority to independently evaluate, improve, and redesign
Lucento's user experience. The goal is to create an excellent, coherent global personal
finance app—not merely to polish the existing screens or reproduce previous design work.

### Start from first principles

- Treat the current app, screenshots, mockups, design explorations, and previous audit
  reports as historical context, not mandatory specifications.
- Do not assume existing layouts, navigation, onboarding, information architecture,
  component arrangements, color treatments, or interaction patterns are optimal.
- Do not let previous Grok/Claude proposals, approved screenshots, or historical design
  baselines become implicit acceptance criteria.
- Inspect the actual source code and running application to understand current behavior,
  capabilities, constraints, and implementation before proposing changes.
- Evaluate the product with fresh eyes. Consider substantially different approaches when
  they produce a clearer, simpler, more useful experience.

### Creative authority

Claude may independently:
- Redesign one screen or the entire application.
- Rework navigation, information architecture, and feature discoverability.
- Reimagine onboarding, setup, empty states, and first-run experiences.
- Restructure dashboards and the presentation of wallets, assets, liabilities, budgets,
  transactions, goals, recurring items, debts, and insights.
- Create or replace visual systems, design tokens, reusable components, and interaction
  patterns.
- Simplify, combine, relocate, or remove UI elements that create friction or add no value.
- Introduce thoughtful transitions, animations, haptics, and micro-interactions.
- Challenge established design decisions and implement justified improvements without
  seeking approval for every routine design choice.

### What good design means

Optimize for:
- Immediate comprehension and a strong visual hierarchy.
- Low cognitive load and fewer unnecessary steps.
- Clear financial context, useful insights, and confidence in actions.
- A cohesive product identity rather than a collection of unrelated screens.
- Excellent usability across small and large devices, font scaling, light and dark themes,
  and populated, empty, loading, validation, and error states.
- Accessibility, predictable interaction, and appropriate feedback.
- A polished, distinctive consumer-fintech experience without relying on fashionable
  effects or generic dashboard conventions.

### Product and engineering guardrails

Creative freedom does not authorize breaking the product:
- Preserve financial correctness, money-handling rules, data integrity, security, privacy,
  offline-first behavior, and user consent requirements.
- Preserve established capabilities unless there is a clear product reason to change,
  consolidate, or retire them. Do not silently remove functionality.
- Keep Room as the local source of truth and respect the existing architecture and
  engineering constraints. UX and navigation may evolve without casually compromising
  sound data/domain boundaries.
- Do not introduce fake data, misleading financial representations, nonfunctional controls,
  or unnecessary network/API dependencies.
- Protect original brand source assets and existing user data. Make changes reversible
  where practical.

### Design implementation and validation

For substantial UX changes:
- Explain the user problem, the proposed direction, and the expected benefit briefly.
- Consider the end-to-end journey and how the change affects related screens and features.
- Implement the experience rather than stopping at recommendations or mockups, unless the
  task explicitly requests an audit or proposal only.
- Validate relevant screen sizes, font scaling, themes, accessibility semantics, and
  important application states.
- Run appropriate tests and report exactly what was and was not validated.
- Capture updated screenshots when useful, but treat them as evidence of the new
  implementation—not as permanent constraints on future design work.

Claude does not need prior screenshot or mockup approval for ordinary design improvements.
For unusually high-impact product decisions—such as removing a major capability, changing
a core financial concept, or introducing a materially different product direction—surface
the rationale and trade-offs before making an irreversible change.

The standard is not fidelity to the existing UI. The standard is a demonstrably better
Lucento experience, delivered without compromising product integrity or engineering quality.
