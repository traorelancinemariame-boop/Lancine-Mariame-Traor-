package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Copies user-selected images from Android's zero-permission Photo Picker into
 * internal app storage so they remain readable across app restarts without
 * requesting broad storage permissions.
 */
object PhotoStorageHelper {
    suspend fun savePickedImage(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val photosDir = File(context.applicationContext.filesDir, "photos")
                if (!photosDir.exists()) photosDir.mkdirs()
                val destination = File(photosDir, "img_${UUID.randomUUID()}.jpg")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    destination.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext null
                destination.absolutePath
            } catch (_: Exception) {
                null
            }
        }
}
