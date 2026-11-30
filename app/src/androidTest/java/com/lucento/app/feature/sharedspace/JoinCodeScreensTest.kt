package com.lucento.app.feature.sharedspace

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.lucento.app.core.designsystem.theme.LucentoTheme
import com.lucento.app.core.designsystem.theme.Spacing
import com.lucento.app.data.sharedspace.JoinCode
import com.lucento.app.data.sharedspace.JoinCodePreview
import com.lucento.app.data.sharedspace.JoinRequest
import com.lucento.app.data.sharedspace.JoinRequestStatus
import com.lucento.app.data.sharedspace.MyJoinRequest
import com.lucento.app.domain.JoinLink
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Inviting with a code (docs/shared/JOIN_CODES.md), rendered directly: a real code needs two signed-in accounts on a
 * server this environment doesn't have. Checks the Owner's QR code reads back as the link from the pixels on screen,
 * that letting someone in is confirmed first, and saves screenshots to /data/local/tmp/lucento-shots for review.
 */
@RunWith(AndroidJUnit4::class)
class JoinCodeScreensTest {

    @get:Rule
    val compose = createComposeRule()

    private val taps = mutableListOf<String>()
    private val code = JoinCode("c1", "AbCdEfGhIjKlMnOpQrStUv", "2026-11-30T10:00:00Z", "2026-12-07T10:00:00Z")
    private val pat = JoinRequest("q1", "Pat", "pat.santos@example.com", "2026-11-30T10:02:00Z")

    private fun ownerPage(dark: Boolean, requests: List<JoinRequest>) {
        compose.setContent {
            LucentoTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = Spacing.gutter, vertical = Spacing.lg),
                    ) {
                        requests.forEach { request ->
                            JoinRequestCard(
                                request = request,
                                ownerName = "Olivia",
                                busy = false,
                                onLetIn = { taps += "let-in:${request.id}" },
                                onTurnAway = { taps += "not-them:${request.id}" },
                            )
                            Spacer(Modifier.height(Spacing.section))
                        }
                        InviteCodeCard(code = code, busy = false, onShare = { taps += "share" }, onWithdraw = { taps += "withdraw" })
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun theOwnersQrCodeReadsBackAsTheJoinLink() {
        ownerPage(dark = false, requests = emptyList())
        shot("join-01-owner-code-light")
        val bitmap = compose.onNodeWithContentDescription("QR code that lets someone ask to join", substring = true)
            .captureToImage().asAndroidBitmap()
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        val read = QRCodeReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(bitmap.width, bitmap.height, pixels))))
        assertEquals(JoinLink.url(code.code), read.text)

        compose.onNodeWithText("Share as a link").performScrollTo().performClick()
        compose.onNodeWithText("Withdraw code").performScrollTo().performClick()
        assertEquals(listOf("share", "withdraw"), taps)
    }

    @Test
    fun theQrCodeStaysDarkOnWhiteInTheDarkTheme() {
        ownerPage(dark = true, requests = emptyList())
        shot("join-02-owner-code-dark")
        val bitmap = compose.onNodeWithContentDescription("QR code that lets someone ask to join", substring = true)
            .captureToImage().asAndroidBitmap()
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        val read = QRCodeReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(bitmap.width, bitmap.height, pixels))))
        assertEquals(JoinLink.url(code.code), read.text)
    }

    @Test
    fun lettingSomeoneInIsConfirmedFirst_andNotThemAnswersAtOnce() {
        ownerPage(dark = false, requests = listOf(pat))
        compose.onNodeWithText("Pat wants to join").assertExists()
        compose.onNodeWithText("Signed in as pat.santos@example.com", substring = true).assertExists()
        shot("join-03-owner-request")

        compose.onNodeWithText("Let Pat in").performClick()
        compose.onNodeWithText("Let Pat in?").assertExists()
        shot("join-04-owner-confirm")
        assertEquals(emptyList<String>(), taps)
        compose.onNodeWithText("Let in").performClick()
        assertEquals(listOf("let-in:q1"), taps)

        compose.onNodeWithText("Not them").performClick()
        assertEquals(listOf("let-in:q1", "not-them:q1"), taps)
    }

    private fun review(review: CodeReview, closesOwnSpace: Boolean = false, blockedNote: String? = null) {
        compose.setContent {
            LucentoTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    JoinCodeReview(
                        review = review,
                        suggestedName = "Pat",
                        myEmail = "pat.santos@example.com",
                        unsynced = 0,
                        busy = false,
                        message = null,
                        onAsk = { taps += "ask:$it" },
                        onRetry = { taps += "retry" },
                        onClose = { taps += "close" },
                        closesOwnSpace = closesOwnSpace,
                        blockedNote = blockedNote,
                    )
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun theReviewSaysWhoseSpaceAndThatNothingIsSharedUntilLetIn() {
        review(CodeReview.Ready(JoinCodePreview(code.code, "Olivia", "o•••@example.com", "2026-12-07T10:00:00Z")))
        compose.onNodeWithText("Olivia invited you to share finances").assertExists()
        compose.onNodeWithText("Nothing is shared until Olivia lets you in", substring = true).assertExists()
        shot("join-05-review-top")
        compose.onNodeWithText("Ask to join").performScrollTo()
        shot("join-06-review-bottom")
        compose.onNodeWithText("Ask to join").performClick()
        assertEquals(listOf("ask:Pat"), taps)
    }

    @Test
    fun aCodeThatDoesntWorkSaysSoAndOffersAWayOut() {
        review(CodeReview.Failed(code.code, "code_invalid"))
        compose.onNodeWithText("This code can’t be used").assertExists()
        compose.onNodeWithText("Try again").assertDoesNotExist()
        shot("join-07-review-invalid")
        compose.onNodeWithText("Not now").performClick()
        assertEquals(listOf("close"), taps)
    }

    @Test
    fun waitingSaysWhoDecidesAndCanBeCancelled() {
        compose.setContent {
            LucentoTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.fillMaxSize().padding(horizontal = Spacing.gutter, vertical = Spacing.lg)) {
                        WaitingCard(
                            request = MyJoinRequest("q1", JoinRequestStatus.PENDING, "Pat", "Olivia", "o•••@example.com", "2026-11-30T10:02:00Z", null),
                            myEmail = "pat.santos@example.com",
                            busy = false,
                            onCancel = { taps += "cancel" },
                        )
                    }
                }
            }
        }
        compose.onNodeWithText("Waiting for Olivia").assertExists()
        shot("join-08-waiting")
        compose.onNodeWithText("Cancel request").performClick()
        assertEquals(listOf("cancel"), taps)
    }

    private fun shot(name: String) {
        compose.waitForIdle()
        Thread.sleep(300)
        val ui = InstrumentationRegistry.getInstrumentation().uiAutomation
        ui.executeShellCommand("mkdir -p /data/local/tmp/lucento-shots").close()
        ui.executeShellCommand("screencap -p /data/local/tmp/lucento-shots/$name.png").close()
        Thread.sleep(500)
    }
}
