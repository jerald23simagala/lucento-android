package com.lucento.app.domain

/**
 * Lucento Shared codes (docs/shared/JOIN_CODES.md): the link that a QR code and "Share as a link" carry, and reading a
 * code back out of whatever was scanned or opened. Pure, so it is unit-tested on the JVM.
 *
 * The code sits after "#", which browsers never send to a server, so the website's /join page never receives it. That
 * page's "Open in Lucento" button hands the code over as "?code=" inside an Android intent it builds on the phone, so
 * both forms are accepted here. A code only lets someone ask to join; the Owner lets them in.
 */
object JoinLink {
    const val HOST = "www.lucentoapp.com"
    const val PATH = "/join"

    /** 22 url-safe characters from the server (supabase/migrations/20261130120000_shared_join_codes.sql), 16–64 allowed. */
    private val CODE = Regex("^[A-Za-z0-9_-]{16,64}$")

    /** lucentoapp.com redirects to www; a link typed or pasted without "www" still counts. */
    private val HOSTS = setOf(HOST, "lucentoapp.com")

    /** The link for [code], as a QR code and a shared message carry it. */
    fun url(code: String): String = "https://$HOST$PATH#$code"

    fun isCode(text: String): Boolean = CODE.matches(text)

    /**
     * The code in [text] — a scanned QR code or an opened link — or null when it isn't a Lucento Shared link. Only https
     * links to Lucento's own /join page count, so a look-alike code from another app or site is never taken for one.
     */
    fun codeFrom(text: String?): String? {
        val raw = text?.trim().orEmpty()
        if (raw.isEmpty() || raw.length > 512) return null
        val uri = runCatching { java.net.URI(raw) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        if (uri.host?.lowercase() !in HOSTS) return null
        if (uri.rawPath.orEmpty().trimEnd('/') != PATH) return null
        val fromFragment = uri.rawFragment?.removePrefix("code=")
        val fromQuery = uri.rawQuery?.split('&')?.firstNotNullOfOrNull { part ->
            part.split('=', limit = 2).takeIf { it.size == 2 && it[0] == "code" }?.get(1)
        }
        return listOfNotNull(fromFragment, fromQuery).firstOrNull { CODE.matches(it) }
    }
}
