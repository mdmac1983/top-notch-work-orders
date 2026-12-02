package com.topnotchlock.workorder.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Save
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.topnotchlock.workorder.data.Company
import com.topnotchlock.workorder.data.LogoStore
import com.topnotchlock.workorder.ui.MainViewModel
import com.topnotchlock.workorder.ui.components.AdaptiveSheets
import com.topnotchlock.workorder.ui.components.ClipboardScreen
import com.topnotchlock.workorder.ui.components.ErrorNote
import com.topnotchlock.workorder.ui.components.FormField
import com.topnotchlock.workorder.ui.components.Gap
import com.topnotchlock.workorder.ui.components.LocalSnackbar
import com.topnotchlock.workorder.ui.components.Note
import com.topnotchlock.workorder.ui.components.OrionButton
import com.topnotchlock.workorder.ui.components.OrionButtonStyle
import com.topnotchlock.workorder.ui.components.PaperSheet
import com.topnotchlock.workorder.ui.components.ScrollBody
import com.topnotchlock.workorder.ui.components.SectionLabel
import com.topnotchlock.workorder.ui.components.SwitchRow
import com.topnotchlock.workorder.ui.components.TearLine
import com.topnotchlock.workorder.ui.nav.Routes
import kotlinx.coroutines.launch

/**
 * Add or edit one company profile: name, phone, mailing address and logo. Everything on
 * this screen prints in the work order header; the sheet at the top is a live preview.
 */
@Composable
fun CompanyEditScreen(viewModel: MainViewModel, companyId: String, onBack: () -> Unit) {
    val snackbar = LocalSnackbar.current
    val scope = rememberCoroutineScope()
    val isNew = companyId == Routes.NEW_COMPANY
    val existing = remember(companyId, viewModel.companies) { viewModel.companyById(companyId) }

    var name by rememberSaveable(companyId) { mutableStateOf(existing?.name.orEmpty()) }
    var phone by rememberSaveable(companyId) { mutableStateOf(existing?.phone.orEmpty()) }
    var address by rememberSaveable(companyId) { mutableStateOf(existing?.address.orEmpty()) }
    var headerLogo by rememberSaveable(companyId) { mutableStateOf(existing?.headerLogo ?: true) }
    var watermark by rememberSaveable(companyId) { mutableStateOf(existing?.watermark ?: true) }
    var makeDefault by rememberSaveable(companyId) { mutableStateOf(existing != null && existing.id == viewModel.defaultCompanyId) }
    var pickedLogo by rememberSaveable(companyId) { mutableStateOf<Uri?>(null) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    val savedLogo = rememberCompanyLogo(existing)
    val hasCustomLogo = existing != null && LogoStore.hasCustomLogo(existing)
    val pickLogo = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            pickedLogo = uri
            error = null
        }
    }

    ClipboardScreen(
        title = if (isNew) "New company profile" else "Company profile",
        subtitle = "Prints in the work order header",
        onBack = onBack
    ) {
        ScrollBody {
            AdaptiveSheets(
                sheets = listOf(
                    // ---- Live header preview + details ----
                    {
                        PaperSheet(stacked = true) {
                            Note("Header preview")
                            Gap(6.dp)
                            if (pickedLogo != null && headerLogo) {
                                // Newly picked, not saved yet: show it straight from the picker.
                                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                    AsyncImage(
                                        model = pickedLogo,
                                        contentDescription = "New logo",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.heightIn(max = 84.dp).widthIn(max = 180.dp)
                                    )
                                }
                                Gap(6.dp)
                                Letterhead(name, phone, address, logo = null)
                            } else {
                                Letterhead(name, phone, address, logo = savedLogo.takeIf { headerLogo })
                            }
                            Gap(12.dp)
                            TearLine()
                            Gap(6.dp)
                            FormField(
                                label = "Company name",
                                value = name,
                                onValueChange = { name = it; error = null },
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                            )
                            FormField(
                                label = "Phone",
                                value = phone,
                                onValueChange = { phone = it },
                                placeholder = "Leave blank to print no phone",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                            )
                            FormField(
                                label = "Address",
                                value = address,
                                onValueChange = { address = it },
                                singleLine = false,
                                minLines = 3,
                                placeholder = "Street\nSuite\nCity ST ZIP",
                                supporting = "One line per row, exactly as it should print.",
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                            )
                        }
                    },
                    // ---- Logo + options + actions ----
                    {
                        PaperSheet {
                            SectionLabel("Logo")
                            Gap()
                            Note(
                                when {
                                    pickedLogo != null -> "New logo selected. It's applied when you save."
                                    hasCustomLogo -> "This profile uses its own uploaded logo."
                                    existing?.isTopNotch == true -> "This profile uses the built-in Top Notch Lock logo. Upload one to replace it."
                                    else -> "No logo yet. Upload one from your device (PNG or JPG)."
                                }
                            )
                            Gap(10.dp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OrionButton(
                                    text = if (hasCustomLogo || pickedLogo != null) "Replace logo" else "Upload logo",
                                    onClick = { pickLogo.launch("image/*") },
                                    style = OrionButtonStyle.Secondary,
                                    icon = Icons.Filled.Image,
                                    modifier = Modifier.weight(1f)
                                )
                                if (hasCustomLogo || pickedLogo != null) {
                                    OrionButton(
                                        text = "Remove",
                                        onClick = {
                                            if (pickedLogo != null) {
                                                pickedLogo = null
                                            } else if (existing != null) {
                                                viewModel.removeCompanyLogo(existing)
                                                scope.launch { snackbar.showSnackbar("Logo removed.") }
                                            }
                                        },
                                        style = OrionButtonStyle.Destructive,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Gap()
                            SwitchRow(
                                title = "Logo at the top",
                                subtitle = "Print the logo above the company name",
                                checked = headerLogo,
                                onCheckedChange = { headerLogo = it }
                            )
                            SwitchRow(
                                title = "Faded watermark",
                                subtitle = "Print a large faded logo behind the work order",
                                checked = watermark,
                                onCheckedChange = { watermark = it }
                            )
                            Gap(10.dp)
                            SectionLabel("Options")
                            SwitchRow(
                                title = "Default profile",
                                subtitle = "Use for new work orders",
                                checked = makeDefault,
                                onCheckedChange = { makeDefault = it }
                            )
                            error?.let {
                                Gap()
                                ErrorNote(it)
                            }
                            Gap(12.dp)
                            OrionButton(
                                text = if (isNew) "Add profile" else "Save profile",
                                onClick = {
                                    saving = true
                                    val id = existing?.id ?: viewModel.newCompanyId(name)
                                    val profile = Company(
                                        id = id,
                                        name = name.trim(),
                                        phone = phone.trim(),
                                        address = address.lines().joinToString("\n") { it.trim() }.trim(),
                                        logoPath = existing?.logoPath.orEmpty(),
                                        headerLogo = headerLogo,
                                        watermark = watermark
                                    )
                                    viewModel.saveCompanyWithLogo(profile, pickedLogo) { saved, message ->
                                        saving = false
                                        if (saved == null) {
                                            error = message
                                        } else {
                                            if (makeDefault) viewModel.setDefaultCompany(saved.id)
                                            // A work order in progress under this profile picks up the changes;
                                            // a brand-new profile added from Review is applied to that order.
                                            val draft = viewModel.draft
                                            if (draft.companyId == saved.id || (isNew && draft.vendorId.isNotBlank())) {
                                                viewModel.updateDraftCompany(saved)
                                            }
                                            scope.launch { snackbar.showSnackbar("${saved.name} saved.") }
                                            onBack()
                                        }
                                    }
                                },
                                enabled = name.isNotBlank() && !saving,
                                loading = saving,
                                icon = Icons.Filled.Save,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (!isNew && existing != null && viewModel.companies.size > 1) {
                                Gap()
                                OrionButton(
                                    text = "Delete profile",
                                    onClick = { confirmDelete = true },
                                    style = OrionButtonStyle.Destructive,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                ),
                minColumnWidth = 360.dp,
                maxColumns = 2
            )
        }
    }

    if (confirmDelete && existing != null) {
        ConfirmDialog(
            title = "Delete ${existing.name}?",
            body = "The profile and its uploaded logo are removed. Work orders already in History keep the header they were printed with.",
            confirmLabel = "Delete",
            onConfirm = {
                confirmDelete = false
                viewModel.deleteCompany(existing.id)
                onBack()
            },
            onDismiss = { confirmDelete = false }
        )
    }
}
