package com.fitrank.app.share

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File

object Sharing {
    const val SHARE_TEXT = "Subiendo de nivel en FitRank ⚔️"

    private fun authority(ctx: Context) = "${ctx.packageName}.fileprovider"

    /** Guarda la imagen en la caché privada y devuelve una Uri que otras apps pueden leer. */
    fun cacheImage(ctx: Context, bmp: Bitmap, name: String): Uri {
        val dir = File(ctx.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, name)
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return FileProvider.getUriForFile(ctx, authority(ctx), file)
    }

    fun cacheText(ctx: Context, text: String, name: String): Uri {
        val dir = File(ctx.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, name)
        file.writeText(text)
        return FileProvider.getUriForFile(ctx, authority(ctx), file)
    }

    fun fileShareIntent(uri: Uri, mime: String, subject: String): Intent {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(send, "Guardar copia en…")
    }

    fun shareIntent(uri: Uri): Intent {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, SHARE_TEXT)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(send, "Compartir con…")
    }

    /** Android 10+: guarda en Imágenes/FitRank sin pedir permisos. */
    fun canSaveToGallery() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    fun saveToGallery(ctx: Context, bmp: Bitmap, name: String): Boolean {
        if (!canSaveToGallery()) return false
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name.removeSuffix(".png") + "_" + System.currentTimeMillis() + ".png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/FitRank")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = ctx.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        return try {
            resolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) } ?: return false
            values.clear(); values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } catch (_: Exception) {
            resolver.delete(uri, null, null); false
        }
    }
}
