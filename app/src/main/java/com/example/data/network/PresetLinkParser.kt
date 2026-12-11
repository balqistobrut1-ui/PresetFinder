package com.example.data.network

import android.util.Xml
import com.example.data.model.DetectedPresetLink
import com.example.data.model.PresetLinkType
import com.example.data.model.XmlMetadata
import java.io.File
import java.io.StringReader
import org.xmlpull.v1.XmlPullParser

object PresetLinkParser {

  private val tikTokUrlRegex =
    Regex(
      """https?://(?:(?:vt|vm|m|www)\.)?tiktok\.com/[^\s"'<>]+""",
      RegexOption.IGNORE_CASE,
    )

  private val fullUrlRegex =
    Regex("""https?://[^\s"'<>()\[\]{}]+""", RegexOption.IGNORE_CASE)

  private val barePresetDomainRegex =
    Regex(
      """\b(?:alight\.link|alightmotion\.com|drive\.google\.com|mediafire\.com|sfile\.mobi)/[^\s"'<>()\[\]{}]+""",
      RegexOption.IGNORE_CASE,
    )

  private val ignoredHosts =
    setOf(
      "tiktok.com",
      "www.tiktok.com",
      "vt.tiktok.com",
      "vm.tiktok.com",
      "m.tiktok.com",
      "tiktokcdn.com",
      "bytedance.com",
      "w3.org",
      "www.w3.org",
      "schema.org",
      "ogp.me",
      "play.google.com",
      "apps.apple.com",
      "instagram.com",
      "www.instagram.com",
      "youtube.com",
      "www.youtube.com",
    )

  fun extractTikTokUrl(rawInput: String): String? {
    return tikTokUrlRegex.find(rawInput.trim())?.value?.trimEnd('.', ',', ')', ']', '"', '\'')
  }

  fun extractAnyUrl(rawInput: String): String? {
    val trimmed = rawInput.trim()
    fullUrlRegex.find(trimmed)?.value?.let {
      return cleanUrlTrailingPunctuation(it)
    }
    barePresetDomainRegex.find(trimmed)?.value?.let {
      return "https://${cleanUrlTrailingPunctuation(it)}"
    }
    return null
  }

  fun extractPresetLinks(
    text: String,
    sourceNote: String = "Caption TikTok",
  ): List<DetectedPresetLink> {
    if (text.isBlank()) return emptyList()
    val orderedMatches = mutableListOf<Pair<Int, String>>()
    val coveredRanges = mutableListOf<IntRange>()

    fullUrlRegex.findAll(text).forEach { match ->
      coveredRanges.add(match.range)
      orderedMatches.add(match.range.first to cleanUrlTrailingPunctuation(match.value))
    }
    barePresetDomainRegex.findAll(text).forEach { match ->
      val alreadyCovered = coveredRanges.any { range ->
        match.range.first >= range.first && match.range.last <= range.last
      }
      if (!alreadyCovered) {
        orderedMatches.add(match.range.first to "https://${cleanUrlTrailingPunctuation(match.value)}")
      }
    }

    val candidates = orderedMatches.sortedBy { it.first }.map { it.second }.distinct()

    return candidates.mapNotNull { url ->
      val lower = url.lowercase()
      val host = extractHost(lower)
      if (host in ignoredHosts || ignoredHosts.any { host.endsWith(".$it") }) {
        return@mapNotNull null
      }

      val type = classifyUrl(url)
      val isLikelyPreset =
        type != PresetLinkType.OTHER ||
          lower.contains("preset") ||
          lower.contains("xml") ||
          lower.contains("sfile.mobi") ||
          lower.contains("mega.nz") ||
          lower.contains("dropbox.com") ||
          lower.contains("bit.ly") ||
          lower.contains("lynk.id") ||
          lower.contains("linktr.ee") ||
          lower.contains("tinyurl") ||
          lower.contains("github") ||
          lower.contains("pastebin")

      if (!isLikelyPreset) return@mapNotNull null

      DetectedPresetLink(
        url = url,
        type = type,
        label = type.displayLabel,
        sourceNote = sourceNote,
      )
    }
  }

  fun classifyUrl(url: String): PresetLinkType {
    val lower = url.lowercase()
    return when {
      lower.contains("alight.link") ||
        lower.contains("alightmotion.com") ||
        lower.contains("alightcreative.com") -> PresetLinkType.ALIGHT_LINK
      lower.contains("drive.google.com") || lower.contains("docs.google.com") ->
        PresetLinkType.DRIVE_LINK
      lower.contains("mediafire.com") -> PresetLinkType.MEDIAFIRE_LINK
      lower.endsWith(".xml") || lower.contains(".xml?") || lower.contains(".xml&") ->
        PresetLinkType.XML_FILE
      else -> PresetLinkType.OTHER
    }
  }

  fun normalizeGoogleDriveDownloadUrl(url: String): String {
    val fileIdRegex =
      Regex("""(?:drive\.google\.com/file/d/|id=)([a-zA-Z0-9_-]{15,})""")
    val fileId = fileIdRegex.find(url)?.groupValues?.getOrNull(1)
    return if (fileId != null) {
      "https://drive.google.com/uc?export=download&id=$fileId"
    } else {
      url
    }
  }

  fun normalizeDropboxDownloadUrl(url: String): String {
    if (!url.contains("dropbox.com", ignoreCase = true)) return url
    return when {
      url.contains("dl=0") -> url.replace("dl=0", "dl=1")
      url.contains("?") && !url.contains("dl=1") -> "$url&dl=1"
      !url.contains("?") -> "$url?dl=1"
      else -> url
    }
  }

  fun extractMediaFireDirectUrl(html: String): String? {
    val regex =
      Regex(
        """href=["'](https?://download[0-9]*\.mediafire\.com/[^"']+)["']""",
        RegexOption.IGNORE_CASE,
      )
    return regex.find(html)?.groupValues?.getOrNull(1)
  }

  fun extractGoogleDriveConfirmUrl(html: String, originalId: String?): String? {
    val actionRegex =
      Regex("""action=["'](https://drive\.usercontent\.google\.com/download[^"']*)["']""")
    actionRegex.find(html)?.groupValues?.getOrNull(1)?.let { baseAction ->
      val uuidRegex = Regex("""name=["']uuid["']\s+value=["']([^"']+)["']""")
      val confirmRegex = Regex("""name=["']confirm["']\s+value=["']([^"']+)["']""")
      val idRegex = Regex("""name=["']id["']\s+value=["']([^"']+)["']""")
      val id = idRegex.find(html)?.groupValues?.getOrNull(1) ?: originalId
      val confirm = confirmRegex.find(html)?.groupValues?.getOrNull(1) ?: "t"
      val uuid = uuidRegex.find(html)?.groupValues?.getOrNull(1)
      if (id != null) {
        return buildString {
          append(baseAction)
          append(if (baseAction.contains("?")) "&" else "?")
          append("id=$id&export=download&confirm=$confirm")
          if (!uuid.isNullOrBlank()) append("&uuid=$uuid")
        }
      }
    }
    val hrefRegex = Regex("""href=["'](/uc\?export=download[^"']+)["']""")
    hrefRegex.find(html)?.groupValues?.getOrNull(1)?.let { path ->
      return "https://drive.google.com${path.replace("&amp;", "&")}"
    }
    return null
  }

  fun inspectXmlFile(file: File): XmlMetadata? {
    if (!file.exists() || file.length() == 0L) return null
    val content =
      runCatching {
          file.bufferedReader().use { reader ->
            val buf = CharArray(minOf(file.length(), 256_000L).toInt())
            val read = reader.read(buf)
            if (read > 0) String(buf, 0, read) else ""
          }
        }
        .getOrNull() ?: return null

    return inspectXmlString(content)
  }

  fun inspectXmlString(content: String): XmlMetadata? {
    val trimmed = content.trimStart()
    if (!trimmed.startsWith("<")) return null

    var isAlightScene = false
    var projectTitle: String? = null
    var width: String? = null
    var height: String? = null
    var fps: String? = null
    var layerCount = 0

    val layerTags =
      setOf(
        "shape",
        "image",
        "text",
        "nullobj",
        "camera",
        "audio",
        "group",
        "embedScene",
        "bookmark",
      )

    runCatching {
      val parser = Xml.newPullParser()
      parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
      parser.setInput(StringReader(trimmed))

      var eventType = parser.eventType
      var depth = 0
      while (eventType != XmlPullParser.END_DOCUMENT) {
        if (eventType == XmlPullParser.START_TAG) {
          depth++
          val name = parser.name ?: ""
          if (name.equals("scene", ignoreCase = true) ||
            name.equals("alightmotion", ignoreCase = true)
          ) {
            isAlightScene = true
            projectTitle =
              parser.getAttributeValue(null, "title")
                ?: parser.getAttributeValue(null, "name")
                ?: projectTitle
            width = parser.getAttributeValue(null, "width") ?: width
            height = parser.getAttributeValue(null, "height") ?: height
            fps = parser.getAttributeValue(null, "fps") ?: fps
          }
          if (name in layerTags) {
            layerCount++
          }
        }
        eventType = parser.next()
      }
    }

    val resolution = if (!width.isNullOrBlank() && !height.isNullOrBlank()) "${width}x${height}" else null
    val snippet =
      trimmed.lines().take(24).joinToString("\n").let {
        if (it.length > 1000) it.take(1000) + "\n..." else it
      }

    return XmlMetadata(
      isValidAlightXml = isAlightScene || trimmed.contains("<scene", ignoreCase = true),
      projectTitle = projectTitle,
      resolution = resolution,
      fps = fps,
      layerCount = layerCount,
      rawSnippet = snippet,
    )
  }

  private fun cleanUrlTrailingPunctuation(url: String): String {
    return url.trimEnd('.', ',', ';', ')', ']', '}', '"', '\'', '!')
  }

  private fun extractHost(url: String): String {
    return url
      .removePrefix("https://")
      .removePrefix("http://")
      .substringBefore('/')
      .substringBefore('?')
      .lowercase()
  }
}
