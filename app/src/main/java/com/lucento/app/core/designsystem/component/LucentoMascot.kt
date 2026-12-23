package com.lucento.app.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lucento.app.core.designsystem.theme.LucentoTheme

/** The Lumi expression for each mood the screens ask for. */
val MascotMood.lumi: LumiState
    get() = when (this) {
        MascotMood.Happy -> LumiState.Neutral
        MascotMood.Greeting -> LumiState.Welcoming
        MascotMood.Curious -> LumiState.Curious
        MascotMood.Thinking -> LumiState.Thinking
        MascotMood.Success -> LumiState.Happy
        MascotMood.Celebrate -> LumiState.Celebrating
        MascotMood.Pointing -> LumiState.Focused
        MascotMood.Concerned -> LumiState.Concerned
    }

/**
 * Lucento's mascot, Lumi, by mood (docs/mascot/lumi). Lumi has no hands: [MascotMood.Pointing] looks to the left, where
 * every screen that uses it puts the thing to look at.
 *
 * [ground] is the surface behind Lumi, not the app's theme: [LumiGround.Blue] on blue cards, where the everyday blue
 * shell would disappear. [shadow] puts a soft shadow under Lumi where it stands on a ground of its own (a landscape).
 * One Lumi per screen, and none among transactions, tables or reports. Decorative unless [contentDescription] is given.
 */
@Composable
fun LucentoMascot(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    animate: Boolean = true,
    mood: MascotMood = MascotMood.Happy,
    contentDescription: String? = null,
    shadow: Boolean = false,
    idleCycles: Int? = null,
    ground: LumiGround = if (LucentoTheme.isDark) LumiGround.Dark else LumiGround.Light,
    appear: Boolean = false,
) {
    Lumi(
        state = mood.lumi,
        modifier = modifier,
        size = size,
        animate = animate,
        ground = ground,
        appear = appear,
        gaze = if (mood == MascotMood.Pointing) LookLeft else Offset.Zero,
        shadow = shadow,
        idleCycles = idleCycles ?: mood.idleCycles,
        contentDescription = contentDescription,
    )
}

private val LookLeft = Offset(-1f, 0f)
