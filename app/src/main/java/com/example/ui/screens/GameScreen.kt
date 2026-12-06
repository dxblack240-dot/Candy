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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.game.BoosterType
import com.example.game.GameStatus
import com.example.game.GridPos
import com.example.game.LevelObjective
import com.example.game.ProgressSummary
import com.example.ui.game.BoardVisualCue
import com.example.ui.game.CandyBoardCanvas
import com.example.ui.game.GameFeedbackCue
import com.example.ui.game.GameUiState
import com.example.ui.theme.BerryPink
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.MintBurst
import com.example.ui.theme.PlumCard
import com.example.ui.theme.PlumDeep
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
    Image(
      painter = painterResource(id = R.drawable.img_candy_backdrop_1796536971762),
      contentDescription = null,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(
              PlumNight.copy(alpha = 0.80f),
              PlumNight.copy(alpha = 0.72f),
              PlumNight.copy(alpha = 0.90f),
            ),
          ),
        ),
    )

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
        // Adaptive Side-by-Side Pane for Landscape Phones, Unfolded Foldables, and Tablets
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

            // 2x2 Booster Grid for wide sidebars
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

          // Right Playfield sized dynamically to max available square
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
        // Adaptive Portrait Layout (scales seamlessly from compact 5" phones to large tablets)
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
    IconButton(
      onClick = onPause,
      modifier = Modifier
        .size(48.dp)
        .clip(CircleShape)
        .background(PlumCard.copy(alpha = 0.9f))
        .testTag("game_pause_button"),
    ) {
      Icon(
        imageVector = Icons.Rounded.Pause,
        contentDescription = stringResource(R.string.pause_title),
        tint = Color.White,
      )
    }

    Surface(
      color = PlumCard.copy(alpha = 0.92f),
      shape = RoundedCornerShape(50),
      border = BorderStroke(
        1.2.dp,
        if (uiState.isInfinityMarathon) MintBurst else BerryPink.copy(alpha = 0.7f),
      ),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (uiState.isInfinityMarathon) {
          Icon(
            imageVector = Icons.Rounded.AllInclusive,
            contentDescription = null,
            tint = MintBurst,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = "Infinity • Gel. ${uiState.infinityWave}",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
          )
        } else {
          Text(
            text = stringResource(R.string.level_label, uiState.levelConfig.levelNumber),
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
          )
        }
      }
    }

    IconButton(
      onClick = onToggleSound,
      modifier = Modifier
        .size(48.dp)
        .clip(CircleShape)
        .background(PlumCard.copy(alpha = 0.9f))
        .testTag("game_sound_toggle"),
    ) {
      Icon(
        imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
        contentDescription = stringResource(if (soundEnabled) R.string.sound_on else R.string.sound_off),
        tint = if (soundEnabled) SunGold else Color.White.copy(alpha = 0.5f),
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
    Surface(
      color = SunGold,
      shape = RoundedCornerShape(50),
      shadowElevation = 10.dp,
      border = BorderStroke(2.dp, Color.White),
    ) {
      Text(
        text = uiState.comboBanner.orEmpty(),
        style = MaterialTheme.typography.titleLarge,
        color = PlumNight,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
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
    Surface(
      color = PlumNight.copy(alpha = 0.94f),
      shape = RoundedCornerShape(50),
      border = BorderStroke(1.5.dp, MintBurst),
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

  Surface(
    color = PlumCard.copy(alpha = 0.90f),
    shape = RoundedCornerShape(22.dp),
    border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.16f)),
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
            color = Color(0xFFD9C7F2),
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
                  color = if (chasingThreeStar) MintBurst else Color(0xFFD9C7F2),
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
                  tint = if (i <= activeStars) SunGold else Color.White.copy(alpha = 0.25f),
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
          .background(PlumNight),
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
  Surface(
    modifier = modifier
      .height(if (compact) 54.dp else 62.dp)
      .clip(RoundedCornerShape(18.dp))
      .border(
        width = if (armed) 2.2.dp else 1.dp,
        color = if (armed) Color.White else accentColor.copy(alpha = if (enabled) 0.6f else 0.2f),
        shape = RoundedCornerShape(18.dp),
      )
      .clickable(enabled = enabled, onClick = onClick),
    color = if (armed) accentColor else PlumCard.copy(alpha = if (enabled) 0.92f else 0.45f),
    shape = RoundedCornerShape(18.dp),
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
          color = PlumNight,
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

@Composable
private fun WinDialog(
  uiState: GameUiState,
  onNextLevel: () -> Unit,
  onReplay: () -> Unit,
  onBackToMap: () -> Unit,
) {
  Dialog(
    onDismissRequest = {},
    properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
  ) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = PlumDeep,
      border = BorderStroke(2.dp, SunGold),
      modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = stringResource(R.string.level_complete_title),
          style = MaterialTheme.typography.headlineLarge,
          color = SunGold,
          textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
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
        Spacer(Modifier.height(14.dp))
        Text(
          text = "${stringResource(R.string.score_label)}: ${uiState.score}",
          style = MaterialTheme.typography.headlineMedium,
          color = Color.White,
        )
        Spacer(Modifier.height(22.dp))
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
            border = BorderStroke(1.dp, MintBurst),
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
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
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
private fun LoseDialog(
  uiState: GameUiState,
  onRetry: () -> Unit,
  onHome: () -> Unit,
) {
  Dialog(
    onDismissRequest = {},
    properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
  ) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = PlumDeep,
      border = BorderStroke(2.dp, DangerCoral),
      modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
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
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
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
private fun PauseDialog(
  soundEnabled: Boolean,
  hapticsEnabled: Boolean,
  onResume: () -> Unit,
  onRestart: () -> Unit,
  onToggleSound: () -> Unit,
  onToggleHaptics: () -> Unit,
  onQuit: () -> Unit,
) {
  Dialog(onDismissRequest = onResume) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = PlumDeep,
      border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.25f)),
      modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = stringResource(R.string.pause_title),
          style = MaterialTheme.typography.headlineMedium,
          color = Color.White,
        )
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
          border = BorderStroke(1.dp, MintBurst),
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
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
        ) {
          Text(text = stringResource(R.string.back_to_home), color = Color.White)
        }
      }
    }
  }
}
