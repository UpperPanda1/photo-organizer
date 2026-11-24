package org.rafee_m.photo.feature.organizer.swipe

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.session.SessionItem
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.SwiperConfig
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.card_full_screen
import org.rafee_m.photo.feature.organizer.resources.card_open_elsewhere

/** What the photo card's buttons do; a button shows only with its action here and its switch on in the settings. */
class CardActions(
    val onOpenElsewhere: ((SessionItem) -> Unit)? = null,
    val onFullScreen: ((SessionItem) -> Unit)? = null,
)

/** Strength of the faint shade under the buttons at the top of the card, so white icons read on a light photo. */
private const val BUTTON_SCRIM_ALPHA = 0.35f
private val ButtonScrimHeight = 72.dp

/**
 * Small icon buttons at the top corners of the top card (no fill behind them): open in another app at the top left,
 * full screen at the top right. Taps only; a drag that starts on a button still moves the card (the button never
 * consumes movement).
 */
@Composable
internal fun BoxScope.CardButtons(item: SessionItem, config: SwiperConfig, actions: CardActions) {
    val openElsewhere = actions.onOpenElsewhere?.takeIf { config.showOpenWithButton }
    val fullScreen = actions.onFullScreen?.takeIf { config.showFullScreenButton }
    if (openElsewhere == null && fullScreen == null) return
    val scrim = MaterialTheme.colorScheme.scrim.copy(alpha = BUTTON_SCRIM_ALPHA)
    Box(
        Modifier.align(Alignment.TopCenter).fillMaxWidth().height(ButtonScrimHeight)
            .background(Brush.verticalGradient(listOf(scrim, Color.Transparent))),
    )
    if (openElsewhere != null) {
        IconButton(
            onClick = { openElsewhere(item) },
            modifier = Modifier.align(Alignment.TopStart).padding(8.dp).testTag(OrganizerTestTags.CARD_OPEN_ELSEWHERE),
        ) {
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, stringResource(Res.string.card_open_elsewhere), tint = OnPhoto)
        }
    }
    if (fullScreen != null) {
        IconButton(
            onClick = { fullScreen(item) },
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).testTag(OrganizerTestTags.CARD_FULL_SCREEN),
        ) {
            Icon(Icons.Rounded.Fullscreen, stringResource(Res.string.card_full_screen), tint = OnPhoto)
        }
    }
}
