package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.model.PresetLinkType
import com.example.ui.theme.ElectricMint
import com.example.ui.theme.ElectricMintContainer
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCoralContainer
import com.example.ui.theme.OnNeonCoral
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceHighest
import com.example.ui.theme.VioletPulse
import com.example.ui.theme.VioletPulseContainer
import java.io.File
import java.text.DecimalFormat

fun Modifier.studioAmbientBackground(): Modifier =
  this.drawBehind {
    drawRect(color = StudioObsidian)
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(ElectricMint.copy(alpha = 0.10f), Color.Transparent),
          center = Offset(size.width * 0.15f, size.height * 0.08f),
          radius = size.width * 0.85f,
        ),
      center = Offset(size.width * 0.15f, size.height * 0.08f),
      radius = size.width * 0.85f,
    )
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(NeonCoral.copy(alpha = 0.08f), Color.Transparent),
          center = Offset(size.width * 0.90f, size.height * 0.35f),
          radius = size.width * 0.70f,
        ),
      center = Offset(size.width * 0.90f, size.height * 0.35f),
      radius = size.width * 0.70f,
    )
  }

@Composable
fun LinkTypeBadge(type: PresetLinkType, modifier: Modifier = Modifier) {
  val (container, content, icon) =
    when (type) {
      PresetLinkType.XML_FILE -> Triple(ElectricMintContainer, ElectricMint, Icons.Rounded.Code)
      PresetLinkType.ALIGHT_LINK -> Triple(NeonCoralContainer, OnNeonCoral, Icons.Rounded.MovieFilter)
      PresetLinkType.DRIVE_LINK -> Triple(VioletPulseContainer, VioletPulse, Icons.Rounded.CloudDownload)
      PresetLinkType.MEDIAFIRE_LINK -> Triple(VioletPulseContainer, VioletPulse, Icons.Rounded.CloudDownload)
      PresetLinkType.OTHER -> Triple(StudioSurfaceHighest, MaterialTheme.colorScheme.onSurfaceVariant, Icons.Rounded.Link)
    }

  Surface(
    modifier = modifier,
    color = container,
    shape = RoundedCornerShape(8.dp),
    border = BorderStroke(1.dp, content.copy(alpha = 0.25f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = content,
        modifier = Modifier.size(13.dp),
      )
      Text(
        text = type.displayLabel,
        style = MaterialTheme.typography.labelSmall,
        color = content,
      )
    }
  }
}

fun formatFileSize(bytes: Long): String {
  if (bytes <= 0L) return "0 B"
  val kb = bytes / 1024.0
  val mb = kb / 1024.0
  val df = DecimalFormat("#.##")
  return when {
    mb >= 1.0 -> "${df.format(mb)} MB"
    kb >= 1.0 -> "${df.format(kb)} KB"
    else -> "$bytes B"
  }
}

object PresetIntentHelper {

  fun readClipboardText(context: Context): String? {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    val clip = clipboard?.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return clip.getItemAt(0).coerceToText(context)?.toString()?.trim()?.takeIf { it.isNotBlank() }
  }

  fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
  }

  fun openPresetUrl(context: Context, url: String): Boolean {
    return runCatching {
        val intent =
          Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
        context.startActivity(intent)
        true
      }
      .getOrDefault(false)
  }

  fun shareOrOpenXmlFile(context: Context, localFilePath: String, title: String): Boolean {
    return runCatching {
        val file = File(localFilePath)
        if (!file.exists()) return false
        val uri =
          FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

        val shareIntent =
          Intent(Intent.ACTION_SEND).apply {
            type = "text/xml"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
          }
        val chooser =
          Intent.createChooser(shareIntent, "Buka atau Bagikan Preset XML").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
        context.startActivity(chooser)
        true
      }
      .getOrDefault(false)
  }
}
