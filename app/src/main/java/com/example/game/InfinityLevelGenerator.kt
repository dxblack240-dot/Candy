package com.example.game

import kotlin.math.ln
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Deterministic procedural level generator supporting Level 1 through Infinity (∞),
 * ensuring progressive difficulty, symmetric board shapes, and solvable move budgets.
 */
object InfinityLevelGenerator {

  private val zoneNames = listOf(
    "Lembah Stroberi",
    "Padang Mint",
    "Bukit Jeruk",
    "Danau Blueberry",
    "Puncak Anggur",
    "Istana Karamel",
    "Langit Pelangi",
    "Galaksi Gula",
  )

  fun generateLevel(levelNumber: Int): LevelConfig {
    val lvl = levelNumber.coerceAtLeast(1)
    val rng = Random(lvl * 7919L + 104729L)

    val rows = if (lvl <= 2) 7 else 8
    val cols = if (lvl <= 2) 7 else 8
    val flavorCount = if (lvl < 10) 5 else 6

    val holes = generateSymmetricHoles(lvl, rows, cols, rng)
    val isJellyLevel = when {
      lvl <= 2 -> false
      lvl == 3 -> true
      else -> (lvl % 2 == 1) || (lvl >= 12 && rng.nextFloat() < 0.65f)
    }

    val blockers = mutableMapOf<Pair<Int, Int>, TileBlocker>()

    if (isJellyLevel) {
      val jellyDensity = min(0.55f, 0.22f + ln((lvl + 1).toDouble()).toFloat() * 0.08f)
      val doubleJellyChance = if (lvl < 8) 0f else min(0.50f, (lvl - 7) * 0.025f)
      val activeCells = mutableListOf<Pair<Int, Int>>()
      for (r in 0 until rows) {
        for (c in 0 until cols) {
          if ((r to c) !in holes) activeCells.add(r to c)
        }
      }
      val targetJellyCount = (activeCells.size * jellyDensity).roundToInt().coerceIn(6, activeCells.size - 8)
      // Place jellies symmetrically for visual polish
      val shuffled = activeCells.shuffled(rng)
      for (pos in shuffled) {
        if (blockers.size >= targetJellyCount) break
        val mirror = pos.first to (cols - 1 - pos.second)
        val type = if (rng.nextFloat() < doubleJellyChance) TileBlocker.JELLY_DOUBLE else TileBlocker.JELLY_SINGLE
        blockers[pos] = type
        if (mirror !in holes && blockers.size < targetJellyCount) {
          blockers[mirror] = type
        }
      }
    }

    // Add Ice blockers progressively starting from Level 6
    if (lvl >= 6) {
      val icePairs = when {
        lvl < 12 -> 2
        lvl < 25 -> 3 + rng.nextInt(2)
        else -> 4 + min(4, lvl / 20)
      }
      var placedIce = 0
      var attempts = 0
      while (placedIce < icePairs && attempts < 50) {
        attempts++
        val r = rng.nextInt(1, rows - 1)
        val c = rng.nextInt(0, cols / 2)
        val p1 = r to c
        val p2 = r to (cols - 1 - c)
        if (p1 !in holes && p2 !in holes && p1 !in blockers && p2 !in blockers) {
          blockers[p1] = TileBlocker.ICE
          blockers[p2] = TileBlocker.ICE
          placedIce++
        }
      }
    }

    val totalJellies = blockers.values.sumOf {
      when (it) {
        TileBlocker.JELLY_SINGLE -> 1
        TileBlocker.JELLY_DOUBLE -> 2
        else -> 0
      }
    }

    // Progressive moves: starts generous, tightens gradually, never unfair
    val baseMoves = when {
      lvl <= 3 -> 24
      lvl <= 10 -> 22
      lvl <= 25 -> 20
      else -> (22 - min(4, lvl / 30)).coerceAtLeast(17)
    }
    val maxMoves = baseMoves + if (isJellyLevel && totalJellies > 28) 3 else 0

    // Progressive score targets scaling smoothly into infinity
    val rawScoreTarget = 1200 + (lvl - 1) * 420 + (ln((lvl + 1).toDouble()) * 650).roundToInt()
    val targetScore = ((rawScoreTarget + 99) / 100) * 100

    val star1 = targetScore
    val star2 = ((targetScore * 1.45f).roundToInt() / 100) * 100
    val star3 = ((targetScore * 2.0f).roundToInt() / 100) * 100

    val objective = if (isJellyLevel && totalJellies > 0) {
      LevelObjective.ClearJelly(totalJellies = totalJellies, minScore = (targetScore * 0.6f).roundToInt())
    } else {
      LevelObjective.Score(targetScore = targetScore)
    }

    val zoneIndex = ((lvl - 1) / 10) % zoneNames.size
    val title = "${zoneNames[zoneIndex]} • #$lvl"

    return LevelConfig(
      levelNumber = lvl,
      rows = rows,
      cols = cols,
      flavorCount = flavorCount,
      maxMoves = maxMoves,
      targetScore = targetScore,
      starThresholds = Triple(star1, star2, star3),
      objective = objective,
      initialBlockers = blockers,
      blockedHoles = holes,
      title = title,
    )
  }

  /**
   * Generates symmetric cutout patterns ONLY on outer corners or bottom edges
   * so vertical gravity never leaves unreachable empty pockets below a hole.
   */
  private fun generateSymmetricHoles(
    level: Int,
    rows: Int,
    cols: Int,
    rng: Random,
  ): Set<Pair<Int, Int>> {
    if (level < 4) return emptySet()
    val pattern = (level + rng.nextInt(2)) % 5
    val holes = mutableSetOf<Pair<Int, Int>>()
    when (pattern) {
      0 -> Unit // Full square board
      1 -> {
        // Chamfered 4 corners
        holes.add(0 to 0)
        holes.add(0 to cols - 1)
        holes.add(rows - 1 to 0)
        holes.add(rows - 1 to cols - 1)
      }
      2 -> {
        // Bottom corner notch (safe for top-down gravity)
        holes.add(rows - 1 to 0)
        holes.add(rows - 1 to cols - 1)
        holes.add(rows - 2 to 0)
        holes.add(rows - 2 to cols - 1)
      }
      3 -> {
        // Top diamond corners
        holes.add(0 to 0)
        holes.add(0 to 1)
        holes.add(1 to 0)
        holes.add(0 to cols - 1)
        holes.add(0 to cols - 2)
        holes.add(1 to cols - 1)
      }
      4 -> {
        // Octagon corners
        holes.add(0 to 0)
        holes.add(0 to cols - 1)
        holes.add(rows - 1 to 0)
        holes.add(rows - 1 to cols - 1)
        holes.add(rows - 1 to 1)
        holes.add(rows - 1 to cols - 2)
      }
    }
    return holes
  }
}
