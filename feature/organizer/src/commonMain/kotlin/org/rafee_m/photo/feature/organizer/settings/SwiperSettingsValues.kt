package org.rafee_m.photo.feature.organizer.settings

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.swiper_settings_value_percent
import kotlin.math.roundToInt

// Slider steps and value labels of Settings → Swipe & Organize. Each default in SwiperConfig sits on a step.

internal const val PERCENT_STEP = 0.05f
internal const val FLICK_STEP = 300f
internal const val MILLIS_STEP = 100L
internal const val SIZE_STEP = 4
internal const val PERCENT = 100

@Composable
internal fun percent(fraction: Float) =
    valueWithUnit(Res.string.swiper_settings_value_percent, (fraction * PERCENT).roundToInt())

@Composable
internal fun valueWithUnit(format: StringResource, value: Int) = stringResource(format, value.toString())

internal fun Float.roundTo(step: Float) = (this / step).roundToInt() * step

/** Rounds to whole percent steps, so floating-point noise (0.30000001) is never stored. */
internal fun Float.toPercentStep() = (roundTo(PERCENT_STEP) * PERCENT).roundToInt() / PERCENT.toFloat()

internal fun IntRange.toFloatRange() = first.toFloat()..last.toFloat()

/** Slider "steps" (the stops between the two ends) for values [step] apart. */
internal fun IntRange.stepsOf(step: Int) = (last - first) / step - 1

internal fun ClosedFloatingPointRange<Float>.stepsOf(step: Float) = ((endInclusive - start) / step).roundToInt() - 1
