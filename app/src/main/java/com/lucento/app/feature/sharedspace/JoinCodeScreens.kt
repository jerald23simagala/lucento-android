package com.lucento.app.feature.sharedspace

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SyncProblem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lucento.app.core.designsystem.component.ConfirmDialog
import com.lucento.app.core.designsystem.component.EmptyState
import com.lucento.app.core.designsystem.component.IconTile
import com.lucento.app.core.designsystem.component.InfoNote
import com.lucento.app.core.designsystem.component.LucentoCard
import com.lucento.app.core.designsystem.component.LucentoPrimaryButton
import com.lucento.app.core.designsystem.component.LucentoSecondaryButton
import com.lucento.app.core.designsystem.component.LucentoTextButton
import com.lucento.app.core.designsystem.component.LucentoTopBar
import com.lucento.app.core.designsystem.component.LucentoWorkingIndicator
import com.lucento.app.core.designsystem.component.MascotMood
import com.lucento.app.core.designsystem.component.MascotScene
import com.lucento.app.core.designsystem.component.PeoplePair
import com.lucento.app.core.designsystem.component.SpotlightCard
import com.lucento.app.core.designsystem.theme.Spacing
import com.lucento.app.data.sharedspace.JoinCode
import com.lucento.app.data.sharedspace.JoinRequest
import com.lucento.app.data.sharedspace.JoinRequestStatus
import com.lucento.app.data.sharedspace.MyJoinRequest
import com.lucento.app.data.sharedspace.SharedSpaceException
import com.lucento.app.data.sharedspace.sharedSpaceMessage
import com.lucento.app.domain.JoinLink

/*
 * Inviting with a code (docs/shared/JOIN_CODES.md). The Owner shows a QR code (or sends it as a link); whoever scans it
 * only asks to join; the Owner sees their name and email and lets them in. These are the cards for each side.
 */

/** The Owner's code, as a QR code, with the ways to send it without a camera or to stop it working. */
@Composable
internal fun InviteCodeCard(code: JoinCode, busy: Boolean, onShare: () -> Unit, onWithdraw: () -> Unit) {
    BrightAndAwake()
    LucentoCard {
        Text("Your invite code", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(Spacing.xs))
        Text(
            "Ask the person you’re sharing with to scan it with their phone’s camera, or with Scan their code in Lucento.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.lg))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            QrCode(
                content = JoinLink.url(code.code),
                contentDescription = "QR code that lets someone ask to join your Shared Space. " +
                    "To send it without a camera, use Share as a link.",
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .widthIn(max = 280.dp)
                    .clip(RoundedCornerShape(Spacing.md)),
            )
        }
        Spacer(Modifier.height(Spacing.lg))
        Text(
            listOfNotNull(code.expiresAt?.let { "Works until ${shortDate(it)}" }, "one person can join").joinToString(" · ") +
                ". Nobody gets in until you let them.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.md))
        LucentoSecondaryButton(text = "Share as a link", icon = Icons.Outlined.Share, onClick = onShare)
        LucentoTextButton(text = "Withdraw code", enabled = !busy, onClick = onWithdraw, modifier = Modifier.fillMaxWidth())
    }
}

/**
 * Someone asked to join with the Owner's code: their name and the email they're signed in with, and the Owner's two
 * answers. Letting them in is confirmed first — what they see once in can't be taken back.
 */
@Composable
internal fun JoinRequestCard(request: JoinRequest, ownerName: String?, busy: Boolean, onLetIn: () -> Unit, onTurnAway: () -> Unit) {
    val who = request.displayName
    var confirming by rememberSaveable(request.id) { mutableStateOf(false) }
    SpotlightCard(
        eyebrow = "Asking to join",
        title = "$who wants to join",
        body = "Let them in only if this is the person you invited. Not them? Turning them away also makes a new code.",
        meta = listOfNotNull(
            request.email.takeIf { it.isNotBlank() }?.let { "Signed in as $it" },
            request.createdAt?.let { "asked ${shortDate(it)}" },
        ).joinToString(" · "),
        visual = { PeoplePair(first = who, second = ownerName) },
        actionLabel = "Let $who in",
        onAction = { if (!busy) confirming = true },
        dismissLabel = "Not them",
        onDismiss = { if (!busy) onTurnAway() },
    )
    if (confirming) {
        ConfirmDialog(
            title = "Let $who in?",
            text = "$who${request.email.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()} will see every wallet, " +
                "balance, budget, goal and transaction in this ledger, and can add, edit and delete transactions. You can " +
                "remove them later, but what their phone has downloaded can’t be taken back.",
            confirmLabel = "Let in",
            onConfirm = {
                confirming = false
                onLetIn()
            },
            onDismiss = { confirming = false },
        )
    }
}

/** This account asked to join and waits for the Owner to let it in. */
@Composable
internal fun WaitingCard(request: MyJoinRequest, myEmail: String?, busy: Boolean, onCancel: () -> Unit) {
    val who = request.ownerName
    LucentoCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(Icons.Outlined.HourglassTop, container = MaterialTheme.colorScheme.primaryContainer, content = MaterialTheme.colorScheme.onPrimaryContainer)
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text("Waiting for $who", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                val meta = listOfNotNull(request.ownerEmailHint.takeIf { it.isNotBlank() }, request.createdAt?.let { "asked ${shortDate(it)}" })
                if (meta.isNotEmpty()) {
                    Text(meta.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(Spacing.md))
        Bullet("${who.capitalised()} sees your name${myEmail?.let { " and $it" }.orEmpty()} and lets you in from their phone.")
        Bullet("Nothing is shared until they do. Stay on this screen and this phone switches by itself.")
        Bullet("You can leave this screen too: once you’re in, Home offers to switch.")
        Spacer(Modifier.height(Spacing.sm))
        LucentoTextButton(text = "Cancel request", enabled = !busy, onClick = onCancel, modifier = Modifier.fillMaxWidth())
    }
}

/** A request that ended without getting in, said once. */
internal fun endedText(request: MyJoinRequest): String {
    val named = request.ownerLabel.isNotBlank()
    return when (request.status) {
        JoinRequestStatus.TURNED_AWAY ->
            (if (named) "${request.ownerName} didn’t let this account in." else "This account wasn’t let in.") +
                " If that was a mistake, ask for a new code and scan it again."
        else ->
            "Your request to join ${if (named) "${request.ownerName}’s" else "the"} Shared Space ended because its code " +
                "stopped working. Ask for a new code if you still want to join."
    }
}

/**
 * A code opened or scanned on this phone, before asking: whose Shared Space it is, what sharing means, what happens on
 * this phone, and the name the Owner will see. Full screen, like [InvitationReview]; also used by onboarding.
 */
@Composable
internal fun JoinCodeReview(
    review: CodeReview,
    suggestedName: String,
    myEmail: String?,
    unsynced: Int,
    busy: Boolean,
    message: String?,
    onAsk: (String) -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    closeLabel: String = "Not now",
    /** The person owns a Shared Space nobody is in: asking is fine, and letting them in closes it. */
    closesOwnSpace: Boolean = false,
    /** Why asking can't work from this account yet (its own Shared Space is in use); null when it can. */
    blockedNote: String? = null,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = Spacing.gutter),
    ) {
        LucentoTopBar(title = "Join a Shared Space", onBack = onClose)
        when (review) {
            is CodeReview.Checking -> {
                Spacer(Modifier.height(Spacing.xxl))
                LucentoWorkingIndicator("Checking the code…")
            }
            is CodeReview.Failed -> {
                val offline = review.reason == SharedSpaceException.OFFLINE || review.reason == "server"
                EmptyState(
                    title = if (offline) "Couldn’t check the code" else "This code can’t be used",
                    body = sharedSpaceMessage(review.reason),
                    illustration = { MascotScene(mood = MascotMood.Curious, mascotSize = 96.dp) },
                    action = {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            if (offline) LucentoPrimaryButton(text = "Try again", onClick = onRetry)
                            LucentoTextButton(text = closeLabel, onClick = onClose, modifier = Modifier.fillMaxWidth())
                        }
                    },
                )
            }
            is CodeReview.Ready -> {
                val preview = review.preview
                val named = preview.ownerLabel.isNotBlank()
                val who = preview.ownerName
                var name by rememberSaveable(suggestedName) { mutableStateOf(suggestedName) }
                message?.let {
                    InfoNote(text = it, icon = Icons.Outlined.SyncProblem)
                    Spacer(Modifier.height(Spacing.md))
                }
                SpotlightCard(
                    eyebrow = "Invitation",
                    title = if (named) "$who invited you to share finances" else "You’re invited to share finances",
                    body = "Ask to join ${if (named) "$who’s" else "this"} Shared Space: one set of finances you both see and add to.",
                    meta = listOfNotNull(
                        preview.ownerEmailHint.takeIf { it.isNotBlank() },
                        preview.expiresAt?.let { "Works until ${shortDate(it)}" },
                    ).joinToString(" · "),
                    visual = { PeoplePair(first = preview.ownerLabel.ifBlank { null }, second = name.ifBlank { suggestedName }) },
                )
                Spacer(Modifier.height(Spacing.lg))
                LucentoCard {
                    Text("What sharing means", style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
                    Spacer(Modifier.height(Spacing.sm))
                    Bullet("You’ll both see all of ${if (named) "$who’s" else "their"} wallets, balances, budgets, goals and transactions.")
                    Bullet("You can add, edit and delete transactions.")
                    Bullet("${who.capitalised()} manages wallets, budgets, goals, categories and scheduled payments.")
                    Bullet("You can leave at any time.")
                }
                Spacer(Modifier.height(Spacing.md))
                LucentoCard {
                    Text("On this phone", style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
                    Spacer(Modifier.height(Spacing.sm))
                    Bullet(
                        "Nothing is shared until ${if (named) who else "they"} let${if (named) "s" else ""} you in. " +
                            "They’ll see your name and ${myEmail ?: "your account’s email"}.",
                    )
                    Bullet("Then this phone switches to the Shared Space.")
                    Bullet("Your own Lucento data stays safe in your account and comes back if you leave.")
                    if (closesOwnSpace) Bullet("Your own Shared Space closes. Nobody is in it yet, and you can start one again later.")
                    if (unsynced > 0) Bullet(unsyncedWarning(unsynced))
                }
                blockedNote?.let {
                    Spacer(Modifier.height(Spacing.md))
                    InfoNote(text = it)
                }
                Spacer(Modifier.height(Spacing.lg))
                NameField(value = name, onValueChange = { name = it }, label = if (named) "Your name, as $who will see it" else "Your name, as they will see it")
                Spacer(Modifier.height(Spacing.lg))
                LucentoPrimaryButton(
                    text = "Ask to join",
                    icon = Icons.Outlined.QrCode2,
                    enabled = !busy && blockedNote == null,
                    onClick = { onAsk(name) },
                )
                LucentoTextButton(text = closeLabel, enabled = !busy, onClick = onClose, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(Spacing.xxxl))
            }
        }
    }
}

/** "the person who invited you" → "The person who invited you" where it starts a sentence. */
internal fun String.capitalised(): String = replaceFirstChar { it.uppercaseChar() }
