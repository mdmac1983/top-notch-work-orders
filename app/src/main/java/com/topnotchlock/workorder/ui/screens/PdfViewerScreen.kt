package com.topnotchlock.workorder.ui.screens

import android.Manifest
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.topnotchlock.workorder.ui.MainViewModel
import com.topnotchlock.workorder.ui.components.ClipboardScreen
import com.topnotchlock.workorder.ui.components.EmptyState
import com.topnotchlock.workorder.ui.components.LocalSnackbar
import com.topnotchlock.workorder.ui.components.LocalWidthClass
import com.topnotchlock.workorder.ui.components.OrionButton
import com.topnotchlock.workorder.ui.components.OrionButtonStyle
import com.topnotchlock.workorder.ui.components.PaperSheet
import com.topnotchlock.workorder.ui.components.WidthClass
import com.topnotchlock.workorder.ui.theme.Orion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun PdfViewerScreen(viewModel: MainViewModel, filePath: String, onBack: () -> Unit) {
    ClipboardScreen(title = "Work Order PDF", onBack = onBack) {
        val gutter = if (LocalWidthClass.current == WidthClass.Compact) 12.dp else 20.dp
        PdfPane(viewModel, filePath, Modifier.fillMaxSize().padding(start = gutter, end = gutter, bottom = 12.dp))
    }
}

/**
 * The PDF page on the clipboard with Share / Save / Open under it. Used full-screen and
 * as the detail pane next to History on wide screens. The page scales to whatever space
 * the pane has; pinch to zoom, double-tap to reset.
 */
@Composable
fun PdfPane(viewModel: MainViewModel, filePath: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val colors = Orion.colors
    val snackbar = LocalSnackbar.current
    val scope = rememberCoroutineScope()
    val file = remember(filePath) { File(filePath) }
    var bitmap by remember(filePath) { mutableStateOf<Bitmap?>(null) }
    var loadError by remember(filePath) { mutableStateOf<String?>(null) }
    var scale by remember(filePath) { mutableFloatStateOf(1f) }
    var offset by remember(filePath) { mutableStateOf(Offset.Zero) }

    LaunchedEffect(filePath) {
        if (!file.exists()) {
            loadError = "This work order's PDF isn't on this device anymore (it may have been cleared, " +
                "e.g. by reinstalling the app). Create the work order again to get a new PDF."
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) {
            runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        if (renderer.pageCount == 0) error("The PDF has no pages")
                        renderer.openPage(0).use { page ->
                            val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bmp
                        }
                    }
                }
            }
        }.onSuccess { bitmap = it }
            .onFailure { e -> loadError = "Couldn't open this PDF (${e.javaClass.simpleName}): ${e.message ?: "unknown error"}" }
    }

    fun save() {
        viewModel.saveToDownloads(file, file.nameWithoutExtension) { _, message ->
            scope.launch { snackbar.showSnackbar(message) }
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            save()
        } else {
            scope.launch { snackbar.showSnackbar("Storage permission is needed to save to Downloads on this version of Android.") }
        }
    }
    fun missing(): Boolean {
        if (file.exists()) return false
        scope.launch { snackbar.showSnackbar("This PDF no longer exists on this device.") }
        return true
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds(),
            contentAlignment = Alignment.Center
        ) {
            val page = bitmap
            when {
                loadError != null -> PaperSheet { EmptyState("PDF unavailable", loadError.orEmpty()) }
                page == null -> CircularProgressIndicator(color = colors.onBoard)
                else -> Image(
                    bitmap = page.asImageBitmap(),
                    contentDescription = "Work order PDF preview. Pinch to zoom, double-tap to reset.",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .aspectRatio(page.width.toFloat() / page.height.toFloat(), matchHeightConstraintsFirst = true)
                        .graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y)
                        .shadow(6.dp, RoundedCornerShape(2.dp))
                        .background(androidx.compose.ui.graphics.Color.White)
                        .border(1.dp, colors.paperEdge, RoundedCornerShape(2.dp))
                        .pointerInput(filePath) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 5f)
                                offset = if (scale == 1f) Offset.Zero else offset + pan
                            }
                        }
                        .pointerInput(filePath) {
                            detectTapGestures(onDoubleTap = {
                                scale = if (scale > 1f) 1f else 2.5f
                                offset = Offset.Zero
                            })
                        }
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OrionButton(
                "Share",
                { if (!missing()) sharePdf(context, viewModel.shareUriFor(file)) },
                Modifier.weight(1f),
                icon = Icons.Filled.Share
            )
            OrionButton(
                "Save",
                {
                    if (!missing()) {
                        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                            permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        } else {
                            save()
                        }
                    }
                },
                Modifier.weight(1f),
                OrionButtonStyle.Primary,
                icon = Icons.Filled.Download
            )
            OrionButton(
                "Open",
                { if (!missing()) openPdf(context, viewModel.shareUriFor(file)) },
                Modifier.weight(1f),
                icon = Icons.AutoMirrored.Filled.OpenInNew
            )
        }
    }
}
