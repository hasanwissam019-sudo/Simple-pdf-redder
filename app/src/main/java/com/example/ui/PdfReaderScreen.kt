package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.pdf.PdfColorFilters
import com.example.pdf.PdfPageMetric
import com.example.pdf.PdfRenderEngine
import com.example.ui.theme.AlabasterText
import com.example.ui.theme.MoonlightAmber
import com.example.ui.theme.MoonlightAmberSoft
import com.example.ui.theme.NoirFolioMonoLabel
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianOutlineSubtle
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianSurfaceHud
import com.example.ui.theme.OnMoonlightAmber
import com.example.ui.theme.PewterText
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@Composable
fun PdfReaderScreen(
  state: ReaderScreenState,
  isSmartDarkEnabled: Boolean,
  renderEngine: PdfRenderEngine,
  onVisiblePageChanged: (Int) -> Unit,
  onToggleHud: () -> Unit,
  onToggleSmartDark: () -> Unit,
  onCloseReader: () -> Unit,
  onRemoveErroredDocument: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onCloseReader)

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBackground),
  ) {
    when (state) {
      ReaderScreenState.Closed -> Unit
      is ReaderScreenState.Loading -> {
        ReaderLoadingView(title = state.title)
      }
      is ReaderScreenState.Error -> {
        ReaderErrorView(
          isFromRecents = state.isFromRecents,
          onDismiss = onCloseReader,
          onRemove = { onRemoveErroredDocument(state.uriString) },
        )
      }
      is ReaderScreenState.Ready -> {
        ReaderCanvas(
          state = state,
          isSmartDarkEnabled = isSmartDarkEnabled,
          renderEngine = renderEngine,
          onVisiblePageChanged = onVisiblePageChanged,
          onToggleHud = onToggleHud,
          onToggleSmartDark = onToggleSmartDark,
          onCloseReader = onCloseReader,
        )
      }
    }
  }
}

@Composable
private fun ReaderLoadingView(title: String) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(horizontal = 32.dp),
    ) {
      CircularProgressIndicator(
        color = MoonlightAmber,
        strokeWidth = 2.dp,
        modifier = Modifier.size(28.dp),
      )
      Spacer(modifier = Modifier.height(16.dp))
      Text(
        text = stringResource(R.string.loading_document),
        style = MaterialTheme.typography.bodyMedium,
        color = PewterText,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = AlabasterText,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun ReaderErrorView(
  isFromRecents: Boolean,
  onDismiss: () -> Unit,
  onRemove: () -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      color = ObsidianSurface,
      shape = MaterialTheme.shapes.large,
      border = BorderStroke(1.dp, ObsidianOutline),
      modifier = Modifier.widthIn(max = 380.dp),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = stringResource(R.string.error_open_pdf_title),
          style = MaterialTheme.typography.titleMedium,
          color = AlabasterText,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = stringResource(R.string.error_open_pdf_message),
          style = MaterialTheme.typography.bodyMedium,
          color = PewterText,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(20.dp))
        Row(
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (isFromRecents) {
            TextButton(
              onClick = onRemove,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("reader_error_remove_button"),
            ) {
              Text(
                text = stringResource(R.string.error_action_remove),
                color = PewterText,
              )
            }
          }
          Button(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(
              containerColor = MoonlightAmber,
              contentColor = OnMoonlightAmber,
            ),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("reader_error_dismiss_button"),
          ) {
            Text(text = stringResource(R.string.error_action_dismiss))
          }
        }
      }
    }
  }
}

@Composable
private fun ReaderCanvas(
  state: ReaderScreenState.Ready,
  isSmartDarkEnabled: Boolean,
  renderEngine: PdfRenderEngine,
  onVisiblePageChanged: (Int) -> Unit,
  onToggleHud: () -> Unit,
  onToggleSmartDark: () -> Unit,
  onCloseReader: () -> Unit,
) {
  val coroutineScope = rememberCoroutineScope()
  val lazyListState = rememberLazyListState(initialFirstVisibleItemIndex = state.initialPage)

  var scale by remember(state.uriString) { mutableFloatStateOf(1f) }
  var panX by remember(state.uriString) { mutableFloatStateOf(0f) }
  var panY by remember(state.uriString) { mutableFloatStateOf(0f) }
  var settledZoom by remember(state.uriString) { mutableFloatStateOf(1f) }

  // Debounce settled zoom so visible pages re-render crisply after pinch ends
  LaunchedEffect(scale) {
    delay(160L)
    settledZoom = when {
      scale < 1.25f -> 1f
      scale < 2.1f -> 1.75f
      scale < 3.0f -> 2.5f
      else -> 3.5f
    }
  }

  // Track primary visible page cleanly during smooth scroll
  val visibleCenterPage by remember(lazyListState) {
    derivedStateOf {
      val layoutInfo = lazyListState.layoutInfo
      val visibleItems = layoutInfo.visibleItemsInfo
      if (visibleItems.isEmpty()) {
        lazyListState.firstVisibleItemIndex
      } else {
        val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
        visibleItems.minByOrNull { item ->
          val itemCenter = item.offset + item.size / 2
          abs(itemCenter - viewportCenter)
        }?.index ?: lazyListState.firstVisibleItemIndex
      }
    }
  }

  LaunchedEffect(state.uriString) {
    snapshotFlow { visibleCenterPage }
      .distinctUntilChanged()
      .collect { pageIdx ->
        onVisiblePageChanged(pageIdx)
      }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val density = LocalDensity.current
    val viewportWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
    val viewportHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
    val horizontalPaddingPx = with(density) { 12.dp.toPx() }
    val basePageWidthPx = (viewportWidthPx - horizontalPaddingPx).roundToInt().coerceAtLeast(320)
    val targetRenderWidthPx = (basePageWidthPx * settledZoom).roundToInt().coerceIn(320, 2600)

    LaunchedEffect(state.uriString, visibleCenterPage, targetRenderWidthPx) {
      renderEngine.prefetchAround(
        uriString = state.uriString,
        centerPage = visibleCenterPage,
        pageCount = state.pageCount,
        targetWidthPx = targetRenderWidthPx,
      )
    }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .pointerInput(state.uriString) {
          detectTapGestures(
            onTap = { onToggleHud() },
            onDoubleTap = {
              coroutineScope.launch {
                val startScale = scale
                val targetScale = if (startScale > 1.25f) 1f else 2.2f
                val anim = Animatable(startScale)
                val startPanX = panX
                val startPanY = panY
                val scaleSpan = (startScale - 1f).coerceAtLeast(0.01f)
                anim.animateTo(
                  targetValue = targetScale,
                  animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                ) {
                  scale = value
                  if (targetScale == 1f) {
                    val progress = ((value - 1f) / scaleSpan).coerceIn(0f, 1f)
                    panX = startPanX * progress
                    panY = startPanY * progress
                  }
                }
                if (targetScale == 1f) {
                  panX = 0f
                  panY = 0f
                }
              }
            },
          )
        }
        .pointerInput(state.uriString, viewportWidthPx, viewportHeightPx) {
          awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            var isPinching = false

            do {
              val event = awaitPointerEvent()
              val activePointers = event.changes.count { it.pressed }
              if (activePointers >= 2) {
                isPinching = true
              }

              val zoomChange = event.calculateZoom()
              val panChange = event.calculatePan()

              if (isPinching || scale > 1.02f) {
                val oldScale = scale
                val newScale = (oldScale * zoomChange).coerceIn(1f, 4f)
                val maxPanX = ((viewportWidthPx * newScale - viewportWidthPx) / 2f).coerceAtLeast(0f)
                val maxPanY = ((viewportHeightPx * newScale - viewportHeightPx) / 2f).coerceAtLeast(0f)

                val scaleRatio = if (oldScale > 0f) newScale / oldScale else 1f
                var nextPanX = ((panX * scaleRatio) + panChange.x).coerceIn(-maxPanX, maxPanX)

                // Route vertical drag to LazyColumn scrolling while zoomed in, using panY at boundaries
                var nextPanY = panY * scaleRatio
                if (abs(panChange.y) > 0.01f) {
                  val desiredY = nextPanY + panChange.y
                  if (desiredY in -maxPanY..maxPanY && (abs(desiredY) < maxPanY || !lazyListState.canScrollForward || !lazyListState.canScrollBackward)) {
                    val clampedPanY = desiredY.coerceIn(-maxPanY, maxPanY)
                    val overflowY = desiredY - clampedPanY
                    nextPanY = clampedPanY
                    if (abs(overflowY) > 0.01f) {
                      lazyListState.dispatchRawDelta(-overflowY / newScale)
                    }
                  } else {
                    val consumedListDelta = lazyListState.dispatchRawDelta(-panChange.y / newScale) * newScale
                    val remainingPanY = panChange.y + consumedListDelta
                    nextPanY = (nextPanY + remainingPanY).coerceIn(-maxPanY, maxPanY)
                  }
                }

                if (newScale <= 1.01f) {
                  nextPanX = 0f
                  nextPanY = 0f
                }

                scale = newScale
                panX = nextPanX
                panY = nextPanY

                val centroidSize = event.calculateCentroidSize(useCurrent = true)
                if (isPinching || scale > 1.02f || centroidSize > 0f) {
                  event.changes.forEach { change ->
                    if (change.positionChanged()) {
                      change.consume()
                    }
                  }
                }
              }
            } while (event.changes.any { it.pressed })

            if (scale < 1.05f) {
              scale = 1f
              panX = 0f
              panY = 0f
            }
          }
        },
    ) {
      LazyColumn(
        state = lazyListState,
        userScrollEnabled = scale <= 1.02f,
        modifier = Modifier
          .fillMaxSize()
          .graphicsLayer {
            scaleX = scale
            scaleY = scale
            translationX = panX
            translationY = panY
          }
          .testTag("pdf_lazy_column"),
        contentPadding = PaddingValues(
          start = 6.dp,
          end = 6.dp,
          top = 12.dp,
          bottom = 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(
          items = state.pages,
          key = { page -> page.index },
        ) { pageMetric ->
          PdfPageItem(
            uriString = state.uriString,
            pageMetric = pageMetric,
            targetWidthPx = targetRenderWidthPx,
            isSmartDarkEnabled = isSmartDarkEnabled,
            renderEngine = renderEngine,
          )
        }
      }

      AnimatedVisibility(
        visible = state.isHudVisible,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
        modifier = Modifier
          .align(Alignment.TopCenter)
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(top = 14.dp, start = 16.dp, end = 16.dp),
      ) {
        MinimalReaderHudPill(
          currentPage = state.currentPage + 1,
          pageCount = state.pageCount,
          isSmartDarkEnabled = isSmartDarkEnabled,
          onToggleSmartDark = onToggleSmartDark,
          onCloseReader = onCloseReader,
        )
      }
    }
  }
}

@Composable
private fun PdfPageItem(
  uriString: String,
  pageMetric: PdfPageMetric,
  targetWidthPx: Int,
  isSmartDarkEnabled: Boolean,
  renderEngine: PdfRenderEngine,
) {
  var renderedBitmap by remember(uriString, pageMetric.index, targetWidthPx) {
    mutableStateOf(
      renderEngine.getCachedPage(uriString, pageMetric.index, targetWidthPx)
        ?: renderEngine.getAnyCachedPage(uriString, pageMetric.index)
    )
  }

  LaunchedEffect(uriString, pageMetric.index, targetWidthPx) {
    if (renderEngine.getCachedPage(uriString, pageMetric.index, targetWidthPx) == null) {
      val freshlyRendered = renderEngine.renderPage(
        uriString = uriString,
        pageIndex = pageMetric.index,
        targetWidthPx = targetWidthPx,
      )
      if (freshlyRendered != null) {
        renderedBitmap = freshlyRendered
      }
    } else {
      renderedBitmap = renderEngine.getCachedPage(uriString, pageMetric.index, targetWidthPx)
    }
  }

  val placeholderColor = if (isSmartDarkEnabled) ObsidianSurface else ObsidianSurfaceElevated

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .aspectRatio(pageMetric.aspectRatio)
      .clip(RoundedCornerShape(4.dp))
      .background(placeholderColor),
    contentAlignment = Alignment.Center,
  ) {
    val bmp: ImageBitmap? = renderedBitmap
    if (bmp != null) {
      Image(
        bitmap = bmp,
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        colorFilter = if (isSmartDarkEnabled) PdfColorFilters.SmartDark else null,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(placeholderColor),
      )
    }
  }
}

@Composable
private fun MinimalReaderHudPill(
  currentPage: Int,
  pageCount: Int,
  isSmartDarkEnabled: Boolean,
  onToggleSmartDark: () -> Unit,
  onCloseReader: () -> Unit,
) {
  Surface(
    color = ObsidianSurfaceHud,
    shape = RoundedCornerShape(50),
    border = BorderStroke(1.dp, ObsidianOutline),
    tonalElevation = 0.dp,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      IconButton(
        onClick = onCloseReader,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("reader_close_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = stringResource(R.string.cd_close_reader),
          tint = AlabasterText,
          modifier = Modifier.size(20.dp),
        )
      }

      Spacer(modifier = Modifier.width(4.dp))

      Text(
        text = stringResource(R.string.reader_page_counter_format, currentPage, pageCount),
        style = NoirFolioMonoLabel,
        color = AlabasterText,
        modifier = Modifier
          .padding(horizontal = 8.dp)
          .testTag("reader_page_counter"),
      )

      Spacer(modifier = Modifier.width(4.dp))

      IconButton(
        onClick = onToggleSmartDark,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .clip(RoundedCornerShape(50))
          .background(if (isSmartDarkEnabled) MoonlightAmberSoft else ObsidianOutlineSubtle)
          .testTag("reader_dark_toggle_button"),
      ) {
        Icon(
          imageVector = if (isSmartDarkEnabled) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
          contentDescription = stringResource(R.string.cd_toggle_dark_pages),
          tint = if (isSmartDarkEnabled) MoonlightAmber else PewterText,
          modifier = Modifier.size(19.dp),
        )
      }
    }
  }
}
