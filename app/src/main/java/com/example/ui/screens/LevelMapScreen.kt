package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.InfinityLevelGenerator
import com.example.game.LevelObjective
import com.example.game.ProgressSummary
import com.example.ui.theme.BerryPink
import com.example.ui.theme.MintBurst
import com.example.ui.theme.PlumCard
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
        .background(PlumNight.copy(alpha = 0.78f)),
    )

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
        // Top Bar
        Row(
          modifier = Modifier
            .widthIn(max = containerMaxWidth)
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onBack,
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(PlumCard)
                .testTag("map_back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back_to_home),
                tint = Color.White,
              )
            }
            Spacer(Modifier.width(12.dp))
            Column {
              Text(
                text = stringResource(R.string.back_to_map),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
              )
              Text(
                text = "${progress.totalStars} ★ • Level ${progress.highestUnlockedLevel} Terbuka",
                style = MaterialTheme.typography.labelMedium,
                color = SunGold,
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(50),
            color = BerryPink,
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .clickable {
                coroutineScope.launch {
                  val targetChapter = (progress.highestUnlockedLevel - 1) / 10
                  val approxIndex = progress.highestUnlockedLevel + targetChapter
                  gridState.animateScrollToItem(approxIndex.coerceAtLeast(0))
                }
              }
              .testTag("jump_current_level"),
          ) {
            Text(
              text = "Lv.${progress.highestUnlockedLevel}",
              style = MaterialTheme.typography.labelLarge,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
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
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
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
              Surface(
                color = PlumCard.copy(alpha = 0.92f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MintBurst.copy(alpha = 0.4f)),
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(top = if (chapter == 0) 0.dp else 8.dp),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = zoneConfig.title.substringBefore(" •"),
                    style = MaterialTheme.typography.titleMedium,
                    color = MintBurst,
                  )
                  Text(
                    text = "Level $startLvl - $endLvl",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFD8C4F2),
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
            Button(
              onClick = { maxVisibleLevel += 20 },
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .height(52.dp)
                .testTag("load_more_levels_button"),
              shape = RoundedCornerShape(26.dp),
              colors = ButtonDefaults.buttonColors(containerColor = MintBurst, contentColor = PlumNight),
            ) {
              Icon(imageVector = Icons.Rounded.AllInclusive, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(
                text = "Muat 20 Level Berikutnya (∞)",
                style = MaterialTheme.typography.titleMedium,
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

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .then(if (isCurrent) Modifier.shadow(12.dp, RoundedCornerShape(22.dp), spotColor = BerryPink) else Modifier)
      .clip(RoundedCornerShape(22.dp))
      .border(
        width = if (isCurrent) 2.dp else 1.dp,
        brush = if (isCurrent) {
          Brush.linearGradient(listOf(BerryPink, SunGold))
        } else {
          Brush.linearGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.08f)))
        },
        shape = RoundedCornerShape(22.dp),
      )
      .clickable(enabled = unlocked) { onSelectLevel(levelNum) }
      .testTag("level_item_$levelNum"),
    color = if (unlocked) PlumCard.copy(alpha = 0.92f) else PlumNight.copy(alpha = 0.65f),
    shape = RoundedCornerShape(22.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(48.dp)
          .clip(CircleShape)
          .background(
            when {
              isCurrent -> BerryPink
              unlocked -> MintBurst
              else -> Color(0xFF3E265E)
            },
          ),
        contentAlignment = Alignment.Center,
      ) {
        if (unlocked) {
          Text(
            text = levelNum.toString(),
            style = MaterialTheme.typography.titleLarge,
            color = if (isCurrent) Color.White else PlumNight,
            fontWeight = FontWeight.Bold,
          )
        } else {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = "Terkunci",
            tint = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.size(22.dp),
          )
        }
      }

      Spacer(Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Level $levelNum",
          style = MaterialTheme.typography.titleMedium,
          color = if (unlocked) Color.White else Color.White.copy(alpha = 0.55f),
        )
        Text(
          text = objectiveText,
          style = MaterialTheme.typography.bodyMedium,
          color = if (unlocked) Color(0xFFD6C2F0) else Color.White.copy(alpha = 0.4f),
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
            tint = if (i <= stars) SunGold else Color.White.copy(alpha = 0.25f),
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}
