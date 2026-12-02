package com.topnotchlock.workorder.ui.screens

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.topnotchlock.workorder.data.VendorTemplate
import com.topnotchlock.workorder.parsing.FieldExtractionResult
import com.topnotchlock.workorder.parsing.VendorParser
import com.topnotchlock.workorder.ui.MainViewModel
import com.topnotchlock.workorder.ui.components.AdaptiveSheets
import com.topnotchlock.workorder.ui.components.ClipboardScreen
import com.topnotchlock.workorder.ui.components.EmptyState
import com.topnotchlock.workorder.ui.components.ErrorNote
import com.topnotchlock.workorder.ui.components.FormField
import com.topnotchlock.workorder.ui.components.Gap
import com.topnotchlock.workorder.ui.components.LocalSnackbar
import com.topnotchlock.workorder.ui.components.Note
import com.topnotchlock.workorder.ui.components.OrionButton
import com.topnotchlock.workorder.ui.components.OrionButtonStyle
import com.topnotchlock.workorder.ui.components.PaperRule
import com.topnotchlock.workorder.ui.components.PaperSheet
import com.topnotchlock.workorder.ui.components.ScrollBody
import com.topnotchlock.workorder.ui.components.SectionLabel
import com.topnotchlock.workorder.ui.components.StampBadge
import com.topnotchlock.workorder.ui.theme.Orion
import kotlinx.coroutines.launch

@Composable
fun VendorEditScreen(viewModel: MainViewModel, vendorId: String, onBack: () -> Unit) {
    val vendor = viewModel.vendors.firstOrNull { it.id == vendorId }
    ClipboardScreen(title = vendor?.name ?: "Vendor", subtitle = "Extraction rules", onBack = onBack) {
        VendorEditorPane(viewModel, vendorId, onDeleted = onBack)
    }
}

/**
 * Rules editor + test bench for one vendor. Used full-screen on phones and as the detail
 * pane beside the vendor list on wide screens.
 */
@Composable
fun VendorEditorPane(
    viewModel: MainViewModel,
    vendorId: String,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = Orion.colors
    val snackbar = LocalSnackbar.current
    val scope = rememberCoroutineScope()
    val vendor = viewModel.vendors.firstOrNull { it.id == vendorId }

    if (vendor == null) {
        ScrollBody(modifier) {
            PaperSheet { EmptyState("Vendor not found", "It may have been deleted. Pick another vendor from the list.") }
        }
        return
    }

    var jsonText by rememberSaveable(vendorId) { mutableStateOf(vendor.toJsonString()) }
    var saveError by remember(vendorId) { mutableStateOf<String?>(null) }
    var testInput by rememberSaveable(vendorId) { mutableStateOf("") }
    var testResults by remember(vendorId) { mutableStateOf<List<FieldExtractionResult>?>(null) }
    var confirmDelete by remember(vendorId) { mutableStateOf(false) }

    fun parse(): VendorTemplate? = try {
        saveError = null
        VendorTemplate.fromJsonString(jsonText).let { if (it.id.isBlank()) it.copy(id = vendorId) else it }
    } catch (e: Exception) {
        saveError = "Invalid JSON: ${e.message}"
        null
    }

    ScrollBody(modifier) {
        AdaptiveSheets(
            sheets = listOf(
                {
                    PaperSheet(stacked = true) {
                        SectionLabel("Vendor rules")
                        Gap()
                        Note(
                            "Each vendor's parsing rules are stored as JSON. Every field needs a strategy: " +
                                "AFTER_LABEL (grab text after a label like \"Site Name:\"), BETWEEN_LABELS (grab " +
                                "everything between two labels - good for multi-line problem descriptions), " +
                                "REGEX (advanced pattern with one capture group), or STATIC (always use a fixed value)."
                        )
                        FormField(
                            label = "Rules (JSON)",
                            value = jsonText,
                            onValueChange = { jsonText = it; saveError = null },
                            singleLine = false,
                            minLines = 12,
                            textStyle = Orion.type.typed.copy(fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 18.sp)
                        )
                        saveError?.let {
                            Gap()
                            ErrorNote(it)
                        }
                        Gap(10.dp)
                        OrionButton(
                            text = "Save vendor rules",
                            onClick = {
                                parse()?.let { parsed ->
                                    // The id is the file name: keep it fixed so Save can't fork a second vendor.
                                    viewModel.saveVendor(parsed.copy(id = vendorId))
                                    scope.launch { snackbar.showSnackbar("${parsed.name} rules saved.") }
                                }
                            },
                            icon = Icons.Filled.Save,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Gap()
                        OrionButton(
                            text = "Delete vendor",
                            onClick = { confirmDelete = true },
                            style = OrionButtonStyle.Destructive,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                {
                    PaperSheet {
                        SectionLabel("Test extraction")
                        Gap()
                        Note(
                            "Paste a real (or made-up) sample request and run the test to see exactly what each " +
                                "field would come out as, without creating a work order. Uses the rules as typed, saved or not."
                        )
                        FormField(
                            label = "Sample request text",
                            value = testInput,
                            onValueChange = { testInput = it },
                            singleLine = false,
                            minLines = 5,
                            placeholder = "Paste a sample request..."
                        )
                        Gap(10.dp)
                        OrionButton(
                            text = "Run test",
                            onClick = { parse()?.let { testResults = VendorParser.parse(testInput, it) } },
                            style = OrionButtonStyle.Secondary,
                            enabled = testInput.isNotBlank(),
                            icon = Icons.Filled.PlayArrow,
                            modifier = Modifier.fillMaxWidth()
                        )
                        testResults?.let { results ->
                            Gap(12.dp)
                            results.forEach { result ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                                        Text(result.field.label.uppercase(), style = Orion.type.label, color = colors.inkSecondary)
                                        Text(
                                            result.value.ifBlank { "(empty)" },
                                            style = Orion.type.typed,
                                            color = if (result.matched) colors.ink else colors.inkTertiary
                                        )
                                    }
                                    if (!result.matched) {
                                        StampBadge("Not found", rotation = 0f, modifier = Modifier.padding(start = 8.dp))
                                    }
                                }
                                PaperRule()
                            }
                        }
                    }
                }
            ),
            minColumnWidth = 360.dp,
            maxColumns = 2
        )
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete ${vendor.name}?",
            body = "Its extraction rules are removed from this device. Work orders already in History are not affected.",
            confirmLabel = "Delete",
            onConfirm = {
                confirmDelete = false
                viewModel.deleteVendor(vendorId)
                onDeleted()
            },
            onDismiss = { confirmDelete = false }
        )
    }
}
