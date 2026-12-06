package com.example.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.game.BoardCell
import com.example.game.GridPos
import com.example.game.SwapMove
import com.example.ui.theme.CandyPalette
import kotlinx.coroutines.flow.SharedFlow
import kotlin.math.abs
import kotlin.math.min

@Composable
fun CandyBoardCanvas(
  board: List<List<BoardCell>>,
  selectedPos: GridPos?,
  hintMove: SwapMove?,
  visualCues: SharedFlow<BoardVisualCue>,
  onCellTap: (GridPos) -> Unit,
  onSwipeSwap: (GridPos, GridPos) -> Unit,
  modifier: Modifier = Modifier,
) {
  val animator = remember { CandyBoardAnimator() }

  // 60 FPS (vsync-locked) frame loop
  LaunchedEffect(Unit) {
    while (true) {
      withFrameNanos { frameTimeNanos ->
        animator.step(frameTimeNanos)
      }
    }
  }

  LaunchedEffect(visualCues) {
    visualCues.collect { cue ->
      when (cue) {
        BoardVisualCue.Reset -> animator.resetAll()
        is BoardVisualCue.Swap -> animator.queueSwapAnimation(
          tileIdA = cue.tileIdA,
          tileIdB = cue.tileIdB,
          posA = cue.posA,
          posB = cue.posB,
          revert = cue.revert,
        )
        is BoardVisualCue.Pop -> animator.spawnPopVfx(
          clearedTiles = cue.clearedTiles,
          triggers = cue.triggers,
          colorBombSource = cue.colorBombSource,
        )
        is BoardVisualCue.Gravity -> animator.queueGravityMoves(cue.moves)
      }
    }
  }

  val latestBoard by rememberUpdatedState(board)
  val latestOnTap by rememberUpdatedState(onCellTap)
  val latestOnSwipe by rememberUpdatedState(onSwipeSwap)

  val boardShape = RoundedCornerShape(24.dp)

  Box(
    modifier = modifier
      .aspectRatio(1f)
      .shadow(16.dp, boardShape, spotColor = Color(0xAA000000))
      .clip(boardShape)
      .background(
        Brush.verticalGradient(
          colors = listOf(
            CandyPalette.BoardFrameOuter.copy(alpha = 0.92f),
            CandyPalette.BoardFrameInner.copy(alpha = 0.96f),
          ),
        ),
      )
      .border(
        width = 2.5.dp,
        brush = Brush.linearGradient(
          colors = listOf(Color(0x99FFFFFF), Color(0x44FF75A8), Color(0x8800D09C)),
        ),
        shape = boardShape,
      )
      .padding(6.dp)
      .testTag("candy_board_canvas"),
  ) {
    Canvas(
      modifier = Modifier
        .fillMaxSize()
        // Unified low-latency pointer handler: instant live drag follow + snappy 22% cell swipe + zero-delay tap
        .pointerInput(Unit) {
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val startPos = hitTestCell(down.position, size, latestBoard)
            if (startPos == null) {
              down.consume()
              return@awaitEachGesture
            }

            val rows = latestBoard.size
            val cols = latestBoard.firstOrNull()?.size ?: return@awaitEachGesture
            val minDim = min(size.width, size.height).toFloat()
            val padding = minDim * 0.024f
            val cellPx = min((size.width - padding * 2f) / cols, (size.height - padding * 2f) / rows)
            val swipeThreshold = cellPx * 0.22f

            var swiped = false
            val startOffset = down.position

            while (true) {
              val event = awaitPointerEvent(PointerEventPass.Main)
              val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull() ?: break
              if (!change.pressed) {
                // Pointer released without swiping -> instant tap!
                animator.updateLiveDrag(null, 0f, 0f)
                if (!swiped) {
                  latestOnTap(startPos)
                }
                break
              }

              val totalDx = change.position.x - startOffset.x
              val totalDy = change.position.y - startOffset.y
              change.consume()

              if (!swiped) {
                // Clamp live candy offset along dominant axis so finger tracking feels natural
                if (abs(totalDx) >= abs(totalDy)) {
                  animator.updateLiveDrag(startPos, offsetCol = (totalDx / cellPx).coerceIn(-0.48f, 0.48f), offsetRow = 0f)
                } else {
                  animator.updateLiveDrag(startPos, offsetCol = 0f, offsetRow = (totalDy / cellPx).coerceIn(-0.48f, 0.48f))
                }

                if (abs(totalDx) >= swipeThreshold || abs(totalDy) >= swipeThreshold) {
                  val target = if (abs(totalDx) >= abs(totalDy)) {
                    GridPos(startPos.row, startPos.col + if (totalDx > 0f) 1 else -1)
                  } else {
                    GridPos(startPos.row + if (totalDy > 0f) 1 else -1, startPos.col)
                  }
                  swiped = true
                  animator.updateLiveDrag(null, 0f, 0f)
                  if (target.row in 0 until rows && target.col in 0 until cols) {
                    latestOnSwipe(startPos, target)
                  }
                }
              }
            }
          }
        },
    ) {
      animator.drawBoard(
        scope = this,
        board = board,
        selectedPos = selectedPos,
        hintMove = hintMove,
      )
    }
  }
}

private fun hitTestCell(
  offset: Offset,
  canvasSize: IntSize,
  board: List<List<BoardCell>>,
): GridPos? {
  if (board.isEmpty() || board[0].isEmpty()) return null
  val rows = board.size
  val cols = board[0].size
  val minDim = min(canvasSize.width, canvasSize.height).toFloat()
  val padding = minDim * 0.024f
  val availW = canvasSize.width - padding * 2f
  val availH = canvasSize.height - padding * 2f
  val cellSize = min(availW / cols, availH / rows)
  val gridW = cellSize * cols
  val gridH = cellSize * rows
  val originX = (canvasSize.width - gridW) / 2f
  val originY = (canvasSize.height - gridH) / 2f

  val col = ((offset.x - originX) / cellSize).toInt()
  val row = ((offset.y - originY) / cellSize).toInt()
  if (row !in 0 until rows || col !in 0 until cols) return null
  return GridPos(row, col)
}
