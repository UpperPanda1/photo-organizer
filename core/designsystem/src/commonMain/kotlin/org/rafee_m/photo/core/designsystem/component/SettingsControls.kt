package org.rafee_m.photo.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// The kinds of settings rows. Each goes inside a SettingsGroup; a row's modifier goes on its interactive element.

private val MinLabelSize = 9.sp
private const val DISABLED_VALUE_ALPHA = 0.38f

/** An on/off option. The whole row toggles it (one large touch target), announced as a switch. */
@Composable
fun SettingsSwitch(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    SettingsRowSurface {
        SettingsRow(
            title = title,
            summary = summary,
            icon = icon,
            enabled = enabled,
            modifier = modifier.toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
            trailing = { Switch(checked = checked, onCheckedChange = null, enabled = enabled) },
        )
    }
}

/** A row that opens another page ([opensPage], with an arrow) or starts an action (e.g. a reset that asks first). */
@Composable
fun SettingsLink(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: ImageVector? = null,
    opensPage: Boolean = true,
    enabled: Boolean = true,
) {
    SettingsRowSurface {
        SettingsRow(
            title = title,
            summary = summary,
            icon = icon,
            enabled = enabled,
            modifier = modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick),
            trailing = if (opensPage) {
                {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = if (enabled) Modifier else Modifier.alpha(DISABLED_VALUE_ALPHA),
                    )
                }
            } else {
                null
            },
        )
    }
}

/** A row with its own control under the title (e.g. colour swatches). */
@Composable
fun SettingsCustom(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: ImageVector? = null,
    content: @Composable () -> Unit,
) {
    SettingsRowSurface(modifier) { SettingsRow(title = title, summary = summary, icon = icon, below = content) }
}

/** A row that only shows a fact (version, licence). */
@Composable
fun SettingsInfo(title: String, summary: String, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    SettingsRowSurface(modifier) { SettingsRow(title = title, summary = summary, icon = icon) }
}

/** Two to four choices side by side (segmented buttons under the title). [optionTag] tags each button for tests. */
@Composable
fun <T> SettingsSegmented(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    optionTag: (T) -> String = { "" },
) {
    val labels = options.map { label(it) }
    SettingsRowSurface(modifier) {
        SettingsRow(title = title, summary = summary, icon = icon, enabled = enabled) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val widths = segmentWidths(labelWidths(labels), maxWidth.value)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().semantics { contentDescription = title }) {
                    options.forEachIndexed { index, option ->
                        // Placed before the button's own equal weight, so this one counts.
                        val weight = Modifier.weight(widths[index].coerceAtLeast(1f))
                        SegmentedButton(
                            selected = option == selected,
                            onClick = { onSelect(option) },
                            shape = SegmentedButtonDefaults.itemShape(index, options.size),
                            enabled = enabled,
                            modifier = weight.testTag(optionTag(option)),
                        ) {
                            // The button measures its label without the check mark's room: the text is told what
                            // is left, so it shrinks only as far as needed to fit (narrow screen, large text).
                            val room = segmentLabelRoom(widths[index], selected = option == selected).dp
                            val size = LocalTextStyle.current.fontSize
                            Text(
                                labels[index],
                                maxLines = 1,
                                autoSize = TextAutoSize.StepBased(minFontSize = MinLabelSize, maxFontSize = size),
                                modifier = Modifier.widthIn(max = room),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Each label's width (dp) in the buttons' text style, at this font scale. */
@Composable
private fun labelWidths(labels: List<String>): List<Float> {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelLarge
    val density = LocalDensity.current
    return remember(labels, style, density) {
        labels.map { with(density) { measurer.measure(it, style, maxLines = 1).size.width.toDp() }.value }
    }
}

/**
 * A number in a range, with its current value shown on the right ([valueText]). The value follows the finger locally
 * and [onValueChange] is called once, when the finger lifts, so dragging writes nothing until it ends. TalkBack reads
 * [title] and the value.
 */
@Composable
fun SettingsSlider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    valueText: @Composable (Float) -> String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    // The finger's value until the stored one arrives (the write is asynchronous), so the thumb never jumps back.
    var dragged by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(value) { dragged = null }
    val shown = dragged ?: value
    val shownText = valueText(shown)
    SettingsRowSurface {
        SettingsRow(
            title = title,
            summary = summary,
            icon = icon,
            enabled = enabled,
            trailing = {
                Text(
                    shownText,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = if (enabled) Modifier else Modifier.alpha(DISABLED_VALUE_ALPHA),
                )
            },
        ) {
            Slider(
                value = shown,
                onValueChange = { dragged = it },
                onValueChangeFinished = { dragged?.let(onValueChange) },
                valueRange = range,
                steps = steps,
                enabled = enabled,
                modifier = modifier.semantics {
                    contentDescription = title
                    stateDescription = shownText
                },
            )
        }
    }
}

/**
 * One choice out of a longer list: the row shows the current choice, a tap opens a dialog with every option.
 * [cancelLabel] is the dialog's dismiss button.
 */
@Composable
fun <T> SettingsChoice(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    cancelLabel: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    optionTag: (T) -> String = { "" },
) {
    var open by rememberSaveable { mutableStateOf(false) }
    SettingsRowSurface {
        SettingsRow(
            title = title,
            summary = label(selected),
            icon = icon,
            modifier = modifier.clickable(role = Role.Button) { open = true },
        )
    }
    if (open) {
        ChoiceDialog(title, options, selected, label, cancelLabel, optionTag, onDismiss = { open = false }) {
            open = false
            onSelect(it)
        }
    }
}

@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    cancelLabel: String,
    optionTag: (T) -> String,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
                options.forEach { option ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .selectable(selected = option == selected, role = Role.RadioButton) { onSelect(option) }
                            .padding(vertical = 12.dp, horizontal = 4.dp)
                            .testTag(optionTag(option)),
                    ) {
                        RadioButton(selected = option == selected, onClick = null)
                        Text(label(option), modifier = Modifier.padding(start = 16.dp))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(cancelLabel) } },
    )
}
