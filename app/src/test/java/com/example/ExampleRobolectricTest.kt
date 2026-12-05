package com.example

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.NoirFolioDatabase
import com.example.data.RecentDocumentsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name matches NoirFolio`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("NoirFolio", appName)
  }

  @Test
  fun `repository persists recent pdf progress and smart dark toggle`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, NoirFolioDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = RecentDocumentsRepository(context, db.recentDocumentDao())
      assertTrue(repo.isSmartDarkEnabled.value)
      repo.toggleSmartDark()
      assertFalse(repo.isSmartDarkEnabled.value)

      val uri = Uri.parse("content://com.example.docs/sample_book.pdf")
      repo.recordOpenedDocument(uri, pageCount = 40, initialPage = 0)
      repo.updateProgress(uri.toString(), pageIndex = 12)

      val recents = repo.recentDocuments.first()
      assertEquals(1, recents.size)
      assertEquals(12, recents.first().lastReadPage)
      assertEquals(40, recents.first().pageCount)
    } finally {
      db.close()
    }
  }
}
