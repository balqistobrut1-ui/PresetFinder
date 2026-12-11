package com.example.data.repository

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.data.local.PresetDao
import com.example.data.local.PresetEntity
import com.example.data.model.DownloadedPresetDraft
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class PresetRepository(
  private val presetDao: PresetDao,
  private val appContext: Context,
) {
  val allPresets: Flow<List<PresetEntity>> = presetDao.observeAllPresets()

  fun getPresetsDirectory(): File {
    val dir = File(appContext.filesDir, "presets")
    if (!dir.exists()) {
      dir.mkdirs()
    }
    return dir
  }

  suspend fun saveDownloadedDraft(draft: DownloadedPresetDraft, customTitle: String): Long =
    withContext(Dispatchers.IO) {
      val cleanTitle = customTitle.trim().ifBlank { draft.suggestedTitle }
      val summary =
        draft.xmlMetadata?.toReadableSummary()
          ?: if (draft.linkType.name == "ALIGHT_LINK") {
            "Tautan impor Alight Motion"
          } else {
            draft.linkType.displayLabel
          }
      val snippet = draft.xmlMetadata?.rawSnippet.orEmpty()
      val entity =
        PresetEntity(
          title = cleanTitle,
          creatorHandle = draft.creatorHandle,
          sourceTikTokUrl = draft.sourceTikTokUrl,
          presetUrl = draft.sourceUrl,
          linkType = draft.linkType.name,
          localFilePath = draft.localFilePath,
          fileName = draft.fileName,
          fileSizeBytes = draft.fileSizeBytes,
          xmlSummary = summary,
          xmlSnippet = snippet,
          thumbnailUrl = draft.thumbnailUrl,
        )
      presetDao.insertPreset(entity)
    }

  suspend fun toggleFavorite(id: Long, currentlyFavorite: Boolean) {
    presetDao.updateFavorite(id, !currentlyFavorite)
  }

  suspend fun deletePreset(preset: PresetEntity) =
    withContext(Dispatchers.IO) {
      preset.localFilePath?.let { path ->
        runCatching {
          val file = File(path)
          if (file.exists()) file.delete()
        }
      }
      presetDao.deleteById(preset.id)
    }

  suspend fun exportFileToDownloads(localFilePath: String, preferredFileName: String): Result<String> =
    withContext(Dispatchers.IO) {
      runCatching {
        val sourceFile = File(localFilePath)
        require(sourceFile.exists() && sourceFile.length() > 0L) {
          "File preset lokal tidak ditemukan."
        }
        val safeName =
          preferredFileName
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .let { if (it.endsWith(".xml", ignoreCase = true)) it else "$it.xml" }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          val resolver = appContext.contentResolver
          val contentValues =
            ContentValues().apply {
              put(MediaStore.Downloads.DISPLAY_NAME, safeName)
              put(MediaStore.Downloads.MIME_TYPE, "text/xml")
              put(
                MediaStore.Downloads.RELATIVE_PATH,
                "${Environment.DIRECTORY_DOWNLOADS}/PresetDrop",
              )
              put(MediaStore.Downloads.IS_PENDING, 1)
            }
          val uri =
            resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
              ?: error("Gagal membuat file di folder Downloads.")
          resolver.openOutputStream(uri)?.use { out ->
            sourceFile.inputStream().use { input -> input.copyTo(out) }
          } ?: error("Gagal menulis isi file ke Downloads.")

          contentValues.clear()
          contentValues.put(MediaStore.Downloads.IS_PENDING, 0)
          resolver.update(uri, contentValues, null, null)
          "Download/PresetDrop/$safeName"
        } else {
          // On API 24-28 without legacy storage permission, keep copy in app-specific external downloads
          val externalDir =
            appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: getPresetsDirectory()
          if (!externalDir.exists()) externalDir.mkdirs()
          val destFile = File(externalDir, safeName)
          sourceFile.copyTo(destFile, overwrite = true)
          destFile.absolutePath
        }
      }
    }
}
