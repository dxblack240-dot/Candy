package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Hardware
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.example.R
import com.example.game.BoosterType
import com.example.game.GameStatus
import com.example.game.GridPos
import com.example.game.LevelObjective
import com.example.game.ProgressSummary
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.SpringBoardStageIcon
import com.example.ui.components.SpringBoardTitleIcon
import com.example.ui.components.liquidGlass
import com.example.ui.game.BoardVisualCue
import com.example.ui.game.CandyBoardCanvas
import com.example.ui.game.GameFeedbackCue
import com.example.ui.game.GameUiState
import com.example.ui.theme.BerryPink
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.MintBurst
import com.example.ui.theme.PlumNight
import com.example.ui.theme.SunGold
import kotlinx.coroutines.flow.SharedFlow

@Composable
fun GameScreen(
  uiState: GameUiState,
  progress: ProgressSummary,
  visualCues: SharedFlow<BoardVisualCue>,
  feedbackCues: SharedFlow<GameFeedbackCue>,
  onCellTap: (GridPos) -> Unit,
  onSwipeSwap: (GridPos, GridPos) -> Unit,
  onActivateBooster: (BoosterType) -> Unit,
  onCancelBooster: () -> Unit,
  onRequestHint: () -> Unit,
  onPause: () -> Unit,
  onResume: () -> Unit,
  onRestart: () -> Unit,
  onNextLevel: () -> Unit,
  onToggleSound: () -> Unit,
  onToggleHaptics: () -> Unit,
  onNavigateToMap: () -> Unit,
  onNavigateHome: () -> Unit,
) {
  val haptic = LocalHapticFeedback.current

  LaunchedEffect(feedbackCues, progress.hapticsEnabled) {
    feedbackCues.collect { cue ->
      if (!progress.hapticsEnabled) return@collect
      when (cue) {
        GameFeedbackCue.SwapTick -> haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        GameFeedbackCue.InvalidBuzz -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        is GameFeedbackCue.ComboImpact -> {
          haptic.performHapticFeedback(
            if (cue.heavy) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove,
          )
        }
      }
    }
  }

  BackHandler {
    when (uiState.status) {
      GameStatus.IDLE -> onPause()
      GameStatus.PAUSED -> onResume()
      GameStatus.WON, GameStatus.LOST -> onNavigateHome()
      GameStatus.ANIMATING -> Unit
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
      val isWideLayout = (maxWidth > maxHeight && maxWidth >= 560.dp) || maxWidth >= 740.dp
      val isCompactHeight = maxHeight < 680.dp

      if (isWideLayout) {
        val sidebarWidth = (maxWidth * 0.36f).coerceIn(250.dp, 360.dp)
        Row(
          modifier = Modifier.fillMaxSize(),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(
            modifier = Modifier
              .width(sidebarWidth)
              .fillMaxHeight()
              .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              GameTopBar(
                uiState = uiState,
                soundEnabled = progress.soundEnabled,
                onPause = onPause,
                onToggleSound = onToggleSound,
              )
              HudStatusPanel(uiState = uiState, compact = false)
            }

            Spacer(Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BoosterButton(
                  icon = Icons.Rounded.Hardware,
                  label = stringResource(R.string.booster_hammer),
                  count = progress.hammerCount,
                  armed = uiState.activeBooster == BoosterType.HAMMER,
                  enabled = uiState.status == GameStatus.IDLE && progress.hammerCount > 0,
                  accentColor = BerryPink,
                  onClick = { onActivateBooster(BoosterType.HAMMER) },
                  modifier = Modifier.weight(1f).testTag("booster_hammer"),
                )
                BoosterButton(
                  icon = Icons.Rounded.Shuffle,
                  label = stringResource(R.string.booster_shuffle),
                  count = progress.shuffleCount,
                  armed = false,
                  enabled = uiState.status == GameStatus.IDLE && progress.shuffleCount > 0,
                  accentColor = MintBurst,
                  onClick = { onActivateBooster(BoosterType.SHUFFLE) },
                  modifier = Modifier.weight(1f).testTag("booster_shuffle"),
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BoosterButton(
                  icon = Icons.Rounded.AutoAwesome,
                  label = stringResource(R.string.booster_bomb),
                  count = progress.bombCount,
                  armed = uiState.activeBooster == BoosterType.COLOR_BOMB,
                  enabled = uiState.status == GameStatus.IDLE && progress.bombCount > 0,
                  accentColor = SunGold,
                  onClick = { onActivateBooster(BoosterType.COLOR_BOMB) },
                  modifier = Modifier.weight(1f).testTag("booster_bomb"),
                )
                BoosterButton(
                  icon = Icons.Rounded.Lightbulb,
                  label = stringResource(R.string.booster_hint),
                  count = null,
                  armed = uiState.hintMove != null,
                  enabled = uiState.status == GameStatus.IDLE,
                  accentColor = Color(0xFF42B4FF),
                  onClick = onRequestHint,
                  modifier = Modifier.weight(1f).testTag("booster_hint"),
                )
              }
            }
          }

          BoxWithConstraints(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight(),
            contentAlignment = Alignment.Center,
          ) {
            val boardSide = min(maxWidth, maxHeight).coerceAtMost(620.dp)
            Box(modifier = Modifier.size(boardSide), contentAlignment = Alignment.Center) {
              CandyBoardCanvas(
                board = uiState.board,
                selectedPos = uiState.selectedPos,
                hintMove = uiState.hintMove,
                visualCues = visualCues,
                onCellTap = onCellTap,
                onSwipeSwap = onSwipeSwap,
                modifier = Modifier.fillMaxSize(),
              )
              BoardOverlayBanners(
                uiState = uiState,
                onCancelBooster = onCancelBooster,
              )
            }
          }
        }
      } else {
        Column(
          modifier = Modifier.fillMaxSize(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(
            modifier = Modifier
              .widthIn(max = 540.dp)
              .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 10.dp),
          ) {
            GameTopBar(
              uiState = uiState,
              soundEnabled = progress.soundEnabled,
              onPause = onPause,
              onToggleSound = onToggleSound,
            )
            HudStatusPanel(uiState = uiState, compact = isCompactHeight)
          }

          BoxWithConstraints(
            modifier = Modifier
              .widthIn(max = 540.dp)
              .fillMaxWidth()
              .weight(1f)
              .padding(vertical = if (isCompactHeight) 4.dp else 8.dp),
            contentAlignment = Alignment.Center,
          ) {
            val boardSide = min(maxWidth, maxHeight)
            Box(modifier = Modifier.size(boardSide), contentAlignment = Alignment.Center) {
              CandyBoardCanvas(
                board = uiState.board,
                selectedPos = uiState.selectedPos,
                hintMove = uiState.hintMove,
                visualCues = visualCues,
                onCellTap = onCellTap,
                onSwipeSwap = onSwipeSwap,
                modifier = Modifier.fillMaxSize(),
              )
              BoardOverlayBanners(
                uiState = uiState,
                onCancelBooster = onCancelBooster,
              )
            }
          }

          Row(
            modifier = Modifier
              .widthIn(max = 540.dp)
              .fillMaxWidth()
              .padding(bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            BoosterButton(
              icon = Icons.Rounded.Hardware,
              label = stringResource(R.string.booster_hammer),
              count = progress.hammerCount,
              armed = uiState.activeBooster == BoosterType.HAMMER,
              enabled = uiState.status == GameStatus.IDLE && progress.hammerCount > 0,
              accentColor = BerryPink,
              onClick = { onActivateBooster(BoosterType.HAMMER) },
              compact = isCompactHeight,
              modifier = Modifier.weight(1f).testTag("booster_hammer"),
            )
            BoosterButton(
              icon = Icons.Rounded.Shuffle,
              label = stringResource(R.string.booster_shuffle),
              count = progress.shuffleCount,
              armed = false,
              enabled = uiState.status == GameStatus.IDLE && progress.shuffleCount > 0,
              accentColor = MintBurst,
              onClick = { onActivateBooster(BoosterType.SHUFFLE) },
              compact = isCompactHeight,
              modifier = Modifier.weight(1f).testTag("booster_shuffle"),
            )
            BoosterButton(
              icon = Icons.Rounded.AutoAwesome,
              label = stringResource(R.string.booster_bomb),
              count = progress.bombCount,
              armed = uiState.activeBooster == BoosterType.COLOR_BOMB,
              enabled = uiState.status == GameStatus.IDLE && progress.bombCount > 0,
              accentColor = SunGold,
              onClick = { onActivateBooster(BoosterType.COLOR_BOMB) },
              compact = isCompactHeight,
              modifier = Modifier.weight(1f).testTag("booster_bomb"),
            )
            BoosterButton(
              icon = Icons.Rounded.Lightbulb,
              label = stringResource(R.string.booster_hint),
              count = null,
              armed = uiState.hintMove != null,
              enabled = uiState.status == GameStatus.IDLE,
              accentColor = Color(0xFF42B4FF),
              onClick = onRequestHint,
              compact = isCompactHeight,
              modifier = Modifier.weight(1f).testTag("booster_hint"),
            )
          }
        }
      }
    }

    when (uiState.status) {
      GameStatus.WON -> {
        WinDialog(
          uiState = uiState,
          onNextLevel = onNextLevel,
          onReplay = onRestart,
          onBackToMap = onNavigateToMap,
        )
      }
      GameStatus.LOST -> {
        LoseDialog(
          uiState = uiState,
          onRetry = onRestart,
          onHome = onNavigateHome,
        )
      }
      GameStatus.PAUSED -> {
        PauseDialog(
          stageNumber = if (uiState.isInfinityMarathon) uiState.infinityWave else uiState.levelConfig.levelNumber,
          isInfinity = uiState.isInfinityMarathon,
          soundEnabled = progress.soundEnabled,
          hapticsEnabled = progress.hapticsEnabled,
          onResume = onResume,
          onRestart = onRestart,
          onToggleSound = onToggleSound,
          onToggleHaptics = onToggleHaptics,
          onQuit = onNavigateHome,
        )
      }
      GameStatus.IDLE, GameStatus.ANIMATING -> Unit
    }
  }
}

@Composable
private fun GameTopBar(
  uiState: GameUiState,
  soundEnabled: Boolean,
  onPause: () -> Unit,
  onToggleSound: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    LiquidGlassIconButton(
      onClick = onPause,
      modifier = Modifier.testTag("game_pause_button"),
    ) {
      Icon(
        imageVector = Icons.Rounded.Pause,
        contentDescription = stringResource(R.string.pause_title),
        tint = Color.White,
      )
    }

    // Liquid Glass stage pill with SpringBoard stage icon backdrop
    LiquidGlassCard(
      cornerRadius = 26.dp,
      tintColor = Color(0xFF3E1C6D),
      tintAlpha = 0.50f,
      accentRimColor = if (uiState.isInfinityMarathon) MintBurst else BerryPink,
      elevation = 8.dp,
    ) {
      Row(
        modifier = Modifier.padding(start = 6.dp, end = 16.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (uiState.isInfinityMarathon) {
          SpringBoardTitleIcon(
            icon = Icons.Rounded.AllInclusive,
            contentDescription = null,
            size = 32.dp,
            topColor = MintBurst,
            bottomColor = Color(0xFF0077CC),
            accentColor = Color.White,
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = "Infinity • Gel. ${uiState.infinityWave}",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold,
          )
        } else {
          SpringBoardStageIcon(
            stageNumber = uiState.levelConfig.levelNumber,
            unlocked = true,
            isCurrent = true,
            size = 32.dp,
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.level_label, uiState.levelConfig.levelNumber),
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }

    LiquidGlassIconButton(
      onClick = onToggleSound,
      accentRimColor = if (soundEnabled) SunGold else Color.White.copy(alpha = 0.4f),
      modifier = Modifier.testTag("game_sound_toggle"),
    ) {
      Icon(
        imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
        contentDescription = stringResource(if (soundEnabled) R.string.sound_on else R.string.sound_off),
        tint = if (soundEnabled) SunGold else Color.White.copy(alpha = 0.55f),
      )
    }
  }
}

@Composable
private fun BoxScope.BoardOverlayBanners(
  uiState: GameUiState,
  onCancelBooster: () -> Unit,
) {
  AnimatedVisibility(
    visible = uiState.comboBanner != null,
    enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
    exit = scaleOut() + fadeOut(),
    modifier = Modifier
      .align(Alignment.TopCenter)
      .padding(top = 12.dp),
  ) {
    Box(
      modifier = Modifier
        .clip(RoundedCornerShape(50))
        .background(Brush.horizontalGradient(listOf(SunGold, Color(0xFFFFD84D))))
        .liquidGlass(
          cornerRadius = 24.dp,
          tintColor = SunGold,
          tintAlpha = 0.2f,
          accentRimColor = Color.White,
          borderWidth = 1.6.dp,
        )
        .padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
      Text(
        text = uiState.comboBanner.orEmpty(),
        style = MaterialTheme.typography.titleLarge,
        color = PlumNight,
        fontWeight = FontWeight.Bold,
      )
    }
  }

  val bannerText = when (uiState.activeBooster) {
    BoosterType.HAMMER -> stringResource(R.string.booster_hammer_active)
    BoosterType.COLOR_BOMB -> stringResource(R.string.booster_bomb_active)
    else -> uiState.statusNotice
  }
  AnimatedVisibility(
    visible = bannerText != null,
    enter = fadeIn() + scaleIn(),
    exit = fadeOut() + scaleOut(),
    modifier = Modifier
      .align(Alignment.BottomCenter)
      .padding(bottom = 12.dp),
  ) {
    LiquidGlassCard(
      cornerRadius = 24.dp,
      tintColor = PlumNight,
      tintAlpha = 0.72f,
      accentRimColor = MintBurst,
      borderWidth = 1.4.dp,
      elevation = 10.dp,
    ) {
      Row(
        modifier = Modifier.padding(
          start = 16.dp,
          end = if (uiState.activeBooster != null) 6.dp else 16.dp,
          top = 8.dp,
          bottom = 8.dp,
        ),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = bannerText.orEmpty(),
          style = MaterialTheme.typography.labelLarge,
          color = Color.White,
        )
        if (uiState.activeBooster != null) {
          Spacer(Modifier.width(6.dp))
          IconButton(
            onClick = onCancelBooster,
            modifier = Modifier.size(32.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Batal",
              tint = Color.White,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HudStatusPanel(
  uiState: GameUiState,
  compact: Boolean,
) {
  val config = uiState.levelConfig
  val displayedObjectiveScore = if (uiState.isInfinityMarathon) uiState.waveScore else uiState.score
  val star1 = config.starThresholds.first.coerceAtLeast(1)
  val star2 = config.starThresholds.second.coerceAtLeast(1)
  val star3 = config.starThresholds.third.coerceAtLeast(1)

  val objectiveFraction = when (val obj = config.objective) {
    is LevelObjective.Score -> {
      val denom = if (uiState.isInfinityMarathon) obj.targetScore.coerceAtLeast(1) else star3
      (displayedObjectiveScore.toFloat() / denom.toFloat()).coerceIn(0f, 1f)
    }
    is LevelObjective.ClearJelly -> {
      val total = uiState.totalJellies.coerceAtLeast(1)
      ((total - uiState.jelliesRemaining).toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }
  }

  val animatedFraction by animateFloatAsState(
    targetValue = objectiveFraction,
    animationSpec = spring(stiffness = Spring.StiffnessLow),
    label = "objectiveBar",
  )

  val activeStars = when {
    displayedObjectiveScore >= star3 -> 3
    displayedObjectiveScore >= star2 -> 2
    displayedObjectiveScore >= star1 -> 1
    else -> 0
  }

  val lowMoves = uiState.movesLeft <= 5
  val metricStyle = if (compact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge

  LiquidGlassCard(
    cornerRadius = 24.dp,
    tintColor = Color(0xFF3C1A6B),
    tintAlpha = 0.48f,
    accentRimColor = Color(0xFFFF8EC4),
    elevation = 10.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = if (compact) 8.dp else 10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(horizontalAlignment = Alignment.Start) {
          Text(
            text = stringResource(R.string.moves_label),
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFE0CCF7),
          )
          Text(
            text = uiState.movesLeft.toString(),
            style = metricStyle,
            color = if (lowMoves) DangerCoral else Color.White,
            modifier = Modifier.testTag("hud_moves_text"),
          )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          when (val obj = config.objective) {
            is LevelObjective.ClearJelly -> {
              Text(
                text = stringResource(R.string.jelly_label),
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFFFB3DB),
              )
              Text(
                text = "${uiState.jelliesRemaining}/${uiState.totalJellies}",
                style = MaterialTheme.typography.headlineMedium,
                color = if (uiState.jelliesRemaining == 0) MintBurst else Color.White,
              )
            }
            is LevelObjective.Score -> {
              if (uiState.isInfinityMarathon) {
                Text(
                  text = stringResource(R.string.target_label),
                  style = MaterialTheme.typography.labelSmall,
                  color = MintBurst,
                )
                Text(
                  text = "${formatCompactScore(displayedObjectiveScore)} / ${formatCompactScore(obj.targetScore)}",
                  style = MaterialTheme.typography.headlineMedium,
                  color = if (displayedObjectiveScore >= obj.targetScore) MintBurst else Color.White,
                )
              } else {
                val chasingThreeStar = displayedObjectiveScore >= star1
                val goalValue = if (chasingThreeStar) star3 else star1
                Text(
                  text = if (chasingThreeStar) "Target ★ ✓ • Kejar 3★" else "Target (1★)",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (chasingThreeStar) MintBurst else Color(0xFFE0CCF7),
                )
                Text(
                  text = "${formatCompactScore(displayedObjectiveScore)} / ${formatCompactScore(goalValue)}",
                  style = MaterialTheme.typography.headlineMedium,
                  color = if (chasingThreeStar) MintBurst else Color.White,
                )
              }
            }
          }
        }

        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = if (uiState.isInfinityMarathon) "Total (x${String.format("%.2f", uiState.infinityMultiplier)})" else stringResource(R.string.score_label),
            style = MaterialTheme.typography.labelSmall,
            color = SunGold,
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (!uiState.isInfinityMarathon) {
              for (i in 1..3) {
                Icon(
                  imageVector = if (i <= activeStars) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                  contentDescription = null,
                  tint = if (i <= activeStars) SunGold else Color.White.copy(alpha = 0.28f),
                  modifier = Modifier.size(14.dp),
                )
              }
              Spacer(Modifier.width(4.dp))
            }
            Text(
              text = formatCompactScore(uiState.score),
              style = metricStyle,
              color = SunGold,
              modifier = Modifier.testTag("hud_score_text"),
            )
          }
        }
      }

      Spacer(Modifier.height(if (compact) 6.dp else 8.dp))

      BoxWithConstraints(
        modifier = Modifier
          .fillMaxWidth()
          .height(if (compact) 8.dp else 10.dp)
          .clip(RoundedCornerShape(5.dp))
          .background(PlumNight.copy(alpha = 0.72f)),
      ) {
        val barWidth = maxWidth
        Box(
          modifier = Modifier
            .fillMaxWidth(animatedFraction)
            .fillMaxHeight()
            .clip(RoundedCornerShape(5.dp))
            .background(
              Brush.horizontalGradient(listOf(BerryPink, SunGold, MintBurst)),
            ),
        )
        if (!uiState.isInfinityMarathon && config.objective is LevelObjective.Score) {
          val m1 = (star1.toFloat() / star3.toFloat()).coerceIn(0.05f, 0.95f)
          val m2 = (star2.toFloat() / star3.toFloat()).coerceIn(0.05f, 0.95f)
          Box(
            modifier = Modifier
              .padding(start = barWidth * m1)
              .width(2.dp)
              .fillMaxHeight()
              .background(Color.White.copy(alpha = 0.85f)),
          )
          Box(
            modifier = Modifier
              .padding(start = barWidth * m2)
              .width(2.dp)
              .fillMaxHeight()
              .background(Color.White.copy(alpha = 0.65f)),
          )
        }
      }
    }
  }
}

@Composable
private fun BoosterButton(
  icon: ImageVector,
  label: String,
  count: Int?,
  armed: Boolean,
  enabled: Boolean,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  compact: Boolean = false,
) {
  LiquidGlassCard(
    cornerRadius = 18.dp,
    tintColor = if (armed) accentColor else Color(0xFF3E1C6D),
    tintAlpha = when {
      armed -> 0.82f
      enabled -> 0.46f
      else -> 0.25f
    },
    accentRimColor = if (armed) Color.White else accentColor.copy(alpha = if (enabled) 0.8f else 0.25f),
    borderWidth = if (armed) 2.dp else 1.2.dp,
    elevation = if (armed) 12.dp else 6.dp,
    onClick = onClick,
    enabled = enabled,
    modifier = modifier.height(if (compact) 54.dp else 62.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 4.dp, vertical = 5.dp),
    ) {
      Column(
        modifier = Modifier.align(Alignment.Center),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = if (armed) PlumNight else if (enabled) accentColor else Color.White.copy(alpha = 0.35f),
          modifier = Modifier.size(if (compact) 20.dp else 22.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = if (armed) PlumNight else if (enabled) Color.White else Color.White.copy(alpha = 0.4f),
          maxLines = 1,
        )
      }

      if (count != null) {
        Surface(
          color = PlumNight.copy(alpha = 0.9f),
          shape = CircleShape,
          modifier = Modifier
            .align(Alignment.TopEnd)
            .size(19.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = count.toString(),
              style = MaterialTheme.typography.labelSmall,
              color = SunGold,
            )
          }
        }
      }
    }
  }
}
