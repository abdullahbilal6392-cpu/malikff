package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ads.AdBannerSlot
import com.example.ads.AdManager
import com.example.game.DifficultyTier
import com.example.game.LevelCatalog
import com.example.ui.theme.LocalMalixColors
import com.example.ui.viewmodel.AppDashboardState

@Composable
fun HomeScreen(
  dashboard: AppDashboardState,
  adManager: AdManager,
  onPlayLevel: (Int) -> Unit,
  onPlayDaily: () -> Unit,
  onOpenChapter: (Int) -> Unit,
  onOpenHowToPlay: () -> Unit,
  onOpenAchievements: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  val colors = LocalMalixColors.current
  val greetingName = dashboard.prefs.nickname.ifBlank { "Strategist" }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .safeDrawingPadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    BoxWithConstraints(
      modifier = Modifier
        .weight(1f)
        .widthIn(max = 920.dp)
        .fillMaxWidth(),
    ) {
      val isWide = maxWidth > 680.dp

      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Header Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "MALIX ARROW",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "Hi, $greetingName",
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Star,
                  contentDescription = "Total Stars",
                  tint = colors.starGold,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "${dashboard.totalStars}/${dashboard.maxStars}",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                )
              }
            }

            IconButton(
              onClick = onOpenSettings,
              modifier = Modifier
                .size(48.dp)
                .testTag("home_settings_button"),
            ) {
              Icon(Icons.Rounded.Settings, contentDescription = "Settings")
            }
          }
        }

        // Hero Banner + Daily Challenge (2 columns on wide screens)
        if (isWide) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            HeroCampaignCard(
              dashboard = dashboard,
              onPlayRecommended = { onPlayLevel(dashboard.recommendedLevelId) },
              modifier = Modifier.weight(1.25f),
            )
            DailyChallengeCard(
              dashboard = dashboard,
              onPlayDaily = onPlayDaily,
              modifier = Modifier.weight(1f),
            )
          }
        } else {
          HeroCampaignCard(
            dashboard = dashboard,
            onPlayRecommended = { onPlayLevel(dashboard.recommendedLevelId) },
          )
          DailyChallengeCard(
            dashboard = dashboard,
            onPlayDaily = onPlayDaily,
          )
        }

        // Quick Actions Strip
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          FilledTonalButton(
            onClick = { onOpenChapter(1) },
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("home_all_levels_button"),
          ) {
            Icon(Icons.Rounded.GridView, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Levels", maxLines = 1)
          }

          FilledTonalButton(
            onClick = onOpenAchievements,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("home_achievements_button"),
          ) {
            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Trophies", maxLines = 1)
          }

          FilledTonalButton(
            onClick = onOpenHowToPlay,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("home_howto_button"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Guide", maxLines = 1)
          }
        }

        // Chapters Section
        Text(
          text = "Campaign Chapters",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          DifficultyTier.entries.forEach { tier ->
            val chapterLevels = LevelCatalog.levels.filter { it.chapter == tier.chapterNumber }
            val completedCount = chapterLevels.count { dashboard.levelProgressMap.containsKey(it.id) }
            val starsEarned = chapterLevels.sumOf { dashboard.levelProgressMap[it.id]?.stars ?: 0 }
            val maxChapterStars = chapterLevels.size * 3
            val isRecommendedTier = dashboard.prefs.ageGroup.defaultTier == tier

            ChapterCard(
              tier = tier,
              completedCount = completedCount,
              totalCount = chapterLevels.size,
              starsEarned = starsEarned,
              maxStars = maxChapterStars,
              isRecommended = isRecommendedTier,
              onClick = { onOpenChapter(tier.chapterNumber) },
            )
          }
        }
      }
    }

    // Non-intrusive bottom banner on Home Hub only (never covers gameplay controls)
    AdBannerSlot(
      adManager = adManager,
      hidden = dashboard.prefs.reducedAdsMode || dashboard.prefs.ageGroup.isChildDirected,
    )
  }
}

@Composable
private fun HeroCampaignCard(
  dashboard: AppDashboardState,
  onPlayRecommended: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val nextLevel = LevelCatalog.metaById(dashboard.recommendedLevelId)
  Card(
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(144.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_splash_hero),
          contentDescription = "Malix Arrow Banner",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color(0xCC0F172A))
              )
            )
            .padding(16.dp),
          contentAlignment = Alignment.BottomStart,
        ) {
          Column {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.primary,
            ) {
              Text(
                text = "NEXT UP • LEVEL ${nextLevel.id}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
            Spacer(Modifier.height(6.dp))
            Text(
              text = nextLevel.title,
              style = MaterialTheme.typography.headlineSmall,
              color = Color.White,
            )
          }
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Total Score: ${dashboard.totalScore}",
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = "${dashboard.levelProgressMap.size}/${LevelCatalog.levels.size} puzzles cleared",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(Modifier.width(12.dp))
        Button(
          onClick = onPlayRecommended,
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
          modifier = Modifier
            .height(48.dp)
            .testTag("home_play_button"),
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("Play")
        }
      }
    }
  }
}

@Composable
private fun DailyChallengeCard(
  dashboard: AppDashboardState,
  onPlayDaily: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = LocalMalixColors.current
  Card(
    onClick = onPlayDaily,
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
    ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)),
    modifier = modifier
      .fillMaxWidth()
      .testTag("home_daily_button"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.size(48.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = if (dashboard.todayDailyCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.CalendarToday,
              contentDescription = "Daily Challenge",
              tint = MaterialTheme.colorScheme.onSecondary,
            )
          }
        }
        Column {
          Text(
            text = "Daily Puzzle • ${dashboard.todayDateKey}",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = if (dashboard.todayDailyCompleted) {
              "Completed! Streak: ${dashboard.dailyCompletions.size} days"
            } else {
              "Solve today's offline puzzle for +1 Hint"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (dashboard.todayDailyCompleted) colors.keyArrow else MaterialTheme.colorScheme.secondary,
      ) {
        Text(
          text = if (dashboard.todayDailyCompleted) "REPLAY" else "PLAY",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSecondary,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
      }
    }
  }
}

@Composable
private fun ChapterCard(
  tier: DifficultyTier,
  completedCount: Int,
  totalCount: Int,
  starsEarned: Int,
  maxStars: Int,
  isRecommended: Boolean,
  onClick: () -> Unit,
) {
  val colors = LocalMalixColors.current
  val rankColor = when (tier) {
    DifficultyTier.STARTER -> Color(0xFFB45309)     // Bronze
    DifficultyTier.CLASSIC -> Color(0xFFD97706)     // Gold
    DifficultyTier.TACTICIAN -> Color(0xFF0284C7)   // Platinum
    DifficultyTier.MASTER -> Color(0xFF7C3AED)      // Master
    DifficultyTier.GRANDMASTER -> Color(0xFFE11D48) // Grandmaster
  }
  val description = when (tier) {
    DifficultyTier.STARTER -> "Levels 1–50 • Grid, Diamond, Cross & Heart • 4–14 arrows"
    DifficultyTier.CLASSIC -> "Levels 51–100 • Crescent Moon, Butterfly & Owl • 16–30 arrows"
    DifficultyTier.TACTICIAN -> "Levels 101–150 • Windmill, Crown & Rocket • 32–50 arrows"
    DifficultyTier.MASTER -> "Levels 151–200 • Hourglass, Owl & Windmill • 52–74 arrows"
    DifficultyTier.GRANDMASTER -> "Levels 201–250 • Moon, Butterfly & Citadel • up to 100 arrows"
  }

  Card(
    onClick = onClick,
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(
      width = if (isRecommended) 1.5.dp else 1.dp,
      color = if (isRecommended) rankColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
    ),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("chapter_card_${tier.chapterNumber}"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = rankColor.copy(alpha = 0.14f),
            ) {
              Text(
                text = "CH ${tier.chapterNumber}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = rankColor,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
              )
            }
            Text(
              text = tier.displayName,
              style = MaterialTheme.typography.titleLarge,
            )
            if (isRecommended) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
              ) {
                Text(
                  text = "SUGGESTED",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
              }
            }
          }
          Spacer(Modifier.height(4.dp))
          Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = null,
            tint = colors.starGold,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "$starsEarned/$maxStars",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          )
        }
      }

      LinearProgressIndicator(
        progress = { if (totalCount == 0) 0f else completedCount.toFloat() / totalCount.toFloat() },
        color = rankColor,
        modifier = Modifier
          .fillMaxWidth()
          .height(7.dp)
          .clip(RoundedCornerShape(4.dp)),
      )
    }
  }
}
