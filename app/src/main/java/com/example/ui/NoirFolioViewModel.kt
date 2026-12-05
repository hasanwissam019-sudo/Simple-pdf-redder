package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.NoirFolioDatabase
import com.example.data.RecentDocumentEntity
import com.example.data.RecentDocumentsRepository
import com.example.pdf.PdfPageMetric
import com.example.pdf.PdfRenderEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ReaderScreenState {
  data object Closed : ReaderScreenState

  data class Loading(
    val uriString: String,
    val title: String,
  ) : ReaderScreenState

  data class Ready(
    val uriString: String,
    val title: String,
    val pageCount: Int,
    val pages: List<PdfPageMetric>,
    val initialPage: Int,
    val currentPage: Int,
    val isHudVisible: Boolean,
  ) : ReaderScreenState

  data class Error(
    val uriString: String,
    val title: String,
    val isFromRecents: Boolean,
  ) : ReaderScreenState
}

class NoirFolioViewModel(application: Application) : AndroidViewModel(application) {

  private val repository: RecentDocumentsRepository = RecentDocumentsRepository(
    context = application,
    dao = NoirFolioDatabase.getInstance(application).recentDocumentDao(),
  )

  val renderEngine: PdfRenderEngine = PdfRenderEngine(application)

  val recentDocuments: StateFlow<List<RecentDocumentEntity>> =
    repository.recentDocuments.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = emptyList(),
    )

  val isSmartDarkEnabled: StateFlow<Boolean> = repository.isSmartDarkEnabled

  private val _readerState = MutableStateFlow<ReaderScreenState>(ReaderScreenState.Closed)
  val readerState: StateFlow<ReaderScreenState> = _readerState.asStateFlow()

  private var openJob: Job? = null
  private var saveProgressJob: Job? = null

  fun openPdf(uri: Uri, isFromRecents: Boolean = false) {
    val uriString = uri.toString()
    openJob?.cancel()
    openJob = viewModelScope.launch {
      val existing = repository.getDocument(uriString)
      val preliminaryTitle = existing?.title ?: repository.resolveDisplayName(uri) ?: "Document"
      _readerState.value = ReaderScreenState.Loading(
        uriString = uriString,
        title = preliminaryTitle,
      )

      try {
        val session = renderEngine.openDocument(uri)
        val saved = repository.recordOpenedDocument(uri, session.pageCount)
        _readerState.value = ReaderScreenState.Ready(
          uriString = session.uriString,
          title = saved.title,
          pageCount = session.pageCount,
          pages = session.pages,
          initialPage = saved.lastReadPage,
          currentPage = saved.lastReadPage,
          isHudVisible = false,
        )
      } catch (_: Throwable) {
        _readerState.value = ReaderScreenState.Error(
          uriString = uriString,
          title = preliminaryTitle,
          isFromRecents = isFromRecents,
        )
      }
    }
  }

  fun onVisiblePageChanged(pageIndex: Int) {
    val ready = _readerState.value as? ReaderScreenState.Ready ?: return
    val clamped = pageIndex.coerceIn(0, (ready.pageCount - 1).coerceAtLeast(0))
    if (ready.currentPage != clamped) {
      _readerState.update { state ->
        if (state is ReaderScreenState.Ready) state.copy(currentPage = clamped) else state
      }
    }

    saveProgressJob?.cancel()
    saveProgressJob = viewModelScope.launch {
      delay(350L)
      repository.updateProgress(ready.uriString, clamped)
    }
  }

  fun toggleHud() {
    _readerState.update { state ->
      if (state is ReaderScreenState.Ready) {
        state.copy(isHudVisible = !state.isHudVisible)
      } else {
        state
      }
    }
  }

  fun toggleSmartDark() {
    repository.toggleSmartDark()
  }

  fun closeReader() {
    val ready = _readerState.value as? ReaderScreenState.Ready
    openJob?.cancel()
    saveProgressJob?.cancel()
    _readerState.value = ReaderScreenState.Closed

    viewModelScope.launch {
      if (ready != null) {
        repository.updateProgress(ready.uriString, ready.currentPage)
      }
      renderEngine.close()
    }
  }

  fun removeRecentDocument(uriString: String) {
    viewModelScope.launch {
      repository.removeDocument(uriString)
    }
  }

  fun removeAndCloseErroredDocument(uriString: String) {
    viewModelScope.launch {
      repository.removeDocument(uriString)
      renderEngine.close()
    }
    _readerState.value = ReaderScreenState.Closed
  }

  override fun onCleared() {
    super.onCleared()
    renderEngine.release()
  }
}
