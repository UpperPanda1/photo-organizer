package org.rafee_m.photo.feature.organizer.folders

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.ViewDay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.stringResource
import org.rafee_m.photo.core.designsystem.theme.folderColors
import org.rafee_m.photo.core.session.TargetFolder
import org.rafee_m.photo.feature.organizer.OrganizerTestTags
import org.rafee_m.photo.feature.organizer.SwiperConfig
import org.rafee_m.photo.feature.organizer.TrayPosition
import org.rafee_m.photo.feature.organizer.TrayStyle
import org.rafee_m.photo.feature.organizer.resources.Res
import org.rafee_m.photo.feature.organizer.resources.folders_add
import org.rafee_m.photo.feature.organizer.resources.folders_collapse
import org.rafee_m.photo.feature.organizer.resources.folders_expand
import org.rafee_m.photo.feature.organizer.resources.folders_show_chips
import org.rafee_m.photo.feature.organizer.resources.folders_show_grid
import org.rafee_m.photo.feature.organizer.resources.folders_title
import kotlin.math.ceil

private const val GRID_COLUMNS = 4
private const val MAX_GRID_ROWS = 3
private const val HOVER_SCALE = 1.1f
private val EdgeZone = 48.dp
private val EdgeScrollStep = 14.dp

// Lazy-row content types: tiles of the same type reuse each other's composition.
private const val CONTENT_FOLDER = "folder"
private const val CONTENT_ADD = "add"

/**
 * The target-folder tray: a handle (collapse, switch chips/grid) and the folders. Tapping a folder moves the
 * current photo there; a photo can also be dragged onto a tile (see [DropTargets]). Stateless apart from scroll.
 */
@Composable
fun FolderTray(
    folders: List<TargetFolder>,
    style: TrayStyle,
    expanded: Boolean,
    config: SwiperConfig,
    targets: DropTargets,
    onFolder: (TargetFolder) -> Unit,
    onAdd: () -> Unit,
    onToggleExpanded: () -> Unit,
    onToggleStyle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().onGloballyPositioned { targets.trayBounds = it.boundsInRoot() }) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().height(36.dp).padding(start = 4.dp, end = 4.dp),
        ) {
            IconButton(onClick = onToggleExpanded, modifier = Modifier.testTag(OrganizerTestTags.TRAY_HANDLE)) {
                // The arrow points the way the tray folds: towards the screen edge it sits on.
                val foldsUp = expanded == (config.trayPosition == TrayPosition.TOP)
                Icon(
                    if (foldsUp) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    stringResource(if (expanded) Res.string.folders_collapse else Res.string.folders_expand),
                )
            }
            Text(
                stringResource(Res.string.folders_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (expanded) {
                IconButton(onClick = onToggleStyle, modifier = Modifier.testTag(OrganizerTestTags.TRAY_STYLE)) {
                    Icon(
                        if (style == TrayStyle.CHIPS) Icons.Rounded.GridView else Icons.Rounded.ViewDay,
                        stringResource(
                            if (style == TrayStyle.CHIPS) {
                                Res.string.folders_show_grid
                            } else {
                                Res.string.folders_show_chips
                            },
                        ),
                    )
                }
            }
        }
        if (expanded) {
            when (style) {
                TrayStyle.CHIPS -> ChipRow(folders, targets, onFolder, onAdd)
                TrayStyle.GRID -> Grid(folders, config, targets, onFolder, onAdd)
            }
        }
    }
}

@Composable
private fun ChipRow(
    folders: List<TargetFolder>,
    targets: DropTargets,
    onFolder: (TargetFolder) -> Unit,
    onAdd: () -> Unit,
) {
    val list = rememberLazyListState()
    val edge = with(LocalDensity.current) { EdgeZone.toPx() }
    val step = with(LocalDensity.current) { EdgeScrollStep.toPx() }
    // Carrying a photo near the row's left or right end scrolls it, one step per frame. Frames are requested only
    // while the finger is in an edge zone and the row can still move that way: a photo held anywhere else costs
    // no frames at all.
    LaunchedEffect(targets) {
        snapshotFlow { edgeDirection(targets, edge) }.collectLatest { direction ->
            while (direction != 0 && list.canScroll(direction)) {
                withFrameMillis { }
                list.scrollBy(direction * step)
            }
        }
    }
    LazyRow(
        state = list,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        items(folders, key = { it.id }, contentType = { CONTENT_FOLDER }) { folder ->
            FolderTile(folder, targets, onFolder, Modifier.height(40.dp), compact = true)
        }
        item(contentType = CONTENT_ADD) { AddTile(onAdd, Modifier.height(40.dp)) }
    }
}

/** -1 / +1 while a carried photo's finger is in the tray's left / right edge zone of width [edge], else 0. */
private fun edgeDirection(targets: DropTargets, edge: Float): Int {
    val finger = targets.finger ?: return 0
    val band = targets.trayBounds
    return when {
        finger.y !in band.top..band.bottom -> 0
        finger.x < band.left + edge -> -1
        finger.x > band.right - edge -> 1
        else -> 0
    }
}

private fun LazyListState.canScroll(direction: Int) = if (direction < 0) canScrollBackward else canScrollForward

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Grid(
    folders: List<TargetFolder>,
    config: SwiperConfig,
    targets: DropTargets,
    onFolder: (TargetFolder) -> Unit,
    onAdd: () -> Unit,
) {
    val rows = config.gridRows.coerceIn(1, MAX_GRID_ROWS)
    val perPage = GRID_COLUMNS * rows
    val cells = folders.size + 1 // + the "add" tile
    val pages = ceil(cells / perPage.toFloat()).toInt().coerceAtLeast(1)
    val pager = rememberPagerState { pages }
    FlipPageAtEdges(pager, targets, config.pageFlipDelayMillis)
    // Fixed height per row count, so the photo card never jumps when the page changes.
    HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth().height(GridRowHeight * rows + 8.dp)) { page ->
        Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (row in 0 until rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (column in 0 until GRID_COLUMNS) {
                        val index = page * perPage + row * GRID_COLUMNS + column
                        val cell = Modifier.weight(1f).height(GridRowHeight - 6.dp)
                        when {
                            index < folders.size -> FolderTile(folders[index], targets, onFolder, cell, compact = false)
                            index == folders.size -> AddTile(onAdd, cell)
                            else -> Box(cell)
                        }
                    }
                }
            }
        }
    }
    if (pages > 1) PageDots(pages, pager.currentPage)
}

private val GridRowHeight = 62.dp

/** Holding a carried photo at the grid's left or right edge flips the page after [delayMillis]. */
@Composable
private fun FlipPageAtEdges(pager: PagerState, targets: DropTargets, delayMillis: Long) {
    val edge = with(LocalDensity.current) { EdgeZone.toPx() }
    LaunchedEffect(pager, targets) {
        snapshotFlow { edgeDirection(targets, edge) }.collectLatest { direction ->
            if (direction != 0) {
                delay(delayMillis)
                val page = (pager.currentPage + direction).coerceIn(0, pager.pageCount - 1)
                pager.animateScrollToPage(page)
            }
        }
    }
}

@Composable
private fun PageDots(pages: Int, current: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        repeat(pages) { page ->
            Surface(
                shape = CircleShape,
                color = if (page == current) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                modifier = Modifier.size(6.dp),
            ) {}
        }
    }
}

@Composable
private fun FolderTile(
    folder: TargetFolder,
    targets: DropTargets,
    onFolder: (TargetFolder) -> Unit,
    modifier: Modifier,
    compact: Boolean,
) {
    val colors = folderColors(folder.colorIndex)
    val hovered = targets.hovered == folder.id
    DisposableEffect(folder.id) { onDispose { targets.unregister(folder.id) } }
    Surface(
        shape = RoundedCornerShape(if (compact) 20.dp else 16.dp),
        color = colors.container,
        contentColor = colors.content,
        border = if (hovered) BorderStroke(2.dp, colors.content) else null,
        modifier = modifier
            .onGloballyPositioned { targets.register(folder.id, it.boundsInRoot()) }
            .graphicsLayer {
                val scale = if (hovered) HOVER_SCALE else 1f
                scaleX = scale
                scaleY = scale
            }
            .clickable { onFolder(folder) }
            .testTag(OrganizerTestTags.folderTile(folder.id)),
    ) {
        if (compact) {
            // Chip: colour dot (a star for a universal folder) + one-line name.
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp)) {
                FolderMark(folder)
                Box(Modifier.width(6.dp))
                Text(
                    folder.name,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            // Grid tile: narrow, so the tile colour alone marks the folder and the name gets two lines; a universal
            // folder has a small star in the corner.
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                Text(
                    folder.name,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                if (folder.universal) FolderMark(folder, Modifier.align(Alignment.TopEnd).padding(top = 4.dp))
            }
        }
    }
}

@Composable
private fun AddTile(onAdd: () -> Unit, modifier: Modifier) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.clickable(onClick = onAdd).testTag(OrganizerTestTags.ADD_FOLDER),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(stringResource(Res.string.folders_add), style = MaterialTheme.typography.labelLarge)
        }
    }
}
