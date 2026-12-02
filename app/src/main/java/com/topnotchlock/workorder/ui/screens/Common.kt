package com.topnotchlock.workorder.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.topnotchlock.workorder.data.Company
import com.topnotchlock.workorder.data.LogoStore
import com.topnotchlock.workorder.ui.components.FormField
import com.topnotchlock.workorder.ui.components.Note
import com.topnotchlock.workorder.ui.theme.Orion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Decodes a company's logo off the main thread; null while loading or when there is none. */
@Composable
fun rememberCompanyLogo(company: Company?): ImageBitmap? {
    val context = LocalContext.current
    val logo by produceState<ImageBitmap?>(initialValue = null, company?.id, company?.logoPath) {
        value = withContext(Dispatchers.IO) {
            runCatching { LogoStore.load(context, company)?.asImageBitmap() }.getOrNull()
        }
    }
    return logo
}

/**
 * The work order header exactly as it prints: logo (when on), then name and phone on one
 * line, then the address lines, all centered.
 */
@Composable
fun Letterhead(
    name: String,
    phone: String,
    address: String,
    logo: ImageBitmap?,
    modifier: Modifier = Modifier
) {
    val colors = Orion.colors
    val title = listOf(name.trim(), phone.trim()).filter { it.isNotEmpty() }.joinToString(" ")
    val lines = address.lines().map { it.trim() }.filter { it.isNotEmpty() }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (logo != null) {
            Image(
                bitmap = logo,
                contentDescription = "Company logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier.heightIn(max = 84.dp).widthIn(max = 180.dp)
            )
            Spacer(Modifier.height(6.dp))
        }
        Text(
            title.ifEmpty { "(no company selected)" },
            style = Orion.type.sheetTitle,
            color = if (title.isEmpty()) colors.inkTertiary else colors.ink,
            textAlign = TextAlign.Center
        )
        lines.forEach { line ->
            Text(line, style = Orion.type.caption, color = colors.ink, textAlign = TextAlign.Center)
        }
    }
}

/** One-line summary of a profile for lists and menus: phone, then the last address line (city). */
fun Company.summary(): String =
    listOfNotNull(phone.takeIf { it.isNotBlank() }, addressLines.lastOrNull())
        .joinToString("  •  ")
        .ifEmpty { "No phone or address set" }

@Composable
fun AddVendorDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New vendor", style = Orion.type.sheetTitle) },
        text = {
            Column {
                Note("The vendor starts with generic rules (one \"after label\" rule per field). Fine-tune them any time under Vendors.")
                FormField(label = "Vendor name", value = name, onValueChange = { name = it })
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(name.trim()) }, enabled = name.isNotBlank()) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = Orion.type.sheetTitle) },
        text = { Text(body, style = Orion.type.body) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(confirmLabel, color = Orion.colors.stampRed) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

fun openPdf(context: Context, uri: Uri) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/pdf")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(
            context,
            "No PDF viewer app found on this device. Try Share instead, or install a PDF viewer (e.g. Google Drive) from the Play Store.",
            Toast.LENGTH_LONG
        ).show()
    }
}

fun sharePdf(context: Context, uri: Uri) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share Work Order PDF"))
}
