# Lucento Shared — inviting with a code (QR code or link)

Owner decisions, 2026-11-30 (asked as options, all four recommendations taken except timing):

1. **A code only lets someone ask; the Owner lets them in.** Whoever scans the code signs in, reviews what joining means
   and taps **Ask to join**. The Owner's phone shows their name and verified email, and nothing is shared until the
   Owner taps **Let them in** (confirmed in a dialog). **Not them** turns the request away and replaces the code.
2. **The code replaces the typed email invitation** in the app. Email invitations already sent, and app versions that
   still send them, keep working on the server (`create/accept/decline_space_invite` are unchanged).
3. **Lucento has its own Scan button**, using Google's code scanner from Google Play services: no camera permission for
   Lucento, which receives only the text of the code. The phone's own camera (or Google Lens) works too, through the
   link.
4. **Ships before the Play launch** (P-day expected 1–8 December 2026).

Why: an email invitation only appeared when the invited person signed in with exactly the address the Owner typed. A
different Google address, or a typo, failed silently on both phones. A code needs no address, and in person it takes
seconds.

## The link

`https://www.lucentoapp.com/join#<code>` — `<code>` is 22 url-safe characters (122 random bits, `^[A-Za-z0-9_-]{16,64}$`
accepted). It sits after `#`, which browsers never send to a server, so the website never receives it.

- **Lucento installed and the link verified** (App Links, `assetlinks.json` on www.lucentoapp.com): the camera's link opens
  Lucento directly (`MainActivity` → `JoinLink.codeFrom` → `SharedSpaceRepository.offerJoinCode`).
- **Not installed, or not verified:** the link opens lucentoapp.com/join (website repo), which offers Google Play and, on
  Android, **Open in Lucento**: an `intent://www.lucentoapp.com/join?code=<code>#Intent;…;package=com.lucento.app;…`
  link built on the phone, so the code still never reaches a server. The app accepts both `#<code>` and `?code=<code>`.
- No deferred deep link in this version: someone who installs from the page scans the code (or taps the link) again.

## The flow

```
Owner (Pro)                               The person invited
───────────                               ──────────────────
Lucento Shared › Show invite code
  QR on a white card, screen bright
  and awake; Share as a link;
  Withdraw code
                                          Scans (camera, or Lucento's Scan their code)
                                          → Lucento opens (or the website → Play)
                                          Signs in with any account (verified email)
                                          Reviews: whose space, what sharing means,
                                          what happens on this phone, their name
                                          → Ask to join
"Pat wants to join · Signed in as pat@…" ◄─ waits ("Waiting for Olivia", Cancel request)
Let Pat in (confirm) ────────────────────► this phone switches by itself while the
"Pat is in"                                waiting card is on screen; otherwise Home
                                           and Lucento Shared offer Switch this phone
```

- Both screens ask the server again every 4 s (15 s after about five minutes) while the code or the waiting card is on
  screen and the app is in front (`PollWhileShown`); nothing polls otherwise. Home shows the Owner "Pat wants to join"
  (`SpacePrompt.Asking`), and the person "You’re in Olivia’s Shared Space — Olivia let you in" (`JoinedElsewhere(letIn)`).
- A new phone: a link opened before setup, or **Join a Shared Space** on the welcome screen (it opens the scanner), leads
  to signing in ("Sign in to join"), then the same review and waiting screens inside onboarding. Once let in, the space
  downloads and onboarding finishes like a restore; **Set up my own Lucento** continues the normal setup.
- An Owner who already has a code sees it again on any of their phones (`get_my_shared_space` returns it to the Owner).
- If a switch would drop changes not yet synced, the phone doesn't switch by itself; the page shows the warning and
  **Switch this phone**.

## Server (`supabase/migrations/20261130120000_shared_join_codes.sql`)

| Object | What it does |
|---|---|
| `space_join_codes` | One active code per Owner (`active` / `used` / `withdrawn` / `replaced` / `expired`), seven days. |
| `space_join_requests` | One row per person per code (`pending` / `admitted` / `turned_away` / `cancelled` / `expired`): asking again renames it, or brings back a cancelled one. At most five waiting on a code. Holds the person's chosen name (control and direction characters removed) and the verified email at the time of asking. |
| `create_space_join_code()` | Owner. Needs a free place (Free: none → `space_full`); at most `join_codes_daily` (plan_limits, default 20) a day → `code_limit`. Replaces the previous code and withdraws email invitations still waiting (ones that ran out read expired). |
| `withdraw_space_join_code()` | Owner. The code stops; requests on it end. |
| `peek_space_join_code(code)` | Anyone signed in. The Owner's name, an email hint (`o•••@example.com`), the expiry, and the caller's waiting request. Unknown, used, withdrawn, replaced and expired codes all answer `code_invalid`. |
| `request_to_join_space(code, label)` | Verified email required. Refused early when joining could never work (`already_partner`, `owns_space`, `space_not_open`); at most `join_requests_daily` (default 20) a day → `request_limit`. |
| `cancel_join_request(id)` | The person asking. |
| `admit_join_request(id)` | Owner. The only new way a membership row is written: re-checks everything `accept_space_invite` checks, on the person asking, under both advisory locks; closes their own empty space; marks the code used, ends the other requests on it and withdraws an email invitation left waiting. It writes no other Owner's rows: the person's requests elsewhere read as ended because they are a Partner now. |
| `turn_away_join_request(id)` | Owner. The request is turned away and the code it was made with is withdrawn (it reached someone else), even if the person cancelled a moment earlier. The app makes a new code at once. |
| `get_my_shared_space()` | Adds `join_code` and `join_requests` (Owner only) and `my_requests` (the caller's last seven days). People who became a Partner somewhere drop off `join_requests`, and their other requests read `expired`. Every older key is unchanged. |

Both tables are RPC-only, like `purchase_links`: no client role reads or writes them, and RLS is on with no policy. So
the person asking never learns the Owner's account id, and the Owner sees only the requests waiting on their code. The
two private helpers run as their owner only. 57 checks in `tools/sql-verify/shared_join_codes_suite.sql`, under both
privilege variants. An architecture review on 2026-11-30, before any project had the file, found nothing critical; its
should-fix and smaller points are all in (the migration's header lists them).

## Security in one paragraph

The code is not a credential. Holding it lets an account with a verified email *ask*, and see the Owner's chosen name and
a hint of their email. Access is granted only by the Owner, to one account they can identify, on their own phone, behind
a confirmation that says what the person will see. A leaked code can at worst queue up to five requests the Owner turns
away, and "Not them" retires it. The guarantee of the email design ("no bearer token grants access") therefore still
holds, with a stronger identity check than an email match: the Owner sees exactly which account is asking.

## App

- `domain/JoinLink.kt` — the link and parsing (`JoinLinkTest`).
- `data/sharedspace` — models, the seven RPCs, the pending code and "asked here" in the store, the repository's
  `offerJoinCode` / `checkCode` / `askToJoin` / `cancelRequest` / `createJoinCode` / `admit` / `turnAway`.
- `feature/sharedspace/JoinCodeParts.kt` — the QR code (ZXing core, drawn on the phone), Google's code scanner, bright and
  awake while shown, polling, Share as a link. `JoinCodeScreens.kt` — the Owner's code card, "wants to join" card, the
  waiting card and the code review.
- `feature/onboarding` — the welcome's **Join a Shared Space**, and the code flow after signing in.
- Manifest: an App Links intent filter for `https://www.lucentoapp.com/join` (`autoVerify`). No new permission.

## Owner steps (NEXT_TASKS)

1. Paste the migration on lucento-test, then production (the SQL editor; check queries are in NEXT_TASKS).
2. Play Console › Test and release › App integrity › App signing: copy **App signing key certificate, SHA-256** for the
   website's `/.well-known/assetlinks.json`. Until it is published, links open the website's /join page, whose Open in
   Lucento button still works.
3. Two phones: docs/shared/TWO_DEVICE_TEST.md "Inviting with a code".
