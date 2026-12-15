# Lucento Android — Prioritized Next Tasks

**Updated:** 2026-10-31 by Claude after the initial audit and its Part II extension
(`docs/handover/CLAUDE_INITIAL_AUDIT.md`). This replaces the PDF-derived task list; its open items are folded in below.
**Baseline:** `7928c63` (`origin/main`), working on `feature/ai-development-workflow`.
**Issue IDs** refer to `KNOWN_ISSUES.md` (N-xx = new in this audit, O-xx / S-xx = QA matrices in the audit §17–§18).

> Production writes, production deploys, production env changes, merges and destructive Git operations need explicit
> owner approval.

## Owner to-dos (open, for the owner to run)

> **From 2026-11-20 the owner's to-dos live in Mission Control › Tasks** (`docs/mission-control/v1/OWNER_TASKS.md`), each with a complete click-by-click write-up; the owner marks them there and Claude reads them with `lucento-studio/mission-control/tasks.mjs status`. The write-ups are files in `lucento-studio/mission-control/owner-tasks/`. Setting it up is OT-42 below; until then this table is the list, and after it the table is history (new owner tasks go to Mission Control only).

> **Launch film (2026-11-14, refreshed with 0.5.14 screens on 2026-11-19):** watch `Downloads/lucento-launch-film/lucento-launch-film.mp4` (and the vertical version, the 30 s and 15 s cuts; the 0.5.8 versions are in `previous-0.5.8/` beside them); decide on narration (script in `docs/marketing/launch-film/VOICEOVER.md`) and a real two-account Shared capture; the product issues it surfaced are fixed in #116 (merged 2026-11-19; check them on the phone in the next build), listed in `KNOWN_ISSUES.md`.

> **Launch marketing (2026-11-14; parked 2026-11-21; restarted 2026-12-01 ahead of Google's approval; launch week `2026-W50` scheduled by Claude in the apps' own schedulers on 2026-12-03 for Mon 7 – Sat 12 Dec, see "Launch week — follow-ups" below; owner tasks OT-83 go/hold, OT-79 launch day, OT-77, OT-37):** the plan is `docs/marketing/launch/PLAYBOOK.md` (₱0, faceless shorts, a weekly ready pack, the KlaroPH bridge), with the truth rules every post passes (`TRUTH_RULES.md`, checked against 0.5.19 on 2026-11-24) and the click-by-click parts in `OWNER_STEPS.md`. Its owner steps now live in Mission Control › Tasks.

| # | To-do | Status | Why it matters |
|---|---|---|---|
| OT-1 | Apply `supabase/migrations/20261103180000_credit_card_billing.sql` to **`lucento-test`** (SQL editor, one `begin … commit` block; verify query in `PRODUCTION_MIGRATION.md`, top section) | **Done** (owner, 2026-11-03) | A v11 build sends `credit_limit_minor`, `statement_day`, `due_day` on every wallet row; until the project has them, wallet sync from a v11 build stalls (rows stay pending, nothing is lost) |
| OT-2 | Apply the same migration to **production** before any v11 release | **Done** (owner, 2026-11-03) | Same as OT-1, for release builds |
| OT-3 | Re-check sync on a phone after OT-1 (add a card with a limit and billing days, sync, see it on a second device) | **Done** (owner, 2026-11-03) | The only end-to-end check of the v11 sync columns |
| OT-4 | Deploy Ask Lucento's `/api/ask` | **Done** (2026-11-04): owner confirmed `consume_ai_quota` exists in production; PR lucento-website#6 (`280a905` endpoint, `9471726` env-name fix) merged as `e90326c` and deployed. Verified on production: `POST /api/ask` and `/api/interpret` → `401 sign_in_required` (settings resolve from the `LUCENTO_` names), a fake token → 401, `GET /api/ask` → 405, canonical URL and sitemap present again | Release builds now get AI answers once the user consents |
| OT-6 | Apply `supabase/migrations/20261105090000_receivable_wallets.sql` to **`lucento-test`** (it is on production only) | **Done** (owner, 2026-11-05); verified live: `wallets_type_known` accepts `RECEIVABLE` | It must precede OT-7 (migrations apply in order), and receivables can't sync on test without it |
| OT-7 | Apply `20261105120000_lucento_shared.sql`, then `20261105120100_lucento_shared_privileges.sql`, to **`lucento-test`**: SQL editor, or an interactive Claude session where `apply_migration` can be approved. Then run the security and performance advisors, and check `select count(*) from pg_policies where policyname like '%\_partner'` = 9 | **Done** (owner, 2026-11-05). Verified live by Claude (read-only, `docs/shared/SECURITY_MODEL.md` §8): all 16 function bodies identical to the repo, grants and RLS as designed, `%\_partner` policies = 9; advisors show only expected findings (KNOWN_ISSUES LS-K9). The SQL editor doesn't record migrations, so `list_migrations` doesn't show them | Lucento Shared can't be tried until then; the app says "isn't available on the server yet". Verified offline: `tools/sql-verify` 69/69 |
| OT-8 | Two-device test on `lucento-test`: `docs/shared/TWO_DEVICE_TEST.md` | **Done** (owner, 2026-11-06: "good for now", one phone toggling two accounts). One finding, fixed the same day: after the space was closed and recreated, the invited standalone account saw the new invitation only in Settings (KNOWN_ISSUES LS-K13) | The only end-to-end check of joining, collaboration, removal and leaving |
| OT-9 | Production: apply OT-6's and OT-7's migrations before any release that includes Lucento Shared | **Done** with OT-17 (owner, 2026-11-07): production has Lucento Shared, verified read-only | A v12 build syncs like v11 without them, but Lucento Shared needs them |
| OT-10 | Apply `supabase/migrations/20261106090000_multicurrency.sql` to **`lucento-test`** | **Done** (owner, 2026-11-06). Verified live by Claude (read-only): FX columns, `transactions_fx_known` / `wallets_fx_basis_known` with the explicit not-null tests, `ledger_settings` with RLS, select/insert policies and `authenticated` select/insert only; advisors show nothing new | A ledger with a wallet in another currency can sync its FX values |
| OT-11 | Try multicurrency on a phone with `artifacts/apk/lucento-debug-multicurrency-2026-11-06-r3.apk` (worktree): wallets in other currencies (rate filled in online by default), spending online and offline, transfers between currencies, the "≈ ₱…" lines, the ₱ subtotals, the wallet page and Insights | **Round 2** (owner, 2026-11-06): the bank card's name was still cut ("Bank of Co…" — the institution card's top row, not the compact face fixed in round 1); fixed in r3 · **2026-11-20:** in Mission Control › Tasks, OT-49 asks to close it (later builds covered it) | The only end-to-end check of rates, transfers between currencies and the main-currency totals |
| OT-12 | Production: apply `20261106090000_multicurrency.sql`, after OT-9 and before any release that includes multicurrency (v13) | **Done** with OT-17 (owner, 2026-11-07): production has multicurrency, verified read-only | A v13 build with a foreign wallet can't sync its FX values without it (uploads stay pending; nothing lost) |
| OT-13 | Supabase, **both projects**: Authentication › Emails › Templates › **Confirm signup** — subject "Welcome to Lucento — verify your email", body = `supabase/templates/confirm-signup.html`. Check Site URL = `https://www.lucentoapp.com/auth/confirmed` | **Done** (owner, 2026-11-09): pasted in both projects | The app's "Check your inbox" says to tap **Verify email**; the default template says "Confirm your mail" and isn't a welcome |
| OT-14 | Try the new account onboarding on a phone (`feature/account-onboarding` APK): Get started → Keep your money safe → Sync with an account → Use email instead → Create your account (terms) → Check your inbox → open the email → "Email verified" → personalize. Also Google, and "Keep it on this phone only" | Open · **2026-11-20:** in Mission Control › Tasks, OT-49 asks to close it (later builds covered it) | The only check with a real inbox and a real link |
| OT-5 | Try AI answers on a phone: install `artifacts/apk/lucento-release-TEST-SIGNED-ot5.apk` (a **test-only** release build: production Supabase and proxy, signed with this machine's Android debug key, SHA-1 `49:AF:14:81:8D:53:F5:DF:68:42:03:3E:3C:1E:2E:DA:AA:AB:8C:75`; never distribute it). Sign in with an **email** account (Google sign-in likely fails: that key isn't registered for `com.lucento.app`), Insights › Ask Lucento › ask a question of your own (e.g. "How did October compare with September?") › Turn on AI answers › check the bold figures and "Answered by Gemini". Uninstall afterwards | **Done** (owner, 2026-11-09): Gemini AI answers worked on the phone | The AI path can't run here; no signing secrets exist (`gh secret list` empty), so CI's release APK is unsigned |
| OT-15 | Apply `supabase/migrations/20261109090000_account_deletion.sql` (one function, `delete_my_account`) to **`lucento-test`**, then **production** before the first Play release | **Done** (owner, 2026-11-07). lucento-test verified by Claude (read-only): body md5 matches the file, `authenticated` only, `search_path=""`. Production: the owner's word (not visible to Claude) | Google Play requires in-app account deletion; until it is applied, Delete account answers "couldn't delete… email us" and changes nothing. Verified offline: `tools/sql-verify` account_deletion_suite 10/10 |
| OT-16 | Play Console: work through `docs/play/PLAY_STORE_SUBMISSION.md` — register the Play app-signing and upload SHA-1s for Google sign-in, App content forms, Data safety, store listing, a reviewer account with a GRANT row, internal then closed testing (12 testers × 14 days for new personal accounts) | Open (2026-11-07) · **2026-11-20:** moved to Mission Control › Tasks (write-up for 0.5.14) · **Done 2026-11-21:** the new signing key's client, the Data safety purpose and the reviewer's 90-day Pro (Claude checked the grant) | Without the SHA-1s, Continue with Google fails in every Play-installed copy |
| OT-17 | **Production is behind** (checked read-only by Claude 2026-11-07 after the owner switched the Supabase access to production): it has receivables, credit-card billing and `delete_my_account`, but **not** Lucento Shared, multicurrency, entitlements or Play purchases (OT-9 and OT-12 were approved but never applied). Paste `docs/monetization/PRODUCTION_APPLY.sql` (generated by `tools/supabase/build_apply.py`; one transaction; ends with a read-only check that should say ok nine times). Then add GRANT rows for the founders' accounts by uuid (SERVER_CONTRACT.md §7) | **Done** (owner, 2026-11-07). Verified by Claude, read-only: all nine checks ok, all 29 function bodies match the migration files, security advisors show only the expected notices. Website #11–#13 merged and live the same day. GRANT rows: still the owner's choice | Blocks the website merges (#11–#13: AI calls would fail) and any release build from `main` (sync would stall on the missing columns; plans can't be read). Rehearsed offline on a production-like database: applies cleanly, all 164 security checks pass after |
| OT-18 | **GitHub secret `GOOGLE_SERVICES_JSON`** (crash reports in CI releases): `gh secret set GOOGLE_SERVICES_JSON < app/google-services.json`. Claude's attempt was blocked by the permission classifier (secret-store write), 2026-11-08. Then confirm Crashlytics in the Firebase console after an opted-in test crash, and that the first run with it uploads the R8 mapping | **Done** (owner, 2026-11-09) | Without it the release AAB has no Crashlytics. `LUCENTO_GOOGLE_WEB_CLIENT_ID` was also fixed on 2026-11-08: its value began with the variable's own name (`LUCENTO_GOOGLE_WEB_CLIENT_ID=4311…`), which broke Google sign-in in every CI release |
| OT-19 | **Account emails** (docs/EMAILS.md › Setup): apply `20261110090000_account_emails.sql` to lucento-test, then production; create a Resend key with sending access to `send.lucentoapp.com`; Vercel Production env `LUCENTO_RESEND_API_KEY` and `LUCENTO_SUPABASE_SERVICE_ROLE_KEY`; redeploy the site; then sign up on a phone and check the welcome arrives once. OT-13 (Confirm signup template, refreshed 2026-11-08 without the "no ads" line) and the SMTP sender fix belong to the same pass | **Done** (owner, 2026-11-09): the welcome email arrived once | Until then `/api/account/welcome` answers 503 (the app retries at the next launch) and purchases get no confirmation email; nothing else changes |
| OT-20 | Supabase, **both projects**: Authentication › Emails › Templates › **Reset password** — subject "Your Lucento password reset code", body = `supabase/templates/reset-password.html` (it shows `{{ .Token }}`, no link). Check Authentication › Providers › Email › Email OTP Length is 6–10 | **Done** (owner, 2026-11-09: round 2) | The app's new "Forgot password?" sheet asks for the code from this email; the default template sends a link and no code, so the sheet can't be completed without it |
| OT-21 | Supabase **production** (and lucento-test): Authentication › URL Configuration › **Site URL** = `https://www.lucentoapp.com/auth/confirmed` (OT-13 asked for it). Round 2: the verify link opened the homepage, so production's Site URL is still the homepage | **Done** (owner, 2026-11-09: round 2) | The page already exists: "Your email is confirmed — go back to Lucento: it notices and carries on by itself", and it explains an expired link |
| OT-23 | **Replace the GitHub secret `LUCENTO_PLAY_LICENSE_KEY`** with Play's Base64 RSA licence key (Play Console › Monetize with Play › Monetization setup › Licensing; `PLAY_CONSOLE_SETUP.md` step 5). It holds a SHA-1 fingerprint today (KNOWN_ISSUES PB-1). Then build 0.5.3 (vc 8), upload it to internal testing and retest a trial and a yearly purchase: Pro should show within seconds and production should get a `purchase_links` row | **Done** (secret 2026-11-11 22:27Z; 0.5.3 built and checked; Restore granted Pro on the owner's phone 2026-11-12) | — |
| OT-24 | **Switch on purchase checks and refund checks together** (owner's choice, 2026-11-12): fix Vercel env `LUCENTO_PLAY_SERVICE_ACCOUNT_JSON` (KNOWN_ISSUES PB-2); add `LUCENTO_RTDN_PUSH_TOKEN` with the Pub/Sub topic, the push subscription and Play's real-time developer notifications; add `CRON_SECRET` (KNOWN_ISSUES PB-3); redeploy production; then Send test notification and Restore purchases (PLAY_CONSOLE_SETUP steps 6, 8 and 9) | **Done, working** (verified 2026-11-13, production read-only): the owner's monthly test purchase was recorded on their account and then marked `REVOKED` (22:46–22:53Z, also in `revoked_purchases`), and the purchase check answered for the refunded Lifetime (22:41Z). The service-account JSON was fixed by the owner on 2026-11-12 | — |
| OT-25 | **Retest 0.5.8 (vc 13) from internal testing**: (1) buying Lifetime after a refund (KNOWN_ISSUES PB-8). Open the plan page, tap Buy Lifetime, pay with a test card, and expect Play's sheet, not "You already own this item", then Pro Lifetime. (2) Voice in the composer in the Play build (PR #60). For later refund tests tick **Remove entitlement** in Play Console (PLAY_CONSOLE_SETUP "Refunding an order") | **Open**, 0.5.8 carries #65 and #60 · **2026-11-20:** moved to Mission Control › Tasks (write-up for 0.5.14) | The first real check that Google Play releases a refunded purchase when Lucento consumes it |
| OT-26 | **Check 0.5.9 (vc 14) from internal testing: the signed-out purchase warnings** (KNOWN_ISSUES PB-11): signed out, open the Lucento Plan page and expect the amber note above the plans ("You're not signed in. If you buy now…"). With a purchase made signed out still on the phone's Google Play, open Settings › Cloud sync (signed out) and expect the note above "Continue with Google". Then sign in with an account that holds a grant (Pro shows), sign out, and expect the free plan with no "your Lucento Pro has ended" notice, while a Pro purchase made with this phone's Google account stays (PB-12) | **Open**, ships in 0.5.9 · **2026-11-20:** moved to Mission Control › Tasks (write-up for 0.5.14) | Needs a release build (debug builds use the test store, which never makes a purchase without an account unless bought signed out) |
| OT-22 | **Security remediation (2026-11-10)**: work through `docs/security/OWNER_ACTIONS_REQUIRED.md` §1–§14 — Gemini paid tier (now OT-31, last before release), Confirm email, plan decision, then apply the four `20261111*` migrations (lucento-test → production), deploy the website branch `security/release-hardening`, internal-track purchase and refund checks | **Done** (2026-11-10): production migrated and verified, website #21 live, android #36/#38 merged. Its last two steps are in Mission Control › Tasks: the Gemini paid tier (OT-31) and switching test purchases off at launch (OT-44) | The release stays NOT APPROVED until §1, §2, §5/§6, §13 and §14 are done (`docs/security/REMEDIATION_REPORT.md`) |
| OT-27 | **Mission Control on lucento-test**: `lucento-mission-control/DEPLOYMENT.md` parts A (first switch pg_cron on and paste `docs/mission-control/LUCENTO_TEST_CATCH_UP.sql`: lucento-test lacked the 2026-11-10/13 migrations, so the first try stopped on `test_purchase`; then paste `docs/mission-control/APPLY_MISSION_CONTROL.sql`, verify with `VERIFY_MISSION_CONTROL.sql`, expose `mc_api`, admin login + `mc.admins` row, the two secrets `mc.rotate_ingest_secret('app')` and `('backup')`), C (Vercel project, Preview env = lucento-test) and D (first sign-in with TOTP, the grant/revoke phone check) | **Done 2026-11-15** (owner): parts A–D on lucento-test; sign-in with the authenticator, a grant and its revoke work. Console on `lucento-mission-control.vercel.app` (TEST) | The console replaces production SQL for grants, refunds and support; D is the first check of a GRANT row from Mission Control on a phone |
| OT-28 | **Mission Control on production**: the same part A on `lucento` after OT-27 looks right, then the domain `mission.lucentoapp.com` (CNAME at GoDaddy) | **Open**, after OT-27 · **2026-11-20:** moved to Mission Control › Tasks (write-up for 0.5.14) · **Done 2026-11-21:** the console runs on production at mission.lucentoapp.com, and the task list moved there | Part A changes one production constraint (`entitlements_grant_expires`, FD-V5) and adds the `mc` schemas and four pg_cron jobs |
| OT-29 | **Weekly encrypted backup**: DEPLOYMENT.md part B (age key on your PC, five secrets in the main-only GitHub environment `backup`, run the workflow once). Production on Supabase Free has no usable backups | **Open** · **2026-11-20:** moved to Mission Control › Tasks (write-up for 0.5.14) · **Done 2026-11-21:** the first run was green (19:27 Manila) | Limits a loss to a week (FD-V13) |
| OT-31 | **Gemini key on the paid tier — last step before the production release** (owner, 2026-11-15): `docs/security/OWNER_ACTIONS_REQUIRED.md` §1, about 12 minutes. Google now uses Prepay: buy $5 credit and switch on auto-reload with a monthly limit, or the key stops at $0. Then Claude removes the free-tier sentence (`LegalDocuments.GEMINI_DATA_USE`) from the app and /privacy for the release build | **Waiting**, on purpose: do it in the final days before P-day (expected 1–8 Dec) · **2026-11-20:** moved to Mission Control › Tasks (write-up for 0.5.14) | Release blocker (RELEASE_READINESS A3, audit F-05): on the free tier Google may use Ask Lucento's financial summaries and Smarter reading's messages to improve its products |
| OT-30 | **Mission Control integrations** (when wanted): Resend send key + webhook (part E), Play service account with financial view only (part F, FD-V10), Crashlytics BigQuery link with sessions (part G) | **Open**, optional · **2026-11-20:** moved to Mission Control › Tasks (write-up for 0.5.14) | Emails/quota, revenue amounts, crash data. Each page says "not connected" until then |
| OT-32 | **Try the microphone in Ask Lucento and the composer in 0.5.10 (vc 15) from internal testing**: Insights › Ask Lucento › microphone, say "How much did I spend this month?" and expect the answer without tapping Send; then in Add transactions say "Lunch 250, coffee 120" as before. Signed in with Pro, turn on Settings › Privacy & security › Smarter reading: the row and the dialog should warn that adding transactions gets slower, and the composer should say "Gemini is reading…" while it waits. Signed in on Free (a test account without Pro), the same switch can't be turned on and shows "Smarter reading is part of Lucento Pro…" with See Lucento Pro (from the build after 0.5.13: tapping the switch opens a dialog, "Smarter reading is part of Lucento Pro", with See Lucento Plan and Not now) | **Open**, ships in 0.5.10 · **2026-11-20:** moved to Mission Control › Tasks (write-up for 0.5.14) | The emulator couldn't turn speech into text, so no spoken words have gone through the shared microphone code yet (KNOWN_ISSUES FC-1) |
| OT-33 | **Decide: lock Smarter reading for Free in Settings?** A Free user could turn it on and then waited for the server's refusal on every message (KNOWN_ISSUES FC-2) | **Done** (owner, 2026-11-15: lock it); built on `feature/fast-capture-ask-voice` | Free first users are the ones who'd feel the slowdown |
| OT-34 | **Mission Control › Marketing on lucento-test**: `lucento-mission-control/DEPLOYMENT.md` part I, click by click: paste `docs/mission-control/APPLY_MARKETING.sql`, then `VERIFY_MARKETING.sql` (every column true); make the marketing key (`select mc.rotate_ingest_secret('marketing');`) and give it to Claude's tool on the PC (`node marketing/mc/mc.mjs setup --env TEST --url https://lucento-mission-control.vercel.app`); create the private Blob store `lucento-marketing-test` (Singapore, Production + Preview, read-write token unticked) and redeploy; check Settings › Integrations; then the phone check with the first pack (I6) | **Done** but the final check (2026-11-17): SQL, key, tool and Blob store set up; weeks 47 and 48 pushed to TEST · **2026-11-20:** moved to Mission Control › Tasks, and the phone check became a laptop check (owner: Mission Control is used on the laptop) | Until then Marketing says "isn't set up in this database yet" and the weekly packs stay on the Launch Board artifact. The week 48 go/no-go in Mission Control is Saturday 21 November, 18:00 Manila |
| OT-35 | **Upload 0.5.11 (vc 16) and re-check Play Console's edge-to-edge warnings**: upload `Downloads\lucento-0.5.11-vc16.aab` to Internal testing; when Play has processed it, open Dashboard › "For your next release" and see whether "Your app uses deprecated APIs or parameters for edge-to-edge" and "Edge-to-edge may not display for all users" are gone for release 16 (0.5.11). On the phone, glance at Home in light and dark: the bars should look exactly as before | **Done** (owner, 2026-11-19, on 0.5.14 vc 19): the two edge-to-edge warnings are gone | Play only re-scans a new upload. If the deprecated-API warning names release 16 again, tell Claude the classes it lists (KNOWN_ISSUES E2E-1 has the method). The second warning is general advice; if it alone remains, nothing in the app needs changing |
| OT-36 | **Try AI answers on by default, on Free and on Pro, in 0.5.12 (vc 17)** (`Downloads\lucento-0.5.12-vc17.aab`, internal testing): signed in with a Free test account, open Insights › Ask Lucento: it says "AI answers on · Gemini". Tap "Make me a plan to save more each month": a card "Your first AI question" says what is sent, and nothing is sent yet. Tap **Ask Gemini**: an answer comes, and the line under the status says "9 left this month". Ask again: no card. Turn the Gemini switch off, then on: the full consent appears first. On a Pro account the count says "… left today". The website's /privacy was published with this build (lucento-website PR #36, Privacy Policy 2026-11-17) | **Done** (owner, 2026-11-19, on 0.5.14 vc 19): AI answers on by default, the first-question card and the count work | The first real Gemini answer through the new card; debug builds have no AI proxy, so only a release build can show it. The website must not describe the new default before the app that has it is out |
| OT-37 | **Auto-posting for Marketing**: `lucento-mission-control/DEPLOYMENT.md` part J, click by click: paste `docs/mission-control/APPLY_AUTOPOST.sql`, then `VERIFY_AUTOPOST.sql`; run `select mc.autopost_setup('https://lucento-mission-control.vercel.app/api/autopost/tick');` once; create the Meta app (Facebook Pages and Instagram), the Google Cloud OAuth client (YouTube) and the TikTok developer app (Login Kit + Content Posting API, your account as a sandbox user), add their keys to Vercel and redeploy; in Settings › Auto-posting connect each, check each, then turn auto-posting on | **Open** (2026-11-17) · **2026-11-20:** moved to Mission Control › Tasks (write-up for 0.5.14) · **2026-11-21:** parts 1–8 done on TEST (all five accounts said Works); parts 9–10 wait until Marketing restarts after the Play launch, then a short setup on production | Until then approved posts are scheduled by hand as before. TikTok videos go to your drafts (TikTok lets an unaudited app post only privately); the group question stays by hand (no API since April 2024) |
| OT-38 | **Apply the tester round's database change: lucento-test first, then production.** 1. Open https://github.com/jerald23simagala/lucento-android/blob/feature/wallets-v14/docs/handover/apply-v14-wallet-kinds.sql (the same file is in `Downloads\lucento-v14-database.sql`; open it with Notepad instead if you like). 2. Click **Raw** (top right of the file), then press **Ctrl+A** and **Ctrl+C**. 3. Go to https://supabase.com/dashboard and click the **lucento-test** project. 4. In the left bar click **SQL Editor**, then **+ New query**. 5. Click inside the editor, press **Ctrl+V**, then click **Run** (bottom right). 6. A table with one row appears at the bottom: all five columns should say **true**. If any says false, or an error shows, stop and send Claude a screenshot. 7. Do steps 3–6 again in the production project, **lucento**. 8. Tell Claude "OT-38 done": Claude then merges PR #101 | **Done** (owner, 2026-11-18). Claude checked production read-only the same day: all four columns, both type lists, the new checks and the history record are there (lucento-test isn't visible from Claude's connection; the owner applied it first). #101 merged as `fd32c7b` | A build with investments, wallet kinds and icons, spending choices or scheduled transfers needs these columns; without them the server refuses those uploads and holds back the batch they're in (nothing is lost; it uploads once applied). Additive and safe to run twice; tested on a local Postgres |
| OT-39 | **Try the tester round on a phone** with 0.5.13 (vc 18): upload `Downloads\lucento-0.5.13-vc18.aab` to Internal testing as with 0.5.12, update the app on your phone from the Play Store, then: Home › Monthly budget › tap **(i)** beside Safe to spend: two figures, the smaller marked Shown. Tap **Choose spending wallets**: switch Savings on and off again; under Credit cards tap **Set amount**, turn on Count credit as spending money, enter an amount, Save. Wallets › add a wallet › Type: **Investment**, pick a kind and an icon. Scheduled › add › **Transfer** from your bank into it, then mark it done ("Transfer recorded"). Settings › Money › **Show cents** off: Home shows whole pesos. Make a transfer: From and To open the account picker. Then look at Home with the phone's largest text size | **Done** (owner, 2026-11-19, on 0.5.14 vc 19): all checks passed | The first look with real data on a real phone; the emulator screens use demo data |
| OT-41 | **Try the tester round's last parts and the Pro experience on a phone** with 0.5.14 (vc 19, carries #106–#110 and #112): upload `Downloads\lucento-0.5.14-vc19.aab` to Internal testing as with 0.5.13 and update the app from the Play Store. On the Free plan (a test account without Pro): set up a new ledger with 3 accounts and 2 cards (the add buttons go, a quiet line says "You can edit these any time in Wallets.", nothing mentions Pro); then Wallets › Add (a dialog), Add again (a short message at the bottom with Unlock); Insights › 6 months (your own months, figures hidden); Profile › tap Grove (Lucento turns green, "Trying"; closing the sheet turns it back). Scheduled › All schedules › Select: change a day, pause, delete. Turn on TalkBack once on the dialog and the message. Optional, last (it makes the account Pro): from Grove's note tap See Lucento Plan and test-buy Pro; Lucento turns green and stays green | **Done** (owner, 2026-11-19, on 0.5.14 vc 19): all checks passed | The emulator ran all of these (local captures); a phone checks gesture navigation, the keyboard and TalkBack |
| OT-40 | **Two choices about the redesigned Monthly budget card** (PR for `feature/budget-card-constraints`). 1. Bills: keep taking upcoming bills off both Budget remaining and Spendable wallets (Safe to spend takes the lower, so each bill counts once), or follow the brief's wallet formula, which leaves bills out of the wallets. 2. Order: keep overview, the two limits, then Safe to spend (your mockup), or put Safe to spend right after the overview | **Done** (owner, 2026-11-18): keep bills in both limits; keep the order, showing both limits' results with fewer words and lines that balance between the two columns (built on the same PR) | The brief asked for both the literal formula and "no double counting"; they disagree when the wallets are the lower limit (KNOWN_ISSUES BC-1). The design review found the answer below the fold on small phones |
| OT-42 | **Set up Mission Control › Tasks**, your to-do list in Mission Control (`lucento-mission-control/DEPLOYMENT.md` part K, click by click): paste `docs/mission-control/APPLY_TASKS.sql` (it carries auto-posting's database part too; auto-posting stays off), then `VERIFY_TASKS.sql`; make the tasks key with `select mc.rotate_ingest_secret('tasks');` and give it to Claude's tool (in lucento-studio: `node mission-control/tasks.mjs setup --env TEST --url https://lucento-mission-control.vercel.app`); tell Claude "Tasks key saved" | **Done 2026-11-21** (Manila): the owner pasted APPLY_TASKS.sql and VERIFY_TASKS.sql into lucento-test and saved the tasks key; Claude's tool accepted it (`tasks.mjs check`) and created the 18 tasks on the TEST console (14 to do, 4 waiting) | Every owner to-do now lives in Mission Control › Tasks with its full steps (OT-16, OT-25, OT-26, OT-28 to OT-32, OT-34, OT-37, OT-43 to OT-50); read them with `node mission-control/tasks.mjs status` in lucento-studio. This table is history |


## Launch week — follow-ups (2026-12-03, held 2026-12-06; PLAYBOOK §6, lucento-studio `marketing/weeks/2026-W50/chrome`)

- **Live 8 Dec; launch week Wed 9 – Mon 14 Dec:** Business Suite (18) and YouTube (6) moved, TikTok (6) uploaded, the
  film Public, the website badge live. Owner: mark Lucento live in Mission Control (OT-79). Claude, once the posts are
  out: pin the Page's film post and add Facebook's and Instagram's AI labels where offered.
- **Owner, by about Fri 11 Dec:** OT-37 parts 3 and 5, so Claude can send the 12 weeks (original dates, from 14 Dec)
  for approval (OT-81) before Mon 14.
- **History:** held 6 Dec (OT-83), moved to 14–19 Dec; the six TikToks were deleted in the app (OT-84).
- **Owner, before Mon 7 Dec 19:00 Manila (OT-84):** delete the six scheduled TikTok videos in the TikTok app (the web
  can't change "Your brand" posts); Claude then checks TikTok Studio shows none.
- **Sun 13 Dec, owner (OT-85):** go or hold. On go, Claude uploads the six TikTok videos for 14–19 Dec the same day; on
  hold, Claude moves everything again (`chrome/hold.txt`: reschedule, not Move to Drafts).
- **Claude, before the 12-week push:** re-date the 12-week plan to start Mon 21 Dec (owner agreed 6 Dec).
- **Launch day, owner → Claude (OT-79):** the owner says "Lucento is live"; Claude runs `chrome/launch-day-7-dec.txt`
  steps 1–8 (film Public, pin the Page's film post, AI labels on the two narrated posts where Facebook and Instagram
  offer them, links and bios, YouTube banner, Play search) and the owner marks Lucento live in Mission Control (step 9).
- **Claude, once MC-25 is fixed (OT-37 part 3) and before auto-posting is on:** withdraw week 50's 12 cards in Mission
  Control (`mc.mjs`, `withdrawn` + reason), since they are scheduled in the apps, so nothing posts twice.
- **Claude, weekly from about Thu 17 Dec:** schedule week 52 on in the apps the same way where Mission Control doesn't
  post (TikTok Studio schedules at most 10 days ahead, the group, Instagram carousels, the monthly how-to).

## 12-week content plan — follow-ups (2026-12-02, `docs/content-12-weeks`; lucento-studio `marketing/calendar`)

- **Owner:** approve the 12 packs in Mission Control › Marketing (owner task OT-81). Packs `2026-W51` … `2027-W09`, 105
  posts; they wait for OT-37's app-secret fix (MC-25) before their files can be recorded, like week 50.
- **Claude, after two weeks of numbers (from about 28 December):** the reaction test (PLAYBOOK §12): keep, widen or
  drop the stock-clip and mascot reactions; re-dating needs a re-push (a post's time is part of its content).
- **If the launch date moves:** each pack is tied to its ISO week (Fri before to Wed after); a slip past a week's
  Wednesday means withdraw + re-push into the next week's pack under new keys (marketing/README.md).
- **Next plan:** around 1 March, propose the next 12 weeks from the numbers (what beat the median).
- **Stock clips:** the MP4s are git-ignored; `node tools/reactions/fetch.mjs` (lucento-studio/video) downloads and trims
  them again from `clips.json` (Mixkit Free License, checked 2026-12-02).
- **Design review, 2 Dec (REJECT 3.3 → fixed the same day):** every close-up, crop and highlight now passes
  `python tools/shorts/boxcheck.py` (lucento-studio/video: fails a box with text in its outer 6 px, a highlight border
  over text, a sliced side, or a Page-picture highlight below frame y 1290); one mascot tier per short and only
  thriving/steady (T47); no kicker, number, "1/5" or "Swipe" on carousels and how-tos (DESIGN.md No Kicker Rule);
  T9/Safe to spend copy (S04-2 now "Me checking if I actually saved anything", S02-3 bills = rent, phone plan, internet);
  week 5 shows one net worth (the film set); the privacy carousel no longer shows the app's "your data stays on this
  phone" row; how-tos at -14 LUFS, two-row subtitles, 1280 x 720 thumbnails; every Play link carries utm_content=<post>.
- **Owner decisions from that review (not blocking):** (1) the lower mascot tiers (concerned, over plan) are now unused:
  say if any may come back; (2) the stock clips are Western talent for a Filipino audience: Pexels has Southeast Asian
  clips if the reaction test (PLAYBOOK §12) keeps stock clips; (3) whether the AI-made mascot art is cleared for paid ads
  (BRAND_BRIEF flags its provenance; organic posts only for now); (4) Mixkit's "sensitive use" terms for identifiable
  people looking distressed (clips 25575, 42270, 25592): fine for a feeling, never for a claim about the person; (5) check
  on a phone how TikTok's and Reels' top bar sits over the wordmark in the drafts.
- **App strings to rescope (T10):** Settings › Account & sync says "Off · your data stays on this phone"
  (`SettingsHub.kt`, the sync row's summary), and the sync sheet (`SettingsScreen.kt`) and Lucento Shared
  (`SharedSpaceScreen.kt`) say "your data stays on this phone until you…". Exchange rates are on by default and Google's
  billing and scanner diagnostics also leave the phone, so scope them, for example "your records stay on this phone".
- **Confirming review, 2 Dec (REJECT 3.8, narrow → fixed):** every round-one finding held; the one truth failure was T46
  in two clips (S07-2's woman held a phone: now Mixkit 51390, awake in bed; S02-2 showed the laptop's lid: now framed on
  her face). Also fixed: S08-2 casts the man as the viewer ("Me noticing someone reading my screen"), S07-4 says "your
  own records", the November and US-dollar demos say so in their captions, carousel alt texts lose their numbers.
  Studio `4fc403e`; all 12 weeks pass the Mission Control dry run. No third review (owner: stop at polish).
- **Logged, not fixed (polish):** night theme only (the app opens in Sunrise); "Your 2026, month by month" assumes a year
  of records; one-word last lines in some headlines and carousel points; "X, not Y" end lines and triads ("Snap it. Check
  it. Save it.") in a few captions; the how-tos run 85–110 s, not 3–4 min; week 7 mixes the CRO net worth (S07-3,
  ₱232,350.10) with the film set (S07-1 and the Page post); thin slivers of the next row at the bottom of a few crops
  (the Scheduled crops, S03 carousel 3–4) and S53 carousel 3 says "Top 5" over three rows; the "Demo data" pill covers
  part of the header on the S01 how-to's thumbnail; the S07 Page post's highlight ends mid-sentence (by design, before
  the app's debt tip); one frame of double outline at a mascot pose change; single-row carousel slides leave space.
  "No bank login. Ever." (S01-3, the KlaroPH post of week 8) promises the future: the owner's call.

## Tester round 2026-11-27 — money received or lent (`feature/loan-proceeds`)

Owner's choices (2026-11-27): a new loan's charges are spending on the loan, under a "Loan fees" category created
automatically; receivables get the mirror (Money lent, the account the money came from).

- **TR5-1 Phone check** after the release that carries this branch. Add a loan with Money received and charges. Check
  that the account rose by the proceeds, the loan owes the full amount, and its page shows Principal (or Borrowed) with
  nothing paid yet. Check that this month's spending rose by the charges, under Loan fees. Then add a receivable with
  Money lent and check that the account fell by it.
- **TR5-2 Money received on an existing loan (not built).** A top-up recorded later in the composer (a transfer out of
  the loan) counts as principal, but charges typed with it count as fees (KNOWN_ISSUES TR5-K2). A "Record money
  received" action on the loan's page could write both, linked, as the editor does at setup.
- **TR5-3 Money received in another currency (not built).** The account must be in the debt's currency for now
  (KNOWN_ISSUES TR5-K1).
- **TR5-4 Typing what arrived — BUILT (owner: "proceed", 2026-11-30).** Money received has two fields, Amount received
  and Charges: the person types whichever they know and the other is worked out from the amount owed.
- **TR5-5 Design follow-ups — BUILT (owner: "proceed", 2026-11-30).** (a) The loan page's Principal section says
  "+ adds to what you owe · − pays it down". (b) From 1.5× text a history row wraps: title and
  subtitle on up to two lines each, the amount under them (every screen that lists transactions). (c) Every bottom sheet
  stops below the status bar (`LucentoBottomSheet`), so a tall form no longer scrolls under the clock. (d) A card's
  footer figures go one per line when a label's word can't fit its column, an account page's two action cards stack
  from 1.5× text, and a card's type word ("BANK ACCOUNT") gives way to its icon alone when the name's longest word
  couldn't fit beside it, so nothing breaks mid-word. (e) On a tinted field the account's tile is drawn on the surface
  colour, so it stays visible. (f) A switch row's icon sits beside its title.

## Wide windows — follow-ups (2026-11-26, `feature/foldable-split`)

1. Done: the owner merged PR #158 (2026-11-26), and on 1 Dec 2026, with 0.5.21 (the first release with the split),
   uploaded the tablet screenshots (`docs/play/graphics/{global,ph}/tablet-*`) and the foldable screenshots
   (`foldable-*`) to both listings (Mission Control OT-69).
2. WW-1: keep the transaction editor's and transfer sheet's drafts across a fold or rotation.
3. Mark the open wallet in the card grid; consider `paneTitle` on the detail pane (WW-3).
4. An instrumented test on a wide window (forced size or a tablet AVD) for the split's navigation; CI's tour is a phone.
5. Real Galaxy Z Folds done for width (Samsung Remote Test Lab, 2026-11-27: Fold7 and Fold8, WW-5). Still to try: a
   real tablet, and the half-open posture.
6. Fixed on `docs/play-foldable-screenshots` (2026-11-26): Safe to spend's per-day line wrapped to "…for 23 / days" in
   a split's narrower panes; no-break spaces now keep "for 23 days" whole (`perDayCaption`, `PerDayCaptionTest`), so a
   narrow pane reads "$9.87 a day / for 23 days" and the phone still fits it on one line. The foldable screenshots and
   the tablet set, recaptured on the same branch, show the fix.
7. Tablet and foldable screenshots follow the phone set's demo month: they were captured with PR #154's `DemoMonth.kt`
   plus this branch's two renames (the card is "Credit card", and the $24 note that read "Uncategorised" over the row's
   "Uncategorized" label is "Gift wrap", 2026-11-27). Both merge with #154 without a conflict in `DemoMonth.kt`; #154
   already conflicts with main in `PLAY_STORE_SUBMISSION.md` (its Graphics row against the tablet and foldable rows
   below it): keep all three rows. When #154 merges, `capture_tablet.sh` and `capture_foldable.sh` on main need nothing
   else; if #154 changes the month again, recapture all three sets.
8. When the demo month next changes: the peso set's bills are the dollar ones ×10, so "Fibre internet ₱299.90" is far
   below Philippine fibre prices (critic, 2026-11-27); a per-currency amount would need `DemoMonth`'s `scale` to allow
   it. The launch film (lucento-studio `video`, 0.5.19 captures) still shows "Visa card" in its card fan and Scheduled;
   its next capture (`capture_marketing.sh`) shows "Credit card".
9. Polish left from the foldable screenshots' review (critic round 3, REVISE 3.7; owner, 27 Nov: polish only, no
   more rounds). Pick up at the next recapture:
   - Slot 3's Scheduled filter row shows a cut "h ▾" (scrolled to its end; at its start the third chip reads "Al").
     App fix: let chip rows scroll to the pane edge (padding inside the scroll), so the cut falls at the edge.
   - The 4:3 shots are 1024 dp wide; a Galaxy Z Fold in landscape is 829–860 dp (`wm density 500` gives 860 × 645).
   - The device sits at slightly different heights per slide (`render.mjs` places it under the copy); the 4:3
     frame's hinge marks run top to bottom; some bottom rows are cut mid-line.
   - The composer's "Type a transaction" placeholder is cut in a 390 dp pane.

## Help & feedback — follow-ups (2026-11-25, `feature/help-and-feedback`)

The closed test's report (Testers Community, 25 Nov) found no bugs and asked for a rating option, sharing and help in
Settings, a walkthrough and store keywords. Owner's choices: a small 0.5.20 before the production-access application
(OT-43, closed test ends Mon 30 Nov), the Rate row plus Play's rating card, **no walkthrough, checklist or tab hints**
(owner: "interested people will explore"), and a keyword-led short description. Details: docs/HELP_AND_FEEDBACK.md.

| # | Task | Priority | Notes |
|---|---|---|---|
| HF-1 | **Launch build:** flip `LucentoLinks.PLAY_LISTING_PUBLIC` (with the website's `playListed`): Share Lucento then sends the tagged Play link, and the rating card can be asked for | **Built 2026-12-01 as 0.5.22 (version code 27, #175)**, ahead of Google's approval (owner). Left: the owner adds it to internal testing (not the closed test), then to Production once approved; website PR #56 (`playListed`, Google's official badge, #48's tagged links) merges the day production is live. Owner tasks: OT-76 (internal testing), OT-77 (Production, waiting for OT-43) | One flag drives both; closed testers are never asked before it (TRUTH_RULES T25), so 0.5.22 and later never go to the closed test before launch |
| HF-2 | Regenerate the website's privacy text for version 2026-11-26 (`python tools/legal/export_legal.py ../lucento-website/src/data/legal.ts`) and deploy it with 0.5.20 | P1 | Website PR with the release |
| HF-3 | Paste the new short descriptions (both listings) in Play Console | P1 | Owner task in Mission Control; texts in docs/play/PLAY_STORE_SUBMISSION.md §4 |
| HF-4 | Draft PR #77 (Contact support form): rebase on this, so its Contact support page takes the email row's place in Help & feedback instead of a second "Help" section | P2 | Needs its database migrations and the owner's phone test, as before |
| HF-5 | After launch: check one tagged share link in Play Console › Conversion analysis (UTM source `app_share`), and the first rating cards on a phone installed from Play | P2 | Neither can be seen before the listing is public |

## Tester round 2026-11-24 — follow-ups (`feature/tester-round-2026-11-24`)

Owner's choices (2026-11-24): the Budget tab leads with Spent; "Into" is a field that opens the wallet picker; card
payments get "Skip this statement" (hidden and not set aside, Undo); every composer row shows its wallet.

- **TR4-1 Phone check** after the release that carries this branch: the Budget tab and Home read the same headline;
  skip a card statement from the bell and from Scheduled, check Safe to spend rises by its amount, then Undo; a message
  with rows for two wallets saves each row into its own wallet.
- **TR4-2 Skips are per phone** (KNOWN_ISSUES TR4-K1): a person with two phones, or a Shared Space partner, sees the
  reminder on the other phone. Syncing them would mean a `user_settings` column (a Supabase migration for the owner).
- **TR4-3 Backup encryption (asked, not built).** The JSON backup is plain JSON; Settings already warns "This file isn't
  encrypted…". Proposal: an optional password when exporting (AES-256-GCM, key from the password with a slow KDF), asked
  again on restore, with a clear "forget it and the file can't be opened" warning; CSV export stays plain.
- **TR4-4 Google Drive for offline users (asked, not built).** Export already uses Android's save screen, where Google
  Drive is one of the places to save, so a manual Drive copy works today. Quick win: one hint line under Export. An
  automatic Drive backup would be a new opt-in network path (Google authorisation for Drive's app-only files, a
  Privacy Policy and Data safety update, ideally with TR4-3's encryption): medium-sized, free to run.

## Assets aligned with 0.5.19 — follow-ups (2026-11-24, `marketing/assets-0.5.19`)

- ~~AS-1 Launch film on 0.5.19~~ **Built 2026-11-24 (branch `marketing/launch-film-0.5.19`), owner review next.** All
  screens re-captured from main `a866390` (0.5.19 + the tester round), crop boxes remapped, the bulk message's brand
  name replaced by "taxi" (T21). Narrated with ElevenLabs, voice Rianne (owner's pick over Laurel), "Lucento" said
  loo-SEN-toh (owner): the 30 s and 15 s cuts, and the 93 s film twice, narrated and music-led (owner: "a voiced over
  version too"); scripts in `docs/marketing/launch-film/VOICEOVER.md`. Eight films in `Downloads/lucento-launch-film/`.
  **AS-1a (owner):** watch them; when posting a narrated one, turn on the AI label (TikTok "AI-generated content",
  Instagram/Facebook "Label as made with AI").
- **AS-2 Owner uploads the Play graphics and texts** (Mission Control task): both listings' eight screenshots and feature
  graphic from `docs/play/graphics/{global,ph}/` (Milestones replaced Insights) and §4's texts.
- **AS-3 Owner pastes the Facebook Page's new Bio** from `docs/community/facebook/README.md` (Mission Control OT-65).
  On 26 Nov the long text was too big for Facebook's 255-character Bio, so it's now 246 characters and the website and
  email sit in Contact info.
- **AS-4 Claude pages:** the "Lucento" design-system page dates from 2026-10-23, before the five themes; bring its tokens
  and themes up to `core/designsystem/theme/`. ~~"Lucento Price Check" showed AI answers as Free 10 a month · Pro 50 a
  day~~ fixed 2026-11-24 (its features.csv re-uploaded; the repo source was fixed in this branch).
- **AS-5 Website #45** merges on the owner's word after the Vercel preview; then the share image is live.
- Parked by the owner until the Play launch (2026-11-21): the shorts, the Launch Board and Mission Control's posts. They
  reuse these captures when marketing restarts.

## Milestones — follow-ups (2026-11-23, `feature/milestones-budget-year`)

- ~~ML-N1 Owner look at the screenshots~~ **Done 2026-11-23:** the owner asked for the year on top (a month's recap
  moved to its own page), small medals on the Awards card, the title and year switcher on one line and a bulleted
  totals footer, then a release once CI passes.
- **ML-N2 Phone check in the next build**: Home › Quick links › Milestones; the Awards card opens the cabinet and an
  earned medal replays its ceremony; a square opens that month's recap page (on Free too); Home's check-in card opens
  the recap page; ‹ › steps to last year once there are records from it.

## Composer — on-device reading, next (2026-11-23, after `feature/composer-merchant-categories`)

- What's left between the phone and Gemini on the test notes is grammar, not categories:
  - Tagalog date words ("kahapon" = yesterday, "ngayon", "noong Lunes");
  - "paid 7000 to my credit card from payroll" / "binayaran ko … sa credit card" read as a card payment (a transfer);
  - a closing "paid with BPI card" / "bayad gamit …" applying to every row of the message, not only the last.
- Each is a deterministic rule with JVM tests, in `QuickEntryParser` / `BatchEntryParser`.

## AI allowance per month — follow-ups (2026-11-23, `feature/ai-allowance-monthly`)

- **Done 2026-11-23 (owner: "Switch now"):** Vercel production `GEMINI_MODEL=gemini-3.5-flash-lite`, redeployed
  (`dpl_4Z9YaRLsUJ9j9q3CcKePrz49Ujd2`, serving www.lucentoapp.com); `/api/ask` and `/api/interpret` answer
  `401 sign_in_required` without a token, as before.
- **Owner (OT-61 in Mission Control, owner chose "Now"):** paste `supabase/migrations/20261123120000_ai_allowance_monthly.sql`
  into production and `lucento-test`. Claude's Supabase connection reads but can't write (`execute_sql` was declined).
  The website wording is live: lucento-website #43 merged as `e5b7441` and deployed 2026-11-23. Then release the app
  build that carries this branch (0.5.18; KNOWN_ISSUES AI-5).
- **Next (owner: "Yes, build it next"):** on-device categories for typed and spoken messages from the merchant dictionaries and the
  person's own habits (today only scans use `MerchantDirectory` / `MerchantMemory`). Measured on the Gemini test's notes:
  the on-device reader got 31/45 on Taglish and 35/45 in English with every amount right; 7 of the 14 Taglish misses
  were categories left to choose. Gemini 3.5 Flash-Lite got 42/45.
- **Decided:** the Pro welcome deck no longer deals the Smarter reading card (owner, 2026-11-23; KNOWN_ISSUES AI-6).

## Security and anti-tampering plan (2026-11-23)

The plan (work in order, sizes, console steps) is in the private `lucento-studio` repository
(`docs/security/2026-11-23/IMPLEMENTATION_PLAN.md`), because this repository is public. Owner steps are in Mission
Control › Tasks.

## Monthly check-in, Progress, Follow Lucento — follow-ups (2026-11-23, `feature/month-close`)

- **MCI-N1 Phone test at a real turn of the month** (owner, on 0.5.17: Mission Control **OT-59**, 28 Nov – 7 Dec) (from the 28th to the 7th), with a budget at least two weeks old:
  the card appears; Plan December → the plan page → Done hides it and says "December is planned"; See November opens
  Progress on November; Not this month hides it, and on a second phone after a sync; a Partner's phone gets only the
  recap; the Budget tab steps into next month and back.
- **MCI-N2 Opt-in reminder** for the check-in, together with bill reminders: the app's first `POST_NOTIFICATIONS`
  (CI's release permission allow-list), a Settings switch, the Privacy Policy (local only), docs/QUALITY.md.
- **MCI-N3 A switch to turn the card off**, when backup schema 7 comes (a new field needs the next `BackupMigrations`
  step; older builds refuse newer files). Until then "Not this month" is the way.
- **MCI-N4 Labels for one-off amounts** ("Mia's birthday"): a new table, never new columns on `budgets` (the same rule as
  custom budget periods below).
- **MCI-N5 Done 2026-11-23:** the Facebook Page is facebook.com/lucentoapp (OT-60, checked in a browser).
  `LucentoLinks.FOLLOW` shows it as @lucentoapp, and lucento-website `src/data/site.ts` links it too.
- **MCI-N6 Custom budget periods** (below): the check-in then follows the period's start rather than the 1st.

## Settings that follow the account — follow-ups (2026-11-22, PR #130 merged as `96e6287` on 2026-11-23)

Tester feedback: sync restored the records but not the settings and customisations, "so restoring means setting up
again". Built: settings sync (`public.user_settings`, docs/SYNC.md "Settings") and backup v6 (docs/BACKUP.md), which adds
the colour theme and the other customisations the file lacked.

| # | Task | Priority | Notes |
|---|---|---|---|
| SS-1 | Apply `supabase/migrations/20261122090000_user_settings.sql` to **lucento-test** and **production** before the release that carries settings sync. **lucento-test: done 2026-11-23** (owner, OT-54; Claude checked it over REST: the table answers anon with 42501 "permission denied", a missing table answers 404 PGRST205). **Production: owner task OT-55** (created 2026-11-23). The owner asked Claude to apply it (2026-11-22, and again 2026-11-23), but the Supabase connector declined `apply_migration` both times: it wants a confirmation that doesn't reach the owner here. OT-55 is the same paste as OT-54 plus a history row under the repository's version (`20261122090000`, `created_by 'owner-sql-editor'`, as the v14 paste did). The paste and its eight-column check ran on PGlite on top of every earlier migration: all true, and pasting twice changes nothing. Once OT-55 is done, Claude runs the check below read-only through MCP and records it | P0 for that release | Until then the settings step is skipped every cycle on production: records sync as before and settings wait on the phone; nothing is lost. Re-running the file is safe |
| SS-2 | Regenerate the website's privacy text (`python tools/legal/export_legal.py ../lucento-website/src/data/legal.ts`) | **Done 2026-11-23** (owner: "Proceed"): lucento-website #38, merged `d44a281`, live (checked on www.lucentoapp.com: /privacy, / and /delete-account) | The policy of 2026-11-22 (sync also keeps settings; consents and the app lock stay per phone, docs/LEGAL.md). #38 also updates the home page's privacy row, the cloud sync FAQ and the deletion list, which say settings are only ever visible to their own account. Published early on purpose: the policy should be live before a build with settings sync reaches testers |
| SS-3 | Phone test on lucento-test after SS-1: customise phone A (theme, mode, modules, name, Show cents, Wallets view, default wallet) and sync; restore the account on phone B (all of them come back); change a setting on B and see it on A | P1 | JVM- and SQL-tested only (see CURRENT_STATUS). **Owner 2026-11-23: tests it on the next build**: 0.5.16, Mission Control **OT-57**, with SS-3 and SS-6 step by step. A Play build is a release build, so it syncs with production, which has the table since 2026-11-23 (OT-55, checked) |
| SS-4 | Release notes: "Your theme, features and other settings now come back when you restore, and stay the same on all your phones" | P2 | With the release. Also say backup files made by this version can't be restored on older versions |
| SS-5 | Owner, Play Console › Policy › App content › Data safety: add **App functionality** to Personal info › Name (the display name now syncs with the settings), as `docs/play/PLAY_STORE_SUBMISSION.md` §3.2 now reads | P0 for that release; **owner task OT-56** (created 2026-11-23, priority soon) | The policy text says it (version 2026-11-22); the form must too |
| SS-6 | Device QA, beyond SS-3: two phones that already synced, set up differently, both updated (neither restyles the other; a change made since reaches both); sign out and sign in as a different account (nothing of the first account arrives); sign out and back in to the same account with a change waiting (it goes up); Replace restore with sync on (the other phone matches the file); a Partner's phone (personal settings only) | P1 | The QA and architecture reviews' regression list (2026-11-22) |
| SS-7 | Owner decisions from the Pro-gate audit (2026-11-23): **LP-K16**, a backup file's own records skip the Free limits (restore is deliberately ungated, and a lapsed Pro user must keep their records); **LP-K18**, a Pro theme left on a phone by another account | **Decided 2026-11-23**: both stay as they are (restore unlimited; a chosen theme stays on the phone) | Neither comes from settings sync: the audit found no bypass in it, and its hardening is done (KNOWN_ISSUES SS-K9) |

SS-1 check (read-only):

```sql
select to_regclass('public.user_settings') is not null as table_exists,
  (select relrowsecurity from pg_class where oid = to_regclass('public.user_settings')) as rls_on,
  (select count(*) = 3 from pg_policies where schemaname = 'public' and tablename = 'user_settings') as three_policies,
  has_table_privilege('authenticated', 'public.user_settings', 'select, insert, update') as signed_in_can_sync,
  not has_table_privilege('authenticated', 'public.user_settings', 'delete') as no_deletes,
  not has_table_privilege('anon', 'public.user_settings', 'select') as anon_none,
  exists (select 1 from pg_trigger where tgname = 'trg_user_settings_write') as write_rule_on;
  -- On production also (OT-55's eighth column):
  -- exists (select 1 from supabase_migrations.schema_migrations where version = '20261122090000') as recorded;
```

## Lucento Scan — follow-ups (2026-11-22, `feature/scan-document-intelligence`)

| # | Task | Why |
|---|---|---|
| SC-N1 | **Consented photo corpus**: the owner and testers photograph ≥ 40 real receipts, bills and statements (kept off the repository, ground truth written once); run the benchmark on it | The text corpus can't show glare, creases or OCR misreads; phase 1's gate |
| SC-N2 | **Phone test** (owner, Mission Control OT-53 on 0.5.15 vc 20): Scan pages on paper (one receipt, three receipts, a 2-page statement), Take a photo, Choose images, Import a PDF (an e-statement, a locked one); "Add anyway"; the reconciliation panel at 100 % and 200 % font; a phone without Google Play services or with < 2 GB RAM | SC-4, SC-9. **Done by the owner 2026-11-23** (OT-53 marked done, no problems noted); a phone without Play services or with < 2 GB RAM is still untried |
| SC-N3 | **Website privacy page** (lucento-website): add the "Scanning documents" lines (ML Kit diagnostics, the scanner's Play services download, PDFs and their passwords) to match `LegalDocuments.kt`; Play Data safety: declare ML Kit's diagnostics if not already | CLAUDE.md: every send path listed wherever the policy is summarised. **Website: lucento-website #39** (2026-11-23, with 0.5.16: `legal.ts` version 2026-11-23, a Scanning row in the homepage privacy sheet, the offline FAQs). **Still open before production:** Play Data safety for ML Kit's diagnostics |
| SC-N4 | Owner decision: CJK photo OCR (bundle ML Kit's Japanese/Korean/Chinese models, or download via Play services) | SC-2 |
| SC-N5 | Phase 4 decision (AI reading of hard photos through the Gemini proxy, paid tier, own consent; Pro or allowance) | Audit capability 4; not built |
| SC-N6 | Grow the merchant dictionaries from the photo corpus and tester reports (data only, bump the file's `version`) | SC-7 |

## Regional prices — follow-ups (2026-11-21, `feature/regional-pricing`)

| # | Task | Priority | Notes |
|---|---|---|---|
| RP-1 | Owner: untick **Manage store presence** on `lucento-play-billing` (Mission Control › Tasks **OT-52**); then confirm `pricing.mjs plan` gets 403 and purchase checks still read | P1 | The key also lives in Vercel for purchase checks, so it shouldn't keep price and listing powers |
| RP-2 | lucento-website: say that the prices shown are the Philippine ones and that Google Play shows the price for each country (`src/data/plans.ts`, `Pricing.astro`) | P2 | A US visitor now pays $3.99, not the peso equivalent |
| RP-3 | Re-run `node tools/play-pricing/pricing.mjs plan` every six months (next by May 2027), and whenever a currency moves more than about 10 % (TRY, ARS, EGP, NGN). Apply after the owner approves, then commit the new `REGIONAL_PRICES.md` and history | P3 | Needs RP-1's permission again for the run |
| RP-4 | Watch the Lifetime-to-yearly mix after launch. Lifetime was lowered to ₱2,490 / $59.99 on 2026-11-21, which is about 2 × yearly, so a shift to Lifetime is expected. The founder price was dropped the same day. Any further change is the owner's call | P3 | Pro sits at the top of the no-bank-connection range; the store listing should lead with AI answers, sentence and voice entry, and debt interest (`COMPETITOR_PRICING_2026-11.md`) |

## Pro experience — follow-ups (2026-11-19, `feature/pro-repeat-taps-previews`)

- On a phone, Free plan: a wall met twice (the dialog, then the message with Unlock) on Wallets, in the wallet editor,
  on Lucento Shared with the email field focused (the keyboard should close first) and in Ask past the allowance;
  Insights 6 and 12 months (the preview, then buying from it lands on that period); trying Grove, picking Sunrise
  mid-trial (no flash), closing the sheet; TalkBack on the message, the preview and the try-on note.
- Compose UI tests: `ProWallDialog` first tap and repeat (one `onDismiss`, Unlock calls `open`), the message landing in
  the open sheet, the theme trial ending with the sheet, the preview's semantics (one description, no digits).
- Decided by the owner (2026-11-19): drafts stay as they are (the form closes on the way to the plan page); a tried
  theme bought from its note is applied once Pro arrives; "See Lucento Plan" is the one label; "Unlock" stays (built in
  `feature/owner-calls-2026-11-19`). Still to do: a 130 % capture set and a 360 dp set at 100 %.

## Free limits and the Pro dialog — follow-ups (2026-11-19, `feature/free-limits-pro-dialog`)

- On a phone, Free plan: the guided setup at 3 accounts and 2 cards or loans (no add options, the quiet line, nothing
  about Pro), then Wallets › Add (the type sheet), Debts › Add, Goals › Add, Insights 6 months, Save as PDF and a Pro
  theme (one dialog each), See Lucento Plan from inside the wallet editor, and TalkBack on the dialog.
- Emulator tests for what JVM can't reach: Sync now and Lucento Shared create / send when locked, Smarter reading on, and
  "Not now" keeping what was typed in the editor. FL-1's hardening with a recreation test.
- At 200 % on a 360 dp phone the wallet editor's live card truncates its name and currency (FL-5, older than this change).
- Older layout seen by the critic (FL-6): status-bar padding on the New wallet sheet's header, Skip once a setup step
  has entries, tappable setup rows, the goal sheet's Name label.
- Decided by the owner (2026-11-19): setup's line is "You can edit these any time in Wallets." (it promises nothing).
  Still open (design opinion): start-aligned dialog bodies longer than two lines and centred buttons (shared
  `ConfirmDialog`).

## Scheduled bulk edit — follow-ups (2026-11-19, `feature/scheduled-bulk-edit`)

- A Compose UI test for Select mode: Select all and its partial state, the action bar's states, Back and Done leaving
  it, a filter pruning the selection, the "Adjust existing" preselect, and restoring after Android ends the app.
- Device: TalkBack through Select mode (rows are checkboxes, day cells a radio group, "N selected" and the duplicate
  warning are announced), a Partner's phone (no Select pill, no long press), "Don't keep activities" with a sheet and
  the delete dialog open, and a second phone receiving a bulk change and a bulk delete (dirty flags and tombstones).
- A phone frame check (`dumpsys gfxinfo`, Select all over about 40 plans › Change day › apply, and once with about 10
  weekly plans ending in two years, the preview's costliest path): the emulator can only compare screens with each
  other (its GPU path makes every screen read janky).
- On a phone: the confirmation's check and its 1.3 s hold after a bulk change, Change amount with the keyboard up, and
  one recorded entry into Scheduled (the one-frame empty state the critic caught is fixed in code, not re-recorded).
- Design critic P3s left (APPROVE 4.1, round 4): rows jump when the list re-sorts after a change (the rows sit in one
  lazy item, so `animateItem()` needs them split into items); in the Save check, Cancel reads stronger than Add
  another (shared `ConfirmDialog` styling); the pale "Adjust existing" button on the amber warning.
- Decided by the owner (2026-11-19): an earlier day makes this month's date overdue, as built. If testers ask: Change
  amount by +/−/% instead of one amount.

## Monthly budget card — follow-ups (2026-11-18, `feature/budget-card-constraints`)

- To watch: colour a category by the percentage it shows, or show the percentage rounded down, with a JVM test
  (159.90 of 200.00); see BC-5. Count today once between "days elapsed" and the days left.
- A Compose UI test for the panel: stacking at 280dp and 130 %, the click labels, "—", Hide amounts.
- Device: a Partner's phone (the wallets column opens the explanation), a TalkBack pass, a window 600dp or wider (the
  verdict side by side). Since 2026-11-23 (tester: the sentence dropped under the amount and left the right side empty;
  owner chose "Sentence beside the amount") phones put it beside the amount too, whenever it fits there in 4 lines at
  normal text; checked on API 35 at 360, 393 and 411 dp and at 130 % (stacked), screenshots in the main checkout's
  `artifacts/safe-to-spend-2026-11-23/`. Owner review of the screenshots (2026-11-23): the amount about 10 % smaller (`AmountStyles.hero`, 32 sp), both sides
  top-aligned, and an information icon instead of the check while there is something to spend (it invites the tap for
  the details; a warning icon at zero), on every layout; re-checked on API 35 at 360 and 411 dp, light and dark. Still to
  do: TalkBack on the phone layout (the semantics are unchanged).
- `DailyFigure.SafePerDay` / `NothingLeft` now only feed `BudgetDailyFigureTest`: fold those checks into
  `budgetSafeToSpend` and keep `DailyFigure` for a finished month's average.

## Tester round — follow-ups (2026-11-17, PRs #98–#101)

- **#101 merged** (`fd32c7b`, 2026-11-18) after OT-38 and a green CI. The next release build carries Room v14; both
  Supabase projects already have the columns it needs.
- **Older phones (KNOWN_ISSUES TR-2).** Before a public release, consider a server guard that refuses changing a stored
  INVESTMENT or RECEIVABLE wallet to another type from a write without a base revision. Also consider a one-time
  re-pull after an app update that knows new types, so a "Restored account" placeholder heals itself.
- **Owner calls raised by the design review:** whether Safe to spend at 0 should say how big the shortfall is (the
  owner decided on 2026-11-03 not to show it), and whether to keep five tile colours or use one tone, as Mono does.
- **Card networks** (below, tester round 3) now need Room **v15**: v14 is the tester round's.

## Custom budget periods — future Pro feature, after launch (owner, 2026-11-16)

Budgets by payday cycle, week, two weeks, half-month or a named period, as a Pro feature (`docs/MONETIZATION.md` §3
lists "custom periods" as Planned). **Not in the launch scope:** Lucento launches with calendar-month budgets as they
are. A read-only audit on 2026-11-16 (`origin/main` `ef816c6`; private report
https://claude.ai/artifact/1xgQTq65RzqaSgDQ2JM88C) found nothing that has to be prepared in code: transactions carry
only a calendar date and no budget link, no SQL query filters by date, the budget math is pure and centralised in
`BudgetPlanner`, each screen keeps its own month, and Pro gating has a ready pattern (Insights' 6/12-month lock).
Estimated complexity **Medium**: Low–Medium for a monthly cycle with a custom start day ("my month starts on the
25th"), Medium–High for weekly, biweekly, semi-monthly (15th and month end) or arbitrary periods.

**Rules any implementation must follow:**
1. **New tables only, never period columns on `budgets`.** Older app versions decode sync rows with
   `ignoreUnknownKeys` and nothing can force an update, so an older phone would read such a row as an "every month"
   amount, and `SyncRepository.mergeDuplicateBudgets` (grouped by category, currency, `month`, `effective_from`)
   would delete it. From any phone on the owner's account that deletion syncs everywhere. Older phones never pull
   tables they don't know. (The v10 lifecycle columns went onto `budgets` before launch; don't repeat that pattern.)
2. **Existing `"yyyy-MM"` rows always mean calendar months.** Seed a custom cycle's amounts by copying the monthly
   ones; reinterpreting old rows would move past budgets onto other dates.
3. **Cycle definitions are effective-dated**, like `effective_from`. Nothing is snapshotted, so a rule applied without
   a start date rewrites every past period. Define the switch-over stub (moving to a 25th start mid-month leaves
   1–24 Nov) and the month-end anchor for day-N cycles (`RecurringMath`: Jan 31 → Feb 28 → Mar 31).
4. **One contiguous cycle per ledger.** Overlapping named budgets (a holiday budget) are a separate, later concept,
   never added to the cycle's figures.
5. **No implicit proration** between period lengths: amounts are entered per period type.
6. **The cycle setting needs its own synced table:** `ledger_settings` is insert-only (it locks the main currency).

**Owner decisions when it is scheduled** (ask as options): which cycles ship first (recommended: the monthly start
day); which screens follow the budget period (recommended: Budget; Home's budget card, pace and Safe to spend; the
widget; Ask Lucento's budget facts and "Budget vs actual". Insights, Wallets, net flow, "Where it went" and
Transactions stay on calendar months); the rule that replaces "a month's spending is one figure"
(`MonthSpendingReconciliationTest`; proposed: the same date range gives the same figure, with a "This budget period"
preset in Transactions); lapse behaviour (recommended, per MONETIZATION §6.3: an active cycle keeps running, only
creating or changing a cycle is locked); what a Partner sees.

**Outline:** pure domain first (`BudgetPeriod`, an effective-dated `BudgetCycle`; period versions of
`BudgetPlanner.plan`/`burn` and `CashflowCalculator.safeToSpend`, keeping the `YearMonth` versions as wrappers so
every caller and test still passes) → Room tables with a migration test → backup schema bump → Supabase migration
(owner writes, Partner reads, grants, LWW and stamp triggers, CHECKs, the cloud write gate, quotas, account deletion,
Mission Control) and `PulledRowRules` → `ProFeature.CUSTOM_BUDGET_PERIODS(LOCAL_PRO)` with a `ProGates` rule → screens
and copy (about 170 month-worded phrases) → "same range, same figure" tests, boundary months and a mixed-version pair
of phones.

## Mission Control › Marketing approvals — follow-ups (2026-11-16)

Built on `feature/mc-marketing` (database, this repository) and `lucento-mission-control` `feature/marketing` (console);
Claude's tool is in `lucento-studio` (`marketing/mc`, `6edd819`). Contract: `docs/mission-control/v1/MARKETING_APPROVALS.md`.

- **Owner:** OT-34 (part I on lucento-test), then the phone check with the first pack; week 48 go/no-go Sat 21 Nov
  18:00 Manila. Production comes with OT-28 (the marketing SQL folds into the regenerated `APPLY_MISSION_CONTROL.sql`; a
  second store `lucento-marketing-production`; `setup --env PRODUCTION … --default`).
- **Owner decisions (2026-11-16, after three critic rounds):** merge to TEST now; a 'coming soon' post after launch
  can still be approved ("Approve anyway"), scheduling waits for a launch version; keep the phone order (media, then
  texts and decisions); no scheduled checker: the owner pastes "Check Mission Control marketing requests" into Claude
  (the page shows when Claude last checked, with a Copy button; KNOWN_ISSUES MC-11).
- **First real TEST push:** confirm the Blob API takes the tool's streamed uploads (KNOWN_ISSUES MC-9), then that a
  video seeks and Download saves on the phone (DEPLOYMENT I6).
- **Design:** critic round 1 REJECT 2.9 (studio `critic/reports/2026-11-16-mission-control-marketing-r1.md`); fixed:
  typed input kept on a refusal, "Saved for Claude" instead of "Sent", "Scheduled in" (every app ticked), filters
  (Needs you · With Claude · Done · All) with settled posts folded to one row, the week pinned in the address, urgency
  on the card, launch switch below the posts, Overview capped at three marketing lines, two columns from 1024 px.
  Round 2 REJECT 3.2 (gate 6: a duplicate React key, fixed; and a WebKit hydration warning that turned out to come from
  the QA tool's screenshots, MC-8, fixed in the studio). Round 3 **REVISE 3.3, all gates pass**
  (`…-r3.md`); its launch-day findings were fixed after it: no scheduling a 'coming soon' post after launch (database
  `launch_version_needed`), the one-tap launch request keeps its answer and counts with Claude, "I posted it" is
  recorded as posted by hand (`posted_late`), undoing the launch can cancel those requests. Three rounds without
  APPROVE: escalated to the owner (design loop rule).
- **Left after round 3:** the summary's detail behind "More" (optional polish); Safari and TalkBack checks on a real
  device. Decision buttons above the media on phones: the owner kept the current order (2026-11-16).
- **Truth rules in words:** the T-codes in Claude's truth lines have no plain-language list anywhere (MC-10); the card
  shows the pass/fail chip and keeps the codes under "What Claude checked".

## Mission Control V1 — follow-ups (2026-11-15)

- ~~Run the local stack end to end~~ **Done 2026-11-15** (CURRENT_STATUS): 6 Playwright tests, a 72-screen tour per
  privacy state; then the UI pass below ran on it.
- **Console UI pass** (owner: "I need better UI/UX", 2026-11-15): merged as console PR #7 (`df195fe`), live on TEST.
  Owner choices the same day: Needs attention strip first on Overview, ticket pages message first, keep IBM Plex
  (merged as lucento-mission-control #8, `998420f`, live on TEST: three critic rounds, REVISE 3.4 last, the owner took
  it with the P1/P2 fixes; studio `critic/reports/2026-11-15-mission-control-p2-r3b.md` lists the polish left). Left from critic round 3 (studio
  `critic/reports/2026-11-15-mission-control-r3.md`): stat values misalign when a label wraps at 130 % text, the Custom
  date panel ignores Esc and outside clicks, several action panels can be open at once, the translucent sticky header,
  "16 accounts" vs "Registered 14" without a breakdown.
- **API fields the console needs** (a new migration, then the owner pastes it): refunds with the account they belong to
  (today only purchases in the recent 25 are named), the order date for Recent purchases (today the link date), the
  latest purchase and refund state in a ticket's customer panel, and the revoke date on entitlement rows.
- **Subscription renewals in Revenue**: Lucento stores only each purchase's first order id. Before the first monthly
  renewals (about a month after launch), have the website record each renewal's `latestSuccessfulOrderId` when it
  re-verifies a subscription (verify.ts / rtdn.ts), so the daily sweep can fetch its amount.
- **Android release with Contact support** (roadmap 4.6, FD-V4/V7/V15): **built**, draft PR #77
  (`feature/contact-support`, worktree `../lucento-contact-support`): in-app form, offline queue, daily `report_client`,
  Privacy Policy 2026-11-15, the complimentary-Lifetime display (M5). Unit tests and lint green locally; no phone test
  yet. Order: OT-27 (migrations on lucento-test), then the PR's owner test, then merge and release. The same day the
  release goes live, regenerate the website's /privacy (`python tools/legal/export_legal.py
  ../lucento-website/src/data/legal.ts`) and deploy it. Only after both are live: Settings › Extended data on, then
  Records view on (DEPLOYMENT.md H; KNOWN_ISSUES MC-7).
- ~~Owner confirmations for the privacy policy wording~~ **Done 2026-11-15**: the owner kept both (support requests
  deleted with the account and 12 months after their last message; backups kept 28 days; KNOWN_ISSUES MC-3).
## Home-screen widgets — follow-ups (2026-11-12, `feature/home-widgets`)

- Merged as `50727be` (PR #57, 2026-11-13); not released yet. Next, a device pass on Android 12+ (the S8 runs Android 9:
  square corners, no picker preview) covering rounded corners, the preview layout and the launcher's day/night switch.
- TalkBack pass on both widgets ("Add a transaction", "Scan a receipt", "Speak a transaction", the body's summary).
- Parked by the owner (2026-11-12): Quick Settings tile, type-and-save notification, Share to Lucento. Their mockups are
  on the "Lucento Quick Add" canvas.
- Optional: a critic round on real widget captures (design-review-loop). The mockup rounds stopped at r2 REVISE when
  the scope changed.

## Pro welcome: an unboxing reveal replaces the spotlight tour (owner, 2026-11-12)

The tour's buttons were found dead on real phones (KNOWN_ISSUES PW-1). The owner chose to retire the spotlight tour,
keeping the excitement of the upgrade and the badge award. The fix on `fix/pro-tour-real-taps` is committed locally and
**held**: it ships with the reveal in one release (owner's choice). Nothing is pushed until then.

**Status (2026-11-12):** steps 1–3 are built on `feature/pro-reveal`, which is local and not pushed. The owner
picked "Deck, unwrapped" with "Scenes" art.

Critic round 3 on the app's captures returned REJECT, 3.1. Two gates failed: the dark plan title, and the controls at
200 % text. Every P0 and P1 is fixed and re-captured (studio `critic/reports/2026-11-12-pro-reveal-r3*`,
`qa/out/reveal-app-r3/`). Three rounds without APPROVE end the loop, so it is with the owner.

**Owner (2026-11-12):** "PR + review together".
- Push and open the PR as release 0.5.5 (version code 10): #55's refund guards, the PW-1 fix and the reveal.
- A fresh critic runs round 4 while CI runs.
- Merge only if CI passes and round 4 finds no hard-gate failure, then the AAB built from main goes to Downloads for
  internal testing.
- Also decided: keep the "AI adviser" name and the medal's rosette. The solid stage and ten cards one at a time stay
  (the prototype pick).

Round 4: REVISE 3.4, with no hard gate failing. Its two P1s (the brand name broken across lines; the service cards'
conditions hidden at large text) and most P2/P3s are fixed in `a1c994e`. They are re-captured from one APK in studio
`qa/out/reveal-app-r4/` (with `BUILD.txt`).

**Shipped to main (2026-11-13):** PR #56 merged as `51fac6b`, main CI green; the 0.5.5 (vc 10) AAB went to the owner's
Downloads for internal testing.

Next:
- (a) done: merged, AAB delivered;
- (b) on the Galaxy S8 from internal testing, check:
  - TalkBack: Next three times, then Previous once; one announcement per card;
  - how dense the haptics feel;
  - the swipe;
  - large text, where Android 14+ scales differently from API 28;
- (c) done: the owner's calls from round 3 (see above).

## Pro perk cards: new art (owner, 2026-11-13, `design/perk-card-art`)

The owner wasn't satisfied with the cards' drawn "Scenes" art and asked for better images. Three AI-generated
directions (painterly, 3D miniature worlds, gilded engraving; critic r1: REVISE / REJECT, studio
`critic/reports/2026-11-13-perk-art-directions-r1*`) were set aside; a flat hand-drawn 2D set with people followed, and
the owner then asked: "Too many people. Reimagine, make it simpler but we can add our mascot to make it livelier."

Then: "add subtle doodles in the background instead of plain blue … reduce empty blue spaces as much as possible …
after that I am good." Built on the branch: each card's art band is CardBlue with faint code-drawn doodles, one
soft-3D prop cut out of its ground, and `LucentoMascot` stepping a little in front of it in a pose per card
(`PerkArt.kt`); ten props generated with GPT Image 2.5 (`docs/design/illustrations/perks/`, exported by
`tools/illustrations/export_perk_art.py`, 425 KB with thumbnails); the deck decodes the next card's prop ahead of its
turn; the collection rows show each card's prop. Shown to the owner: artifact "Lucento Pro Cards".

Shipping (owner: "PR + review, merge when green"): PR #59, release 0.5.6 (vc 11). Critic app r1 REJECT (doodles under
the words in dark: fixed), r2 REVISE 3.45 with no hard gate; the owner then chose a **same-size art window** (the band
at most 0.55 of the card's width, which the pair fills: 12–20 % empty, measured). Also from r2: the pair stays
together at every band shape, room for the hop, each prop's shape read before it decodes, new props for cards 3 (a
microphone) and 5 (an hourglass), and the cheer kept for the award. Next:
- (a) done: critic r3 REVISE 3.45 with no hard gate, CI green; merged as `af4aae4` (2026-11-13) and the 0.5.6
  (vc 11) AAB went to the owner's Downloads;
- (a2) owner chose "Polish only" from r3 (`design/perk-card-polish`): one short float per card, doodles kept off
  the pair, card 7 without its sparkle, the hand on the prop only when pointing. Not chosen: one window per deck with
  copy trims, plain card under short cards, the dark band colour;
- (a3) from the polish checks (critic polish r1 REVISE 3.6, r2 REVISE 3.7, no hard gate): doodles fill the free blue
  around the pair again; the gap beside a standing mascot is set from the prop's own edge (`PerkPropEdges.kt`); a
  leaving card's mascot holds still; going back never blends two poses (each card face keyed by its card);
- (a4) polish r3 REVISE 3.6, no hard gate; merged as #62 `f7fbaf6` (2026-11-13, main CI green) and ships in 0.5.7
  (vc 12, PR #64). Its fixes: the next card is in place under a leaving card at once and a swiped card leaves from
  where it was let go; each card's own scroll position; balanced last lines. Large text
  re-captured (130 % light/dark, 150 %, 200 %) after the emulator's System UI froze on text-size changes (capture
  with a settle step: studio scratch `capture_lt.sh` logic). The owner's calls (OT-48, 2026-11-22: "1 A, 2 B, 3 A,
  4 B"; on the phone the hop, swipe, doodles and props were fine): doodles stay as they are; wide pairs are centred and
  the glow's faint outer edge may be cut; "AI answers" and "AI adviser" both stay; card 7's chip says "Pro allowance
  until" (both built on `feature/pro-cards-owner-calls`). The one art window for the deck was passed on earlier;
- (b) on a phone: done by the owner in OT-48 (the hop, the doodles in a dim room, the props' sharpness);
- (c) later, if wanted: show the art at 200 % when there is room (today it gives way at 175 %).

1. Design, through the studio loop: three reveal styles as tappable prototypes, scored by the design critic. The owner
   picks one.
2. Build the pick in `feature/pro/welcome/`. Pro's perks flip open one by one as cards, each saying where it lives,
   then the award (`ProMedalCeremony`) and the badge flight. It uses the same perks and copy as the tour's stops
   (`ProWelcome.stops`, `ProWelcomeCopy.stop`), and the Pro page replays it. Retire `ProTourStopOverlay`, the curtain's
   auto-advance and the screens' spotlight targets; the badge flight keeps the profile picture's.
3. Finger-tap tests for the reveal (the shared `Finger` helper), ScreenshotTourTest frames, and docs (MONETIZATION
   §6.5, CUSTOMER_COPY). Then one release with the fix.

## Tester round 3 — follow-ups (2026-11-11, `feature/tester-round-3`)

- **Second pass done (owner comments 1–5)**: reports moved to Insights under Ask Lucento with the shared, restyled
  report sheet; a new wallet statement (Insights and each wallet's page); a quieter income and expenses summary;
  Transfer + Withdrawal stacked beside Adjust; cards and loans get Record payment (From wallet / External payment);
  "What for" required; the bank's card logo on gallery faces.
- **Decided 2026-11-11 (owner)**: Withdrawal stays on cash, bank, e-wallet and savings — not "Other asset" wallets
  (valued by hand, no movements) or receivables. Since the tester round (2026-11-17) investments allow it too.

- **Item 3 visual polish done** (owner chose "visual polish only for now", 2026-11-11): `drawCardFinish` (light, sheen, glass edge) on every wallet face, a soft day-theme shadow, a smaller type pill in the gallery.
- **Later, card networks**: a second PR. Needs a wallet `card_network` column (Room v15 + migration test,
  Supabase migration applied to production *before* the app that writes it, PulledRowRules, backup). Logos from
  `lucento-bank-assets/Global-Banking-Assets/card-networks` (Visa, Mastercard, JCB, Amex, Discover, UnionPay; owner
  accepted trademark use 2026-11-01). **No BancNet logo in the library**: the owner supplies an official file or it
  shows as text. Don't copy another app's card designs (the tester's reference is a mood, not a template).
- **Website**: `src/data/plans.ts` still lists "What your net worth is made of" as Pro, and `index.astro` mentions it;
  update both to the new Insights (donut, net worth over time) when this merges.
- **Play listing public**: done in 0.5.22, the launch build (HF-1): "Share Lucento" sends the Play link (tagged since
  0.5.20) and the rating card can be asked for.
- Ask Lucento PDFs print the website and Community links as text (PdfDocument can't add link annotations); viewers
  auto-link them.

## Onboarding "Sunrise Path" — follow-ups (2026-11-08, `feature/onboarding-sunrise-path`, committed `221983f`)

| # | Task | Priority | Notes |
|---|---|---|---|
| SP-1 | Owner review on a phone; commit awards and onboarding as separate commits/PRs (only `GuideScreen.kt` is touched by both) | High | Needs owner authorisation to commit |
| SP-2 | TalkBack pass: rail sentence ("Step 1 of 3, Personalize. Screen 2 of 5."), chips as checkboxes, "Remove <name>" buttons, summary tiles' "Change …" labels | Medium | Semantics written, not heard on a device |
| SP-3 | Restyle the shared `EmailAccountForm` (labels above fields, live checks) to match mockup 03 | Low | Shared with Settings › Cloud sync, so left as is |
| SP-4 | Check 320dp width and API 36; the tour's light run in CI | Medium | Verified on API 28 1080×1920 only |

## Awards ceremony — follow-ups (2026-11-08, `feature/awards-ceremony`, uncommitted)

| # | Task | Priority | Notes |
|---|---|---|---|
| AW-1 | Owner review of the medals, cabinet and ceremony; commit + PR so CI runs the tour (new `07a`/`07b`) | High | Evidence in `artifacts/awards-ceremony/` |
| AW-2 | TalkBack pass: ceremony pane title, medal description, cabinet cells ("Replay the award") | Medium | Semantics written, not heard on a device |
| AW-3 | Decide whether a reached goal and a kept month's budget also get a (lighter) ceremony instead of the toast | Low | Product call; they still use `ConfirmationHost` |
| AW-4 | Check motion pacing on a real phone or the API 36 AVD; the API 28 AVD ran the animations about 3–4× slow | Medium | The card is complete from the first frame, so slowness never shows an empty stage |

## Lucento Pro — Phases 2–5 (2026-11-06, `feature/lucento-pro-architecture`; plan in `docs/MONETIZATION.md` §11)

| # | Task | Priority | Notes |
|---|---|---|---|
| LP-1 | Owner: review Phase 1 (`lucento-architect` pass on the model and the server contract), then decide on a PR to `main` | P0 | Nothing is restricted yet; merging Phase 1 alone is safe |
| LP-2 | ~~Owner: apply `20261107090000_entitlements.sql` to **`lucento-test`** together with GRANT rows~~ | **Done** (owner, 2026-11-06, via `docs/monetization/LUCENTO_TEST_APPLY.sql`, "Run and enable RLS"). Verified live by Claude (read-only): `entitlements`, `purchase_links`, `plan_limits` all with RLS; one policy (`entitlements: read own`); `authenticated` holds SELECT on `entitlements` only; `has_capability`, `plan_limit`, `consume_ai_request` security definer; `max_partners` body identical to the repo and = 1 for all 7 accounts (GRANT rows to 2027-05-06); `plan_limits` 10 / 50 / 400 / 1. The migration file gained `enable row level security` on `plan_limits` to match (uncommitted on `fix/plan-limits-rls`) | Production only with the gated release, grants by uuid |
| LP-3 | ~~Phase 2 — gates~~ **Built 2026-11-06** on `feature/lucento-pro-gates` (see CURRENT_STATUS). Website: `lucento-website` branch `feature/plan-aware-ai` committed locally — **owner: push and open the PR; merge and deploy only with the production migration** | Done | **1156/1156** unit tests (+12: `ProGatesTest` 4, `EntitlementRowsTest` 4, `SyncPausedByPlanTest` 3, `PlanGateRepositoryTest` +1 foreign-currency case), `assembleDebug`, lint 0 errors / 9 warnings (same set) |
| LP-3a | Phase 2 — gates (original scope): `planGate` → `entitlements::check` in `AppContainer`; foreign-currency wallet gate (needs the main currency in `WalletRepository.create` / `WalletChangePolicy`); Insights 6/12 + composition; PDF; themes; `backgroundSyncAllowed(cloud)` + onboarding restore; `SupabaseEntitlementRemote`; proxy → `consume_ai_request` (website PR: `ask.ts`, `interpret.ts`); default plan Free | P1 | §6.3 rules are the acceptance; `lucento-qa` pass |
| LP-4 | ~~Phase 3 — UI~~ **Built 2026-11-06** on `feature/lucento-pro-ui` (CURRENT_STATUS). Owner: push `feature/lucento-pro-gates` and `feature/lucento-pro-ui` and open their PRs (the session's permission check refused pushes) | Done | |
| LP-4a | Phase 3 — UI (original scope): `ProBadge`, locked / limit sheets, Lucento Pro page (plans from Play, comparison from `PlanCatalog.comparisonRows()`, Lifetime explainer, restore, manage), profile row, Settings page, first-start restriction notice, test-build plan simulator (`FakePurchaseSource.setPurchases`) | P1 | Copy: `docs/monetization/CUSTOMER_COPY.md` D |
| LP-5 | ~~Phase 4~~ **Built 2026-11-07** on `feature/lucento-pro-billing` + website `feature/play-billing-verify` (CURRENT_STATUS). The Google side is the owner's: LP-5b…LP-5e | Done | |
| LP-5b | Owner: merge `chore/target-sdk-36` (AGP 8.10.1, compileSdk/targetSdk 36) after CI passes. Play refuses uploads below API 36 since 31 Aug 2026 | P0 before any upload | Built and checked locally (see its commit); Android 16 behaviour not seen on a device (the API 36 emulator here crash-loops) |
| LP-5c | Owner: release signing (CS-20) and the first internal-testing upload: `PLAY_CONSOLE_SETUP.md` steps 2–3 | P0 | Products can only be created after a billing build is uploaded |
| LP-5d | Owner: Play Console products, offers, licence key (`LUCENTO_PLAY_LICENSE_KEY` repository secret, added 2026-11-09), service account (Vercel `LUCENTO_PLAY_SERVICE_ACCOUNT_JSON`, added 2026-11-09), RTDN topic and push subscription, `CRON_SECRET`, license testers: `PLAY_CONSOLE_SETUP.md` steps 4–10 | P1 | Product ids must match `PlayProducts` exactly |
| LP-5e | Owner: the gated release order — production migrations `20261107090000` + `20261108090000` with GRANT rows by uuid, then deploy the website branches, then the app (`PLAY_CONSOLE_SETUP.md` "Going live") | P1 | Deploying the website first makes every AI call answer 502 |
| LP-5a | Phase 4 — Play Billing 9.x (original scope): `PlayPurchaseSource` (SUBS + INAPP, pending, acknowledge, restore, `obfuscatedAccountId`), Vercel `verify` / `rtdn` / `voided`, Play Console products and offers, license testers. **Prerequisites**: release signing (CS-20), `targetSdk` check | P1 | `SERVER_CONTRACT.md` §3–§5 |
| LP-6 | Phase 5 — device matrix (`docs/MONETIZATION.md` §10), website pricing / FAQ / terms / feature copy, Play listing, production migrations with the gated release | P2 | |
| LP-7 | `ScreenshotTourTest` after Phase 3 (Pro page, locked sheet frames) | P2 | |

## Account onboarding — follow-ups (2026-11-06, `feature/account-onboarding`)

| # | Task | Priority | Notes |
|---|---|---|---|
| AO-1 | ~~Website `/auth/confirmed` wording~~ **Done 2026-11-07** on lucento-website `feature/site-refresh`: "it notices the confirmation and carries on by itself" | Done | |
| AO-2 | ~~Contact address, in-app account deletion + web link~~ **Done 2026-11-07** on `feature/play-readiness`: contact lucentoapp@gmail.com (owner's choice); Settings › Cloud sync › Delete account (docs/ACCOUNT_DELETION.md); `www.lucentoapp.com/delete-account`. **Still open: legal review** of the Terms and Privacy Policy (docs/LEGAL.md), and the developer name the deletion page names ("by Lucento") must match the Play listing | P0 for release | OT-15 applies the migration |
| AO-3 | ~~Website `/privacy` out of date, no `/terms`~~ **Done 2026-11-07** on lucento-website `feature/site-refresh`: both pages are generated from the app's text (`tools/legal/export_legal.py`) | Done | Deploy after the production migrations |
| AO-4 | "Forgot password?" for email accounts (`resetPasswordForEmail` + a reset page or app link) | P1 | Not built; today a forgotten password means a new account |
| AO-5 | Optional: a 6-digit code in the confirmation email (`{{ .Token }}` + `verifyEmailOtp`) as an alternative to the link, for people reading email on another device | P3 | The link works on any device already; the app notices it |

## Lucento Shared — follow-ups (2026-11-05, `feature/lucento-shared`, uncommitted)

| # | Task | Priority | Notes |
|---|---|---|---|
| LS-1 | Owner: OT-8 (OT-6 and OT-7 done 2026-11-05), then decide on commit / PR | P0 | Everything is uncommitted in worktree `../lucento-shared` |
| LS-2 | Run `MigrationTest` (incl. `migrate11To12…`) and `ScreenshotTourTest` on an emulator; CI runs the migration tests | P1 | Compiled, not run here |
| LS-3 | Independent review of the two migrations (`lucento-architect`) and of the sync changes (`lucento-qa`) before production | P1 | Not done in this session |
| LS-4 | Backup format: carry `wallets.classification` and `transactions.created_by`/`updated_by` (with read-back of the previous format) | P2 | RISKS_AND_DECISIONS.md §G.6 |
| LS-5 | History-row attribution chip; conflict notice naming the other person; "Shared with" line in the sync sheet | P2 | UX_FLOW.md "Not built yet" |
| LS-6 | `ScreenshotTourTest`: Lucento Shared states reachable without a second account (sign-in prompt, not sharing, Owner ready) | P3 | |
| LS-8 | ~~Workspace model~~ **Decided 2026-11-05: model A stays** (RISKS_AND_DECISIONS.md §G.11): no switcher, no separate shared ledger. Built: the "Shared with …" indicator (Home chip, profile-button badge, profile menu row) | Done | Gating later: a Partner's entitlement follows the Owner's plan |
| MC-1 | **Multicurrency with FX translation (owner request 2026-11-05):** foreign-currency wallets translated into a locked main currency by the average-rate method, realized FX gain/loss vs the average (gains → income, losses → expenses), optional month-end revaluation (unrealized), offline rate choice (last transaction rate or average), a free rate API. Changes core money rules (CLAUDE.md "never convert", CALCULATIONS.md), needs Room v13 + a Supabase migration (rates per transaction, a synced ledger main currency) and cross-currency transfers (today transfers must stay in one currency). Design questions sent to the owner; build on its own branch after Lucento Shared is committed | P1 | **Stage 1 built 2026-11-06** and committed on `feature/multicurrency`; owner round 1 addressed: docs/MULTICURRENCY.md. OT-10 done; OT-11 re-check; production OT-12 |
| MC-2 | Multicurrency stage 2: month-end revaluation (unrealized FX gain/loss per wallet with `fx_revalue`, month-end rates shared by every phone of a ledger), "use that day's rate" for offline-valued movements, transfers between currencies in the composer, market rates for scheduled and debt payments, FX lines in Ask Lucento's reports and PDFs | P1 | docs/MULTICURRENCY.md "Not built yet" |
| MC-3 | Independent review of `20261106090000_multicurrency.sql` and the FX engine (`lucento-architect`, `lucento-qa`) before production; `MigrationTest.migrate12To13…` on an emulator (CI runs it) | P1 | Not done in this session |
| LS-7 | ~~Before release: rewrite the invitation's share message and add the Play link~~ **Done 2026-11-30 with invite codes** (docs/shared/JOIN_CODES.md): "Share as a link" sends a rewritten message with the code's lucentoapp.com/join link, whose page carries the Google Play link. The legacy email message (`shareInvitation`) stays only for invitations sent by earlier versions | Done | |
| LS-9 | **Invite codes (QR / link), owner 2026-11-30, before launch:** migration `20261130120000_shared_join_codes.sql` on lucento-test, then production before the release that carries it; Play app-signing SHA-256 into the website's `assetlinks.json`; two-device test (TWO_DEVICE_TEST.md §1–2, §8) | P0 | Without the migration the app says "isn't available on the server yet" when showing or scanning a code (email invitations keep working). Without `assetlinks.json` the link opens lucentoapp.com/join, whose Open in Lucento button still works |
| LS-10 | Invite codes, later: deferred deep link (Play Install Referrer) so a new phone needn't scan twice; a typed short code for phones without a camera; the history list for codes (only email invitations are listed); Shared Space races in `tools/sql-verify/concurrency.mjs` (two admits into one space, admit vs cancel, admit vs a new code, crossed admits between two Owners) | P3 | Not built in the first version; races reasoned in the 2026-11-30 architecture review, not run |

## Institution coverage — follow-ups (2026-11-05)

| # | Task | Priority | Notes |
|---|---|---|---|
| IC-T1 | ~~Owner: authorise a commit of the institution work~~ **Done**: `761d0ea` on `feature/institution-coverage` (not pushed; push + PR need the owner's go-ahead). The asset libraries are outside git | P1 | See CURRENT_STATUS top row |
| IC-T2 | Official vector logos for the 19 institutions that show a monogram card: PSBank, DBP, Metrobank (2025 logo), UNO, UnionDigital, OFBank (2025 logo), AUB, Bank of Commerce, PBB, BDO Network Bank, City Savings, CARD Bank, Sterling, PalawanPay, Veterans Bank, ShopeePay, CTBC, Taishin, LINE Bank (+ UBS) | P2 | Sites publish rasters only or refuse automated requests; needs press kits or the owner asking the banks. Workflow: `tools/institutions/expansion/README.md` |
| IC-T3 | Researcher: regenerate the library's `coverage_report.md`, `missing_assets.md`, `validation_report.md` and `master_inventory.xlsx` (they predate the expansion; the CSV is current) | P3 | `additions_2026-11-04.md` is the interim record |
| IC-T4 | "Not listed" path: let a wallet carry a typed institution name with a monogram | P3 | Needs a Room column + migration, sync and backup fields — a product decision, not done here. Today the empty state suggests naming the wallet after the bank |
| IC-T5 | Optional `rank` (market prominence) per country so browsing lists big banks first | P3 | Search already prefers the shorter (parent-brand) name |
| IC-T6 | Run `ScreenshotTourTest` and a light-theme pass of the picker | P2 | Not run in this session |
| IC-T7 | Legal: replace community (Commons) files for the most visible brands with official press-kit files before a public release | P2 | All logos are `not_cleared`; nominative use only |

## Theme system — follow-ups (2026-11-05, `feature/theme-system` → `main`)

| # | Task | Priority | Notes |
|---|---|---|---|
| TS-1 | Owner: try the five themes on a phone (profile menu › Appearance) | P1 | Commit + merge to `main` owner-approved 2026-11-05. See CURRENT_STATUS top rows for what was verified |
| TS-2 | `ScreenshotTourTest`: add one themed pass (Midnight, and Grove in light) over Home, Wallets, Budget, an empty state and the picker | P2 | The tour still runs Sunrise only; the themed shots in `artifacts/theme-system/` were taken by hand |
| TS-3 | Offer the theme in onboarding's appearance step (today: System / Light / Dark only) | P3 | Reuse `ThemePicker`; a new user starts on Sunrise |
| TS-4 | Mascot torch glow taking the theme's accent (Theme Studio proposal) | P3 | Not done: the glow is the mascot's wellness signal; needs the owner's call |
| TS-5 | First categorical chart (e.g. spending by category donut) should use `extendedColors.categorical` in order | P3 | The validated series exist in every theme but no chart reads them yet |
| TS-6 | Lottie files keep the Sunrise palette in every theme; review them in Mono and Aurora | P3 | Approved assets; re-colouring them would be a new asset proposal |
| TS-7 | Bring the JVM harness up to date (stubs for `luminance`, `ColorScheme.copy`, `lerp`, `R.drawable`, and `ThemeId` in its own file) | P3 | Already stale before this work — see KNOWN_ISSUES TS-K1 |

## Stabilization cycle (2026-11-02, uncommitted on `main` from 01cfd04)

| Item | Status | Evidence |
|---|---|---|
| GitHub Actions #108 (01cfd04) | **PASS** — all four repository variables reached the release step, enforcement on, the CI release APK embeds the exact URL / publishable key / Web client id (production project, no test project, no server-only keys) | run logs + downloaded artifact |
| Toolchain (N-19) | **PASS** — foojay removed (not needed), JDK 17–21 documented, daemon file per machine (gitignored); CI on 17 | local builds |
| Two-emulator sync QA | **PASS WITH NOTES** — basic, offline, conflicts, isolation, restart, invalid row PASS; two defects found and fixed (offline delete beating a newer edit; duplicate budgets per device); F-3 expired session NOT TESTED | `artifacts/sync-qa/sync-log.txt` |
| P2-1 Home "Am I on track?" | **PASS WITH NOTES** — Recent activity, Spendable now, loading skeleton; pace card kept; Quick links enriched by P2-5 | `artifacts/p2-ux/`, unit |
| P2-2 Sync transparency | **PASS** — chip states incl. Syncing / Needs attention, details sheet with Sync now / Try again, account-mismatch route; follow-up SQ-F4 (held-back rows) | device + unit |
| P2-4 Settings IA | **PASS** — hub + pages, one theme control, privacy said once, Back to hub, shared ViewModel | device + unit |
| P2-5 Module rediscovery | **PASS** — offers with Turn on (with requirements) and Hide | unit, device (partial) |
| P2-6 "Changed on another device" | **PASS** — notice only when this phone's unsynced change lost | device + unit |
| P2-7 Strings / plurals | **PARTIAL** — plural defects fixed; strings not moved to resources | code audit |
| P2-8 Scoped queries / paging | **PARTIAL** — shared whole-table query + 3 scoped queries; paging and startup profile not done | unit, device |
| P2-11 RLS suite | **PASS WITH NOTES** — read-only cross-user REST probe PASS on test; pgTAP suite written (54 assertions) but not executed (no Docker); write probe declined by the permission system | `artifacts/security/rls-verification.txt` |
| TalkBack / accessibility | **PASS WITH NOTES (emulator only)** — 10-screen label/target audit clean; live spoken traversal not driven | `artifacts/accessibility/talkback-emulator.txt` |
| P3 | **Partly done** — N-15 last-day copy, F-3 copy, delete-dialog copy, stale sign-in error, N-26 closed (by design), N-19 resolved. Not done: undo after save, N-09 usage-events limits (needs a server change), unused-index cleanup (production decision), visual/motion polish | — |
| Independent QA | Done (read-only). Critical: none. H1, M1–M7 and L1–L4, L9 fixed; others in KNOWN_ISSUES | — |
| Owner-confirmed (physical Samsung) | Hide in recent apps **PASS**, App lock **PASS** (owner) | owner |
| Deferred by the owner | release keystore, signing secrets, release OAuth client, production migrations, N-07 | — |

## Next programme — Unified product experience redesign (requested 2026-11-02)
Wallet and banking identity (institution registry, BankCard, InstitutionAvatar, picker), onboarding and account lifecycle,
budget education and month-specific budgets (a budget change applies to the selected month only), first-transaction
activation with light achievements, dashboard cognitive-load redesign. Started after this cycle; see its own section.

| Part | Status (2026-11-02) |
|---|---|
| C — month-specific budgets | **Implemented, uncommitted.** DB v10 (`MIGRATION_9_10`, schema `10.json` exported, `check_migrations.py` OK, instrumented `migrate9To10` PASS on emulator), `BudgetPlanner.effectiveAllocation`, `BudgetRepository.setMonthAmount/clearMonth/setFrom/setRecurring` (atomic), sync DTO + pull validation + scope-keyed folds, backup codec/merge (older files still restore), Budget sheet "Only <month>" / "<month> onward" with confirmation, past months month-only, guide + Budget copy. Docs: CALCULATIONS.md "Budget lifecycle", SYNC.md. Tests: BudgetLifecycleTest, BudgetChangeTest, SyncEngineTest (2), BackupTest (2). Two-emulator check PASS on `lucento-test` (`artifacts/budget-lifecycle/`). Production migration pending (RD-C1) |
| A — wallet/banking identity | **Implemented, uncommitted.** Pipeline `tools/institutions/build_institutions.py` (Android's own Svg2Vector from the Gradle cache + svgo pre-pass; WebP 144px app icons; identical icons shared) → `assets/banks/institutions.json` (380 institutions; card networks excluded), 305 card logos + 70 vector icons + 302 WebP icons, generated `InstitutionArt.kt`, report `docs/design/INSTITUTION_ASSETS.md` (16 fallbacks with reasons). `Wallet.institutionId` through repository, sync (always sent; pull-validated), backup (older files restore). `InstitutionRegistry`/`InstitutionRepository`, `LocalInstitutions`, `InstitutionAvatar`, `WalletIdentityTile` (rows, guide, schedules, composer), institution card face in `WalletCard` (templates, plates, dashed chip + hatch for debts, signed amounts), picker sheet + editor field + live preview. APK +1.47 MB compressed (measured). Decision: official app icon over recoloured glyph (44 incl. Chase, N26, Robinhood). Not done: CardNetworkIndicator (needs a stored network; deferred), dark-theme device check |
| B — onboarding | **Implemented, uncommitted.** Welcome = workspace choice (Start fresh · I already use Lucento → sign in to an account, or restore a backup file offline; never combined with a new setup). Three visible stages (`SetupStage`, `StageIndicator`) across onboarding and the guided setup. Focus: tracking spending and budgeting always included. "How do you pay?" (`SpendType`) replaces the feature switches (cards/loans turn on Debts & loans; the guide suggests those account types first, stored as `spend_types`). Backups step with three paths (account / file / this phone only); summary "Lucento is personalized" → "Continue to set up". The guide reuses the production New wallet sheet (now with the bank picker) and reads budget amounts with the lifecycle rules. Offline-workspace reconciliation: unchanged `FirstSync.ASK_MERGE` (asks before joining). Device: fresh path + returning sign-in path on emulator (`artifacts/onboarding-redesign/`). Not on device: backup-file restore end to end |
| D — activation & milestones | **Implemented, uncommitted.** Guide completion "You’re ready" (checklist in words + milestones earned). One-time + spotlight after setup (Home card + ringed dock +, static under reduced motion), cleared by the first entry or "Not now". Six light milestones (`Achievement`, `Achievements.earned/facts/toAcknowledge`) from records only — no streaks, points or nags; baselined silently on first run; each acknowledged once after the committed write (Milestone confirmation); Milestones sheet from Shortcuts. Local prefs: `achievements_seen`, `insights_visited`, `add_spotlight_seen` |
| E2 — dashboard to owner reference + Figma (`MhsrRL6KNILGrMzH1bYdmr`, frame 3:1366) | **Implemented, uncommitted, branch `feature/unified-redesign`.** Header "Dashboard" (+ sync, bell, profile); pinned second row "Overview" + month pill; every month-dependent section follows the one selected month. Net Wallet Balance card (Figma gradient #2768ED→#162D88, texture disc, (i) tooltip, Lucento symbol + white wordmark, 40sp balance, 3-bar month-end history + trend % only from a positive start, Wallets / Debt & Loans with the Figma icons — downloaded and converted to VectorDrawables `ic_dash_*`, `bg_dash_card_texture`). Past months show end-of-month balances (`BalanceHistory`). Monthly Budget card: spent of budget, % used, 7dp bar, status (Under budget / On track / Ahead of pace / Over budget), top two categories → Transactions filtered to that category and month (`CategoryTransactionsRoute`, month filter in Transactions). Shortcuts Goals · Insights · Milestones · Debts · Scheduled (icon squares + labels). Upcoming Scheduled Transactions (current month: due by month end, overdue first; two-line rows with due pill). Recent Transactions (the month's newest, shared transaction rows). Removed from Home: quick actions (still on +), "Where it went", top-goal card. Figma MCP Starter-plan limit hit after 2 design-context calls: budget, shortcuts and lists follow the file's metadata (sizes/structure) and the owner's reference image, not a full Figma render |
| E3 — owner refinements (2026-11-02) | **Implemented, uncommitted.** Card amounts never shrink their decimals (`fractionScale = 1f` on dashboard and wallet cards). Net Wallet Balance card as a physical card: ID-1 proportions, drop shadow, light edge, top sheen, faint guilloché lines, chip + contactless mark in the chip position; balance 32sp (−20%) directly under its label; header raised to match the bottom inset; trend is "vs last month" (2 points). Monthly Budget: subtle italic "Top 2 spending categories" note. Empty cards (scheduled, recent, budget setup) show Lucento on the left. Screens: `artifacts/dashboard-figma/card-v2-*` |
| E — dashboard (first pass) | **Superseded by E2;** Home order: total balance hero → compact budget pace card (word verdict, spent of total, used vs month bars, left/over + days; mascot narration and advice banner removed) → quick actions (Expense, Income, Transfer, Scan receipt) → "Where it went" (top 4 + Other) → recent (5) → Getting started (until the basics exist) → Shortcuts (+ Milestones, module offers) → top goal / scheduled only when present. Device: `artifacts/dashboard-redesign/` |

### Redesign close-out (2026-11-03) and what comes next
Done: fresh-install pass (PASS, `artifacts/fresh-install-2026-11-03/`), read-only QA review (fixes RD-QA-1…5, 9),
production runbook (`PRODUCTION_MIGRATION.md`), final report (`REDESIGN_FINAL_REPORT.md`). Owner decision: RD-C2 is
documented (every phone on v10 before month-only/onward amounts), no server guard.

| Priority | Task | Owner |
|---|---|---|
| 1 | ~~Apply the three pending migrations to production~~ **Done by the owner 2026-11-03**; confirm `supabase migration repair` recorded the history | Owner |
| 2 | ~~Commit `feature/unified-redesign`~~ **Committed 2026-11-03** (owner-authorized). Next: push and open a PR so CI runs schema drift, emulator migration tests and the screenshot tour (needs authorization) | Owner → Claude |
| 3 | Release v10 with a note that every phone on an account must update before using "Only <month>" / "<month> onward" | Owner |
| 4 | Device checks still open: dark theme on wallet/dashboard cards (RD-A3), live TalkBack traversal, guide signed owed amount (RD-QA-9); backup-file restore done by the owner (RD-B1) | Claude |
| 5 | Milestone baseline after first pull (RD-QA-6); recurring-stop fold rule (RD-QA-8) | Claude |
| 6 | ~~Trademark/licensing review of bundled logos (RD-QA-7)~~ Skipped by owner decision 2026-11-03 | — |

## Execution status — master backlog run (2026-11-01, uncommitted on `feature/ai-development-workflow`)

Statuses below were verified against the code, tests and devices, not copied from older notes.

| Task | Status | Evidence |
|---|---|---|
| P0-1 debug → test, TEST badge | Done (earlier) | P0-1 notes |
| P0-1 CI release config + fail-if-missing | **Done locally**; variables added by the owner 2026-11-02; first Actions run pending | `app/build.gradle.kts` (`LUCENTO_REQUIRE_RELEASE_CONFIG`), `.github/workflows/android.yml` |
| P0-1 debug `AI_INTERPRET_URL` override | **Done locally**: debug uses only `LUCENTO_DEBUG_AI_INTERPRET_URL` (build fails if it's production); Smarter reading hidden when blank | `app/build.gradle.kts`, `SettingsScreen.kt` |
| P0-2 (original) sign-out and session coordinator (R10-01, N-03, N-04, offline revoke) | **Done locally, device-verified** (offline revoke, kill mid sign-out); Architect-reviewed; QA review interrupted by a usage limit, to resume | `data/sync/SessionRevocation.kt`, `SessionRevocationTest`, `artifacts/p0-session-revoke/` |
| P0-2 onboarding safety | Closed with documented limitations | `P0_2_FINAL_ACCEPTANCE_REPORT.md` |
| P0-3 amount parsing | PASS | `P0_3_AMOUNT_PARSING_REPORT.md` |
| P0-3 follow-up: ReceiptParser alignment | **Done**: parity test proves every receipt reading is one `MoneyParser` allows; the one deliberate receipt convention ("Rp 25.000" = 25,000) is documented | `ReceiptParserAlignmentTest` |
| P0-3 follow-up: device check of transfer, adjust, schedule, goal, debt | **Done** (all five on device); found and fixed a silent disabled button in Adjust balance | `artifacts/p0-3-amount-parsing/device-log.txt` |
| P0-3 historical balance review | **Cancelled by the owner** (QA-Cash is test data) | — |
| P0-4 / P1-2 / P1-4 onboarding detection, first-sign-in safety, onboarding QA | Done (P0-2 device QA O-01…O-15) | `P0_2_DEVICE_QA_RESULTS.md` |
| P1-5 transactional pull | **Done locally**: each pulled row's read-decide-write is one Room transaction; queued deletes re-read and skip a row edited since (D3) | `SyncRepository.kt`, P1-5 tests in `OnboardingDataSafetyTest` |
| P1-6 CI fails on screenshot-tour failure (N-18) | Already done on `main` (`exit 1`) | `android.yml` |
| P1-8 budget conflicts | **Done locally** with the owner's choice "keep the latest edit" | `CategoryDedup.mergedLimit`, `CALCULATIONS.md`, tests |
| QA-N1 sign-out marker failure crash | **Fixed** | `SettingsViewModel.confirmAccountPrompt` |
| QA review of the batch (P0 coordinator, P0-3 follow-ups, P1-5, P1-8, P2-9, P1-7, composer) | **PASS WITH NOTES** (no blockers). Fixed from its notes: 3+ copy budget fold (1), revoke queued at tap time (2), constraints for live rows only + outbound row check (3), Adjust live messages (4), redacted `PendingRevoke.toString` (9), receipt text not returned as typing (10), `FittingText` never wraps a number and refits on resize (11), CI requires the Google client id (12), non-vacuous receipt parity test. Rest logged as QA-R* in KNOWN_ISSUES | agent report; tests below |
| P1-1 Google sign-in | **Blocked on owner**: register the debug SHA-1 as an Android OAuth client (exact steps in KNOWN_ISSUES G-01 / P1-1) | device log |
| P1-3 two-device S-matrix | **Partly covered**: restore on a second device, F-7, O-15 convergence, live constraint write; the full S-01…S-20 matrix is not run | device logs |
| P1-6 migration drift (N-07), production smoke test | **Blocked**: needs production access and owner approval | — |
| P1-7 accessibility | **Done locally**: adaptive dock, `FittingText`, Home large-text layout. Device: 2.0x, 360dp at 1.0x/1.3x. TalkBack pass still open | `artifacts/p1-7-accessibility/` |
| P2-3 budget split (D1) | **Done locally**: summary says "Spent = in your plan + outside it" | `BudgetScreen.kt` |
| P2-9 server constraints | **Done on `lucento-test`** (two migrations: `20261101120000`, `20261101180000` live rows only); production waits for approval | SQL checks, live app write |
| P2-10 app lock + hide in recents (D8) | **Done locally**: new deps `androidx.biometric` 1.1.0 and `fragment-ktx` 1.8.5; CI allow-list adds `USE_BIOMETRIC`/`USE_FINGERPRINT` | `artifacts/p2-10-app-lock/`, `AppLockSessionTest` |
| Composer: dismissing the wallet picker lost the message | **Fixed** (typed/spoken text returns to the field; a receipt asks to rescan) | `ComposerQuickEntryTest` |
| P2-1, P2-2, P2-4…P2-8, P2-11, P3 | **Not started in this run** | — |

## Decision register

| ID | Decision | Answer | Date |
|---|---|---|---|
| P1-8 | Budget amount when categories combine | **Keep the latest edit** (set beats unset; tie → smaller sync id) | 2026-11-01 |
| D1 | Budget "Spent" | **All expenses, shown as in-plan + outside-plan** (P2-3) | 2026-11-01 |
| D2 | Conflict policy | **Whole-row latest wins**, plus a "changed on another device" notice (P2-6) | 2026-11-01 |
| D3 | Wallet card look | **Real-card feel**: drawn EMV-style chip on every face (overrides the design system's "no chip"); balance at 22sp, never oversized. Still no number, expiry, cardholder or network mark | 2026-11-02 |
| D3 | Delete vs. later edit | **Newer action wins** (current) | 2026-11-01 |
| D4 | Wallet dedup on first sign-in | **Never merge; keep the warning** (current behaviour) | 2026-11-01 |
| D5 | R10-01 / offline revoke before beta | **Required before beta**, done locally (session coordinator) | 2026-11-01 |
| D6 | Release application ID | **`com.lucento.app`** (old `app.lucento` references are stale) | 2026-11-01 |
| D7 | Supabase plan | **Stay on Free**; leaked-password protection stays unavailable; keep the in-app checks | 2026-11-01 |
| D8 | App lock | **Optional lock + hide in recents** (P2-10) | 2026-11-01 |
| D9 | PR #10 (restore original onboarding) | **Close as superseded** — done by the owner | 2026-11-01 |
| D10 | Merged remote branches | **Delete merged branches** — 15 deleted; `release/v0.4.0`, `cursor/visual-style-refresh-0c6a`, `restore/original-onboarding` kept (unmerged) | 2026-11-01 |
| CI config | Release config in CI | Owner added **repository variables** `LUCENTO_SUPABASE_URL`, `LUCENTO_SUPABASE_PUBLISHABLE_KEY`, `LUCENTO_GOOGLE_WEB_CLIENT_ID` and `LUCENTO_REQUIRE_RELEASE_CONFIG=true` (public identifiers, so variables not secrets; Vercel keeps its own copies; `LUCENTO_SITE_URL` and `GEMINI_API_KEY` stay Vercel-only). Workflow and Gradle now use `LUCENTO_SUPABASE_PUBLISHABLE_KEY` (was `..._ANON_KEY`); the debug key stays `LUCENTO_DEBUG_SUPABASE_ANON_KEY`. Not yet proven by a GitHub Actions run | 2026-11-02 |
| AUTH-B | Sign out QA account B's sessions | **Approved and done** (not a deletion) | 2026-11-01 |
| F-8 | Auth email redirect | Owner set Site URL/redirect to `https://www.lucentoapp.com/auth/confirmed` on both projects. **Not independently verified** (needs one QA email per project) | 2026-11-01 |
| P2-9 | CHECK constraints | **Test project only** — applied to `lucento-test`; app write accepted live (EXPENSE 325 USD) | 2026-11-01 |
| B4 / P1-1 | Google one-tap | "Re-establish what worked." Diagnosed: this machine's debug SHA-1 is not registered — **owner action** (see KNOWN_ISSUES P1-1) | 2026-11-01 |

## Blocking prerequisites (owner actions)

| # | Action | Unblocks |
|---|---|---|
| B1 | Give the claude.ai Supabase connector access to `lucento-test`: move it into the "Lucento" org, or reconnect including its org (audit §15) | All QA on test |
| B2 | Provide test-project URL and publishable key for `local.properties` and CI | P0-1 |
| B3 | Approve the Vercel team consent link for `jerald23simagalas-projects` (audit §16) | Vercel audit, preview validation |
| B4 | Clarify the "Google Sign-In webhook" behaviour that used to work (audit §14.5) | P1-1 |
| B5 | Dedicated QA accounts (Google and email) on `lucento-test`; a second Play-Store device | P1-3, P1-4 |
| B6 | Optional: allow read-only `execute_sql` on production for catalog verification | P1-6 |

## P0 — Financial integrity, auth/session reliability, environment separation, security boundaries

**P0-1 Environment separation** (N-01, N-24). **Debug → test done locally on 2026-10-31 (uncommitted, awaiting
review).** The TEST badge (`EnvironmentBadge`, debug only) is also done locally. Still open: the CI release config
and fail-if-missing (N-24), and a debug override for `AI_INTERPRET_URL`.
- *Problem:* debug builds hit production; CI release builds ship without sync config.
- *Plan:* per-build-type config (debug → `lucento-test`, release → production from CI secrets); fail the release
  job when the config is missing; a visible TEST badge in debug; document it in `docs/SYNC.md`.
- *Depends on:* B2.
- *Risk:* low.
- *Validation:* `BuildConfig` host checked per variant in CI; a debug sign-in appears in test logs only.

**P0-2 Sign-out and session coordinator** (R10-01, N-03, N-04, auto-refresh race, offline revoke)
- *Plan:* an app-scoped, non-cancellable coordinator. Clear the in-memory session and cancel WorkManager *before*
  taking the sync lock. The launch resume path clears the stored session. A persisted, token-free revoke-pending
  marker retried on launch and on connectivity.
- *Risk:* medium (safety-critical). Get architect and QA review.
- *Validation:* JVM kill-point, cancellation, expired-token and offline tests; device kill test on test.

**P0-3 Strict amount parsing** (N-02, O-13). **Done locally 2026-11-01 (uncommitted), PASS recommended** — see
`P0_3_AMOUNT_PARSING_REPORT.md`. Follow-ups done 2026-11-01: `ReceiptParser` alignment (parity test) and device runs of
the transfer, adjust, schedule, goal and debt screens. (The historical balance review was cancelled by the owner.)

The original plan follows for the record.
- *Plan:* validate grouping (groups of 3); reject or confirm an ambiguous single separator; currency-aware.
- *Risk:* low (pure function).
- *Validation:* table tests for en-US, de-DE, fr-CH, JPY, BHD; composer, wallet-balance, budget and adjust flows.

**P0-4 Onboarding cloud-data detection** (O-03, O-07). **Implemented as "P0-2" on 2026-11-01** (uncommitted, awaiting
review). It also covers P1-2 (first-sign-in data safety) and the sync-before-onboarding trigger. See
`P0_2_ONBOARDING_IMPLEMENTATION_REPORT.md`. Remaining: on-device run of O-01…O-13 once a QA account and a clean
install are available.
- *Problem:* signing in on the normal setup path into an account with data completes onboarding locally, then
  duplicates wallets and deletes freshly picked categories.
- *Plan:* after any sign-in during onboarding, probe the account (all tables, ignoring soft-deleted rows). If it
  has data, route to the restore flow ("This account already has your data — bring it here") instead of new setup.
  Never create guided-setup wallets before the first pull.
- *Validation:* O-03 and O-07 on device; unit tests on the routing decision.

## P1 — Google sign-in, first-sign-in integrity, two-device validation, conflicts, release readiness

**P1-1 Google sign-in restoration (diagnose per layer)** (audit §14)
- Git history shows **no removed webhook or sign-in code**. The chain worked on production on 2026-10-27.
- *Plan:* B4 clarification → reproduce on API 36 Play-Store AVD with a test build → fix the failing layer using
  existing configuration (SHA-1 registration, test-project Google provider, Vercel Preview env) → clear stale
  sign-in errors between onboarding steps.
- *Depends on:* P0-1, B1, B3, B4.
- *Validation:* G1–G9 (audit §14.6) on test.

**P1-2 First-sign-in data safety** (N-16, O-05, O-11, `remoteHasData`). **Done within P0-2**; device-verified
2026-11-01 (O-05, O-06, O-11 PASS).

**P0-2 close-out (remaining):**
**Recommendation: P0-2 — CLOSED WITH DOCUMENTED VALIDATION LIMITATIONS** (`P0_2_FINAL_ACCEPTANCE_REPORT.md`), pending
the owner's review.
- **Accepted limitations:**
  - Physical-device background restore: DEFERRED. Run it on the first physical device.
  - Settings account-check failure: automated coverage accepted.
  - Empty account after a switch: automated only.
- **Release blocker, separate from P0-2:** F-8.
  - Read production's Authentication → URL Configuration.
  - Set the Site URL and redirect to `https://www.lucentoapp.com/auth/confirmed` on both projects.
  - Verify with one QA email each. This needs owner approval.
- **Pending authorization:**
  - AUTH-B: sign out QA account B's sessions. This is not an account deletion.
  - Optional: a third QA account for an empty-account device run.
- **Follow-ups (non-blocking):** QA-N1 to QA-N4 in `KNOWN_ISSUES.md`.
- **Done:** O-10, E-2, F-7 fix, the two restore tests, process death during a restore (emulator), and the release key
  guard (failure cases executed).
6. ~~**F-2:** fix the never-synced sign-out copy, and consider disconnecting without a wipe when nothing was ever synced
   (owner decision).~~ **Done on `feature/sign-out`** (owner decision 2026-11-12: ask keep or remove). Remaining:
   a device pass of the four sign-out cases with a real account on lucento-test, and TalkBack on the new dialog.
7. **F-3:** fix the guided-setup welcome copy when sync is on.
- *Plan:* delete only same-name duplicate categories; upload uniquely named ones; probe all tables; record
  `syncedUserId` only after the first pull succeeds and re-run the pull-first branch on retry.
- *Validation:* unit tests plus O-04/O-05/O-11 on device.

**P1-3 Two-device sync program** (audit §17, S-01…S-20)
- Execute the matrix on test with two devices; record evidence; file defects.
- *Depends on:* P0-1, B1, B5.
- *Acceptance:* the global acceptance list in §17.

**P1-4 Onboarding QA program** (audit §18, O-01…O-13). Execute after P0-4 and P1-2.

**P1-5 Transactional pull and conflict predictability** (N-05, S-05, S-06, S-11)
- Wrap applies in Room transactions and re-read inside them; correct the docstring.
- Owner decisions on whole-row LWW and on edit-resurrects-delete (D2, D3).
- *Validation:* failure-injection tests; S-11 and S-12 on device.

**P1-6 Release readiness**
- Reconcile production migration version drift (N-07) with a CI migration-list check on test.
- Release smoke test on production with a dedicated account (owner-approved, after P0-1).
- Make CI fail on screenshot-tour failures (N-18).
- One PR at a time with a green `main`; resolve PR #10.

**P1-7 Accessibility at large text and narrow width** (N-25)
- Adaptive dock; amounts never truncate; `fontScale` breakpoints; TalkBack pass on the composer, review, budget
  and sign-out dialogs.

**P1-8 Budget conflicts when categories are combined** (from the P0-2 acceptance review, finding C-1). **Not started.**

*Problem (Code-only).* Sync folds same-name categories (`SyncRepository.mergeDuplicateCategories`, `CategoryDedup`).
- **Which copy survives means nothing to the user.** The keeper is deterministic, the copy with the smaller random
  `client_uuid` (`CategoryDedup.kt:23`), but the choice can tombstone the account's own category and budget on every
  device (device QA: the phone's Rent 500 replaced the account's Rent 900).
- **No month on budget rows.** Budget rows have no month (`BudgetDao`), so a replaced limit applies retroactively to
  every month's reports.
- **Other devices follow.** They pull the fold: references move to the keeper and the losing budget row is deleted.
  This converged correctly on device (QA O-15), but the losing value is gone everywhere.
- **One budget amount is discarded.** When both copies have a budget in the same currency, the copy's budget row is
  deleted and the keeper's amount wins unless it is 0 (`CategoryDedup.mergedLimit`). Which amount survives is therefore
  also arbitrary, and the other is lost without a trace.
- **It happens in every merge,** not only onboarding: two phones that set up the same category, a backup merge, or the
  P0-2 Settings combine flow. Since P0-2.1 the combine dialog says one amount may be kept; the behaviour is unchanged.

*Owner requirement.* Lucento must not silently discard financial information. Keep both original values where
possible. Any automatic resolution must be deterministic, documented in `docs/CALCULATIONS.md` and the same on every
device.

*Options to decide (design before code).*

| Option | Deterministic | Discards a value | Notes |
|---|---|---|---|
| **A. Keep the larger amount** | Yes | Yes (the smaller one) | Simple. A conservative plan can't be loosened unnoticed, but a deliberate cut is undone. |
| **B. Keep the latest edit** (`updated_at`, ties by id) | Yes, given the server's clock clamp | Yes (the older one) | Matches the user's last intent on one device. Clock skew is bounded by the server's 5-minute clamp. |
| **C. Ask the user** | — | No | A "budgets to review" item listing both amounts. Most honest, adds a decision; needs a place in the UI that survives sync. |
| **D. Keep both, flag the conflict** | Yes | No | Keep the keeper's amount *and* record the other (both values plus source) so nothing is lost. Show a review prompt; resolve to A/B only on user action. |

*Recommendation for the design review.* D, with B as the displayed default until the user reviews. It is
deterministic, loses nothing, and the decision is explicit.

*Implications to cover.*
- **Keeper choice:** already deterministic. Decide whether it should be *meaningful* instead (for example the account's
  existing row, or the oldest `created_at`), still identical on every device.
- **History:** transactions and schedules move to the keeper (no amounts change). Because budget rows carry no month,
  any replaced limit rewrites past months' budget-vs-spent views; decide whether limits need effective dates.
- **Storage:** recording the second value likely needs a new local column or table plus a Supabase migration (new
  file, RLS, grants). Room version bump with an explicit `Migration`, a migration test, and schema JSON.
- **Cross-device:** every device must reach the same keeper and amount from the same inputs, including when the
  conflict is seen by devices in a different order.
- **Backups:** `BackupEngine` merge uses the same fold; keep it consistent.

*Tests (to write with the change).*
- Two devices, same category name, different budgets in the same currency, in both orders: identical result.
- One budget 0, the other set; budgets in different currencies (no conflict).
- An archived category on one side.
- A three-way collision.
- Repeated syncs (idempotent).
- Backup merge with a conflicting budget.
- With option D: the record of the second value and the review state survive sync and reinstall.

## P2 — Product experience (cognitive load first)

- **P2-1 Home: "Am I on track?"** One pace visual and one sentence; available cash vs. net worth; recent activity
  and upcoming schedules; a skeleton loading state (N-11); remove the sparse Quick links card (N-23).
- **P2-2 Sync transparency and recovery UX.** One status chip (Synced · Syncing · Needs attention) with a details
  sheet; a first-sync "downloading / reconciling" state; a persistent failure state with Try again; no repeated
  toasts.
- **P2-3 Budget comprehension.** Planned / spent-in-plan / outside-plan (after decision D1).
- **P2-4 Settings information architecture.** Account & sync, Your data, Privacy and Modules as separate pages; one
  theme control; privacy copy said once (N-22).
- **P2-5 Module rediscovery.** "More" entries with an inline Turn on (N-21).
- **P2-6 Multi-device conflict experience.** Surface "changed on another device" only when a user edit was
  overridden.
- **P2-7 Strings to resources with plurals** (N-10).
- **P2-8 Scoped SQL queries and paging** instead of whole-table flows (N-12); measure release startup and add a
  baseline profile (N-13).
- **P2-9 Server CHECK constraints** (test first) and validation of pulled rows (N-06).
- **P2-10 Security options.** Leaked-password protection (N-08, plan-dependent); optional app lock and recents
  privacy (N-17).
- **P2-11** pgTAP RLS suite and cross-user REST probe on test.

## P3 — Refinement

Visual polish and a unified hero family; motion refinement; undo after save; copy fixes (N-15); usage-event
validation and rate limiting (N-09); toolchain alignment (N-19); dependency upgrades; remove the main-thread wipe
`runBlocking` (N-26); unused-index review.

## Owner decisions

| ID | Decision |
|---|---|
| D1 | Budget "Spent": all expenses vs. budgeted categories only (N-14) |
| D2 | Conflict policy: whole-row LWW (current) or field-level merge for concurrent edits (S-05) |
| D3 | Should a newer edit resurrect a deleted record (current design), or should deletes always win (S-06)? |
| D4 | Wallet dedup on first sign-in: never, prompt, or auto-match by name and type |
| D5 | Accept R10-01 / offline-revoke risk for beta, or require P0-2 first (recommended: require it) |
| D6 | Release application ID (`com.lucento.app` in code vs `app.lucento` in old docs) |
| D7 | Supabase plan for leaked-password protection and session controls |
| D8 | App lock as an optional feature |
| D9 | Fate of PR #10 (restore original onboarding) before onboarding redesign |
| D10 | Cleanup of qa1/qa2 residue and merged branches |

## Execution discipline

Main session implements. Architect and QA agents review P0-2, P0-4, P1-2 and P1-5 before merging. One coherent
change per branch, tests with every change, exact reporting of what ran, no production writes without approval.

## Core screens — owner review round 5 (2026-11-04, `feature/core-screens-refinement`: `d4ff162` + goal archive)

As built: `docs/design/CORE_SCREENS_REFINEMENT.md` "Owner review round 5"; composer rule in `docs/CAPTURE.md`.

| Next | Why |
|---|---|
| **Owner: retry OT-5** (Ask Lucento on the phone) | PR #8 (fallback to another Flash model on 503) is merged and deployed (`50c8379`); a real answer still needs a signed-in phone. If it fails, check Vercel runtime logs within the hour (Hobby keeps ~1 h) |
| Optional: add goal archive / restore to `ScreenshotTourTest` | Verified by unit tests and by hand on the emulator (`artifacts/goal-archive/`), not yet in the tour |
| Optional: delete the `com.lucento.app` Android OAuth client made for the OT-5 test once testing is done | It authorises this machine's debug key for the release package |

| Check | Result |
|---|---|
| Unit tests | **886/886** after goal archive (+3: `PlanRepositoriesTest` only a reached goal archives; archived goals leave the active list, keep history, refuse money, restore; `DashboardRedesignTest` an archived goal keeps Goal Setter but not Home's savings). Before it, **883/883** (+7: `GoalIconTest` ×6 keys, older scenes, normalising, names, choice, suggestions; `BatchReviewTest` category now blocks; `PlanRepositoriesTest` icon keys stored; `WalletsOverviewTest` card default) |
| Lint | 0 errors, 9 warnings (same types) |
| `ScreenshotTourTest` | **PASS** on API 28 (45 shots, `artifacts/core-screens/review6/`); wallets shot now in card view, 12b rows; new 17a Goals, 17b–c New savings goal |
| Device checks (API 28) | New wallet: 4 fast up-flings and a fast flick back to the top keep the sheet open (a deliberate pull down still closes it); goal icon picker, Kept in (asset wallets + Add wallet); compact Budget rows; Safe to spend $0.00 with its caption; Wallets opens on cards |
| Website | PR #7 merged / deployed (`fc5d5fe`): model chosen from the key's list — production then logged 503 for gemini-3.8-flash; PR #8 (fallback) open, mocked checks pass, preview READY |

## Core screens — owner review round 4 (2026-11-03, committed `38e11a6`)

Owner comments: Scheduled without projection or hero, transfers apart from net flow, summary in Transactions' style;
transaction view with icons and an editor wallet dropdown; wallet editor in onboarding's style, wallet page action row
with a reconcile note, "View wallet"; Insights restyled after a reference, an Ask Lucento hero and the new Ask Lucento
page (AI over the user's records, preset reports as PDFs, safeguards; owner answers: Gemini proxy, summaries only, all
four reports); composer chat styled after a reference with real wallet icons. As built:
`docs/design/CORE_SCREENS_REFINEMENT.md` "Owner review round 4"; `docs/ASK.md`; `docs/CALCULATIONS.md` ("Scheduled
outlook", "Ask Lucento reports").

| Next | Why |
|---|---|
| **Owner: OT-4 / OT-5** (deploy `/api/ask`, then try AI answers on a signed-in phone; top of this file) | AI answers can't run until the proxy endpoint is live; reports and PDFs work without it |
| Owner review on a real phone: Ask Lucento, Insights, composer, transaction view, wallet page | Visual sign-off; API 36 still blocked here (CS-7) |
| Optional: a Settings shortcut to Ask Lucento's reports, and a Home entry point | Today it opens from Insights only |
| Optional: compact the Insights hero's "Net · last N months" pill at large text (CS-17) | It truncates at 360dp @ 1.3 (predates round 4) |

| Check | Result |
|---|---|
| Unit tests | **877/877** (+22: `ReportBuilderTest` ×8 net worth incl. change and empty months, cash flow, budget vs actual, debts, top categories, answer sentences; `AskTest` ×9 routing, months, snapshot never carries notes or other currencies, figure fill-in, unknown ids, unverified amounts, links, follow-ups; `AskRequestTest` ×2; `AskHeroTypingTest`; `InsightsTest` +2 change percent and axis; `ScheduleOutlookTest` net without transfers; `AccountSetupResetTest` AI consent cleared) |
| Lint | 0 errors, 9 warnings — same types as before (AutoboxingStateCreation is now reported as information) |
| Build | `assembleDebug`, `assembleDebugAndroidTest`; APK `artifacts/apk/lucento-debug-review5.apk` |
| `ScreenshotTourTest` | **PASS** on API 28, final code (42 shots in `artifacts/core-screens/review5/`); new: 13a Ask Lucento, 13b preset answer, 13c report sheet |
| Device checks (API 28) | Ask: preset answer with report card; free question without AI → honest "what I can do"; report month stepper (an empty month now says no wallets existed); Save as PDF via the system picker → `Download/Lucento-Net-worth-statement-2026-11.pdf` and `…Budget-vs-actual…` rendered and inspected (fixed: right-aligned figures, word spacing via scaled text). Composer with keyboard (fixed: double nav-bar gap at the root; compact save bar while typing; greeting scrolls with the conversation); transfer view Route card; 360dp @ 1.3 (fixed: report card title, Transfers caption); light + dark |
| Website | `lucento-website/src/pages/api/ask.ts`: eslint clean, `astro check` no errors in it (the repo's 29 existing errors are in the e2e Playwright files) |
| Not run | AI answers end to end (no proxy in debug; OT-4 / OT-5); sharing to another app; API 36 (CS-7) |

## Core screens — owner review round 3 (2026-11-03, committed in `9021ed0`)

Owner comments: dialogs aligned and livelier (Add Wallet's card = the wallet being built), category required on scheduled
transactions, a livelier bell; budget card Safe to spend sticky (0 and red when over), Bills due always zero, Assets % /
Liabilities % / net worth formula on one row, Upcoming coloured by kind; Scheduled page refactor (month hero, filters with
From–To, 3-month projection, default to due today and this month); profile picture from Google or uploaded. As built:
`docs/design/CORE_SCREENS_REFINEMENT.md` "Owner review round 3"; rules in `docs/CALCULATIONS.md` ("Safe to spend",
"Scheduled outlook"); privacy in `docs/SYNC.md`.

| Next | Why |
|---|---|
| ~~Owner: OT-1 / OT-2~~ (credit card billing migration) | Done by the owner 2026-11-03, with OT-3 (sync checked on a phone) |
| Owner: try "Use my Google photo" on a phone signed in with Google (CS-11) | The only path not exercised here (no Google sign-in on this machine's debug key) |
| Owner review on a real phone: Scheduled page, bell, New wallet, budget card | Visual sign-off; API 36 still blocked here (CS-7) |
| Optional: a one-time prompt to give pre-round-3 schedules a category (CS-12) | They keep working; editing asks for one |

| Check | Result |
|---|---|
| Unit tests | **855/855** (+12: `ScheduleOutlookTest` ×7 flows, occurrences, overdue, paused / ended / paid, card payments, totals per currency, projection; `HomeBudgetCardTest` bills in any category + Safe to spend at 0; `CashflowCalculatorTest` updated; `PlanRepositoriesTest` category required; `ProfilePhotosTest` ×4 host check, size suffix, metadata, sampling; `AccountSetupResetTest` photo cleared) |
| Lint | 0 errors, 10 warnings — the same set as earlier runs (round 2's handover said 9: miscount) |
| Build | `assembleDebug`, `assembleDebugAndroidTest`; APK `artifacts/apk/lucento-debug-review4.apk` |
| `ScreenshotTourTest` | **PASS** on API 28, final code (39 shots in `artifacts/core-screens/review4/`); new: 12g new wallet, 18 / 18b / 18c Scheduled; seeds now give every scheduled bill a category and add a loan instalment |
| Device checks (API 28) | Budget card (Bills due −$1,594.98 = the Scheduled page's expenses; Safe to spend $0.00 red, "Bills due take what’s left"), Upcoming colours, bell, Scheduled hero / projection / agenda / All schedules, From–To picker applied (Nov 8 – Nov 29: summary and list follow), schedule editor refuses a bill without a category, profile photo picked from files and removed, Wallets legend one line at 411dp and 360dp @ 1.3, light + dark. Fixed on the way: a picked photo was refused (bounds-only decode returns null), hero pills cut at 360dp @ 1.3 (now wrap / one line per flow), kind filter clipped at 1.3 (pills), a later occurrence's "projected" note cut off, projection card too tall |
| Not run | Google photo download (CS-11); API 36 (CS-7) |

## Core screens — owner review round 2 (2026-11-03, uncommitted on `feature/core-screens-refinement`)

Owner comments: budget formula without + − = (Remaining green / Overspent red, Bills due red, Safe to spend green only
above zero, else hidden), To watch top 5 with "See all" bottom right; mascot on empty upcoming lists; wallet page
Transfer / Payment + Adjust balance (out of Edit wallet) for assets and cards; instalment loan card (Principal, Paid,
Remaining, segmented bar, "x of N installments paid"); rate in the card title; credit card editor with credit limit,
statement day and due day (no One time / Monthly); due day as a payment reminder excluded from Safe to spend; card
shows Credit limit, Amount due, Available. As built: `docs/design/CORE_SCREENS_REFINEMENT.md` "Owner review round 2".

| Next | Why |
|---|---|
| **Owner: apply `20261103180000_credit_card_billing.sql` to `lucento-test`, then production** (`PRODUCTION_MIGRATION.md`, top section) — tracked as OT-1 / OT-2 | A v11 build sends the new wallet columns; until a project has them, wallet sync from v11 stalls (rows stay pending) |
| Owner review of the new wallet faces and Home formula on a real phone | Visual sign-off; API 36 still blocked here (CS-7) |
| ~~Optional: list card payments on the Scheduled screen's Upcoming tab too~~ | Done in round 3 (the agenda lists them and they open the card) |

| Check | Result |
|---|---|
| Unit tests | **843/843** (+14: `DebtProgressTest` ×10 cycle, dues, available, loan progress, terms; card terms round trip in `DebtPaymentTest`; formula rules in `HomeBudgetCardTest`; card billing + v2 files in `BackupTest`; card fields across two devices in `SyncEngineTest`) |
| Lint | 0 errors, 10 warnings (pre-existing; recorded as 9 at the time — miscount, same set) |
| Build | `assembleDebug`, `assembleDebugAndroidTest`; schema `11.json` exported; `tools/check_migrations.py` 10 → 11 matches |
| `ScreenshotTourTest` | **PASS** on API 28; seeds a card with limit and billing days and a 24-instalment loan with 3 repayments; new shots 12c–12f; Home asserts "Bills due" (this month's Safe to spend is negative, so hidden) |
| Device checks (API 28) | Card, loan and bank pages, card editor, Home budget card, Upcoming with the card payment, bell — 411dp day/night and 360dp @ 1.3. Fixed on the way: card title cut to "Vis…" (now wraps), footer amounts misaligned when labels wrap (now a label/amount grid), card-due caption cut, bell listed card payments before overdue items, a v2 backup's debt rows were refused (codec now treats the new keys as optional) |
| Not run | `MigrationTest.migrate10To11` (instrumented; CI's emulator migration job runs it); API 36 (CS-7); sync against a real project (migration not applied) |

## Core screens — owner review round (done 2026-11-03, committed `b139646`)

Owner comments: guide budget rows (icon + category left, amount right); onboarding "alive" (icons on texts, styled rows,
e.g. currency); Home: shortcuts right after the Net Wallet Balance card, budget card resized (ring = formula width, To
watch as tall as the left half), formula Budget − Used = Remaining − Bills due = Safe to spend, and Used/Spent shown as
budgeted + unbudgeted in the formula and the docs. As built: `docs/design/CORE_SCREENS_REFINEMENT.md` §6 "Owner review round".

| Check | Result |
|---|---|
| Unit tests | **829/829** (825 before + 4: `HomeBudgetCardTest` formula adds up / past month / overspent signed; `GuidedSetupTest` draft total) |
| Lint | 0 errors, 9 warnings (pre-existing) |
| Build | `assembleDebug` and `assembleDebugAndroidTest` pass |
| `ScreenshotTourTest` | **PASS** on API 28 (`Lucento_CoreScreens_API28`), with two new shots: 03b currency step, 04c guide budget step with typed amounts |
| Device checks (API 28) | Home card 411dp and 360dp (side by side), 360dp @ 1.3 (stacked); currency step and guide budget step 360dp @ 1.5; day and night. Fixed on the way: watch names cut at 360dp (percent moved beside the bar), operator column now grows with text, currency step had no room for a single row at 360dp @ 1.5 (now one scrolling list) |
| Not done | API 36 (CS-7), TalkBack traversal, ≥ 600dp, physical phone |

Next: owner review of `artifacts/core-screens/review2/` and `r2-*.png`; authorize a commit.

## Core screens refinement — implementation (done 2026-11-03, uncommitted on `feature/core-screens-refinement`)

Owner decisions 2026-11-03: **D1** Budget's per-day figure is "Safe per day" (`CashflowCalculator.safeToSpend.perDay`),
**D2** Bold section titles app-wide, **D3** Google "G" button in scope. What was built, the spec corrections and every
deviation: `docs/design/CORE_SCREENS_REFINEMENT.md` §6.

| Check | Result |
|---|---|
| Unit tests | **818/818** (784 before + 34 new: `HomeBudgetCardTest`, `BudgetDailyFigureTest`, `WalletsOverviewTest`, `HistoryLabelsTest`, `TrendHeightsTest`, a `CashflowCalculatorTest` pin) |
| Lint | 0 errors, 9 warnings (all pre-existing, none in touched files) |
| Build | `assembleDebug` and the androidTest compile pass |
| `ScreenshotTourTest` | **PASS** end to end on API 28 emulator `Lucento_CoreScreens_API28` (repaired: it had been failing since Part B); 30 shots in `artifacts/core-screens/tour-411dp/` |
| Device checks (API 28, 411dp) | Day and night on all four screens; card view; **view mode survives a force-stop** (Card view `checked=true` after relaunch); off-module tile → sheet → Turn on restores Scheduled; with Recurring off, safe to spend = remaining (no bills); trend line + "0% vs Dec" pill with a 3-month history (clock moved on the test AVD) |
| Responsive | 360dp @ 1.3 and 320dp @ 2.0 on all four screens; seven layout defects found and fixed (§6) |
| Not done | ≥ 600dp window, live TalkBack traversal, a physical phone, CI run (see KNOWN_ISSUES CS-5) |

Next: owner review of the screens in `artifacts/core-screens/`; authorize a commit (and a push so CI runs the repaired
tour). Original plan kept below for the record.

Designs: canvas https://claude.ai/artifact/MocjXVBtQG5uW38yUQm9kE. Spec with file-level guidance:
`docs/design/CORE_SCREENS_REFINEMENT.md`. No calculation changes; UI only. Suggested order, each step shippable alone:

1. Design-system additions: `Hierarchy.cardOverline`, Bold `sectionTitle`, `CardOverline`, `StatTile`, `TrendLine`,
   `ViewToggle`, `ProgressRing` centre content, `CompositionBar` segment gap. Update `ThemeContrastTest` if a token pair is added.
2. Transactions: three stat cards (Income / Expenses / Net inflow or Net outflow), 16sp Bold day headers, day groups as
   cards, red expense amounts. Screenshot light + night.
3. Dashboard: drop "Overview", left month pill, two-half Monthly Budget card (donut + top-3 watch list, safe to spend),
   dashed off-module tiles with a Turn on / Hide sheet, caps card headers. `HomeState.spendingBreakdown(top = 3)`.
4. Budget: hero (remaining, % spent, utilisation with today marker, pace chip, Spent / Safe daily spend sub-cards),
   compact month switcher, 18sp Bold section titles, refined allocation rows.
5. Wallets: six-month trend in the hero (`BalanceHistory.lastMonths(count = 6)` in `WalletsViewModel`), Assets /
   Liabilities stat cards, distribution bar, All / Assets / Liabilities + type filters, row / card view (persist
   `wallets_view_mode` in DataStore), compact wallet faces (2 per row, 3 at ≥ 600dp).
6. Global: official Google "G" mark on "Continue with Google" (`ConnectAccount.kt`), caps card headers on the other
   screens that use `CardHeader` only if they are touched anyway.
7. Validation: 320dp and 430dp widths, font scale 1.3 and 2.0, night theme, TalkBack labels on the new tiles and charts,
   `ScreenshotTourTest` update, unit tests for any new pure helper (trend points, filter predicates).

## Owner review round 6 (2026-11-04, uncommitted on `feature/core-screens-refinement`)

As built: `docs/design/CORE_SCREENS_REFINEMENT.md` "Owner review round 6"; `docs/CALCULATIONS.md` (Spent, Focus currency);
`docs/SYNC.md` (nothing can hang, while Lucento is open, what the user sees).

| Next | Why |
|---|---|
| **Owner: install the new APK, open Lucento, check the chip** — it should read "Synced · now" within seconds, or "N to sync" / "Needs attention" with the reason | The account's last upload was 2026-11-03 21:17 UTC and last download 2026-11-04 05:13 UTC; anything entered since is only on the phone until a sync completes |
| If the chip shows Needs attention, send the sheet's message | The stall's cause wasn't reproducible from logs (no failed requests reached the server) |
| Optional: hide amounts on Wallets / Transactions / Budget too | Round 6 hides the Dashboard only, as asked |
| Optional: Home's budget card and "See all" could carry the month shown on Home into Budget / Transactions | Today they open the current month (each page names its month, so nothing reads wrong) |

| Check | Result |
|---|---|
| Unit tests | **899/899** (+13) |
| `ReconciliationTest` (API 28 emulator) | PASS: Home Spent = Transactions Expenses = Budget Spent = ₱6,567.00 on the owner-shaped ledger; Hide masks the dashboard; Show on a phone without a screen lock asks first |
| `ScreenshotTourTest` (API 28) | PASS, 45 shots in `artifacts/core-screens/review7/` |
| Lint | 0 errors, 9 warnings (same types) |
| CI | `ReconciliationTest` added to the emulator job (blocking) |
| APK | `artifacts/apk/lucento-debug-review7.apk`; device screenshots in `artifacts/financial-integrity/` |

## Owner review round 7 (2026-11-04, uncommitted on `feature/core-screens-refinement`)

As built: `docs/design/CORE_SCREENS_REFINEMENT.md` "Owner review round 7".

| Next | Why |
|---|---|
| **Owner: test the production-type build** `artifacts/apk/lucento-release-TEST-SIGNED-round7.apk` (test-only signing, never distribute): sign in, compare Home Spent with Transactions (This month) and Budget, check the sync chip, try Hide / Show | Round 6 was verified on debug builds, which use the test Supabase project; release uses production |
| **Last stage — Account & sync password:** show New / Confirm password only for email accounts, never for Google (OAuth) sign-ins, and ask for the current password first | Owner, 2026-11-04: revisit at the end of development |
| Optional: a Hide / Show switch on other pages too | Today it lives on the Dashboard; it applies everywhere |

| Check | Result |
|---|---|
| Unit tests | **900/900** (+1: amounts in an answer are hidden, dates, counts and percentages are not); lint 0 errors, 9 warnings |
| `ReconciliationTest` (API 28) | PASS: figures agree; Hide masks Home, Transactions, Budget and Wallets |
| `ScreenshotTourTest` (API 28) | PASS, 54 shots in `artifacts/core-screens/review8/`, including the hidden pass (23–23i) over Home, Transactions, a transaction, Budget, a wallet, Insights, Goals, Debts and Scheduled |
| Release build | `assembleRelease` with `LUCENTO_REQUIRE_RELEASE_CONFIG=true`: package `com.lucento.app`, signer SHA-1 `49:AF:14:81:…:8C:75` (debug key), dex references the production project only; launches on the emulator without a crash |

## Owner review round 8 (2026-11-04, `feature/owner-round-8`, PR to `main`)

As built: `docs/design/CORE_SCREENS_REFINEMENT.md` "Owner review round 8".

| Next | Why |
|---|---|
| **Owner: review and merge the app PR** from `feature/owner-round-8` once CI is green | Committed and pushed, not merged |
| ~~Owner: merge `lucento-website` PR #9~~ **Done 2026-11-04** (`901acf8`, production deployment succeeded) | The adviser prompt and `[[= … ]]` calculations live in the proxy. Old apps are unaffected (version 1 → old prompt) |
| **Owner: ask the adviser a few questions** on the test-signed release APK (signed in, AI answers re-accepted) | First live check of the adviser prompt: next steps, `[[= … ]]` results in bold, the closing guidance line |
| **Owner: re-accept AI answers** after installing | The consent now covers transactions, goals and projections (v2); the summaries-only consent was reset on purpose |
| Owner: try a real statement photo and an e-wallet screenshot | Only made-up images were read on a device (`ScanOcrTest`); real bank layouts vary (merged columns, two-line rows) |
| Later: let Smarter reading (Gemini) read scans, with its own consent | Scans are read on the phone only; a model would handle messier layouts, but statements are sensitive |
| **Last stage — Account & sync password** (unchanged) | Owner, 2026-11-04 |

| Check | Result |
|---|---|
| Unit tests | **927/927** unit tests (new: `StatementScanTest` 16, `AdvisorTest` 7, `DebtProgressTest` +3; `AskRequestTest` +1: the body always says `"version":2`; `AskTest` and `AccountSetupResetTest` updated for consent v2) |
| Lint | 0 errors / 10 warnings (none from this round: the AutoboxingStateCreation one is round 7's `AmountText.kt`) |
| `ScanOcrTest` (API 28) | **3/3 PASS**: ML Kit reads the made-up statement, e-wallet and receipt images; the statement and history are read line by line (directions from the balance and the signs; "₱" comes back as "P", handled), the receipt as one 369.00 payment |
| `ReconciliationTest` (API 28) | PASS |
| `ScreenshotTourTest` (API 28) | PASS, 55 shots in `artifacts/core-screens/review9/`; 06c shows the bell's Visa payment as a transfer of $640.00 from Everyday bank, today |
| Release build | `artifacts/apk/lucento-release-TEST-SIGNED-round8.apk`: `com.lucento.app`, signer SHA-1 `49:AF:14:81:…:8C:75` (debug key; test only, never distribute) |
| Manual (API 28) | `artifacts/round8/`: statement scan reply and rows, receipt scan, bell, filled-in payment |
| Website | `eslint` clean on `ask.ts`; `astro check` errors only in the Playwright files (unrelated, pre-existing); local `astro build` fails on a missing `@fontsource-variable/manrope` in local `node_modules` (environment; Vercel installs fresh); the Vercel preview build of PR #9 **passed**; merged as `901acf8`, production deployment **succeeded**, unsigned `POST /api/ask` → 401 |

## Owner review round 9 (2026-11-04, `feature/owner-round-9`, PR to `main`)

As built: `docs/design/CORE_SCREENS_REFINEMENT.md` "Owner review round 9".

| Next | Why |
|---|---|
| **Owner: merge `lucento-website` PR #10** (`feature/ask-real-adviser`; merging deploys it to Vercel production) | The adviser tone and the busy-model fallback live in the proxy. Version 2 apps (round 8 and 9) get the new tone once it's deployed; only round 9 shows the "AI advice can be inaccurate" note under answers |
| Owner: test the round 9 test-signed APK with Smarter reading **off** | Confirms AI answers no longer depend on it; if one still fails, note the exact message under the answer and the time (Vercel keeps logs for one hour) |
| Owner: decide whether investing advice should go further | The prompt now advises on investing in general terms but doesn't name stocks, coins or companies' products, or promise returns |
| **Last stage — Account & sync password** (unchanged) | Owner, 2026-11-04 |

| Check | Result |
|---|---|
| Unit tests | **935/935** (new `ProxyCallTest` 8: refresh-and-retry after 401, no retry loop, no request when signed out, Ask answer after refresh, refresh margin, failure wording) |
| Lint | 0 errors, 9 warnings (the same set as round 8) |
| Builds | `assembleDebug`, `assembleDebugAndroidTest`; test-signed `assembleRelease` → `artifacts/apk/lucento-release-TEST-SIGNED-round9.apk` (`com.lucento.app`, signer SHA-1 `49af…8c75`), installed on API 28 and launched to the welcome screen (`artifacts/round9/01-release-launch.png`) |
| Website | eslint clean (`ask.ts`, `gemini.ts`); `tsc --noEmit` clean on `gemini.ts`; `preferAvailable` checked with a scratch Node script (5/5); Vercel preview build of PR #10 **passed** |
| Device | Not run for the new note and retry pill: they appear only with live AI answers (release build, signed in) |

## Owner review round 10 (2026-11-04, `feature/owner-round-10`, not committed)

As built: `docs/design/CORE_SCREENS_REFINEMENT.md` "Owner review round 10".

| Next | Why |
|---|---|
| ~~Owner: approve committing, pushing, PRs and merging~~ **Approved 2026-11-04** ("proceed all the way to merge") | |
| ~~Owner: apply `20261105090000_receivable_wallets.sql` to production~~ **Done by the owner 2026-11-04**; still to apply on `lucento-test` before a debug build syncs a receivable there | Until a project has it, a receivable's wallet upload is refused there (it stays pending on the phone; everything else syncs) |
| **Owner: merge `lucento-website` PR #10** (deploys rounds 9 and 10 of the adviser) | Round 10 apps send version 3; until `SYSTEM_V3` is deployed, production answers them with the round 8 adviser prompt (version ≥ 2), so no assumed-rate projections and none of the new calculations |
| Owner: ask the MP2 question again on the round 10 APK | First live check of projections with assumed rates (low / high case, the rate named) |
| Owner decision: live market rates | Rates come from the model's own knowledge and can be out of date; Google Search grounding would fetch them but costs per search beyond a free allowance and sends the question to Search |
| Later: Record payment could pre-fill the monthly instalment | Today it opens the transfer with the accounts chosen and the amount empty (as a loan's Repay does) |
| **Last stage — Account & sync password** (unchanged) | Owner, 2026-11-04 |

| Check | Result |
|---|---|
| Unit tests | **945/945** (new `ReceivableTest` 7: terms kept, collection = interest income + transfer, no interest = transfer only, refused links, outlook/sign, progress, receiving account; `AdvisorTest` +3: amounts with a code, %, ^, MP2 future value, refusals, rates not flagged; `BackupTest` +1: receivable + collection round trip and refusals; `PulledRowRulesTest`: a RECEIVABLE row passes) |
| Lint | 0 errors, 9 warnings (unchanged set) |
| Builds | `assembleDebug`, `assembleDebugAndroidTest`; test-signed `assembleRelease` → `artifacts/apk/lucento-release-TEST-SIGNED-round10.apk` |
| `ScreenshotTourTest` (API 28) | **PASS** twice, 55 shots (`artifacts/round10/tour/`): Wallets without type chips, legend without the formula. A first attempt failed on stale app data from round 8 (two test classes in one run share an install), a second on the emulator's own "System UI isn't responding" dialog (06c under it was correct); `hide_error_dialogs` set on the AVD |
| `ReconciliationTest` (API 28) | PASS |
| Manual (API 28) | `artifacts/round10/`: 02 Scheduled card payment → transfer; 04a–d Home dock to top, Back keeps place, reselect to top; 05 receivable editor (preview, repayment details, suggestion "$500.00 a month pays back $6,000.00 in 12 months"); 06 receivable page and Record payment; 07 collection editor, actions sheet, interest split, list row "+$500.00 · Ana → Everyday bank", page after: Remaining $5,550, Received $450, 1 of 12. The four-kind switch first clipped "Debt payment"; now short labels (Bill · Income · Debt · Collect) |
| Website | eslint clean on `ask.ts`, `gemini.ts`; `SYSTEM_V3` for version ≥ 3, `SYSTEM_V2` unchanged for version 2 |
| Schedule editor (owner's follow-up) | On API 28 (`artifacts/round10/09*`): Bill and Collect layouts, the category menu, 130% and 150% text (names keep their width), ~310dp width (title wraps onto two lines) |
