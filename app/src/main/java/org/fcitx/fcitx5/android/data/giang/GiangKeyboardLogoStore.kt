package org.fcitx.fcitx5.android.data.giang

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

object GiangKeyboardLogoStore {
    private const val FILE_NAME = "giang_keyboard_logo.png"
    private const val MAX_DIMENSION = 512
    private const val MAX_BYTES = 2 * 1024 * 1024

    fun file(context: Context): File = File(context.filesDir, FILE_NAME)

    fun hasCustom(context: Context): Boolean = file(context).exists() && file(context).length() > 0

    fun clear(context: Context) {
        runCatching { file(context).delete() }
    }

    fun decoded(context: Context): Bitmap? {
        val f = file(context)
        if (!f.exists()) return null
        return runCatching { BitmapFactory.decodeFile(f.absolutePath, BitmapFactory.Options().apply { inSampleSize = 1 }) }.getOrNull()
    }

    sealed class SaveResult {
        data object Success : SaveResult()
        data object TooLarge : SaveResult()
        data object Failed : SaveResult()
    }

    fun saveFromUri(context: Context, uri: Uri): SaveResult {
        val estimated = try {
            context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getLong(0) else -1L
            } ?: -1L
        } catch (_: Exception) { -1L }
        if (estimated > MAX_BYTES) return SaveResult.TooLarge
        val bitmap = try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input)
            }
        } catch (_: Exception) { null } ?: return SaveResult.Failed
        if (bitmap.width > 4096 || bitmap.height > 4096) {
            bitmap.recycle()
            return SaveResult.TooLarge
        }
        val scaled = scaleToMax(bitmap, MAX_DIMENSION)
        if (scaled !== bitmap) bitmap.recycle()
        return try {
            val target = file(context)
            FileOutputStream(target).use { out -> scaled.compress(Bitmap.CompressFormat.PNG, 100, out) }
            scaled.recycle()
            if (target.length() > MAX_BYTES) { target.delete(); SaveResult.TooLarge } else SaveResult.Success
        } catch (_: Exception) {
            SaveResult.Failed
        }
    }

    private fun scaleToMax(source: Bitmap, maxDimension: Int): Bitmap {
        val largest = maxOf(source.width, source.height)
        if (largest <= maxDimension) return source
        val scale = maxDimension.toFloat() / largest.toFloat()
        val matrix = Matrix().apply { postScale(scale, scale) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }
}
