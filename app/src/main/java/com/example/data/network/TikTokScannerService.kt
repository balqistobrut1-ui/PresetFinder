package com.example.data.network

import com.example.data.model.TikTokScanResult
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

class TikTokScannerService(
  private val client: OkHttpClient =
    OkHttpClient.Builder()
      .followRedirects(true)
      .followSslRedirects(true)
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .build()
) {

  suspend fun scanTikTokLink(
    rawInput: String,
    pastedCommentText: String = "",
    onStepChanged: (String) -> Unit = {},
  ): Result<TikTokScanResult> =
    withContext(Dispatchers.IO) {
      runCatching {
        val extractedUrl =
          PresetLinkParser.extractTikTokUrl(rawInput)
            ?: throw IllegalArgumentException(
              "Tautan TikTok tidak valid. Tempel link video TikTok (contoh: https://vt.tiktok.com/...)."
            )

        onStepChanged("Melacak tautan TikTok...")
        val resolvedUrl = resolveRedirectUrl(extractedUrl)

        onStepChanged("Mengambil info video & caption...")
        val oEmbedData = fetchOEmbed(resolvedUrl) ?: fetchOEmbed(extractedUrl)
        val pageMetadata = fetchPageMetadata(resolvedUrl)

        val title =
          oEmbedData?.title?.takeIf { it.isNotBlank() }
            ?: pageMetadata.title?.takeIf { it.isNotBlank() }
            ?: "Video TikTok"

        val creatorHandle =
          oEmbedData?.authorHandle?.takeIf { it.isNotBlank() }
            ?: extractCreatorFromUrl(resolvedUrl)
            ?: "@kreator"

        val combinedCaption =
          listOfNotNull(
              oEmbedData?.title,
              pageMetadata.description,
            )
            .distinct()
            .joinToString("\n")
            .trim()

        onStepChanged("Memindai tautan preset Alight Motion...")
        val captionLinks =
          PresetLinkParser.extractPresetLinks(combinedCaption, sourceNote = "Caption TikTok")
        val commentLinks =
          PresetLinkParser.extractPresetLinks(pastedCommentText, sourceNote = "Teks Komentar")
        val allLinks = (captionLinks + commentLinks).distinctBy { it.url }

        TikTokScanResult(
          originalUrl = extractedUrl,
          resolvedUrl = resolvedUrl,
          title = title,
          creatorHandle = creatorHandle,
          thumbnailUrl = oEmbedData?.thumbnailUrl ?: pageMetadata.thumbnailUrl,
          captionText = combinedCaption,
          detectedLinks = allLinks,
        )
      }
    }

  private fun resolveRedirectUrl(url: String): String {
    val request =
      Request.Builder()
        .url(url)
        .header(
          "User-Agent",
          "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36",
        )
        .get()
        .build()

    return runCatching {
        client.newCall(request).execute().use { response ->
          response.request.url.toString().substringBefore("?")
        }
      }
      .getOrDefault(url)
  }

  private fun fetchOEmbed(targetUrl: String): OEmbedPayload? {
    val encoded = URLEncoder.encode(targetUrl, "UTF-8")
    val oEmbedUrl = "https://www.tiktok.com/oembed?url=$encoded"
    val request =
      Request.Builder()
        .url(oEmbedUrl)
        .header("Accept", "application/json")
        .header("User-Agent", "Mozilla/5.0 (Android 14; Mobile) AppleWebKit/537.36")
        .get()
        .build()

    return runCatching {
        client.newCall(request).execute().use { response ->
          if (!response.isSuccessful) return@use null
          val body = response.body?.string() ?: return@use null
          val json = JSONObject(body)
          val authorUrl = json.optString("author_url", "")
          val uniqueId =
            json.optString("author_unique_id", "").ifBlank {
              authorUrl.substringAfterLast("/").takeIf { it.startsWith("@") }.orEmpty()
            }
          val authorName = json.optString("author_name", "")
          val handle =
            when {
              uniqueId.isNotBlank() ->
                if (uniqueId.startsWith("@")) uniqueId else "@$uniqueId"
              authorName.isNotBlank() -> authorName
              else -> "@kreator"
            }

          OEmbedPayload(
            title = json.optString("title", ""),
            authorHandle = handle,
            thumbnailUrl = json.optString("thumbnail_url", "").ifBlank { null },
          )
        }
      }
      .getOrNull()
  }

  private fun fetchPageMetadata(targetUrl: String): PageMetadata {
    val request =
      Request.Builder()
        .url(targetUrl)
        .header(
          "User-Agent",
          "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36",
        )
        .header("Accept-Language", "id-ID,id;q=0.9,en-US;q=0.8,en;q=0.7")
        .get()
        .build()

    return runCatching {
        client.newCall(request).execute().use { response ->
          if (!response.isSuccessful) return@use PageMetadata()
          val html = response.body?.string().orEmpty()
          val ogDesc = extractMetaContent(html, "og:description")
          val metaDesc = extractMetaContent(html, "description")
          val ogTitle = extractMetaContent(html, "og:title")
          val ogImage = extractMetaContent(html, "og:image")
          val rehydrationDesc = extractJsonDesc(html)

          val bestDesc =
            listOfNotNull(rehydrationDesc, ogDesc, metaDesc)
              .filter { it.isNotBlank() }
              .distinct()
              .joinToString("\n")

          PageMetadata(
            title = ogTitle,
            description = bestDesc.ifBlank { null },
            thumbnailUrl = ogImage,
          )
        }
      }
      .getOrDefault(PageMetadata())
  }

  private fun extractMetaContent(html: String, nameOrProp: String): String? {
    val pattern1 =
      Regex(
        """<meta[^>]+(?:property|name)=["']${Regex.escape(nameOrProp)}["'][^>]+content=["']([^"']+)["']""",
        RegexOption.IGNORE_CASE,
      )
    val pattern2 =
      Regex(
        """<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["']${Regex.escape(nameOrProp)}["']""",
        RegexOption.IGNORE_CASE,
      )
    val raw =
      pattern1.find(html)?.groupValues?.getOrNull(1)
        ?: pattern2.find(html)?.groupValues?.getOrNull(1)
    return raw?.replace("&amp;", "&")?.replace("&quot;", "\"")?.replace("&#39;", "'")
  }

  private fun extractJsonDesc(html: String): String? {
    val descRegex = Regex(""""desc"\s*:\s*"((?:[^"\\]|\\.)*)"""")
    val match = descRegex.find(html)?.groupValues?.getOrNull(1) ?: return null
    return runCatching { JSONObject("""{"v":"$match"}""").getString("v") }.getOrNull()
  }

  private fun extractCreatorFromUrl(url: String): String? {
    val regex = Regex("""tiktok\.com/(@[a-zA-Z0-9_.]+)""")
    return regex.find(url)?.groupValues?.getOrNull(1)
  }

  private data class OEmbedPayload(
    val title: String,
    val authorHandle: String,
    val thumbnailUrl: String?,
  )

  private data class PageMetadata(
    val title: String? = null,
    val description: String? = null,
    val thumbnailUrl: String? = null,
  )
}
