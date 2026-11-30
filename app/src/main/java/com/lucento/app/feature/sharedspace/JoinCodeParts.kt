package com.lucento.app.feature.sharedspace

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.lucento.app.domain.JoinLink
import kotlinx.coroutines.delay
import kotlin.math.floor

/*
 * The pieces behind inviting with a code (docs/shared/JOIN_CODES.md): drawing the Owner's QR code, opening Google's code
 * scanner, keeping the screen bright and awake while a code is shown, asking the server again while someone waits, and
 * sharing the code as a link.
 */

/**
 * A QR code for [content], drawn on the phone with ZXing's encoder: nothing is fetched or sent. Always dark modules on
 * white with a quiet zone, whatever the theme — camera apps read dark-on-light reliably, and many can't read a code
 * drawn light-on-dark — so these two colours are a scanning requirement, not design tokens.
 */
@Composable
fun QrCode(content: String, contentDescription: String, modifier: Modifier = Modifier) {
    val matrix = remember(content) { encodeQr(content) }
    Canvas(
        modifier
            .aspectRatio(1f)
            .clearAndSetSemantics {
                this.contentDescription = contentDescription
                role = Role.Image
            },
    ) {
        drawRect(QR_LIGHT)
        val m = matrix ?: return@Canvas
        val modules = m.width
        // Whole pixels per module, from a whole-pixel origin: every edge falls between pixels, so anti-aliasing leaves no
        // light seams between neighbouring modules (seams break the finder patterns a camera looks for, as the first
        // on-device test showed). What's left over is shared out as the quiet zone around the code.
        val cell = floor(size.minDimension / (modules + QUIET_ZONE * 2)).coerceAtLeast(1f)
        val left = floor((size.width - cell * modules) / 2f)
        val top = floor((size.height - cell * modules) / 2f)
        for (y in 0 until modules) {
            // A row's dark modules side by side become one rectangle, so there are no edges inside a run at all.
            var x = 0
            while (x < modules) {
                if (!m[x, y]) {
                    x++
                    continue
                }
                val start = x
                while (x < modules && m[x, y]) x++
                drawRect(QR_DARK, topLeft = Offset(left + start * cell, top + y * cell), size = Size((x - start) * cell, cell))
            }
        }
    }
}

/** One bit per module (no margin: [QrCode] draws the quiet zone), medium error correction. Null if it can't be encoded. */
internal fun encodeQr(content: String): BitMatrix? = runCatching {
    QRCodeWriter().encode(
        content,
        BarcodeFormat.QR_CODE,
        0,
        0,
        mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M, EncodeHintType.MARGIN to 0),
    )
}.getOrNull()

private val QR_DARK = Color(0xFF111111)
private val QR_LIGHT = Color.White

/** The QR standard's quiet zone, in modules. */
private const val QUIET_ZONE = 4

/**
 * Google's code scanner, from Google Play services: a full-screen camera view that runs in Play services, so Lucento
 * needs no camera permission and receives only the text the code holds. Play services may download the scanner the
 * first time. [onResult] gets that text, or null when the person closed the scanner; [onUnavailable] runs when it
 * can't open on this phone (no Play services, or the download failed).
 */
@Composable
fun rememberCodeScanner(onResult: (String?) -> Unit, onUnavailable: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val result by rememberUpdatedState(onResult)
    val unavailable by rememberUpdatedState(onUnavailable)
    return remember(context) {
        {
            val options = GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .enableAutoZoom()
                .build()
            runCatching {
                GmsBarcodeScanning.getClient(context, options).startScan()
                    .addOnSuccessListener { barcode -> result(barcode.rawValue) }
                    .addOnCanceledListener { result(null) }
                    .addOnFailureListener { unavailable() }
            }.onFailure { unavailable() }
        }
    }
}

/**
 * While a code is on screen: full brightness and no screen timeout, as payment apps do for their QR codes, so the other
 * person's camera reads it first time. Both are put back when the code leaves the screen, or after five minutes so a
 * phone left on the page doesn't stay lit.
 */
@Composable
fun BrightAndAwake() {
    val activity = LocalContext.current.findActivity() ?: return
    var lit by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(BRIGHT_FOR_MS)
        lit = false
    }
    if (!lit) return
    DisposableEffect(activity) {
        val window = activity.window
        val before = window.attributes.screenBrightness
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.attributes = window.attributes.apply { screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL }
        onDispose {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            window.attributes = window.attributes.apply { screenBrightness = before }
        }
    }
}

private const val BRIGHT_FOR_MS = 5 * 60_000L

/**
 * While [active] and the screen is in front: [poll] every few seconds, so the other phone's step (someone asking, the
 * Owner letting them in) shows up by itself. Slower after the first minutes; stops when the screen goes to the back.
 */
@Composable
fun PollWhileShown(active: Boolean, poll: suspend () -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val latest by rememberUpdatedState(poll)
    LaunchedEffect(active, lifecycle) {
        if (!active) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var rounds = 0
            while (true) {
                delay(if (rounds < FAST_ROUNDS) FAST_POLL_MS else SLOW_POLL_MS)
                latest()
                rounds++
            }
        }
    }
}

private const val FAST_POLL_MS = 4_000L
private const val SLOW_POLL_MS = 15_000L
/** About five minutes at the fast pace. */
private const val FAST_ROUNDS = 75

/**
 * "Share as a link": the system share sheet with a short message and the code's link (Lucento sends nothing itself).
 * The link opens Lucento where it's installed, and otherwise a page on lucentoapp.com that points to Google Play.
 */
fun shareJoinLink(context: Context, code: String, expiresAt: String?) {
    val until = expiresAt?.let { " It works until ${shortDate(it)}." }.orEmpty()
    val text = "Let’s manage our money together in Lucento. Open this link on your Android phone to join my Shared Space:\n" +
        "${JoinLink.url(code)}\n\nAfter you ask to join, I’ll let you in from my phone.$until"
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Join my Shared Space in Lucento")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching { context.startActivity(Intent.createChooser(send, "Share invite link")) }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
