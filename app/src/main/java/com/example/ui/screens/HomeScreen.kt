package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.ProgressSummary
import com.example.ui.theme.BerryPink
import com.example.ui.theme.BerryPinkDark
import com.example.ui.theme.CandyPalette
import com.example.ui.theme.MintBurst
import com.example.ui.theme.PlumCard
import com.example.ui.theme.PlumNight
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
    initialValue = -6f,
    targetValue = 6f,
    animationSpec = infiniteRepeatable(
      animation = tween(1800, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "floatOffset",
  )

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
              PlumNight.copy(alpha = 0.72f),
              PlumNight.copy(alpha = 0.52f),
              PlumNight.copy(alpha = 0.88f),
            ),
          ),
        ),
    )

    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding(),
    ) {
      val isWide = maxWidth >= 680.dp
      val isCompactHeight = maxHeight < 660.dp
      val heroSize = if (isCompactHeight) 96.dp else 120.dp

      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Top Bar
        Row(
          modifier = Modifier
            .widthIn(max = if (isWide) 920.dp else 520.dp)
            .fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            color = PlumCard.copy(alpha = 0.85f),
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, MintBurst.copy(alpha = 0.55f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.Speed,
                contentDescription = null,
                tint = MintBurst,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = stringResource(R.string.offline_ready),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
              )
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(
              onClick = onToggleSound,
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(PlumCard.copy(alpha = 0.85f))
                .testTag("home_sound_toggle"),
            ) {
              Icon(
                imageVector = if (progress.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                contentDescription = stringResource(if (progress.soundEnabled) R.string.sound_on else R.string.sound_off),
                tint = if (progress.soundEnabled) SunGold else Color.White.copy(alpha = 0.5f),
              )
            }

            IconButton(
              onClick = onToggleHaptics,
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(PlumCard.copy(alpha = 0.85f))
                .testTag("home_haptics_toggle"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Vibration,
                contentDescription = stringResource(if (progress.hapticsEnabled) R.string.haptics_on else R.string.haptics_off),
                tint = if (progress.hapticsEnabled) MintBurst else Color.White.copy(alpha = 0.5f),
              )
            }
          }
        }

        Spacer(Modifier.height(if (isCompactHeight) 14.dp else 24.dp))

        if (isWide) {
          // Adaptive Two-Column Hero & Actions for Tablets / Foldables / Landscape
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
          // Adaptive Single-Column for Portrait Phones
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
            Spacer(Modifier.height(if (isCompactHeight) 14.dp else 22.dp))
            HomeStatsRow(progress = progress)
            Spacer(Modifier.height(if (isCompactHeight) 16.dp else 24.dp))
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
}

@Composable
private fun HomeHeroBlock(
  heroSize: androidx.compose.ui.unit.Dp,
  floatY: Float,
  compact: Boolean,
) {
  Box(
    modifier = Modifier
      .size(heroSize)
      .offset(y = floatY.dp),
    contentAlignment = Alignment.Center,
  ) {
    HeroCandyEmblem(modifier = Modifier.fillMaxSize())
  }
  Spacer(Modifier.height(6.dp))
  Text(
    text = stringResource(R.string.app_name),
    style = MaterialTheme.typography.displayLarge.copy(fontSize = if (compact) 40.sp else 48.sp),
    color = Color.White,
    textAlign = TextAlign.Center,
  )
  Text(
    text = stringResource(R.string.home_subtitle),
    style = MaterialTheme.typography.bodyLarge,
    color = Color(0xFFEBD6FF),
    textAlign = TextAlign.Center,
  )
}

@Composable
private fun HomeStatsRow(progress: ProgressSummary) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    HomeStatCard(
      icon = Icons.Rounded.Star,
      iconTint = SunGold,
      label = stringResource(R.string.total_stars),
      value = progress.totalStars.toString(),
      modifier = Modifier.weight(1f),
    )
    HomeStatCard(
      icon = Icons.Rounded.AllInclusive,
      iconTint = MintBurst,
      label = stringResource(R.string.highest_level),
      value = "Lv.${progress.highestUnlockedLevel}",
      modifier = Modifier.weight(1f),
    )
    HomeStatCard(
      icon = Icons.Rounded.EmojiEvents,
      iconTint = Color(0xFFFF88B8),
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
  Button(
    onClick = { onPlayCurrentLevel(progress.highestUnlockedLevel) },
    modifier = Modifier
      .fillMaxWidth()
      .height(60.dp)
      .shadow(14.dp, RoundedCornerShape(30.dp), spotColor = BerryPink)
      .testTag("play_level_button"),
    shape = RoundedCornerShape(30.dp),
    colors = ButtonDefaults.buttonColors(containerColor = BerryPink),
  ) {
    Icon(
      imageVector = Icons.Rounded.PlayArrow,
      contentDescription = null,
      modifier = Modifier.size(28.dp),
    )
    Spacer(Modifier.width(8.dp))
    Text(
      text = stringResource(R.string.play_current_level, progress.highestUnlockedLevel),
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
    )
  }

  Spacer(Modifier.height(14.dp))

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(24.dp))
      .border(
        width = 1.8.dp,
        brush = Brush.linearGradient(listOf(MintBurst, SunGold, BerryPink)),
        shape = RoundedCornerShape(24.dp),
      )
      .clickable(onClick = onPlayInfinity)
      .testTag("play_infinity_button"),
    color = PlumCard.copy(alpha = 0.90f),
    shape = RoundedCornerShape(24.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(52.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(Brush.linearGradient(listOf(MintBurst, Color(0xFF0099FF)))),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.AllInclusive,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(30.dp),
        )
      }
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

  OutlinedButton(
    onClick = onOpenLevelMap,
    modifier = Modifier
      .fillMaxWidth()
      .height(54.dp)
      .testTag("level_map_button"),
    shape = RoundedCornerShape(27.dp),
    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.45f)),
    colors = ButtonDefaults.outlinedButtonColors(
      containerColor = PlumNight.copy(alpha = 0.45f),
      contentColor = Color.White,
    ),
  ) {
    Icon(
      imageVector = Icons.Rounded.GridView,
      contentDescription = null,
      modifier = Modifier.size(20.dp),
    )
    Spacer(Modifier.width(8.dp))
    Text(
      text = "${stringResource(R.string.select_level)} (∞)",
      style = MaterialTheme.typography.titleMedium,
    )
  }
}

@Composable
private fun HomeStatCard(
  icon: ImageVector,
  iconTint: Color,
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    color = PlumCard.copy(alpha = 0.85f),
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(22.dp),
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        color = Color.White,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = Color(0xFFD5BFEF),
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
