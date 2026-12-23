# 13. 30-day growth monitoring plan

Day 0 is the day an approved listing or release goes live. Write that date down. Change one thing at a time where the plan says so, or the numbers can't be read.

## Rules before looking at any number

1. Show the count beside every percentage. "3 of 21", never "14%" alone.
2. Leave out the closed-test panel and owner accounts.
3. Use one country and one traffic source when comparing before and after.
4. Below the "needed" column, write "too early", not a conclusion.

## What to watch

| Metric | Where | How often | Needed before judging | Act when |
|---|---|---|---|---|
| Category search positions (budget tracker, expense tracker, voice expense tracker, offline expense tracker) | Signed-out Play search, US and PH | Weekly | Six weekly checks | No position at all after 6 weeks: try the next title |
| Google Play Search as a traffic source | Play Console, Statistics | Weekly | Any value above none | It appears: read the search terms |
| Impressions by source | Play Console | Weekly | Trend over 4 weeks | Explore fades with nothing replacing it: outreach matters more |
| Listing conversion | Play Console, Conversion analysis | Weekly | About 360 visitors per version to see a 10-point change | Falls clearly below the earlier range: put the old listing back |
| First opens against installs | Play Console | Weekly | About 50 installs | Under 70 percent with reinstalls removed |
| Next-day return | Play Console, Retention | Weekly | About 60 new users for plus or minus 10 points | Range sits wholly below the peer median |
| Day 7 return | Play Console | From day 14 | About 60 new users | Same |
| Crashes, all types, all versions | Play Console, Crashes and ANRs, **with background crashes shown** | Twice a week for 2 weeks, then weekly | One is enough | Any new crash on the live build |
| Opted-in setup steps, first entry, next-day return | `usage_events` in Supabase | Weekly | About 30 opted-in installs to see a pattern, a few hundred to compare | Most people who see `quick` never reach `quick_done` |
| Accounts with synced data | Supabase, counts only | Every 2 weeks | 20 public accounts | Still none: explain sync at sign-in |
| Ratings and reviews | Play Console | Weekly | One is enough | Reply to every review |

## Week by week

| When | Do | Don't |
|---|---|---|
| Day 0 | Record the date, build number, listing version and current figures | Change the title or text again in the same month as the screenshots |
| Days 1 to 3 | Check crashes daily. Install from Play on one real phone and record an expense | Judge conversion |
| Day 7 | First weekly check. Search positions, crashes, first opens | Run a store test |
| Day 14 | First next-day return worth reading if there are 60 new users. Read setup steps from people who opted in | Compare against the test-panel period |
| Day 21 | Weekly check. Talk to three to five new users if any write in | Add features from one comment |
| Day 28 to 30 | One-page review: found, installed, opened, recorded, came back. Pick **one** next change | Change title and images together |

## Questions the 30 days should answer

1. Does any category search show Lucento?
2. Do more visitors install with the new listing, within the uncertainty?
3. Among people who share usage counts, how many reach a first entry?
4. Is the billing crash gone?

It will probably **not** settle long-term retention, premium conversion, or which feature keeps people. There won't be enough users.
