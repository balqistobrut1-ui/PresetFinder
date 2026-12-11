package com.example.data.model

enum class PresetLinkType(val displayLabel: String) {
  XML_FILE("File XML"),
  ALIGHT_LINK("Alight Link"),
  DRIVE_LINK("Google Drive"),
  MEDIAFIRE_LINK("MediaFire"),
  OTHER("Link Preset");

  companion object {
    fun fromString(value: String): PresetLinkType {
      return entries.firstOrNull { it.name == value } ?: OTHER
    }
  }
}

enum class CommentScanStatus {
  FOUND_LINKS,
  SCANNED_NO_LINKS,
  BLOCKED_BY_TIKTOK,
  NOT_ATTEMPTED,
}

data class DetectedPresetLink(
  val url: String,
  val type: PresetLinkType,
  val label: String,
  val sourceNote: String,
)

data class TikTokScanResult(
  val originalUrl: String,
  val resolvedUrl: String,
  val title: String,
  val creatorHandle: String,
  val thumbnailUrl: String?,
  val captionText: String,
  val detectedLinks: List<DetectedPresetLink>,
  val scannedCommentsCount: Int = 0,
  val commentScanStatus: CommentScanStatus = CommentScanStatus.NOT_ATTEMPTED,
  val bioScanned: Boolean = false,
)

data class XmlMetadata(
  val isValidAlightXml: Boolean,
  val projectTitle: String?,
  val resolution: String?,
  val fps: String?,
  val layerCount: Int,
  val rawSnippet: String,
) {
  fun toReadableSummary(): String {
    val parts = buildList {
      if (isValidAlightXml) add("XML Alight Motion Valid") else add("Dokumen XML")
      resolution?.let { add(it) }
      fps?.let { add("${it}fps") }
      if (layerCount > 0) add("$layerCount layer")
    }
    return parts.joinToString(" • ")
  }
}

data class DownloadedPresetDraft(
  val sourceUrl: String,
  val resolvedDownloadUrl: String,
  val suggestedTitle: String,
  val creatorHandle: String,
  val sourceTikTokUrl: String,
  val thumbnailUrl: String?,
  val linkType: PresetLinkType,
  val localFilePath: String?,
  val fileName: String?,
  val fileSizeBytes: Long,
  val xmlMetadata: XmlMetadata?,
)
