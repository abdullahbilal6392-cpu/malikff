package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.DifficultyTier
import com.example.game.LevelCatalog
import com.example.ui.theme.LocalMalixColors
import com.example.ui.viewmodel.AppDashboardState

@Composable
fun LevelSelectScreen(
  initialChapter: Int,
  dashboard: AppDashboardState,
  onSelectLevel: (Int) -> Unit,
  onBack: () -> Unit,
) {
  var selectedChapter by remember(initialChapter) {
    mutableIntStateOf(initialChapter.coerceIn(1, 5))
  }
  val colors = LocalMalixColors.current
  val chapterLevels = remember(selectedChapter) {
    LevelCatalog.levels.filter { it.chapter == selectedChapter }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .safeDrawingPadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 880.dp)
        .fillMaxSize(),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier
            .size(48.dp)
            .testTag("level_select_back"),
        ) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
        }
        Text(
          text = "Select Puzzle",
          style = MaterialTheme.typography.headlineSmall,
          modifier = Modifier.padding(start = 6.dp),
        )
      }

      ScrollableTabRow(
        selectedTabIndex = selectedChapter - 1,
        edgePadding = 16.dp,
        containerColor = MaterialTheme.colorScheme.background,
      ) {
        DifficultyTier.entries.forEach { tier ->
          Tab(
            selected = selectedChapter == tier.chapterNumber,
            onClick = { selectedChapter = tier.chapterNumber },
            text = {
              Text(
                text = "${tier.chapterNumber}. ${tier.displayName}",
                style = MaterialTheme.typography.labelLarge,
              )
            },
            modifier = Modifier.testTag("chapter_tab_${tier.chapterNumber}"),
          )
        }
      }

      LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 154.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        items(chapterLevels, key = { it.id }) { level ->
          val progress = dashboard.levelProgressMap[level.id]
          val stars = progress?.stars ?: 0

          Card(
            onClick = { onSelectLevel(level.id) },
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
              containerColor = if (progress != null) {
                MaterialTheme.colorScheme.surface
              } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
              },
            ),
            border = BorderStroke(
              width = 1.dp,
              color = if (progress != null) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
              } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
              },
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("level_card_${level.id}"),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "#${level.id}",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = "${level.shape.displayName} • ${level.targetArrows}↗",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              Text(
                text = level.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )

              Spacer(Modifier.height(2.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                  for (s in 1..3) {
                    Icon(
                      imageVector = if (s <= stars) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                      contentDescription = null,
                      tint = if (s <= stars) colors.starGold else MaterialTheme.colorScheme.outline,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
                Text(
                  text = if (progress != null) "${progress.bestScore} pts" else "Par ${level.parMoves}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }
  }
}
