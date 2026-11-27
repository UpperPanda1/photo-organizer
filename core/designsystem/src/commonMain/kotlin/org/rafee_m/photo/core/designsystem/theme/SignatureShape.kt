package org.rafee_m.photo.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp

/**
 * The app's signature shape: [large] corners top-start and bottom-end, [small] ones on the other two (they mirror
 * in right-to-left layouts). Used by the home cards, the session cards and the settings groups, so the look is the
 * app's rather than one screen's.
 */
fun mirroredShape(large: Dp, small: Dp): RoundedCornerShape =
    RoundedCornerShape(topStart = large, topEnd = small, bottomEnd = large, bottomStart = small)
