package org.rafee_m.photo.feature.organizer.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TableRows
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.designsystem.component.BarTitle
import org.rafee_m.photo.core.designsystem.component.SettingsChoice
import org.rafee_m.photo.core.designsystem.component.SettingsGroup
import org.rafee_m.photo.core.designsystem.component.SettingsHeading
import org.rafee_m.photo.core.designsystem.component.SettingsLink
import org.rafee_m.photo.core.designsystem.component.SettingsSegmented
import org.rafee_m.photo.core.designsystem.component.SettingsSlider
import org.rafee_m.photo.core.designsystem.component.SettingsSwitch
import org.rafee_m.photo.core.session.UniversalPlacement
import org.rafee_m.photo.feature.organizer.SortChoice
import org.rafee_m.photo.feature.organizer.SwiperConfig
import org.rafee_m.photo.feature.organizer.SwiperLimits
import org.rafee_m.photo.feature.organizer.TrayPosition
import org.rafee_m.photo.feature.organizer.TrayStyle
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.organizer_back
import org.rafee_m.photo.feature.organizer.resources.organizer_cancel
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_card
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_carry
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_carry_summary
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_date
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_default_sort
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_distance
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_distance_summary
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_file_name
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_flick
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_flick_summary
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_full_screen_button
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_full_screen_button_summary
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_gestures
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_grid_rows
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_grid_rows_summary
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_haptics
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_haptics_summary
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_new_sessions
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_open_button
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_open_button_summary
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_page_flip
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_page_flip_summary
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_performance
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_picker_thumbnails
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_picker_thumbnails_summary
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_preload
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_preload_summary
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_reset
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_reset_body
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_reset_confirm
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_reset_summary
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_reset_title
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_same_distance
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_same_distance_off
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_same_distance_on
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_size
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_strip
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_strip_numbers
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_strip_numbers_summary
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_strip_size
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_strip_visible
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_strip_visible_summary
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_swap
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_swap_off
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_swap_on
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_title
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_tray
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_tray_bottom
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_tray_chips
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_tray_grid
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_tray_position
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_tray_style
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_tray_style_summary
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_tray_top
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_tray_visible
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_tray_visible_summary
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_universal
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_universal_end
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_universal_none
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_universal_placement
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_universal_placement_summary
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_universal_start
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_value_dp
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_value_ms
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_value_speed
import kotlin.math.roundToInt

/** Changes to the stored options, one transform per control. */
typealias SwiperConfigChange = ((SwiperConfig) -> SwiperConfig) -> Unit

/**
 * Settings → Swipe & Organize: every option of the swipe screen and of starting a session, grouped by what it
 * affects. Options of a hidden tray or strip stay visible but disabled. [universalFolders] are the universal folders'
 * names, in order (null while being read); their own page chooses them. Stateless.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwiperSettingsScreen(
    config: SwiperConfig,
    universalFolders: List<String>?,
    onBack: () -> Unit,
    onChange: SwiperConfigChange,
    onReset: () -> Unit,
    onOpenUniversalFolders: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { BarTitle(stringResource(Res.string.swiper_settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.organizer_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding)) {
            Gestures(config, onChange)
            ImageCard(config, onChange)
            Tray(config, onChange)
            Strip(config, onChange)
            NewSessions(config, universalFolders, onChange, onOpenUniversalFolders)
            SettingsHeading(stringResource(Res.string.swiper_settings_performance))
            SettingsGroup {
                SettingsSlider(
                    title = stringResource(Res.string.swiper_settings_preload),
                    summary = stringResource(Res.string.swiper_settings_preload_summary),
                    icon = Icons.Rounded.Memory,
                    value = config.preloadCount.toFloat(),
                    range = SwiperLimits.preloadCount.toFloatRange(),
                    steps = SwiperLimits.preloadCount.stepsOf(1),
                    valueText = { it.roundToInt().toString() },
                    onValueChange = { v -> onChange { it.copy(preloadCount = v.roundToInt()) } },
                    modifier = Modifier.testTag(SwiperSettingsTestTags.PRELOAD),
                )
            }
            Spacer(Modifier.height(16.dp))
            SettingsGroup {
                SettingsLink(
                    title = stringResource(Res.string.swiper_settings_reset),
                    summary = stringResource(Res.string.swiper_settings_reset_summary),
                    icon = Icons.Rounded.RestartAlt,
                    onClick = { confirmReset = true },
                    opensPage = false,
                    modifier = Modifier.testTag(SwiperSettingsTestTags.RESET),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
    if (confirmReset) {
        ResetDialog(
            onConfirm = {
                confirmReset = false
                onReset()
            },
            onDismiss = { confirmReset = false },
        )
    }
}

@Composable
private fun Gestures(config: SwiperConfig, onChange: SwiperConfigChange) {
    SettingsHeading(stringResource(Res.string.swiper_settings_gestures))
    SettingsGroup {
        SettingsSwitch(
            title = stringResource(Res.string.swiper_settings_swap),
            summary = stringResource(
                if (config.swapDirections) Res.string.swiper_settings_swap_on else Res.string.swiper_settings_swap_off,
            ),
            icon = Icons.Rounded.SwapHoriz,
            checked = config.swapDirections,
            onCheckedChange = { on -> onChange { it.copy(swapDirections = on) } },
            modifier = Modifier.testTag(SwiperSettingsTestTags.SWAP),
        )
        SettingsSlider(
            title = stringResource(Res.string.swiper_settings_distance),
            summary = stringResource(Res.string.swiper_settings_distance_summary),
            icon = Icons.Rounded.Straighten,
            value = config.swipeThreshold,
            range = SwiperLimits.swipeThreshold,
            steps = SwiperLimits.swipeThreshold.stepsOf(PERCENT_STEP),
            valueText = { percent(it) },
            onValueChange = { v -> onChange { it.copy(swipeThreshold = v.toPercentStep()) } },
            modifier = Modifier.testTag(SwiperSettingsTestTags.DISTANCE),
        )
        SettingsSwitch(
            title = stringResource(Res.string.swiper_settings_same_distance),
            summary = stringResource(
                if (config.sameDistanceUpDown) {
                    Res.string.swiper_settings_same_distance_on
                } else {
                    Res.string.swiper_settings_same_distance_off
                },
            ),
            icon = Icons.Rounded.Height,
            checked = config.sameDistanceUpDown,
            onCheckedChange = { on -> onChange { it.copy(sameDistanceUpDown = on) } },
            modifier = Modifier.testTag(SwiperSettingsTestTags.SAME_DISTANCE_UP_DOWN),
        )
        SettingsSlider(
            title = stringResource(Res.string.swiper_settings_flick),
            summary = stringResource(Res.string.swiper_settings_flick_summary),
            icon = Icons.Rounded.Speed,
            value = config.flingVelocityDp,
            range = SwiperLimits.flingVelocityDp,
            steps = SwiperLimits.flingVelocityDp.stepsOf(FLICK_STEP),
            valueText = { valueWithUnit(Res.string.swiper_settings_value_speed, it.roundToInt()) },
            onValueChange = { v -> onChange { it.copy(flingVelocityDp = v.roundTo(FLICK_STEP)) } },
            modifier = Modifier.testTag(SwiperSettingsTestTags.FLICK),
        )
        SettingsSwitch(
            title = stringResource(Res.string.swiper_settings_haptics),
            summary = stringResource(Res.string.swiper_settings_haptics_summary),
            icon = Icons.Rounded.Vibration,
            checked = config.haptics,
            onCheckedChange = { on -> onChange { it.copy(haptics = on) } },
            modifier = Modifier.testTag(SwiperSettingsTestTags.HAPTICS),
        )
    }
}

/** What the photo card shows over the photo. */
@Composable
private fun ImageCard(config: SwiperConfig, onChange: SwiperConfigChange) {
    SettingsHeading(stringResource(Res.string.swiper_settings_card))
    SettingsGroup {
        SettingsSwitch(
            title = stringResource(Res.string.swiper_settings_file_name),
            icon = Icons.Rounded.Title,
            checked = config.showFileName,
            onCheckedChange = { on -> onChange { it.copy(showFileName = on) } },
            modifier = Modifier.testTag(SwiperSettingsTestTags.FILE_NAME),
        )
        SettingsSwitch(
            title = stringResource(Res.string.swiper_settings_date),
            icon = Icons.Rounded.Event,
            checked = config.showDate,
            onCheckedChange = { on -> onChange { it.copy(showDate = on) } },
            modifier = Modifier.testTag(SwiperSettingsTestTags.DATE),
        )
        SettingsSwitch(
            title = stringResource(Res.string.swiper_settings_size),
            icon = Icons.Rounded.Info,
            checked = config.showSize,
            onCheckedChange = { on -> onChange { it.copy(showSize = on) } },
            modifier = Modifier.testTag(SwiperSettingsTestTags.SIZE),
        )
        SettingsSwitch(
            title = stringResource(Res.string.swiper_settings_open_button),
            summary = stringResource(Res.string.swiper_settings_open_button_summary),
            icon = Icons.AutoMirrored.Rounded.OpenInNew,
            checked = config.showOpenWithButton,
            onCheckedChange = { on -> onChange { it.copy(showOpenWithButton = on) } },
            modifier = Modifier.testTag(SwiperSettingsTestTags.OPEN_BUTTON),
        )
        SettingsSwitch(
            title = stringResource(Res.string.swiper_settings_full_screen_button),
            summary = stringResource(Res.string.swiper_settings_full_screen_button_summary),
            icon = Icons.Rounded.Fullscreen,
            checked = config.showFullScreenButton,
            onCheckedChange = { on -> onChange { it.copy(showFullScreenButton = on) } },
            modifier = Modifier.testTag(SwiperSettingsTestTags.FULL_SCREEN_BUTTON),
        )
    }
}

@Composable
private fun Tray(config: SwiperConfig, onChange: SwiperConfigChange) {
    val on = config.trayVisible
    SettingsHeading(stringResource(Res.string.swiper_settings_tray))
    SettingsGroup {
        SettingsSwitch(
            title = stringResource(Res.string.swiper_settings_tray_visible),
            summary = stringResource(Res.string.swiper_settings_tray_visible_summary),
            icon = Icons.Rounded.Folder,
            checked = on,
            onCheckedChange = { visible -> onChange { it.copy(trayVisible = visible) } },
            modifier = Modifier.testTag(SwiperSettingsTestTags.TRAY),
        )
        SettingsSegmented(
            title = stringResource(Res.string.swiper_settings_tray_position),
            icon = Icons.Rounded.SwapVert,
            options = TrayPosition.entries,
            selected = config.trayPosition,
            label = {
                val top = it == TrayPosition.TOP
                stringResource(if (top) Res.string.swiper_settings_tray_top else Res.string.swiper_settings_tray_bottom)
            },
            onSelect = { position -> onChange { it.copy(trayPosition = position) } },
            enabled = on,
            optionTag = SwiperSettingsTestTags::trayPosition,
        )
        SettingsSegmented(
            title = stringResource(Res.string.swiper_settings_tray_style),
            summary = stringResource(Res.string.swiper_settings_tray_style_summary),
            icon = Icons.Rounded.GridView,
            options = TrayStyle.entries,
            selected = config.trayStyle,
            label = {
                stringResource(it.label)
            },
            onSelect = { style -> onChange { it.copy(trayStyle = style) } },
            enabled = on,
            optionTag = SwiperSettingsTestTags::trayStyle,
        )
        SettingsSegmented(
            title = stringResource(Res.string.swiper_settings_grid_rows),
            summary = stringResource(Res.string.swiper_settings_grid_rows_summary),
            icon = Icons.Rounded.TableRows,
            options = SwiperLimits.gridRows.toList(),
            selected = config.gridRows,
            label = { it.toString() },
            onSelect = { rows -> onChange { it.copy(gridRows = rows) } },
            enabled = on,
            optionTag = SwiperSettingsTestTags::gridRows,
        )
        SettingsSlider(
            title = stringResource(Res.string.swiper_settings_page_flip),
            summary = stringResource(Res.string.swiper_settings_page_flip_summary),
            icon = Icons.Rounded.Timer,
            value = config.pageFlipDelayMillis.toFloat(),
            range = SwiperLimits.pageFlipDelayMillis.first.toFloat()..SwiperLimits.pageFlipDelayMillis.last.toFloat(),
            steps = ((SwiperLimits.pageFlipDelayMillis.last - SwiperLimits.pageFlipDelayMillis.first) / MILLIS_STEP - 1)
                .toInt(),
            valueText = { valueWithUnit(Res.string.swiper_settings_value_ms, it.roundToInt()) },
            onValueChange = { v ->
                onChange { it.copy(pageFlipDelayMillis = v.roundTo(MILLIS_STEP.toFloat()).toLong()) }
            },
            enabled = on,
            modifier = Modifier.testTag(SwiperSettingsTestTags.PAGE_FLIP),
        )
        SettingsSlider(
            title = stringResource(Res.string.swiper_settings_carry),
            summary = stringResource(Res.string.swiper_settings_carry_summary),
            icon = Icons.Rounded.OpenWith,
            value = config.carryThreshold,
            range = SwiperLimits.carryThreshold,
            steps = SwiperLimits.carryThreshold.stepsOf(PERCENT_STEP),
            valueText = { percent(it) },
            onValueChange = { v -> onChange { it.copy(carryThreshold = v.toPercentStep()) } },
            enabled = on,
            modifier = Modifier.testTag(SwiperSettingsTestTags.CARRY),
        )
    }
}

@Composable
private fun Strip(config: SwiperConfig, onChange: SwiperConfigChange) {
    val on = config.stripVisible
    SettingsHeading(stringResource(Res.string.swiper_settings_strip))
    SettingsGroup {
        SettingsSwitch(
            title = stringResource(Res.string.swiper_settings_strip_visible),
            summary = stringResource(Res.string.swiper_settings_strip_visible_summary),
            icon = Icons.Rounded.ViewCarousel,
            checked = on,
            onCheckedChange = { visible -> onChange { it.copy(stripVisible = visible) } },
            modifier = Modifier.testTag(SwiperSettingsTestTags.STRIP),
        )
        SettingsSlider(
            title = stringResource(Res.string.swiper_settings_strip_size),
            icon = Icons.Rounded.PhotoSizeSelectLarge,
            value = config.stripThumbnailDp.toFloat(),
            range = SwiperLimits.stripThumbnailDp.toFloatRange(),
            steps = SwiperLimits.stripThumbnailDp.stepsOf(SIZE_STEP),
            valueText = { valueWithUnit(Res.string.swiper_settings_value_dp, it.roundToInt()) },
            onValueChange = { v -> onChange { it.copy(stripThumbnailDp = v.roundTo(SIZE_STEP.toFloat()).toInt()) } },
            enabled = on,
            modifier = Modifier.testTag(SwiperSettingsTestTags.STRIP_SIZE),
        )
        SettingsSwitch(
            title = stringResource(Res.string.swiper_settings_strip_numbers),
            summary = stringResource(Res.string.swiper_settings_strip_numbers_summary),
            icon = Icons.Rounded.Numbers,
            checked = config.stripNumbers,
            onCheckedChange = { numbers -> onChange { it.copy(stripNumbers = numbers) } },
            enabled = on,
            modifier = Modifier.testTag(SwiperSettingsTestTags.STRIP_NUMBERS),
        )
    }
}

@Composable
private fun NewSessions(
    config: SwiperConfig,
    universalFolders: List<String>?,
    onChange: SwiperConfigChange,
    onOpenUniversalFolders: () -> Unit,
) {
    SettingsHeading(stringResource(Res.string.swiper_settings_new_sessions))
    SettingsGroup {
        SettingsChoice(
            title = stringResource(Res.string.swiper_settings_default_sort),
            icon = Icons.AutoMirrored.Rounded.Sort,
            options = SortChoice.entries,
            selected = config.defaultSort,
            label = { stringResource(it.label) },
            onSelect = { choice -> onChange { it.copy(defaultSort = choice) } },
            cancelLabel = stringResource(Res.string.organizer_cancel),
            optionTag = SwiperSettingsTestTags::sort,
            modifier = Modifier.testTag(SwiperSettingsTestTags.DEFAULT_SORT),
        )
        SettingsLink(
            title = stringResource(Res.string.swiper_settings_universal),
            // Nothing until the folders are read, so "None" never shows for a moment.
            summary = universalFolders?.joinToString()
                ?.ifEmpty { stringResource(Res.string.swiper_settings_universal_none) },
            icon = Icons.Rounded.Star,
            onClick = onOpenUniversalFolders,
            modifier = Modifier.testTag(SwiperSettingsTestTags.UNIVERSAL_FOLDERS),
        )
        SettingsSegmented(
            title = stringResource(Res.string.swiper_settings_universal_placement),
            summary = stringResource(Res.string.swiper_settings_universal_placement_summary),
            icon = Icons.Rounded.VerticalAlignTop,
            options = UniversalPlacement.entries,
            selected = config.universalPlacement,
            label = {
                stringResource(
                    if (it == UniversalPlacement.START) {
                        Res.string.swiper_settings_universal_start
                    } else {
                        Res.string.swiper_settings_universal_end
                    },
                )
            },
            onSelect = { placement -> onChange { it.copy(universalPlacement = placement) } },
            optionTag = SwiperSettingsTestTags::universalPlacement,
        )
        SettingsSwitch(
            title = stringResource(Res.string.swiper_settings_picker_thumbnails),
            summary = stringResource(Res.string.swiper_settings_picker_thumbnails_summary),
            icon = Icons.Rounded.Image,
            checked = config.pickerThumbnails,
            onCheckedChange = { on -> onChange { it.copy(pickerThumbnails = on) } },
            modifier = Modifier.testTag(SwiperSettingsTestTags.PICKER_THUMBNAILS),
        )
    }
}

@Composable
private fun ResetDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.swiper_settings_reset_title)) },
        text = { Text(stringResource(Res.string.swiper_settings_reset_body)) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag(SwiperSettingsTestTags.CONFIRM_RESET)) {
                Text(stringResource(Res.string.swiper_settings_reset_confirm))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.organizer_cancel)) } },
    )
}

private val TrayStyle.label
    get() = when (this) {
        TrayStyle.CHIPS -> Res.string.swiper_settings_tray_chips
        TrayStyle.GRID -> Res.string.swiper_settings_tray_grid
    }
