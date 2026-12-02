@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.topnotchlock.workorder.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.topnotchlock.workorder.data.db.WorkOrderEntity
import com.topnotchlock.workorder.ui.MainViewModel
import com.topnotchlock.workorder.ui.components.ClipboardScreen
import com.topnotchlock.workorder.ui.components.EmptyState
import com.topnotchlock.workorder.ui.components.LocalSnackbar
import com.topnotchlock.workorder.ui.components.LocalWidthClass
import com.topnotchlock.workorder.ui.components.OrionButton
import com.topnotchlock.workorder.ui.components.OrionIconButton
import com.topnotchlock.workorder.ui.components.PaperSheet
import com.topnotchlock.workorder.ui.components.StampBadge
import com.topnotchlock.workorder.ui.components.TwoPaneMinWidth
import com.topnotchlock.workorder.ui.components.WidthClass
import com.topnotchlock.workorder.ui.theme.Orion
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    viewModel: MainViewModel,
    onOpenPdf: (File) -> Unit,
    onNewWorkOrder: () -> Unit
) {
    val history by viewModel.history.collectAsState()
    val snackbar = LocalSnackbar.current
    val scope = rememberCoroutineScope()
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy  h:mm a", Locale.US) }
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }

    fun delete(entity: WorkOrderEntity) {
        viewModel.deleteHistory(entity)
        if (selectedId == entity.id) selectedId = null
        scope.launch {
            val result = snackbar.showSnackbar(
                message = "Deleted ${entity.woNumber.ifBlank { "work order" }}",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.restoreHistory(entity) else viewModel.purgeHistoryFile(entity)
        }
    }

    ClipboardScreen(
        title = "History",
        subtitle = if (history.isEmpty()) null else "${history.size} work order${if (history.size == 1) "" else "s"}  •  swipe a row to delete"
    ) {
        val gutter = if (LocalWidthClass.current == WidthClass.Compact) 12.dp else 20.dp
        if (history.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(horizontal = gutter)) {
                PaperSheet {
                    EmptyState(
                        title = "No work orders yet",
                        body = "Every PDF you generate is filed here so you can open, share or save it again.",
                        action = { OrionButton("New work order", onNewWorkOrder, Modifier.fillMaxWidth()) }
                    )
                }
            }
            return@ClipboardScreen
        }

        BoxWithConstraints(Modifier.fillMaxSize()) {
            val twoPane = maxWidth >= TwoPaneMinWidth
            val selected = history.firstOrNull { it.id == selectedId } ?: history.first()

            val list: @Composable (Modifier) -> Unit = { listModifier ->
                LazyColumn(
                    modifier = listModifier,
                    contentPadding = PaddingValues(start = gutter, end = gutter, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(history, key = { it.id }) { entity ->
                        HistoryRow(
                            entity = entity,
                            dateText = dateFormat.format(Date(entity.createdAtMillis)),
                            selected = twoPane && entity.id == selected.id,
                            onOpen = {
                                if (twoPane) selectedId = entity.id else onOpenPdf(File(entity.pdfPath))
                            },
                            onDelete = { delete(entity) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }

            if (twoPane) {
                // List and PDF side by side.
                Row(Modifier.fillMaxSize()) {
                    list(Modifier.weight(0.42f).fillMaxHeight())
                    PdfPane(
                        viewModel = viewModel,
                        filePath = selected.pdfPath,
                        modifier = Modifier.weight(0.58f).fillMaxHeight().padding(end = gutter, bottom = 12.dp)
                    )
                }
            } else {
                list(Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun HistoryRow(
    entity: WorkOrderEntity,
    dateText: String,
    selected: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = Orion.colors
    val fileMissing = remember(entity.pdfPath) { !File(entity.pdfPath).exists() }
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value != SwipeToDismissBoxValue.Settled) onDelete()
            value != SwipeToDismissBoxValue.Settled
        },
        positionalThreshold = { distance -> distance * 0.4f }
    )
    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            val alignEnd = dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.stampRed, RoundedCornerShape(3.dp))
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start
            ) {
                Icon(Icons.Filled.Delete, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White)
                Text("  Delete", style = Orion.type.button, color = androidx.compose.ui.graphics.Color.White)
            }
        }
    ) {
        PaperSheet(
            contentPadding = PaddingValues(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            modifier = Modifier
                .then(if (selected) Modifier.border(2.dp, colors.accent, RoundedCornerShape(3.dp)) else Modifier)
                .clickable(role = Role.Button, onClickLabel = "Open PDF", onClick = onOpen)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            entity.woNumber.ifBlank { "(no number)" },
                            style = Orion.type.typed.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (entity.vendorName.isNotBlank()) {
                            StampBadge(entity.vendorName, color = colors.inkSecondary, rotation = 0f, modifier = Modifier.padding(start = 10.dp))
                        }
                    }
                    Text(
                        entity.siteName.ifBlank { "(no site name)" },
                        style = Orion.type.bodyStrong,
                        color = colors.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        listOf(entity.companyName, dateText).filter { it.isNotBlank() }.joinToString("  •  "),
                        style = Orion.type.caption,
                        color = colors.inkSecondary
                    )
                    if (fileMissing) {
                        StampBadge("PDF missing", color = colors.stampRed, rotation = 0f, modifier = Modifier.padding(top = 4.dp))
                    }
                }
                // Same action as the swipe, for anyone who can't or doesn't want to swipe.
                OrionIconButton(Icons.Filled.Delete, "Delete ${entity.woNumber}", onDelete, tint = colors.inkTertiary)
            }
        }
    }
}
