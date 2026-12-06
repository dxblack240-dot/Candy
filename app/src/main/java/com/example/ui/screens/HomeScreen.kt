package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.ProgressSummary
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.SpringBoardTitleIcon
import com.example.ui.components.liquidGlass
import com.example.ui.theme.BerryPink
import com.example.ui.theme.BerryPinkDark
import com.example.ui.theme.CandyPalette
import com.example.ui.theme.MintBurst
import com.example.ui.theme.MintBurstDark
import com.example.ui.theme.SunGold

@Composable
fun HomeScreen(
  progress: ProgressSummary,
  onPlayCurrentLevel: (Int) -> Unit,
  onPlayInfinity: () -> Unit,
  onOpenLevelMap: () -> Unit,
  onToggleSound: () -> Unit,
  onToggleHaptics: () -> Unit,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "heroFloat")
  val floatY by infiniteTransition.animateFloat(
    initialValue = -5f,
    targetValue = 5f,
    animationSpec = infiniteRepeatable(
      animation = tween(1800, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "floatOffset",
  )

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    val isWide = maxWidth >= 680.dp
    val isCompactHeight = maxHeight < 660.dp
    val heroSize = if (isCompactHeight) 96.dp else 118.dp

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top Bar (Liquid Glass controls)
      Row(
        modifier = Modifier
          .widthIn(max = if (isWide) 920.dp else 520.dp)
          .fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          LiquidGlassIconButton(
            onClick = onToggleSound,
            accentRimColor = if (progress.soundEnabled) SunGold else Color.White.copy(alpha = 0.4f),
            modifier = Modifier.testTag("home_sound_toggle"),
          ) {
            Icon(
              imageVector = if (progress.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
              contentDescription = stringResource(if (progress.soundEnabled) R.string.sound_on else R.string.sound_off),
              tint = if (progress.soundEnabled) SunGold else Color.White.copy(alpha = 0.55f),
            )
          }

          LiquidGlassIconButton(
            onClick = onToggleHaptics,
            accentRimColor = if (progress.hapticsEnabled) MintBurst else Color.White.copy(alpha = 0.4f),
            modifier = Modifier.testTag("home_haptics_toggle"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Vibration,
              contentDescription = stringResource(if (progress.hapticsEnabled) R.string.haptics_on else R.string.haptics_off),
              tint = if (progress.hapticsEnabled) MintBurst else Color.White.copy(alpha = 0.55f),
            )
          }
        }
      }

      Spacer(Modifier.height(if (isCompactHeight) 10.dp else 20.dp))

      if (isWide) {
        Row(
          modifier = Modifier
            .widthIn(max = 920.dp)
            .fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(28.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            HomeHeroBlock(
              heroSize = heroSize,
              floatY = floatY,
              compact = isCompactHeight,
            )
            Spacer(Modifier.height(18.dp))
            HomeStatsRow(progress = progress)
          }

          Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            HomeActionsBlock(
              progress = progress,
              onPlayCurrentLevel = onPlayCurrentLevel,
              onPlayInfinity = onPlayInfinity,
              onOpenLevelMap = onOpenLevelMap,
            )
          }
        }
      } else {
        Column(
          modifier = Modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          HomeHeroBlock(
            heroSize = heroSize,
            floatY = floatY,
            compact = isCompactHeight,
          )
          Spacer(Modifier.height(if (isCompactHeight) 14.dp else 20.dp))
          HomeStatsRow(progress = progress)
          Spacer(Modifier.height(if (isCompactHeight) 14.dp else 22.dp))
          HomeActionsBlock(
            progress = progress,
            onPlayCurrentLevel = onPlayCurrentLevel,
            onPlayInfinity = onPlayInfinity,
            onOpenLevelMap = onOpenLevelMap,
          )
        }
      }

      Spacer(Modifier.height(16.dp))
    }
  }
}

@Composable
private fun HomeHeroBlock(
  heroSize: Dp,
  floatY: Float,
  compact: Boolean,
) {
  // SpringBoard squircle hero emblem backdrop
  SpringBoardTitleIcon(
    size = heroSize,
    topColor = Color(0xFFFF4B91),
    bottomColor = Color(0xFF6E11B0),
    accentColor = SunGold,
    modifier = Modifier.offset(y = floatY.dp),
  ) {
    HeroCandyEmblem(modifier = Modifier.fillMaxSize().padding(10.dp))
  }

  Spacer(Modifier.height(12.dp))

  // Liquid Glass Title Pill + SpringBoard Icon Backdrop
  LiquidGlassCard(
    cornerRadius = 26.dp,
    tintColor = Color(0xFF471C7A),
    tintAlpha = 0.42f,
    accentRimColor = BerryPink,
    elevation = 12.dp,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 18.dp, vertical = if (compact) 10.dp else 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        SpringBoardTitleIcon(
          icon = Icons.Rounded.AutoAwesome,
          contentDescription = null,
          size = if (compact) 36.dp else 42.dp,
          topColor = SunGold,
          bottomColor = CandyPalette.TangerineShadow,
          accentColor = Color.White,
        )
        Spacer(Modifier.width(10.dp))
        Text(
          text = stringResource(R.string.app_name),
          style = MaterialTheme.typography.displayLarge.copy(fontSize = if (compact) 34.sp else 42.sp),
          color = Color.White,
          textAlign = TextAlign.Center,
        )
      }
      Spacer(Modifier.height(4.dp))
      Text(
        text = stringResource(R.string.home_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = Color(0xFFEBD6FF),
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun HomeStatsRow(progress: ProgressSummary) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    HomeStatCard(
      icon = Icons.Rounded.Star,
      topColor = SunGold,
      bottomColor = Color(0xFFB36B00),
      label = stringResource(R.string.total_stars),
      value = progress.totalStars.toString(),
      modifier = Modifier.weight(1f),
    )
    HomeStatCard(
      icon = Icons.Rounded.AllInclusive,
      topColor = MintBurst,
      bottomColor = MintBurstDark,
      label = stringResource(R.string.highest_level),
      value = "Lv.${progress.highestUnlockedLevel}",
      modifier = Modifier.weight(1f),
    )
    HomeStatCard(
      icon = Icons.Rounded.EmojiEvents,
      topColor = Color(0xFFFF5C9E),
      bottomColor = BerryPinkDark,
      label = stringResource(R.string.best_score),
      value = formatCompactScore(progress.bestScore),
      modifier = Modifier.weight(1f),
    )
  }
}

@Composable
private fun HomeActionsBlock(
  progress: ProgressSummary,
  onPlayCurrentLevel: (Int) -> Unit,
  onPlayInfinity: () -> Unit,
  onOpenLevelMap: () -> Unit,
) {
  val playShape = RoundedCornerShape(30.dp)
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(62.dp)
      .shadow(14.dp, playShape, spotColor = BerryPink)
      .clip(playShape)
      .background(
        Brush.horizontalGradient(listOf(BerryPink, Color(0xFFFF5C9E), BerryPinkDark)),
      )
      .liquidGlass(
        cornerRadius = 30.dp,
        tintColor = BerryPink,
        tintAlpha = 0.25f,
        accentRimColor = SunGold,
        borderWidth = 1.5.dp,
      )
      .clickable { onPlayCurrentLevel(progress.highestUnlockedLevel) }
      .testTag("play_level_button"),
    contentAlignment = Alignment.Center,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(
        imageVector = Icons.Rounded.PlayArrow,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.size(30.dp),
      )
      Spacer(Modifier.width(8.dp))
      Text(
        text = stringResource(R.string.play_current_level, progress.highestUnlockedLevel),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = Color.White,
      )
    }
  }

  Spacer(Modifier.height(14.dp))

  LiquidGlassCard(
    cornerRadius = 24.dp,
    tintColor = Color(0xFF331861),
    tintAlpha = 0.48f,
    accentRimColor = MintBurst,
    borderWidth = 1.6.dp,
    elevation = 12.dp,
    onClick = onPlayInfinity,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("play_infinity_button"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      SpringBoardTitleIcon(
        icon = Icons.Rounded.AllInclusive,
        contentDescription = null,
        size = 52.dp,
        topColor = MintBurst,
        bottomColor = Color(0xFF0077CC),
        accentColor = Color.White,
      )
      Spacer(Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.play_infinity_rush),
          style = MaterialTheme.typography.titleLarge,
          color = Color.White,
        )
        Spacer(Modifier.height(2.dp))
        Text(
          text = stringResource(R.string.infinity_endless_desc),
          style = MaterialTheme.typography.bodyMedium,
          color = Color(0xFFD6C2F0),
        )
        Spacer(Modifier.height(6.dp))
        Text(
          text = "Rekor: Gelombang ${progress.infinityBestWave} • ${formatCompactScore(progress.infinityBestScore)} pts",
          style = MaterialTheme.typography.labelMedium,
          color = MintBurst,
        )
      }
    }
  }

  Spacer(Modifier.height(14.dp))

  LiquidGlassCard(
    cornerRadius = 27.dp,
    tintColor = Color(0xFF2B134D),
    tintAlpha = 0.42f,
    accentRimColor = Color.White.copy(alpha = 0.7f),
    borderWidth = 1.3.dp,
    elevation = 6.dp,
    onClick = onOpenLevelMap,
    modifier = Modifier
      .fillMaxWidth()
      .height(54.dp)
      .testTag("level_map_button"),
  ) {
    Row(
      modifier = Modifier.fillMaxSize(),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Rounded.GridView,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.size(20.dp),
      )
      Spacer(Modifier.width(8.dp))
      Text(
        text = "${stringResource(R.string.select_level)} (∞)",
        style = MaterialTheme.typography.titleMedium,
        color = Color.White,
      )
    }
  }
}

@Composable
private fun HomeStatCard(
  icon: ImageVector,
  topColor: Color,
  bottomColor: Color,
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  LiquidGlassCard(
    modifier = modifier,
    cornerRadius = 22.dp,
    tintColor = Color(0xFF3E1C6D),
    tintAlpha = 0.44f,
    accentRimColor = topColor,
    elevation = 8.dp,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 12.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      SpringBoardTitleIcon(
        icon = icon,
        contentDescription = null,
        size = 34.dp,
        topColor = topColor,
        bottomColor = bottomColor,
        accentColor = Color.White,
      )
      Spacer(Modifier.height(6.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        color = Color.White,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = Color(0xFFE0CCF7),
        textAlign = TextAlign.Center,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun HeroCandyEmblem(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = size.minDimension * 0.42f

    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(BerryPink.copy(alpha = 0.55f), Color.Transparent),
        center = Offset(cx, cy),
        radius = r * 1.45f,
      ),
      radius = r * 1.45f,
      center = Offset(cx, cy),
    )

    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(CandyPalette.StrawberryHighlight, BerryPink, BerryPinkDark),
        center = Offset(cx - r * 0.25f, cy - r * 0.25f),
        radius = r * 1.3f,
      ),
      radius = r,
      center = Offset(cx, cy),
    )

    for (offset in listOf(-r * 0.42f, 0f, r * 0.42f)) {
      drawLine(
        color = SunGold.copy(alpha = 0.9f),
        start = Offset(cx - r * 0.65f + offset * 0.5f, cy + r * 0.45f + offset * 0.5f),
        end = Offset(cx + r * 0.45f + offset * 0.5f, cy - r * 0.65f + offset * 0.5f),
        strokeWidth = r * 0.16f,
        cap = StrokeCap.Round,
      )
    }

    drawCircle(
      color = Color.White.copy(alpha = 0.55f),
      radius = r * 0.22f,
      center = Offset(cx - r * 0.34f, cy - r * 0.34f),
    )

    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(CandyPalette.AppleMintHighlight, CandyPalette.AppleMintMain),
      ),
      radius = r * 0.28f,
      center = Offset(cx + r * 0.78f, cy - r * 0.65f),
    )
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(CandyPalette.BlueberryHighlight, CandyPalette.BlueberryMain),
      ),
      radius = r * 0.24f,
      center = Offset(cx - r * 0.82f, cy + r * 0.58f),
    )
  }
}

fun formatCompactScore(score: Int): String = when {
  score >= 1_000_000 -> String.format("%.1fM", score / 1_000_000f)
  score >= 10_000 -> String.format("%.1fK", score / 1_000f)
  else -> score.toString()
}
