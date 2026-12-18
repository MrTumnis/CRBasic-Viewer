package com.example.crbasic.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.outlined.Cable
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UnfoldLess
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material.icons.outlined.WrapText
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.crbasic.model.CrDocument
import com.example.crbasic.model.CrToken
import com.example.crbasic.model.FoldRegion
import com.example.crbasic.model.SearchMatch
import com.example.crbasic.model.ThemeMode
import com.example.crbasic.ui.ViewerUiState
import com.example.crbasic.ui.components.LoggerBadge
import com.example.crbasic.ui.components.buildHighlightedLine
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSyntaxPalette
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodeInspectorScreen(
  document: CrDocument,
  uiState: ViewerUiState,
  scrollEvents: SharedFlow<Int>,
  onBack: () -> Unit,
  onToggleFold: (Int) -> Unit,
  onFoldAll: () -> Unit,
  onUnfoldAll: () -> Unit,
  onInspectToken: (Int, CrToken) -> Unit,
  onToggleSearch: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onStepSearchMatch: (Int) -> Unit,
  onToggleOutline: (Boolean) -> Unit,
  onOpenWiringMap: () -> Unit,
  onJumpToLine: (Int) -> Unit,
  onShowJumpLineDialog: (Boolean) -> Unit,
  onToggleTheme: () -> Unit,
  onAdjustFontSize: (Int) -> Unit,
  onToggleWordWrap: () -> Unit,
  onDismissTapHint: () -> Unit
) {
  BackHandler {
    when {
      uiState.showOutlineSheet -> onToggleOutline(false)
      uiState.isSearchVisible -> onToggleSearch()
      else -> onBack()
    }
  }

  val syntax = LocalSyntaxPalette.current
  val listState = rememberLazyListState()
  val hScrollState = rememberScrollState()
  val snackbarHostState = remember { SnackbarHostState() }
  val clipboard = LocalClipboardManager.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var menuExpanded by remember { mutableStateOf(false) }

  LaunchedEffect(scrollEvents) {
    scrollEvents.collect { visibleIdx ->
      if (visibleIdx >= 0) {
        listState.animateScrollToItem(visibleIdx)
      }
    }
  }

  val matchesByLine = remember(uiState.searchMatches) {
    uiState.searchMatches.groupBy { it.lineIndex }
  }
  val activeMatch = uiState.searchMatches.getOrNull(uiState.activeMatchIndex)

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = syntax.codeBackground,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      TopAppBar(
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("back_to_library_button")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.back_to_library_cd)
            )
          }
        },
        title = {
          Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
              LoggerBadge(loggerType = document.loggerType)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = document.title,
                style = MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMonoFamily,
                  fontSize = 14.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            Text(
              text = "${document.lines.size} lines • ${document.foldRegions.size} blocks • Read-only",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        },
        actions = {
          IconButton(
            onClick = onOpenWiringMap,
            modifier = Modifier.testTag("wiring_map_button")
          ) {
            Icon(
              imageVector = Icons.Outlined.Cable,
              contentDescription = stringResource(R.string.wiring_map_cd)
            )
          }
          IconButton(
            onClick = onToggleSearch,
            modifier = Modifier.testTag("search_toggle_button")
          ) {
            Icon(
              imageVector = Icons.Outlined.Search,
              contentDescription = stringResource(R.string.search_cd)
            )
          }
          IconButton(
            onClick = { onToggleOutline(!uiState.showOutlineSheet) },
            modifier = Modifier.testTag("outline_button")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.List,
              contentDescription = stringResource(R.string.outline_cd)
            )
          }
          IconButton(
            onClick = onToggleTheme,
            modifier = Modifier.testTag("theme_toggle_button")
          ) {
            Icon(
              imageVector = if (uiState.settings.themeMode == ThemeMode.DARK_IDE) {
                Icons.Outlined.LightMode
              } else {
                Icons.Outlined.DarkMode
              },
              contentDescription = stringResource(R.string.toggle_theme_cd)
            )
          }
          Box {
            IconButton(
              onClick = { menuExpanded = true },
              modifier = Modifier.testTag("more_options_button")
            ) {
              Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.more_options_cd)
              )
            }
            DropdownMenu(
              expanded = menuExpanded,
              onDismissRequest = { menuExpanded = false }
            ) {
              DropdownMenuItem(
                text = { Text(stringResource(R.string.wiring_map_menu_label)) },
                leadingIcon = { Icon(Icons.Outlined.Cable, contentDescription = null) },
                onClick = {
                  menuExpanded = false
                  onOpenWiringMap()
                }
              )
              HorizontalDivider()
              DropdownMenuItem(
                text = { Text(stringResource(R.string.fold_all_label)) },
                leadingIcon = { Icon(Icons.Outlined.UnfoldLess, contentDescription = null) },
                onClick = {
                  menuExpanded = false
                  onFoldAll()
                }
              )
              DropdownMenuItem(
                text = { Text(stringResource(R.string.unfold_all_label)) },
                leadingIcon = { Icon(Icons.Outlined.UnfoldMore, contentDescription = null) },
                onClick = {
                  menuExpanded = false
                  onUnfoldAll()
                }
              )
              DropdownMenuItem(
                text = {
                  Text(
                    "${stringResource(R.string.word_wrap_label)}: ${if (uiState.settings.wordWrap) "ON" else "OFF"}"
                  )
                },
                leadingIcon = { Icon(Icons.Outlined.WrapText, contentDescription = null) },
                onClick = {
                  menuExpanded = false
                  onToggleWordWrap()
                }
              )
              DropdownMenuItem(
                text = { Text(stringResource(R.string.jump_to_line_label)) },
                onClick = {
                  menuExpanded = false
                  onShowJumpLineDialog(true)
                }
              )
              DropdownMenuItem(
                text = {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    Text("${stringResource(R.string.font_size_label)}: ${uiState.settings.fontSizeSp}sp")
                  }
                },
                trailingIcon = {
                  Row {
                    IconButton(onClick = { onAdjustFontSize(-1) }) {
                      Icon(Icons.Rounded.Remove, contentDescription = "Decrease font size")
                    }
                    IconButton(onClick = { onAdjustFontSize(+1) }) {
                      Icon(Icons.Rounded.Add, contentDescription = "Increase font size")
                    }
                  }
                },
                onClick = {}
              )
              HorizontalDivider()
              DropdownMenuItem(
                text = { Text(stringResource(R.string.copy_full_script_label)) },
                leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                onClick = {
                  menuExpanded = false
                  clipboard.setText(AnnotatedString(document.lines.joinToString("\n")))
                  scope.launch {
                    snackbarHostState.showSnackbar(context.getString(R.string.copied_to_clipboard))
                  }
                }
              )
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.surface
        )
      )
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .navigationBarsPadding()
    ) {
      AnimatedVisibility(visible = uiState.isSearchVisible) {
        SearchToolbar(
          query = uiState.searchQuery,
          matchCount = uiState.searchMatches.size,
          activeIndex = uiState.activeMatchIndex,
          onQueryChange = onSearchQueryChange,
          onPrev = { onStepSearchMatch(-1) },
          onNext = { onStepSearchMatch(+1) },
          onClose = onToggleSearch
        )
      }

      AnimatedVisibility(visible = !uiState.settings.tapHintDismissed) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = stringResource(R.string.tap_hint_banner),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismissTapHint) {
              Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.dismiss_hint_cd),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp)
              )
            }
          }
        }
      }

      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val showDockedOutline = maxWidth >= 840.dp && uiState.showOutlineSheet

        Row(modifier = Modifier.fillMaxSize()) {
          CodeViewport(
            document = document,
            visibleLineIndices = uiState.visibleLineIndices,
            collapsedStartLines = uiState.collapsedStartLines,
            highlightedLineIndex = uiState.highlightedLineIndex,
            matchesByLine = matchesByLine,
            activeMatch = activeMatch,
            fontSizeSp = uiState.settings.fontSizeSp,
            wordWrap = uiState.settings.wordWrap,
            listState = listState,
            hScrollState = hScrollState,
            onToggleFold = onToggleFold,
            onInspectToken = onInspectToken,
            onCopyLine = { lineText ->
              clipboard.setText(AnnotatedString(lineText))
              scope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.copied_to_clipboard))
              }
            },
            modifier = Modifier.weight(1f)
          )

          if (showDockedOutline) {
            VerticalDivider(color = MaterialTheme.colorScheme.outline)
            DockedOutlinePane(
              items = document.outlineItems,
              onSelectItem = onJumpToLine,
              onClose = { onToggleOutline(false) },
              modifier = Modifier
                .width(290.dp)
                .fillMaxHeight()
            )
          }
        }

        if (maxWidth < 840.dp && uiState.showOutlineSheet) {
          OutlineBottomSheet(
            items = document.outlineItems,
            onSelectItem = onJumpToLine,
            onDismiss = { onToggleOutline(false) }
          )
        }
      }
    }
  }
}

@Composable
private fun SearchToolbar(
  query: String,
  matchCount: Int,
  activeIndex: Int,
  onQueryChange: (String) -> Unit,
  onPrev: () -> Unit,
  onNext: () -> Unit,
  onClose: () -> Unit
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant,
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Icon(
        imageVector = Icons.Outlined.Search,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp)
      )
      Spacer(modifier = Modifier.width(8.dp))
      Box(modifier = Modifier.weight(1f)) {
        if (query.isEmpty()) {
          Text(
            text = stringResource(R.string.search_placeholder),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        BasicTextField(
          value = query,
          onValueChange = onQueryChange,
          singleLine = true,
          textStyle = MaterialTheme.typography.bodyMedium.copy(
            color = MaterialTheme.colorScheme.onSurface,
            fontFamily = JetBrainsMonoFamily
          ),
          cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("search_input")
        )
      }
      if (query.isNotEmpty()) {
        Text(
          text = if (matchCount == 0) "0/0" else "${activeIndex + 1}/$matchCount",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 6.dp)
        )
      }
      IconButton(onClick = onPrev, enabled = matchCount > 0) {
        Icon(
          imageVector = Icons.Rounded.KeyboardArrowUp,
          contentDescription = stringResource(R.string.prev_match_cd)
        )
      }
      IconButton(onClick = onNext, enabled = matchCount > 0) {
        Icon(
          imageVector = Icons.Rounded.KeyboardArrowDown,
          contentDescription = stringResource(R.string.next_match_cd)
        )
      }
      IconButton(onClick = onClose) {
        Icon(
          imageVector = Icons.Outlined.Close,
          contentDescription = stringResource(R.string.close_search_cd)
        )
      }
    }
  }
}

@Composable
private fun CodeViewport(
  document: CrDocument,
  visibleLineIndices: List<Int>,
  collapsedStartLines: Set<Int>,
  highlightedLineIndex: Int?,
  matchesByLine: Map<Int, List<SearchMatch>>,
  activeMatch: SearchMatch?,
  fontSizeSp: Int,
  wordWrap: Boolean,
  listState: LazyListState,
  hScrollState: androidx.compose.foundation.ScrollState,
  onToggleFold: (Int) -> Unit,
  onInspectToken: (Int, CrToken) -> Unit,
  onCopyLine: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val syntax = LocalSyntaxPalette.current
  val maxDigits = document.lines.size.toString().length.coerceAtLeast(3)
  val gutterWidth = (maxDigits * 9 + 34).dp
  val lineHeightSp = (fontSizeSp * 1.48f).sp

  LazyColumn(
    state = listState,
    modifier = modifier
      .fillMaxHeight()
      .background(syntax.codeBackground),
    contentPadding = PaddingValues(vertical = 8.dp)
  ) {
    items(
      items = visibleLineIndices,
      key = { it }
    ) { lineIdx ->
      val lineText = document.lines[lineIdx]
      val tokens = document.lineTokens[lineIdx]
      val foldRegion = document.foldByStartLine[lineIdx]
      val isCollapsed = foldRegion != null && collapsedStartLines.contains(lineIdx)
      val isHighlighted = highlightedLineIndex == lineIdx
      val lineMatches = matchesByLine[lineIdx].orEmpty()

      CodeLineRow(
        lineIndex = lineIdx,
        lineText = lineText,
        tokens = tokens,
        foldRegion = foldRegion,
        isCollapsed = isCollapsed,
        isHighlighted = isHighlighted,
        lineMatches = lineMatches,
        activeMatch = activeMatch,
        gutterWidth = gutterWidth,
        fontSizeSp = fontSizeSp,
        lineHeightSp = lineHeightSp,
        wordWrap = wordWrap,
        hScrollState = hScrollState,
        onToggleFold = { onToggleFold(lineIdx) },
        onInspectToken = { token -> onInspectToken(lineIdx, token) },
        onCopyLine = { onCopyLine(lineText) }
      )
    }
  }
}

@Composable
private fun CodeLineRow(
  lineIndex: Int,
  lineText: String,
  tokens: List<CrToken>,
  foldRegion: FoldRegion?,
  isCollapsed: Boolean,
  isHighlighted: Boolean,
  lineMatches: List<SearchMatch>,
  activeMatch: SearchMatch?,
  gutterWidth: androidx.compose.ui.unit.Dp,
  fontSizeSp: Int,
  lineHeightSp: androidx.compose.ui.unit.TextUnit,
  wordWrap: Boolean,
  hScrollState: androidx.compose.foundation.ScrollState,
  onToggleFold: () -> Unit,
  onInspectToken: (CrToken) -> Unit,
  onCopyLine: () -> Unit
) {
  val syntax = LocalSyntaxPalette.current
  val rowBg = if (isHighlighted) syntax.activeLineBackground else Color.Transparent

  val annotated = remember(lineText, tokens, syntax, lineMatches, activeMatch) {
    buildHighlightedLine(
      lineText = lineText,
      tokens = tokens,
      syntax = syntax,
      lineMatches = lineMatches,
      activeMatch = activeMatch
    )
  }

  var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(IntrinsicSize.Min)
      .background(rowBg),
    verticalAlignment = Alignment.Top
  ) {
    // Sticky Line-Number & Fold Chevron Gutter
    Row(
      modifier = Modifier
        .width(gutterWidth)
        .fillMaxHeight()
        .background(syntax.gutterBackground)
        .then(
          if (foldRegion != null) {
            Modifier
              .clickable(onClick = onToggleFold)
              .testTag("fold_toggle_${lineIndex + 1}")
          } else {
            Modifier
          }
        )
        .padding(start = 6.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.End
    ) {
      Text(
        text = (lineIndex + 1).toString(),
        style = TextStyle(
          fontFamily = JetBrainsMonoFamily,
          fontSize = (fontSizeSp - 1).coerceAtLeast(10).sp,
          lineHeight = lineHeightSp,
          fontFeatureSettings = "tnum",
          color = if (isHighlighted) MaterialTheme.colorScheme.primary else syntax.lineNumber
        ),
        textAlign = TextAlign.End,
        maxLines = 1,
        modifier = Modifier.weight(1f)
      )
      Box(
        modifier = Modifier.width(20.dp),
        contentAlignment = Alignment.Center
      ) {
        if (foldRegion != null) {
          Icon(
            imageVector = if (isCollapsed) {
              Icons.Rounded.KeyboardArrowRight
            } else {
              Icons.Rounded.KeyboardArrowDown
            },
            contentDescription = if (isCollapsed) {
              stringResource(R.string.unfold_block_cd)
            } else {
              stringResource(R.string.fold_block_cd)
            },
            tint = if (isCollapsed) syntax.foldBadgeText else syntax.lineNumber,
            modifier = Modifier.size(16.dp)
          )
        }
      }
    }

    Box(
      modifier = Modifier
        .width(1.dp)
        .fillMaxHeight()
        .background(syntax.gutterDivider)
    )

    // Syntax-highlighted Code Cell
    val codeCellModifier = if (wordWrap) {
      Modifier.weight(1f)
    } else {
      Modifier
        .weight(1f)
        .horizontalScroll(hScrollState)
    }

    Row(
      modifier = codeCellModifier
        .padding(horizontal = 10.dp, vertical = 3.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = if (annotated.isEmpty()) AnnotatedString(" ") else annotated,
        style = TextStyle(
          fontFamily = JetBrainsMonoFamily,
          fontSize = fontSizeSp.sp,
          lineHeight = lineHeightSp
        ),
        softWrap = wordWrap,
        maxLines = if (wordWrap) Int.MAX_VALUE else 1,
        onTextLayout = { textLayoutResult = it },
        modifier = Modifier.pointerInput(tokens, lineText) {
          detectTapGestures(
            onTap = { tapOffset ->
              val layout = textLayoutResult ?: return@detectTapGestures
              val charIndex = layout.getOffsetForPosition(tapOffset)
              val tappedToken = tokens.firstOrNull { tok ->
                tok.symbolKey != null && charIndex in tok.start until tok.end
              } ?: tokens.firstOrNull { tok ->
                tok.symbolKey != null && charIndex in (tok.start - 1)..tok.end
              }
              if (tappedToken != null) {
                onInspectToken(tappedToken)
              }
            },
            onLongPress = { onCopyLine() }
          )
        }
      )

      if (isCollapsed && foldRegion != null) {
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
          shape = RoundedCornerShape(6.dp),
          color = syntax.foldBadgeBackground,
          border = BorderStroke(1.dp, syntax.foldBadgeText.copy(alpha = 0.35f)),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onToggleFold)
            .testTag("folded_pill_${lineIndex + 1}")
        ) {
          Text(
            text = "⋯ ${foldRegion.hiddenLineCount} lines",
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Medium
            ),
            color = syntax.foldBadgeText,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
          )
        }
      }
    }
  }
}

@Composable
fun DockedOutlinePane(
  items: List<com.example.crbasic.model.OutlineItem>,
  onSelectItem: (Int) -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    modifier = modifier
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = stringResource(R.string.outline_title),
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onClose) {
          Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = stringResource(R.string.close_search_cd)
          )
        }
      }
      HorizontalDivider()
      OutlineListContent(items = items, onSelectItem = onSelectItem)
    }
  }
}
