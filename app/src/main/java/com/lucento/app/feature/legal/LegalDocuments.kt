package com.lucento.app.feature.legal

/**
 * Lucento's Terms of Use and Privacy Policy, in plain language, as they apply to this version of the app (see
 * docs/LEGAL.md). Shown from account creation (where agreeing is required), and from Settings › Privacy.
 *
 * They describe what the app actually does; when a feature changes what is collected or sent, update the text here and
 * bump [VERSION] in the same change. A new account records the version it agreed to.
 */
object LegalDocuments {
    /** Recorded with each new email account (`terms_version` in the account's metadata). */
    const val VERSION = "2026-11-30"
    const val UPDATED = "30 November 2026"

    /**
     * What Google does with AI content. One sentence, shown in the policy and in every AI consent (security audit F-05).
     * The Gemini key has been on Google's paid tier since 27 Nov 2026 (OT-31), so this follows the Gemini API Additional
     * Terms for Paid Services (effective 23 Mar 2026): no use to improve Google's products, logs kept for a limited time
     * only for misuse and legal disclosures. Until then it said Google may keep and read it (free tier). If the key ever
     * goes back to the free tier, the old wording must come back first (docs/ASK.md).
     */
    const val GEMINI_DATA_USE =
        "Lucento uses Gemini’s paid service: Google doesn’t use what Gemini receives to improve its products, and " +
            "keeps it only for a limited time, to prevent misuse and where the law requires."

    /** Where questions, privacy requests and account-deletion requests go (Play's privacy point of contact). */
    const val CONTACT_EMAIL = "lucentoapp@gmail.com"

    /** The public page for deleting an account without the app (Play's "Delete account URL"). */
    const val DELETE_ACCOUNT_URL = "https://www.lucentoapp.com/delete-account"

    data class Section(val title: String, val items: List<String>)

    data class Document(val title: String, val intro: String, val sections: List<Section>)

    val terms = Document(
        title = "Terms of Use",
        intro = "These terms cover your use of the Lucento app, its optional online services and Lucento Pro. By " +
            "creating a Lucento account or buying Lucento Pro you agree to them.",
        sections = listOf(
            Section(
                "What Lucento is",
                listOf(
                    "Lucento helps you record and understand your own money: wallets, spending, budgets, goals, debts " +
                        "and scheduled payments. It works fully on your phone; an account is optional and only needed for " +
                        "cloud sync, Lucento Shared and the AI features.",
                    "Lucento doesn’t connect to your bank, move money or make payments. Everything in it is what you " +
                        "entered or imported.",
                ),
            ),
            Section(
                "Not financial advice",
                listOf(
                    "Totals, budgets, projections, insights and Ask Lucento answers are information to help you think, " +
                        "not financial, investment, tax or legal advice. They can be wrong, especially when entries are " +
                        "missing or exchange rates are out of date.",
                    "Check anything important — and talk to a qualified adviser — before making a financial decision.",
                ),
            ),
            Section(
                "Your account",
                listOf(
                    "Use an email address you own and keep your password to yourself. You’re responsible for what " +
                        "happens with your account.",
                    "One account is for one person. To share your finances with someone, use Lucento Shared instead of " +
                        "sharing a password.",
                    "You can stop using Lucento at any time. Signing out removes your account’s data from that phone.",
                    "You can delete your account at any time in Settings › Cloud sync › Delete account, or by writing to " +
                        "us. It deletes the account and everything stored with it in Lucento’s cloud.",
                ),
            ),
            Section(
                "Your data",
                listOf(
                    "Your records are yours. We store a copy only to provide the features you turn on, as described in the " +
                        "Privacy Policy.",
                    "Keep a backup of anything you can’t afford to lose — cloud sync or a backup file from Settings › Your " +
                        "data. We work hard to protect your records, but we can’t promise they will never be lost.",
                ),
            ),
            Section(
                "Lucento Shared",
                listOf(
                    "When you share your finances, the people you let in can see and change the shared records. An " +
                        "invite code only lets someone ask to join: let in only people you trust. The owner can remove " +
                        "access at any time.",
                ),
            ),
            Section(
                "Lucento Pro and purchases",
                listOf(
                    "Lucento’s core features are free. Lucento Pro is sold through Google Play as a subscription (monthly " +
                        "or yearly) or as a one-time Lifetime purchase. The price, in your currency, is shown in the app " +
                        "and by Google Play before you pay.",
                    "Subscriptions renew automatically until you cancel them in Google Play (Payments & subscriptions › " +
                        "Subscriptions). When a free trial is offered, it becomes a paid subscription at its end unless " +
                        "you cancel before then. Cancelling stops the next renewal; Pro stays until the end of the period " +
                        "you paid for. Deleting the app or your Lucento account doesn’t cancel a subscription.",
                    "Lifetime unlocks every Pro feature on your phone with no end date, and includes 12 months of the " +
                        "online services (cloud sync, Lucento Shared and the Pro AI allowance). After those 12 months, " +
                        "the online services continue with the optional Lucento Cloud add-on.",
                    "Google Play processes payments, refunds and billing under its own terms and refund policy. Lucento " +
                        "never sees your card or payment details.",
                    "A purchase belongs to the Lucento account that first confirmed it. If you need it on a different " +
                        "account, write to us.",
                ),
            ),
            Section(
                "Fair use",
                listOf(
                    "Don’t try to reach other people’s data, disrupt or overload Lucento’s services, or use them for " +
                        "anything unlawful. AI features have an allowance that depends on your plan.",
                    "We may suspend an account that abuses the service.",
                ),
            ),
            Section(
                "Services Lucento relies on",
                listOf(
                    "Online features use other companies’ services: Supabase (accounts and sync), Google (sign-in, " +
                        "Google Play purchases, and Gemini for the AI features you use), Resend (account emails), " +
                        "Vercel (Lucento’s server) and public exchange-rate sources. They may be unavailable at times.",
                ),
            ),
            Section(
                "Changes and availability",
                listOf(
                    "Features may change or stop, and online services may be interrupted. Your records on your phone " +
                        "keep working without them.",
                    "When these terms change in a way that matters, we’ll tell you in the app before the change applies.",
                ),
            ),
            Section(
                "Responsibility",
                listOf(
                    "Lucento is provided as it is. As far as the law allows, we aren’t responsible for losses from " +
                        "decisions based on what the app shows, or from data you didn’t back up. Nothing here limits rights " +
                        "you have under consumer law where you live.",
                ),
            ),
            Section(
                "Contact",
                listOf(
                    "Questions, requests and complaints: email $CONTACT_EMAIL.",
                ),
            ),
        ),
    )

    val privacy = Document(
        title = "Privacy Policy",
        intro = "Lucento is built to work without sending your money anywhere. This explains what stays on your phone, " +
            "what leaves it, and when — only for the features you choose.",
        sections = listOf(
            Section(
                "On your phone",
                listOf(
                    "Your wallets, transactions, budgets, goals, debts, scheduled payments and settings are stored in a " +
                        "database on your phone. Every core feature works offline.",
                    "Scanned receipts, bills and statements, and PDFs you import, are read on your phone and aren’t " +
                        "uploaded (see “Scanning documents”). A profile photo stays on your phone too.",
                    "Lucento doesn’t use Android’s automatic cloud backup, so nothing is copied to a backup you didn’t " +
                        "choose.",
                ),
            ),
            Section(
                "Voice input",
                listOf(
                    "When you tap the microphone, your phone’s speech service — Google’s on most phones, not Lucento — " +
                        "turns what you say into text, and Lucento receives only the text. Lucento asks it to work " +
                        "offline.",
                    "Lucento asks for Android’s microphone permission so it can listen until you’ve finished, and uses it " +
                        "only while its listening screen is open. It never keeps or sends a recording. If you don’t allow " +
                        "it, the speech service’s own window listens instead.",
                    "Some phones can’t do that offline. If you turn on online voice (Lucento asks first, and you can turn " +
                        "it off in Settings › Privacy), the speech service may send your recording to Google to turn it " +
                        "into text, under Google’s own privacy policy.",
                ),
            ),
            Section(
                "Scanning documents and codes",
                listOf(
                    "Photos and scans of receipts, bills and statements are read on your phone by Google’s ML Kit, which " +
                        "is built into Lucento. Lucento deletes its own copy of a photo once it has been read.",
                    "A PDF you import is read where it is on your phone; it isn’t copied or uploaded. If it is locked, " +
                        "its password is used once to open it and isn’t kept.",
                    "“Scan pages” uses Google’s document scanner, part of Google Play services: the first time you use " +
                        "it, Play services downloads it from Google. Scanning happens on your phone and the pages come " +
                        "straight back to Lucento.",
                    "“Scan their code” in Lucento Shared uses Google’s code scanner, also part of Google Play services: " +
                        "the first time you use it, Play services downloads it from Google. The camera view stays inside " +
                        "Play services, and Lucento receives only the text the code holds.",
                    "ML Kit, the document scanner and the code scanner may send Google technical diagnostics — such as your phone’s model, " +
                        "Android and app version, how long a scan took, and error codes — never the images or the text " +
                        "read from them.",
                    "To suggest a category and an account, Lucento compares a scan with your own saved transactions and " +
                        "the merchant lists built into the app, on your phone. Nothing is learned or kept beyond the " +
                        "transactions you save, and none of it is sent anywhere.",
                ),
            ),
            Section(
                "Your account (optional)",
                listOf(
                    "Creating an account stores your email address, a scrambled form of your password (never the password " +
                        "itself), when you agreed to these terms, and — for Google sign-in — the name and picture link on " +
                        "your Google account.",
                    "We send emails only about your account: the link to verify your address, a welcome note when the " +
                        "account is new, a code to reset your password when you ask for one, and a confirmation when you " +
                        "buy Lucento Pro. Lucento’s server reads your address " +
                        "from your account and our email provider, Resend, delivers them. They never include your records.",
                    "When you choose a password, Lucento checks it against known data leaks by sending only the first five " +
                        "characters of a scrambled version (Have I Been Pwned). Your password is never sent there.",
                ),
            ),
            Section(
                "Cloud sync (with an account)",
                listOf(
                    "With sync on, a copy of your records is kept in Lucento’s cloud database (Supabase), so they’re backed " +
                        "up and the same on every phone you sign in to.",
                    "Your settings are kept there too — your theme, the features you use, your name, your default wallet " +
                        "and similar choices — so a new phone starts the way you left the old one. What you allowed on a " +
                        "phone, like crash reports, online voice, AI answers or reading messages with Gemini, and your app " +
                        "lock stay on that phone.",
                    "Database rules let only your signed-in account — and people you share with through Lucento Shared — " +
                        "read or change your records.",
                    "Signing out removes your account’s data from that phone; the cloud copy stays for when you sign in " +
                        "again. The cloud copy is kept while your account exists.",
                ),
            ),
            Section(
                "Lucento Shared",
                listOf(
                    "Members of a Shared Space see its records and the name each member chose.",
                    "To invite someone, the owner shows an invite code as a QR code or sends it as a link. Someone who " +
                        "asks to join with it shares the name they chose and their account’s email address with the owner, " +
                        "who decides whether to let them in. Until then they see only the owner’s name and part of the " +
                        "owner’s email address. A code works for seven days; requests are kept with the Shared Space.",
                    "Invitations sent by email from earlier versions of Lucento keep the address they were sent to until " +
                        "they are accepted, declined or expire.",
                ),
            ),
            Section(
                "Lucento Pro purchases",
                listOf(
                    "Google Play handles the payment. Lucento receives from Google Play what you bought, its order number, " +
                        "status and dates, and a purchase token — never your card or payment details.",
                    "Lucento’s server checks each purchase with Google and keeps, with your account, the plan it gives, " +
                        "the order number and a scrambled form of the purchase token. When you buy while signed in, the " +
                        "app gives Google Play a scrambled form of your account id so the purchase can be matched to you.",
                    "Signed in or not, while you’re online the app also asks Lucento’s server every few hours whether " +
                        "the Pro purchase on your phone is still valid, so a refunded purchase doesn’t stay unlocked. It " +
                        "sends Google Play’s signed record of that purchase (what you bought, its order number, status, " +
                        "dates and purchase token), never your records. The server asks Google and keeps only its answer, " +
                        "the product and a scrambled form of the purchase token, with no account or name.",
                    "Your plan is also kept on your phone, sealed with Android’s keystore, so Pro works offline. Lucento’s " +
                        "server needs to confirm the purchase within 3 days of buying it, then at least once every 90 days; " +
                        "until it can, Pro pauses on that phone. Your records are never touched.",
                    "Google Play’s billing component, built into the app, sends Google its own diagnostics, as in every " +
                        "app that sells through Google Play. Google Play keeps its own purchase records under Google’s " +
                        "privacy policy.",
                ),
            ),
            Section(
                "Exchange rates",
                listOf(
                    "For wallets in other currencies, Lucento downloads public exchange rates (jsDelivr’s currency data, " +
                        "with Frankfurter as a fallback). Only currency codes and dates are requested — nothing about you " +
                        "or your money. This is on by default; turn it off in Settings › Money.",
                ),
            ),
            Section(
                "AI features (Google’s Gemini)",
                listOf(
                    "Read messages with Gemini (Lucento Pro) is off until you turn it on. It sends the message you type " +
                        "or speak, today’s date, your main currency and your category and account names to Lucento’s " +
                        "server, which asks Google’s Gemini to read it.",
                    "Ask Lucento’s AI answers are on for a signed-in account, but nothing is sent until you confirm your " +
                        "first question: Ask Lucento shows what would be sent and waits for you. From then on, your " +
                        "questions go with a summary of your finances, including your transactions from the last 60 days.",
                    "Lucento’s server doesn’t keep these messages; it counts each account’s requests per day for the " +
                        "plan’s allowance. You can turn either feature off at any time, in Settings or, for AI answers, in " +
                        "Ask Lucento.",
                    "$GEMINI_DATA_USE If that isn’t acceptable to you, keep Ask Lucento’s answers on your phone and leave " +
                        "Read messages with Gemini off: everything else in Lucento works without them.",
                ),
            ),
            Section(
                "Crash reports and usage counts (off until you turn them on)",
                listOf(
                    "Crash reports send what went wrong in the app’s code — never amounts, names or notes — to Google " +
                        "Firebase Crashlytics.",
                    "Usage counts send event names and timings (such as which setup screen was opened), with a random " +
                        "number for this install and the app version — never amounts or what you type. They’re kept for " +
                        "90 days, and turning them off deletes what was sent.",
                ),
            ),
            Section(
                "Rating, sharing and contacting us",
                listOf(
                    "Once Lucento is public on Google Play, it may ask Google Play to show its rating card after you " +
                        "save — only after a week of use, and at most once every 90 days. Google Play decides whether " +
                        "the card appears. A rating or review you give goes to Google Play under your Google account; " +
                        "Lucento never learns whether or how you rated it.",
                    "Rate Lucento, Share Lucento, Contact support and Lucento’s pages open Google Play, your share " +
                        "sheet, your email app or your browser, only when you tap them; Lucento itself sends nothing. A " +
                        "support email starts with the app version, Android version and phone model below your " +
                        "message, and you can delete them before sending.",
                ),
            ),
            Section(
                "Deleting your account and data",
                listOf(
                    "In the app: Settings › Cloud sync › Delete account. It deletes your account and everything stored " +
                        "with it on Lucento’s servers straight away — your synced records, plan records, Shared Space and " +
                        "AI request counts — and erases this phone’s records.",
                    "Without the app: follow the steps at $DELETE_ACCOUNT_URL, or email $CONTACT_EMAIL from your " +
                        "account’s address. We delete the account within 30 days and reply to confirm.",
                    "Usage counts aren’t linked to your account: they’re deleted after 90 days, or as soon as you turn " +
                        "them off. Short-lived technical logs at our hosting providers expire on their own. Records on a " +
                        "phone without an account stay on it until you delete them or the app.",
                ),
            ),
            Section(
                "Children",
                listOf(
                    "Lucento is made for adults managing their own money and isn’t directed at children.",
                ),
            ),
            Section(
                "Sharing",
                listOf(
                    "We don’t sell your data or use it for advertising. The services named here handle it only to run " +
                        "the features you use.",
                ),
            ),
            Section(
                "Changes and contact",
                listOf(
                    "When this policy changes in a way that matters, we’ll tell you in the app.",
                    "Privacy questions and data requests: email $CONTACT_EMAIL.",
                ),
            ),
        ),
    )
}
