package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.crbasic.ui.CrBasicViewerViewModel
import com.example.crbasic.ui.ViewerUiState
import com.example.crbasic.ui.screens.CodeInspectorScreen
import com.example.crbasic.ui.screens.JumpToLineDialog
import com.example.crbasic.ui.screens.LibraryScreen
import com.example.crbasic.ui.screens.ParameterInspectorSheet
import com.example.crbasic.ui.screens.WiringDiagramScreen
import com.example.ui.theme.CrBasicViewerTheme

class MainActivity : ComponentActivity() {

  private val viewModel: CrBasicViewerViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    handleIncomingIntent(intent)

    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val context = LocalContext.current

      val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
      ) { uri: Uri? ->
        if (uri != null) {
          viewModel.openUri(uri)
        }
      }

      CrBasicViewerTheme(themeMode = uiState.settings.themeMode) {
        Surface(modifier = Modifier.fillMaxSize()) {
          CrBasicViewerApp(
            uiState = uiState,
            viewModel = viewModel,
            onLaunchFilePicker = {
              openDocumentLauncher.launch(arrayOf("*/*"))
            },
            onShowCopiedToast = {
              Toast.makeText(
                context,
                context.getString(R.string.copied_to_clipboard),
                Toast.LENGTH_SHORT
              ).show()
            }
          )
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    handleIncomingIntent(intent)
  }

  private fun handleIncomingIntent(intent: Intent?) {
    if (intent?.action == Intent.ACTION_VIEW) {
      intent.data?.let { uri ->
        viewModel.openUri(uri)
      }
    }
  }
}

@Composable
private fun CrBasicViewerApp(
  uiState: ViewerUiState,
  viewModel: CrBasicViewerViewModel,
  onLaunchFilePicker: () -> Unit,
  onShowCopiedToast: () -> Unit
) {
  val doc = uiState.activeDocument

  Box(modifier = Modifier.fillMaxSize()) {
    if (doc == null) {
      LibraryScreen(
        themeMode = uiState.settings.themeMode,
        recentFiles = uiState.settings.recentFiles,
        onOpenFileClick = onLaunchFilePicker,
        onOpenSample = viewModel::openSample,
        onOpenRecent = viewModel::openRecent,
        onRemoveRecent = viewModel::removeRecent,
        onToggleTheme = viewModel::toggleTheme
      )
    } else if (uiState.showWiringMap && uiState.wiringMap != null) {
      WiringDiagramScreen(
        documentTitle = doc.title,
        wiringMap = uiState.wiringMap,
        themeMode = uiState.settings.themeMode,
        onBack = { viewModel.setWiringMapVisible(false) },
        onJumpToLine = viewModel::jumpToLine,
        onToggleTheme = viewModel::toggleTheme
      )
    } else {
      CodeInspectorScreen(
        document = doc,
        uiState = uiState,
        scrollEvents = viewModel.scrollToVisibleIndex,
        onBack = viewModel::closeDocument,
        onToggleFold = viewModel::toggleFold,
        onFoldAll = viewModel::foldAll,
        onUnfoldAll = viewModel::unfoldAll,
        onInspectToken = viewModel::inspectToken,
        onToggleSearch = viewModel::toggleSearch,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onStepSearchMatch = viewModel::stepSearchMatch,
        onToggleOutline = viewModel::setOutlineSheetVisible,
        onOpenWiringMap = { viewModel.setWiringMapVisible(true) },
        onJumpToLine = viewModel::jumpToLine,
        onShowJumpLineDialog = viewModel::setJumpLineDialogVisible,
        onToggleTheme = viewModel::toggleTheme,
        onAdjustFontSize = viewModel::adjustFontSize,
        onToggleWordWrap = viewModel::toggleWordWrap,
        onDismissTapHint = viewModel::dismissTapHint
      )

      if (uiState.showJumpLineDialog) {
        JumpToLineDialog(
          maxLine = doc.lines.size,
          onConfirmLine = viewModel::jumpToLine,
          onDismiss = { viewModel.setJumpLineDialogVisible(false) }
        )
      }

      uiState.inspectedCallSite?.let { callSite ->
        ParameterInspectorSheet(
          callSite = callSite,
          onDismiss = viewModel::dismissInspector,
          onCopied = onShowCopiedToast
        )
      }
    }

    if (uiState.isLoading) {
      Surface(
        color = androidx.compose.material3.MaterialTheme.colorScheme.scrim.copy(alpha = 0.35f),
        modifier = Modifier.fillMaxSize()
      ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
          CircularProgressIndicator()
        }
      }
    }

    uiState.errorMessage?.let { msg ->
      AlertDialog(
        onDismissRequest = viewModel::clearError,
        title = { Text(stringResource(R.string.app_name)) },
        text = { Text(msg) },
        confirmButton = {
          TextButton(onClick = viewModel::clearError) {
            Text(stringResource(android.R.string.ok))
          }
        }
      )
    }
  }
}
