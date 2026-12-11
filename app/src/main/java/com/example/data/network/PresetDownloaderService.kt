package com.example.data.network

import com.example.data.model.DownloadedPresetDraft
import com.example.data.model.PresetLinkType
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class PresetDownloaderService(
  private val presetsDir: File,
  private val client: OkHttpClient =
    OkHttpClient.Builder()
      .followRedirects(true)
      .followSslRedirects(true)
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(45, TimeUnit.SECONDS)
      .build(),
) {

  suspend fun processAndDownload(
    rawInputUrl: String,
    suggestedTitle: String = "",
    creatorHandle: String = "@kreator",
    sourceTikTokUrl: String = "",
    thumbnailUrl: String? = null,
    onStatus: (String) -> Unit = {},
    onProgress: (bytesRead: Long, totalBytes: Long) -> Unit = { _, _ -> },
  ): Result<DownloadedPresetDraft> =
    withContext(Dispatchers.IO) {
      runCatching {
        val cleanUrl =
          PresetLinkParser.extractAnyUrl(rawInputUrl)
            ?: throw IllegalArgumentException(
              "Masukkan tautan preset yang valid (XML, Google Drive, MediaFire, atau alight.link)."
            )

        val initialType = PresetLinkParser.classifyUrl(cleanUrl)

        if (initialType == PresetLinkType.ALIGHT_LINK) {
          onStatus("Memverifikasi tautan Alight Motion...")
          val resolved = resolveFinalUrl(cleanUrl)
          val title =
            suggestedTitle.ifBlank {
              "Preset Alight Link (${resolved.substringAfterLast('/').take(12).ifBlank { "AM" }})"
            }
          return@runCatching DownloadedPresetDraft(
            sourceUrl = cleanUrl,
            resolvedDownloadUrl = resolved,
            suggestedTitle = title,
            creatorHandle = creatorHandle,
            sourceTikTokUrl = sourceTikTokUrl,
            thumbnailUrl = thumbnailUrl,
            linkType = PresetLinkType.ALIGHT_LINK,
            localFilePath = null,
            fileName = null,
            fileSizeBytes = 0L,
            xmlMetadata = null,
          )
        }

        onStatus("Menyiapkan tautan unduhan...")
        var downloadUrl =
          when (initialType) {
            PresetLinkType.DRIVE_LINK -> PresetLinkParser.normalizeGoogleDriveDownloadUrl(cleanUrl)
            PresetLinkType.MEDIAFIRE_LINK -> resolveMediaFireUrl(cleanUrl)
            else -> PresetLinkParser.normalizeDropboxDownloadUrl(cleanUrl)
          }

        if (initialType == PresetLinkType.DRIVE_LINK) {
          val driveId =
            Regex("""id=([a-zA-Z0-9_-]{15,})""").find(downloadUrl)?.groupValues?.getOrNull(1)
          downloadUrl = resolveGoogleDriveConfirmIfHtml(downloadUrl, driveId)
        }

        onStatus("Mengunduh file preset...")
        val downloaded = downloadToLocalFile(downloadUrl, suggestedTitle, onProgress)

        val xmlMeta = PresetLinkParser.inspectXmlFile(downloaded.file)
        val finalTitle =
          suggestedTitle.ifBlank {
            xmlMeta?.projectTitle?.takeIf { it.isNotBlank() }
              ?: downloaded.fileName.removeSuffix(".xml")
          }

        DownloadedPresetDraft(
          sourceUrl = cleanUrl,
          resolvedDownloadUrl = downloadUrl,
          suggestedTitle = finalTitle,
          creatorHandle = creatorHandle,
          sourceTikTokUrl = sourceTikTokUrl,
          thumbnailUrl = thumbnailUrl,
          linkType = if (xmlMeta != null) PresetLinkType.XML_FILE else initialType,
          localFilePath = downloaded.file.absolutePath,
          fileName = downloaded.fileName,
          fileSizeBytes = downloaded.file.length(),
          xmlMetadata = xmlMeta,
        )
      }
    }

  private fun resolveFinalUrl(url: String): String {
    val request =
      Request.Builder()
        .url(url)
        .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
        .get()
        .build()
    return runCatching {
        client.newCall(request).execute().use { it.request.url.toString() }
      }
      .getOrDefault(url)
  }

  private fun resolveMediaFireUrl(url: String): String {
    val request =
      Request.Builder()
        .url(url)
        .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
        .get()
        .build()
    client.newCall(request).execute().use { response ->
      if (!response.isSuccessful) {
        throw IllegalStateException("Gagal membuka halaman MediaFire (HTTP ${response.code}).")
      }
      val contentType = response.header("Content-Type").orEmpty()
      if (!contentType.contains("text/html", ignoreCase = true)) {
        return response.request.url.toString()
      }
      val html = response.body?.string().orEmpty()
      return PresetLinkParser.extractMediaFireDirectUrl(html)
        ?: throw IllegalStateException(
          "Tombol unduhan langsung MediaFire tidak ditemukan. Pastikan link mengarah ke file."
        )
    }
  }

  private fun resolveGoogleDriveConfirmIfHtml(url: String, fileId: String?): String {
    val request =
      Request.Builder()
        .url(url)
        .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
        .get()
        .build()
    client.newCall(request).execute().use { response ->
      val contentType = response.header("Content-Type").orEmpty()
      if (!contentType.contains("text/html", ignoreCase = true)) {
        return response.request.url.toString()
      }
      val html = response.body?.string().orEmpty()
      return PresetLinkParser.extractGoogleDriveConfirmUrl(html, fileId) ?: url
    }
  }

  private fun downloadToLocalFile(
    url: String,
    suggestedTitle: String,
    onProgress: (Long, Long) -> Unit,
  ): DownloadedFileResult {
    val request =
      Request.Builder()
        .url(url)
        .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
        .get()
        .build()

    client.newCall(request).execute().use { response ->
      if (!response.isSuccessful) {
        throw IllegalStateException("Gagal mengunduh file (HTTP ${response.code}).")
      }
      val body = response.body ?: throw IllegalStateException("Respons server kosong.")
      val contentType = response.header("Content-Type").orEmpty()
      val disposition = response.header("Content-Disposition").orEmpty()

      if (contentType.contains("text/html", ignoreCase = true) &&
        !disposition.contains("attachment", ignoreCase = true)
      ) {
        val html = body.string()
        val embeddedXml =
          PresetLinkParser.extractPresetLinks(html, "Halaman Web")
            .firstOrNull {
              it.type == PresetLinkType.XML_FILE ||
                it.type == PresetLinkType.DRIVE_LINK ||
                it.type == PresetLinkType.MEDIAFIRE_LINK
            }
        if (embeddedXml != null && embeddedXml.url != url) {
          val nextUrl =
            when (embeddedXml.type) {
              PresetLinkType.DRIVE_LINK ->
                PresetLinkParser.normalizeGoogleDriveDownloadUrl(embeddedXml.url)
              PresetLinkType.MEDIAFIRE_LINK -> resolveMediaFireUrl(embeddedXml.url)
              else -> embeddedXml.url
            }
          return downloadToLocalFile(nextUrl, suggestedTitle, onProgress)
        }
        throw IllegalStateException(
          "Tautan mengembalikan halaman HTML bukan file XML/preset. Coba salin link file langsung."
        )
      }

      if (!presetsDir.exists()) presetsDir.mkdirs()

      val rawName =
        extractFileNameFromDisposition(disposition)
          ?: url.substringBefore("?").substringAfterLast("/").takeIf {
            it.isNotBlank() && it.contains(".")
          }
          ?: suggestedTitle.ifBlank { "preset_${System.currentTimeMillis()}" }

      val sanitized =
        rawName
          .replace(Regex("[^a-zA-Z0-9._-]"), "_")
          .take(48)
          .let { name ->
            if (name.contains(".")) name else "$name.xml"
          }

      val finalFileName = "${System.currentTimeMillis() % 100000}_$sanitized"
      val outFile = File(presetsDir, finalFileName)
      val totalBytes = body.contentLength()
      var bytesRead = 0L

      body.byteStream().use { input ->
        FileOutputStream(outFile).use { output ->
          val buffer = ByteArray(8 * 1024)
          var read: Int
          while (input.read(buffer).also { read = it } != -1) {
            output.write(buffer, 0, read)
            bytesRead += read
            onProgress(bytesRead, totalBytes)
          }
          output.flush()
        }
      }

      return DownloadedFileResult(file = outFile, fileName = finalFileName)
    }
  }

  private fun extractFileNameFromDisposition(disposition: String): String? {
    val utf8Regex = Regex("""filename\*\s*=\s*UTF-8''([^;]+)""", RegexOption.IGNORE_CASE)
    utf8Regex.find(disposition)?.groupValues?.getOrNull(1)?.let { return it }
    val stdRegex = Regex("""filename\s*=\s*["']?([^"';]+)["']?""", RegexOption.IGNORE_CASE)
    return stdRegex.find(disposition)?.groupValues?.getOrNull(1)
  }

  private data class DownloadedFileResult(
    val file: File,
    val fileName: String,
  )
}
