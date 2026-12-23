package com.lucento.app.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lucento.app.core.designsystem.theme.Spacing

/**
 * What Lumi is feeling in a given moment; kept small on purpose. [idleCycles] is how many slow floats play before Lumi
 * rests (0 = still).
 */
enum class MascotMood(val idleCycles: Int) {
    /** The everyday look: calm, eyes open. */
    Happy(3),
    /** Welcome moments (onboarding, the first message). */
    Greeting(2),
    /** Empty states, "let's start", something that needs a look. */
    Curious(2),
    /** Working something out: reading a message, answering a question. */
    Thinking(2),
    /** Something was done well. */
    Success(1),
    /** A meaningful milestone. */
    Celebrate(2),
    /** Showing where to start: looks towards it. */
    Pointing(1),
    /** Supportive concern: the month's budget is nearly or fully used. Never judgement. */
    Concerned(1),
}

/**
 * Nothing to show yet, said inline: Lumi (curious) on the left and one line of what happens next on the right. For
 * cards, lists and menus whose empty state sits among other content — Home's cards, the Scheduled tabs, the bell.
 * Full-screen empty states use [EmptyState] with a larger Lumi instead.
 */
@Composable
fun MascotMessage(text: String, modifier: Modifier = Modifier, mascotSize: Dp = 56.dp) {
    Row(modifier.fillMaxWidth().padding(vertical = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
        LucentoMascot(size = mascotSize, mood = MascotMood.Curious)
        Spacer(Modifier.width(Spacing.md))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}
