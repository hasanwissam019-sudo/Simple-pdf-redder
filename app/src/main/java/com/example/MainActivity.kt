package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.LibraryScreen
import com.example.ui.NoirFolioViewModel
import com.example.ui.PdfReaderScreen
import com.example.ui.ReaderScreenState
import com.example.ui.theme.NoirFolioTheme
import com.example.ui.theme.ObsidianBackground

class MainActivity : ComponentActivity() {

  private val viewModel: NoirFolioViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
    )

    if (savedInstanceState == null) {
      handleIncomingIntent(intent)
    }

    setContent {
      NoirFolioTheme {
        val recentDocuments by viewModel.recentDocuments.collectAsStateWithLifecycle()
        val readerState by viewModel.readerState.collectAsStateWithLifecycle()
        val isSmartDarkEnabled by viewModel.isSmartDarkEnabled.collectAsStateWithLifecycle()

        val pdfPickerLauncher = rememberLauncherForActivityResult(
          contract = ActivityResultContracts.OpenDocument(),
        ) { uri ->
          if (uri != null) {
            runCatching {
              contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
              )
            }
            viewModel.openPdf(uri, isFromRecents = false)
          }
        }

        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground),
        ) {
          Crossfade(
            targetState = readerState !is ReaderScreenState.Closed,
            animationSpec = tween(durationMillis = 200),
            label = "screen_crossfade",
          ) { isReaderOpen ->
            if (isReaderOpen) {
              PdfReaderScreen(
                state = readerState,
                isSmartDarkEnabled = isSmartDarkEnabled,
                renderEngine = viewModel.renderEngine,
                onVisiblePageChanged = viewModel::onVisiblePageChanged,
                onToggleHud = viewModel::toggleHud,
                onToggleSmartDark = viewModel::toggleSmartDark,
                onCloseReader = viewModel::closeReader,
                onRemoveErroredDocument = viewModel::removeAndCloseErroredDocument,
              )
            } else {
              LibraryScreen(
                recentDocuments = recentDocuments,
                onOpenPickerClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                onOpenRecentDocument = { doc ->
                  viewModel.openPdf(Uri.parse(doc.uriString), isFromRecents = true)
                },
                onRemoveRecentDocument = { doc ->
                  viewModel.removeRecentDocument(doc.uriString)
                },
              )
            }
          }
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleIncomingIntent(intent)
  }

  private fun handleIncomingIntent(intent: Intent?) {
    if (intent?.action != Intent.ACTION_VIEW) return
    val uri = intent.data ?: return
    runCatching {
      contentResolver.takePersistableUriPermission(
        uri,
        Intent.FLAG_GRANT_READ_URI_PERMISSION,
      )
    }
    viewModel.openPdf(uri, isFromRecents = false)
  }
}
