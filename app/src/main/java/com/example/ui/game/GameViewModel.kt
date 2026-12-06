package com.example.ui.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.CandySoundEngine
import com.example.data.OfflineProgressRepository
import com.example.game.BoardCell
import com.example.game.BoosterType
import com.example.game.CandyFlavor
import com.example.game.GameStatus
import com.example.game.GravityMove
import com.example.game.GridPos
import com.example.game.InfinityLevelGenerator
import com.example.game.LevelConfig
import com.example.game.LevelObjective
import com.example.game.Match3Engine
import com.example.game.ProgressSummary
import com.example.game.SpecialType
import com.example.game.SwapMove
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

sealed interface BoardVisualCue {
  data object Reset : BoardVisualCue
  data class Swap(
    val tileIdA: Long,
    val tileIdB: Long,
    val posA: GridPos,
    val posB: GridPos,
    val revert: Boolean,
  ) : BoardVisualCue

  data class Pop(
    val clearedTiles: List<Pair<GridPos, CandyFlavor>>,
    val triggers: List<Pair<GridPos, SpecialType>>,
    val colorBombSource: GridPos? = null,
  ) : BoardVisualCue

  data class Gravity(val moves: List<GravityMove>) : BoardVisualCue
}

sealed interface GameFeedbackCue {
  data object SwapTick : GameFeedbackCue
  data object InvalidBuzz : GameFeedbackCue
  data class ComboImpact(val heavy: Boolean) : GameFeedbackCue
}

data class GameUiState(
  val levelConfig: LevelConfig = InfinityLevelGenerator.generateLevel(1),
  val isInfinityMarathon: Boolean = false,
  val infinityWave: Int = 1,
  val infinityMultiplier: Float = 1.0f,
  val board: List<List<BoardCell>> = emptyList(),
  val score: Int = 0,
  val waveScore: Int = 0,
  val movesLeft: Int = 24,
  val jelliesRemaining: Int = 0,
  val totalJellies: Int = 0,
  val comboCount: Int = 0,
  val comboBanner: String? = null,
  val status: GameStatus = GameStatus.IDLE,
  val selectedPos: GridPos? = null,
  val hintMove: SwapMove? = null,
  val activeBooster: BoosterType? = null,
  val statusNotice: String? = null,
  val earnedStars: Int = 0,
  val targetBannerShown: Boolean = false,
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = OfflineProgressRepository(application.applicationContext)
  private val engine = Match3Engine()
  private val soundEngine = CandySoundEngine()

  val progress: StateFlow<ProgressSummary> = repository.progressFlow.stateIn(
    scope = viewModelScope,
    started = SharingStarted.Eagerly,
    initialValue = ProgressSummary(),
  )

  private val _uiState = MutableStateFlow(GameUiState())
  val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

  private val _visualCues = MutableSharedFlow<BoardVisualCue>(extraBufferCapacity = 64)
  val visualCues: SharedFlow<BoardVisualCue> = _visualCues.asSharedFlow()

  private val _feedbackCues = MutableSharedFlow<GameFeedbackCue>(extraBufferCapacity = 16)
  val feedbackCues: SharedFlow<GameFeedbackCue> = _feedbackCues.asSharedFlow()

  private var internalBoard: Array<Array<BoardCell>> = emptyArray()
  private var activeTurnJob: Job? = null
  private var hintJob: Job? = null
  private var pendingPause = false

  init {
    viewModelScope.launch {
      progress.collect { summary ->
        soundEngine.enabled = summary.soundEnabled
      }
    }
    // Pre-warm procedural level generator & engine off the main thread so entering a level has zero hitch
    viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
      val warmCfg = InfinityLevelGenerator.generateLevel(1)
      engine.createInitialBoard(warmCfg)
    }
  }

  fun startLevel(levelNumber: Int) {
    activeTurnJob?.cancel()
    hintJob?.cancel()
    pendingPause = false
    val config = InfinityLevelGenerator.generateLevel(levelNumber)
    internalBoard = engine.createInitialBoard(config)
    val jellies = engine.countRemainingJellies(internalBoard)
    _visualCues.tryEmit(BoardVisualCue.Reset)
    _uiState.value = GameUiState(
      levelConfig = config,
      isInfinityMarathon = false,
      infinityWave = 1,
      infinityMultiplier = 1.0f,
      board = snapshotBoard(),
      score = 0,
      waveScore = 0,
      movesLeft = config.maxMoves,
      jelliesRemaining = jellies,
      totalJellies = jellies,
      status = GameStatus.IDLE,
    )
    scheduleAutoHint()
  }

  fun startInfinityMarathon() {
    activeTurnJob?.cancel()
    hintJob?.cancel()
    pendingPause = false
    val config = InfinityLevelGenerator.generateLevel(1)
    internalBoard = engine.createInitialBoard(config)
    val jellies = engine.countRemainingJellies(internalBoard)
    _visualCues.tryEmit(BoardVisualCue.Reset)
    _uiState.value = GameUiState(
      levelConfig = config,
      isInfinityMarathon = true,
      infinityWave = 1,
      infinityMultiplier = 1.0f,
      board = snapshotBoard(),
      score = 0,
      waveScore = 0,
      movesLeft = 25,
      jelliesRemaining = jellies,
      totalJellies = jellies,
      status = GameStatus.IDLE,
      statusNotice = "Mode Infinity: Terus naik gelombang tanpa batas!",
    )
    scheduleAutoHint()
  }

  fun toggleSound() {
    val next = !progress.value.soundEnabled
    soundEngine.enabled = next
    viewModelScope.launch { repository.setSoundEnabled(next) }
  }

  fun toggleHaptics() {
    val next = !progress.value.hapticsEnabled
    viewModelScope.launch { repository.setHapticsEnabled(next) }
  }

  fun pauseGame() {
    val current = _uiState.value.status
    if (current == GameStatus.IDLE) {
      pendingPause = false
      _uiState.update { it.copy(status = GameStatus.PAUSED) }
    } else if (current == GameStatus.ANIMATING) {
      pendingPause = true
    }
  }

  fun resumeGame() {
    pendingPause = false
    _uiState.update { state ->
      if (state.status == GameStatus.PAUSED) state.copy(status = GameStatus.IDLE) else state
    }
  }

  fun restartCurrentGame() {
    val current = _uiState.value
    if (current.isInfinityMarathon) {
      startInfinityMarathon()
    } else {
      startLevel(current.levelConfig.levelNumber)
    }
  }

  fun nextLevel() {
    val nextNum = _uiState.value.levelConfig.levelNumber + 1
    startLevel(nextNum)
  }

  fun requestHint() {
    val state = _uiState.value
    if (state.status != GameStatus.IDLE || internalBoard.isEmpty()) return
    val move = engine.findValidMove(internalBoard)
    if (move != null) {
      _uiState.update { it.copy(hintMove = move) }
    }
  }

  fun activateBooster(type: BoosterType) {
    val state = _uiState.value
    if (state.status != GameStatus.IDLE) return

    val available = when (type) {
      BoosterType.HAMMER -> progress.value.hammerCount
      BoosterType.SHUFFLE -> progress.value.shuffleCount
      BoosterType.COLOR_BOMB -> progress.value.bombCount
    }
    if (available <= 0) return

    if (type == BoosterType.SHUFFLE) {
      activeTurnJob = viewModelScope.launch {
        if (!repository.consumeBooster(BoosterType.SHUFFLE)) return@launch
        _uiState.update { it.copy(status = GameStatus.ANIMATING, selectedPos = null, hintMove = null, activeBooster = null) }
        soundEngine.playSwap()
        engine.shuffleBoard(internalBoard, _uiState.value.levelConfig.flavorCount)
        _visualCues.tryEmit(BoardVisualCue.Reset)
        _uiState.update {
          it.copy(
            board = snapshotBoard(),
            status = GameStatus.IDLE,
            statusNotice = "Papan diacak ulang!",
          )
        }
        delay(1200)
        _uiState.update { it.copy(statusNotice = null) }
      }
      return
    }

    _uiState.update {
      val toggled = if (it.activeBooster == type) null else type
      it.copy(activeBooster = toggled, selectedPos = null, hintMove = null)
    }
  }

  fun cancelBooster() {
    _uiState.update { it.copy(activeBooster = null) }
  }

  fun onCellTap(pos: GridPos) {
    val state = _uiState.value
    if (state.status != GameStatus.IDLE || internalBoard.isEmpty()) return
    if (pos.row !in internalBoard.indices || pos.col !in internalBoard[0].indices) return
    val tappedCell = internalBoard[pos.row][pos.col]
    if (!tappedCell.active) return

    // Handle armed booster first
    val booster = state.activeBooster
    if (booster != null) {
      executeTargetedBooster(booster, pos)
      return
    }

    if (!tappedCell.isSwappable) {
      _feedbackCues.tryEmit(GameFeedbackCue.InvalidBuzz)
      return
    }

    val currentSel = state.selectedPos
    if (currentSel == null) {
      _uiState.update { it.copy(selectedPos = pos, hintMove = null) }
      return
    }
    if (currentSel == pos) {
      _uiState.update { it.copy(selectedPos = null) }
      return
    }

    val isAdjacent = abs(currentSel.row - pos.row) + abs(currentSel.col - pos.col) == 1
    if (isAdjacent) {
      attemptSwap(currentSel, pos)
    } else {
      _uiState.update { it.copy(selectedPos = pos, hintMove = null) }
    }
  }

  fun onSwipeSwap(from: GridPos, to: GridPos) {
    val state = _uiState.value
    if (state.status != GameStatus.IDLE || state.activeBooster != null) return
    attemptSwap(from, to)
  }

  private fun executeTargetedBooster(booster: BoosterType, target: GridPos) {
    if (internalBoard[target.row][target.col].candy == null) return
    activeTurnJob = viewModelScope.launch {
      if (!repository.consumeBooster(booster)) {
        _uiState.update { it.copy(activeBooster = null) }
        return@launch
      }
      hintJob?.cancel()
      _uiState.update { it.copy(status = GameStatus.ANIMATING, activeBooster = null, selectedPos = null, hintMove = null) }

      val beforeColors = captureFlavors(internalBoard)
      val res = when (booster) {
        BoosterType.HAMMER -> engine.applyHammerBooster(internalBoard, target)
        BoosterType.COLOR_BOMB -> engine.applyColorBombBooster(internalBoard, target)
        BoosterType.SHUFFLE -> return@launch
      }

      soundEngine.playSpecialBlast()
      _feedbackCues.tryEmit(GameFeedbackCue.ComboImpact(heavy = true))
      _visualCues.tryEmit(
        BoardVisualCue.Pop(
          clearedTiles = res.clearedPositions.mapNotNull { p -> beforeColors[p]?.let { p to it } },
          triggers = res.specialTriggers,
          colorBombSource = if (booster == BoosterType.COLOR_BOMB) target else null,
        ),
      )

      val gained = (res.basePointsEarned * _uiState.value.infinityMultiplier).roundToInt()
      _uiState.update {
        it.copy(
          board = snapshotBoard(),
          score = it.score + gained,
          waveScore = it.waveScore + gained,
          jelliesRemaining = res.jelliesRemaining,
        )
      }
      delay(220)
      runGravityAndCascades(startingCombo = 1)
      finalizeTurnAfterCascades()
    }
  }

  private fun attemptSwap(a: GridPos, b: GridPos) {
    if (!engine.canSwap(internalBoard, a, b)) {
      _uiState.update { it.copy(selectedPos = null) }
      _feedbackCues.tryEmit(GameFeedbackCue.InvalidBuzz)
      return
    }

    hintJob?.cancel()
    val tileA = internalBoard[a.row][a.col].candy ?: return
    val tileB = internalBoard[b.row][b.col].candy ?: return

    activeTurnJob = viewModelScope.launch {
      _uiState.update {
        it.copy(
          status = GameStatus.ANIMATING,
          selectedPos = null,
          hintMove = null,
          comboCount = 0,
          comboBanner = null,
          statusNotice = null,
        )
      }

      engine.swap(internalBoard, a, b)
      val isSpecialCombo = engine.isSpecialComboSwap(internalBoard, a, b)
      val matches = if (isSpecialCombo) emptyList() else engine.findMatches(internalBoard, setOf(a, b))

      if (!isSpecialCombo && matches.isEmpty()) {
        // Revert invalid swap with quick bounce animation
        engine.swap(internalBoard, a, b)
        soundEngine.playInvalidSwap()
        _feedbackCues.tryEmit(GameFeedbackCue.InvalidBuzz)
        _visualCues.tryEmit(BoardVisualCue.Swap(tileA.id, tileB.id, a, b, revert = true))
        delay(195)
        _uiState.update { it.copy(status = GameStatus.IDLE) }
        scheduleAutoHint()
        return@launch
      }

      // Valid move!
      soundEngine.playSwap()
      _feedbackCues.tryEmit(GameFeedbackCue.SwapTick)
      _visualCues.tryEmit(BoardVisualCue.Swap(tileA.id, tileB.id, a, b, revert = false))
      _uiState.update { it.copy(board = snapshotBoard(), movesLeft = (it.movesLeft - 1).coerceAtLeast(0)) }
      delay(115)

      if (isSpecialCombo) {
        val beforeColors = captureFlavors(internalBoard)
        val bombSrc = when {
          tileA.special == SpecialType.COLOR_BOMB -> b
          tileB.special == SpecialType.COLOR_BOMB -> a
          else -> null
        }
        val res = engine.executeSpecialCombo(internalBoard, a, b)
        soundEngine.playSpecialBlast()
        _feedbackCues.tryEmit(GameFeedbackCue.ComboImpact(heavy = true))
        _visualCues.tryEmit(
          BoardVisualCue.Pop(
            clearedTiles = res.clearedPositions.mapNotNull { p -> beforeColors[p]?.let { p to it } },
            triggers = res.specialTriggers,
            colorBombSource = bombSrc,
          ),
        )
        val gained = (res.basePointsEarned * _uiState.value.infinityMultiplier).roundToInt()
        _uiState.update {
          it.copy(
            board = snapshotBoard(),
            score = it.score + gained,
            waveScore = it.waveScore + gained,
            jelliesRemaining = res.jelliesRemaining,
            comboCount = 2,
            comboBanner = comboTextFor(2),
          )
        }
        delay(185)
        runGravityAndCascades(startingCombo = 2)
      } else {
        runGravityAndCascades(startingCombo = 0, preferredSwapSpots = setOf(a, b))
      }

      finalizeTurnAfterCascades()
    }
  }

  private suspend fun runGravityAndCascades(
    startingCombo: Int,
    preferredSwapSpots: Set<GridPos> = emptySet(),
  ) {
    var combo = startingCombo
    var firstPass = true
    while (true) {
      val matches = engine.findMatches(
        internalBoard,
        preferredPositions = if (firstPass) preferredSwapSpots else emptySet(),
      )
      firstPass = false

      if (matches.isEmpty()) {
        // Check if there are empty slots needing gravity (e.g. after SpecialCombo or Hammer)
        val gravityOnly = engine.applyGravityAndRefill(internalBoard, _uiState.value.levelConfig.flavorCount)
        if (gravityOnly.isNotEmpty()) {
          _visualCues.tryEmit(BoardVisualCue.Gravity(gravityOnly))
          _uiState.update { it.copy(board = snapshotBoard()) }
          delay(195)
          continue
        }
        break
      }

      combo++
      val beforeColors = captureFlavors(internalBoard)
      val res = engine.resolveMatches(internalBoard, matches)

      if (res.specialTriggers.isNotEmpty()) {
        soundEngine.playSpecialBlast()
        _feedbackCues.tryEmit(GameFeedbackCue.ComboImpact(heavy = true))
      } else {
        soundEngine.playMatch(combo)
        _feedbackCues.tryEmit(GameFeedbackCue.ComboImpact(heavy = combo >= 3))
      }

      _visualCues.tryEmit(
        BoardVisualCue.Pop(
          clearedTiles = res.clearedPositions.mapNotNull { p -> beforeColors[p]?.let { p to it } },
          triggers = res.specialTriggers,
        ),
      )

      val comboMult = 1f + (combo - 1) * 0.35f
      val gained = (res.basePointsEarned * comboMult * _uiState.value.infinityMultiplier).roundToInt()
      _uiState.update {
        it.copy(
          board = snapshotBoard(),
          score = it.score + gained,
          waveScore = it.waveScore + gained,
          jelliesRemaining = res.jelliesRemaining,
          comboCount = combo,
          comboBanner = if (combo >= 2) comboTextFor(combo) else null,
        )
      }
      delay(155)

      val gravityMoves = engine.applyGravityAndRefill(internalBoard, _uiState.value.levelConfig.flavorCount)
      if (gravityMoves.isNotEmpty()) {
        _visualCues.tryEmit(BoardVisualCue.Gravity(gravityMoves))
        _uiState.update { it.copy(board = snapshotBoard()) }
        delay(195)
      }
    }
  }

  private suspend fun finalizeTurnAfterCascades() {
    val state = _uiState.value
    val config = state.levelConfig

    // In Infinity Marathon, evaluate objective against points earned in THIS wave (waveScore)
    if (state.isInfinityMarathon) {
      val waveMet = when (val obj = config.objective) {
        is LevelObjective.Score -> state.waveScore >= obj.targetScore
        is LevelObjective.ClearJelly -> state.jelliesRemaining == 0
      }

      if (waveMet) {
        val nextWave = state.infinityWave + 1
        val bonusMoves = 8
        val newMoves = (state.movesLeft + bonusMoves).coerceAtMost(35)
        val nextConfig = InfinityLevelGenerator.generateLevel(nextWave)
        val nextMultiplier = 1.0f + (nextWave - 1) * 0.25f

        soundEngine.playWinFanfare()
        _uiState.update {
          it.copy(
            comboBanner = "GELOMBANG $nextWave! +$bonusMoves Langkah",
            statusNotice = "Skor x${String.format("%.2f", nextMultiplier)}",
          )
        }
        delay(1000)

        internalBoard = engine.createInitialBoard(nextConfig)
        val jellies = engine.countRemainingJellies(internalBoard)
        _visualCues.tryEmit(BoardVisualCue.Reset)
        val nextStatus = if (pendingPause) GameStatus.PAUSED else GameStatus.IDLE
        pendingPause = false
        _uiState.update {
          it.copy(
            levelConfig = nextConfig,
            infinityWave = nextWave,
            infinityMultiplier = nextMultiplier,
            board = snapshotBoard(),
            waveScore = 0,
            movesLeft = newMoves,
            jelliesRemaining = jellies,
            totalJellies = jellies,
            comboBanner = null,
            statusNotice = null,
            targetBannerShown = false,
            status = nextStatus,
          )
        }
        repository.recordInfinityResult(nextWave, state.score)
        if (nextStatus == GameStatus.IDLE) scheduleAutoHint()
        return
      }
    } else {
      // Standard Progressive Level:
      // - Jelly level wins when all jellies are cleared.
      // - Score level lets player keep playing with remaining moves to chase 3 stars,
      //   only ending early if 3-star target is reached, OR finishing once movesLeft == 0.
      val winEarly = when (config.objective) {
        is LevelObjective.ClearJelly -> state.jelliesRemaining == 0
        is LevelObjective.Score -> state.score >= config.starThresholds.third
      }

      val passAtZeroMoves = when (val obj = config.objective) {
        is LevelObjective.ClearJelly -> state.jelliesRemaining == 0
        is LevelObjective.Score -> state.score >= obj.targetScore
      }

      if (winEarly || (state.movesLeft <= 0 && passAtZeroMoves)) {
        pendingPause = false
        val bonusPerMove = if (config.objective is LevelObjective.ClearJelly) 250 else 120
        val moveBonus = state.movesLeft * bonusPerMove
        val finalScore = state.score + moveBonus
        val stars = calculateStars(finalScore, config.starThresholds).coerceAtLeast(1)
        soundEngine.playWinFanfare()
        repository.recordLevelWin(config.levelNumber, finalScore, stars)
        _uiState.update {
          it.copy(
            score = finalScore,
            earnedStars = stars,
            comboBanner = if (moveBonus > 0) "SUGAR CRUSH! +$moveBonus" else "MANIS SEKALI!",
            status = GameStatus.WON,
          )
        }
        return
      }

      // Show encouraging non-blocking notice the first time 1-star minimum is passed while moves remain
      if (config.objective is LevelObjective.Score &&
        state.score >= config.objective.targetScore &&
        !state.targetBannerShown &&
        state.movesLeft > 0
      ) {
        _uiState.update {
          it.copy(
            targetBannerShown = true,
            statusNotice = "Target 1★ tercapai! Kejar 3★ dengan sisa langkah!",
          )
        }
      }
    }

    // Out of moves -> Lost (objective not met)
    if (state.movesLeft <= 0) {
      pendingPause = false
      soundEngine.playFail()
      if (state.isInfinityMarathon) {
        repository.recordInfinityResult(state.infinityWave, state.score)
      }
      _uiState.update {
        it.copy(
          comboBanner = null,
          status = GameStatus.LOST,
        )
      }
      return
    }

    // Check deadlock -> auto-shuffle
    if (engine.findValidMove(internalBoard) == null) {
      _uiState.update { it.copy(statusNotice = "Tidak ada langkah, mengacak papan...") }
      delay(650)
      engine.shuffleBoard(internalBoard, config.flavorCount)
      _visualCues.tryEmit(BoardVisualCue.Reset)
      _uiState.update {
        it.copy(
          board = snapshotBoard(),
          statusNotice = null,
        )
      }
    }

    val nextStatus = if (pendingPause) GameStatus.PAUSED else GameStatus.IDLE
    pendingPause = false
    _uiState.update { it.copy(status = nextStatus, comboBanner = null) }
    if (nextStatus == GameStatus.IDLE) scheduleAutoHint()
  }

  private fun scheduleAutoHint() {
    hintJob?.cancel()
    hintJob = viewModelScope.launch {
      delay(6500)
      val state = _uiState.value
      if (state.status == GameStatus.IDLE && state.hintMove == null && state.activeBooster == null) {
        val hint = engine.findValidMove(internalBoard)
        if (hint != null) {
          _uiState.update { it.copy(hintMove = hint) }
        }
      }
    }
  }

  private fun calculateStars(score: Int, thresholds: Triple<Int, Int, Int>): Int = when {
    score >= thresholds.third -> 3
    score >= thresholds.second -> 2
    score >= thresholds.first -> 1
    else -> 1
  }

  private fun comboTextFor(combo: Int): String = when {
    combo >= 5 -> "SUGAR CRUSH!"
    combo == 4 -> "Spektakuler!"
    combo == 3 -> "Luar Biasa!"
    else -> "Manis!"
  }

  private fun captureFlavors(board: Array<Array<BoardCell>>): Map<GridPos, CandyFlavor> {
    val map = HashMap<GridPos, CandyFlavor>(64)
    for (r in board.indices) {
      for (c in board[r].indices) {
        val candy = board[r][c].candy
        if (candy != null) map[GridPos(r, c)] = candy.flavor
      }
    }
    return map
  }

  private fun snapshotBoard(): List<List<BoardCell>> =
    internalBoard.map { row -> row.toList() }
}
