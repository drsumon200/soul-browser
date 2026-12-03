package com.soulbrowser.app

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object WebArchiveSaver {
    suspend fun saveOfflineSnapshot(context: Context, url: String, title: String): File? = withContext(Dispatchers.IO) {
        runCatching {
            val html = SafeHttpFetcher.fetchHtml(url, maxBytes = 5_000_000, timeoutMs = 8000)
                ?: return@withContext null
            val dir = File(context.filesDir, "offline_pages").apply { mkdirs() }
            val safeName = title.replace(Regex("[^A-Za-z0-9._-]"), "_").take(40).ifBlank { "page" }
            val outFile = File(dir, "${safeName}_${System.currentTimeMillis()}.html")
            outFile.writeText(html, Charsets.UTF_8)
            outFile
        }.getOrNull()
    }

    fun listSavedSnapshots(context: Context): List<File> =
        runCatching {
            File(context.filesDir, "offline_pages").listFiles()?.sortedByDescending { it.lastModified() }
        }.getOrNull() ?: emptyList()

    fun deleteSnapshot(file: File): Boolean = runCatching { file.delete() }.getOrDefault(false)
}
