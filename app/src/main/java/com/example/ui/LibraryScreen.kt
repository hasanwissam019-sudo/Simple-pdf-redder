package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.RecentDocumentEntity
import com.example.ui.theme.AlabasterText
import com.example.ui.theme.GraphiteText
import com.example.ui.theme.MoonlightAmber
import com.example.ui.theme.MoonlightAmberSoft
import com.example.ui.theme.NoirFolioMonoLabel
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianOutlineSubtle
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.OnMoonlightAmber
import com.example.ui.theme.PewterText
import kotlin.math.roundToInt

@Composable
fun LibraryScreen(
  recentDocuments: List<RecentDocumentEntity>,
  onOpenPickerClick: () -> Unit,
  onOpenRecentDocument: (RecentDocumentEntity) -> Unit,
  onRemoveRecentDocument: (RecentDocumentEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        brush = Brush.verticalGradient(
          colors = listOf(
            ObsidianSurface,
            ObsidianBackground,
            ObsidianBackground,
          )
        )
      )
      .windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 640.dp)
        .padding(horizontal = 24.dp),
    ) {
      Spacer(modifier = Modifier.height(28.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.library_title),
            style = MaterialTheme.typography.displaySmall,
            color = AlabasterText,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = stringResource(R.string.library_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = PewterText,
          )
        }

        Spacer(modifier = Modifier.width(16.dp))

        OpenPdfButton(
          onClick = onOpenPickerClick,
          modifier = Modifier.testTag("open_pdf_button"),
        )
      }

      Spacer(modifier = Modifier.height(32.dp))

      if (recentDocuments.isEmpty()) {
        EmptyLibraryState(
          onOpenPickerClick = onOpenPickerClick,
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        )
      } else {
        Text(
          text = stringResource(R.string.recent_section_label).uppercase(),
          style = MaterialTheme.typography.labelSmall,
          color = GraphiteText,
          modifier = Modifier.padding(start = 2.dp, bottom = 12.dp),
        )

        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          contentPadding = PaddingValues(bottom = 32.dp),
        ) {
          itemsIndexed(
            items = recentDocuments,
            key = { _, item -> item.uriString },
          ) { index, document ->
            RecentDocumentRow(
              document = document,
              onClick = { onOpenRecentDocument(document) },
              onRemoveClick = { onRemoveRecentDocument(document) },
              cardTag = "recent_doc_card_$index",
              removeTag = "remove_recent_button_$index",
            )
          }
        }
      }
    }
  }
}

@Composable
private fun OpenPdfButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Button(
    onClick = onClick,
    modifier = modifier.minimumInteractiveComponentSize(),
    shape = RoundedCornerShape(50),
    colors = ButtonDefaults.buttonColors(
      containerColor = MoonlightAmber,
      contentColor = OnMoonlightAmber,
    ),
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
  ) {
    Icon(
      imageVector = Icons.Rounded.Add,
      contentDescription = stringResource(R.string.cd_open_pdf),
      modifier = Modifier.size(18.dp),
    )
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = stringResource(R.string.action_open_pdf),
      style = MaterialTheme.typography.labelLarge,
    )
  }
}

@Composable
private fun EmptyLibraryState(
  onOpenPickerClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.padding(horizontal = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(
      modifier = Modifier
        .size(64.dp)
        .clip(CircleShape)
        .background(ObsidianSurfaceElevated),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Outlined.MenuBook,
        contentDescription = null,
        tint = MoonlightAmber,
        modifier = Modifier.size(28.dp),
      )
    }

    Spacer(modifier = Modifier.height(20.dp))

    Text(
      text = stringResource(R.string.empty_title),
      style = MaterialTheme.typography.headlineMedium,
      color = AlabasterText,
      textAlign = TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(8.dp))

    Text(
      text = stringResource(R.string.empty_subtitle),
      style = MaterialTheme.typography.bodyMedium,
      color = PewterText,
      textAlign = TextAlign.Center,
      modifier = Modifier.widthIn(max = 320.dp),
    )

    Spacer(modifier = Modifier.height(24.dp))

    Surface(
      modifier = Modifier
        .clip(RoundedCornerShape(50))
        .clickable(onClick = onOpenPickerClick)
        .minimumInteractiveComponentSize()
        .testTag("empty_open_pdf_button"),
      color = ObsidianSurfaceElevated,
      border = BorderStroke(1.dp, ObsidianOutline),
      shape = RoundedCornerShape(50),
    ) {
      Text(
        text = stringResource(R.string.action_open_pdf),
        style = MaterialTheme.typography.labelLarge,
        color = MoonlightAmber,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
      )
    }
  }
}

@Composable
private fun RecentDocumentRow(
  document: RecentDocumentEntity,
  onClick: () -> Unit,
  onRemoveClick: () -> Unit,
  cardTag: String,
  removeTag: String,
) {
  val safeTotal = document.pageCount.coerceAtLeast(1)
  val currentPageDisplay = (document.lastReadPage + 1).coerceIn(1, safeTotal)
  val progressFraction = (currentPageDisplay.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
  val progressPercent = (progressFraction * 100f).roundToInt()

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(MaterialTheme.shapes.medium)
      .clickable(onClick = onClick)
      .testTag(cardTag),
    color = ObsidianSurface,
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, ObsidianOutlineSubtle),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 16.dp, top = 14.dp, end = 6.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MoonlightAmberSoft),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Outlined.Description,
            contentDescription = stringResource(R.string.cd_document_icon),
            tint = MoonlightAmber,
            modifier = Modifier.size(20.dp),
          )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = document.title.removeSuffix(".pdf").removeSuffix(".PDF"),
            style = MaterialTheme.typography.titleMedium,
            color = AlabasterText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = stringResource(
                R.string.page_progress_format,
                currentPageDisplay,
                safeTotal,
              ),
              style = MaterialTheme.typography.bodyMedium,
              color = PewterText,
            )
            Text(
              text = "$progressPercent%",
              style = NoirFolioMonoLabel,
              color = GraphiteText,
            )
          }
        }

        IconButton(
          onClick = onRemoveClick,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(removeTag),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.cd_remove_recent),
            tint = GraphiteText,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(2.dp)
          .background(ObsidianOutlineSubtle),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth(progressFraction)
            .height(2.dp)
            .background(MoonlightAmber.copy(alpha = 0.72f)),
        )
      }
    }
  }
}
