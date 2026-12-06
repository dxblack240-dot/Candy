package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BerryPink
import com.example.ui.theme.BerryPinkDark
import com.example.ui.theme.CandyPalette
import com.example.ui.theme.MintBurst
import com.example.ui.theme.MintBurstDark
import com.example.ui.theme.PlumNight
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunGoldDark
import kotlin.math.cos
import kotlin.math.sin

/**
 * Zero-allocation cached Liquid Glass surface effect:
 * translucent frosted tint + curved upper liquid sheen + multi-stop specular refraction rim.
 */
fun Modifier.liquidGlass(
  cornerRadius: Dp = 24.dp,
  tintColor: Color = Color(0xFF3E1C6D),
  tintAlpha: Float = 0.44f,
  highlightColor: Color = Color.White,
  accentRimColor: Color = Color(0xFFFF8EC4),
  borderWidth: Dp = 1.3.dp,
  isCircular: Boolean = false,
): Modifier = drawWithCache {
  val radiusPx = if (isCircular) size.minDimension / 2f else cornerRadius.toPx()
  val corner = CornerRadius(radiusPx, radiusPx)
  val strokePx = borderWidth.toPx()

  val bodyBrush = Brush.verticalGradient(
    colors = listOf(
      tintColor.copy(alpha = (tintAlpha + 0.14f).coerceAtMost(0.92f)),
      tintColor.copy(alpha = tintAlpha),
      PlumNight.copy(alpha = (tintAlpha + 0.16f).coerceAtMost(0.92f)),
    ),
  )

  val topSheenBrush = Brush.verticalGradient(
    colors = listOf(
      highlightColor.copy(alpha = 0.24f),
      highlightColor.copy(alpha = 0.06f),
      Color.Transparent,
    ),
    startY = 0f,
    endY = size.height * 0.56f,
  )

  val specularRimBrush = Brush.linearGradient(
    colors = listOf(
      highlightColor.copy(alpha = 0.72f),
      highlightColor.copy(alpha = 0.18f),
      accentRimColor.copy(alpha = 0.48f),
      highlightColor.copy(alpha = 0.34f),
    ),
    start = Offset.Zero,
    end = Offset(size.width, size.height),
  )

  val innerGlowBrush = Brush.radialGradient(
    colors = listOf(
      highlightColor.copy(alpha = 0.12f),
      Color.Transparent,
    ),
    center = Offset(size.width * 0.22f, size.height * 0.14f),
    radius = size.maxDimension * 0.75f,
  )

  onDrawBehind {
    drawRoundRect(
      brush = bodyBrush,
      cornerRadius = corner,
    )
    drawRoundRect(
      brush = innerGlowBrush,
      cornerRadius = corner,
    )
    drawRoundRect(
      brush = topSheenBrush,
      size = Size(size.width, size.height * 0.55f),
      cornerRadius = corner,
    )
    drawRoundRect(
      brush = specularRimBrush,
      cornerRadius = corner,
      style = Stroke(width = strokePx),
    )
  }
}

@Composable
fun LiquidGlassCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 24.dp,
  tintColor: Color = Color(0xFF3E1C6D),
  tintAlpha: Float = 0.46f,
  accentRimColor: Color = Color(0xFFFF8EC4),
  borderWidth: Dp = 1.3.dp,
  elevation: Dp = 10.dp,
  onClick: (() -> Unit)? = null,
  enabled: Boolean = true,
  content: @Composable BoxScope.() -> Unit,
) {
  val shape: Shape = RoundedCornerShape(cornerRadius)
  val interactionSource = remember { MutableInteractionSource() }
  Box(
    modifier = modifier
      .then(
        if (elevation > 0.dp) {
          Modifier.shadow(elevation, shape, spotColor = Color(0x70000000), ambientColor = Color(0x55000000))
        } else {
          Modifier
        },
      )
      .clip(shape)
      .liquidGlass(
        cornerRadius = cornerRadius,
        tintColor = tintColor,
        tintAlpha = tintAlpha,
        accentRimColor = accentRimColor,
        borderWidth = borderWidth,
      )
      .then(
        if (onClick != null) {
          Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(color = Color.White),
            enabled = enabled,
            role = Role.Button,
            onClick = onClick,
          )
        } else {
          Modifier
        },
      ),
    content = content,
  )
}

@Composable
fun LiquidGlassIconButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  tintColor: Color = Color(0xFF441F78),
  accentRimColor: Color = Color.White.copy(alpha = 0.65f),
  size: Dp = 48.dp,
  content: @Composable () -> Unit,
) {
  IconButton(
    onClick = onClick,
    modifier = modifier
      .size(size)
      .shadow(8.dp, CircleShape, spotColor = Color(0x66000000))
      .clip(CircleShape)
      .liquidGlass(
        cornerRadius = size / 2,
        tintColor = tintColor,
        tintAlpha = 0.50f,
        accentRimColor = accentRimColor,
        borderWidth = 1.3.dp,
        isCircular = true,
      ),
    content = content,
  )
}

private data class SpringBoardPalette(
  val topColor: Color,
  val bottomColor: Color,
  val glowColor: Color,
)

private val springBoardPalettes = listOf(
  SpringBoardPalette(Color(0xFFFF5292), BerryPinkDark, BerryPink),
  SpringBoardPalette(Color(0xFF1EE8B2), MintBurstDark, MintBurst),
  SpringBoardPalette(Color(0xFF47B5FF), CandyPalette.BlueberryShadow, CandyPalette.BlueberryMain),
  SpringBoardPalette(Color(0xFFFF9B38), CandyPalette.TangerineShadow, CandyPalette.TangerineMain),
  SpringBoardPalette(Color(0xFFBD6BFF), CandyPalette.GrapeShadow, CandyPalette.GrapeMain),
  SpringBoardPalette(Color(0xFFFFD53D), SunGoldDark, SunGold),
)

/**
 * SpringBoard-style squircle stage icon backdrop with layered candy motif watermark,
 * glossy upper reflection curve, and crisp refractive edge — ensures stage numbers never look plain.
 */
@Composable
fun SpringBoardStageIcon(
  stageNumber: Int,
  unlocked: Boolean,
  isCurrent: Boolean,
  modifier: Modifier = Modifier,
  size: Dp = 50.dp,
  showNumber: Boolean = true,
  lockedOverlay: (@Composable BoxScope.() -> Unit)? = null,
) {
  val palette = remember(stageNumber, unlocked, isCurrent) {
    when {
      !unlocked -> SpringBoardPalette(Color(0xFF442C68), Color(0xFF23133D), Color(0xFF5D3D8D))
      isCurrent -> SpringBoardPalette(Color(0xFFFF5A9A), Color(0xFFD60058), SunGold)
      else -> springBoardPalettes[((stageNumber - 1).coerceAtLeast(0)) % springBoardPalettes.size]
    }
  }
  val shape = RoundedCornerShape(percent = 28)

  Box(
    modifier = modifier
      .size(size)
      .shadow(
        elevation = if (isCurrent) 10.dp else 6.dp,
        shape = shape,
        spotColor = if (isCurrent) BerryPink else palette.glowColor.copy(alpha = 0.65f),
      )
      .clip(shape),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = this.size.width
      val h = this.size.height
      val corner = CornerRadius(w * 0.28f, h * 0.28f)

      // 1. Vibrant SpringBoard gradient base
      drawRoundRect(
        brush = Brush.linearGradient(
          colors = listOf(palette.topColor, palette.bottomColor),
          start = Offset(0f, 0f),
          end = Offset(w * 0.4f, h),
        ),
        cornerRadius = corner,
      )

      // 2. Subtle candy / sparkle watermark artwork behind the stage number
      val watermarkAlpha = if (unlocked) 0.22f else 0.12f
      when (stageNumber % 3) {
        0 -> {
          // Layered diagonal candy stripes + soft dot pattern
          for (i in -1..2) {
            val offset = i * w * 0.34f
            drawLine(
              color = Color.White.copy(alpha = watermarkAlpha * 0.85f),
              start = Offset(offset - w * 0.2f, h),
              end = Offset(offset + w * 0.5f, 0f),
              strokeWidth = w * 0.11f,
              cap = StrokeCap.Round,
            )
          }
        }
        1 -> {
          // Translucent star / blossom halo behind number
          val starPath = buildSparklePath(w * 0.5f, h * 0.54f, w * 0.36f, w * 0.16f, 5)
          drawPath(
            path = starPath,
            color = Color.White.copy(alpha = watermarkAlpha),
          )
        }
        else -> {
          // Frosted candy swirl rings + corner sparkle
          drawCircle(
            color = Color.White.copy(alpha = watermarkAlpha * 0.9f),
            radius = w * 0.31f,
            center = Offset(w * 0.5f, h * 0.52f),
            style = Stroke(width = w * 0.08f),
          )
          drawCircle(
            color = Color.White.copy(alpha = watermarkAlpha * 0.7f),
            radius = w * 0.14f,
            center = Offset(w * 0.78f, h * 0.76f),
          )
        }
      }

      // 3. Curved SpringBoard liquid glass top reflection
      val glossPath = Path().apply {
        moveTo(0f, 0f)
        lineTo(w, 0f)
        lineTo(w, h * 0.42f)
        quadraticTo(w * 0.5f, h * 0.56f, 0f, h * 0.42f)
        close()
      }
      drawPath(
        path = glossPath,
        brush = Brush.verticalGradient(
          colors = listOf(
            Color.White.copy(alpha = if (unlocked) 0.46f else 0.22f),
            Color.White.copy(alpha = 0.04f),
          ),
          startY = 0f,
          endY = h * 0.52f,
        ),
      )

      // 4. Bottom-right specular rim highlight
      drawRoundRect(
        brush = Brush.linearGradient(
          colors = listOf(
            Color.White.copy(alpha = if (isCurrent) 0.90f else 0.65f),
            Color.White.copy(alpha = 0.12f),
            if (isCurrent) SunGold.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.42f),
          ),
        ),
        cornerRadius = corner,
        style = Stroke(width = if (isCurrent) w * 0.055f else w * 0.036f),
      )
    }

    if (unlocked && showNumber) {
      val fontSize = when {
        stageNumber >= 100 -> (size.value * 0.34f).sp
        stageNumber >= 10 -> (size.value * 0.40f).sp
        else -> (size.value * 0.44f).sp
      }
      Text(
        text = stageNumber.toString(),
        style = MaterialTheme.typography.titleLarge.copy(
          fontSize = fontSize,
          fontWeight = FontWeight.ExtraBold,
        ),
        color = Color.White,
      )
    } else if (!unlocked && lockedOverlay != null) {
      lockedOverlay()
    }
  }
}

/**
 * SpringBoard-style icon backdrop for titles & headers (Home title, Map header, Section banners).
 */
@Composable
fun SpringBoardTitleIcon(
  icon: ImageVector? = null,
  contentDescription: String? = null,
  modifier: Modifier = Modifier,
  size: Dp = 48.dp,
  topColor: Color = Color(0xFFFF4D91),
  bottomColor: Color = Color(0xFF9C16C9),
  accentColor: Color = SunGold,
  customContent: (@Composable BoxScope.() -> Unit)? = null,
) {
  val shape = RoundedCornerShape(percent = 28)
  Box(
    modifier = modifier
      .size(size)
      .shadow(10.dp, shape, spotColor = topColor.copy(alpha = 0.7f))
      .clip(shape),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = this.size.width
      val h = this.size.height
      val corner = CornerRadius(w * 0.28f, h * 0.28f)

      drawRoundRect(
        brush = Brush.linearGradient(
          colors = listOf(topColor, bottomColor),
          start = Offset.Zero,
          end = Offset(w, h),
        ),
        cornerRadius = corner,
      )

      // Subtle decorative sparkle + orbital ring behind the foreground icon
      drawCircle(
        color = accentColor.copy(alpha = 0.24f),
        radius = w * 0.34f,
        center = Offset(w * 0.5f, h * 0.54f),
        style = Stroke(width = w * 0.055f),
      )
      drawPath(
        path = buildSparklePath(w * 0.76f, h * 0.26f, w * 0.14f, w * 0.055f, 4),
        color = Color.White.copy(alpha = 0.55f),
      )

      // SpringBoard curved top glass gloss
      val glossPath = Path().apply {
        moveTo(0f, 0f)
        lineTo(w, 0f)
        lineTo(w, h * 0.44f)
        quadraticTo(w * 0.5f, h * 0.58f, 0f, h * 0.44f)
        close()
      }
      drawPath(
        path = glossPath,
        brush = Brush.verticalGradient(
          colors = listOf(Color.White.copy(alpha = 0.44f), Color.White.copy(alpha = 0.03f)),
          startY = 0f,
          endY = h * 0.54f,
        ),
      )

      // Specular glass border
      drawRoundRect(
        brush = Brush.linearGradient(
          colors = listOf(
            Color.White.copy(alpha = 0.80f),
            Color.White.copy(alpha = 0.16f),
            accentColor.copy(alpha = 0.65f),
          ),
        ),
        cornerRadius = corner,
        style = Stroke(width = w * 0.042f),
      )
    }

    if (customContent != null) {
      customContent()
    } else if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = Color.White,
        modifier = Modifier.size(size * 0.54f),
      )
    }
  }
}

private fun buildSparklePath(
  cx: Float,
  cy: Float,
  outerRadius: Float,
  innerRadius: Float,
  points: Int,
): Path {
  val path = Path()
  val totalVertices = points * 2
  val step = (Math.PI * 2.0 / totalVertices).toFloat()
  val startAngle = (-Math.PI / 2.0).toFloat()
  for (i in 0 until totalVertices) {
    val r = if (i % 2 == 0) outerRadius else innerRadius
    val angle = startAngle + i * step
    val x = cx + cos(angle) * r
    val y = cy + sin(angle) * r
    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
  }
  path.close()
  return path
}
