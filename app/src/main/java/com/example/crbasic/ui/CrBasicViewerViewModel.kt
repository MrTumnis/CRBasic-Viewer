package com.example.crbasic.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.crbasic.data.CrBasicFileLoader
import com.example.crbasic.data.ViewerPreferencesRepository
import com.example.crbasic.data.ViewerSettings
import com.example.crbasic.domain.CrBasicParser
import com.example.crbasic.domain.CrBasicSamples
import com.example.crbasic.domain.CrBasicWiringExtractor
import com.example.crbasic.model.CrDocument
import com.example.crbasic.model.CrToken
import com.example.crbasic.model.FoldBlockType
import com.example.crbasic.model.InspectedCallSite
import com.example.crbasic.model.RecentFileEntry
import com.example.crbasic.model.SearchMatch
import com.example.crbasic.model.ThemeMode
import com.example.crbasic.model.WiringMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ViewerUiState(
  val settings: ViewerSettings = ViewerSettings(),
  val activeDocument: CrDocument? = null,
  val isLoading: Boolean = false,
  val errorMessage: String? = null,
  val collapsedStartLines: Set<Int> = emptySet(),
  val visibleLineIndices: List<Int> = emptyList(),
  val isSearchVisible: Boolean = false,
  val searchQuery: String = "",
  val searchMatches: List<SearchMatch> = emptyList(),
  val activeMatchIndex: Int = -1,
  val highlightedLineIndex: Int? = null,
  val inspectedCallSite: InspectedCallSite? = null,
  val showOutlineSheet: Boolean = false,
  val showJumpLineDialog: Boolean = false,
  val wiringMap: WiringMap? = null,
  val showWiringMap: Boolean = false
)

class CrBasicViewerViewModel(application: Application) : AndroidViewModel(application) {

  private val prefsRepo = ViewerPreferencesRepository(application)
  private val fileLoader = CrBasicFileLoader(application)

  private val _uiState = MutableStateFlow(ViewerUiState())
  val uiState: StateFlow<ViewerUiState> = _uiState.asStateFlow()

  private val _scrollToVisibleIndex = MutableSharedFlow<Int>(extraBufferCapacity = 4)
  val scrollToVisibleIndex: SharedFlow<Int> = _scrollToVisibleIndex.asSharedFlow()

  init {
    viewModelScope.launch {
      prefsRepo.settingsFlow.collect { settings ->
        _uiState.update { it.copy(settings = settings) }
      }
    }
  }

  fun openSample(sampleId: String) {
    val sample = CrBasicSamples.findById(sampleId) ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true, errorMessage = null) }
      val (doc, wiring) = withContext(Dispatchers.Default) {
        val parsed = CrBasicParser.parseDocument(
          title = sample.fileName,
          rawContent = sample.content,
          sourceUri = null,
          isSample = true
        )
        parsed to CrBasicWiringExtractor.extract(parsed)
      }
      setLoadedDocument(doc, wiring)
    }
  }

  fun openUri(uri: Uri) {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true, errorMessage = null) }
      val loadResult = fileLoader.readUri(uri)
      loadResult.fold(
        onSuccess = { loaded ->
          val (doc, wiring) = withContext(Dispatchers.Default) {
            val parsed = CrBasicParser.parseDocument(
              title = loaded.fileName,
              rawContent = loaded.text,
              sourceUri = loaded.uriString,
              isSample = false
            )
            parsed to CrBasicWiringExtractor.extract(parsed)
          }
          prefsRepo.recordRecentFile(
            RecentFileEntry(
              uriString = loaded.uriString,
              fileName = loaded.fileName,
              loggerType = doc.loggerType,
              lastOpenedEpochMs = System.currentTimeMillis(),
              lineCount = doc.lines.size
            )
          )
          setLoadedDocument(doc, wiring)
        },
        onFailure = {
          _uiState.update {
            it.copy(
              isLoading = false,
              errorMessage = "Could not open file. It may have been moved or permission expired."
            )
          }
        }
      )
    }
  }

  fun openRecent(entry: RecentFileEntry) {
    openUri(Uri.parse(entry.uriString))
  }

  fun removeRecent(uriString: String) {
    viewModelScope.launch {
      prefsRepo.removeRecentFile(uriString)
    }
  }

  fun closeDocument() {
    _uiState.update {
      it.copy(
        activeDocument = null,
        collapsedStartLines = emptySet(),
        visibleLineIndices = emptyList(),
        isSearchVisible = false,
        searchQuery = "",
        searchMatches = emptyList(),
        activeMatchIndex = -1,
        highlightedLineIndex = null,
        inspectedCallSite = null,
        showOutlineSheet = false,
        showJumpLineDialog = false,
        wiringMap = null,
        showWiringMap = false
      )
    }
  }

  fun toggleFold(startLine: Int) {
    val state = _uiState.value
    val doc = state.activeDocument ?: return
    if (!doc.foldByStartLine.containsKey(startLine)) return
    val nextCollapsed = state.collapsedStartLines.toMutableSet().apply {
      if (contains(startLine)) remove(startLine) else add(startLine)
    }
    val visible = computeVisibleLines(doc, nextCollapsed)
    _uiState.update {
      it.copy(
        collapsedStartLines = nextCollapsed,
        visibleLineIndices = visible
      )
    }
  }

  fun foldAll() {
    val doc = _uiState.value.activeDocument ?: return
    val foldTargets = doc.foldRegions
      .filter { it.blockType != FoldBlockType.PROGRAM }
      .map { it.startLine }
      .toSet()
    val visible = computeVisibleLines(doc, foldTargets)
    _uiState.update {
      it.copy(
        collapsedStartLines = foldTargets,
        visibleLineIndices = visible
      )
    }
  }

  fun unfoldAll() {
    val doc = _uiState.value.activeDocument ?: return
    val visible = computeVisibleLines(doc, emptySet())
    _uiState.update {
      it.copy(
        collapsedStartLines = emptySet(),
        visibleLineIndices = visible
      )
    }
  }

  fun jumpToLine(lineIndex: Int) {
    val state = _uiState.value
    val doc = state.activeDocument ?: return
    val clamped = lineIndex.coerceIn(0, doc.lines.lastIndex)

    // Unfold any collapsed region enclosing the target line
    val updatedCollapsed = state.collapsedStartLines.filterNot { startLine ->
      val region = doc.foldByStartLine[startLine] ?: return@filterNot false
      clamped in (region.startLine + 1)..region.endLine
    }.toSet()

    val visible = computeVisibleLines(doc, updatedCollapsed)
    val visibleIdx = visible.indexOf(clamped).coerceAtLeast(0)

    _uiState.update {
      it.copy(
        collapsedStartLines = updatedCollapsed,
        visibleLineIndices = visible,
        highlightedLineIndex = clamped,
        showOutlineSheet = false,
        showJumpLineDialog = false,
        showWiringMap = false
      )
    }
    _scrollToVisibleIndex.tryEmit(visibleIdx)
  }

  fun inspectToken(lineIndex: Int, token: CrToken) {
    val doc = _uiState.value.activeDocument ?: return
    val inspected = CrBasicParser.inspectSymbolAt(doc, lineIndex, token) ?: return
    _uiState.update {
      it.copy(
        inspectedCallSite = inspected,
        highlightedLineIndex = lineIndex
      )
    }
  }

  fun dismissInspector() {
    _uiState.update { it.copy(inspectedCallSite = null) }
  }

  fun setOutlineSheetVisible(visible: Boolean) {
    _uiState.update { it.copy(showOutlineSheet = visible) }
  }

  fun setWiringMapVisible(visible: Boolean) {
    _uiState.update { it.copy(showWiringMap = visible) }
  }

  fun setJumpLineDialogVisible(visible: Boolean) {
    _uiState.update { it.copy(showJumpLineDialog = visible) }
  }

  fun toggleSearch() {
    val currentlyVisible = _uiState.value.isSearchVisible
    if (currentlyVisible) {
      _uiState.update {
        it.copy(
          isSearchVisible = false,
          searchQuery = "",
          searchMatches = emptyList(),
          activeMatchIndex = -1
        )
      }
    } else {
      _uiState.update { it.copy(isSearchVisible = true) }
    }
  }

  fun updateSearchQuery(query: String) {
    val doc = _uiState.value.activeDocument ?: return
    val matches = CrBasicParser.findSearchMatches(doc, query)
    val activeIdx = if (matches.isNotEmpty()) 0 else -1
    _uiState.update {
      it.copy(
        searchQuery = query,
        searchMatches = matches,
        activeMatchIndex = activeIdx
      )
    }
    if (activeIdx >= 0) {
      jumpToLine(matches[activeIdx].lineIndex)
    }
  }

  fun stepSearchMatch(delta: Int) {
    val state = _uiState.value
    if (state.searchMatches.isEmpty()) return
    val size = state.searchMatches.size
    val current = if (state.activeMatchIndex < 0) 0 else state.activeMatchIndex
    val next = ((current + delta) % size + size) % size
    _uiState.update { it.copy(activeMatchIndex = next) }
    jumpToLine(state.searchMatches[next].lineIndex)
  }

  fun toggleTheme() {
    val next = if (_uiState.value.settings.themeMode == ThemeMode.DARK_IDE) {
      ThemeMode.LIGHT_FIELD
    } else {
      ThemeMode.DARK_IDE
    }
    viewModelScope.launch { prefsRepo.setThemeMode(next) }
  }

  fun adjustFontSize(delta: Int) {
    val next = (_uiState.value.settings.fontSizeSp + delta).coerceIn(10, 20)
    viewModelScope.launch { prefsRepo.setFontSizeSp(next) }
  }

  fun toggleWordWrap() {
    val next = !_uiState.value.settings.wordWrap
    viewModelScope.launch { prefsRepo.setWordWrap(next) }
  }

  fun dismissTapHint() {
    viewModelScope.launch { prefsRepo.dismissTapHint() }
  }

  fun clearError() {
    _uiState.update { it.copy(errorMessage = null) }
  }

  private fun setLoadedDocument(doc: CrDocument, wiringMap: WiringMap) {
    val visible = computeVisibleLines(doc, emptySet())
    _uiState.update {
      it.copy(
        activeDocument = doc,
        isLoading = false,
        errorMessage = null,
        collapsedStartLines = emptySet(),
        visibleLineIndices = visible,
        isSearchVisible = false,
        searchQuery = "",
        searchMatches = emptyList(),
        activeMatchIndex = -1,
        highlightedLineIndex = null,
        inspectedCallSite = null,
        showOutlineSheet = false,
        wiringMap = wiringMap,
        showWiringMap = false
      )
    }
  }

  companion object {
    fun computeVisibleLines(doc: CrDocument, collapsedStarts: Set<Int>): List<Int> {
      if (collapsedStarts.isEmpty()) {
        return doc.lines.indices.toList()
      }
      val visible = ArrayList<Int>(doc.lines.size)
      var i = 0
      while (i < doc.lines.size) {
        visible.add(i)
        val region = if (collapsedStarts.contains(i)) doc.foldByStartLine[i] else null
        if (region != null && region.endLine > i) {
          i = region.endLine + 1
        } else {
          i++
        }
      }
      return visible
    }
  }
}
