package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CommentScanStatus
import com.example.data.model.DetectedPresetLink
import com.example.data.model.TikTokScanResult
import com.example.ui.ScanUiState
import com.example.ui.components.LinkTypeBadge
import com.example.ui.components.PresetIntentHelper
import com.example.ui.theme.ElectricMint
import com.example.ui.theme.ElectricMintContainer
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCoralContainer
import com.example.ui.theme.OnElectricMint
import com.example.ui.theme.OnNeonCoral
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceHighest
import com.example.ui.theme.WarningAmber

@Composable
fun ScanScreen(
  tikTokInput: String,
  commentFallbackInput: String,
  scanState: ScanUiState,
  onTikTokInputChanged: (String) -> Unit,
  onCommentFallbackChanged: (String) -> Unit,
  onClearInput: () -> Unit,
  onScanClick: () -> Unit,
  onScanCommentOnly: (String?) -> Unit,
  onSendToDownloader: (DetectedPresetLink, TikTokScanResult) -> Unit,
  onOpenDownloaderFallback: (TikTokScanResult?) -> Unit,
  onNotify: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val keyboard = LocalSoftwareKeyboardController.current
  var showCommentFallback by rememberSaveable { mutableStateOf(false) }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
        ScanHeroBanner()
      }

      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = StudioSurface),
          shape = MaterialTheme.shapes.large,
          border = BorderStroke(1.dp, StudioOutline),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.QrCodeScanner,
                contentDescription = null,
                tint = ElectricMint,
              )
              Column {
                Text(
                  text = "Tempel Link Video TikTok",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Memindai caption, komentar, dan bio kreator",
                  style = MaterialTheme.typography.bodySmall,
                  color = SlateMuted,
                )
              }
            }

            OutlinedTextField(
              value = tikTokInput,
              onValueChange = onTikTokInputChanged,
              modifier = Modifier.fillMaxWidth().testTag("tiktok_url_input"),
              placeholder = {
                Text(
                  text = "https://vt.tiktok.com/... atau https://tiktok.com/@...",
                  style = MonoCodeStyle,
                  color = SlateMuted,
                )
              },
              textStyle = MonoCodeStyle.copy(color = MaterialTheme.colorScheme.onSurface),
              singleLine = true,
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
              keyboardActions =
                KeyboardActions(
                  onSearch = {
                    keyboard?.hide()
                    onScanClick()
                  }
                ),
              trailingIcon = {
                if (tikTokInput.isNotEmpty()) {
                  IconButton(
                    onClick = onClearInput,
                    modifier = Modifier.testTag("clear_tiktok_input_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Clear,
                      contentDescription = stringResource(R.string.cd_clear_input),
                      tint = SlateMuted,
                    )
                  }
                }
              },
              shape = MaterialTheme.shapes.medium,
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = ElectricMint,
                  unfocusedBorderColor = StudioOutline,
                  focusedContainerColor = StudioSurfaceElevated,
                  unfocusedContainerColor = StudioSurfaceElevated,
                  cursorColor = ElectricMint,
                ),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedButton(
                onClick = {
                  val clip = PresetIntentHelper.readClipboardText(context)
                  if (clip != null) {
                    onTikTokInputChanged(clip)
                    onNotify("Link ditempel dari clipboard")
                  } else {
                    onNotify("Clipboard kosong")
                  }
                },
                modifier = Modifier.weight(1f).height(48.dp).testTag("paste_tiktok_button"),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, StudioOutline),
              ) {
                Icon(
                  imageVector = Icons.Rounded.ContentPaste,
                  contentDescription = stringResource(R.string.cd_paste_link),
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("Tempel", style = MaterialTheme.typography.labelLarge)
              }

              Button(
                onClick = {
                  keyboard?.hide()
                  onScanClick()
                },
                enabled = scanState !is ScanUiState.Scanning,
                modifier = Modifier.weight(1.3f).height(48.dp).testTag("scan_tiktok_button"),
                shape = MaterialTheme.shapes.medium,
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = ElectricMint,
                    contentColor = OnElectricMint,
                  ),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Search,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("Scan Preset", style = MaterialTheme.typography.labelLarge)
              }
            }

            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(MaterialTheme.shapes.small)
                  .clickable { showCommentFallback = !showCommentFallback }
                  .padding(vertical = 6.dp, horizontal = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.Comment,
                  contentDescription = null,
                  tint = NeonCoral,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "Scan Teks Komentar (jika komentar dibatasi TikTok)",
                  style = MaterialTheme.typography.bodySmall,
                  color = SlateMuted,
                )
              }
              Icon(
                imageVector =
                  if (showCommentFallback) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = SlateMuted,
              )
            }

            AnimatedVisibility(
              visible = showCommentFallback,
              enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
              exit = shrinkVertically() + fadeOut(),
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                  value = commentFallbackInput,
                  onValueChange = onCommentFallbackChanged,
                  modifier = Modifier.fillMaxWidth().testTag("comment_fallback_input"),
                  label = { Text("Teks komentar / balasan kreator") },
                  placeholder = {
                    Text(
                      "Salin komentar yang di-pin dari TikTok lalu tempel di sini...",
                      style = MaterialTheme.typography.bodySmall,
                    )
                  },
                  minLines = 2,
                  maxLines = 4,
                  shape = MaterialTheme.shapes.medium,
                  colors =
                    OutlinedTextFieldDefaults.colors(
                      focusedBorderColor = NeonCoral,
                      unfocusedBorderColor = StudioOutline,
                      focusedContainerColor = StudioSurfaceElevated,
                      unfocusedContainerColor = StudioSurfaceElevated,
                    ),
                )

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  OutlinedButton(
                    onClick = {
                      val clip = PresetIntentHelper.readClipboardText(context)
                      if (clip != null) {
                        keyboard?.hide()
                        onScanCommentOnly(clip)
                      } else {
                        onNotify("Clipboard kosong")
                      }
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("paste_scan_comment_button"),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, NeonCoral.copy(alpha = 0.5f)),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.ContentPaste,
                      contentDescription = null,
                      tint = NeonCoral,
                      modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Tempel & Ekstrak", color = OnNeonCoral, maxLines = 1)
                  }

                  Button(
                    onClick = {
                      keyboard?.hide()
                      onScanCommentOnly(null)
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("extract_comment_button"),
                    shape = MaterialTheme.shapes.medium,
                    colors =
                      ButtonDefaults.buttonColors(
                        containerColor = NeonCoral,
                        contentColor = OnNeonCoral,
                      ),
                  ) {
                    Text("Ekstrak Link", maxLines = 1)
                  }
                }
              }
            }
          }
        }
      }

      item {
        AnimatedVisibility(visible = scanState is ScanUiState.Scanning) {
          val step = (scanState as? ScanUiState.Scanning)?.stepLabel.orEmpty()
          Card(
            colors = CardDefaults.cardColors(containerColor = StudioSurfaceElevated),
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, ElectricMint.copy(alpha = 0.4f)),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              CircularProgressIndicator(
                color = ElectricMint,
                strokeWidth = 3.dp,
                modifier = Modifier.size(28.dp),
              )
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = "Memindai Video & Komentar TikTok",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = step,
                  style = MaterialTheme.typography.bodySmall,
                  color = ElectricMint,
                )
              }
            }
          }
        }
      }

      if (scanState is ScanUiState.Error) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = NeonCoralContainer.copy(alpha = 0.6f)),
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.5f)),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = ErrorCrimson,
              )
              Text(
                text = scanState.message,
                style = MaterialTheme.typography.bodyMedium,
                color = OnNeonCoral,
              )
            }
          }
        }
      }

      if (scanState is ScanUiState.Success) {
        val result = scanState.result
        item {
          TikTokResultHeaderCard(result = result)
        }

        if (result.detectedLinks.isEmpty()) {
          item {
            NoPresetInCaptionCard(
              result = result,
              onOpenTikTokVideo = {
                val target = result.resolvedUrl.ifBlank { result.originalUrl }
                if (target.isBlank() || !PresetIntentHelper.openPresetUrl(context, target)) {
                  onNotify("Tautan video TikTok tidak tersedia")
                }
              },
              onOpenCommentBox = { showCommentFallback = true },
              onGoToDownloader = { onOpenDownloaderFallback(result) },
            )
          }
        } else {
          items(result.detectedLinks, key = { it.url }) { link ->
            DetectedPresetLinkCard(
              link = link,
              onSendToDownloader = { onSendToDownloader(link, result) },
              onOpenDirect = {
                val opened = PresetIntentHelper.openPresetUrl(context, link.url)
                if (!opened) {
                  onNotify("Tidak ada aplikasi untuk membuka tautan ini")
                }
              },
            )
          }
        }
      }

      if (scanState is ScanUiState.Idle) {
        item {
          ScanQuickTipsCard()
        }
      }
    }
  }
}

@Composable
private fun ScanHeroBanner() {
  Card(
    shape = MaterialTheme.shapes.extraLarge,
    border = BorderStroke(1.dp, StudioOutline),
    colors = CardDefaults.cardColors(containerColor = StudioSurface),
  ) {
    Box(modifier = Modifier.fillMaxWidth().height(150.dp)) {
      Image(
        painter = painterResource(id = R.drawable.img_studio_banner_1796955936126),
        contentDescription = stringResource(R.string.cd_studio_banner),
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors =
                  listOf(
                    StudioObsidian.copy(alpha = 0.25f),
                    StudioObsidian.copy(alpha = 0.88f),
                  )
              )
            )
      )
      Column(
        modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Surface(
          color = NeonCoralContainer.copy(alpha = 0.9f),
          shape = RoundedCornerShape(6.dp),
        ) {
          Text(
            text = "TIKTOK → ALIGHT MOTION",
            style = MaterialTheme.typography.labelSmall,
            color = OnNeonCoral,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
        Text(
          text = "PresetDrop Scanner",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "Deteksi otomatis dari caption, komentar, dan bio kreator TikTok.",
          style = MaterialTheme.typography.bodySmall,
          color = SlateMuted,
        )
      }
    }
  }
}

@Composable
private fun TikTokResultHeaderCard(result: TikTokScanResult) {
  Card(
    colors = CardDefaults.cardColors(containerColor = StudioSurface),
    shape = MaterialTheme.shapes.large,
    border = BorderStroke(1.dp, StudioOutline),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (!result.thumbnailUrl.isNullOrBlank()) {
          AsyncImage(
            model = result.thumbnailUrl,
            contentDescription = stringResource(R.string.cd_tiktok_thumbnail),
            contentScale = ContentScale.Crop,
            modifier =
              Modifier.size(width = 72.dp, height = 96.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(StudioSurfaceHighest),
          )
        } else {
          Box(
            modifier =
              Modifier.size(width = 72.dp, height = 96.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(StudioSurfaceHighest),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.AutoAwesome,
              contentDescription = null,
              tint = ElectricMint,
            )
          }
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = result.creatorHandle,
            style = MaterialTheme.typography.labelLarge,
            color = ElectricMint,
          )
          Text(
            text = result.title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text =
              if (result.detectedLinks.isNotEmpty()) {
                "${result.detectedLinks.size} tautan preset terdeteksi"
              } else {
                "Belum ada link preset terdeteksi"
              },
            style = MaterialTheme.typography.labelSmall,
            color = if (result.detectedLinks.isNotEmpty()) ElectricMint else WarningAmber,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ScanStatusPill(text = "Caption: Dicek", highlighted = true)
        when (result.commentScanStatus) {
          CommentScanStatus.FOUND_LINKS ->
            ScanStatusPill(
              text = "Komentar: Ditemukan (${result.scannedCommentsCount})",
              highlighted = true,
            )
          CommentScanStatus.SCANNED_NO_LINKS ->
            ScanStatusPill(
              text = "Komentar: ${result.scannedCommentsCount} dicek",
              highlighted = false,
            )
          CommentScanStatus.BLOCKED_BY_TIKTOK ->
            ScanStatusPill(
              text = "Komentar: Dibatasi TikTok",
              isWarning = true,
            )
          CommentScanStatus.NOT_ATTEMPTED -> Unit
        }
        if (result.bioScanned) {
          ScanStatusPill(text = "Bio Kreator: Dicek", highlighted = false)
        }
      }
    }
  }
}

@Composable
private fun ScanStatusPill(
  text: String,
  highlighted: Boolean = false,
  isWarning: Boolean = false,
) {
  val bg =
    when {
      isWarning -> NeonCoralContainer
      highlighted -> ElectricMintContainer
      else -> StudioSurfaceElevated
    }
  val fg =
    when {
      isWarning -> WarningAmber
      highlighted -> ElectricMint
      else -> SlateMuted
    }
  Surface(
    color = bg,
    shape = RoundedCornerShape(8.dp),
    border = BorderStroke(1.dp, fg.copy(alpha = 0.3f)),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = fg,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}

@Composable
private fun DetectedPresetLinkCard(
  link: DetectedPresetLink,
  onSendToDownloader: () -> Unit,
  onOpenDirect: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = StudioSurfaceElevated),
    shape = MaterialTheme.shapes.large,
    border = BorderStroke(1.dp, ElectricMint.copy(alpha = 0.35f)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        LinkTypeBadge(type = link.type)
        Text(
          text = link.sourceNote,
          style = MaterialTheme.typography.labelSmall,
          color = ElectricMint,
        )
      }

      Text(
        text = link.url,
        style = MonoCodeStyle,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = onSendToDownloader,
          modifier = Modifier.weight(1.4f).height(48.dp).testTag("send_to_downloader_button"),
          shape = MaterialTheme.shapes.medium,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = ElectricMint,
              contentColor = OnElectricMint,
            ),
        ) {
          Icon(
            imageVector = Icons.Rounded.Download,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text("Unduh di Downloader", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        OutlinedButton(
          onClick = onOpenDirect,
          modifier = Modifier.weight(1f).height(48.dp).testTag("open_detected_link_button"),
          shape = MaterialTheme.shapes.medium,
          border = BorderStroke(1.dp, StudioOutline),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text("Buka", maxLines = 1)
        }
      }
    }
  }
}

@Composable
private fun NoPresetInCaptionCard(
  result: TikTokScanResult,
  onOpenTikTokVideo: () -> Unit,
  onOpenCommentBox: () -> Unit,
  onGoToDownloader: () -> Unit,
) {
  val blockedByTikTok = result.commentScanStatus == CommentScanStatus.BLOCKED_BY_TIKTOK

  Card(
    colors = CardDefaults.cardColors(containerColor = StudioSurfaceElevated),
    shape = MaterialTheme.shapes.large,
    border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.45f)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text =
          if (blockedByTikTok) {
            "Komentar video dibatasi TikTok saat dipindai otomatis"
          } else {
            "Link preset tidak ditemukan di caption, komentar, & bio"
          },
        style = MaterialTheme.typography.titleSmall,
        color = WarningAmber,
      )
      Text(
        text =
          if (blockedByTikTok) {
            "TikTok menyembunyikan daftar komentar dari akses otomatis. Buka videonya untuk menyalin komentar yang di-pin lalu tempel di kolom komentar atau tab Downloader."
          } else {
            "Kreator mungkin menulis link terpotong atau belum membagikan preset. Kamu bisa membuka videonya untuk mengecek komentar balasan atau menempel teks komentar di atas."
          },
        style = MaterialTheme.typography.bodySmall,
        color = SlateMuted,
      )

      if (result.resolvedUrl.isNotBlank() || result.originalUrl.isNotBlank()) {
        OutlinedButton(
          onClick = onOpenTikTokVideo,
          modifier = Modifier.fillMaxWidth().height(48.dp),
          shape = MaterialTheme.shapes.medium,
          border = BorderStroke(1.dp, NeonCoral.copy(alpha = 0.5f)),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = null,
            tint = NeonCoral,
            modifier = Modifier.size(17.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text("Buka Video TikTok (Cek Komentar)", color = OnNeonCoral)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onOpenCommentBox,
          modifier = Modifier.weight(1f).height(48.dp),
          shape = MaterialTheme.shapes.medium,
        ) {
          Text("Tempel Komentar", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Button(
          onClick = onGoToDownloader,
          modifier = Modifier.weight(1f).height(48.dp),
          shape = MaterialTheme.shapes.medium,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = ElectricMint,
              contentColor = OnElectricMint,
            ),
        ) {
          Text("Ke Downloader", maxLines = 1)
        }
      }
    }
  }
}

@Composable
private fun ScanQuickTipsCard() {
  Card(
    colors = CardDefaults.cardColors(containerColor = StudioSurface.copy(alpha = 0.85f)),
    shape = MaterialTheme.shapes.large,
    border = BorderStroke(1.dp, StudioOutline),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = "Cara Cepat Pakai PresetDrop",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text =
          "1. Di TikTok, ketuk Bagikan → Lainnya → PresetDrop (atau salin link video lalu tempel di atas). Aplikasi otomatis memeriksa caption, komentar, dan bio kreator.",
        style = MaterialTheme.typography.bodySmall,
        color = SlateMuted,
      )
      Text(
        text =
          "2. Jika TikTok membatasi komentar publik, salin komentar yang di-pin lalu gunakan panel Scan Teks Komentar atau tempel langsung di tab Downloader.",
        style = MaterialTheme.typography.bodySmall,
        color = SlateMuted,
      )
    }
  }
}
