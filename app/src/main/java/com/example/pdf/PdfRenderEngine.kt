package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.IOException
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PdfPageMetric(
  val index: Int,
  val widthPts: Int,
  val heightPts: Int,
) {
  val aspectRatio: Float
    get() = if (heightPts > 0 && widthPts > 0) {
      widthPts.toFloat() / heightPts.toFloat()
    } else {
      DEFAULT_ASPECT_RATIO
    }

  private companion object {
    const val DEFAULT_ASPECT_RATIO = 1f / 1.4142f
  }
}

data class PdfDocumentSession(
  val uriString: String,
  val pageCount: Int,
  val pages: List<PdfPageMetric>,
)

class PdfRenderEngine(private val context: Context) {

  private val executor = Executors.newSingleThreadExecutor { runnable ->
    Thread(runnable, "NoirFolio-PdfRenderer").apply { priority = Thread.NORM_PRIORITY + 1 }
  }
  private val renderDispatcher: CoroutineDispatcher = executor.asCoroutineDispatcher()
  private val prefetchScope = CoroutineScope(SupervisorJob() + renderDispatcher)

  private var activeUri: String? = null
  private var fileDescriptor: ParcelFileDescriptor? = null
  private var renderer: PdfRenderer? = null

  private val cacheMaxKb: Int = ((Runtime.getRuntime().maxMemory() / 1024L) / 8L)
    .toInt()
    .coerceIn(16 * 1024, 96 * 1024)

  private val bitmapCache = object : LruCache<String, Bitmap>(cacheMaxKb) {
    override fun sizeOf(key: String, value: Bitmap): Int = (value.allocationByteCount / 1024).coerceAtLeast(1)
  }

  private val imageBitmapCache = object : LruCache<String, ImageBitmap>(64) {}

  suspend fun openDocument(uri: Uri): PdfDocumentSession = withContext(renderDispatcher) {
    closeInternal()

    val pfd = context.contentResolver.openFileDescriptor(uri, "r")
      ?: throw IOException("Could not open file descriptor for $uri")

    val pdfRenderer = try {
      PdfRenderer(pfd)
    } catch (t: Throwable) {
      runCatching { pfd.close() }
      throw t
    }

    val count = pdfRenderer.pageCount
    if (count <= 0) {
      pdfRenderer.close()
      pfd.close()
      throw IOException("PDF document contains no pages")
    }

    val metrics = ArrayList<PdfPageMetric>(count)
    // Measure first 300 pages directly; for very large documents, seed remaining aspect ratios from page 0
    val directScanLimit = count.coerceAtMost(300)
    var fallbackWidth = 595
    var fallbackHeight = 842

    for (i in 0 until directScanLimit) {
      ensureActive()
      pdfRenderer.openPage(i).use { page ->
        if (i == 0) {
          fallbackWidth = page.width.coerceAtLeast(1)
          fallbackHeight = page.height.coerceAtLeast(1)
        }
        metrics.add(
          PdfPageMetric(
            index = i,
            widthPts = page.width.coerceAtLeast(1),
            heightPts = page.height.coerceAtLeast(1),
          )
        )
      }
    }

    for (i in directScanLimit until count) {
      metrics.add(
        PdfPageMetric(
          index = i,
          widthPts = fallbackWidth,
          heightPts = fallbackHeight,
        )
      )
    }

    activeUri = uri.toString()
    fileDescriptor = pfd
    renderer = pdfRenderer

    PdfDocumentSession(
      uriString = uri.toString(),
      pageCount = count,
      pages = metrics,
    )
  }

  fun getCachedPage(uriString: String, pageIndex: Int, targetWidthPx: Int): ImageBitmap? {
    val exactKey = cacheKey(uriString, pageIndex, targetWidthPx)
    imageBitmapCache.get(exactKey)?.let { return it }
    bitmapCache.get(exactKey)?.let { bmp ->
      val img = bmp.asImageBitmap()
      imageBitmapCache.put(exactKey, img)
      return img
    }
    return null
  }

  fun getAnyCachedPage(uriString: String, pageIndex: Int): ImageBitmap? {
    val prefix = "$uriString#$pageIndex#"
    val snapshot = imageBitmapCache.snapshot()
    var bestMatch: ImageBitmap? = null
    var bestWidth = -1
    for ((key, value) in snapshot) {
      if (key.startsWith(prefix)) {
        val width = key.substringAfterLast('#').toIntOrNull() ?: 0
        if (width > bestWidth) {
          bestWidth = width
          bestMatch = value
        }
      }
    }
    return bestMatch
  }

  suspend fun renderPage(
    uriString: String,
    pageIndex: Int,
    targetWidthPx: Int,
  ): ImageBitmap? {
    val safeWidth = targetWidthPx.coerceIn(240, MAX_RENDER_WIDTH_PX)
    getCachedPage(uriString, pageIndex, safeWidth)?.let { return it }

    return withContext(renderDispatcher) {
      ensureActive()
      if (activeUri != uriString) return@withContext null
      val activeRenderer = renderer ?: return@withContext null
      if (pageIndex < 0 || pageIndex >= activeRenderer.pageCount) return@withContext null

      val key = cacheKey(uriString, pageIndex, safeWidth)
      bitmapCache.get(key)?.let { existing ->
        val img = existing.asImageBitmap()
        imageBitmapCache.put(key, img)
        return@withContext img
      }

      val bitmap = activeRenderer.openPage(pageIndex).use { page ->
        ensureActive()
        val pageWidth = page.width.coerceAtLeast(1)
        val pageHeight = page.height.coerceAtLeast(1)
        val aspect = pageHeight.toFloat() / pageWidth.toFloat()
        val renderWidth = safeWidth
        val renderHeight = (renderWidth * aspect).toInt().coerceIn(1, MAX_RENDER_HEIGHT_PX)

        Bitmap.createBitmap(renderWidth, renderHeight, Bitmap.Config.ARGB_8888).apply {
          eraseColor(Color.WHITE)
          page.render(this, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        }
      }

      bitmapCache.put(key, bitmap)
      bitmap.asImageBitmap().also { imageBitmapCache.put(key, it) }
    }
  }

  private var prefetchJob: Job? = null

  fun prefetchAround(
    uriString: String,
    centerPage: Int,
    pageCount: Int,
    targetWidthPx: Int,
  ) {
    val safeWidth = targetWidthPx.coerceIn(240, MAX_RENDER_WIDTH_PX)
    prefetchJob?.cancel()
    prefetchJob = prefetchScope.launch {
      val candidates = listOf(
        centerPage + 1,
        centerPage + 2,
        centerPage - 1,
        centerPage + 3,
        centerPage - 2,
      )
      for (index in candidates) {
        ensureActive()
        if (index in 0 until pageCount && getCachedPage(uriString, index, safeWidth) == null) {
          renderPage(uriString, index, safeWidth)
        }
      }
    }
  }

  suspend fun close() = withContext(renderDispatcher) {
    closeInternal()
  }

  fun release() {
    prefetchScope.coroutineContext.cancelChildren()
    executor.execute {
      closeInternal()
    }
    executor.shutdown()
  }

  private fun closeInternal() {
    prefetchJob?.cancel()
    prefetchJob = null
    activeUri = null
    runCatching { renderer?.close() }
    renderer = null
    runCatching { fileDescriptor?.close() }
    fileDescriptor = null
    imageBitmapCache.evictAll()
    bitmapCache.evictAll()
  }

  private fun cacheKey(uriString: String, pageIndex: Int, targetWidthPx: Int): String {
    return "$uriString#$pageIndex#$targetWidthPx"
  }

  private companion object {
    const val MAX_RENDER_WIDTH_PX = 2800
    const val MAX_RENDER_HEIGHT_PX = 4200
  }
}
