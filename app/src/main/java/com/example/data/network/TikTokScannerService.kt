package com.example.data.network

import com.example.data.model.CommentScanStatus
import com.example.data.model.DetectedPresetLink
import com.example.data.model.TikTokScanResult
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

class TikTokScannerService {

  private val cookieStore = ConcurrentHashMap<String, MutableList<Cookie>>()

  private val client: OkHttpClient =
    OkHttpClient.Builder()
      .cookieJar(
        object : CookieJar {
          override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            val host = url.host
            val current = cookieStore.getOrPut(host) { mutableListOf() }
            synchronized(current) {
              cookies.forEach { incoming ->
                current.removeAll { it.name == incoming.name }
                current.add(incoming)
              }
            }
          }

          override fun loadForRequest(url: HttpUrl): List<Cookie> {
            val now = System.currentTimeMillis()
            return cookieStore.entries
              .filter { (host, _) -> url.host == host || url.host.endsWith(".$host") }
              .flatMap { (_, list) ->
                synchronized(list) {
                  list.removeAll { it.expiresAt < now }
                  list.toList()
                }
              }
          }
        }
      )
      .followRedirects(true)
      .followSslRedirects(true)
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .build()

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

        onStepChanged("Melacak tautan pendek TikTok...")
        val resolvedUrl = resolveRedirectUrl(extractedUrl)
        val videoId = extractVideoId(resolvedUrl)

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
          listOfNotNull(oEmbedData?.title, pageMetadata.description)
            .distinct()
            .joinToString("\n")
            .trim()

        val captionLinks =
          PresetLinkParser.extractPresetLinks(combinedCaption, sourceNote = "Caption TikTok")

        onStepChanged("Memeriksa kolom komentar TikTok...")
        val commentResult =
          if (videoId != null) {
            fetchTikTokComments(videoId, resolvedUrl)
          } else {
            CommentFetchResult(
              comments = emptyList(),
              status = CommentScanStatus.NOT_ATTEMPTED,
            )
          }

        val embeddedCommentLinks =
          pageMetadata.embeddedCommentTexts.flatMap { commentText ->
            PresetLinkParser.extractPresetLinks(
              commentText,
              sourceNote = "Komentar TikTok",
            )
          }

        val apiCommentLinks =
          commentResult.comments.flatMap { comment ->
            val label =
              if (comment.isPinnedOrAuthor) "Komentar Pin/Kreator" else "Komentar TikTok"
            PresetLinkParser.extractPresetLinks(comment.text, sourceNote = label)
          }

        val allAutoCommentLinks = (apiCommentLinks + embeddedCommentLinks).distinctBy { it.url }

        val manualCommentLinks =
          PresetLinkParser.extractPresetLinks(
            pastedCommentText,
            sourceNote = "Teks Komentar Manual",
          )

        var bioScanned = false
        val bioLinks = mutableListOf<DetectedPresetLink>()
        if (captionLinks.isEmpty() && allAutoCommentLinks.isEmpty() && creatorHandle.startsWith("@")) {
          onStepChanged("Memeriksa bio kreator $creatorHandle...")
          val bioText = fetchCreatorBioText(creatorHandle)
          bioScanned = bioText != null
          if (!bioText.isNullOrBlank()) {
            bioLinks.addAll(
              PresetLinkParser.extractPresetLinks(bioText, sourceNote = "Bio Kreator")
            )
          }
        }

        val finalCommentStatus =
          when {
            allAutoCommentLinks.isNotEmpty() -> CommentScanStatus.FOUND_LINKS
            commentResult.status == CommentScanStatus.SCANNED_NO_LINKS ->
              CommentScanStatus.SCANNED_NO_LINKS
            pageMetadata.embeddedCommentTexts.isNotEmpty() ->
              CommentScanStatus.SCANNED_NO_LINKS
            else -> commentResult.status
          }

        val totalCommentsChecked =
          maxOf(commentResult.comments.size, pageMetadata.embeddedCommentTexts.size)

        val allLinks =
          (allAutoCommentLinks + captionLinks + bioLinks + manualCommentLinks)
            .distinctBy { it.url }

        TikTokScanResult(
          originalUrl = extractedUrl,
          resolvedUrl = resolvedUrl,
          title = title,
          creatorHandle = creatorHandle,
          thumbnailUrl = oEmbedData?.thumbnailUrl ?: pageMetadata.thumbnailUrl,
          captionText = combinedCaption,
          detectedLinks = allLinks,
          scannedCommentsCount = totalCommentsChecked,
          commentScanStatus = finalCommentStatus,
          bioScanned = bioScanned,
        )
      }
    }

  fun scanRawCommentText(commentText: String): TikTokScanResult {
    val clean = commentText.trim()
    val links =
      PresetLinkParser.extractPresetLinks(clean, sourceNote = "Teks Komentar")
    return TikTokScanResult(
      originalUrl = "",
      resolvedUrl = "",
      title = clean.lines().firstOrNull()?.take(80) ?: "Teks Komentar TikTok",
      creatorHandle = "Dari Teks Komentar",
      thumbnailUrl = null,
      captionText = clean,
      detectedLinks = links,
      scannedCommentsCount = 1,
      commentScanStatus =
        if (links.isNotEmpty()) CommentScanStatus.FOUND_LINKS else CommentScanStatus.SCANNED_NO_LINKS,
      bioScanned = false,
    )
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
          "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36",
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
          val embeddedComments = extractEmbeddedCommentsFromHtml(html)

          val bestDesc =
            listOfNotNull(rehydrationDesc, ogDesc, metaDesc)
              .filter { it.isNotBlank() }
              .distinct()
              .joinToString("\n")

          PageMetadata(
            title = ogTitle,
            description = bestDesc.ifBlank { null },
            thumbnailUrl = ogImage,
            embeddedCommentTexts = embeddedComments,
          )
        }
      }
      .getOrDefault(PageMetadata())
  }

  private fun fetchTikTokComments(videoId: String, refererUrl: String): CommentFetchResult {
    val apiUrl =
      "https://www.tiktok.com/api/comment/list/?aid=1988&aweme_id=$videoId&count=30&cursor=0&app_language=id-ID"
    val request =
      Request.Builder()
        .url(apiUrl)
        .header("Accept", "application/json, text/plain, */*")
        .header("Referer", refererUrl)
        .header(
          "User-Agent",
          "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36",
        )
        .get()
        .build()

    return runCatching {
        client.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            return@use CommentFetchResult(emptyList(), CommentScanStatus.BLOCKED_BY_TIKTOK)
          }
          val body = response.body?.string().orEmpty()
          if (body.isBlank() || !body.trimStart().startsWith("{")) {
            return@use CommentFetchResult(emptyList(), CommentScanStatus.BLOCKED_BY_TIKTOK)
          }
          val json = JSONObject(body)
          val statusCode = json.optInt("status_code", -1)
          val commentsArray = json.optJSONArray("comments")
          if (commentsArray == null) {
            val status =
              if (statusCode == 0) CommentScanStatus.SCANNED_NO_LINKS
              else CommentScanStatus.BLOCKED_BY_TIKTOK
            return@use CommentFetchResult(emptyList(), status)
          }

          val extracted = parseCommentsArray(commentsArray)
          CommentFetchResult(
            comments = extracted,
            status = CommentScanStatus.SCANNED_NO_LINKS,
          )
        }
      }
      .getOrElse {
        CommentFetchResult(emptyList(), CommentScanStatus.BLOCKED_BY_TIKTOK)
      }
  }

  private fun parseCommentsArray(array: JSONArray): List<ParsedComment> {
    val list = mutableListOf<ParsedComment>()
    for (i in 0 until array.length()) {
      val obj = array.optJSONObject(i) ?: continue
      val text = obj.optString("text", "").trim()
      val isPinned =
        obj.optBoolean("is_author_digged", false) ||
          obj.optInt("stick_position", 0) > 0 ||
          obj.optInt("label_type", 0) == 1
      if (text.isNotBlank()) {
        list.add(ParsedComment(text = text, isPinnedOrAuthor = isPinned))
      }
      val replies = obj.optJSONArray("reply_comment")
      if (replies != null) {
        for (j in 0 until replies.length()) {
          val replyObj = replies.optJSONObject(j) ?: continue
          val replyText = replyObj.optString("text", "").trim()
          if (replyText.isNotBlank()) {
            list.add(ParsedComment(text = replyText, isPinnedOrAuthor = isPinned))
          }
        }
      }
    }
    return list.sortedByDescending { it.isPinnedOrAuthor }
  }

  private fun fetchCreatorBioText(creatorHandle: String): String? {
    val handle = if (creatorHandle.startsWith("@")) creatorHandle else "@$creatorHandle"
    val profileUrl = "https://www.tiktok.com/$handle"
    val request =
      Request.Builder()
        .url(profileUrl)
        .header(
          "User-Agent",
          "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36",
        )
        .get()
        .build()

    return runCatching {
        client.newCall(request).execute().use { response ->
          if (!response.isSuccessful) return@use null
          val html = response.body?.string().orEmpty()
          val sigMatch = Regex(""""signature"\s*:\s*"((?:[^"\\]|\\.)*)"""").find(html)
          val bioLinkMatch = Regex(""""bioLink"\s*:\s*\{\s*"link"\s*:\s*"((?:[^"\\]|\\.)*)"""").find(html)
          val sig = sigMatch?.groupValues?.getOrNull(1)?.let { decodeJsonString(it) }
          val bioLink = bioLinkMatch?.groupValues?.getOrNull(1)?.let { decodeJsonString(it) }
          listOfNotNull(sig, bioLink).filter { it.isNotBlank() }.joinToString("\n").ifBlank { null }
        }
      }
      .getOrNull()
  }

  private fun extractEmbeddedCommentsFromHtml(html: String): List<String> {
    if (!html.contains("comment", ignoreCase = true)) return emptyList()
    val commentTextRegex = Regex(""""aweme_id"\s*:\s*"\d+"[^}]{0,200}"text"\s*:\s*"((?:[^"\\]|\\.)*)"""")
    return commentTextRegex
      .findAll(html)
      .mapNotNull { match ->
        match.groupValues.getOrNull(1)?.let { decodeJsonString(it) }?.takeIf { it.isNotBlank() }
      }
      .distinct()
      .toList()
  }

  private fun extractVideoId(url: String): String? {
    val regex = Regex("""/(?:video|photo)/(\d+)""")
    return regex.find(url)?.groupValues?.getOrNull(1)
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
    return decodeJsonString(match)
  }

  private fun decodeJsonString(raw: String): String? {
    return runCatching { JSONObject("""{"v":"$raw"}""").getString("v") }.getOrNull()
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
    val embeddedCommentTexts: List<String> = emptyList(),
  )

  private data class ParsedComment(
    val text: String,
    val isPinnedOrAuthor: Boolean,
  )

  private data class CommentFetchResult(
    val comments: List<ParsedComment>,
    val status: CommentScanStatus,
  )
}
