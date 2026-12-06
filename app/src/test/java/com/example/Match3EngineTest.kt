package com.example

import com.example.game.BoardCell
import com.example.game.CandyFlavor
import com.example.game.CandyTile
import com.example.game.GridPos
import com.example.game.InfinityLevelGenerator
import com.example.game.Match3Engine
import com.example.game.SpecialType
import com.example.game.TileBlocker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class Match3EngineTest {

  @Test
  fun initialBoardsHaveNoMatchesAndHaveValidMoveAcrossInfinityLevels() {
    val engine = Match3Engine(Random(123))
    val testLevels = listOf(1, 2, 4, 7, 12, 25, 100, 500, 1000)

    for (lvl in testLevels) {
      val config = InfinityLevelGenerator.generateLevel(lvl)
      val board = engine.createInitialBoard(config)
      val matches = engine.findMatches(board)
      assertTrue("Level $lvl should have zero initial matches", matches.isEmpty())
      val move = engine.findValidMove(board)
      assertNotNull("Level $lvl should guarantee at least one valid move", move)
    }
  }

  @Test
  fun progressiveDifficultyScalesSmoothly() {
    val lvl1 = InfinityLevelGenerator.generateLevel(1)
    val lvl15 = InfinityLevelGenerator.generateLevel(15)
    val lvl200 = InfinityLevelGenerator.generateLevel(200)

    assertEquals(5, lvl1.flavorCount)
    assertEquals(6, lvl15.flavorCount)
    assertEquals(6, lvl200.flavorCount)
    assertTrue(lvl15.targetScore > lvl1.targetScore)
    assertTrue(lvl200.targetScore > lvl15.targetScore)
    // Deterministic generation check
    assertEquals(lvl200, InfinityLevelGenerator.generateLevel(200))
  }

  @Test
  fun detectsFourInRowAsStripedAndFiveAsColorBomb() {
    val engine = Match3Engine(Random(7))
    val board = emptyBoard(6, 6, CandyFlavor.APPLE_MINT)

    // Row 0: 4 Strawberry candies
    for (c in 0..3) {
      board[0][c] = board[0][c].copy(candy = CandyTile(c + 1L, CandyFlavor.STRAWBERRY))
    }
    // Row 3: 5 Blueberry candies
    for (c in 0..4) {
      board[3][c] = board[3][c].copy(candy = CandyTile(100L + c, CandyFlavor.BLUEBERRY))
    }

    val matches = engine.findMatches(board)
    assertEquals(2, matches.size)
    assertTrue(matches.any { it.spawnSpecial == SpecialType.STRIPED_VERTICAL && it.flavor == CandyFlavor.STRAWBERRY })
    assertTrue(matches.any { it.spawnSpecial == SpecialType.COLOR_BOMB && it.flavor == CandyFlavor.BLUEBERRY })
  }

  @Test
  fun detectsLShapeAsWrappedCandy() {
    val engine = Match3Engine(Random(9))
    val board = emptyBoard(6, 6, CandyFlavor.LEMON)

    val lPositions = listOf(GridPos(1, 1), GridPos(1, 2), GridPos(1, 3), GridPos(2, 1), GridPos(3, 1))
    lPositions.forEachIndexed { idx, pos ->
      board[pos.row][pos.col] = board[pos.row][pos.col].copy(
        candy = CandyTile(200L + idx, CandyFlavor.GRAPE),
      )
    }

    val matches = engine.findMatches(board)
    assertEquals(1, matches.size)
    assertEquals(SpecialType.WRAPPED, matches.first().spawnSpecial)
    assertEquals(5, matches.first().cells.size)
  }

  @Test
  fun doubleJellyDecrementsToSingleAndIceBreaksOnAdjacentMatch() {
    val engine = Match3Engine(Random(5))
    val board = emptyBoard(5, 5, CandyFlavor.TANGERINE)

    // Match along row 1 cols 1..3 with double jelly at (1,2) and Ice adjacent at (0,2)
    board[1][1] = board[1][1].copy(candy = CandyTile(10, CandyFlavor.STRAWBERRY))
    board[1][2] = board[1][2].copy(candy = CandyTile(11, CandyFlavor.STRAWBERRY), blocker = TileBlocker.JELLY_DOUBLE)
    board[1][3] = board[1][3].copy(candy = CandyTile(12, CandyFlavor.STRAWBERRY))
    board[0][2] = board[0][2].copy(candy = CandyTile(13, CandyFlavor.BLUEBERRY), blocker = TileBlocker.ICE)

    val matches = engine.findMatches(board)
    val result = engine.resolveMatches(board, matches)

    assertEquals(TileBlocker.JELLY_SINGLE, board[1][2].blocker)
    assertEquals(TileBlocker.NONE, board[0][2].blocker)
    assertEquals(1, result.jelliesRemaining)
  }

  @Test
  fun gravityRefillsEmptyCellsAndRespectsBlockedHoles() {
    val engine = Match3Engine(Random(11))
    val board = emptyBoard(5, 5, CandyFlavor.APPLE_MINT)
    board[4][0] = board[4][0].copy(active = false, candy = null)
    board[2][1] = board[2][1].copy(candy = null)
    board[3][1] = board[3][1].copy(candy = null)

    val moves = engine.applyGravityAndRefill(board, 5)
    assertTrue(moves.isNotEmpty())
    assertNull(board[4][0].candy)
    assertNotNull(board[2][1].candy)
    assertNotNull(board[3][1].candy)
  }

  @Test
  fun matchFourWithIceDoesNotSpawnSpecialUnderIce() {
    val engine = Match3Engine(Random(17))
    val board = emptyBoard(6, 6, CandyFlavor.LEMON)

    board[2][1] = board[2][1].copy(candy = CandyTile(10, CandyFlavor.BLUEBERRY), blocker = TileBlocker.ICE)
    board[2][2] = board[2][2].copy(candy = CandyTile(11, CandyFlavor.BLUEBERRY))
    board[2][3] = board[2][3].copy(candy = CandyTile(12, CandyFlavor.BLUEBERRY))
    board[2][4] = board[2][4].copy(candy = CandyTile(13, CandyFlavor.BLUEBERRY))

    val matches = engine.findMatches(board, preferredPositions = setOf(GridPos(2, 1)))
    assertEquals(1, matches.size)
    assertTrue(board[matches[0].spawnPos.row][matches[0].spawnPos.col].blocker != TileBlocker.ICE)
    val res = engine.resolveMatches(board, matches)
    assertEquals(1, res.spawnedSpecials.size)
  }

  @Test
  fun allGeneratedLevelsHaveValidTargetsAndObjectives() {
    for (lvl in 1..50) {
      val cfg = InfinityLevelGenerator.generateLevel(lvl)
      assertTrue(cfg.maxMoves >= 17)
      assertTrue(cfg.targetScore >= 1200)
      when (val obj = cfg.objective) {
        is com.example.game.LevelObjective.Score -> assertEquals(cfg.targetScore, obj.targetScore)
        is com.example.game.LevelObjective.ClearJelly -> assertTrue(obj.totalJellies > 0)
      }
    }
  }

  private fun emptyBoard(rows: Int, cols: Int, fillerFlavor: CandyFlavor): Array<Array<BoardCell>> {
    var id = 1000L
    val flavors = CandyFlavor.entries
    return Array(rows) { r ->
      Array(cols) { c ->
        // Checkerboard filler so no accidental matches form
        val f = if ((r + c) % 2 == 0) fillerFlavor else flavors[(fillerFlavor.ordinal + 1 + (r % 2)) % flavors.size]
        BoardCell(row = r, col = c, active = true, candy = CandyTile(id++, f))
      }
    }
  }
}
