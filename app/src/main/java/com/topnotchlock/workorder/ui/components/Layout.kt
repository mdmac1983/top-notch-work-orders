package com.topnotchlock.workorder.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Window width bucket, from the Material window size class of the activity. */
enum class WidthClass { Compact, Medium, Expanded }

val LocalWidthClass = staticCompositionLocalOf { WidthClass.Compact }

/** App-wide snackbar host (shown above the navigation bar by the app shell). */
val LocalSnackbar = staticCompositionLocalOf<SnackbarHostState> { error("No snackbar host") }

/** Content at or above this width shows list and detail side by side. */
val TwoPaneMinWidth: Dp = 700.dp

/**
 * Standard screen frame: header on the board, then [content] filling the rest.
 * Insets: the header takes the top; the app shell takes the sides and bottom.
 */
@Composable
fun ClipboardScreen(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier.fillMaxSize()) {
        ScreenHeader(title = title, subtitle = subtitle, onBack = onBack, actions = actions)
        content()
    }
}

/** Scrolling body with the standard gutters. Tighter on phones, roomier on tablets. */
@Composable
fun ScrollBody(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val gutter = if (LocalWidthClass.current == WidthClass.Compact) 12.dp else 20.dp
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = gutter, end = gutter, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content
    )
}

/**
 * Lays [sheets] out in as many equal columns as fit at [minColumnWidth] (one on a
 * phone, two or three on a tablet), filling columns top to bottom in order. Reflows on
 * rotation and resize; never sets a fixed width.
 */
@Composable
fun AdaptiveSheets(
    sheets: List<@Composable () -> Unit>,
    modifier: Modifier = Modifier,
    minColumnWidth: Dp = 340.dp,
    maxColumns: Int = 3,
    spacing: Dp = 14.dp
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val fit = ((maxWidth + spacing) / (minColumnWidth + spacing)).toInt()
        val columns = fit.coerceIn(1, maxColumns).coerceAtMost(sheets.size.coerceAtLeast(1))
        if (columns == 1) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing)) { sheets.forEach { it() } }
        } else {
            // Split in reading order: first N go to column 1, next N to column 2, ...
            val perColumn = (sheets.size + columns - 1) / columns
            Row(horizontalArrangement = Arrangement.spacedBy(spacing), verticalAlignment = Alignment.Top) {
                sheets.chunked(perColumn).forEach { chunk ->
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing)) {
                        chunk.forEach { it() }
                    }
                }
            }
        }
    }
}

/** Keeps a single column of content from stretching edge to edge on wide screens. */
@Composable
fun ReadableWidth(modifier: Modifier = Modifier, max: Dp = 720.dp, content: @Composable () -> Unit) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = max).fillMaxWidth()) { content() }
    }
}

@Composable
fun Gap(height: Dp = 8.dp) {
    Spacer(Modifier.height(height))
}
