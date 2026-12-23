# 05. Retention and analytics audit

The product and code side. **Production figures are not in this copy**, by Jerald's choice; they are in the private project files.

## Verdict

**Lucento could not see its own setup or first use.** The event system is careful and private, but its only switch was in Settings, after setup. So setup steps could never be reported, and "started" counted people who opted in, not people who began. That is fixed on the branch without collecting anything new.

## What exists

Opt-in only. A random install number, an event name, a short number, the app version. Kept 90 days, and deleted when sharing is turned off.

| Event | Meaning | Problem found | Now |
|---|---|---|---|
| `onboarding_started` | A new person began setup | Sent when someone opted in later, from Settings | Sent only on a real first setup |
| `onboarding_step_viewed` | A setup page opened | Impossible to receive: sharing was still off during setup | Works for people who agree on the new page. New steps `quick` and `quick_done` show it opened and finished |
| `first_entry_saved` | First transaction | Works, but only after opting in | Reachable from the first minute |
| `d1_return`, `d7_return` | Opened again after about 1 or 7 days | Works for people who opted in | Same |
| `first_week_card_step_done` | A getting started step was completed | None | Same |
| `budget_suggestion_shown`, `_accepted` | A budget suggestion | None | Same |

**No event was added.** `quick` and `quick_done` are values of an existing event, so the database, the privacy policy and Play's Data safety answers still describe what is sent.

## Safeguards checked

| Rule | Result |
|---|---|
| Nothing before consent | Holds. Events are neither queued nor sent while sharing is off |
| No amounts, notes, wallet names, receipts or recordings | Holds. Only four short fields are allowed: step, milliseconds, day, count |
| Works offline | Holds. Up to 40 events wait on the phone |
| Turning it off | The queue is emptied at once, and the server copy is deleted, with a retry if offline |
| No sign-in needed | Holds |
| Reads like what it does | The first wording on the new page named only setup pages. Review caught it, and it now names first entry and return visits too |

## Remaining gaps

| Gap | Why it matters | Recommendation |
|---|---|---|
| One refused event holds back the ones behind it | Counts can stop silently | Pull request 153 fixes it. It conflicts with `main` and needs a Data safety step |
| No "second entry on another day" | It is the stronger activation sign | Add after 153, with the database and policy changes together |
| No "budget created" or "account added" | Feature adoption is invisible | `first_week_card_step_done` covers it for new people. Enough for now |
| No paywall or session events | Premium questions can't be answered | Wait. There are too few people to learn from |

## What can be known, and when

| Question | From history | After the next release |
|---|---|---|
| Installs, first opens, active users, returns | Yes, Play Console | Yes |
| Where setup stops | No, and it can't be recovered | Yes, for people who agree |
| Time to a first expense | No | Yes, for people who agree |
| Which action predicts staying | No | Only with a few hundred people |

People who agree to share are not everyone. Never present their rates as the rate for all users.

## Retention: what the app already does well

| Reason to come back | In the app | Easy to find? |
|---|---|---|
| "Can I spend today?" | Safe to spend, on Home and Budget | Below the fold on Home |
| Recording quickly | Home-screen widgets, voice, scan | Widgets are easy to miss |
| Bills coming up | Scheduled items | From Home's shortcuts |
| A calm monthly habit | Check-in card, monthly recap, Milestones | Appears by itself at month end |
| Two people, one picture | Lucento Shared | Pro, from the menu |

**The gap is discovery, not features.**

## Recommendations

1. Put Safe to spend higher on Home (09, waits for Jerald).
2. Let people set their own reminder. Off by default, one a day at most, plain words. Needs a notification permission, so it is a proposal.
3. Mention the widget once, after a few entries, on the getting started card.
4. Tell signed-in people that sync has its own switch.

**Not recommended:** streaks, daily badges, "you haven't recorded" messages, or anything that makes missing a day feel like failing.
