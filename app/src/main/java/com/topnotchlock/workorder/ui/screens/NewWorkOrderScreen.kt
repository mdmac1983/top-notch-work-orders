package com.topnotchlock.workorder.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.topnotchlock.workorder.ui.MainViewModel
import com.topnotchlock.workorder.ui.components.AdaptiveSheets
import com.topnotchlock.workorder.ui.components.ClipboardScreen
import com.topnotchlock.workorder.ui.components.ErrorNote
import com.topnotchlock.workorder.ui.components.FormField
import com.topnotchlock.workorder.ui.components.FormPicker
import com.topnotchlock.workorder.ui.components.Gap
import com.topnotchlock.workorder.ui.components.LocalSnackbar
import com.topnotchlock.workorder.ui.components.Note
import com.topnotchlock.workorder.ui.components.OdometerText
import com.topnotchlock.workorder.ui.components.OrionButton
import com.topnotchlock.workorder.ui.components.OrionButtonStyle
import com.topnotchlock.workorder.ui.components.PaperSheet
import com.topnotchlock.workorder.ui.components.ScrollBody
import com.topnotchlock.workorder.ui.components.SectionLabel
import com.topnotchlock.workorder.ui.components.StampBadge
import com.topnotchlock.workorder.ui.components.TearLine
import com.topnotchlock.workorder.ui.theme.Orion
import kotlinx.coroutines.launch
import java.io.File

private fun newCameraOutputUri(context: Context): Uri {
    val dir = File(context.cacheDir, "camera").apply { mkdirs() }
    val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

@Composable
fun NewWorkOrderScreen(
    viewModel: MainViewModel,
    onExtracted: () -> Unit,
    onEditVendor: (String) -> Unit
) {
    val context = LocalContext.current
    val snackbar = LocalSnackbar.current
    val scope = rememberCoroutineScope()
    val colors = Orion.colors
    val vendors = viewModel.vendors

    var selectedVendorId by rememberSaveable { mutableStateOf(vendors.firstOrNull()?.id.orEmpty()) }
    val selectedVendor = vendors.firstOrNull { it.id == selectedVendorId } ?: vendors.firstOrNull()
    var pastedText by rememberSaveable { mutableStateOf("") }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    var showAddVendor by remember { mutableStateOf(false) }

    val pickImageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val vendor = selectedVendor ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            viewModel.startNewDraft(vendor)
            viewModel.extractFromImageUri(vendor, uri)
        }
    }
    val pickPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val vendor = selectedVendor ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            viewModel.startNewDraft(vendor)
            viewModel.extractFromPdfUri(vendor, uri)
        }
    }
    val takePhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val vendor = selectedVendor
        val uri = cameraUri
        if (success && vendor != null && uri != null) {
            viewModel.startNewDraft(vendor)
            viewModel.extractFromImageUri(vendor, uri)
        }
    }

    // Content shared in from Gmail / Outlook / a screenshot app.
    LaunchedEffect(selectedVendor?.id, viewModel.hasPendingShare()) {
        val vendor = selectedVendor ?: return@LaunchedEffect
        if (!viewModel.hasPendingShare()) return@LaunchedEffect
        val text = viewModel.pendingShareText
        val image = viewModel.pendingShareImageUri
        val pdf = viewModel.pendingSharePdfUri
        viewModel.clearPendingShare()
        viewModel.startNewDraft(vendor)
        when {
            text != null -> viewModel.extractFromPastedText(vendor, text)
            image != null -> viewModel.extractFromImageUri(vendor, image)
            pdf != null -> viewModel.extractFromPdfUri(vendor, pdf)
        }
    }

    // Move on to Review as soon as a read starts; Review shows the fields shimmering in.
    var handledToken by rememberSaveable { mutableIntStateOf(viewModel.extractionToken) }
    LaunchedEffect(viewModel.extractionToken) {
        if (viewModel.extractionToken != handledToken) {
            handledToken = viewModel.extractionToken
            pastedText = ""
            onExtracted()
        }
    }

    val defaultCompany = viewModel.companyById(viewModel.defaultCompanyId)

    ClipboardScreen(title = "New Work Order") {
        ScrollBody {
            AdaptiveSheets(
                sheets = listOf(
                    {
                        PaperSheet(stacked = true) {
                            SectionLabel("1. Choose the vendor")
                            Gap()
                            FormPicker(
                                label = "Vendor",
                                value = selectedVendor?.name.orEmpty(),
                                placeholder = "No vendors yet - add one"
                            ) { close ->
                                vendors.forEach { vendor ->
                                    DropdownMenuItem(
                                        text = { Text(vendor.name, style = Orion.type.body, color = colors.ink) },
                                        onClick = {
                                            selectedVendorId = vendor.id
                                            close()
                                        }
                                    )
                                }
                                HorizontalDivider(color = colors.rule)
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, tint = colors.accent) },
                                    text = { Text("Add vendor", style = Orion.type.bodyStrong, color = colors.accent) },
                                    onClick = {
                                        close()
                                        showAddVendor = true
                                    }
                                )
                            }
                            Gap(10.dp)
                            TearLine()
                            Gap(10.dp)
                            Text("NEXT WORK ORDER #", style = Orion.type.label, color = colors.inkSecondary)
                            OdometerText(viewModel.nextWoNumberPreview)
                            Gap()
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("PRINTS UNDER", style = Orion.type.label, color = colors.inkSecondary)
                                    Text(
                                        defaultCompany?.name ?: "No company profile",
                                        style = Orion.type.bodyStrong,
                                        color = colors.ink
                                    )
                                    Note(defaultCompany?.summary() ?: "Add one in Settings > Company profiles")
                                }
                                if (defaultCompany != null) StampBadge("Default", color = colors.accent, modifier = Modifier.padding(start = 8.dp))
                            }
                            Gap(4.dp)
                            Note("You can switch the company profile on the next screen.")
                        }
                    },
                    {
                        PaperSheet {
                            SectionLabel("2. Bring in their request")
                            Gap()
                            FormField(
                                label = "Paste the email text here",
                                value = pastedText,
                                onValueChange = { pastedText = it },
                                singleLine = false,
                                minLines = 5,
                                placeholder = "Paste the dispatch email..."
                            )
                            Gap()
                            OrionButton(
                                text = "Extract from pasted text",
                                onClick = {
                                    val vendor = selectedVendor ?: return@OrionButton
                                    viewModel.startNewDraft(vendor)
                                    viewModel.extractFromPastedText(vendor, pastedText)
                                },
                                enabled = selectedVendor != null && pastedText.isNotBlank(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Gap(14.dp)
                            TearLine()
                            Gap(14.dp)
                            Note("Or read it straight from a file or the camera:")
                            Gap()
                            val enabled = selectedVendor != null && !viewModel.isBusy
                            val importButtons: List<@Composable (Modifier) -> Unit> = listOf(
                                { m ->
                                    OrionButton("Import screenshot", { pickImageLauncher.launch("image/*") }, m, OrionButtonStyle.Secondary, enabled, icon = Icons.Filled.Image)
                                },
                                { m ->
                                    OrionButton("Import PDF", { pickPdfLauncher.launch(arrayOf("application/pdf")) }, m, OrionButtonStyle.Secondary, enabled, icon = Icons.Filled.PictureAsPdf)
                                },
                                { m ->
                                    OrionButton(
                                        "Take a photo",
                                        {
                                            val uri = newCameraOutputUri(context)
                                            cameraUri = uri
                                            takePhotoLauncher.launch(uri)
                                        },
                                        m, OrionButtonStyle.Secondary, enabled, icon = Icons.Filled.PhotoCamera
                                    )
                                }
                            )
                            // Side by side only when the sheet is wide enough for three readable
                            // buttons; otherwise full-width and stacked.
                            BoxWithConstraints(Modifier.fillMaxWidth()) {
                                if (maxWidth < 520.dp) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        importButtons.forEach { it(Modifier.fillMaxWidth()) }
                                    }
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        importButtons.forEach { it(Modifier.weight(1f)) }
                                    }
                                }
                            }
                            viewModel.lastError?.let { error ->
                                Gap(12.dp)
                                ErrorNote(error)
                            }
                        }
                    }
                ),
                minColumnWidth = 360.dp,
                maxColumns = 2
            )
        }
    }

    if (showAddVendor) {
        AddVendorDialog(
            onDismiss = { showAddVendor = false },
            onCreate = { name ->
                val created = viewModel.addVendor(name)
                selectedVendorId = created.id
                showAddVendor = false
                scope.launch {
                    val result = snackbar.showSnackbar("${created.name} added with generic rules.", actionLabel = "Edit rules")
                    if (result == SnackbarResult.ActionPerformed) onEditVendor(created.id)
                }
            }
        )
    }
}
