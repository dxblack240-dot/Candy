package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.InfinityLevelGenerator
import com.example.game.LevelObjective
import com.example.game.ProgressSummary
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.SpringBoardStageIcon
import com.example.ui.components.SpringBoardTitleIcon
import com.example.ui.components.liquidGlass
import com.example.ui.theme.BerryPink
import com.example.ui.theme.BerryPinkDark
import com.example.ui.theme.MintBurst
import com.example.ui.theme.MintBurstDark
import com.example.ui.theme.PlumNight
import com.example.ui.theme.SunGold
import kotlinx.coroutines.launch

@Composable
fun LevelMapScreen(
  progress: ProgressSummary,
  onSelectLevel: (Int) -> Unit,
  onBack: () -> Unit,
) {
  var maxVisibleLevel by remember(progress.highestUnlockedLevel) {
    mutableIntStateOf((progress.highestUnlockedLevel + 19).coerceAtLeast(30))
  }
  val gridState = rememberLazyGridState()
  val coroutineScope = rememberCoroutineScope()

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    val columns = when {
      maxWidth >= 900.dp -> 3
      maxWidth >= 600.dp -> 2
      else -> 1
    }
    val containerMaxWidth = if (columns > 1) 1040.dp else 560.dp

    Column(
      modifier = Modifier.fillMaxSize(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Liquid Glass Top Bar with SpringBoard Title Icon
      LiquidGlassCard(
        cornerRadius = 24.dp,
        tintColor = Color(0xFF3E1C6D),
        tintAlpha = 0.48f,
        accentRimColor = BerryPink,
        elevation = 10.dp,
        modifier = Modifier
          .widthIn(max = containerMaxWidth)
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            LiquidGlassIconButton(
              onClick = onBack,
              modifier = Modifier.testTag("map_back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back_to_home),
                tint = Color.White,
              )
            }
            Spacer(Modifier.width(10.dp))
            SpringBoardTitleIcon(
              icon = Icons.Rounded.Map,
              contentDescription = null,
              size = 42.dp,
              topColor = BerryPink,
              bottomColor = BerryPinkDark,
              accentColor = SunGold,
            )
            Spacer(Modifier.width(10.dp))
            Column {
              Text(
                text = stringResource(R.string.back_to_map),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "${progress.totalStars} ★ • Level ${progress.highestUnlockedLevel} Terbuka",
                style = MaterialTheme.typography.labelMedium,
                color = SunGold,
              )
            }
          }

          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .background(Brush.horizontalGradient(listOf(BerryPink, Color(0xFFFF5C9E))))
              .liquidGlass(
                cornerRadius = 24.dp,
                tintColor = BerryPink,
                tintAlpha = 0.25f,
                accentRimColor = Color.White,
                borderWidth = 1.2.dp,
              )
              .clickable {
                coroutineScope.launch {
                  val targetChapter = (progress.highestUnlockedLevel - 1) / 10
                  val exactIndex = progress.highestUnlockedLevel + targetChapter
                  gridState.animateScrollToItem(exactIndex.coerceAtLeast(0))
                }
              }
              .padding(horizontal = 14.dp, vertical = 10.dp)
              .testTag("jump_current_level"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Lv.${progress.highestUnlockedLevel}",
              style = MaterialTheme.typography.labelLarge,
              color = Color.White,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      // Responsive 1 / 2 / 3-Column Grid for Infinity Levels
      LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        state = gridState,
        modifier = Modifier
          .widthIn(max = containerMaxWidth)
          .fillMaxWidth()
          .weight(1f),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        val chapterCount = (maxVisibleLevel + 9) / 10
        for (chapter in 0 until chapterCount) {
          val startLvl = chapter * 10 + 1
          val endLvl = minOf(startLvl + 9, maxVisibleLevel)
          val zoneConfig = InfinityLevelGenerator.generateLevel(startLvl)

          item(
            key = "chapter_$chapter",
            span = { GridItemSpan(maxLineSpan) },
          ) {
            LiquidGlassCard(
              cornerRadius = 18.dp,
              tintColor = Color(0xFF331861),
              tintAlpha = 0.46f,
              accentRimColor = MintBurst,
              elevation = 6.dp,
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = if (chapter == 0) 0.dp else 8.dp),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  SpringBoardTitleIcon(
                    icon = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    size = 30.dp,
                    topColor = MintBurst,
                    bottomColor = MintBurstDark,
                    accentColor = Color.White,
                  )
                  Spacer(Modifier.width(10.dp))
                  Text(
                    text = zoneConfig.title.substringBefore(" •"),
                    style = MaterialTheme.typography.titleMedium,
                    color = MintBurst,
                    fontWeight = FontWeight.Bold,
                  )
                }
                Text(
                  text = "Level $startLvl - $endLvl",
                  style = MaterialTheme.typography.labelMedium,
                  color = Color(0xFFE3D2FA),
                )
              }
            }
          }

          items(
            count = endLvl - startLvl + 1,
            key = { idx -> startLvl + idx },
          ) { idx ->
            val levelNum = startLvl + idx
            LevelNodeCard(
              levelNum = levelNum,
              progress = progress,
              onSelectLevel = onSelectLevel,
            )
          }
        }

        item(
          key = "load_more_infinity",
          span = { GridItemSpan(maxLineSpan) },
        ) {
          val btnShape = RoundedCornerShape(26.dp)
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 8.dp)
              .height(54.dp)
              .shadow(10.dp, btnShape, spotColor = MintBurst)
              .clip(btnShape)
              .background(Brush.horizontalGradient(listOf(MintBurst, Color(0xFF00B4D8))))
              .liquidGlass(
                cornerRadius = 26.dp,
                tintColor = MintBurst,
                tintAlpha = 0.25f,
                accentRimColor = Color.White,
                borderWidth = 1.4.dp,
              )
              .clickable { maxVisibleLevel += 20 }
              .testTag("load_more_levels_button"),
            contentAlignment = Alignment.Center,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.AllInclusive,
                contentDescription = null,
                tint = PlumNight,
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = "Muat 20 Level Berikutnya (∞)",
                style = MaterialTheme.typography.titleMedium,
                color = PlumNight,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LevelNodeCard(
  levelNum: Int,
  progress: ProgressSummary,
  onSelectLevel: (Int) -> Unit,
) {
  val unlocked = levelNum <= progress.highestUnlockedLevel
  val isCurrent = levelNum == progress.highestUnlockedLevel
  val stars = progress.levelStars[levelNum] ?: 0
  val highScore = progress.levelHighScores[levelNum] ?: 0
  val config = remember(levelNum) { InfinityLevelGenerator.generateLevel(levelNum) }

  val objectiveText = when (val obj = config.objective) {
    is LevelObjective.ClearJelly -> "${obj.totalJellies} Jeli • ${config.maxMoves} Langkah"
    is LevelObjective.Score -> "Target ${obj.targetScore} • ${config.maxMoves} Langkah"
  }

  LiquidGlassCard(
    cornerRadius = 22.dp,
    tintColor = if (unlocked) Color(0xFF421E78) else Color(0xFF210E3D),
    tintAlpha = if (unlocked) 0.46f else 0.34f,
    accentRimColor = when {
      isCurrent -> SunGold
      unlocked -> Color(0xFFFF8EC4)
      else -> Color.White.copy(alpha = 0.25f)
    },
    borderWidth = if (isCurrent) 1.8.dp else 1.2.dp,
    elevation = if (isCurrent) 12.dp else 6.dp,
    onClick = { onSelectLevel(levelNum) },
    enabled = unlocked,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("level_item_$levelNum"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // SpringBoard-style squircle stage number icon backdrop
      SpringBoardStageIcon(
        stageNumber = levelNum,
        unlocked = unlocked,
        isCurrent = isCurrent,
        size = 50.dp,
        lockedOverlay = {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = "Terkunci",
            tint = Color.White.copy(alpha = 0.65f),
            modifier = Modifier.size(22.dp),
          )
        },
      )

      Spacer(Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Level $levelNum",
          style = MaterialTheme.typography.titleMedium,
          color = if (unlocked) Color.White else Color.White.copy(alpha = 0.55f),
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = objectiveText,
          style = MaterialTheme.typography.bodyMedium,
          color = if (unlocked) Color(0xFFE0CCF7) else Color.White.copy(alpha = 0.4f),
        )
        if (highScore > 0) {
          Text(
            text = "Rekor: $highScore pts",
            style = MaterialTheme.typography.labelSmall,
            color = MintBurst,
          )
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for (i in 1..3) {
          Icon(
            imageVector = if (i <= stars) Icons.Rounded.Star else Icons.Rounded.StarOutline,
            contentDescription = null,
            tint = if (i <= stars) SunGold else Color.White.copy(alpha = 0.28f),
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}
