package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AppTab
import com.example.ui.PresetViewModel
import com.example.ui.components.studioAmbientBackground
import com.example.ui.screens.CollectionScreen
import com.example.ui.screens.DownloaderScreen
import com.example.ui.screens.ScanScreen
import com.example.ui.theme.ElectricMint
import com.example.ui.theme.ElectricMintContainer
import com.example.ui.theme.PresetDropTheme
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface

class MainActivity : ComponentActivity() {

  private val viewModel: PresetViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(StudioObsidian.toArgb()),
      navigationBarStyle = SystemBarStyle.dark(StudioSurface.toArgb()),
    )

    handleIntentIfShare(intent)

    setContent {
      PresetDropTheme {
        PresetDropApp(viewModel = viewModel)
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleIntentIfShare(intent)
  }

  private fun handleIntentIfShare(intent: Intent?) {
    if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
      val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
      if (!sharedText.isNullOrBlank()) {
        viewModel.handleIncomingShareText(sharedText)
      }
    }
  }
}

@Composable
fun PresetDropApp(viewModel: PresetViewModel) {
  val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
  val tikTokInput by viewModel.tikTokInput.collectAsStateWithLifecycle()
  val commentFallbackInput by viewModel.commentFallbackInput.collectAsStateWithLifecycle()
  val scanState by viewModel.scanState.collectAsStateWithLifecycle()

  val downloaderInput by viewModel.downloaderInput.collectAsStateWithLifecycle()
  val downloaderTitle by viewModel.downloaderTitleInput.collectAsStateWithLifecycle()
  val downloaderState by viewModel.downloaderState.collectAsStateWithLifecycle()

  val presets by viewModel.filteredPresets.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val selectedFilter by viewModel.collectionFilter.collectAsStateWithLifecycle()
  val selectedPresetForSheet by viewModel.selectedPresetForSheet.collectAsStateWithLifecycle()
  val totalSavedCount by viewModel.totalSavedCount.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(Unit) {
    viewModel.snackbarEvents.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  if (currentTab != AppTab.SCAN) {
    BackHandler {
      viewModel.selectTab(AppTab.SCAN)
    }
  }

  BoxWithConstraints(
    modifier = Modifier.fillMaxSize().studioAmbientBackground()
  ) {
    val useNavRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!useNavRail) {
          PresetDropBottomBar(
            currentTab = currentTab,
            savedCount = totalSavedCount,
            onSelectTab = viewModel::selectTab,
          )
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useNavRail) {
          PresetDropNavRail(
            currentTab = currentTab,
            savedCount = totalSavedCount,
            onSelectTab = viewModel::selectTab,
          )
        }

        val contentModifier = Modifier.weight(1f).fillMaxHeight()
        when (currentTab) {
          AppTab.SCAN ->
            ScanScreen(
              tikTokInput = tikTokInput,
              commentFallbackInput = commentFallbackInput,
              scanState = scanState,
              onTikTokInputChanged = viewModel::updateTikTokInput,
              onCommentFallbackChanged = viewModel::updateCommentFallbackInput,
              onClearInput = viewModel::clearTikTokInput,
              onScanClick = viewModel::scanTikTokLink,
              onScanCommentOnly = viewModel::scanCommentTextOnly,
              onSendToDownloader = viewModel::sendLinkToDownloader,
              onOpenDownloaderFallback = viewModel::openDownloaderTabWithFallback,
              onNotify = viewModel::showMessage,
              modifier = contentModifier,
            )

          AppTab.DOWNLOADER ->
            DownloaderScreen(
              downloaderInput = downloaderInput,
              titleInput = downloaderTitle,
              downloaderState = downloaderState,
              onInputChanged = viewModel::updateDownloaderInput,
              onTitleChanged = viewModel::updateDownloaderTitleInput,
              onClearInput = viewModel::clearDownloaderInput,
              onDownloadClick = viewModel::startDownload,
              onSaveToCollection = viewModel::saveDraftToCollection,
              onExportToDownloads = { draft ->
                viewModel.exportFileToDownloads(draft.localFilePath, draft.fileName)
              },
              onGoToCollection = { viewModel.selectTab(AppTab.COLLECTION) },
              onNotify = viewModel::showMessage,
              modifier = contentModifier,
            )

          AppTab.COLLECTION ->
            CollectionScreen(
              presets = presets,
              searchQuery = searchQuery,
              selectedFilter = selectedFilter,
              selectedPresetForSheet = selectedPresetForSheet,
              onSearchQueryChanged = viewModel::updateSearchQuery,
              onSelectFilter = viewModel::selectCollectionFilter,
              onOpenPresetDetail = viewModel::openPresetDetail,
              onClosePresetDetail = viewModel::closePresetDetail,
              onToggleFavorite = viewModel::toggleFavorite,
              onExportToDownloads = { preset ->
                viewModel.exportFileToDownloads(preset.localFilePath, preset.fileName)
              },
              onDeletePreset = viewModel::deletePreset,
              onGoToScan = { viewModel.selectTab(AppTab.SCAN) },
              onGoToDownloader = { viewModel.selectTab(AppTab.DOWNLOADER) },
              onNotify = viewModel::showMessage,
              modifier = contentModifier,
            )
        }
      }
    }
  }
}

@Composable
private fun PresetDropBottomBar(
  currentTab: AppTab,
  savedCount: Int,
  onSelectTab: (AppTab) -> Unit,
) {
  NavigationBar(
    containerColor = StudioSurface,
    windowInsets = WindowInsets.navigationBars,
  ) {
    AppTab.entries.forEach { tab ->
      val selected = tab == currentTab
      val label =
        when (tab) {
          AppTab.SCAN -> stringResource(R.string.tab_scan)
          AppTab.DOWNLOADER -> stringResource(R.string.tab_downloader)
          AppTab.COLLECTION -> stringResource(R.string.tab_collection)
        }
      val icon =
        when (tab) {
          AppTab.SCAN ->
            if (selected) Icons.Rounded.QrCodeScanner else Icons.Outlined.QrCodeScanner
          AppTab.DOWNLOADER ->
            if (selected) Icons.Rounded.DownloadForOffline else Icons.Outlined.DownloadForOffline
          AppTab.COLLECTION ->
            if (selected) Icons.Rounded.Bookmarks else Icons.Outlined.Bookmarks
        }

      NavigationBarItem(
        selected = selected,
        onClick = { onSelectTab(tab) },
        modifier = Modifier.testTag("nav_tab_${tab.route}"),
        icon = {
          if (tab == AppTab.COLLECTION && savedCount > 0) {
            BadgedBox(badge = { Badge { Text(savedCount.toString()) } }) {
              Icon(imageVector = icon, contentDescription = label)
            }
          } else {
            Icon(imageVector = icon, contentDescription = label)
          }
        },
        label = { Text(label) },
        colors =
          NavigationBarItemDefaults.colors(
            selectedIconColor = ElectricMint,
            selectedTextColor = ElectricMint,
            indicatorColor = ElectricMintContainer,
            unselectedIconColor = SlateMuted,
            unselectedTextColor = SlateMuted,
          ),
      )
    }
  }
}

@Composable
private fun PresetDropNavRail(
  currentTab: AppTab,
  savedCount: Int,
  onSelectTab: (AppTab) -> Unit,
) {
  NavigationRail(containerColor = StudioSurface) {
    AppTab.entries.forEach { tab ->
      val selected = tab == currentTab
      val label =
        when (tab) {
          AppTab.SCAN -> stringResource(R.string.tab_scan)
          AppTab.DOWNLOADER -> stringResource(R.string.tab_downloader)
          AppTab.COLLECTION -> stringResource(R.string.tab_collection)
        }
      val icon =
        when (tab) {
          AppTab.SCAN ->
            if (selected) Icons.Rounded.QrCodeScanner else Icons.Outlined.QrCodeScanner
          AppTab.DOWNLOADER ->
            if (selected) Icons.Rounded.DownloadForOffline else Icons.Outlined.DownloadForOffline
          AppTab.COLLECTION ->
            if (selected) Icons.Rounded.Bookmarks else Icons.Outlined.Bookmarks
        }

      NavigationRailItem(
        selected = selected,
        onClick = { onSelectTab(tab) },
        icon = {
          if (tab == AppTab.COLLECTION && savedCount > 0) {
            BadgedBox(badge = { Badge { Text(savedCount.toString()) } }) {
              Icon(imageVector = icon, contentDescription = label)
            }
          } else {
            Icon(imageVector = icon, contentDescription = label)
          }
        },
        label = { Text(label) },
        colors =
          NavigationRailItemDefaults.colors(
            selectedIconColor = ElectricMint,
            selectedTextColor = ElectricMint,
            indicatorColor = ElectricMintContainer,
            unselectedIconColor = SlateMuted,
            unselectedTextColor = SlateMuted,
          ),
      )
    }
  }
}
