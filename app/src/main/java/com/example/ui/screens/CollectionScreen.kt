package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PresetEntity
import com.example.data.model.PresetLinkType
import com.example.ui.CollectionFilter
import com.example.ui.components.LinkTypeBadge
import com.example.ui.components.PresetIntentHelper
import com.example.ui.components.formatFileSize
import com.example.ui.theme.ElectricMint
import com.example.ui.theme.ElectricMintContainer
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.OnElectricMint
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionScreen(
  presets: List<PresetEntity>,
  searchQuery: String,
  selectedFilter: CollectionFilter,
  selectedPresetForSheet: PresetEntity?,
  onSearchQueryChanged: (String) -> Unit,
  onSelectFilter: (CollectionFilter) -> Unit,
  onOpenPresetDetail: (PresetEntity) -> Unit,
  onClosePresetDetail: () -> Unit,
  onToggleFavorite: (PresetEntity) -> Unit,
  onExportToDownloads: (PresetEntity) -> Unit,
  onDeletePreset: (PresetEntity) -> Unit,
  onGoToScan: () -> Unit,
  onGoToDownloader: () -> Unit,
  onNotify: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxSize()) {
      Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "Koleksi Lokal",
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "${presets.size} preset tersimpan di perangkat",
              style = MaterialTheme.typography.bodySmall,
              color = SlateMuted,
            )
          }
          Surface(
            color = ElectricMintContainer,
            shape = RoundedCornerShape(12.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Bookmark,
                contentDescription = null,
                tint = ElectricMint,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "Offline",
                style = MaterialTheme.typography.labelSmall,
                color = ElectricMint,
              )
            }
          }
        }

        OutlinedTextField(
          value = searchQuery,
          onValueChange = onSearchQueryChanged,
          modifier = Modifier.fillMaxWidth().testTag("collection_search_input"),
          placeholder = { Text("Cari nama preset atau @kreator...") },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = null,
              tint = SlateMuted,
            )
          },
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

        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CollectionFilter.entries.forEach { filter ->
            val selected = filter == selectedFilter
            FilterChip(
              selected = selected,
              onClick = { onSelectFilter(filter) },
              label = { Text(filter.label) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = ElectricMintContainer,
                  selectedLabelColor = ElectricMint,
                  containerColor = StudioSurface,
                  labelColor = SlateMuted,
                ),
              border =
                FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = selected,
                  borderColor = StudioOutline,
                  selectedBorderColor = ElectricMint.copy(alpha = 0.5f),
                ),
            )
          }
        }
      }

      if (presets.isEmpty()) {
        EmptyCollectionView(
          hasQuery = searchQuery.isNotBlank() || selectedFilter != CollectionFilter.ALL,
          onGoToScan = onGoToScan,
          onGoToDownloader = onGoToDownloader,
          modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(presets, key = { it.id }) { preset ->
            SavedPresetCard(
              preset = preset,
              onClick = { onOpenPresetDetail(preset) },
              onToggleFavorite = { onToggleFavorite(preset) },
            )
          }
        }
      }
    }
  }

  if (selectedPresetForSheet != null) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = onClosePresetDetail,
      sheetState = sheetState,
      containerColor = StudioSurface,
      contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
      PresetDetailSheetContent(
        preset = selectedPresetForSheet,
        onOpenInAlightMotion = {
          val opened =
            if (!selectedPresetForSheet.localFilePath.isNullOrBlank()) {
              PresetIntentHelper.shareOrOpenXmlFile(
                context = context,
                localFilePath = selectedPresetForSheet.localFilePath,
                title = selectedPresetForSheet.title,
              )
            } else {
              PresetIntentHelper.openPresetUrl(context, selectedPresetForSheet.presetUrl)
            }
          if (!opened) {
            onNotify("Tidak dapat membuka preset di aplikasi lain")
          }
        },
        onExportToDownloads = { onExportToDownloads(selectedPresetForSheet) },
        onCopyUrl = {
          PresetIntentHelper.copyToClipboard(
            context,
            "Preset URL",
            selectedPresetForSheet.presetUrl,
          )
          onNotify("Link preset disalin")
        },
        onDelete = { onDeletePreset(selectedPresetForSheet) },
      )
    }
  }
}

@Composable
private fun SavedPresetCard(
  preset: PresetEntity,
  onClick: () -> Unit,
  onToggleFavorite: () -> Unit,
) {
  val type = PresetLinkType.fromString(preset.linkType)

  Card(
    onClick = onClick,
    colors = CardDefaults.cardColors(containerColor = StudioSurfaceElevated),
    shape = MaterialTheme.shapes.large,
    border = BorderStroke(1.dp, StudioOutline),
    modifier = Modifier.fillMaxWidth().testTag("saved_preset_card_${preset.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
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
          LinkTypeBadge(type = type)
          if (preset.fileSizeBytes > 0L) {
            Text(
              text = formatFileSize(preset.fileSizeBytes),
              style = MaterialTheme.typography.labelSmall,
              color = SlateMuted,
            )
          }
        }
        IconButton(
          onClick = onToggleFavorite,
          modifier = Modifier.size(48.dp).testTag("favorite_preset_button_${preset.id}"),
        ) {
          Icon(
            imageVector = if (preset.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
            contentDescription = stringResource(R.string.cd_favorite),
            tint = if (preset.isFavorite) WarningAmber else SlateMuted,
          )
        }
      }

      Text(
        text = preset.title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = preset.creatorHandle,
          style = MaterialTheme.typography.bodySmall,
          color = ElectricMint,
        )
        Text(
          text = preset.xmlSummary,
          style = MaterialTheme.typography.labelSmall,
          color = SlateMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun EmptyCollectionView(
  hasQuery: Boolean,
  onGoToScan: () -> Unit,
  onGoToDownloader: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(
      imageVector = Icons.Rounded.FolderSpecial,
      contentDescription = null,
      tint = ElectricMint.copy(alpha = 0.7f),
      modifier = Modifier.size(56.dp),
    )
    Spacer(Modifier.height(12.dp))
    Text(
      text = if (hasQuery) "Preset tidak ditemukan" else "Koleksi Lokal Masih Kosong",
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onBackground,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text =
        if (hasQuery) {
          "Coba ubah kata kunci pencarian atau pilih filter lain."
        } else {
          "Pindai link TikTok atau tempel tautan preset XML di tab Downloader untuk menyimpannya di HP."
        },
      style = MaterialTheme.typography.bodySmall,
      color = SlateMuted,
      textAlign = TextAlign.Center,
    )
    if (!hasQuery) {
      Spacer(Modifier.height(18.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
          onClick = onGoToScan,
          modifier = Modifier.height(48.dp),
          shape = MaterialTheme.shapes.medium,
        ) {
          Text("Scan TikTok")
        }
        Button(
          onClick = onGoToDownloader,
          modifier = Modifier.height(48.dp),
          shape = MaterialTheme.shapes.medium,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = ElectricMint,
              contentColor = OnElectricMint,
            ),
        ) {
          Text("Buka Downloader")
        }
      }
    }
  }
}

@Composable
private fun PresetDetailSheetContent(
  preset: PresetEntity,
  onOpenInAlightMotion: () -> Unit,
  onExportToDownloads: () -> Unit,
  onCopyUrl: () -> Unit,
  onDelete: () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    LinkTypeBadge(type = PresetLinkType.fromString(preset.linkType))
    Text(
      text = preset.title,
      style = MaterialTheme.typography.headlineSmall,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = "${preset.creatorHandle} • ${preset.xmlSummary}",
      style = MaterialTheme.typography.bodySmall,
      color = ElectricMint,
    )

    Surface(
      color = StudioObsidian,
      shape = MaterialTheme.shapes.medium,
      border = BorderStroke(1.dp, StudioOutline),
    ) {
      Text(
        text = preset.presetUrl,
        style = MonoCodeStyle,
        color = SlateMuted,
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
      )
    }

    if (preset.xmlSnippet.isNotBlank()) {
      Surface(
        color = StudioObsidian,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, StudioOutline),
      ) {
        Text(
          text = preset.xmlSnippet,
          style = MonoCodeStyle,
          color = SlateMuted,
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          maxLines = 8,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Button(
      onClick = onOpenInAlightMotion,
      modifier = Modifier.fillMaxWidth().height(48.dp),
      shape = MaterialTheme.shapes.medium,
      colors =
        ButtonDefaults.buttonColors(
          containerColor = ElectricMint,
          contentColor = OnElectricMint,
        ),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
      Spacer(Modifier.width(8.dp))
      Text("Buka / Impor ke Alight Motion")
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (!preset.localFilePath.isNullOrBlank()) {
        OutlinedButton(
          onClick = onExportToDownloads,
          modifier = Modifier.weight(1f).height(48.dp),
          shape = MaterialTheme.shapes.medium,
        ) {
          Icon(
            imageVector = Icons.Rounded.FolderCopy,
            contentDescription = null,
            modifier = Modifier.size(17.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text("Downloads", maxLines = 1)
        }
      }

      OutlinedButton(
        onClick = onCopyUrl,
        modifier = Modifier.weight(1f).height(48.dp),
        shape = MaterialTheme.shapes.medium,
      ) {
        Icon(
          imageVector = Icons.Rounded.ContentCopy,
          contentDescription = null,
          modifier = Modifier.size(17.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text("Salin Link", maxLines = 1)
      }
    }

    OutlinedButton(
      onClick = onDelete,
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delete_preset_button"),
      shape = MaterialTheme.shapes.medium,
      border = BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.5f)),
    ) {
      Icon(
        imageVector = Icons.Rounded.DeleteOutline,
        contentDescription = stringResource(R.string.cd_delete_preset),
        tint = ErrorCrimson,
        modifier = Modifier.size(18.dp),
      )
      Spacer(Modifier.width(8.dp))
      Text("Hapus dari Penyimpanan Lokal", color = ErrorCrimson)
    }

    Spacer(Modifier.height(12.dp))
  }
}
