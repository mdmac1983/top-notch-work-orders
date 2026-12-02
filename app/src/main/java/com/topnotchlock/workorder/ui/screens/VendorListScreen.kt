package com.topnotchlock.workorder.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.topnotchlock.workorder.data.VendorTemplate
import com.topnotchlock.workorder.ui.MainViewModel
import com.topnotchlock.workorder.ui.components.ClipboardScreen
import com.topnotchlock.workorder.ui.components.LocalWidthClass
import com.topnotchlock.workorder.ui.components.OrionButton
import com.topnotchlock.workorder.ui.components.OrionButtonStyle
import com.topnotchlock.workorder.ui.components.PaperSheet
import com.topnotchlock.workorder.ui.components.TwoPaneMinWidth
import com.topnotchlock.workorder.ui.components.WidthClass
import com.topnotchlock.workorder.ui.theme.Orion

@Composable
fun VendorListScreen(viewModel: MainViewModel, onEditVendor: (String) -> Unit) {
    val vendors = viewModel.vendors
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    // Whether list and editor are currently side by side (set from the measured width below).
    var isTwoPane by remember { mutableStateOf(false) }

    ClipboardScreen(
        title = "Vendors",
        subtitle = "${vendors.size} vendor${if (vendors.size == 1) "" else "s"}  •  rules are editable, no update needed"
    ) {
        val gutter = if (LocalWidthClass.current == WidthClass.Compact) 12.dp else 20.dp
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val twoPane = maxWidth >= TwoPaneMinWidth
            SideEffect { isTwoPane = twoPane }
            val selected = vendors.firstOrNull { it.id == selectedId } ?: vendors.firstOrNull()

            val grid: @Composable (Modifier) -> Unit = { gridModifier ->
                // Adaptive columns: one on a phone, more as the pane widens.
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 280.dp),
                    modifier = gridModifier,
                    contentPadding = PaddingValues(start = gutter, end = gutter, top = 4.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        OrionButton(
                            text = "Add vendor",
                            onClick = { showAddDialog = true },
                            icon = Icons.Filled.Add,
                            style = OrionButtonStyle.Primary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    items(vendors, key = { it.id }) { vendor ->
                        VendorCard(
                            vendor = vendor,
                            selected = twoPane && vendor.id == selected?.id,
                            onClick = { if (twoPane) selectedId = vendor.id else onEditVendor(vendor.id) }
                        )
                    }
                }
            }

            if (twoPane && selected != null) {
                Row(Modifier.fillMaxSize()) {
                    grid(Modifier.weight(0.4f).fillMaxHeight())
                    VendorEditorPane(
                        viewModel = viewModel,
                        vendorId = selected.id,
                        onDeleted = { selectedId = null },
                        modifier = Modifier.weight(0.6f).fillMaxHeight()
                    )
                }
            } else {
                grid(Modifier.fillMaxSize())
            }
        }
    }

    if (showAddDialog) {
        AddVendorDialog(
            onDismiss = { showAddDialog = false },
            onCreate = { name ->
                val created = viewModel.addVendor(name)
                showAddDialog = false
                selectedId = created.id
                // Go straight to the new vendor's rules; the two-pane layout already shows them.
                if (!isTwoPane) onEditVendor(created.id)
            }
        )
    }
}

@Composable
private fun VendorCard(vendor: VendorTemplate, selected: Boolean, onClick: () -> Unit) {
    val colors = Orion.colors
    PaperSheet(
        contentPadding = PaddingValues(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
        modifier = Modifier
            .then(if (selected) Modifier.border(2.dp, colors.accent, RoundedCornerShape(3.dp)) else Modifier)
            .clickable(role = Role.Button, onClickLabel = "Edit rules", onClick = onClick)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                Text(vendor.name, style = Orion.type.sheetTitle, color = colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("${vendor.rules.size} field rules", style = Orion.type.caption, color = colors.inkSecondary)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.inkTertiary, modifier = Modifier.padding(end = 4.dp))
        }
    }
}
