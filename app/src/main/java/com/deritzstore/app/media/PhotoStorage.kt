package com.deritzstore.app.media

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import android.widget.ImageView
import androidx.core.content.FileProvider
import java.io.File
import java.util.UUID

/** Local photo files persist between app launches; no broad storage permission is needed. */
object PhotoStorage {
    fun newCameraPhoto(context: Context): Uri {
        val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir, "deritz_photos")
        if (!dir.exists()) check(dir.mkdirs()) { "Cannot create photo directory" }
        val file = File(dir, "photo_${UUID.randomUUID()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun importGalleryPhoto(context: Context, source: Uri): Uri {
        val dir = File(context.filesDir, "deritz_photos")
        if (!dir.exists()) check(dir.mkdirs()) { "Cannot create photo directory" }
        val destination = File(dir, "image_${UUID.randomUUID()}.jpg")
        try {
            context.contentResolver.openInputStream(source).use { input ->
                checkNotNull(input) { "Cannot open selected photo" }
                destination.outputStream().use { output -> input.copyTo(output) }
            }
        } catch (e: Exception) {
            destination.delete()
            throw e
        }
        return Uri.fromFile(destination)
    }

    fun display(context: Context, imageView: ImageView, uriText: String?) {
        if (uriText.isNullOrBlank()) {
            imageView.setImageResource(android.R.drawable.ic_menu_gallery)
            return
        }
        try {
            val uri = Uri.parse(uriText)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var scale = 1
            while (bounds.outWidth / scale > 1200 || bounds.outHeight / scale > 1200) scale *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = scale }
            val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            if (bitmap != null) imageView.setImageBitmap(bitmap)
            else imageView.setImageResource(android.R.drawable.ic_menu_report_image)
        } catch (_: Exception) {
            imageView.setImageResource(android.R.drawable.ic_menu_report_image)
        }
    }
}
