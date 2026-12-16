package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ProfilePhotoStore {
  private fun photoFile(context: Context, role: UserRole, username: String): File {
    val dir = File(context.filesDir, "profile_photos").apply { mkdirs() }
    val safeName = username.trim().lowercase().replace(Regex("[^a-z0-9]"), "_").ifEmpty { "user" }
    return File(dir, "${role.name.lowercase()}_$safeName.jpg")
  }

  fun savePhotoFromUri(context: Context, role: UserRole, username: String, uri: Uri): ImageBitmap? {
    return runCatching {
      val input = context.contentResolver.openInputStream(uri) ?: return null
      val decoded = input.use { BitmapFactory.decodeStream(it) } ?: return null
      val scaled = scaleDown(decoded, maxDim = 512)
      val outFile = photoFile(context, role, username)
      FileOutputStream(outFile).use { stream ->
        scaled.compress(Bitmap.CompressFormat.JPEG, 88, stream)
      }
      scaled.asImageBitmap()
    }.getOrNull()
  }

  fun loadPhoto(context: Context, role: UserRole, username: String): ImageBitmap? {
    return runCatching {
      val file = photoFile(context, role, username)
      if (!file.exists()) return null
      BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
    }.getOrNull()
  }

  fun clearPhoto(context: Context, role: UserRole, username: String) {
    runCatching { photoFile(context, role, username).delete() }
  }

  fun saveSharedPhotoFromUri(context: Context, uri: Uri): String? {
    return runCatching {
      val input = context.contentResolver.openInputStream(uri) ?: return null
      val decoded = input.use { BitmapFactory.decodeStream(it) } ?: return null
      val scaled = scaleDown(decoded, maxDim = 1080)
      val dir = File(context.filesDir, "shared_photos").apply { mkdirs() }
      val outFile = File(dir, "shared_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
      FileOutputStream(outFile).use { stream ->
        scaled.compress(Bitmap.CompressFormat.JPEG, 88, stream)
      }
      outFile.absolutePath
    }.getOrNull()
  }

  fun loadImageBitmapFromPath(path: String): ImageBitmap? {
    return runCatching {
      val file = File(path)
      if (!file.exists()) return null
      BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
    }.getOrNull()
  }

  fun deleteFilePath(path: String) {
    runCatching { File(path).delete() }
  }

  private fun scaleDown(src: Bitmap, maxDim: Int): Bitmap {
    val w = src.width
    val h = src.height
    if (w <= maxDim && h <= maxDim) return src
    val ratio = maxDim.toFloat() / maxOf(w, h)
    val newW = (w * ratio).toInt().coerceAtLeast(1)
    val newH = (h * ratio).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(src, newW, newH, true)
  }
}
