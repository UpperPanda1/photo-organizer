package org.rafee_m.photo.core.designsystem.component

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * A screen's name in its top bar. The bar is of one height whatever the text size, and cuts off what is higher:
 * a long name on a narrow phone goes over two lines and shrinks until both are whole.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarTitle(text: String) {
    val style = LocalTextStyle.current
    Text(
        text,
        modifier = Modifier.heightIn(max = TopAppBarDefaults.TopAppBarExpandedHeight),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        // In em, so that the lines shrink with the letters.
        style = style.copy(lineHeight = (style.lineHeight.value / style.fontSize.value).em),
        autoSize = TextAutoSize.StepBased(minFontSize = MinTitleSize, maxFontSize = style.fontSize),
    )
}

private val MinTitleSize = 12.sp
