package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.PresetLinkType
import com.example.data.network.PresetLinkParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("PresetDrop", appName)
  }

  @Test
  fun `extract tiktok url from shared text`() {
    val shared = "Preset jedag jedug keren! https://vt.tiktok.com/ZS123abc/ #alightmotion"
    val url = PresetLinkParser.extractTikTokUrl(shared)
    assertEquals("https://vt.tiktok.com/ZS123abc/", url)
  }

  @Test
  fun `detect preset links from caption and comment text`() {
    val text =
      "Preset AM 5MB: https://alight.link/example123 dan XML: https://drive.google.com/file/d/1AbCdEfGhIjKlMnOpQrStUvWx/view?usp=sharing"
    val links = PresetLinkParser.extractPresetLinks(text)
    assertEquals(2, links.size)
    assertEquals(PresetLinkType.ALIGHT_LINK, links[0].type)
    assertEquals(PresetLinkType.DRIVE_LINK, links[1].type)
    assertEquals(
      "https://drive.google.com/uc?export=download&id=1AbCdEfGhIjKlMnOpQrStUvWx",
      PresetLinkParser.normalizeGoogleDriveDownloadUrl(links[1].url),
    )
  }

  @Test
  fun `inspect valid alight motion xml metadata`() {
    val xml =
      """
      <?xml version='1.0' encoding='UTF-8' ?>
      <scene title="JJ Velocity" width="1080" height="1920" fps="60">
        <shape id="1" />
        <image id="2" />
        <text id="3" />
      </scene>
      """
        .trimIndent()
    val meta = PresetLinkParser.inspectXmlString(xml)
    assertNotNull(meta)
    assertTrue(meta!!.isValidAlightXml)
    assertEquals("JJ Velocity", meta.projectTitle)
    assertEquals("1080x1920", meta.resolution)
    assertEquals("60", meta.fps)
    assertEquals(3, meta.layerCount)
  }
}
