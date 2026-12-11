package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DownloadedPresetDraft
import com.example.data.model.PresetLinkType
import com.example.ui.DownloaderUiState
import com.example.ui.components.LinkTypeBadge
import com.example.ui.components.PresetIntentHelper
import com.example.ui.components.formatFileSize
import com.example.ui.theme.ElectricMint
import com.example.ui.theme.ElectricMintContainer
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.NeonCoralContainer
import com.example.ui.theme.OnElectricMint
import com.example.ui.theme.OnNeonCoral
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceHighest
import com.example.ui.theme.SuccessEmerald

@Composable
fun DownloaderScreen(
  downloaderInput: String,
  titleInput: String,
  downloaderState: DownloaderUiState,
  onInputChanged: (String) -> Unit,
  onTitleChanged: (String) -> Unit,
  onClearInput: () -> Unit,
  onDownloadClick: () -> Unit,
  onSaveToCollection: (DownloadedPresetDraft) -> Unit,
  onExportToDownloads: (DownloadedPresetDraft) -> Unit,
  onGoToCollection: () -> Unit,
  onNotify: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val keyboard = LocalSoftwareKeyboardController.current

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Preset Downloader",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text =
              "Tempel tautan preset XML, Google Drive, MediaFire, atau alight.link untuk diunduh dan disimpan secara lokal.",
            style = MaterialTheme.typography.bodySmall,
            color = SlateMuted,
          )
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PresetLinkType.entries
            .filter { it != PresetLinkType.OTHER }
            .forEach { type -> LinkTypeBadge(type = type) }
        }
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
            Text(
              text = "Tempel Link Preset",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedTextField(
              value = downloaderInput,
              onValueChange = onInputChanged,
              modifier = Modifier.fillMaxWidth().testTag("downloader_url_input"),
              placeholder = {
                Text(
                  text = "https://drive.google.com/... atau https://alight.link/...",
                  style = MonoCodeStyle,
                  color = SlateMuted,
                )
              },
              textStyle = MonoCodeStyle.copy(color = MaterialTheme.colorScheme.onSurface),
              minLines = 2,
              maxLines = 3,
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
              keyboardActions =
                KeyboardActions(
                  onDone = {
                    keyboard?.hide()
                    onDownloadClick()
                  }
                ),
              trailingIcon = {
                if (downloaderInput.isNotEmpty()) {
                  IconButton(
                    onClick = onClearInput,
                    modifier = Modifier.testTag("clear_downloader_input_button"),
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
                    onInputChanged(clip)
                    onNotify("Link preset ditempel")
                  } else {
                    onNotify("Clipboard kosong")
                  }
                },
                modifier = Modifier.weight(1f).height(48.dp).testTag("paste_downloader_button"),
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
                  onDownloadClick()
                },
                enabled = downloaderState !is DownloaderUiState.Processing,
                modifier = Modifier.weight(1.4f).height(48.dp).testTag("download_preset_button"),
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
                Text("Ambil & Download", style = MaterialTheme.typography.labelLarge)
              }
            }
          }
        }
      }

      item {
        AnimatedVisibility(
          visible = downloaderState is DownloaderUiState.Processing,
          enter = fadeIn(),
          exit = fadeOut(),
        ) {
          val state = downloaderState as? DownloaderUiState.Processing
          if (state != null) {
            Card(
              colors = CardDefaults.cardColors(containerColor = StudioSurfaceElevated),
              shape = MaterialTheme.shapes.large,
              border = BorderStroke(1.dp, ElectricMint.copy(alpha = 0.4f)),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = state.statusLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  if (state.bytesRead > 0L) {
                    val sizeText =
                      if (state.totalBytes > 0L) {
                        "${formatFileSize(state.bytesRead)} / ${formatFileSize(state.totalBytes)}"
                      } else {
                        formatFileSize(state.bytesRead)
                      }
                    Text(
                      text = sizeText,
                      style = MaterialTheme.typography.labelSmall,
                      color = ElectricMint,
                    )
                  }
                }

                if (state.totalBytes > 0L) {
                  val progress = (state.bytesRead.toFloat() / state.totalBytes.toFloat()).coerceIn(0f, 1f)
                  LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = ElectricMint,
                    trackColor = StudioSurfaceHighest,
                  )
                } else {
                  LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = ElectricMint,
                    trackColor = StudioSurfaceHighest,
                  )
                }
              }
            }
          }
        }
      }

      if (downloaderState is DownloaderUiState.Error) {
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
                text = downloaderState.message,
                style = MaterialTheme.typography.bodyMedium,
                color = OnNeonCoral,
              )
            }
          }
        }
      }

      val activeDraft =
        when (downloaderState) {
          is DownloaderUiState.Ready -> downloaderState.draft
          is DownloaderUiState.Saved -> downloaderState.draft
          else -> null
        }

      if (activeDraft != null) {
        val isSaved = downloaderState is DownloaderUiState.Saved
        item {
          DownloadedDraftCard(
            draft = activeDraft,
            titleInput = titleInput,
            isSaved = isSaved,
            onTitleChanged = onTitleChanged,
            onSaveToCollection = { onSaveToCollection(activeDraft) },
            onExportToDownloads = { onExportToDownloads(activeDraft) },
            onOpenInAlightMotion = {
              val opened =
                if (!activeDraft.localFilePath.isNullOrBlank()) {
                  PresetIntentHelper.shareOrOpenXmlFile(
                    context = context,
                    localFilePath = activeDraft.localFilePath,
                    title = titleInput.ifBlank { activeDraft.suggestedTitle },
                  )
                } else {
                  PresetIntentHelper.openPresetUrl(context, activeDraft.resolvedDownloadUrl)
                }
              if (!opened) {
                onNotify("Tidak dapat membuka aplikasi Alight Motion")
              }
            },
            onGoToCollection = onGoToCollection,
          )
        }
      }
    }
  }
}

@Composable
private fun DownloadedDraftCard(
  draft: DownloadedPresetDraft,
  titleInput: String,
  isSaved: Boolean,
  onTitleChanged: (String) -> Unit,
  onSaveToCollection: () -> Unit,
  onExportToDownloads: () -> Unit,
  onOpenInAlightMotion: () -> Unit,
  onGoToCollection: () -> Unit,
) {
  var showXmlSnippet by rememberSaveable { mutableStateOf(false) }

  Card(
    colors = CardDefaults.cardColors(containerColor = StudioSurfaceElevated),
    shape = MaterialTheme.shapes.large,
    border =
      BorderStroke(
        1.dp,
        if (isSaved) SuccessEmerald.copy(alpha = 0.6f) else ElectricMint.copy(alpha = 0.45f),
      ),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = if (isSaved) SuccessEmerald else ElectricMint,
          )
          Text(
            text =
              if (isSaved) "Tersimpan di Koleksi Lokal"
              else if (draft.localFilePath != null) "File Siap Disimpan"
              else "Link Preset Terverifikasi",
            style = MaterialTheme.typography.titleSmall,
            color = if (isSaved) SuccessEmerald else ElectricMint,
          )
        }
        LinkTypeBadge(type = draft.linkType)
      }

      if (draft.fileName != null) {
        Surface(
          color = StudioObsidian,
          shape = MaterialTheme.shapes.small,
          border = BorderStroke(1.dp, StudioOutline),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "${draft.fileName} (${formatFileSize(draft.fileSizeBytes)})",
              style = MonoCodeStyle,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            draft.xmlMetadata?.let { meta ->
              Text(
                text = meta.toReadableSummary(),
                style = MaterialTheme.typography.labelSmall,
                color = ElectricMint,
              )
            }
          }
        }
      }

      OutlinedTextField(
        value = titleInput,
        onValueChange = onTitleChanged,
        modifier = Modifier.fillMaxWidth().testTag("preset_title_input"),
        label = { Text("Nama Preset di Koleksi") },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ElectricMint,
            unfocusedBorderColor = StudioOutline,
            focusedContainerColor = StudioSurface,
            unfocusedContainerColor = StudioSurface,
          ),
      )

      if (!draft.xmlMetadata?.rawSnippet.isNullOrBlank()) {
        OutlinedButton(
          onClick = { showXmlSnippet = !showXmlSnippet },
          modifier = Modifier.fillMaxWidth().height(48.dp),
          shape = MaterialTheme.shapes.medium,
          border = BorderStroke(1.dp, StudioOutline),
        ) {
          Icon(
            imageVector = Icons.Rounded.Code,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(if (showXmlSnippet) "Sembunyikan Pratinjau XML" else "Lihat Pratinjau XML")
        }

        AnimatedVisibility(visible = showXmlSnippet) {
          Surface(
            color = StudioObsidian,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, StudioOutline),
          ) {
            Text(
              text = draft.xmlMetadata?.rawSnippet.orEmpty(),
              style = MonoCodeStyle,
              color = SlateMuted,
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              maxLines = 12,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      if (!isSaved) {
        Button(
          onClick = onSaveToCollection,
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_to_collection_button"),
          shape = MaterialTheme.shapes.medium,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = ElectricMint,
              contentColor = OnElectricMint,
            ),
        ) {
          Icon(
            imageVector = Icons.Rounded.SaveAlt,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text("Simpan ke Koleksi Lokal", style = MaterialTheme.typography.labelLarge)
        }
      } else {
        Button(
          onClick = onGoToCollection,
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("view_in_collection_button"),
          shape = MaterialTheme.shapes.medium,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = ElectricMintContainer,
              contentColor = ElectricMint,
            ),
        ) {
          Icon(
            imageVector = Icons.Rounded.BookmarkAdded,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text("Buka di Tab Koleksi", style = MaterialTheme.typography.labelLarge)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (draft.localFilePath != null) {
          OutlinedButton(
            onClick = onExportToDownloads,
            modifier = Modifier.weight(1f).height(48.dp).testTag("export_downloads_button"),
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, StudioOutline),
          ) {
            Icon(
              imageVector = Icons.Rounded.FolderCopy,
              contentDescription = null,
              modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text("Downloads HP", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }

        OutlinedButton(
          onClick = onOpenInAlightMotion,
          modifier = Modifier.weight(1f).height(48.dp).testTag("open_alight_motion_button"),
          shape = MaterialTheme.shapes.medium,
          border = BorderStroke(1.dp, ElectricMint.copy(alpha = 0.5f)),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = null,
            tint = ElectricMint,
            modifier = Modifier.size(17.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text("Alight Motion", color = ElectricMint, maxLines = 1)
        }
      }
    }
  }
}
