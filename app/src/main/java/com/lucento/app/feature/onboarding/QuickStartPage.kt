package com.lucento.app.feature.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lucento.app.core.designsystem.component.ActionDock
import com.lucento.app.core.designsystem.component.CheckMark
import com.lucento.app.core.designsystem.component.CurrencyList
import com.lucento.app.core.designsystem.component.GroupLabel
import com.lucento.app.core.designsystem.component.IconTile
import com.lucento.app.core.designsystem.component.InfoNote
import com.lucento.app.core.designsystem.component.LucentoBottomSheet
import com.lucento.app.core.designsystem.component.LucentoPrimaryButton
import com.lucento.app.core.designsystem.component.LucentoTextButton
import com.lucento.app.core.designsystem.component.LucentoTopBar
import com.lucento.app.core.designsystem.component.SetupTitle
import com.lucento.app.core.designsystem.component.SheetHeader
import com.lucento.app.core.designsystem.component.SwitchRow
import com.lucento.app.core.designsystem.component.icon
import com.lucento.app.core.designsystem.component.rememberHaptics
import com.lucento.app.core.designsystem.theme.LucentoTheme
import com.lucento.app.core.designsystem.theme.Spacing
import com.lucento.app.core.money.MoneyFormatter
import com.lucento.app.domain.QuickStart
import com.lucento.app.feature.legal.LegalDoc
import com.lucento.app.feature.legal.LegalSheet
import com.lucento.app.feature.plan.MoneyField

/**
 * The quick start (domain/QuickStart): everything the first entry needs, on one page that is ready to go as it opens.
 * The main currency is shown with its one lasting consequence, storage is said plainly, and the full setup is a tap away.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun QuickStartPage(
    currency: String,
    onCurrency: (String) -> Unit,
    payFrom: QuickStart.PayFrom,
    onPayFrom: (QuickStart.PayFrom) -> Unit,
    balance: String,
    onBalance: (String) -> Unit,
    balanceError: String?,
    categoryCount: Int,
    usageCounts: Boolean,
    onUsageCounts: (Boolean) -> Unit,
    busy: Boolean,
    error: String?,
    onStart: () -> Unit,
    onStepByStep: () -> Unit,
    onBack: () -> Unit,
) {
    var choosingCurrency by rememberSaveable { mutableStateOf(false) }
    var readingPolicy by rememberSaveable { mutableStateOf(false) }
    val scroll = rememberScrollState()
    var viewport by remember { mutableIntStateOf(0) }
    var currencyEnd by remember { mutableIntStateOf(0) }
    // On a short window or with large text the currency can start below the fold; until it has been on screen, the dock
    // names it, so the main button never settles it unseen.
    var currencySeen by rememberSaveable { mutableStateOf(false) }
    val measured = viewport > 0 && currencyEnd > 0
    val shortWindow = LocalConfiguration.current.screenHeightDp < 480
    // A phone on its side with the keyboard up has room for the balance or the buttons, not both: the buttons wait.
    val typingOnItsSide = shortWindow && WindowInsets.isImeVisible
    LaunchedEffect(measured, viewport, currencyEnd, scroll.value) {
        if (measured && currencyEnd <= scroll.value + viewport) currencySeen = true
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .imePadding()
            .padding(horizontal = Spacing.gutter),
    ) {
        LucentoTopBar(title = "", onBack = onBack)
        Column(Modifier.weight(1f).onSizeChanged { viewport = it.height }.verticalScroll(scroll)) {
            SetupTitle("Where do you usually pay from?", "One account and $categoryCount everyday categories are enough to begin. Next, you’ll record your first expense.")
            Spacer(Modifier.height(Spacing.lg))
            PayFromChoices(payFrom, onPayFrom)
            Spacer(Modifier.height(Spacing.md))
            // Before the balance, which is an amount in it, and high enough to be seen: it is the one lasting choice here.
            Column(Modifier.onGloballyPositioned { currencyEnd = it.positionInParent().y.toInt() + it.size.height }) {
                GroupLabel("Main currency")
                CurrencyRow(currency) { choosingCurrency = true }
            }
            Spacer(Modifier.height(Spacing.lg))
            MoneyField(
                value = balance,
                onValueChange = onBalance,
                label = "Balance today (optional)",
                currencyCode = currency,
                error = balanceError,
                supporting = "Leave it empty to start at zero. You can add it later.",
            )
            Spacer(Modifier.height(Spacing.lg))
            Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.xs), verticalAlignment = Alignment.Top) {
                Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(Spacing.md))
                Text(
                    "Your records are kept on this phone. They leave it only for features you choose, such as sync or AI answers. " +
                        "If you lose the phone before backing up, they’re gone. Backup is in Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LucentoTextButton(text = "Read the Privacy Policy", onClick = { readingPolicy = true })
            Spacer(Modifier.height(Spacing.xs))
            SwitchRow(
                title = "Share anonymous usage counts",
                checked = usageCounts,
                onCheckedChange = onUsageCounts,
                description = "Optional. Counts and times steps like opening a setup page, a first entry or coming back, under a random number for this install. " +
                    "Never amounts or what you type. Kept 90 days; turning it off deletes them.",
            )
            Spacer(Modifier.height(Spacing.md))
        }
        if (error != null) {
            InfoNote(
                error,
                container = MaterialTheme.colorScheme.errorContainer,
                content = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        if (!typingOnItsSide) ActionDock {
            if (measured && !currencySeen) {
                Text(
                    "Main currency: ${MoneyFormatter.currencyName(currency)} ($currency). Can’t be changed after setup.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val start = @Composable { modifier: Modifier ->
                LucentoPrimaryButton(
                    text = "Record my first expense",
                    onClick = onStart,
                    modifier = modifier,
                    enabled = !busy,
                    trailingIcon = Icons.AutoMirrored.Outlined.ArrowForward,
                )
            }
            // A phone on its side: one row, so the page keeps its height.
            if (shortWindow && LocalDensity.current.fontScale <= 1.3f) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LucentoTextButton(text = "Set up step by step", onClick = onStepByStep, enabled = !busy)
                    Spacer(Modifier.width(Spacing.md))
                    start(Modifier.weight(1f))
                }
            } else {
                start(Modifier)
                LucentoTextButton(text = "Set up step by step", onClick = onStepByStep, enabled = !busy, modifier = Modifier.fillMaxWidth())
            }
        }
    }
    if (readingPolicy) LegalSheet(LegalDoc.PRIVACY, onDismiss = { readingPolicy = false })
    if (choosingCurrency) {
        LucentoBottomSheet(onDismissRequest = { choosingCurrency = false }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.gutter)) {
                SheetHeader(title = "Main currency", subtitle = "Every total uses it, and it can’t be changed later.")
                CurrencyList(
                    selected = currency,
                    onSelect = {
                        onCurrency(it)
                        choosingCurrency = false
                    },
                    modifier = Modifier.weight(1f, fill = false),
                    pinnedBackground = MaterialTheme.colorScheme.surfaceContainerLow,
                )
            }
        }
    }
}

/** Three answers side by side; stacked once the text is large enough that a third of the width would break the words. */
@Composable
private fun PayFromChoices(selected: QuickStart.PayFrom, onSelect: (QuickStart.PayFrom) -> Unit) {
    val stacked = LocalDensity.current.fontScale > 1.3f
    if (stacked) {
        Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            QuickStart.PayFrom.entries.forEach { PayFromTile(it, it == selected, stacked = true, onSelect, Modifier.fillMaxWidth()) }
        }
    } else {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            QuickStart.PayFrom.entries.forEach { PayFromTile(it, it == selected, stacked = false, onSelect, Modifier.weight(1f).fillMaxHeight()) }
        }
    }
}

@Composable
private fun PayFromTile(
    choice: QuickStart.PayFrom,
    selected: Boolean,
    stacked: Boolean,
    onSelect: (QuickStart.PayFrom) -> Unit,
    modifier: Modifier,
) {
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.large
    val tone = LucentoTheme.extendedColors.tone(choice.walletType)
    val surface = modifier
        .clip(shape)
        .background(if (selected) scheme.primaryContainer else scheme.surfaceContainerLowest)
        .border(BorderStroke(if (selected) 2.dp else 1.dp, if (selected) scheme.primary else LucentoTheme.extendedColors.borderDefault), shape)
        .selectable(selected = selected, role = Role.RadioButton) {
            if (!selected) haptics.tick()
            onSelect(choice)
        }
        .padding(horizontal = Spacing.sm, vertical = Spacing.md)
    val ink = if (selected) scheme.onPrimaryContainer else scheme.onSurface
    val tile = @Composable {
        IconTile(choice.walletType.icon, container = if (selected) scheme.surfaceContainerLowest else tone.container, content = tone.content, size = 40.dp, shape = MaterialTheme.shapes.medium)
    }
    if (stacked) {
        Row(surface.heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
            tile()
            Spacer(Modifier.width(Spacing.md))
            Text(choice.accountName, style = MaterialTheme.typography.titleSmall, color = ink, modifier = Modifier.weight(1f))
            if (selected) CheckMark(checked = true)
        }
    } else {
        Box(surface.heightIn(min = 96.dp)) {
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                tile()
                Spacer(Modifier.height(Spacing.sm))
                Text(choice.accountName, style = MaterialTheme.typography.titleSmall, color = ink, textAlign = TextAlign.Center)
            }
            if (selected) CheckMark(checked = true, modifier = Modifier.align(Alignment.TopEnd), size = 20.dp)
        }
    }
}

@Composable
private fun CurrencyRow(code: String, onChange: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.large
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(scheme.surfaceContainerLowest)
            .border(BorderStroke(1.dp, LucentoTheme.extendedColors.borderDefault), shape)
            .clickable(role = Role.Button, onClickLabel = "Change the main currency", onClick = onChange)
            .heightIn(min = 64.dp)
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("${MoneyFormatter.currencyName(code)} ($code)", style = MaterialTheme.typography.titleSmall)
            Text("Can’t be changed after setup.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(Spacing.sm))
        Text("Change", style = MaterialTheme.typography.labelLarge, color = scheme.primary)
    }
}
