package com.lucento.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lucento Shared codes (docs/shared/JOIN_CODES.md): only Lucento's own /join links count as codes. */
class JoinLinkTest {

    private val code = "AbCdEfGhIjKlMnOpQrSt-_"

    @Test
    fun `the link carries the code after the hash so the website never receives it`() {
        val url = JoinLink.url(code)
        assertEquals("https://www.lucentoapp.com/join#$code", url)
        assertEquals(code, JoinLink.codeFrom(url))
    }

    @Test
    fun `the forms a QR code, a shared message or the website's Open in Lucento button carry are all read`() {
        listOf(
            "https://www.lucentoapp.com/join#$code",
            "  https://www.lucentoapp.com/join#$code\n",
            "https://www.lucentoapp.com/join/#$code",
            "https://lucentoapp.com/join#$code",
            "HTTPS://WWW.LUCENTOAPP.COM/join#$code",
            "https://www.lucentoapp.com/join#code=$code",
            "https://www.lucentoapp.com/join?code=$code",
            "https://www.lucentoapp.com/join?utm_source=share&code=$code",
        ).forEach { assertEquals(it, code, JoinLink.codeFrom(it)) }
    }

    @Test
    fun `anything that isn't Lucento's own join link is not a code`() {
        listOf(
            null,
            "",
            "   ",
            code,
            "http://www.lucentoapp.com/join#$code",
            "https://www.lucentoapp.com.example.com/join#$code",
            "https://example.com/join#$code",
            "https://evil.example/www.lucentoapp.com/join#$code",
            "https://www.lucentoapp.com/joinx#$code",
            "https://www.lucentoapp.com/privacy#$code",
            "https://www.lucentoapp.com/join",
            "https://www.lucentoapp.com/join#short",
            "https://www.lucentoapp.com/join#has spaces in it here",
            "https://www.lucentoapp.com/join#bad*chars!AbCdEfGhIjKl",
            "https://www.lucentoapp.com/join?other=$code",
            "javascript:alert(1)//https://www.lucentoapp.com/join#$code",
            "lucento://join#$code",
            "WIFI:S:home;T:WPA;P:secret;;",
            "https://www.lucentoapp.com/join#" + "a".repeat(65),
            "https://www.lucentoapp.com/join#$code" + "x".repeat(600),
        ).forEach { assertNull(it.toString(), JoinLink.codeFrom(it)) }
    }

    @Test
    fun `server codes are 22 url-safe characters and pass the same check`() {
        assertTrue(JoinLink.isCode("AbCdEfGhIjKlMnOpQrStUv"))
        assertTrue(JoinLink.isCode("0123456789abcdef"))
        assertEquals(false, JoinLink.isCode("0123456789abcde"))
        assertEquals(false, JoinLink.isCode("AbCdEfGhIjKl+nOpQrStUv"))
    }
}
