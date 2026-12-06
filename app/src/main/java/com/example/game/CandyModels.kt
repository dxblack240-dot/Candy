package com.example.game

import androidx.compose.runtime.Immutable

enum class CandyFlavor {
  STRAWBERRY,
  TANGERINE,
  LEMON,
  APPLE_MINT,
  BLUEBERRY,
  GRAPE,
}

enum class SpecialType {
  NONE,
  STRIPED_HORIZONTAL,
  STRIPED_VERTICAL,
  WRAPPED,
  COLOR_BOMB,
}

enum class TileBlocker {
  NONE,
  JELLY_SINGLE,
  JELLY_DOUBLE,
  ICE,
}

@Immutable
data class CandyTile(
  val id: Long,
  val flavor: CandyFlavor,
  val special: SpecialType = SpecialType.NONE,
)

@Immutable
data class BoardCell(
  val row: Int,
  val col: Int,
  val active: Boolean = true,
  val blocker: TileBlocker = TileBlocker.NONE,
  val candy: CandyTile? = null,
) {
  val isSwappable: Boolean
    get() = active && candy != null && blocker != TileBlocker.ICE
}

sealed interface LevelObjective {
  data class Score(val targetScore: Int) : LevelObjective
  data class ClearJelly(val totalJellies: Int, val minScore: Int) : LevelObjective
}

@Immutable
data class LevelConfig(
  val levelNumber: Int,
  val rows: Int,
  val cols: Int,
  val flavorCount: Int,
  val maxMoves: Int,
  val targetScore: Int,
  val starThresholds: Triple<Int, Int, Int>,
  val objective: LevelObjective,
  val initialBlockers: Map<Pair<Int, Int>, TileBlocker>,
  val blockedHoles: Set<Pair<Int, Int>>,
  val title: String,
)

enum class BoosterType {
  HAMMER,
  SHUFFLE,
  COLOR_BOMB,
}

enum class GameStatus {
  IDLE,
  ANIMATING,
  WON,
  LOST,
  PAUSED,
}

data class GridPos(val row: Int, val col: Int)

data class MatchGroup(
  val cells: Set<GridPos>,
  val flavor: CandyFlavor,
  val spawnSpecial: SpecialType,
  val spawnPos: GridPos,
)

data class SwapMove(
  val first: GridPos,
  val second: GridPos,
)

data class ClearStepResult(
  val clearedPositions: Set<GridPos>,
  val specialTriggers: List<Pair<GridPos, SpecialType>>,
  val spawnedSpecials: Map<GridPos, CandyTile>,
  val basePointsEarned: Int,
  val jelliesRemaining: Int,
)

data class GravityMove(
  val tileId: Long,
  val fromRow: Int,
  val toRow: Int,
  val col: Int,
  val isNewSpawn: Boolean,
)

data class ProgressSummary(
  val highestUnlockedLevel: Int = 1,
  val totalStars: Int = 0,
  val bestScore: Int = 0,
  val infinityBestWave: Int = 1,
  val infinityBestScore: Int = 0,
  val levelStars: Map<Int, Int> = emptyMap(),
  val levelHighScores: Map<Int, Int> = emptyMap(),
  val hammerCount: Int = 3,
  val shuffleCount: Int = 3,
  val bombCount: Int = 2,
  val soundEnabled: Boolean = true,
  val hapticsEnabled: Boolean = true,
)
