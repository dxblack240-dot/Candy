package com.example.game

import kotlin.math.abs
import kotlin.random.Random

/**
 * Pure, high-performance Match-3 game engine supporting:
 * - Zero initial matches & guaranteed initial valid move
 * - Horizontal, Vertical, T/L-shape (Wrapped), 4-in-row (Striped), 5-in-row (Color Bomb)
 * - Full Special + Special combo matrix
 * - Jelly (1x/2x) and Ice blockers
 * - Top-down gravity with move tracking for smooth 60fps Canvas animations
 * - Deadlock detection & smart auto-shuffle
 */
class Match3Engine(
  private val rng: Random = Random.Default,
) {
  private var nextTileId = 1L

  fun allocateTileId(): Long = nextTileId++

  fun createInitialBoard(config: LevelConfig): Array<Array<BoardCell>> {
    val flavors = CandyFlavor.entries.take(config.flavorCount)
    val board = Array(config.rows) { r ->
      Array(config.cols) { c ->
        val pos = r to c
        val active = pos !in config.blockedHoles
        val blocker = if (active) config.initialBlockers[pos] ?: TileBlocker.NONE else TileBlocker.NONE
        BoardCell(row = r, col = c, active = active, blocker = blocker, candy = null)
      }
    }

    for (r in 0 until config.rows) {
      for (c in 0 until config.cols) {
        if (!board[r][c].active) continue
        val forbidden = mutableSetOf<CandyFlavor>()
        if (c >= 2 && board[r][c - 1].candy != null && board[r][c - 2].candy != null) {
          val f1 = board[r][c - 1].candy!!.flavor
          val f2 = board[r][c - 2].candy!!.flavor
          if (f1 == f2) forbidden.add(f1)
        }
        if (r >= 2 && board[r - 1][c].candy != null && board[r - 2][c].candy != null) {
          val f1 = board[r - 1][c].candy!!.flavor
          val f2 = board[r - 2][c].candy!!.flavor
          if (f1 == f2) forbidden.add(f1)
        }
        val candidates = flavors.filter { it !in forbidden }
        val chosen = (candidates.ifEmpty { flavors }).random(rng)
        board[r][c] = board[r][c].copy(candy = CandyTile(id = allocateTileId(), flavor = chosen))
      }
    }

    if (findValidMove(board) == null) {
      shuffleBoard(board, config.flavorCount)
    }
    return board
  }

  fun canSwap(board: Array<Array<BoardCell>>, a: GridPos, b: GridPos): Boolean {
    if (!inBounds(board, a) || !inBounds(board, b)) return false
    if (abs(a.row - b.row) + abs(a.col - b.col) != 1) return false
    val cellA = board[a.row][a.col]
    val cellB = board[b.row][b.col]
    return cellA.isSwappable && cellB.isSwappable
  }

  fun swap(board: Array<Array<BoardCell>>, a: GridPos, b: GridPos) {
    val candyA = board[a.row][a.col].candy
    val candyB = board[b.row][b.col].candy
    board[a.row][a.col] = board[a.row][a.col].copy(candy = candyB)
    board[b.row][b.col] = board[b.row][b.col].copy(candy = candyA)
  }

  fun isSpecialComboSwap(board: Array<Array<BoardCell>>, a: GridPos, b: GridPos): Boolean {
    val cA = board[a.row][a.col].candy ?: return false
    val cB = board[b.row][b.col].candy ?: return false
    if (cA.special == SpecialType.COLOR_BOMB || cB.special == SpecialType.COLOR_BOMB) return true
    return cA.special != SpecialType.NONE && cB.special != SpecialType.NONE
  }

  /**
   * Executes a Special + Special (or ColorBomb + Normal) swap combo directly.
   * Assumes [swap] was already performed so candies sit at their target cells.
   */
  fun executeSpecialCombo(
    board: Array<Array<BoardCell>>,
    a: GridPos,
    b: GridPos,
  ): ClearStepResult {
    val rows = board.size
    val cols = board[0].size
    val candyA = board[a.row][a.col].candy
    val candyB = board[b.row][b.col].candy
    if (candyA == null || candyB == null) {
      return ClearStepResult(emptySet(), emptyList(), emptyMap(), 0, countRemainingJellies(board))
    }

    val initialQueue = ArrayDeque<Pair<GridPos, SpecialType>>()
    val cleared = mutableSetOf<GridPos>()
    val triggers = mutableListOf<Pair<GridPos, SpecialType>>()

    fun enqueuePos(pos: GridPos) {
      if (!inBounds(board, pos) || !board[pos.row][pos.col].active) return
      cleared.add(pos)
      val c = board[pos.row][pos.col].candy
      if (c != null && c.special != SpecialType.NONE) {
        initialQueue.add(pos to c.special)
      }
    }

    val sA = candyA.special
    val sB = candyB.special

    when {
      sA == SpecialType.COLOR_BOMB && sB == SpecialType.COLOR_BOMB -> {
        // Clear entire board
        cleared.add(a)
        cleared.add(b)
        triggers.add(a to SpecialType.COLOR_BOMB)
        for (r in 0 until rows) {
          for (c in 0 until cols) {
            if (board[r][c].active && board[r][c].candy != null) {
              cleared.add(GridPos(r, c))
            }
          }
        }
      }

      sA == SpecialType.COLOR_BOMB || sB == SpecialType.COLOR_BOMB -> {
        val bombPos = if (sA == SpecialType.COLOR_BOMB) a else b
        val otherPos = if (sA == SpecialType.COLOR_BOMB) b else a
        val otherCandy = board[otherPos.row][otherPos.col].candy!!
        cleared.add(bombPos)
        cleared.add(otherPos)
        triggers.add(bombPos to SpecialType.COLOR_BOMB)

        val convertToSpecial = otherCandy.special
        for (r in 0 until rows) {
          for (c in 0 until cols) {
            val cell = board[r][c]
            val targetCandy = cell.candy
            if (cell.active && targetCandy != null && targetCandy.flavor == otherCandy.flavor) {
              val p = GridPos(r, c)
              cleared.add(p)
              if (convertToSpecial == SpecialType.STRIPED_HORIZONTAL || convertToSpecial == SpecialType.STRIPED_VERTICAL) {
                val randomStripe = if (rng.nextBoolean()) SpecialType.STRIPED_HORIZONTAL else SpecialType.STRIPED_VERTICAL
                initialQueue.add(p to randomStripe)
              } else if (convertToSpecial == SpecialType.WRAPPED) {
                initialQueue.add(p to SpecialType.WRAPPED)
              } else if (targetCandy.special != SpecialType.NONE) {
                initialQueue.add(p to targetCandy.special)
              }
            }
          }
        }
      }

      sA == SpecialType.WRAPPED && sB == SpecialType.WRAPPED -> {
        cleared.add(a)
        cleared.add(b)
        triggers.add(b to SpecialType.WRAPPED)
        for (dr in -2..2) {
          for (dc in -2..2) {
            enqueuePos(GridPos(b.row + dr, b.col + dc))
          }
        }
      }

      (sA == SpecialType.WRAPPED && (sB == SpecialType.STRIPED_HORIZONTAL || sB == SpecialType.STRIPED_VERTICAL)) ||
        (sB == SpecialType.WRAPPED && (sA == SpecialType.STRIPED_HORIZONTAL || sA == SpecialType.STRIPED_VERTICAL)) -> {
        // Giant 3-row and 3-column blast centered at b
        cleared.add(a)
        cleared.add(b)
        triggers.add(b to SpecialType.STRIPED_HORIZONTAL)
        triggers.add(b to SpecialType.STRIPED_VERTICAL)
        for (dr in -1..1) {
          val rr = b.row + dr
          if (rr in 0 until rows) {
            for (c in 0 until cols) enqueuePos(GridPos(rr, c))
          }
        }
        for (dc in -1..1) {
          val cc = b.col + dc
          if (cc in 0 until cols) {
            for (r in 0 until rows) enqueuePos(GridPos(r, cc))
          }
        }
      }

      else -> {
        // Striped + Striped -> Cross blast
        cleared.add(a)
        cleared.add(b)
        triggers.add(b to SpecialType.STRIPED_HORIZONTAL)
        triggers.add(b to SpecialType.STRIPED_VERTICAL)
        for (c in 0 until cols) enqueuePos(GridPos(b.row, c))
        for (r in 0 until rows) enqueuePos(GridPos(r, b.col))
      }
    }

    expandSpecialQueue(board, initialQueue, cleared, triggers, setOf(a, b))
    val points = applyCellClearsAndBlockers(board, cleared, emptyMap())
    return ClearStepResult(
      clearedPositions = cleared,
      specialTriggers = triggers,
      spawnedSpecials = emptyMap(),
      basePointsEarned = points + 200,
      jelliesRemaining = countRemainingJellies(board),
    )
  }

  /**
   * Finds all match-3+ groups on the board, merging T/L intersections of the same flavor.
   */
  fun findMatches(
    board: Array<Array<BoardCell>>,
    preferredPositions: Set<GridPos> = emptySet(),
  ): List<MatchGroup> {
    val rows = board.size
    val cols = board[0].size
    val hRuns = mutableListOf<Pair<CandyFlavor, List<GridPos>>>()
    val vRuns = mutableListOf<Pair<CandyFlavor, List<GridPos>>>()

    // Horizontal runs
    for (r in 0 until rows) {
      var c = 0
      while (c < cols) {
        val cell = board[r][c]
        val candy = cell.candy
        if (!cell.active || candy == null || candy.special == SpecialType.COLOR_BOMB) {
          c++
          continue
        }
        val run = mutableListOf(GridPos(r, c))
        var nc = c + 1
        while (nc < cols) {
          val nextCell = board[r][nc]
          val nextCandy = nextCell.candy
          if (nextCell.active && nextCandy != null &&
            nextCandy.special != SpecialType.COLOR_BOMB &&
            nextCandy.flavor == candy.flavor
          ) {
            run.add(GridPos(r, nc))
            nc++
          } else {
            break
          }
        }
        if (run.size >= 3) hRuns.add(candy.flavor to run)
        c = nc
      }
    }

    // Vertical runs
    for (c in 0 until cols) {
      var r = 0
      while (r < rows) {
        val cell = board[r][c]
        val candy = cell.candy
        if (!cell.active || candy == null || candy.special == SpecialType.COLOR_BOMB) {
          r++
          continue
        }
        val run = mutableListOf(GridPos(r, c))
        var nr = r + 1
        while (nr < rows) {
          val nextCell = board[nr][c]
          val nextCandy = nextCell.candy
          if (nextCell.active && nextCandy != null &&
            nextCandy.special != SpecialType.COLOR_BOMB &&
            nextCandy.flavor == candy.flavor
          ) {
            run.add(GridPos(nr, c))
            nr++
          } else {
            break
          }
        }
        if (run.size >= 3) vRuns.add(candy.flavor to run)
        r = nr
      }
    }

    if (hRuns.isEmpty() && vRuns.isEmpty()) return emptyList()

    // Merge intersecting runs of the same flavor via union-find style grouping
    data class RunNode(val flavor: CandyFlavor, val isHorizontal: Boolean, val cells: Set<GridPos>)
    val allNodes = hRuns.map { RunNode(it.first, true, it.second.toSet()) } +
      vRuns.map { RunNode(it.first, false, it.second.toSet()) }

    val visited = BooleanArray(allNodes.size)
    val groups = mutableListOf<MatchGroup>()

    for (i in allNodes.indices) {
      if (visited[i]) continue
      visited[i] = true
      val queue = ArrayDeque<Int>()
      queue.add(i)
      val componentNodes = mutableListOf(allNodes[i])
      val mergedCells = allNodes[i].cells.toMutableSet()
      val flavor = allNodes[i].flavor

      while (queue.isNotEmpty()) {
        val curr = queue.removeFirst()
        for (j in allNodes.indices) {
          if (!visited[j] && allNodes[j].flavor == flavor) {
            if (allNodes[j].cells.any { it in mergedCells }) {
              visited[j] = true
              queue.add(j)
              componentNodes.add(allNodes[j])
              mergedCells.addAll(allNodes[j].cells)
            }
          }
        }
      }

      val hasHorizontal = componentNodes.any { it.isHorizontal }
      val hasVertical = componentNodes.any { !it.isHorizontal }
      val maxLineLen = componentNodes.maxOf { it.cells.size }

      val spawnSpecial = when {
        maxLineLen >= 5 -> SpecialType.COLOR_BOMB
        hasHorizontal && hasVertical -> SpecialType.WRAPPED
        maxLineLen == 4 -> {
          val fourNode = componentNodes.first { it.cells.size == 4 }
          if (fourNode.isHorizontal) SpecialType.STRIPED_VERTICAL else SpecialType.STRIPED_HORIZONTAL
        }
        else -> SpecialType.NONE
      }

      val spawnPos = mergedCells.firstOrNull {
        it in preferredPositions && board[it.row][it.col].blocker != TileBlocker.ICE
      } ?: mergedCells.firstOrNull {
        board[it.row][it.col].blocker != TileBlocker.ICE
      } ?: mergedCells.elementAt(mergedCells.size / 2)

      groups.add(
        MatchGroup(
          cells = mergedCells,
          flavor = flavor,
          spawnSpecial = spawnSpecial,
          spawnPos = spawnPos,
        ),
      )
    }

    return groups
  }

  /**
   * Resolves all current [matches], chains any special candies hit, updates blockers,
   * and spawns new special candies where earned.
   */
  fun resolveMatches(
    board: Array<Array<BoardCell>>,
    matches: List<MatchGroup>,
  ): ClearStepResult {
    val cleared = mutableSetOf<GridPos>()
    val queue = ArrayDeque<Pair<GridPos, SpecialType>>()
    val triggers = mutableListOf<Pair<GridPos, SpecialType>>()
    val spawned = mutableMapOf<GridPos, CandyTile>()

    for (group in matches) {
      for (pos in group.cells) {
        cleared.add(pos)
        val existing = board[pos.row][pos.col].candy
        if (existing != null && existing.special != SpecialType.NONE) {
          queue.add(pos to existing.special)
        }
      }
      if (group.spawnSpecial != SpecialType.NONE) {
        spawned[group.spawnPos] = CandyTile(
          id = allocateTileId(),
          flavor = group.flavor,
          special = group.spawnSpecial,
        )
      }
    }

    expandSpecialQueue(board, queue, cleared, triggers, emptySet())
    val points = applyCellClearsAndBlockers(board, cleared, spawned)

    return ClearStepResult(
      clearedPositions = cleared,
      specialTriggers = triggers,
      spawnedSpecials = spawned,
      basePointsEarned = points,
      jelliesRemaining = countRemainingJellies(board),
    )
  }

  /**
   * Destroys a single cell using the Hammer booster (even breaks Ice or 1 Jelly layer).
   */
  fun applyHammerBooster(board: Array<Array<BoardCell>>, target: GridPos): ClearStepResult {
    if (!inBounds(board, target) || !board[target.row][target.col].active) {
      return ClearStepResult(emptySet(), emptyList(), emptyMap(), 0, countRemainingJellies(board))
    }
    val cell = board[target.row][target.col]
    if (cell.blocker == TileBlocker.ICE) {
      board[target.row][target.col] = cell.copy(blocker = TileBlocker.NONE)
      return ClearStepResult(
        clearedPositions = setOf(target),
        specialTriggers = emptyList(),
        spawnedSpecials = emptyMap(),
        basePointsEarned = 120,
        jelliesRemaining = countRemainingJellies(board),
      )
    }

    val cleared = mutableSetOf(target)
    val queue = ArrayDeque<Pair<GridPos, SpecialType>>()
    val triggers = mutableListOf<Pair<GridPos, SpecialType>>()
    val existing = cell.candy
    if (existing != null && existing.special != SpecialType.NONE) {
      queue.add(target to existing.special)
    }
    expandSpecialQueue(board, queue, cleared, triggers, emptySet())
    val points = applyCellClearsAndBlockers(board, cleared, emptyMap())
    return ClearStepResult(cleared, triggers, emptyMap(), points, countRemainingJellies(board))
  }

  /**
   * Destroys all candies matching the flavor at [target] using the Color Bomb booster.
   */
  fun applyColorBombBooster(board: Array<Array<BoardCell>>, target: GridPos): ClearStepResult {
    if (!inBounds(board, target)) {
      return ClearStepResult(emptySet(), emptyList(), emptyMap(), 0, countRemainingJellies(board))
    }
    val candy = board[target.row][target.col].candy
      ?: return ClearStepResult(emptySet(), emptyList(), emptyMap(), 0, countRemainingJellies(board))

    val targetFlavor = if (candy.special == SpecialType.COLOR_BOMB) {
      findMostCommonFlavor(board) ?: candy.flavor
    } else {
      candy.flavor
    }

    val cleared = mutableSetOf<GridPos>()
    val queue = ArrayDeque<Pair<GridPos, SpecialType>>()
    val triggers = mutableListOf(target to SpecialType.COLOR_BOMB)

    for (r in board.indices) {
      for (c in board[r].indices) {
        val cell = board[r][c]
        if (cell.active && cell.candy?.flavor == targetFlavor) {
          val pos = GridPos(r, c)
          cleared.add(pos)
          if (cell.candy.special != SpecialType.NONE) {
            queue.add(pos to cell.candy.special)
          }
        }
      }
    }

    expandSpecialQueue(board, queue, cleared, triggers, emptySet())
    val points = applyCellClearsAndBlockers(board, cleared, emptyMap())
    return ClearStepResult(cleared, triggers, emptyMap(), points + 150, countRemainingJellies(board))
  }

  private fun expandSpecialQueue(
    board: Array<Array<BoardCell>>,
    queue: ArrayDeque<Pair<GridPos, SpecialType>>,
    cleared: MutableSet<GridPos>,
    triggers: MutableList<Pair<GridPos, SpecialType>>,
    alreadyProcessed: Set<GridPos>,
  ) {
    val rows = board.size
    val cols = board[0].size
    val processed = alreadyProcessed.toMutableSet()

    fun addTarget(pos: GridPos) {
      if (!inBounds(board, pos) || !board[pos.row][pos.col].active) return
      if (cleared.add(pos)) {
        val c = board[pos.row][pos.col].candy
        if (c != null && c.special != SpecialType.NONE && pos !in processed) {
          queue.add(pos to c.special)
        }
      }
    }

    while (queue.isNotEmpty()) {
      val (pos, special) = queue.removeFirst()
      if (!processed.add(pos)) continue
      triggers.add(pos to special)

      when (special) {
        SpecialType.STRIPED_HORIZONTAL -> {
          for (c in 0 until cols) addTarget(GridPos(pos.row, c))
        }
        SpecialType.STRIPED_VERTICAL -> {
          for (r in 0 until rows) addTarget(GridPos(r, pos.col))
        }
        SpecialType.WRAPPED -> {
          for (dr in -1..1) {
            for (dc in -1..1) {
              addTarget(GridPos(pos.row + dr, pos.col + dc))
            }
          }
        }
        SpecialType.COLOR_BOMB -> {
          val targetFlavor = findMostCommonFlavor(board)
          if (targetFlavor != null) {
            for (r in 0 until rows) {
              for (c in 0 until cols) {
                val cell = board[r][c]
                if (cell.active && cell.candy?.flavor == targetFlavor) {
                  addTarget(GridPos(r, c))
                }
              }
            }
          }
        }
        SpecialType.NONE -> Unit
      }
    }
  }

  private fun findMostCommonFlavor(board: Array<Array<BoardCell>>): CandyFlavor? {
    val counts = mutableMapOf<CandyFlavor, Int>()
    for (row in board) {
      for (cell in row) {
        val c = cell.candy ?: continue
        if (cell.active && c.special != SpecialType.COLOR_BOMB) {
          counts[c.flavor] = (counts[c.flavor] ?: 0) + 1
        }
      }
    }
    return counts.maxByOrNull { it.value }?.key
  }

  private fun applyCellClearsAndBlockers(
    board: Array<Array<BoardCell>>,
    cleared: Set<GridPos>,
    spawnedSpecials: Map<GridPos, CandyTile>,
  ): Int {
    var points = 0
    val brokenIcePositions = mutableSetOf<GridPos>()

    // Adjacent normal matches also break Ice
    val dirs = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
    for (pos in cleared) {
      val cell = board[pos.row][pos.col]
      if (cell.blocker != TileBlocker.ICE) {
        for ((dr, dc) in dirs) {
          val np = GridPos(pos.row + dr, pos.col + dc)
          if (inBounds(board, np) && board[np.row][np.col].blocker == TileBlocker.ICE) {
            brokenIcePositions.add(np)
          }
        }
      }
    }

    for (pos in cleared) {
      val cell = board[pos.row][pos.col]
      if (!cell.active) continue

      if (cell.blocker == TileBlocker.ICE) {
        // Special blast hit ice directly: unfreeze tile, keep candy intact
        board[pos.row][pos.col] = cell.copy(blocker = TileBlocker.NONE)
        points += 80
        continue
      }

      val nextBlocker = when (cell.blocker) {
        TileBlocker.JELLY_DOUBLE -> {
          points += 100
          TileBlocker.JELLY_SINGLE
        }
        TileBlocker.JELLY_SINGLE -> {
          points += 100
          TileBlocker.NONE
        }
        else -> TileBlocker.NONE
      }

      val replacementCandy = spawnedSpecials[pos]
      board[pos.row][pos.col] = cell.copy(
        blocker = nextBlocker,
        candy = replacementCandy,
      )
      points += 50
    }

    for (icePos in brokenIcePositions) {
      val cell = board[icePos.row][icePos.col]
      if (cell.blocker == TileBlocker.ICE) {
        board[icePos.row][icePos.col] = cell.copy(blocker = TileBlocker.NONE)
        points += 80
      }
    }

    return points
  }

  /**
   * Drops candies down into empty active cells (without passing through ICE) and spawns new candies at the top.
   * Returns list of [GravityMove] so the 60fps Canvas can interpolate falling distances smoothly.
   */
  fun applyGravityAndRefill(
    board: Array<Array<BoardCell>>,
    flavorCount: Int,
  ): List<GravityMove> {
    val rows = board.size
    val cols = board[0].size
    val flavors = CandyFlavor.entries.take(flavorCount)
    val moves = mutableListOf<GravityMove>()

    for (c in 0 until cols) {
      // Partition column into segments split by inactive holes or ICE cells (ice holds its candy in place)
      var segmentBottom = rows - 1
      while (segmentBottom >= 0) {
        val bottomCell = board[segmentBottom][c]
        if (!bottomCell.active || bottomCell.blocker == TileBlocker.ICE) {
          segmentBottom--
          continue
        }

        // Find top of this contiguous active & non-ice segment
        var segmentTop = segmentBottom
        while (segmentTop - 1 >= 0 &&
          board[segmentTop - 1][c].active &&
          board[segmentTop - 1][c].blocker != TileBlocker.ICE
        ) {
          segmentTop--
        }

        // Compact candies downward within [segmentTop..segmentBottom]
        var writeRow = segmentBottom
        for (readRow in segmentBottom downTo segmentTop) {
          val candy = board[readRow][c].candy
          if (candy != null) {
            if (writeRow != readRow) {
              board[writeRow][c] = board[writeRow][c].copy(candy = candy)
              board[readRow][c] = board[readRow][c].copy(candy = null)
              moves.add(
                GravityMove(
                  tileId = candy.id,
                  fromRow = readRow,
                  toRow = writeRow,
                  col = c,
                  isNewSpawn = false,
                ),
              )
            }
            writeRow--
          }
        }

        // Spawn fresh candies for remaining empty slots in this segment
        val emptyCount = writeRow - segmentTop + 1
        var spawnOffset = 1
        for (targetRow in writeRow downTo segmentTop) {
          val fresh = CandyTile(id = allocateTileId(), flavor = flavors.random(rng))
          board[targetRow][c] = board[targetRow][c].copy(candy = fresh)
          moves.add(
            GravityMove(
              tileId = fresh.id,
              fromRow = segmentTop - (emptyCount - spawnOffset + 1),
              toRow = targetRow,
              col = c,
              isNewSpawn = true,
            ),
          )
          spawnOffset++
        }

        segmentBottom = segmentTop - 1
      }
    }

    return moves
  }

  fun findValidMove(board: Array<Array<BoardCell>>): SwapMove? {
    val rows = board.size
    val cols = board[0].size
    val dirs = listOf(0 to 1, 1 to 0)

    for (r in 0 until rows) {
      for (c in 0 until cols) {
        val a = GridPos(r, c)
        if (!board[r][c].isSwappable) continue

        for ((dr, dc) in dirs) {
          val b = GridPos(r + dr, c + dc)
          if (!canSwap(board, a, b)) continue

          if (isSpecialComboSwap(board, a, b)) {
            return SwapMove(a, b)
          }

          swap(board, a, b)
          val hasMatch = findMatches(board).isNotEmpty()
          swap(board, a, b)
          if (hasMatch) return SwapMove(a, b)
        }
      }
    }
    return null
  }

  /**
   * Shuffles swappable candies on the board until no pre-existing matches exist
   * AND at least one valid move exists.
   */
  fun shuffleBoard(board: Array<Array<BoardCell>>, flavorCount: Int) {
    val swappablePositions = mutableListOf<GridPos>()
    val candies = mutableListOf<CandyTile>()

    for (r in board.indices) {
      for (c in board[r].indices) {
        val cell = board[r][c]
        if (cell.isSwappable && cell.candy != null) {
          swappablePositions.add(GridPos(r, c))
          candies.add(cell.candy)
        }
      }
    }
    if (swappablePositions.size < 3) return

    repeat(30) {
      candies.shuffle(rng)
      for (i in swappablePositions.indices) {
        val p = swappablePositions[i]
        board[p.row][p.col] = board[p.row][p.col].copy(candy = candies[i])
      }
      if (findMatches(board).isEmpty() && findValidMove(board) != null) {
        return
      }
    }

    // Fallback: regenerate swappable candies cleanly without matches
    val flavors = CandyFlavor.entries.take(flavorCount)
    for (p in swappablePositions) {
      val existingSpecial = board[p.row][p.col].candy?.special ?: SpecialType.NONE
      board[p.row][p.col] = board[p.row][p.col].copy(
        candy = CandyTile(id = allocateTileId(), flavor = flavors.random(rng), special = existingSpecial),
      )
    }
    // Strip accidental matches
    var safety = 0
    while (findMatches(board).isNotEmpty() && safety < 20) {
      safety++
      for (group in findMatches(board)) {
        val p = group.cells.first()
        if (board[p.row][p.col].isSwappable) {
          val otherFlavor = flavors.first { it != group.flavor }
          board[p.row][p.col] = board[p.row][p.col].copy(
            candy = CandyTile(id = allocateTileId(), flavor = otherFlavor),
          )
        }
      }
    }
  }

  fun countRemainingJellies(board: Array<Array<BoardCell>>): Int {
    var total = 0
    for (row in board) {
      for (cell in row) {
        when (cell.blocker) {
          TileBlocker.JELLY_SINGLE -> total += 1
          TileBlocker.JELLY_DOUBLE -> total += 2
          else -> Unit
        }
      }
    }
    return total
  }

  private fun inBounds(board: Array<Array<BoardCell>>, pos: GridPos): Boolean =
    pos.row in board.indices && pos.col in board[0].indices
}
