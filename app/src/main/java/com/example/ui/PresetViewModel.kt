package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PresetDatabase
import com.example.data.local.PresetEntity
import com.example.data.model.DetectedPresetLink
import com.example.data.model.DownloadedPresetDraft
import com.example.data.model.PresetLinkType
import com.example.data.model.TikTokScanResult
import com.example.data.network.PresetDownloaderService
import com.example.data.network.PresetLinkParser
import com.example.data.network.TikTokScannerService
import com.example.data.repository.PresetRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val route: String) {
  SCAN("scan"),
  DOWNLOADER("downloader"),
  COLLECTION("collection"),
}

enum class CollectionFilter(val label: String) {
  ALL("Semua"),
  XML("File XML"),
  ALIGHT_LINK("Alight Link"),
  FAVORITES("Favorit"),
}

sealed interface ScanUiState {
  data object Idle : ScanUiState

  data class Scanning(val stepLabel: String) : ScanUiState

  data class Success(val result: TikTokScanResult) : ScanUiState

  data class Error(val message: String) : ScanUiState
}

sealed interface DownloaderUiState {
  data object Idle : DownloaderUiState

  data class Processing(
    val statusLabel: String,
    val bytesRead: Long = 0L,
    val totalBytes: Long = -1L,
  ) : DownloaderUiState

  data class Ready(val draft: DownloadedPresetDraft) : DownloaderUiState

  data class Saved(val draft: DownloadedPresetDraft) : DownloaderUiState

  data class Error(val message: String) : DownloaderUiState
}

class PresetViewModel(application: Application) : AndroidViewModel(application) {

  private val database = PresetDatabase.getInstance(application)
  private val repository = PresetRepository(database.presetDao(), application)
  private val tikTokScanner = TikTokScannerService()
  private val presetDownloader = PresetDownloaderService(repository.getPresetsDirectory())

  private val _currentTab = MutableStateFlow(AppTab.SCAN)
  val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

  private val _tikTokInput = MutableStateFlow("")
  val tikTokInput: StateFlow<String> = _tikTokInput.asStateFlow()

  private val _commentFallbackInput = MutableStateFlow("")
  val commentFallbackInput: StateFlow<String> = _commentFallbackInput.asStateFlow()

  private val _scanState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
  val scanState: StateFlow<ScanUiState> = _scanState.asStateFlow()

  private val _downloaderInput = MutableStateFlow("")
  val downloaderInput: StateFlow<String> = _downloaderInput.asStateFlow()

  private val _downloaderTitleInput = MutableStateFlow("")
  val downloaderTitleInput: StateFlow<String> = _downloaderTitleInput.asStateFlow()

  private val _downloaderState = MutableStateFlow<DownloaderUiState>(DownloaderUiState.Idle)
  val downloaderState: StateFlow<DownloaderUiState> = _downloaderState.asStateFlow()

  private var pendingCreatorHandle: String = "@kreator"
  private var pendingSourceTikTokUrl: String = ""
  private var pendingThumbnailUrl: String? = null

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _collectionFilter = MutableStateFlow(CollectionFilter.ALL)
  val collectionFilter: StateFlow<CollectionFilter> = _collectionFilter.asStateFlow()

  private val _selectedPresetForSheet = MutableStateFlow<PresetEntity?>(null)
  val selectedPresetForSheet: StateFlow<PresetEntity?> = _selectedPresetForSheet.asStateFlow()

  private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val snackbarEvents = _snackbarEvents.asSharedFlow()

  val totalSavedCount: StateFlow<Int> =
    repository.allPresets
      .combine(MutableStateFlow(Unit)) { list, _ -> list.size }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

  val filteredPresets: StateFlow<List<PresetEntity>> =
    combine(repository.allPresets, _searchQuery, _collectionFilter) { list, query, filter ->
        val q = query.trim().lowercase()
        list.filter { item ->
          val matchesFilter =
            when (filter) {
              CollectionFilter.ALL -> true
              CollectionFilter.XML ->
                item.linkType == PresetLinkType.XML_FILE.name || !item.localFilePath.isNullOrBlank()
              CollectionFilter.ALIGHT_LINK -> item.linkType == PresetLinkType.ALIGHT_LINK.name
              CollectionFilter.FAVORITES -> item.isFavorite
            }
          val matchesQuery =
            q.isBlank() ||
              item.title.lowercase().contains(q) ||
              item.creatorHandle.lowercase().contains(q) ||
              item.presetUrl.lowercase().contains(q)
          matchesFilter && matchesQuery
        }
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  fun selectTab(tab: AppTab) {
    _currentTab.value = tab
  }

  fun updateTikTokInput(value: String) {
    _tikTokInput.value = value
    if (_scanState.value is ScanUiState.Error) {
      _scanState.value = ScanUiState.Idle
    }
  }

  fun updateCommentFallbackInput(value: String) {
    _commentFallbackInput.value = value
  }

  fun clearTikTokInput() {
    _tikTokInput.value = ""
    _commentFallbackInput.value = ""
    _scanState.value = ScanUiState.Idle
  }

  fun handleIncomingShareText(sharedText: String) {
    val tikTokUrl = PresetLinkParser.extractTikTokUrl(sharedText)
    if (tikTokUrl != null) {
      _tikTokInput.value = tikTokUrl
      _currentTab.value = AppTab.SCAN
      scanTikTokLink()
    } else {
      val anyUrl = PresetLinkParser.extractAnyUrl(sharedText)
      if (anyUrl != null) {
        _downloaderInput.value = anyUrl
        _currentTab.value = AppTab.DOWNLOADER
        startDownload()
      }
    }
  }

  fun scanTikTokLink() {
    val input = _tikTokInput.value.trim()
    val commentText = _commentFallbackInput.value.trim()
    if (input.isBlank() && commentText.isNotBlank()) {
      scanCommentTextOnly(commentText)
      return
    }
    if (input.isBlank()) {
      _scanState.value = ScanUiState.Error("Tempel tautan video TikTok atau teks komentar terlebih dahulu.")
      return
    }
    viewModelScope.launch {
      _scanState.value = ScanUiState.Scanning("Memulai pemindaian...")
      val result =
        tikTokScanner.scanTikTokLink(
          rawInput = input,
          pastedCommentText = commentText,
          onStepChanged = { step -> _scanState.value = ScanUiState.Scanning(step) },
        )
      result
        .onSuccess { scanResult -> _scanState.value = ScanUiState.Success(scanResult) }
        .onFailure { err ->
          _scanState.value =
            ScanUiState.Error(err.message ?: "Gagal memindai tautan TikTok. Periksa koneksi.")
        }
    }
  }

  fun scanCommentTextOnly(overrideText: String? = null) {
    val text = (overrideText ?: _commentFallbackInput.value).trim()
    if (overrideText != null) {
      _commentFallbackInput.value = overrideText
    }
    if (text.isBlank()) {
      _scanState.value = ScanUiState.Error("Tempel teks komentar TikTok terlebih dahulu.")
      return
    }
    val result = tikTokScanner.scanRawCommentText(text)
    _scanState.value = ScanUiState.Success(result)
  }

  fun sendLinkToDownloader(link: DetectedPresetLink, scanResult: TikTokScanResult?) {
    _downloaderInput.value = link.url
    pendingCreatorHandle = scanResult?.creatorHandle ?: "@kreator"
    pendingSourceTikTokUrl = scanResult?.resolvedUrl ?: ""
    pendingThumbnailUrl = scanResult?.thumbnailUrl
    val rawTitle = scanResult?.title?.take(42)?.trim().orEmpty()
    _downloaderTitleInput.value = rawTitle
    _currentTab.value = AppTab.DOWNLOADER
    startDownload()
  }

  fun openDownloaderTabWithFallback(scanResult: TikTokScanResult?) {
    pendingCreatorHandle = scanResult?.creatorHandle ?: "@kreator"
    pendingSourceTikTokUrl = scanResult?.resolvedUrl ?: ""
    pendingThumbnailUrl = scanResult?.thumbnailUrl
    _downloaderTitleInput.value = scanResult?.title?.take(42)?.trim().orEmpty()
    _currentTab.value = AppTab.DOWNLOADER
  }

  fun updateDownloaderInput(value: String) {
    _downloaderInput.value = value
    if (_downloaderState.value is DownloaderUiState.Error) {
      _downloaderState.value = DownloaderUiState.Idle
    }
  }

  fun clearDownloaderInput() {
    _downloaderInput.value = ""
    _downloaderTitleInput.value = ""
    pendingCreatorHandle = "@kreator"
    pendingSourceTikTokUrl = ""
    pendingThumbnailUrl = null
    _downloaderState.value = DownloaderUiState.Idle
  }

  fun updateDownloaderTitleInput(value: String) {
    _downloaderTitleInput.value = value
  }

  fun startDownload() {
    val input = _downloaderInput.value.trim()
    if (input.isBlank()) {
      _downloaderState.value =
        DownloaderUiState.Error("Tempel tautan preset (XML, Drive, MediaFire, atau alight.link).")
      return
    }
    viewModelScope.launch {
      _downloaderState.value = DownloaderUiState.Processing("Memproses tautan preset...")
      val result =
        presetDownloader.processAndDownload(
          rawInputUrl = input,
          suggestedTitle = _downloaderTitleInput.value,
          creatorHandle = pendingCreatorHandle,
          sourceTikTokUrl = pendingSourceTikTokUrl,
          thumbnailUrl = pendingThumbnailUrl,
          onStatus = { status ->
            val current = _downloaderState.value
            val prevRead = (current as? DownloaderUiState.Processing)?.bytesRead ?: 0L
            val prevTotal = (current as? DownloaderUiState.Processing)?.totalBytes ?: -1L
            _downloaderState.value = DownloaderUiState.Processing(status, prevRead, prevTotal)
          },
          onProgress = { read, total ->
            _downloaderState.value =
              DownloaderUiState.Processing("Mengunduh file preset...", read, total)
          },
        )
      result
        .onSuccess { draft ->
          if (_downloaderTitleInput.value.isBlank()) {
            _downloaderTitleInput.value = draft.suggestedTitle
          }
          _downloaderState.value = DownloaderUiState.Ready(draft)
        }
        .onFailure { err ->
          _downloaderState.value =
            DownloaderUiState.Error(err.message ?: "Gagal mengunduh preset dari tautan ini.")
        }
    }
  }

  fun saveDraftToCollection(draft: DownloadedPresetDraft) {
    viewModelScope.launch {
      repository.saveDownloadedDraft(draft, _downloaderTitleInput.value)
      _downloaderState.value = DownloaderUiState.Saved(draft)
      _snackbarEvents.tryEmit("Preset disimpan ke Koleksi Lokal")
    }
  }

  fun exportFileToDownloads(localFilePath: String?, preferredName: String?) {
    if (localFilePath.isNullOrBlank()) {
      _snackbarEvents.tryEmit("Tidak ada file XML lokal untuk diekspor.")
      return
    }
    viewModelScope.launch {
      val name = preferredName?.ifBlank { "preset_alight_motion.xml" } ?: "preset_alight_motion.xml"
      repository
        .exportFileToDownloads(localFilePath, name)
        .onSuccess { savedPath ->
          _snackbarEvents.tryEmit("Tersimpan di $savedPath")
        }
        .onFailure { err ->
          _snackbarEvents.tryEmit(err.message ?: "Gagal mengekspor ke Downloads.")
        }
    }
  }

  fun updateSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun selectCollectionFilter(filter: CollectionFilter) {
    _collectionFilter.value = filter
  }

  fun openPresetDetail(preset: PresetEntity) {
    _selectedPresetForSheet.value = preset
  }

  fun closePresetDetail() {
    _selectedPresetForSheet.value = null
  }

  fun toggleFavorite(preset: PresetEntity) {
    viewModelScope.launch {
      repository.toggleFavorite(preset.id, preset.isFavorite)
      if (_selectedPresetForSheet.value?.id == preset.id) {
        _selectedPresetForSheet.value = preset.copy(isFavorite = !preset.isFavorite)
      }
    }
  }

  fun deletePreset(preset: PresetEntity) {
    viewModelScope.launch {
      repository.deletePreset(preset)
      if (_selectedPresetForSheet.value?.id == preset.id) {
        _selectedPresetForSheet.value = null
      }
      _snackbarEvents.tryEmit("Preset dihapus dari penyimpanan lokal")
    }
  }

  fun showMessage(message: String) {
    _snackbarEvents.tryEmit(message)
  }
}
