# Terms of Use and Privacy Policy

The app carries both documents in plain language, in `feature/legal/LegalDocuments.kt`. They work offline.

**Status: draft (2026-11-07), pending legal review.** They describe what this version of Lucento actually does. The owner must review them, and
they should be checked legally, before Lucento is published on Google Play. Until then, they must not be presented as
final anywhere else, including the website.

## Where they appear

| Place | What happens |
|---|---|
| Create account (onboarding's "Use email instead" page, the invitation path, Settings › Cloud sync) | A checkbox reads "I agree to the Terms of Use and the Privacy Policy". Both names are links that open the document in a sheet. The account can't be created until it is ticked. |
| "Continue with Google", where it can create an account | A line under the buttons reads "By continuing with Google, you agree to the Terms of Use and the Privacy Policy." |
| Settings › Privacy › Legal | Both documents can be opened any time. |

A new email account records the agreement in its Supabase user metadata, with two fields:

- `terms_version`: `LegalDocuments.VERSION`, the date of the text.
- `terms_accepted_at`: an ISO instant.

Google accounts get no metadata, because their consent is given by continuing.

## Keeping them true

- When a feature changes what is collected, sent or kept, update the text in the same change.
- Bump `VERSION` and `UPDATED` whenever the meaning changes.
- The tests in `AccountFormTest` check only the structure. Accuracy is a review job.
- The website's `/privacy` page matches the in-app Privacy Policy (checked 2026-11-08: crash reports and usage counts, AI features, exchange rates, Lucento Shared, Google Play billing). Keep them in step whenever either changes.
- Version 2026-11-17: Ask Lucento's AI answers are on by default for a signed-in account and confirmed once before
  anything is sent (owner decision; docs/ASK.md "Consent (v3)"); Read messages with Gemini stays off until turned on
  (Lucento Pro). The Terms say "Gemini for the AI features you use". The website's `legal.ts`, homepage privacy table
  and FAQ change in the same release (lucento-website PR #36).
- Version 2026-11-22: cloud sync keeps the person's settings too (theme, features, name, default wallet and similar
  choices; docs/SYNC.md "Settings"), and the policy says what stays on each phone (the consents and the app lock). Not a
  new network path: the same opted-in sync. The website's `legal.ts` is regenerated and deployed with the release that
  carries settings sync (NEXT_TASKS).
- Version 2026-11-23 (0.5.16): the two texts dated 2026-11-22 together. "Scanning documents" (Lucento Scan, #125)
  says photos and PDFs are read on the phone, and that the first "Scan pages" has Google Play services download Google's
  document scanner. The cloud sync section adds settings (above). Re-dated because 0.5.15 carried the scanning text alone
  under 2026-11-22, so each date names one text. Not a new Lucento network path. The website's `legal.ts` is
  regenerated with this release.
- Version 2026-11-26 (0.5.20): "Rating, sharing and contacting us" (docs/HELP_AND_FEEDBACK.md). Once the listing is
  public, Lucento may ask Google Play to show its rating card after a save (a week of use, at most every 90 days); Play
  decides and keeps any rating, and Lucento never learns it. Rate, Share, Contact support and Lucento's pages only open
  other apps on a tap, and a support email starts with the app version, Android version and phone model, which the
  person can delete. Not a new Lucento network path. The website's `legal.ts` is regenerated with this release.

- Version 2026-11-30: Lucento Shared invitations are codes, shown as a QR code or sent as a link
  (docs/shared/JOIN_CODES.md). The policy says what each side sees before and after someone is let in (the person asking
  shares their chosen name and account email with the owner; before that they see the owner's name and part of the
  owner's email), that a code works for seven days and requests are kept with the Shared Space, and that "Scan their
  code" uses Google's code scanner in Play services (downloaded on first use; diagnostics as for the document scanner).
  Not a new Lucento network path: the same signed-in Lucento Shared calls. The website's `legal.ts` is regenerated with
  the release. It also carries #164's Gemini paid-tier wording (that PR's 2026-11-27 text): one date, 2026-11-30, for both.

## Keeping the website in step

The website's `/privacy` and `/terms` are generated from this file:

```sh
python tools/legal/export_legal.py ../lucento-website/src/data/legal.ts
```

Run it after every change here, in the same piece of work, and deploy the site with the app release that carries the
new text.

## Open before Google Play

1. ~~Contact address~~ **Done 2026-11-07:** lucentoapp@gmail.com (`LegalDocuments.CONTACT_EMAIL`, owner's choice).
2. ~~Deleting the account from inside the app~~ **Done 2026-11-07:** docs/ACCOUNT_DELETION.md. The owner applies the
   migration (NEXT_TASKS OT-15).
3. **Legal review**, still open, including:
   - the minimum age (the policy says Lucento isn't directed at children; Play's target audience is 18+);
   - the governing law and where Lucento is offered;
   - whether the limitation wording fits each market;
   - the developer name the documents and the deletion page use ("Lucento"), which must match the Play listing.
