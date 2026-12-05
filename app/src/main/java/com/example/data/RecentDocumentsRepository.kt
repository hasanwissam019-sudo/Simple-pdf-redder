package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class RecentDocumentsRepository(
  private val context: Context,
  private val dao: RecentDocumentDao,
) {
  private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  private val _isSmartDarkEnabled = MutableStateFlow(prefs.getBoolean(KEY_SMART_DARK, true))
  val isSmartDarkEnabled: StateFlow<Boolean> = _isSmartDarkEnabled.asStateFlow()

  val recentDocuments: Flow<List<RecentDocumentEntity>> = dao.observeRecentDocuments()

  fun toggleSmartDark() {
    val next = !_isSmartDarkEnabled.value
    prefs.edit().putBoolean(KEY_SMART_DARK, next).apply()
    _isSmartDarkEnabled.value = next
  }

  suspend fun getDocument(uriString: String): RecentDocumentEntity? = dao.getDocument(uriString)

  suspend fun recordOpenedDocument(uri: Uri, pageCount: Int, initialPage: Int? = null): RecentDocumentEntity {
    val uriString = uri.toString()
    val existing = dao.getDocument(uriString)
    val title = resolveDisplayName(uri) ?: existing?.title ?: DEFAULT_TITLE
    val clampedPage = (initialPage ?: existing?.lastReadPage ?: 0)
      .coerceIn(0, (pageCount - 1).coerceAtLeast(0))
    val entity = RecentDocumentEntity(
      uriString = uriString,
      title = title,
      pageCount = pageCount,
      lastReadPage = clampedPage,
      lastOpenedAt = System.currentTimeMillis(),
    )
    dao.upsertDocument(entity)
    return entity
  }

  suspend fun updateProgress(uriString: String, pageIndex: Int) {
    dao.updateLastReadPage(
      uriString = uriString,
      pageIndex = pageIndex.coerceAtLeast(0),
      openedAt = System.currentTimeMillis(),
    )
  }

  suspend fun removeDocument(uriString: String) {
    dao.deleteDocument(uriString)
  }

  suspend fun resolveDisplayName(uri: Uri): String? = withContext(Dispatchers.IO) {
    val queried = runCatching {
      context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
          if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) cursor.getString(idx) else null
          } else null
        }
    }.getOrNull()

    val raw = queried ?: uri.lastPathSegment?.substringAfterLast('/')
    raw?.trim()?.takeIf { it.isNotEmpty() }
  }

  private companion object {
    const val PREFS_NAME = "noirfolio_reader_prefs"
    const val KEY_SMART_DARK = "smart_dark_enabled"
    const val DEFAULT_TITLE = "Untitled PDF"
  }
}
