package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Square
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ads.AdStatus
import com.example.game.AgeGroup
import com.example.ui.theme.LocalMalixColors
import com.example.ui.viewmodel.AppDashboardState
import com.example.ui.viewmodel.MainViewModel

@Composable
fun AchievementsScreen(
  dashboard: AppDashboardState,
  onBack: () -> Unit,
) {
  val colors = LocalMalixColors.current
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .safeDrawingPadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 760.dp)
        .fillMaxSize(),
    ) {
      ScreenHeader(title = "Achievements", onBack = onBack, backTag = "achievements_back")

      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        val unlockedCount = dashboard.achievements.count { it.unlocked }
        Text(
          text = "$unlockedCount of ${dashboard.achievements.size} trophies unlocked",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
        )

        dashboard.achievements.forEach { item ->
          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
              containerColor = if (item.unlocked) {
                MaterialTheme.colorScheme.surface
              } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
              },
            ),
            border = BorderStroke(
              1.dp,
              if (item.unlocked) colors.starGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
            ),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    imageVector = if (item.unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = if (item.unlocked) colors.starGold else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Column {
                    Text(item.def.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                      item.def.description,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                  Text(
                    text = "+${item.def.rewardHints} Hint",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  )
                }
              }

              LinearProgressIndicator(
                progress = { (item.progress.toFloat() / item.def.target.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(6.dp)
                  .clip(RoundedCornerShape(3.dp)),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun HowToPlayScreen(onBack: () -> Unit) {
  val colors = LocalMalixColors.current
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .safeDrawingPadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 760.dp)
        .fillMaxSize(),
    ) {
      ScreenHeader(title = "How to Play", onBack = onBack, backTag = "howto_back")

      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        GuideRuleCard(
          icon = Icons.AutoMirrored.Rounded.ArrowForward,
          tint = colors.standardArrow,
          title = "Standard Cyan Arrow",
          body = "Tap any arrow whose path to the board edge is completely clear. It will launch smoothly off the grid!",
        )
        GuideRuleCard(
          icon = Icons.Rounded.Refresh,
          tint = colors.rotatableArrow,
          title = "Rotatable Gold Arrow (90°)",
          body = "Gold arrows have a corner ↻ icon. Switch to Rotate 90° mode (or tap their ↻ badge) to turn them clockwise.",
        )
        GuideRuleCard(
          icon = Icons.Rounded.Square,
          tint = colors.stoneHighlight,
          title = "Slate Stone Blocker",
          body = "Immovable slate tiles block arrow paths. Clear around them or rotate arrows into open corridors.",
        )
        GuideRuleCard(
          icon = Icons.Rounded.Key,
          tint = colors.keyArrow,
          title = "Emerald Key & Coral Lock",
          body = "Coral padlocked tiles cannot move until ALL Emerald Key arrows have exited the board.",
        )
        GuideRuleCard(
          icon = Icons.Rounded.AutoAwesome,
          tint = colors.prismBeam,
          title = "Crystal Mirror Prisms (/ and \\)",
          body = "Sliding into a crystal prism bends the arrow's path by 90° along the mirror angle toward a new exit!",
        )
      }
    }
  }
}

@Composable
private fun GuideRuleCard(
  icon: ImageVector,
  tint: Color,
  title: String,
  body: String,
) {
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = tint.copy(alpha = 0.2f),
        modifier = Modifier.size(44.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(imageVector = icon, contentDescription = null, tint = tint)
        }
      }
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        Text(
          body,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun SettingsAndAboutScreen(
  dashboard: AppDashboardState,
  adStatus: AdStatus,
  viewModel: MainViewModel,
  onBack: () -> Unit,
) {
  val prefs = dashboard.prefs
  var nicknameInput by remember(prefs.nickname) { mutableStateOf(prefs.nickname) }
  var selectedAge by remember(prefs.ageGroup) { mutableStateOf(prefs.ageGroup) }
  var showResetConfirm by remember { mutableStateOf(false) }
  var showLicensesDialog by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .safeDrawingPadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 760.dp)
        .fillMaxSize(),
    ) {
      ScreenHeader(title = "Settings & About", onBack = onBack, backTag = "settings_back")

      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Player Profile Section
        SectionCard(title = "Player Profile (Local Only)") {
          OutlinedTextField(
            value = nicknameInput,
            onValueChange = { if (it.length <= 16) nicknameInput = it },
            label = { Text("Nickname (Optional)") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(Modifier.height(10.dp))
          Text(
            text = "Age Group (sets starting guide & ad treatment)",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            AgeGroup.entries.forEach { group ->
              val active = selectedAge == group
              OutlinedButton(
                onClick = {
                  selectedAge = group
                  viewModel.updateProfile(nicknameInput, group)
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                  containerColor = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                ),
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp),
              ) {
                Text(group.label, maxLines = 1)
              }
            }
          }
          Spacer(Modifier.height(8.dp))
          Button(
            onClick = { viewModel.updateProfile(nicknameInput, selectedAge) },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("settings_save_profile"),
          ) {
            Text("Save Profile")
          }
        }

        // Audio & Gameplay Preferences
        SectionCard(title = "Audio, Visuals & Controls") {
          SettingSwitchRow("Sound Effects", "Crisp tile & chime audio", prefs.sfxEnabled, viewModel::setSfx)
          HorizontalDivider()
          SettingSwitchRow("Ambient Music", "Soft focus synth loop", prefs.musicEnabled, viewModel::setMusic)
          HorizontalDivider()
          SettingSwitchRow("Haptic Feedback", "Subtle vibration on taps & blocks", prefs.hapticsEnabled, viewModel::setHaptics)
          HorizontalDivider()
          SettingSwitchRow("Dark Studio Theme", "Midnight slate vs Ivory studio", prefs.darkModeEnabled, viewModel::setDarkMode)
          HorizontalDivider()
          SettingSwitchRow("Path Preview Helper", "Shows dotted ray for selected arrows", prefs.pathPreviewEnabled, viewModel::setPathPreview)
        }

        // Privacy & Advertising Controls
        SectionCard(title = "Privacy & Advertising") {
          SettingSwitchRow(
            title = "Non-Personalized Ads Only",
            subtitle = "Disables interest-based ad targeting",
            checked = prefs.nonPersonalizedAdsOnly || prefs.ageGroup.isChildDirected,
            onCheckedChange = viewModel::setNonPersonalizedAds,
          )
          HorizontalDivider()
          SettingSwitchRow(
            title = "Minimal Ads Mode",
            subtitle = "Hides home banner & skips break interstitials",
            checked = prefs.reducedAdsMode,
            onCheckedChange = viewModel::setReducedAds,
          )
          Spacer(Modifier.height(8.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Text(
              text = "AdMob Mode: ${if (adStatus.testMode) "Official Google Test IDs" else "Production"} • ${if (adStatus.isOnline) "Online" else "Offline"}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        // About & Developer Attribution (Mandatory exact text)
        SectionCard(title = "About Malix Arrow") {
          Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = stringResource(R.string.about_attribution),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
              )
              Text(
                text = "Developer: Muhammad Abdullah Malik\nVersion: ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = stringResource(R.string.copyright_notice),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "Support Contact: Pending configuration by publisher\nPrivacy Policy Link: Pending configuration by publisher",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Spacer(Modifier.height(10.dp))
          OutlinedButton(
            onClick = { showLicensesDialog = true },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("settings_licenses_button"),
          ) {
            Text("Third-Party Licenses & Notices")
          }
        }

        // Reset Progress
        OutlinedButton(
          onClick = { showResetConfirm = true },
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("settings_reset_button"),
        ) {
          Icon(Icons.Rounded.DeleteForever, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Reset All Local Progress")
        }

        Spacer(Modifier.height(16.dp))
      }
    }
  }

  if (showResetConfirm) {
    AlertDialog(
      onDismissRequest = { showResetConfirm = false },
      title = { Text("Reset Local Progress?") },
      text = { Text("This permanently deletes saved stars, scores, daily streaks, and local preferences on this device.") },
      confirmButton = {
        Button(
          onClick = {
            showResetConfirm = false
            viewModel.resetAllProgress()
            onBack()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text("Reset Everything")
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetConfirm = false }) {
          Text("Cancel")
        }
      },
    )
  }

  if (showLicensesDialog) {
    AlertDialog(
      onDismissRequest = { showLicensesDialog = false },
      title = { Text("Third-Party Acknowledgements") },
      text = {
        Text(
          "• AndroidX, Jetpack Compose, Material 3, Room & Navigation (Apache License 2.0)\n" +
            "• Kotlin Coroutines & Standard Library (Apache License 2.0)\n" +
            "• Space Grotesk, Plus Jakarta Sans & JetBrains Mono fonts (SIL Open Font License 1.1)\n" +
            "• Google Mobile Ads SDK (Google APIs Terms of Service)\n\n" +
            "All Malix Arrow game logic, levels, synthesized audio, and original graphics are original works."
        )
      },
      confirmButton = {
        TextButton(onClick = { showLicensesDialog = false }) {
          Text("Close")
        }
      },
    )
  }
}

@Composable
private fun ScreenHeader(
  title: String,
  onBack: () -> Unit,
  backTag: String,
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
        .testTag(backTag),
    ) {
      Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
    }
    Text(
      text = title,
      style = MaterialTheme.typography.headlineSmall,
      modifier = Modifier.padding(start = 6.dp),
    )
  }
}

@Composable
private fun SectionCard(
  title: String,
  content: @Composable () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
      )
      Spacer(Modifier.height(10.dp))
      content()
    }
  }
}

@Composable
private fun SettingSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
      Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}
