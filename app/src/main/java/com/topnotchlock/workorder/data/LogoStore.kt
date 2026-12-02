package com.topnotchlock.workorder.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.topnotchlock.workorder.R
import java.io.File
import java.io.FileOutputStream

/**
 * Per-company logo files, kept as PNGs under filesDir/logos (same location as v1.6-1.7,
 * so previously uploaded logos keep working).
 */
object LogoStore {

    private const val MAX_EDGE = 1200

    private fun dir(context: Context): File = File(context.filesDir, "logos").apply { mkdirs() }

    /** True when [company] has something to print: an uploaded logo or the bundled TNL one. */
    fun hasLogo(company: Company): Boolean =
        (company.logoPath.isNotBlank() && File(company.logoPath).exists()) || company.isTopNotch

    fun hasCustomLogo(company: Company): Boolean =
        company.logoPath.isNotBlank() && File(company.logoPath).exists()

    /** Decodes the company's logo (uploaded first, bundled TNL logo as the fallback). */
    fun load(context: Context, company: Company?): Bitmap? {
        if (company == null) return null
        if (company.logoPath.isNotBlank()) {
            val file = File(company.logoPath)
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath)?.let { return it }
        }
        if (!company.isTopNotch) return null
        return runCatching { BitmapFactory.decodeResource(context.resources, R.drawable.logo_full) }.getOrNull()
    }

    /**
     * Copies the picked image into app storage as a PNG: downsampled, EXIF-rotated and
     * capped at [MAX_EDGE] px on the long edge so PDFs stay small.
     */
    fun import(context: Context, uri: Uri, companyId: String): File {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        (resolver.openInputStream(uri) ?: error("Couldn't open that image")).use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "That file isn't a supported image" }

        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_EDGE) sample *= 2

        var bitmap = (resolver.openInputStream(uri) ?: error("Couldn't read that image")).use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: error("Couldn't read that image")

        val degrees = runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_180, ExifInterface.ORIENTATION_FLIP_VERTICAL -> 180
                    ExifInterface.ORIENTATION_ROTATE_270, ExifInterface.ORIENTATION_TRANSPOSE -> 270
                    ExifInterface.ORIENTATION_ROTATE_90, ExifInterface.ORIENTATION_TRANSVERSE -> 90
                    else -> 0
                }
            } ?: 0
        }.getOrDefault(0)
        if (degrees != 0) {
            val rotated = Bitmap.createBitmap(
                bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(degrees.toFloat()) }, true
            )
            if (rotated !== bitmap) bitmap.recycle()
            bitmap = rotated
        }

        val longEdge = maxOf(bitmap.width, bitmap.height)
        if (longEdge > MAX_EDGE) {
            val factor = MAX_EDGE.toFloat() / longEdge
            val scaled = Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * factor).toInt().coerceAtLeast(1),
                (bitmap.height * factor).toInt().coerceAtLeast(1),
                true
            )
            if (scaled !== bitmap) bitmap.recycle()
            bitmap = scaled
        }

        val safeId = companyId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(dir(context), "${safeId}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        return file
    }

    /** Deletes an uploaded logo file. Only ever touches files inside the logos folder. */
    fun delete(context: Context, path: String) {
        if (path.isBlank()) return
        val file = File(path)
        if (file.parentFile?.canonicalPath == dir(context).canonicalPath) file.delete()
    }
}
