# 14. Decisions for Jerald

**Already decided on 23 December:** the title "Lucento: Voice Expense Tracker", publishing the new listing on both pages (title, text, images and feature graphics), Lumi as the new mascot, today's app icon stays, and production figures stay out of the public repository.

Nothing below has been done, unless its row says so. Each has a recommendation.

| # | Decision | Recommendation | Why | If you wait |
|---|---|---|---|---|
| 1 | Bring the live build's fixes into `main` (pull requests 186, 187, 188) | **Yes, first** | `main` is behind the version people have. Releasing from `main` would bring back the setup crash | The risk stays until the next release |
| 2 | New store screenshots, feature graphic and description | **Approved.** Phone images and text are in Google's review. Tablet and foldable images follow | The live first image is generic and hides the best feature (07) | Visitors keep seeing the weaker listing |
| 3 | Publish the title you chose, "Lucento: Voice Expense Tracker" | **Approved** with the listing. No trademark search has been done, so do that soon | A less crowded search that the app truly answers (06) | Still absent from category searches |
| 4 | Plain English on the Philippine page, without gastos, ipon or utang | **Approved** with the listing | It matches how you want Lucento to sound. The cost: the page no longer names words some people there search for, though Lucento does not appear for them today | Today's text stays |
| 5 | Make the quick start the default way in | **Yes** | One page instead of a dozen. The full setup stays one tap away. **You reverted a shorter first run in October**, and asked for the storage choice in November, so this needs your eye | The longer setup stays live |
| 6 | Ask about anonymous usage counts on that page, off by default | **Yes** | Without it setup stays invisible | No answer about setup, again |
| 7 | Release the branch as the next version | **Yes, after 1 and 5** | It also carries the billing crash fix | The crash stays live |
| 8 | Pull request 153, usage counts that survive a refused event | **Yes, next** | Needs a conflict resolved and your Data safety step | Counts can stop silently |
| 9 | Safe to spend above net worth on Home | **Yes, as a separate change** | It is the daily question. You chose today's order recently | None |
| 10 | Lumi's release | **After you've seen the screens** | It is on its own branch on your computer. Today's mascot stays until you approve | None |
| 11 | Send Lumi's branch to GitHub | **Yes** | The repository is public, so it waits for your word. Until then it exists only on this computer | A lost disk loses it |
| 12 | Shorter store video that opens on typing | **Later** | Play autoplays only the first 30 seconds | None |
| 13 | A reminder people can set for themselves | **Later, opt-in only** | Helps memory without pressure, but adds a permission | None |

## Things you should know about your files

- This computer's checkout was on `release/0.5.1`. It is now on `claude/project-thread-30x8la`.
- 26 untracked files had the same names as files on the branch. They were copied to `artifacts/preserved-untracked-2026-12-22/`, with a list. Five differ from the branch's versions, so look there if something of yours seems missing.
- Your uncommitted change to `gradle.properties` was left alone and not committed.
