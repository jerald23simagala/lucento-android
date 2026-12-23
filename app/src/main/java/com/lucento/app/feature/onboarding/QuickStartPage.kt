package com.lucento.app.feature.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lucento.app.core.designsystem.component.ActionDock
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
import com.lucento.app.feature.plan.MoneyField

/**
 * The quick start (domain/QuickStart): everything the first entry needs, on one page that is ready to go as it opens.
 * The main currency is shown with its one lasting consequence, storage is said plainly, and the full setup is a tap away.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .imePadding()
            .padding(horizontal = Spacing.gutter),
    ) {
        LucentoTopBar(title = "", onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            SetupTitle("Where do you usually pay from?", "One account is enough to begin. Next, you’ll record your first expense.")
            Spacer(Modifier.height(Spacing.lg))
            PayFromChoices(payFrom, onPayFrom)
            Spacer(Modifier.height(Spacing.lg))
            MoneyField(
                value = balance,
                onValueChange = onBalance,
                label = "Balance today (optional)",
                currencyCode = currency,
                error = balanceError,
                supporting = "Leave it empty to start at zero.",
            )
            Spacer(Modifier.height(Spacing.md))
            GroupLabel("Main currency")
            CurrencyRow(currency) { choosingCurrency = true }
            Spacer(Modifier.height(Spacing.lg))
            Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.xs), verticalAlignment = Alignment.Top) {
                Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(Spacing.md))
                Text(
                    "Your records stay on this phone, with $categoryCount everyday categories ready. Budgets, more accounts and backup " +
                        "can wait. Until you back up or sync, losing the phone loses your records.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(Spacing.md))
            SwitchRow(
                title = "Share anonymous usage counts",
                checked = usageCounts,
                onCheckedChange = onUsageCounts,
                description = "Optional. Event names and timings, such as a setup page opening, a first entry or coming back, with a random install id. Never amounts or what you type. Kept 90 days; turning it off deletes them.",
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
        ActionDock {
            LucentoPrimaryButton(
                text = "Record my first expense",
                onClick = onStart,
                enabled = !busy,
                trailingIcon = Icons.AutoMirrored.Outlined.ArrowForward,
            )
            LucentoTextButton(text = "Set up step by step", onClick = onStepByStep, enabled = !busy, modifier = Modifier.fillMaxWidth())
        }
    }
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
        IconTile(choice.walletType.icon, container = tone.container, content = tone.content, size = 40.dp, shape = MaterialTheme.shapes.medium)
    }
    if (stacked) {
        Row(surface.heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
            tile()
            Spacer(Modifier.width(Spacing.md))
            Text(choice.accountName, style = MaterialTheme.typography.titleSmall, color = ink)
        }
    } else {
        Column(surface.heightIn(min = 96.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            tile()
            Spacer(Modifier.height(Spacing.sm))
            Text(choice.accountName, style = MaterialTheme.typography.titleSmall, color = ink, textAlign = TextAlign.Center)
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
