package com.companionai.app.data.local

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Copies user-selected SAF content:// files (VRM/Rive models and MP3/WAV audio cache clips)
 * into app-private storage so they remain readable across app restarts without losing URI grants.
 */
object LocalFileImporter {

    suspend fun importModelFile(context: Context, uri: Uri): Result<String> =
        copyToSubdir(context, uri, subdir = "models", fallbackExt = "vrm")

    suspend fun importAudioFile(context: Context, uri: Uri): Result<String> =
        copyToSubdir(context, uri, subdir = "audio_cache", fallbackExt = "wav")

    private suspend fun copyToSubdir(
        context: Context,
        uri: Uri,
        subdir: String,
        fallbackExt: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val targetDir = File(context.filesDir, subdir).apply { mkdirs() }
            val originalName = queryDisplayName(context, uri)
                ?.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                ?.take(48)
                .orEmpty()
                .ifBlank { "imported_${System.currentTimeMillis()}.$fallbackExt" }

            val uniqueName = "${System.currentTimeMillis()}_$originalName"
            val destFile = File(targetDir, uniqueName)

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: error("Tidak dapat membuka file sumber.")

            destFile.absolutePath
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        if (uri.scheme != "content") return uri.lastPathSegment
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()
    }
}
