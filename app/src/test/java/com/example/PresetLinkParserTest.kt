package com.example

import com.example.data.model.PresetLinkType
import com.example.data.network.PresetLinkParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PresetLinkParserTest {

  @Test
  fun `extractTikTokUrl extracts short and full urls from shared text`() {
    val shared = "Cek preset terbaru! https://vt.tiktok.com/ZS987xyz/ #alightmotion"
    assertEquals("https://vt.tiktok.com/ZS987xyz/", PresetLinkParser.extractTikTokUrl(shared))

    val full = "https://www.tiktok.com/@editorpro/video/7412345678901234567"
    assertEquals(full, PresetLinkParser.extractTikTokUrl(full))

    assertNull(PresetLinkParser.extractTikTokUrl("https://google.com"))
  }

  @Test
  fun `extractPresetLinks classifies alight link, drive, mediafire, and xml`() {
    val caption =
      """
      Link 5MB: alight.link/abc123
      Link XML Drive: https://drive.google.com/file/d/1AbCdEfGhIjKlMnOpQrStUvWx/view?usp=sharing
      MediaFire: https://www.mediafire.com/file/xyz999/preset_jj.xml/file
      Direct: https://example.com/presets/velocity.xml
      Ignore: https://www.tiktok.com/@user/video/123
      """
        .trimIndent()

    val links = PresetLinkParser.extractPresetLinks(caption)
    assertEquals(4, links.size)
    assertEquals(PresetLinkType.ALIGHT_LINK, links[0].type)
    assertEquals("https://alight.link/abc123", links[0].url)
    assertEquals(PresetLinkType.DRIVE_LINK, links[1].type)
    assertEquals(PresetLinkType.MEDIAFIRE_LINK, links[2].type)
    assertEquals(PresetLinkType.XML_FILE, links[3].type)
  }

  @Test
  fun `normalizeGoogleDriveDownloadUrl converts view url to uc download`() {
    val input = "https://drive.google.com/file/d/1AbCdEfGhIjKlMnOpQrStUvWx/view?usp=drivesdk"
    assertEquals(
      "https://drive.google.com/uc?export=download&id=1AbCdEfGhIjKlMnOpQrStUvWx",
      PresetLinkParser.normalizeGoogleDriveDownloadUrl(input),
    )
  }

  @Test
  fun `extractMediaFireDirectUrl parses download button href`() {
    val html =
      """<a class="input popsok" aria-label="Download file" href="https://download1582.mediafire.com/abc/preset.xml" id="downloadButton">Download</a>"""
    assertEquals(
      "https://download1582.mediafire.com/abc/preset.xml",
      PresetLinkParser.extractMediaFireDirectUrl(html),
    )
  }
}
