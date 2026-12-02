package com.topnotchlock.workorder.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.topnotchlock.workorder.data.FieldKey
import com.topnotchlock.workorder.data.WorkOrder
import com.topnotchlock.workorder.ui.MainViewModel
import com.topnotchlock.workorder.ui.components.AdaptiveSheets
import com.topnotchlock.workorder.ui.components.ClipboardScreen
import com.topnotchlock.workorder.ui.components.EmptyState
import com.topnotchlock.workorder.ui.components.ErrorNote
import com.topnotchlock.workorder.ui.components.FormField
import com.topnotchlock.workorder.ui.components.FormPicker
import com.topnotchlock.workorder.ui.components.Gap
import com.topnotchlock.workorder.ui.components.IssuedStamp
import com.topnotchlock.workorder.ui.components.LocalWidthClass
import com.topnotchlock.workorder.ui.components.Note
import com.topnotchlock.workorder.ui.components.OrionButton
import com.topnotchlock.workorder.ui.components.OrionButtonStyle
import com.topnotchlock.workorder.ui.components.PaperSheet
import com.topnotchlock.workorder.ui.components.RollingWoNumber
import com.topnotchlock.workorder.ui.components.ScrollBody
import com.topnotchlock.workorder.ui.components.SectionLabel
import com.topnotchlock.workorder.ui.components.SkeletonField
import com.topnotchlock.workorder.ui.components.StampBadge
import com.topnotchlock.workorder.ui.components.TearLine
import com.topnotchlock.workorder.ui.components.WidthClass
import com.topnotchlock.workorder.ui.theme.Orion
import java.io.File

@Composable
fun ReviewEditScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onDone: () -> Unit,
    onOpenPdf: (File) -> Unit,
    onAddCompany: () -> Unit
) {
    val context = LocalContext.current
    val colors = Orion.colors
    val draft = viewModel.draft
    val matched = viewModel.matchedFields
    val reading = viewModel.isExtracting
    var generatedFile by remember { mutableStateOf<File?>(null) }

    ClipboardScreen(title = "Review Work Order", onBack = onBack) {
        if (draft.woNumber.isBlank() && draft.vendorId.isBlank()) {
            // Nothing in progress (e.g. the app was restored straight onto this screen).
            ScrollBody {
                PaperSheet {
                    EmptyState(
                        title = "No work order in progress",
                        body = "Start one from New: choose the vendor and bring in their request.",
                        action = { OrionButton("Back to New", onBack, Modifier.fillMaxWidth()) }
                    )
                }
            }
            return@ClipboardScreen
        }

        val company = viewModel.companyById(draft.companyId)
        val logo = rememberCompanyLogo(company)

        ScrollBody {
            AdaptiveSheets(
                sheets = listOf(
                    // ---- Header: exactly what prints at the top of the work order ----
                    {
                        PaperSheet(stacked = true) {
                            Letterhead(
                                name = draft.companyName,
                                phone = draft.companyPhone,
                                address = draft.companyAddress,
                                logo = logo.takeIf { company?.headerLogo == true }
                            )
                            Gap(12.dp)
                            TearLine()
                            Gap(10.dp)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("WORK ORDER #", style = Orion.type.label, color = colors.inkSecondary)
                                    RollingWoNumber(draft.woNumber.ifBlank { "-" })
                                }
                                if (draft.vendorName.isNotBlank()) {
                                    StampBadge(draft.vendorName, color = colors.ink, rotation = 2f, modifier = Modifier.padding(start = 8.dp))
                                }
                            }
                            Gap(6.dp)
                            FormPicker(
                                label = "Company profile (header on the PDF)",
                                value = draft.companyName,
                                placeholder = "Select company"
                            ) { close ->
                                viewModel.companies.forEach { item ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(item.name, style = Orion.type.bodyStrong, color = colors.ink)
                                                Text(item.summary(), style = Orion.type.caption, color = colors.inkSecondary)
                                            }
                                        },
                                        onClick = {
                                            viewModel.updateDraftCompany(item)
                                            close()
                                        }
                                    )
                                }
                                HorizontalDivider(color = colors.rule)
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, tint = colors.accent) },
                                    text = { Text("Add company profile", style = Orion.type.bodyStrong, color = colors.accent) },
                                    onClick = {
                                        close()
                                        onAddCompany()
                                    }
                                )
                            }
                            FormField(
                                label = "Company phone (this work order)",
                                value = draft.companyPhone,
                                onValueChange = viewModel::updateDraftCompanyPhone,
                                placeholder = "Leave blank to print no phone",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                            )
                            FormField(
                                label = "Company address (this work order)",
                                value = draft.companyAddress,
                                onValueChange = viewModel::updateDraftCompanyAddress,
                                singleLine = false,
                                minLines = 2,
                                placeholder = "Leave blank to print no address"
                            )
                            if (LocalWidthClass.current == WidthClass.Compact) {
                                FormField("Work order #", draft.woNumber, viewModel::updateWoNumber)
                                FormField("Date", draft.date, viewModel::updateDate)
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    FormField("Work order #", draft.woNumber, viewModel::updateWoNumber, Modifier.weight(1f))
                                    FormField("Date", draft.date, viewModel::updateDate, Modifier.weight(1f))
                                }
                            }
                        }
                    },
                    // ---- Site information ----
                    {
                        PaperSheet {
                            SectionLabel("Site information")
                            Gap(4.dp)
                            if (reading) {
                                Note("Reading the request...")
                                listOf(0.75f, 0.4f, 0.9f, 0.55f, 0.45f).forEach { SkeletonField(valueFraction = it) }
                            } else {
                                Note("Highlighted fields weren't found in the request - fill those in by hand.")
                                ExtractedField(FieldKey.SITE_NAME, draft, matched, viewModel)
                                ExtractedField(FieldKey.SITE_ID, draft, matched, viewModel)
                                ExtractedField(FieldKey.ADDRESS, draft, matched, viewModel)
                                ExtractedField(FieldKey.CONTACT, draft, matched, viewModel)
                                ExtractedField(FieldKey.PHONE, draft, matched, viewModel, KeyboardType.Phone)
                            }
                        }
                    },
                    // ---- Job details, problem, generate ----
                    {
                        PaperSheet {
                            SectionLabel("Job details")
                            Gap(4.dp)
                            if (reading) {
                                listOf(0.5f, 0.5f).forEach { SkeletonField(valueFraction = it) }
                            } else {
                                ExtractedField(FieldKey.ARRIVE_BY, draft, matched, viewModel)
                                ExtractedField(FieldKey.COMPLETE_BY, draft, matched, viewModel)
                            }
                            Gap(10.dp)
                            SectionLabel("Problem reported")
                            Gap(4.dp)
                            if (reading) {
                                listOf(0.95f, 0.8f).forEach { SkeletonField(valueFraction = it) }
                            } else {
                                ExtractedField(FieldKey.PROBLEM, draft, matched, viewModel, multiline = true)
                            }
                        }
                    },
                    {
                        PaperSheet {
                            SectionLabel("Issue the work order")
                            Gap(10.dp)
                            OrionButton(
                                text = if (viewModel.isBusy && !reading) "Generating..." else "Generate PDF",
                                onClick = { viewModel.generatePdf { file -> generatedFile = file } },
                                enabled = !viewModel.isBusy,
                                loading = viewModel.isBusy && !reading,
                                icon = Icons.Filled.Description,
                                modifier = Modifier.fillMaxWidth()
                            )
                            viewModel.lastError?.let { error ->
                                Gap(12.dp)
                                ErrorNote(error)
                            }
                            generatedFile?.let { file ->
                                Gap(14.dp)
                                TearLine()
                                Gap(12.dp)
                                Box(Modifier.fillMaxWidth()) {
                                    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                                        Text("Work order saved", style = Orion.type.sheetTitle, color = colors.ink)
                                        Note("It's in History. View it here or share it to another app.", Modifier.padding(end = 132.dp))
                                        Gap(18.dp)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OrionButton("View PDF", { onOpenPdf(file) }, Modifier.weight(1f), OrionButtonStyle.Secondary, icon = Icons.Filled.Visibility)
                                            OrionButton("Share", { sharePdf(context, viewModel.shareUriFor(file)) }, Modifier.weight(1f), icon = Icons.Filled.Share)
                                        }
                                        Gap()
                                        OrionButton("Done - start another", onDone, Modifier.fillMaxWidth(), OrionButtonStyle.Plain)
                                    }
                                    // Keyed on the file so the stamp lands again for each PDF issued.
                                    androidx.compose.runtime.key(file.absolutePath) {
                                        IssuedStamp(modifier = Modifier.align(Alignment.TopEnd).padding(end = 6.dp), detail = draft.woNumber.take(14))
                                    }
                                }
                            }
                        }
                    }
                ),
                minColumnWidth = 340.dp,
                maxColumns = 2
            )
        }
    }
}

@Composable
private fun ExtractedField(
    field: FieldKey,
    draft: WorkOrder,
    matched: Set<FieldKey>,
    viewModel: MainViewModel,
    keyboardType: KeyboardType = KeyboardType.Text,
    multiline: Boolean = false
) {
    val value = draft.get(field)
    val found = field in matched
    // Stays highlighted until it has been found or filled in by hand.
    val flagged = !found && value.isBlank()
    FormField(
        label = field.label,
        value = value,
        onValueChange = { viewModel.updateDraftField(field, it) },
        singleLine = !multiline,
        minLines = if (multiline) 4 else 1,
        flagged = flagged,
        supporting = when {
            flagged -> "Not found - check this"
            !found -> "Entered by hand"
            else -> null
        },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType)
    )
}
