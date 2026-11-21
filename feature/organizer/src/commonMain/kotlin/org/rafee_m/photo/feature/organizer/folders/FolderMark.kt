package org.rafee_m.photo.feature.organizer.folders

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.rafee_m.photo.core.designsystem.theme.folderAccent
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.OrganizerTestTags

/** A folder's colour as a dot, or as a star for a universal folder. */
@Composable
internal fun FolderMark(folder: TargetFolder, modifier: Modifier = Modifier) {
    val accent = folderAccent(folder.colorIndex)
    if (folder.universal) {
        Icon(
            Icons.Rounded.Star,
            contentDescription = null,
            tint = accent,
            modifier = modifier.size(16.dp).testTag(OrganizerTestTags.universalStar(folder.id)),
        )
    } else {
        Box(modifier.size(16.dp), contentAlignment = Alignment.Center) {
            Surface(shape = CircleShape, color = accent, modifier = Modifier.size(10.dp)) {}
        }
    }
}
