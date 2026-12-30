package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.ItemId
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Resolution-independent high-craft vector icon renderer for all 12 game items.
 * Uses multi-layer metallic gradients, bevels, glowing rims, and specular highlights
 * so every icon looks razor-sharp, modern, and flagship-grade at any DPI.
 */
@Composable
fun ModernItemIcon(
  item: ItemId,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    when (item) {
      ItemId.BANANA_PEEL -> drawModernBananaPeel()
      ItemId.RUPIAH_MAGNET -> drawModernMagnet()
      ItemId.BOXING_GLOVE -> drawModernBoxingGlove()
      ItemId.SHOCK_SPRING -> drawModernShockSpring()
      ItemId.BUBBLE_SHIELD -> drawModernBubbleShield()
      ItemId.GHOST_MODE -> drawModernGhost()
      ItemId.FART_BOMB -> drawModernGasBomb()
      ItemId.BUTT_ROCKET -> drawModernRocket()
      ItemId.KING_CROWN -> drawModernCrown()
      ItemId.RAINBOW_LIGHTNING -> drawModernRainbowBolt()
      ItemId.BLACK_HOLE -> drawModernBlackHole()
      ItemId.DRAGON_BREATH -> drawModernDragonFlame()
    }
  }
}

/** Shared helper so ArenaRenderer can also render the exact same sculpted banana in-world! */
fun DrawScope.drawSculptedBananaPeel(center: Offset, radius: Float) {
  val r = radius
  val cx = center.x
  val cy = center.y

  // Ground contact shadow
  drawOval(
    color = Color.Black.copy(alpha = 0.32f),
    topLeft = Offset(cx - r * 0.88f, cy + r * 0.28f),
    size = Size(r * 1.76f, r * 0.56f),
  )

  val goldGrad = Brush.linearGradient(
    colors = listOf(Color(0xFFFFF7AE), Color(0xFFFACC15), Color(0xFFD97706)),
    start = Offset(cx - r * 0.5f, cy - r * 0.6f),
    end = Offset(cx + r * 0.7f, cy + r * 0.7f),
  )
  val shadeGrad = Brush.linearGradient(
    colors = listOf(Color(0xFFEAB308), Color(0xFFB45309)),
    start = Offset(cx, cy - r * 0.2f),
    end = Offset(cx, cy + r * 0.6f),
  )

  // Center rear curved petal
  val midPetal = Path().apply {
    moveTo(cx - r * 0.14f, cy - r * 0.42f)
    quadraticTo(cx + r * 0.02f, cy + r * 0.10f, cx + r * 0.16f, cy + r * 0.52f)
    quadraticTo(cx + r * 0.00f, cy + r * 0.64f, cx - r * 0.18f, cy + r * 0.54f)
    quadraticTo(cx - r * 0.26f, cy + r * 0.08f, cx - r * 0.14f, cy - r * 0.42f)
    close()
  }
  drawPath(midPetal, brush = shadeGrad)
  drawPath(midPetal, color = Color(0xFF78350F), style = Stroke(width = r * 0.07f, join = StrokeJoin.Round))

  // Left sweeping peel petal
  val leftPetal = Path().apply {
    moveTo(cx - r * 0.06f, cy - r * 0.46f)
    quadraticTo(cx - r * 0.68f, cy - r * 0.10f, cx - r * 0.86f, cy + r * 0.42f)
    quadraticTo(cx - r * 0.58f, cy + r * 0.54f, cx - r * 0.34f, cy + r * 0.36f)
    quadraticTo(cx - r * 0.14f, cy + r * 0.04f, cx + r * 0.04f, cy - r * 0.36f)
    close()
  }
  drawPath(leftPetal, brush = goldGrad)
  drawPath(leftPetal, color = Color(0xFF78350F), style = Stroke(width = r * 0.075f, join = StrokeJoin.Round))

  // Right sweeping peel petal
  val rightPetal = Path().apply {
    moveTo(cx + r * 0.06f, cy - r * 0.46f)
    quadraticTo(cx + r * 0.72f, cy - r * 0.08f, cx + r * 0.88f, cy + r * 0.44f)
    quadraticTo(cx + r * 0.56f, cy + r * 0.56f, cx + r * 0.32f, cy + r * 0.36f)
    quadraticTo(cx + r * 0.14f, cy + r * 0.02f, cx - r * 0.04f, cy - r * 0.36f)
    close()
  }
  drawPath(rightPetal, brush = goldGrad)
  drawPath(rightPetal, color = Color(0xFF78350F), style = Stroke(width = r * 0.075f, join = StrokeJoin.Round))

  // Glossy specular sheen arcs on left & right petals
  val sheenL = Path().apply {
    moveTo(cx - r * 0.22f, cy - r * 0.24f)
    quadraticTo(cx - r * 0.52f, cy + r * 0.00f, cx - r * 0.66f, cy + r * 0.28f)
  }
  drawPath(sheenL, color = Color.White.copy(alpha = 0.72f), style = Stroke(width = r * 0.08f, cap = StrokeCap.Round))

  val sheenR = Path().apply {
    moveTo(cx + r * 0.22f, cy - r * 0.24f)
    quadraticTo(cx + r * 0.54f, cy + r * 0.02f, cx + r * 0.68f, cy + r * 0.28f)
  }
  drawPath(sheenR, color = Color.White.copy(alpha = 0.58f), style = Stroke(width = r * 0.065f, cap = StrokeCap.Round))

  // Sculpted dark-brown crown stem
  val stem = Path().apply {
    moveTo(cx - r * 0.10f, cy - r * 0.38f)
    lineTo(cx - r * 0.06f, cy - r * 0.70f)
    quadraticTo(cx + r * 0.02f, cy - r * 0.78f, cx + r * 0.11f, cy - r * 0.68f)
    lineTo(cx + r * 0.10f, cy - r * 0.38f)
    close()
  }
  drawPath(
    stem,
    brush = Brush.verticalGradient(
      colors = listOf(Color(0xFF92400E), Color(0xFF451A03)),
      startY = cy - r * 0.78f,
      endY = cy - r * 0.38f,
    ),
  )
  // Peel dark tip accents
  drawCircle(Color(0xFF78350F), radius = r * 0.06f, center = Offset(cx - r * 0.80f, cy + r * 0.40f))
  drawCircle(Color(0xFF78350F), radius = r * 0.06f, center = Offset(cx + r * 0.82f, cy + r * 0.42f))
}

private fun DrawScope.drawModernBananaPeel() {
  drawSculptedBananaPeel(Offset(size.width / 2f, size.height * 0.56f), minOf(size.width, size.height) * 0.45f)
}

private fun DrawScope.drawModernMagnet() {
  val s = minOf(size.width, size.height)
  val cx = size.width / 2f
  val cy = size.height / 2f

  // Soft emerald-cyan magnetic energy glow
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFF10B981).copy(alpha = 0.36f), Color.Transparent),
      center = Offset(cx, cy),
      radius = s * 0.52f,
    ),
    radius = s * 0.52f,
    center = Offset(cx, cy),
  )

  rotate(-22f, pivot = Offset(cx, cy + s * 0.04f)) {
    val uW = s * 0.56f
    val strokeW = s * 0.19f
    val leftX = cx - uW / 2f
    val rightX = cx + uW / 2f
    val topY = cy - s * 0.24f
    val botY = cy + s * 0.08f

    // Brushed metallic crimson-to-violet horseshoe U body
    val uPath = Path().apply {
      moveTo(leftX, topY)
      lineTo(leftX, botY)
      cubicTo(leftX, cy + s * 0.42f, rightX, cy + s * 0.42f, rightX, botY)
      lineTo(rightX, topY)
    }
    // Deep outline for crisp contrast
    drawPath(
      uPath,
      color = Color(0xFF0F172A),
      style = Stroke(width = strokeW + s * 0.05f, cap = StrokeCap.Butt),
    )
    drawPath(
      uPath,
      brush = Brush.linearGradient(
        colors = listOf(Color(0xFFFF4D6D), Color(0xFFDC2626), Color(0xFF991B1B)),
        start = Offset(leftX, topY),
        end = Offset(rightX, cy + s * 0.36f),
      ),
      style = Stroke(width = strokeW, cap = StrokeCap.Butt),
    )
    // Inner metallic highlight bevel
    drawPath(
      uPath,
      color = Color.White.copy(alpha = 0.32f),
      style = Stroke(width = strokeW * 0.28f, cap = StrokeCap.Butt),
    )

    // Left & Right polished chrome pole tips
    val tipH = s * 0.15f
    val chromeBrush = Brush.horizontalGradient(
      colors = listOf(Color(0xFFE2E8F0), Color.White, Color(0xFF94A3B8)),
      startX = leftX - strokeW / 2f,
      endX = leftX + strokeW / 2f,
    )
    drawRoundRect(
      brush = chromeBrush,
      topLeft = Offset(leftX - strokeW / 2f, topY - tipH + 1f),
      size = Size(strokeW, tipH),
      cornerRadius = CornerRadius(s * 0.03f, s * 0.03f),
    )
    drawRoundRect(
      brush = Brush.horizontalGradient(
        colors = listOf(Color(0xFFCBD5E1), Color.White, Color(0xFF64748B)),
        startX = rightX - strokeW / 2f,
        endX = rightX + strokeW / 2f,
      ),
      topLeft = Offset(rightX - strokeW / 2f, topY - tipH + 1f),
      size = Size(strokeW, tipH),
      cornerRadius = CornerRadius(s * 0.03f, s * 0.03f),
    )

    // Crisp glowing magnetic flux waves above poles
    drawArc(
      color = Color(0xFF34D399),
      startAngle = 210f,
      sweepAngle = 120f,
      useCenter = false,
      topLeft = Offset(cx - s * 0.24f, topY - s * 0.34f),
      size = Size(s * 0.48f, s * 0.22f),
      style = Stroke(width = s * 0.055f, cap = StrokeCap.Round),
    )
    drawArc(
      color = Color(0xFFFDE047),
      startAngle = 225f,
      sweepAngle = 90f,
      useCenter = false,
      topLeft = Offset(cx - s * 0.14f, topY - s * 0.26f),
      size = Size(s * 0.28f, s * 0.14f),
      style = Stroke(width = s * 0.045f, cap = StrokeCap.Round),
    )
  }

  // Sparkle dots
  drawCircle(Color(0xFFFDE047), radius = s * 0.045f, center = Offset(cx - s * 0.30f, cy - s * 0.28f))
  drawCircle(Color(0xFF67E8F9), radius = s * 0.035f, center = Offset(cx + s * 0.34f, cy - s * 0.20f))
}

private fun DrawScope.drawModernBoxingGlove() {
  val s = minOf(size.width, size.height)
  val cx = size.width / 2f
  val cy = size.height / 2f

  rotate(-18f, pivot = Offset(cx, cy)) {
    // Wrist cuff (obsidian & gold stripe)
    drawRoundRect(
      brush = Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF0F172A))),
      topLeft = Offset(cx - s * 0.32f, cy + s * 0.12f),
      size = Size(s * 0.44f, s * 0.22f),
      cornerRadius = CornerRadius(s * 0.05f, s * 0.05f),
    )
    drawRoundRect(
      color = Color(0xFFFBBF24),
      topLeft = Offset(cx - s * 0.28f, cy + s * 0.22f),
      size = Size(s * 0.36f, s * 0.05f),
      cornerRadius = CornerRadius(s * 0.02f, s * 0.02f),
    )

    // Main sculpted crimson leather glove
    val glove = Path().apply {
      moveTo(cx - s * 0.30f, cy + s * 0.14f)
      cubicTo(cx - s * 0.40f, cy - s * 0.22f, cx + s * 0.04f, cy - s * 0.42f, cx + s * 0.28f, cy - s * 0.20f)
      cubicTo(cx + s * 0.42f, cy - s * 0.04f, cx + s * 0.34f, cy + s * 0.18f, cx + s * 0.12f, cy + s * 0.18f)
      close()
    }
    drawPath(
      glove,
      brush = Brush.radialGradient(
        colors = listOf(Color(0xFFFF6B6B), Color(0xFFEF4444), Color(0xFF991B1B)),
        center = Offset(cx + s * 0.04f, cy - s * 0.18f),
        radius = s * 0.45f,
      ),
    )
    drawPath(glove, color = Color(0xFF450A0A), style = Stroke(width = s * 0.04f))

    // Thumb lobe
    drawOval(
      brush = Brush.linearGradient(listOf(Color(0xFFEF4444), Color(0xFF991B1B))),
      topLeft = Offset(cx + s * 0.02f, cy - s * 0.02f),
      size = Size(s * 0.28f, s * 0.20f),
    )
    // Glossy leather reflection
    drawArc(
      color = Color.White.copy(alpha = 0.6f),
      startAngle = 200f,
      sweepAngle = 95f,
      useCenter = false,
      topLeft = Offset(cx - s * 0.22f, cy - s * 0.24f),
      size = Size(s * 0.36f, s * 0.26f),
      style = Stroke(width = s * 0.06f, cap = StrokeCap.Round),
    )
  }
}

private fun DrawScope.drawModernShockSpring() {
  val s = minOf(size.width, size.height)
  val cx = size.width / 2f
  val cy = size.height / 2f

  // Energy aura
  drawCircle(
    brush = Brush.radialGradient(listOf(Color(0xFF38BDF8).copy(alpha = 0.34f), Color.Transparent)),
    radius = s * 0.48f,
    center = Offset(cx, cy),
  )

  // Bottom chrome plate
  drawRoundRect(
    brush = Brush.horizontalGradient(listOf(Color(0xFF0284C7), Color(0xFFBAE6FD), Color(0xFF0369A1))),
    topLeft = Offset(cx - s * 0.28f, cy + s * 0.24f),
    size = Size(s * 0.56f, s * 0.11f),
    cornerRadius = CornerRadius(s * 0.04f, s * 0.04f),
  )
  // Top neon plate
  drawRoundRect(
    brush = Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFFE0F2FE), Color(0xFF0284C7))),
    topLeft = Offset(cx - s * 0.30f, cy - s * 0.34f),
    size = Size(s * 0.60f, s * 0.12f),
    cornerRadius = CornerRadius(s * 0.04f, s * 0.04f),
  )
  // Metallic zigzag coil
  val coil = Path().apply {
    moveTo(cx - s * 0.20f, cy + s * 0.24f)
    lineTo(cx + s * 0.20f, cy + s * 0.10f)
    lineTo(cx - s * 0.20f, cy - s * 0.02f)
    lineTo(cx + s * 0.20f, cy - s * 0.14f)
    lineTo(cx - s * 0.16f, cy - s * 0.24f)
  }
  drawPath(coil, color = Color(0xFF0C4A6E), style = Stroke(width = s * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
  drawPath(
    coil,
    brush = Brush.linearGradient(listOf(Color(0xFFE0F2FE), Color(0xFF38BDF8), Color(0xFF0EA5E9))),
    style = Stroke(width = s * 0.065f, cap = StrokeCap.Round, join = StrokeJoin.Round),
  )
  // Upward velocity chevron
  val arrow = Path().apply {
    moveTo(cx - s * 0.12f, cy - s * 0.39f)
    lineTo(cx, cy - s * 0.48f)
    lineTo(cx + s * 0.12f, cy - s * 0.39f)
  }
  drawPath(arrow, color = Color(0xFFFDE047), style = Stroke(width = s * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawModernBubbleShield() {
  val s = minOf(size.width, size.height)
  val cx = size.width / 2f
  val cy = size.height / 2f
  val r = s * 0.38f

  // Outer iridescent energy orb
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFF0891B2).copy(alpha = 0.22f), Color(0xFF22D3EE).copy(alpha = 0.52f), Color(0xFFA5F3FC).copy(alpha = 0.85f)),
      center = Offset(cx - r * 0.25f, cy - r * 0.25f),
      radius = r * 1.35f,
    ),
    radius = r,
    center = Offset(cx, cy),
  )
  // Inner crisp hexagonal shield crest
  val crest = Path().apply {
    moveTo(cx, cy - r * 0.60f)
    lineTo(cx + r * 0.48f, cy - r * 0.34f)
    lineTo(cx + r * 0.42f, cy + r * 0.20f)
    lineTo(cx, cy + r * 0.58f)
    lineTo(cx - r * 0.42f, cy + r * 0.20f)
    lineTo(cx - r * 0.48f, cy - r * 0.34f)
    close()
  }
  drawPath(
    crest,
    brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.85f), Color(0xFF06B6D4).copy(alpha = 0.65f))),
  )
  drawPath(crest, color = Color(0xFFE0F2FE), style = Stroke(width = s * 0.045f, join = StrokeJoin.Round))
  // Fresnel rim + specular glare
  drawCircle(color = Color(0xFF67E8F9), radius = r, center = Offset(cx, cy), style = Stroke(width = s * 0.045f))
  drawArc(
    color = Color.White.copy(alpha = 0.88f),
    startAngle = 210f,
    sweepAngle = 72f,
    useCenter = false,
    topLeft = Offset(cx - r * 0.78f, cy - r * 0.78f),
    size = Size(r * 1.56f, r * 1.56f),
    style = Stroke(width = s * 0.055f, cap = StrokeCap.Round),
  )
}

private fun DrawScope.drawModernGhost() {
  val s = minOf(size.width, size.height)
  val cx = size.width / 2f
  val cy = size.height / 2f

  drawCircle(
    brush = Brush.radialGradient(listOf(Color(0xFFC084FC).copy(alpha = 0.45f), Color.Transparent)),
    radius = s * 0.48f,
    center = Offset(cx, cy),
  )
  val ghost = Path().apply {
    moveTo(cx - s * 0.28f, cy + s * 0.30f)
    lineTo(cx - s * 0.28f, cy - s * 0.04f)
    cubicTo(cx - s * 0.28f, cy - s * 0.44f, cx + s * 0.28f, cy - s * 0.44f, cx + s * 0.28f, cy - s * 0.04f)
    lineTo(cx + s * 0.28f, cy + s * 0.30f)
    lineTo(cx + s * 0.14f, cy + s * 0.18f)
    lineTo(cx, cy + s * 0.34f)
    lineTo(cx - s * 0.14f, cy + s * 0.18f)
    close()
  }
  drawPath(
    ghost,
    brush = Brush.verticalGradient(listOf(Color(0xFFF5F3FF), Color(0xFFD8B4FE), Color(0xFF9333EA))),
  )
  drawPath(ghost, color = Color(0xFF3B0764), style = Stroke(width = s * 0.04f, join = StrokeJoin.Round))
  // Glowing cyber eyes
  drawOval(Color(0xFF0F172A), topLeft = Offset(cx - s * 0.14f, cy - s * 0.12f), size = Size(s * 0.09f, s * 0.14f))
  drawOval(Color(0xFF0F172A), topLeft = Offset(cx + s * 0.05f, cy - s * 0.12f), size = Size(s * 0.09f, s * 0.14f))
  drawCircle(Color(0xFF38BDF8), radius = s * 0.025f, center = Offset(cx - s * 0.095f, cy - s * 0.07f))
  drawCircle(Color(0xFF38BDF8), radius = s * 0.025f, center = Offset(cx + s * 0.095f, cy - s * 0.07f))
}

private fun DrawScope.drawModernGasBomb() {
  val s = minOf(size.width, size.height)
  val cx = size.width / 2f
  val cy = size.height / 2f

  // Layered toxic neon mist puffs
  drawCircle(Color(0xFF4D7C0F).copy(alpha = 0.72f), radius = s * 0.24f, center = Offset(cx - s * 0.16f, cy + s * 0.08f))
  drawCircle(Color(0xFF4D7C0F).copy(alpha = 0.72f), radius = s * 0.22f, center = Offset(cx + s * 0.18f, cy + s * 0.08f))
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFFD9F99D), Color(0xFF84CC16), Color(0xFF3F6212)),
      center = Offset(cx - s * 0.08f, cy - s * 0.12f),
      radius = s * 0.40f,
    ),
    radius = s * 0.30f,
    center = Offset(cx, cy - s * 0.02f),
  )
  // Glossy swirl arcs
  drawArc(
    color = Color(0xFFECFCCB).copy(alpha = 0.85f),
    startAngle = 190f,
    sweepAngle = 110f,
    useCenter = false,
    topLeft = Offset(cx - s * 0.19f, cy - s * 0.20f),
    size = Size(s * 0.36f, s * 0.32f),
    style = Stroke(width = s * 0.055f, cap = StrokeCap.Round),
  )
  drawCircle(Color(0xFFBEF264), radius = s * 0.055f, center = Offset(cx + s * 0.24f, cy - s * 0.24f))
  drawCircle(Color(0xFFA3E635), radius = s * 0.038f, center = Offset(cx - s * 0.26f, cy - s * 0.22f))
}

private fun DrawScope.drawModernRocket() {
  val s = minOf(size.width, size.height)
  val cx = size.width / 2f
  val cy = size.height / 2f

  rotate(42f, pivot = Offset(cx, cy)) {
    // Plasma exhaust flame
    val flame = Path().apply {
      moveTo(cx - s * 0.11f, cy + s * 0.20f)
      lineTo(cx, cy + s * 0.46f)
      lineTo(cx + s * 0.11f, cy + s * 0.20f)
      close()
    }
    drawPath(flame, brush = Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFF97316), Color(0xFFEF4444))))
    // Swept fins
    val leftFin = Path().apply {
      moveTo(cx - s * 0.12f, cy + s * 0.04f)
      lineTo(cx - s * 0.27f, cy + s * 0.24f)
      lineTo(cx - s * 0.12f, cy + s * 0.20f)
      close()
    }
    val rightFin = Path().apply {
      moveTo(cx + s * 0.12f, cy + s * 0.04f)
      lineTo(cx + s * 0.27f, cy + s * 0.24f)
      lineTo(cx + s * 0.12f, cy + s * 0.20f)
      close()
    }
    drawPath(leftFin, color = Color(0xFFDC2626))
    drawPath(rightFin, color = Color(0xFFDC2626))
    // Fuselage
    val body = Path().apply {
      moveTo(cx, cy - s * 0.40f)
      cubicTo(cx + s * 0.18f, cy - s * 0.18f, cx + s * 0.16f, cy + s * 0.10f, cx + s * 0.12f, cy + s * 0.22f)
      lineTo(cx - s * 0.12f, cy + s * 0.22f)
      cubicTo(cx - s * 0.16f, cy + s * 0.10f, cx - s * 0.18f, cy - s * 0.18f, cx, cy - s * 0.40f)
      close()
    }
    drawPath(body, brush = Brush.horizontalGradient(listOf(Color(0xFFF8FAFC), Color(0xFFCBD5E1), Color(0xFF64748B))))
    drawPath(body, color = Color(0xFF0F172A), style = Stroke(width = s * 0.035f))
    // Nosecone highlight
    val nose = Path().apply {
      moveTo(cx, cy - s * 0.40f)
      lineTo(cx + s * 0.10f, cy - s * 0.20f)
      lineTo(cx - s * 0.10f, cy - s * 0.20f)
      close()
    }
    drawPath(nose, color = Color(0xFFF97316))
    // Cockpit porthole
    drawCircle(Color(0xFF0EA5E9), radius = s * 0.075f, center = Offset(cx, cy - s * 0.02f))
    drawCircle(Color(0xFFE0F2FE), radius = s * 0.075f, center = Offset(cx, cy - s * 0.02f), style = Stroke(width = s * 0.025f))
  }
}

private fun DrawScope.drawModernCrown() {
  val s = minOf(size.width, size.height)
  val cx = size.width / 2f
  val cy = size.height / 2f

  drawCircle(
    brush = Brush.radialGradient(listOf(Color(0xFFFBBF24).copy(alpha = 0.4f), Color.Transparent)),
    radius = s * 0.48f,
    center = Offset(cx, cy),
  )
  val crown = Path().apply {
    moveTo(cx - s * 0.34f, cy + s * 0.20f)
    lineTo(cx - s * 0.38f, cy - s * 0.14f)
    lineTo(cx - s * 0.16f, cy + s * 0.02f)
    lineTo(cx, cy - s * 0.28f)
    lineTo(cx + s * 0.16f, cy + s * 0.02f)
    lineTo(cx + s * 0.38f, cy - s * 0.14f)
    lineTo(cx + s * 0.34f, cy + s * 0.20f)
    close()
  }
  drawPath(
    crown,
    brush = Brush.verticalGradient(listOf(Color(0xFFFEF08A), Color(0xFFFBBF24), Color(0xFFD97706))),
  )
  drawPath(crown, color = Color(0xFF78350F), style = Stroke(width = s * 0.045f, join = StrokeJoin.Round))
  // Base velvet band
  drawRoundRect(
    brush = Brush.horizontalGradient(listOf(Color(0xFF92400E), Color(0xFFD97706), Color(0xFF92400E))),
    topLeft = Offset(cx - s * 0.34f, cy + s * 0.14f),
    size = Size(s * 0.68f, s * 0.13f),
    cornerRadius = CornerRadius(s * 0.04f, s * 0.04f),
  )
  // Jewels
  drawCircle(Color(0xFFEF4444), radius = s * 0.055f, center = Offset(cx, cy + s * 0.14f))
  drawCircle(Color(0xFF38BDF8), radius = s * 0.042f, center = Offset(cx - s * 0.20f, cy + s * 0.15f))
  drawCircle(Color(0xFF10B981), radius = s * 0.042f, center = Offset(cx + s * 0.20f, cy + s * 0.15f))
  drawCircle(Color(0xFFFEF08A), radius = s * 0.055f, center = Offset(cx, cy - s * 0.30f))
}

private fun DrawScope.drawModernRainbowBolt() {
  val s = minOf(size.width, size.height)
  val cx = size.width / 2f
  val cy = size.height / 2f

  drawCircle(
    brush = Brush.radialGradient(listOf(Color(0xFFEC4899).copy(alpha = 0.42f), Color.Transparent)),
    radius = s * 0.48f,
    center = Offset(cx, cy),
  )
  val bolt = Path().apply {
    moveTo(cx + s * 0.08f, cy - s * 0.40f)
    lineTo(cx - s * 0.24f, cy + s * 0.04f)
    lineTo(cx - s * 0.02f, cy + s * 0.04f)
    lineTo(cx - s * 0.12f, cy + s * 0.40f)
    lineTo(cx + s * 0.26f, cy - s * 0.06f)
    lineTo(cx + s * 0.04f, cy - s * 0.06f)
    close()
  }
  drawPath(
    bolt,
    brush = Brush.linearGradient(
      colors = listOf(Color(0xFFFDE047), Color(0xFFEC4899), Color(0xFF38BDF8)),
      start = Offset(cx - s * 0.2f, cy - s * 0.35f),
      end = Offset(cx + s * 0.25f, cy + s * 0.35f),
    ),
  )
  drawPath(bolt, color = Color.White.copy(alpha = 0.9f), style = Stroke(width = s * 0.04f, join = StrokeJoin.Round))
}

private fun DrawScope.drawModernBlackHole() {
  val s = minOf(size.width, size.height)
  val cx = size.width / 2f
  val cy = size.height / 2f

  // Outer gravitational distortion
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFF6366F1).copy(alpha = 0.55f), Color(0xFFA855F7).copy(alpha = 0.22f), Color.Transparent),
    ),
    radius = s * 0.48f,
    center = Offset(cx, cy),
  )
  // Tilted glowing accretion disk
  rotate(-24f, pivot = Offset(cx, cy)) {
    drawOval(
      brush = Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFFA855F7), Color(0xFFFBBF24))),
      topLeft = Offset(cx - s * 0.42f, cy - s * 0.14f),
      size = Size(s * 0.84f, s * 0.28f),
      style = Stroke(width = s * 0.075f),
    )
  }
  // Event horizon core
  drawCircle(Color(0xFF020617), radius = s * 0.21f, center = Offset(cx, cy))
  drawCircle(Color(0xFFC084FC), radius = s * 0.22f, center = Offset(cx, cy), style = Stroke(width = s * 0.032f))
}

private fun DrawScope.drawModernDragonFlame() {
  val s = minOf(size.width, size.height)
  val cx = size.width / 2f
  val cy = size.height / 2f

  val outer = Path().apply {
    moveTo(cx, cy - s * 0.40f)
    cubicTo(cx + s * 0.34f, cy - s * 0.12f, cx + s * 0.36f, cy + s * 0.34f, cx, cy + s * 0.36f)
    cubicTo(cx - s * 0.36f, cy + s * 0.34f, cx - s * 0.32f, cy - s * 0.06f, cx - s * 0.08f, cy - s * 0.20f)
    quadraticTo(cx - s * 0.06f, cy - s * 0.34f, cx, cy - s * 0.40f)
    close()
  }
  drawPath(outer, brush = Brush.verticalGradient(listOf(Color(0xFFFB7185), Color(0xFFEF4444), Color(0xFF991B1B))))
  val mid = Path().apply {
    moveTo(cx + s * 0.02f, cy - s * 0.18f)
    cubicTo(cx + s * 0.22f, cy + s * 0.00f, cx + s * 0.22f, cy + s * 0.28f, cx, cy + s * 0.30f)
    cubicTo(cx - s * 0.22f, cy + s * 0.28f, cx - s * 0.18f, cy + s * 0.02f, cx + s * 0.02f, cy - s * 0.18f)
    close()
  }
  drawPath(mid, brush = Brush.verticalGradient(listOf(Color(0xFFFEF08A), Color(0xFFF97316))))
  drawCircle(Color(0xFFFEF9C3), radius = s * 0.085f, center = Offset(cx, cy + s * 0.16f))
}

/**
 * Sleek glassmorphic + radial sweep cooldown HUD button for active items in Arena.
 */
@Composable
fun ModernItemSlotButton(
  item: ItemId,
  cd: Float,
  active: Boolean,
  slotSize: Dp,
  onUseItem: (ItemId) -> Unit,
) {
  val ready = cd <= 0f
  val accent = Color(item.iconHex)
  val rarityColor = Color(item.rarity.badgeHex)
  val progress = if (item.cooldownSec > 0f && !ready) {
    (1f - (cd / item.cooldownSec)).coerceIn(0f, 1f)
  } else 1f
  val scale by animateFloatAsState(
    targetValue = if (active) 1.08f else 1f,
    animationSpec = spring(dampingRatio = 0.6f),
    label = "slotScale",
  )

  Box(
    modifier = Modifier
      .size(slotSize)
      .scale(scale)
      .testTag("item_slot_${item.name.lowercase()}")
      .clip(CircleShape)
      .clickable(enabled = ready) { onUseItem(item) },
    contentAlignment = Alignment.Center,
  ) {
    // Glassmorphic base + metallic bevel + radial cooldown sweep arc
    Canvas(modifier = Modifier.fillMaxSize()) {
      val r = minOf(size.width, size.height) / 2f
      val c = Offset(size.width / 2f, size.height / 2f)

      // Outer active pulse halo
      if (active) {
        drawCircle(
          brush = Brush.radialGradient(listOf(Color(0xFFFDE047).copy(alpha = 0.45f), Color.Transparent)),
          radius = r,
          center = c,
        )
      }
      // Deep obsidian glass core
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            if (ready) accent.copy(alpha = 0.34f) else Color(0xFF1E293B),
            Color(0xE8071528),
          ),
          center = Offset(c.x, c.y - r * 0.2f),
          radius = r * 1.1f,
        ),
        radius = r - 2f,
        center = c,
      )
      // Subtle top glass sheen arc
      drawArc(
        color = Color.White.copy(alpha = if (ready) 0.32f else 0.10f),
        startAngle = 215f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(c.x - r * 0.72f, c.y - r * 0.72f),
        size = Size(r * 1.44f, r * 1.2f),
        style = Stroke(width = 2.6f, cap = StrokeCap.Round),
      )
      // Outer metallic track ring
      drawCircle(
        color = if (ready) rarityColor.copy(alpha = 0.85f) else Color(0xFF334155),
        radius = r - 2.5f,
        center = c,
        style = Stroke(width = if (active) 4.2f else 2.8f),
      )
      // Radial cooldown recharge progress ring
      if (!ready) {
        drawArc(
          color = accent,
          startAngle = -90f,
          sweepAngle = 360f * progress,
          useCenter = false,
          topLeft = Offset(2.5f, 2.5f),
          size = Size(size.width - 5f, size.height - 5f),
          style = Stroke(width = 4.2f, cap = StrokeCap.Round),
        )
      }
    }

    // Bespoke modern item vector artwork
    ModernItemIcon(
      item = item,
      modifier = Modifier
        .size(slotSize * 0.64f)
        .alpha(if (ready) 1f else 0.42f),
    )

    // Crisp cooldown overlay pill when recharging
    if (!ready) {
      Text(
        text = "${cd.roundToInt()}s",
        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
        color = Color.White,
        fontWeight = FontWeight.ExtraBold,
      )
    }
  }
}

/**
 * Sleek layered metallic/glass squircle container for MenuTile & header icons.
 */
@Composable
fun ModernMenuIconBadge(
  icon: ImageVector,
  contentDescription: String,
  accent: Color,
  size: Dp = 46.dp,
) {
  Box(
    modifier = Modifier
      .size(size)
      .clip(RoundedCornerShape(15.dp))
      .background(
        Brush.linearGradient(
          colors = listOf(accent.copy(alpha = 0.34f), accent.copy(alpha = 0.12f)),
        ),
      )
      .border(
        width = 1.2.dp,
        brush = Brush.verticalGradient(
          colors = listOf(Color.White.copy(alpha = 0.45f), accent.copy(alpha = 0.35f)),
        ),
        shape = RoundedCornerShape(15.dp),
      ),
    contentAlignment = Alignment.Center,
  ) {
    // Inner top diagonal glass glint
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawLine(
        color = Color.White.copy(alpha = 0.25f),
        start = Offset(this.size.width * 0.18f, 3f),
        end = Offset(this.size.width * 0.82f, 3f),
        strokeWidth = 2f,
        cap = StrokeCap.Round,
      )
    }
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = accent,
      modifier = Modifier.size(size * 0.54f),
    )
  }
}

/**
 * Precision cyber-tactical dual-ring analog joystick with directional glow cone,
 * N/E/S/W chevron notches, and 3D brushed-metallic thumb cap.
 */
@Composable
fun ModernJoystick(
  onDirection: (Float) -> Unit,
  modifier: Modifier = Modifier,
  diameter: Dp = 128.dp,
) {
  var thumb by remember { mutableStateOf(Offset.Zero) }
  var active by remember { mutableStateOf(false) }
  val maxRadiusPx = 112f // dynamically clamped using on-drag container radius below

  val capScale by animateFloatAsState(
    targetValue = if (active) 1.07f else 1f,
    animationSpec = spring(dampingRatio = 0.55f),
    label = "joyCapScale",
  )

  Box(
    modifier = modifier
      .size(diameter)
      .clip(CircleShape)
      .pointerInput(Unit) {
        val maxR = size.width * 0.33f
        detectDragGestures(
          onDragStart = { active = true },
          onDragEnd = {
            active = false
            thumb = Offset.Zero
          },
          onDragCancel = {
            active = false
            thumb = Offset.Zero
          },
          onDrag = { change, dragAmount ->
            change.consume()
            val cand = thumb + dragAmount
            val d = hypot(cand.x, cand.y)
            val limit = maxR.coerceAtMost(maxRadiusPx)
            val clamped = if (d > limit) Offset(cand.x / d * limit, cand.y / d * limit) else cand
            thumb = clamped
            if (d > 6f) {
              onDirection(atan2(clamped.y, clamped.x))
            }
          },
        )
      },
    contentAlignment = Alignment.Center,
  ) {
    // Base tactical bezel, degree ticks, N/E/S/W chevrons, and live directional glow arc
    Canvas(modifier = Modifier.fillMaxSize()) {
      val c = Offset(size.width / 2f, size.height / 2f)
      val r = size.width / 2f

      // Frosted dark tactical dish
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(Color(0x99102A43), Color(0xCC061626)),
          center = c,
          radius = r,
        ),
        radius = r - 2f,
        center = c,
      )
      // Outer metallic bevel ring
      drawCircle(
        brush = Brush.sweepGradient(
          colors = listOf(
            Color(0xFF34D399).copy(alpha = if (active) 0.9f else 0.45f),
            Color(0xFF0EA5E9).copy(alpha = if (active) 0.8f else 0.35f),
            Color(0xFF34D399).copy(alpha = if (active) 0.9f else 0.45f),
          ),
        ),
        radius = r - 3f,
        center = c,
        style = Stroke(width = if (active) 3.8f else 2.6f),
      )
      // Inner subtle radar track ring
      drawCircle(
        color = Color(0xFF38BDF8).copy(alpha = 0.22f),
        radius = r * 0.62f,
        center = c,
        style = Stroke(width = 1.6f),
      )
      // Precision tick marks every 45°
      for (i in 0 until 8) {
        val a = i * (PI / 4.0).toFloat()
        val isCardinal = i % 2 == 0
        val innerR = r * (if (isCardinal) 0.72f else 0.80f)
        val outerR = r * 0.88f
        drawLine(
          color = if (isCardinal) Color(0xFF6EE7B7).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.24f),
          start = Offset(c.x + cos(a) * innerR, c.y + sin(a) * innerR),
          end = Offset(c.x + cos(a) * outerR, c.y + sin(a) * outerR),
          strokeWidth = if (isCardinal) 3.2f else 1.8f,
          cap = StrokeCap.Round,
        )
      }
      // Live glowing directional cone following thumb drag!
      val dragMag = hypot(thumb.x, thumb.y)
      if (dragMag > 8f) {
        val deg = Math.toDegrees(atan2(thumb.y, thumb.x).toDouble()).toFloat()
        drawArc(
          brush = Brush.radialGradient(
            colors = listOf(Color(0xFF34D399).copy(alpha = 0.42f), Color.Transparent),
            center = c,
            radius = r * 0.95f,
          ),
          startAngle = deg - 32f,
          sweepAngle = 64f,
          useCenter = true,
          topLeft = Offset(4f, 4f),
          size = Size(size.width - 8f, size.height - 8f),
        )
        drawArc(
          color = Color(0xFF6EE7B7),
          startAngle = deg - 24f,
          sweepAngle = 48f,
          useCenter = false,
          topLeft = Offset(3f, 3f),
          size = Size(size.width - 6f, size.height - 6f),
          style = Stroke(width = 4.5f, cap = StrokeCap.Round),
        )
      }
    }

    // 3D elevated metallic thumbstick cap
    Box(
      modifier = Modifier
        .offset { IntOffset(thumb.x.roundToInt(), thumb.y.roundToInt()) }
        .size(54.dp)
        .scale(capScale),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.width / 2f
        // Drop shadow under thumb cap
        drawCircle(
          color = Color.Black.copy(alpha = 0.48f),
          radius = r * 0.96f,
          center = Offset(c.x, c.y + 4f),
        )
        // Brushed dark-emerald metallic outer body
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0xFF34D399), Color(0xFF059669), Color(0xFF064E3B)),
            center = Offset(c.x - r * 0.25f, c.y - r * 0.28f),
            radius = r * 1.25f,
          ),
          radius = r - 2f,
          center = c,
        )
        // Concentric tactile grip ring
        drawCircle(
          color = Color.White.copy(alpha = 0.28f),
          radius = r * 0.62f,
          center = c,
          style = Stroke(width = 2.2f),
        )
        // Inner core LED jewel
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0xFFECFDF5), Color(0xFF34D399)),
            center = Offset(c.x - 2f, c.y - 2f),
            radius = r * 0.34f,
          ),
          radius = r * 0.28f,
          center = c,
        )
        // Sharp top specular rim highlight
        drawArc(
          color = Color.White.copy(alpha = 0.65f),
          startAngle = 210f,
          sweepAngle = 110f,
          useCenter = false,
          topLeft = Offset(c.x - r * 0.80f, c.y - r * 0.80f),
          size = Size(r * 1.60f, r * 1.38f),
          style = Stroke(width = 3f, cap = StrokeCap.Round),
        )
      }
    }
  }
}

/**
 * High-tech turbine/reactor Boost button with dual bevel rings, dynamic plasma energy arc,
 * crisp vector lightning emblem, and tactile press spring.
 */
@Composable
fun ModernBoostButton(
  boostEnergy: Float,
  onBoostChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  buttonSize: Dp = 80.dp,
) {
  var pressed by remember { mutableStateOf(false) }
  val energyPct = (boostEnergy / 100f).coerceIn(0f, 1f)
  val lowEnergy = energyPct < 0.20f
  val scale by animateFloatAsState(
    targetValue = if (pressed) 0.93f else 1f,
    animationSpec = spring(dampingRatio = 0.55f),
    label = "boostScale",
  )

  Box(
    modifier = modifier
      .size(buttonSize)
      .scale(scale)
      .clip(CircleShape)
      .testTag("boost_button")
      .pointerInput(Unit) {
        awaitEachGesture {
          awaitFirstDown(requireUnconsumed = false)
          pressed = true
          onBoostChange(true)
          do {
            val ev = awaitPointerEvent()
          } while (ev.changes.any { it.pressed })
          pressed = false
          onBoostChange(false)
        }
      },
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val c = Offset(size.width / 2f, size.height / 2f)
      val r = size.width / 2f

      // Active outer bloom
      if (pressed) {
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFDE047).copy(alpha = 0.5f), Color.Transparent),
          ),
          radius = r,
          center = c,
        )
      }
      // Deep obsidian reactor core
      drawCircle(
        brush = Brush.radialGradient(
          colors = when {
            pressed -> listOf(Color(0xFFF59E0B), Color(0xFFB45309), Color(0xFF451A03))
            lowEnergy -> listOf(Color(0xFF7F1D1D), Color(0xFF1E293B))
            else -> listOf(Color(0xFF3A2406), Color(0xFF0A1B30))
          },
          center = Offset(c.x, c.y - r * 0.18f),
          radius = r * 1.1f,
        ),
        radius = r - 4f,
        center = c,
      )
      // Energy track ring
      drawCircle(
        color = Color.White.copy(alpha = 0.16f),
        radius = r - 4.5f,
        center = c,
        style = Stroke(width = 6.5f),
      )
      // Gradient energy progress arc
      drawArc(
        brush = Brush.sweepGradient(
          colors = if (lowEnergy) {
            listOf(Color(0xFFEF4444), Color(0xFFFB7185), Color(0xFFEF4444))
          } else {
            listOf(Color(0xFFFDE047), Color(0xFFF59E0B), Color(0xFFFFF7AE), Color(0xFFFDE047))
          },
        ),
        startAngle = -90f,
        sweepAngle = 360f * energyPct,
        useCenter = false,
        topLeft = Offset(4.5f, 4.5f),
        size = Size(size.width - 9f, size.height - 9f),
        style = Stroke(width = 6.5f, cap = StrokeCap.Round),
      )
      // Subtle top glass sheen
      drawArc(
        color = Color.White.copy(alpha = 0.35f),
        startAngle = 215f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(c.x - r * 0.68f, c.y - r * 0.68f),
        size = Size(r * 1.36f, r * 1.16f),
        style = Stroke(width = 2.4f, cap = StrokeCap.Round),
      )
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      // Razor-sharp custom vector lightning emblem
      Canvas(modifier = Modifier.size(26.dp)) {
        val w = size.width
        val h = size.height
        val bolt = Path().apply {
          moveTo(w * 0.56f, h * 0.06f)
          lineTo(w * 0.16f, h * 0.56f)
          lineTo(w * 0.48f, h * 0.56f)
          lineTo(w * 0.40f, h * 0.94f)
          lineTo(w * 0.84f, h * 0.42f)
          lineTo(w * 0.52f, h * 0.42f)
          close()
        }
        drawPath(
          bolt,
          brush = Brush.verticalGradient(
            if (pressed) listOf(Color.White, Color(0xFFFEF08A))
            else listOf(Color(0xFFFEF08A), Color(0xFFF59E0B)),
          ),
        )
      }
      Text(
        text = "${boostEnergy.toInt()}%",
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
        color = if (pressed) Color(0xFFFFF7AE) else Color.White,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

/**
 * Sleek metallic swatch orb for Skins, Pets, Boxing Gloves, Costumes, HitFX & Poses.
 */
@Composable
fun ModernCosmeticSwatch(
  primaryColor: Color,
  secondaryColor: Color,
  size: Dp = 46.dp,
  isGlove: Boolean = false,
) {
  Box(
    modifier = Modifier
      .size(size)
      .clip(CircleShape)
      .padding(1.dp),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val c = Offset(this.size.width / 2f, this.size.height / 2f)
      val r = this.size.width / 2f
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(primaryColor.copy(alpha = 0.35f), Color.Transparent),
        ),
        radius = r,
        center = c,
      )
      if (isGlove) {
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.6f), primaryColor, secondaryColor),
            center = Offset(c.x - r * 0.25f, c.y - r * 0.25f),
            radius = r * 1.1f,
          ),
          radius = r * 0.78f,
          center = c,
        )
        drawCircle(color = secondaryColor, radius = r * 0.78f, center = c, style = Stroke(width = 2.6f))
      } else {
        drawCircle(
          brush = Brush.linearGradient(listOf(primaryColor, secondaryColor)),
          radius = r * 0.80f,
          center = c,
        )
        drawCircle(
          color = Color.White.copy(alpha = 0.45f),
          radius = r * 0.80f,
          center = c,
          style = Stroke(width = 2.2f),
        )
      }
      // Glossy top lens glint
      drawArc(
        color = Color.White.copy(alpha = 0.65f),
        startAngle = 215f,
        sweepAngle = 90f,
        useCenter = false,
        topLeft = Offset(c.x - r * 0.56f, c.y - r * 0.58f),
        size = Size(r * 1.12f, r * 0.96f),
        style = Stroke(width = 2.4f, cap = StrokeCap.Round),
      )
    }
  }
}
