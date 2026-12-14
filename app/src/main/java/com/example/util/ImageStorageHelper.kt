package com.example.util

import android.content.Context
import android.net.Uri
import com.example.R
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ImageStorageHelper {
  suspend fun copyImageToAppStorage(context: Context, uri: Uri, folder: String = "post_images"): String? =
    withContext(Dispatchers.IO) {
      try {
        val dir = File(context.filesDir, folder).apply { if (!exists()) mkdirs() }
        val file = File(dir, "img_${UUID.randomUUID()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
          file.outputStream().use { output -> input.copyTo(output) }
        } ?: return@withContext null
        file.absolutePath
      } catch (_: Exception) {
        null
      }
    }

  suspend fun copyProfileAvatar(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
      try {
        val file = File(context.filesDir, "profile_avatar_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
          file.outputStream().use { output -> input.copyTo(output) }
        } ?: return@withContext null
        file.absolutePath
      } catch (_: Exception) {
        null
      }
    }

  fun resolveImageModel(path: String?): Any? {
    if (path.isNullOrBlank()) return null
    return when {
      path == "drawable:img_house_sample" -> R.drawable.img_house_sample
      path == "drawable:img_apartment_sample" -> R.drawable.img_apartment_sample
      path == "drawable:img_shop_sample" -> R.drawable.img_shop_sample
      path == "drawable:img_hero_rental" -> R.drawable.img_hero_rental
      path.startsWith("content://") || path.startsWith("file://") -> Uri.parse(path)
      else -> File(path).takeIf { it.exists() }
    }
  }
}
