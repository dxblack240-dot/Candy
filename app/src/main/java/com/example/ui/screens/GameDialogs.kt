package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SentimentDissatisfied
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.SpringBoardStageIcon
import com.example.ui.components.SpringBoardTitleIcon
import com.example.ui.game.GameUiState
import com.example.ui.theme.BerryPink
import com.example.ui.theme.BerryPinkDark
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.MintBurst
import com.example.ui.theme.PlumDeep
import com.example.ui.theme.PlumNight
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunGoldDark

@Composable
fun WinDialog(
  uiState: GameUiState,
  onNextLevel: () -> Unit,
  onReplay: () -> Unit,
  onBackToMap: () -> Unit,
) {
  Dialog(
    onDismissRequest = {},
    properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
  ) {
    LiquidGlassCard(
      cornerRadius = 28.dp,
      tintColor = PlumDeep,
      tintAlpha = 0.72f,
      accentRimColor = SunGold,
      borderWidth = 1.8.dp,
      elevation = 16.dp,
      modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        SpringBoardTitleIcon(
          icon = Icons.Rounded.EmojiEvents,
          contentDescription = null,
          size = 56.dp,
          topColor = SunGold,
          bottomColor = SunGoldDark,
          accentColor = Color.White,
        )
        Spacer(Modifier.height(10.dp))
        Text(
          text = stringResource(R.string.level_complete_title),
          style = MaterialTheme.typography.headlineLarge,
          color = SunGold,
          textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          for (i in 1..3) {
            Icon(
              imageVector = if (i <= uiState.earnedStars) Icons.Rounded.Star else Icons.Rounded.StarOutline,
              contentDescription = null,
              tint = if (i <= uiState.earnedStars) SunGold else Color.White.copy(alpha = 0.28f),
              modifier = Modifier.size(44.dp),
            )
          }
        }
        Spacer(Modifier.height(12.dp))
        Text(
          text = "${stringResource(R.string.score_label)}: ${uiState.score}",
          style = MaterialTheme.typography.headlineMedium,
          color = Color.White,
        )
        Spacer(Modifier.height(20.dp))
        Button(
          onClick = onNextLevel,
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .shadow(10.dp, RoundedCornerShape(27.dp), spotColor = BerryPink)
            .testTag("win_next_level_button"),
          shape = RoundedCornerShape(27.dp),
          colors = ButtonDefaults.buttonColors(containerColor = BerryPink),
        ) {
          Text(
            text = stringResource(R.string.next_level),
            style = MaterialTheme.typography.titleMedium,
          )
        }
        if (uiState.earnedStars < 3) {
          Spacer(Modifier.height(10.dp))
          OutlinedButton(
            onClick = onReplay,
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("win_replay_button"),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.2.dp, MintBurst),
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = null,
              tint = MintBurst,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.restart_level),
              color = MintBurst,
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
          onClick = onBackToMap,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
          shape = RoundedCornerShape(24.dp),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.42f)),
        ) {
          Text(
            text = stringResource(R.string.back_to_map),
            color = Color.White,
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
  }
}

@Composable
fun LoseDialog(
  uiState: GameUiState,
  onRetry: () -> Unit,
  onHome: () -> Unit,
) {
  Dialog(
    onDismissRequest = {},
    properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
  ) {
    LiquidGlassCard(
      cornerRadius = 28.dp,
      tintColor = PlumDeep,
      tintAlpha = 0.72f,
      accentRimColor = DangerCoral,
      borderWidth = 1.8.dp,
      elevation = 16.dp,
      modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        SpringBoardTitleIcon(
          icon = Icons.Rounded.SentimentDissatisfied,
          contentDescription = null,
          size = 54.dp,
          topColor = DangerCoral,
          bottomColor = Color(0xFF9E0022),
          accentColor = Color.White,
        )
        Spacer(Modifier.height(10.dp))
        Text(
          text = stringResource(R.string.level_failed_title),
          style = MaterialTheme.typography.headlineLarge,
          color = DangerCoral,
          textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
          text = if (uiState.isInfinityMarathon) {
            "Gelombang ${uiState.infinityWave} • Skor ${uiState.score}"
          } else {
            "${stringResource(R.string.score_label)}: ${uiState.score}"
          },
          style = MaterialTheme.typography.titleLarge,
          color = Color.White,
          textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))
        Button(
          onClick = onRetry,
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("lose_retry_button"),
          shape = RoundedCornerShape(27.dp),
          colors = ButtonDefaults.buttonColors(containerColor = MintBurst, contentColor = PlumNight),
        ) {
          Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.retry_level),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
          onClick = onHome,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
          shape = RoundedCornerShape(24.dp),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.42f)),
        ) {
          Text(
            text = stringResource(R.string.back_to_home),
            color = Color.White,
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
  }
}

@Composable
fun PauseDialog(
  stageNumber: Int,
  isInfinity: Boolean,
  soundEnabled: Boolean,
  hapticsEnabled: Boolean,
  onResume: () -> Unit,
  onRestart: () -> Unit,
  onToggleSound: () -> Unit,
  onToggleHaptics: () -> Unit,
  onQuit: () -> Unit,
) {
  Dialog(onDismissRequest = onResume) {
    LiquidGlassCard(
      cornerRadius = 28.dp,
      tintColor = PlumDeep,
      tintAlpha = 0.72f,
      accentRimColor = Color.White.copy(alpha = 0.7f),
      borderWidth = 1.6.dp,
      elevation = 16.dp,
      modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        if (isInfinity) {
          SpringBoardTitleIcon(
            icon = Icons.Rounded.AllInclusive,
            contentDescription = null,
            size = 48.dp,
            topColor = MintBurst,
            bottomColor = Color(0xFF0077CC),
            accentColor = Color.White,
          )
        } else {
          SpringBoardStageIcon(
            stageNumber = stageNumber,
            unlocked = true,
            isCurrent = true,
            size = 48.dp,
          )
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Pause,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.size(20.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.pause_title),
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
          )
        }
        Spacer(Modifier.height(16.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(if (soundEnabled) R.string.sound_on else R.string.sound_off),
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
          )
          Switch(
            checked = soundEnabled,
            onCheckedChange = { onToggleSound() },
            colors = SwitchDefaults.colors(checkedThumbColor = PlumNight, checkedTrackColor = SunGold),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(if (hapticsEnabled) R.string.haptics_on else R.string.haptics_off),
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
          )
          Switch(
            checked = hapticsEnabled,
            onCheckedChange = { onToggleHaptics() },
            colors = SwitchDefaults.colors(checkedThumbColor = PlumNight, checkedTrackColor = MintBurst),
          )
        }

        Spacer(Modifier.height(18.dp))

        Button(
          onClick = onResume,
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("pause_resume_button"),
          shape = RoundedCornerShape(26.dp),
          colors = ButtonDefaults.buttonColors(containerColor = BerryPink),
        ) {
          Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text(text = stringResource(R.string.resume_game), style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
          onClick = onRestart,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
          shape = RoundedCornerShape(24.dp),
          border = BorderStroke(1.2.dp, MintBurst),
        ) {
          Text(text = stringResource(R.string.restart_level), color = MintBurst)
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
          onClick = onQuit,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
          shape = RoundedCornerShape(24.dp),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
        ) {
          Text(text = stringResource(R.string.back_to_home), color = Color.White)
        }
      }
    }
  }
}
