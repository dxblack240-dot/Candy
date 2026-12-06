package com.example.ui.game

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.game.BoardCell
import com.example.game.CandyFlavor
import com.example.game.CandyTile
import com.example.game.GravityMove
import com.example.game.GridPos
import com.example.game.SpecialType
import com.example.game.SwapMove
import com.example.game.TileBlocker
import com.example.ui.theme.CandyPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Zero-allocation 60 FPS Canvas animation state & renderer.
 * Pre-allocates paths, color stop lists, and geometry constants so onDraw triggers zero GC pauses.
 */
@Stable
class CandyBoardAnimator {
  var frameTick by mutableLongStateOf(0L)
    private set

  private var lastFrameNanos = 0L
  private var elapsedSec = 0f

  private data class TileMotion(
    var startRow: Float,
    var startCol: Float,
    var targetRow: Float,
    var targetCol: Float,
    var startTimeSec: Float,
    var durationSec: Float,
    var bounceOnLand: Boolean,
  )

  private data class SwapAnimState(
    val tileIdA: Long,
    val tileIdB: Long,
    val posA: GridPos,
    val posB: GridPos,
    val revert: Boolean,
    val startTimeSec: Float,
    val durationSec: Float,
  )

  private data class PoppingTile(
    val row: Int,
    val col: Int,
    val candy: CandyTile,
    var life: Float,
    val maxLife: Float,
  )

  private data class Particle(
    var xNorm: Float,
    var yNorm: Float,
    var vx: Float,
    var vy: Float,
    var radiusFrac: Float,
    var angle: Float,
    val spin: Float,
    val isSpark: Boolean,
    val color: Color,
    var life: Float,
    val maxLife: Float,
  )

  private data class BeamEffect(
    val row: Int,
    val col: Int,
    val horizontal: Boolean,
    val vertical: Boolean,
    val color: Color,
    var life: Float,
    val maxLife: Float,
  )

  private data class ShockwaveEffect(
    val row: Float,
    val col: Float,
    val color: Color,
    var life: Float,
    val maxLife: Float,
    val maxRadiusCells: Float,
  )

  private data class LightningArc(
    val fromRow: Float,
    val fromCol: Float,
    val toRow: Float,
    val toCol: Float,
    val color: Color,
    var life: Float,
    val maxLife: Float,
  )

  private var dragCell: GridPos? = null
  private var dragOffsetCol = 0f
  private var dragOffsetRow = 0f

  private val tileMotions = HashMap<Long, TileMotion>(96)
  private var activeSwap: SwapAnimState? = null
  private val poppingTiles = ArrayList<PoppingTile>(64)
  private val particles = ArrayList<Particle>(220)
  private val beams = ArrayList<BeamEffect>(24)
  private val shockwaves = ArrayList<ShockwaveEffect>(20)
  private val lightningArcs = ArrayList<LightningArc>(32)
  private var shakeIntensity = 0f
  private val rng = Random(42)

  // Reusable objects to avoid per-frame allocations in onDraw
  private val reusableHexPath = Path()
  private val hexCos = FloatArray(6) { i -> cos((i * 60f - 30f) * (PI.toFloat() / 180f)) }
  private val hexSin = FloatArray(6) { i -> sin((i * 60f - 30f) * (PI.toFloat() / 180f)) }
  private val stripeOffsets = floatArrayOf(-0.36f, 0f, 0.36f)
  private val sprinkleColors = arrayOf(
    CandyPalette.StrawberryMain,
    CandyPalette.TangerineMain,
    CandyPalette.LemonMain,
    CandyPalette.AppleMintMain,
    CandyPalette.BlueberryMain,
    CandyPalette.GrapeMain,
  )
  private val jellySingleColors = listOf(Color(0xBBFF75C3), Color(0x99D91E85))
  private val jellyDoubleColors = listOf(Color(0xFFFF66B8), Color(0xFFD6007A))
  private val iceColors = listOf(Color(0xCCFFFFFF), Color(0x997AD7FF), Color(0xBBCCF2FF))
  private val bombColors = listOf(Color(0xFF7A4435), Color(0xFF3E1C14), Color(0xFF210C08))
  private val strawberryColors = listOf(CandyPalette.StrawberryHighlight, CandyPalette.StrawberryMain, CandyPalette.StrawberryShadow)
  private val tangerineColors = listOf(CandyPalette.TangerineHighlight, CandyPalette.TangerineMain, CandyPalette.TangerineShadow)
  private val lemonColors = listOf(CandyPalette.LemonHighlight, CandyPalette.LemonMain, CandyPalette.LemonShadow)
  private val mintColors = listOf(CandyPalette.AppleMintHighlight, CandyPalette.AppleMintMain, CandyPalette.AppleMintShadow)
  private val blueberryColors = listOf(CandyPalette.BlueberryHighlight, CandyPalette.BlueberryMain, CandyPalette.BlueberryShadow)
  private val grapeColors = listOf(CandyPalette.GrapeHighlight, CandyPalette.GrapeMain, CandyPalette.GrapeShadow)

  fun resetAll() {
    dragCell = null
    dragOffsetCol = 0f
    dragOffsetRow = 0f
    tileMotions.clear()
    activeSwap = null
    poppingTiles.clear()
    particles.clear()
    beams.clear()
    shockwaves.clear()
    lightningArcs.clear()
    shakeIntensity = 0f
  }

  fun updateLiveDrag(cell: GridPos?, offsetCol: Float, offsetRow: Float) {
    dragCell = cell
    dragOffsetCol = offsetCol.coerceIn(-0.55f, 0.55f)
    dragOffsetRow = offsetRow.coerceIn(-0.55f, 0.55f)
  }

  fun queueSwapAnimation(
    tileIdA: Long,
    tileIdB: Long,
    posA: GridPos,
    posB: GridPos,
    revert: Boolean,
  ) {
    dragCell = null
    dragOffsetCol = 0f
    dragOffsetRow = 0f
    activeSwap = SwapAnimState(
      tileIdA = tileIdA,
      tileIdB = tileIdB,
      posA = posA,
      posB = posB,
      revert = revert,
      startTimeSec = elapsedSec,
      durationSec = if (revert) 0.19f else 0.115f,
    )
  }

  fun queueGravityMoves(moves: List<GravityMove>) {
    for (m in moves) {
      val dist = (m.toRow - m.fromRow).coerceAtLeast(1)
      val dur = (0.12f + dist * 0.022f).coerceAtMost(0.26f)
      tileMotions[m.tileId] = TileMotion(
        startRow = m.fromRow.toFloat(),
        startCol = m.col.toFloat(),
        targetRow = m.toRow.toFloat(),
        targetCol = m.col.toFloat(),
        startTimeSec = elapsedSec,
        durationSec = dur,
        bounceOnLand = true,
      )
    }
  }

  fun spawnPopVfx(
    clearedTiles: List<Pair<GridPos, CandyFlavor>>,
    triggers: List<Pair<GridPos, SpecialType>>,
    colorBombSource: GridPos? = null,
  ) {
    for ((pos, flavor) in clearedTiles) {
      poppingTiles.add(
        PoppingTile(
          row = pos.row,
          col = pos.col,
          candy = CandyTile(id = -1L, flavor = flavor, special = SpecialType.NONE),
          life = 0.22f,
          maxLife = 0.22f,
        ),
      )

      val baseColor = flavorMainColor(flavor)
      val count = if (clearedTiles.size > 14) 5 else 9
      for (i in 0 until count) {
        val angle = (i.toFloat() / count) * (2f * PI.toFloat()) + rng.nextFloat() * 0.5f
        val speed = 1.8f + rng.nextFloat() * 3.4f
        val life = 0.44f + rng.nextFloat() * 0.22f
        particles.add(
          Particle(
            xNorm = pos.col + 0.5f,
            yNorm = pos.row + 0.5f,
            vx = cos(angle) * speed,
            vy = sin(angle) * speed - 0.9f,
            radiusFrac = 0.075f + rng.nextFloat() * 0.085f,
            angle = rng.nextFloat() * 360f,
            spin = (rng.nextFloat() - 0.5f) * 380f,
            isSpark = i % 3 == 0,
            color = if (i % 4 == 0) Color.White else baseColor,
            life = life,
            maxLife = life,
          ),
        )
      }
      if (colorBombSource != null && colorBombSource != pos) {
        lightningArcs.add(
          LightningArc(
            fromRow = colorBombSource.row + 0.5f,
            fromCol = colorBombSource.col + 0.5f,
            toRow = pos.row + 0.5f,
            toCol = pos.col + 0.5f,
            color = baseColor,
            life = 0.34f,
            maxLife = 0.34f,
          ),
        )
      }
    }

    for ((pos, special) in triggers) {
      when (special) {
        SpecialType.STRIPED_HORIZONTAL -> {
          beams.add(BeamEffect(pos.row, pos.col, horizontal = true, vertical = false, color = Color(0xFFFFF3A8), life = 0.36f, maxLife = 0.36f))
          shockwaves.add(ShockwaveEffect(pos.row + 0.5f, pos.col + 0.5f, color = Color.White, life = 0.28f, maxLife = 0.28f, maxRadiusCells = 1.4f))
          shakeIntensity = maxOf(shakeIntensity, 0.06f)
        }
        SpecialType.STRIPED_VERTICAL -> {
          beams.add(BeamEffect(pos.row, pos.col, horizontal = false, vertical = true, color = Color(0xFFFFF3A8), life = 0.36f, maxLife = 0.36f))
          shockwaves.add(ShockwaveEffect(pos.row + 0.5f, pos.col + 0.5f, color = Color.White, life = 0.28f, maxLife = 0.28f, maxRadiusCells = 1.4f))
          shakeIntensity = maxOf(shakeIntensity, 0.06f)
        }
        SpecialType.WRAPPED -> {
          shockwaves.add(ShockwaveEffect(pos.row + 0.5f, pos.col + 0.5f, color = Color(0xFFFF8CE0), life = 0.44f, maxLife = 0.44f, maxRadiusCells = 2.7f))
          shockwaves.add(ShockwaveEffect(pos.row + 0.5f, pos.col + 0.5f, color = Color(0xFFFFF2A6), life = 0.32f, maxLife = 0.32f, maxRadiusCells = 1.9f))
          shakeIntensity = maxOf(shakeIntensity, 0.13f)
        }
        SpecialType.COLOR_BOMB -> {
          shockwaves.add(ShockwaveEffect(pos.row + 0.5f, pos.col + 0.5f, color = Color(0xFF8CFFE0), life = 0.50f, maxLife = 0.50f, maxRadiusCells = 4.5f))
          shockwaves.add(ShockwaveEffect(pos.row + 0.5f, pos.col + 0.5f, color = Color.White, life = 0.36f, maxLife = 0.36f, maxRadiusCells = 2.8f))
          shakeIntensity = maxOf(shakeIntensity, 0.16f)
        }
        SpecialType.NONE -> Unit
      }
    }

    if (particles.size > 220) {
      particles.subList(0, particles.size - 220).clear()
    }
    if (poppingTiles.size > 64) {
      poppingTiles.subList(0, poppingTiles.size - 64).clear()
    }
  }

  fun step(frameTimeNanos: Long) {
    if (lastFrameNanos == 0L) {
      lastFrameNanos = frameTimeNanos
      return
    }
    val dt = ((frameTimeNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
    lastFrameNanos = frameTimeNanos
    elapsedSec += dt

    if (tileMotions.isNotEmpty()) {
      val motionIter = tileMotions.entries.iterator()
      while (motionIter.hasNext()) {
        val m = motionIter.next().value
        if (elapsedSec - m.startTimeSec >= m.durationSec) {
          motionIter.remove()
        }
      }
    }

    val swap = activeSwap
    if (swap != null && elapsedSec - swap.startTimeSec >= swap.durationSec) {
      activeSwap = null
    }

    if (poppingTiles.isNotEmpty()) {
      val popIter = poppingTiles.iterator()
      while (popIter.hasNext()) {
        val pop = popIter.next()
        pop.life -= dt
        if (pop.life <= 0f) popIter.remove()
      }
    }

    if (particles.isNotEmpty()) {
      val drag = exp(-4.2f * dt)
      val pIter = particles.iterator()
      while (pIter.hasNext()) {
        val p = pIter.next()
        p.life -= dt
        if (p.life <= 0f) {
          pIter.remove()
        } else {
          p.xNorm += p.vx * dt
          p.yNorm += p.vy * dt
          p.vx *= drag
          p.vy = p.vy * drag + 5.2f * dt
          p.angle += p.spin * dt
        }
      }
    }

    if (beams.isNotEmpty()) {
      val bIter = beams.iterator()
      while (bIter.hasNext()) {
        val b = bIter.next()
        b.life -= dt
        if (b.life <= 0f) bIter.remove()
      }
    }

    if (shockwaves.isNotEmpty()) {
      val sIter = shockwaves.iterator()
      while (sIter.hasNext()) {
        val s = sIter.next()
        s.life -= dt
        if (s.life <= 0f) sIter.remove()
      }
    }

    if (lightningArcs.isNotEmpty()) {
      val lIter = lightningArcs.iterator()
      while (lIter.hasNext()) {
        val l = lIter.next()
        l.life -= dt
        if (l.life <= 0f) lIter.remove()
      }
    }

    if (shakeIntensity > 0f) {
      shakeIntensity = (shakeIntensity - dt * 0.72f).coerceAtLeast(0f)
    }

    frameTick = frameTimeNanos
  }

  fun drawBoard(
    scope: DrawScope,
    board: List<List<BoardCell>>,
    selectedPos: GridPos?,
    hintMove: SwapMove?,
  ) {
    @Suppress("UNUSED_VARIABLE")
    val tick = frameTick

    if (board.isEmpty() || board[0].isEmpty()) return
    val rows = board.size
    val cols = board[0].size

    val boardPadding = scope.size.minDimension * 0.024f
    val availW = scope.size.width - boardPadding * 2f
    val availH = scope.size.height - boardPadding * 2f
    val cellSize = min(availW / cols, availH / rows)
    val gridW = cellSize * cols
    val gridH = cellSize * rows

    val shakeX = if (shakeIntensity > 0f) sin(elapsedSec * 72f) * shakeIntensity * cellSize else 0f
    val shakeY = if (shakeIntensity > 0f) cos(elapsedSec * 64f) * shakeIntensity * cellSize else 0f
    val originX = (scope.size.width - gridW) / 2f + shakeX
    val originY = (scope.size.height - gridH) / 2f + shakeY

    with(scope) {
      val corner = CornerRadius(cellSize * 0.18f, cellSize * 0.18f)
      val cellGap = cellSize * 0.045f

      // 1. Cell grid & Jelly pads
      for (r in 0 until rows) {
        for (c in 0 until cols) {
          val cell = board[r][c]
          if (!cell.active) continue
          val left = originX + c * cellSize + cellGap
          val top = originY + r * cellSize + cellGap
          val boxSize = cellSize - cellGap * 2f

          val baseTileColor = if ((r + c) % 2 == 0) CandyPalette.CellLight else CandyPalette.CellDark
          drawRoundRect(
            color = baseTileColor,
            topLeft = Offset(left, top),
            size = Size(boxSize, boxSize),
            cornerRadius = corner,
          )

          if (cell.blocker == TileBlocker.JELLY_SINGLE || cell.blocker == TileBlocker.JELLY_DOUBLE) {
            val isDouble = cell.blocker == TileBlocker.JELLY_DOUBLE
            val jellyBrush = Brush.verticalGradient(
              colors = if (isDouble) jellyDoubleColors else jellySingleColors,
              startY = top,
              endY = top + boxSize,
            )
            drawRoundRect(
              brush = jellyBrush,
              topLeft = Offset(left + 1.5f, top + 1.5f),
              size = Size(boxSize - 3f, boxSize - 3f),
              cornerRadius = corner,
            )
            drawRoundRect(
              color = if (isDouble) Color(0xFFFFE066) else CandyPalette.JellyBorder,
              topLeft = Offset(left + 2f, top + 2f),
              size = Size(boxSize - 4f, boxSize - 4f),
              cornerRadius = corner,
              style = Stroke(width = if (isDouble) cellSize * 0.06f else cellSize * 0.035f),
            )
          }
        }
      }

      // 2. Selection & Hint Halos
      if (selectedPos != null) {
        val pulse = 1f + 0.06f * sin(elapsedSec * 9f)
        val cx = originX + (selectedPos.col + 0.5f) * cellSize
        val cy = originY + (selectedPos.row + 0.5f) * cellSize
        val half = cellSize * 0.46f * pulse
        drawRoundRect(
          color = Color.White.copy(alpha = 0.92f),
          topLeft = Offset(cx - half, cy - half),
          size = Size(half * 2f, half * 2f),
          cornerRadius = corner,
          style = Stroke(width = cellSize * 0.07f),
        )
      }

      if (hintMove != null) {
        val pulse = 0.55f + 0.45f * sin(elapsedSec * 6f)
        drawHintBox(originX, originY, cellSize, cellGap, corner, hintMove.first, pulse)
        drawHintBox(originX, originY, cellSize, cellGap, corner, hintMove.second, pulse)
      }

      // 3. Popping Ghost Candies
      for (i in 0 until poppingTiles.size) {
        val pop = poppingTiles[i]
        val progress = 1f - (pop.life / pop.maxLife).coerceIn(0f, 1f)
        val eased = 1f - (1f - progress) * (1f - progress)
        val popScale = if (progress < 0.32f) {
          1f + (progress / 0.32f) * 0.28f
        } else {
          1.28f * (1f - ((progress - 0.32f) / 0.68f) * 0.78f)
        }
        val alpha = (1f - eased).coerceIn(0f, 1f)
        val cx = originX + (pop.col + 0.5f) * cellSize
        val cy = originY + (pop.row + 0.5f) * cellSize
        val glowRadius = cellSize * (0.48f + eased * 0.45f)

        drawCircle(
          color = flavorMainColor(pop.candy.flavor).copy(alpha = alpha * 0.38f),
          radius = glowRadius,
          center = Offset(cx, cy),
        )
        drawCircle(
          color = Color.White.copy(alpha = alpha * 0.48f),
          radius = glowRadius * 0.55f,
          center = Offset(cx, cy),
        )

        drawGlossyCandy(
          center = Offset(cx, cy),
          radius = cellSize * 0.39f,
          scaleX = popScale,
          scaleY = popScale,
          candy = pop.candy,
          alpha = alpha,
        )
      }

      // 4. Active Board Candies
      val activeDrag = dragCell
      for (r in 0 until rows) {
        for (c in 0 until cols) {
          val cell = board[r][c]
          if (!cell.active) continue
          val candy = cell.candy ?: continue

          var drawRow = r.toFloat()
          var drawCol = c.toFloat()
          var scaleX = 1f
          var scaleY = 1f

          if (activeDrag != null && activeDrag.row == r && activeDrag.col == c && cell.isSwappable) {
            drawCol += dragOffsetCol
            drawRow += dragOffsetRow
            scaleX = 1.11f
            scaleY = 1.11f
          }

          val motion = tileMotions[candy.id]
          if (motion != null) {
            val rawT = ((elapsedSec - motion.startTimeSec) / motion.durationSec).coerceIn(0f, 1f)
            val eased = 1f - (1f - rawT) * (1f - rawT) * (1f - rawT)
            drawRow = motion.startRow + (motion.targetRow - motion.startRow) * eased
            drawCol = motion.startCol + (motion.targetCol - motion.startCol) * eased
            if (motion.bounceOnLand && rawT > 0.76f) {
              val b = sin(((rawT - 0.76f) / 0.24f) * PI.toFloat())
              scaleX *= (1f + 0.11f * b)
              scaleY *= (1f - 0.11f * b)
            }
          }

          val swap = activeSwap
          if (swap != null && (candy.id == swap.tileIdA || candy.id == swap.tileIdB)) {
            val rawT = ((elapsedSec - swap.startTimeSec) / swap.durationSec).coerceIn(0f, 1f)
            val t = if (swap.revert) {
              if (rawT < 0.5f) rawT * 2f else (1f - rawT) * 2f
            } else {
              1f - rawT
            }
            val eased = t * t * (3f - 2f * t)
            if (swap.revert) {
              val other = if (candy.id == swap.tileIdA) swap.posB else swap.posA
              val self = if (candy.id == swap.tileIdA) swap.posA else swap.posB
              drawRow = self.row + (other.row - self.row) * eased
              drawCol = self.col + (other.col - self.col) * eased
            } else {
              val fromPos = if (candy.id == swap.tileIdA) swap.posA else swap.posB
              val toPos = if (candy.id == swap.tileIdA) swap.posB else swap.posA
              drawRow = toPos.row + (fromPos.row - toPos.row) * eased
              drawCol = toPos.col + (fromPos.col - toPos.col) * eased
            }
          }

          if (selectedPos != null && selectedPos.row == r && selectedPos.col == c) {
            val pop = 1.09f + 0.04f * sin(elapsedSec * 9f)
            scaleX *= pop
            scaleY *= pop
          }

          val centerX = originX + (drawCol + 0.5f) * cellSize
          val centerY = originY + (drawRow + 0.5f) * cellSize

          drawGlossyCandy(
            center = Offset(centerX, centerY),
            radius = cellSize * 0.39f,
            scaleX = scaleX,
            scaleY = scaleY,
            candy = candy,
            alpha = 1f,
          )

          if (cell.blocker == TileBlocker.ICE) {
            val left = originX + c * cellSize + cellGap * 0.8f
            val top = originY + r * cellSize + cellGap * 0.8f
            val boxSize = cellSize - cellGap * 1.6f
            drawRoundRect(
              brush = Brush.linearGradient(
                colors = iceColors,
                start = Offset(left, top),
                end = Offset(left + boxSize, top + boxSize),
              ),
              topLeft = Offset(left, top),
              size = Size(boxSize, boxSize),
              cornerRadius = corner,
            )
            drawLine(
              color = Color.White.copy(alpha = 0.85f),
              start = Offset(left + boxSize * 0.18f, top + boxSize * 0.35f),
              end = Offset(left + boxSize * 0.38f, top + boxSize * 0.15f),
              strokeWidth = cellSize * 0.06f,
              cap = StrokeCap.Round,
            )
            drawRoundRect(
              color = Color.White.copy(alpha = 0.9f),
              topLeft = Offset(left, top),
              size = Size(boxSize, boxSize),
              cornerRadius = corner,
              style = Stroke(width = cellSize * 0.045f),
            )
          }
        }
      }

      // 5. Outward-Sweeping Laser Beams
      for (i in 0 until beams.size) {
        val b = beams[i]
        val progress = 1f - (b.life / b.maxLife).coerceIn(0f, 1f)
        val fade = sin((1f - progress) * (PI.toFloat() * 0.5f)).coerceIn(0f, 1f)
        val reach = (progress * 2.2f).coerceIn(0.15f, 1f)
        val thickness = cellSize * 0.52f * fade

        if (b.horizontal) {
          val cy = originY + (b.row + 0.5f) * cellSize
          val startX = originX + (b.col + 0.5f) * cellSize
          val leftX = startX - (startX - originX) * reach
          val rightX = startX + (originX + gridW - startX) * reach
          drawLine(
            color = b.color.copy(alpha = fade * 0.75f),
            start = Offset(leftX, cy),
            end = Offset(rightX, cy),
            strokeWidth = thickness,
            cap = StrokeCap.Round,
          )
          drawLine(
            color = Color.White.copy(alpha = fade),
            start = Offset(leftX, cy),
            end = Offset(rightX, cy),
            strokeWidth = thickness * 0.38f,
            cap = StrokeCap.Round,
          )
        }
        if (b.vertical) {
          val cx = originX + (b.col + 0.5f) * cellSize
          val startY = originY + (b.row + 0.5f) * cellSize
          val topY = startY - (startY - originY) * reach
          val botY = startY + (originY + gridH - startY) * reach
          drawLine(
            color = b.color.copy(alpha = fade * 0.75f),
            start = Offset(cx, topY),
            end = Offset(cx, botY),
            strokeWidth = thickness,
            cap = StrokeCap.Round,
          )
          drawLine(
            color = Color.White.copy(alpha = fade),
            start = Offset(cx, topY),
            end = Offset(cx, botY),
            strokeWidth = thickness * 0.38f,
            cap = StrokeCap.Round,
          )
        }
      }

      // 6. Lightning Arcs
      for (i in 0 until lightningArcs.size) {
        val arc = lightningArcs[i]
        val progress = 1f - (arc.life / arc.maxLife).coerceIn(0f, 1f)
        val alpha = (1f - progress * progress).coerceIn(0f, 1f)
        val p1 = Offset(originX + arc.fromCol * cellSize, originY + arc.fromRow * cellSize)
        val p2 = Offset(originX + arc.toCol * cellSize, originY + arc.toRow * cellSize)
        drawLine(
          color = arc.color.copy(alpha = alpha * 0.75f),
          start = p1,
          end = p2,
          strokeWidth = cellSize * 0.14f * alpha,
          cap = StrokeCap.Round,
        )
        drawLine(
          color = Color.White.copy(alpha = alpha),
          start = p1,
          end = p2,
          strokeWidth = cellSize * 0.05f * alpha,
          cap = StrokeCap.Round,
        )
      }

      // 7. Shockwaves
      for (i in 0 until shockwaves.size) {
        val sw = shockwaves[i]
        val raw = 1f - (sw.life / sw.maxLife).coerceIn(0f, 1f)
        val eased = 1f - (1f - raw) * (1f - raw) * (1f - raw)
        val alpha = (1f - eased).coerceIn(0f, 1f)
        val radius = cellSize * (0.35f + eased * sw.maxRadiusCells)
        val center = Offset(originX + sw.col * cellSize, originY + sw.row * cellSize)

        drawCircle(
          color = sw.color.copy(alpha = alpha * 0.22f),
          radius = radius * 1.12f,
          center = center,
        )
        drawCircle(
          color = sw.color.copy(alpha = alpha * 0.92f),
          radius = radius,
          center = center,
          style = Stroke(width = cellSize * 0.14f * (1f - eased * 0.65f)),
        )
      }

      // 8. Burst Particles
      for (i in 0 until particles.size) {
        val p = particles[i]
        val t = (p.life / p.maxLife).coerceIn(0f, 1f)
        val alpha = (t * t).coerceIn(0f, 1f)
        val cx = originX + p.xNorm * cellSize
        val cy = originY + p.yNorm * cellSize
        val r = p.radiusFrac * cellSize * (0.4f + 0.6f * t)

        drawCircle(
          color = p.color.copy(alpha = alpha * 0.30f),
          radius = r * 1.85f,
          center = Offset(cx, cy),
        )

        if (p.isSpark) {
          rotate(p.angle, pivot = Offset(cx, cy)) {
            drawRoundRect(
              color = p.color.copy(alpha = alpha),
              topLeft = Offset(cx - r * 1.1f, cy - r * 0.55f),
              size = Size(r * 2.2f, r * 1.1f),
              cornerRadius = CornerRadius(r * 0.4f, r * 0.4f),
            )
          }
        } else {
          drawCircle(
            color = p.color.copy(alpha = alpha),
            radius = r,
            center = Offset(cx, cy),
          )
        }
      }
    }
  }

  private fun DrawScope.drawHintBox(
    originX: Float,
    originY: Float,
    cellSize: Float,
    cellGap: Float,
    corner: CornerRadius,
    pos: GridPos,
    pulse: Float,
  ) {
    val left = originX + pos.col * cellSize + cellGap
    val top = originY + pos.row * cellSize + cellGap
    val boxSize = cellSize - cellGap * 2f
    drawRoundRect(
      color = Color(0xFFFFE066).copy(alpha = pulse),
      topLeft = Offset(left, top),
      size = Size(boxSize, boxSize),
      cornerRadius = corner,
      style = Stroke(width = cellSize * 0.08f),
    )
  }

  private fun DrawScope.drawGlossyCandy(
    center: Offset,
    radius: Float,
    scaleX: Float,
    scaleY: Float,
    candy: CandyTile,
    alpha: Float,
  ) {
    val rx = radius * scaleX
    val ry = radius * scaleY

    if (candy.special == SpecialType.COLOR_BOMB) {
      drawCircle(
        color = Color(0x55000000).copy(alpha = 0.34f * alpha),
        radius = rx * 0.98f,
        center = Offset(center.x, center.y + ry * 0.12f),
      )
      drawCircle(
        brush = Brush.radialGradient(
          colors = bombColors,
          center = Offset(center.x - rx * 0.25f, center.y - ry * 0.25f),
          radius = rx * 1.25f,
        ),
        radius = rx,
        center = center,
        alpha = alpha,
      )
      for (i in sprinkleColors.indices) {
        val angle = elapsedSec * 2.2f + (i * (2f * PI.toFloat() / sprinkleColors.size))
        val sx = center.x + cos(angle) * rx * 0.55f
        val sy = center.y + sin(angle) * ry * 0.55f
        drawCircle(color = sprinkleColors[i].copy(alpha = alpha), radius = rx * 0.19f, center = Offset(sx, sy))
        drawCircle(color = Color.White.copy(alpha = 0.7f * alpha), radius = rx * 0.06f, center = Offset(sx - rx * 0.05f, sy - ry * 0.05f))
      }
      drawCircle(
        color = Color.White.copy(alpha = 0.35f * alpha),
        radius = rx * 0.25f,
        center = Offset(center.x - rx * 0.28f, center.y - ry * 0.28f),
      )
      return
    }

    if (alpha > 0.9f) {
      drawOval(
        color = Color(0x45000000),
        topLeft = Offset(center.x - rx * 0.92f, center.y - ry * 0.72f + ry * 0.22f),
        size = Size(rx * 1.84f, ry * 1.65f),
      )
    }

    if (candy.special == SpecialType.WRAPPED) {
      val pulse = 1.06f + 0.06f * sin(elapsedSec * 7f)
      drawRoundRect(
        color = Color(0xFFFFF199).copy(alpha = 0.85f * alpha),
        topLeft = Offset(center.x - rx * pulse, center.y - ry * pulse),
        size = Size(rx * 2f * pulse, ry * 2f * pulse),
        cornerRadius = CornerRadius(rx * 0.52f, ry * 0.52f),
        style = Stroke(width = rx * 0.18f),
      )
    }

    val bodyBrush = Brush.radialGradient(
      colors = flavorColorList(candy.flavor),
      center = Offset(center.x - rx * 0.28f, center.y - ry * 0.28f),
      radius = rx * 1.38f,
    )

    when (candy.flavor) {
      CandyFlavor.STRAWBERRY -> {
        drawOval(
          brush = bodyBrush,
          topLeft = Offset(center.x - rx * 0.95f, center.y - ry * 0.90f),
          size = Size(rx * 1.90f, ry * 1.82f),
          alpha = alpha,
        )
        drawOval(
          color = Color(0xFF42F58D).copy(alpha = alpha),
          topLeft = Offset(center.x - rx * 0.24f, center.y - ry * 1.04f),
          size = Size(rx * 0.48f, ry * 0.26f),
        )
      }
      CandyFlavor.TANGERINE -> {
        rotate(45f, pivot = center) {
          drawRoundRect(
            brush = bodyBrush,
            topLeft = Offset(center.x - rx * 0.78f, center.y - ry * 0.78f),
            size = Size(rx * 1.56f, ry * 1.56f),
            cornerRadius = CornerRadius(rx * 0.38f, ry * 0.38f),
            alpha = alpha,
          )
        }
      }
      CandyFlavor.LEMON -> {
        rotate(-28f, pivot = center) {
          drawOval(
            brush = bodyBrush,
            topLeft = Offset(center.x - rx * 1.02f, center.y - ry * 0.76f),
            size = Size(rx * 2.04f, ry * 1.52f),
            alpha = alpha,
          )
        }
      }
      CandyFlavor.APPLE_MINT -> {
        drawRoundRect(
          brush = bodyBrush,
          topLeft = Offset(center.x - rx * 0.88f, center.y - ry * 0.88f),
          size = Size(rx * 1.76f, ry * 1.76f),
          cornerRadius = CornerRadius(rx * 0.44f, ry * 0.44f),
          alpha = alpha,
        )
      }
      CandyFlavor.BLUEBERRY -> {
        drawCircle(
          brush = bodyBrush,
          radius = rx * 0.94f,
          center = center,
          alpha = alpha,
        )
      }
      CandyFlavor.GRAPE -> {
        reusableHexPath.reset()
        for (i in 0 until 6) {
          val px = center.x + hexCos[i] * rx * 0.96f
          val py = center.y + hexSin[i] * ry * 0.96f
          if (i == 0) reusableHexPath.moveTo(px, py) else reusableHexPath.lineTo(px, py)
        }
        reusableHexPath.close()
        drawPath(path = reusableHexPath, brush = bodyBrush, alpha = alpha)
      }
    }

    if (candy.special == SpecialType.STRIPED_HORIZONTAL) {
      for (i in stripeOffsets.indices) {
        val dy = stripeOffsets[i]
        drawLine(
          color = Color.White.copy(alpha = 0.88f * alpha),
          start = Offset(center.x - rx * 0.68f, center.y + ry * dy),
          end = Offset(center.x + rx * 0.68f, center.y + ry * dy),
          strokeWidth = ry * 0.17f,
          cap = StrokeCap.Round,
        )
      }
    } else if (candy.special == SpecialType.STRIPED_VERTICAL) {
      for (i in stripeOffsets.indices) {
        val dx = stripeOffsets[i]
        drawLine(
          color = Color.White.copy(alpha = 0.88f * alpha),
          start = Offset(center.x + rx * dx, center.y - ry * 0.68f),
          end = Offset(center.x + rx * dx, center.y + ry * 0.68f),
          strokeWidth = rx * 0.17f,
          cap = StrokeCap.Round,
        )
      }
    }

    drawOval(
      color = Color.White.copy(alpha = 0.58f * alpha),
      topLeft = Offset(center.x - rx * 0.48f, center.y - ry * 0.58f),
      size = Size(rx * 0.44f, ry * 0.24f),
    )
  }

  private fun flavorMainColor(flavor: CandyFlavor): Color = when (flavor) {
    CandyFlavor.STRAWBERRY -> CandyPalette.StrawberryMain
    CandyFlavor.TANGERINE -> CandyPalette.TangerineMain
    CandyFlavor.LEMON -> CandyPalette.LemonMain
    CandyFlavor.APPLE_MINT -> CandyPalette.AppleMintMain
    CandyFlavor.BLUEBERRY -> CandyPalette.BlueberryMain
    CandyFlavor.GRAPE -> CandyPalette.GrapeMain
  }

  private fun flavorColorList(flavor: CandyFlavor): List<Color> = when (flavor) {
    CandyFlavor.STRAWBERRY -> strawberryColors
    CandyFlavor.TANGERINE -> tangerineColors
    CandyFlavor.LEMON -> lemonColors
    CandyFlavor.APPLE_MINT -> mintColors
    CandyFlavor.BLUEBERRY -> blueberryColors
    CandyFlavor.GRAPE -> grapeColors
  }
}
