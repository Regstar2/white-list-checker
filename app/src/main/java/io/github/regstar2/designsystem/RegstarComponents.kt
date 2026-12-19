package io.github.regstar2.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Resolve effective accessible foreground after state overlays, without changing palette tokens. */
private fun colorLuminance(color: Color): Double {
    fun linear(channel: Float): Double {
        val v = channel.toDouble()
        return if (v <= 0.04045) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
    }
    return .2126 * linear(color.red) + .7152 * linear(color.green) + .0722 * linear(color.blue)
}

private fun contrastRatio(foreground: Color, background: Color): Double {
    val a = colorLuminance(foreground)
    val b = colorLuminance(background)
    return (maxOf(a, b) + .05) / (minOf(a, b) + .05)
}

private fun accessibleColor(candidate: Color, background: Color, neutral: Color, minimum: Double): Color =
    if (contrastRatio(candidate, background) >= minimum) candidate else neutral

enum class RegstarButtonVariant { Primary, Secondary, Tertiary, Neutral, Destructive, Support }
enum class RegstarStatus { Info, Success, Warning, Error }

/** Minimum 48dp target, no decorative shadows and no decorative support backgrounds. */
@Composable
fun RegstarButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: RegstarButtonVariant = RegstarButtonVariant.Primary,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val p = LocalRegstarPalette.current
    val fill = when {
        !enabled -> p.disabledSurface
        variant == RegstarButtonVariant.Primary -> p.primary
        variant == RegstarButtonVariant.Secondary -> p.surface
        else -> Color.Transparent
    }
    val contentColor = when {
        !enabled -> p.disabledText
        variant == RegstarButtonVariant.Primary -> p.onPrimary
        variant == RegstarButtonVariant.Tertiary -> p.primary
        variant == RegstarButtonVariant.Destructive -> p.error
        variant == RegstarButtonVariant.Support -> p.support
        else -> p.text
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = RegstarMetrics.buttonMinHeight.dp),
        color = fill,
        contentColor = contentColor,
        shape = RoundedCornerShape(RegstarMetrics.radius.dp),
        border = if (variant == RegstarButtonVariant.Secondary && enabled)
            BorderStroke(1.dp, p.controlBorder) else null
    ) {
        Box(
            modifier = Modifier.heightIn(min = RegstarMetrics.buttonMinHeight.dp)
                .padding(horizontal = RegstarMetrics.buttonHorizontalPadding.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (leadingIcon != null) {
                    leadingIcon()
                    Spacer(Modifier.width(8.dp))
                }
                Text(text = text, style = MaterialTheme.typography.labelLarge, color = contentColor)
            }
        }
    }
}

@Composable
fun RegstarCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier,
        color = LocalRegstarPalette.current.surface,
        shape = RoundedCornerShape(RegstarMetrics.largeRadius.dp)
    ) {
        Column(Modifier.padding(RegstarMetrics.cardPadding.dp)) { content() }
    }
}

/** Persistent label and visible error text. Host owns validation and localized strings. */
@Composable
fun RegstarTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    supportingText: String? = null,
    errorText: String? = null,
    enabled: Boolean = true
) {
    val p = LocalRegstarPalette.current
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = p.text)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            enabled = enabled,
            isError = !errorText.isNullOrEmpty(),
            modifier = Modifier.fillMaxWidth().heightIn(min = RegstarMetrics.inputMinHeight.dp),
            shape = RoundedCornerShape(RegstarMetrics.radius.dp),
            textStyle = MaterialTheme.typography.bodyLarge,
            placeholder = placeholder?.let { text ->
                { Text(text, style = MaterialTheme.typography.bodyLarge, color = p.textSecondary) }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = p.text, unfocusedTextColor = p.text,
                disabledTextColor = p.disabledText, errorTextColor = p.text,
                focusedContainerColor = p.surface, unfocusedContainerColor = p.surface,
                disabledContainerColor = p.disabledSurface, errorContainerColor = p.surface,
                focusedBorderColor = p.primary, unfocusedBorderColor = p.controlBorder,
                disabledBorderColor = p.border, errorBorderColor = p.error,
                cursorColor = p.primary, errorCursorColor = p.error
            )
        )
        if (!errorText.isNullOrEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(errorText, style = MaterialTheme.typography.labelSmall, color = p.error)
        } else if (!supportingText.isNullOrEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(supportingText, style = MaterialTheme.typography.labelSmall, color = p.textSecondary)
        }
    }
}

/** Selection is communicated by underline and semantics, not color alone. */
@Composable
fun RegstarTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    require(labels.isNotEmpty() && selectedIndex in labels.indices) { "Invalid tabs" }
    val p = LocalRegstarPalette.current
    Row(modifier.horizontalScroll(rememberScrollState())) {
        labels.forEachIndexed { index, label ->
            val active = selectedIndex == index
            Column(Modifier.width(IntrinsicSize.Max)) {
                Surface(
                    onClick = { onSelect(index) },
                    modifier = Modifier.semantics {
                        selected = active
                        role = Role.Tab
                    }.heightIn(min = RegstarMetrics.tabMinHeight.dp),
                    color = Color.Transparent
                ) {
                    Box(
                        Modifier.heightIn(min = RegstarMetrics.tabMinHeight.dp)
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) p.text else p.textSecondary
                        )
                    }
                }
                Box(
                    Modifier.fillMaxWidth().height(2.dp)
                        .background(if (active) p.primary else Color.Transparent)
                )
            }
        }
    }
}

/** Optional caller-provided icon preserves the project's Material Symbols choice. */
@Composable
fun RegstarStatusMessage(
    title: String,
    details: String,
    status: RegstarStatus,
    modifier: Modifier = Modifier,
    icon: @Composable (() -> Unit)? = null
) {
    val p = LocalRegstarPalette.current
    val semanticIndicator = when (status) {
        RegstarStatus.Success -> p.success
        RegstarStatus.Warning -> p.warning
        RegstarStatus.Error -> p.error
        RegstarStatus.Info -> p.textSecondary
    }
    val indicator = accessibleColor(semanticIndicator, p.surface, p.text, 3.0)
    Row(
        modifier = modifier
            .semantics { liveRegion = LiveRegionMode.Polite }
            .background(p.surface, RoundedCornerShape(RegstarMetrics.radius.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        if (icon != null) {
            Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) { icon() }
            Spacer(Modifier.width(12.dp))
        } else {
            Box(
                Modifier.width(4.dp).height(20.dp)
                    .background(indicator, RoundedCornerShape(2.dp))
            )
            Spacer(Modifier.width(12.dp))
        }
        Column {
            Text(title, style = MaterialTheme.typography.labelLarge, color = p.text)
            Text(details, style = MaterialTheme.typography.bodyMedium, color = p.textSecondary)
        }
    }
}

/** One non-color selected indicator; supports system font scaling. */
@Composable
fun RegstarNavigationItem(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalRegstarPalette.current
    val selectedSurface = p.primary.copy(alpha = RegstarMetrics.selectedOpacity).compositeOver(p.surface)
    val selectionIndicator = accessibleColor(p.primary, selectedSurface, p.text, 3.0)
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { this.selected = selected }
            .heightIn(min = RegstarMetrics.rowMinHeight.dp),
        color = if (selected) selectedSurface else Color.Transparent,
        shape = RoundedCornerShape(RegstarMetrics.radius.dp)
    ) {
        Row(
            Modifier.heightIn(min = RegstarMetrics.rowMinHeight.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.width(3.dp).height(20.dp)
                    .background(if (selected) selectionIndicator else Color.Transparent)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                title,
                color = if (selected) p.text else p.textSecondary,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
fun RegstarSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val p = LocalRegstarPalette.current
    Row(
        modifier.fillMaxWidth().heightIn(min = RegstarMetrics.touchTarget.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedTrackColor = p.primary, checkedThumbColor = p.onPrimary,
                uncheckedTrackColor = p.surface, uncheckedThumbColor = p.textSecondary,
                uncheckedBorderColor = p.controlBorder
            )
        )
    }
}

@Composable
fun RegstarCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalRegstarPalette.current
    Row(
        modifier.fillMaxWidth().heightIn(min = RegstarMetrics.touchTarget.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(
                checkedColor = p.primary, uncheckedColor = p.controlBorder,
                checkmarkColor = p.onPrimary
            )
        )
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = p.text)
    }
}
