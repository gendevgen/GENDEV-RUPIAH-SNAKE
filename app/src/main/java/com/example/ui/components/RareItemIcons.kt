package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.rare.RareItemId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun RareItemIcon(
  item: RareItemId,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val c = Offset(size.width / 2f, size.height / 2f)
    val r = minOf(size.width, size.height) * 0.44f
    when (item) {
      RareItemId.GOLDEN_TOILET_KING -> drawGoldenToilet(c, r)
      RareItemId.AYAM_SULTAN -> drawAyamSultan(c, r)
      RareItemId.SENDAL_EMAK -> drawSandal(c, r, golden = false)
      RareItemId.SENDAL_SULTAN_ABADI -> drawSandal(c, r, golden = true)
      RareItemId.RAJA_NGANGGUR -> drawKingCrownIcon(c, r)
      RareItemId.KENTUT_NUKLIR -> drawNuclearCloud(c, r)
      RareItemId.BEBEK_SULTAN -> drawBebekSultan(c, r)
      RareItemId.SARUNG_TINJU_DEWA -> drawDivineGlove(c, r)
      RareItemId.KARPET_SULTAN -> drawMagicCarpet(c, r)
      RareItemId.REMOTE_EMAK -> drawRemoteControl(c, r)
      RareItemId.HELM_ANTI_MALU -> drawShameHelmet(c, r)
      RareItemId.KULKAS_BERJALAN -> drawWalkingFridge(c, r)
      RareItemId.JUBAH_TUYUL -> drawTuyulCloak(c, r)
      RareItemId.MIC_DANGDUT -> drawDangdutMic(c, r)
      RareItemId.JAM_MUNDUR -> drawRewindClock(c, r)
      RareItemId.KARTU_BEBAS_MATI -> drawReviveCard(c, r)
    }
  }
}

fun DrawScope.drawGoldenToilet(c: Offset, r: Float) {
  // Pedestal base
  drawRoundRect(
    brush = Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFB45309))),
    topLeft = Offset(c.x - r * 0.42f, c.y + r * 0.25f),
    size = Size(r * 0.84f, r * 0.56f),
    cornerRadius = CornerRadius(r * 0.16f, r * 0.16f),
  )
  // Tank behind
  drawRoundRect(
    brush = Brush.linearGradient(listOf(Color(0xFFFEF08A), Color(0xFFF59E0B), Color(0xFF92400E))),
    topLeft = Offset(c.x - r * 0.46f, c.y - r * 0.72f),
    size = Size(r * 0.92f, r * 0.72f),
    cornerRadius = CornerRadius(r * 0.16f, r * 0.16f),
  )
  // Bowl seat
  drawOval(
    brush = Brush.radialGradient(listOf(Color(0xFFFFFBEB), Color(0xFFF59E0B), Color(0xFFB45309))),
    topLeft = Offset(c.x - r * 0.62f, c.y - r * 0.16f),
    size = Size(r * 1.24f, r * 0.64f),
  )
  drawOval(
    color = Color(0xFF7DD3FC).copy(alpha = 0.8f),
    topLeft = Offset(c.x - r * 0.36f, c.y - r * 0.02f),
    size = Size(r * 0.72f, r * 0.34f),
  )
  // Mini crown atop tank
  drawMiniCrown(Offset(c.x, c.y - r * 0.74f), r * 0.42f)
}

fun DrawScope.drawAyamSultan(c: Offset, r: Float) {
  // Golden glow halo
  drawCircle(
    brush = Brush.radialGradient(listOf(Color(0xFFFDE047).copy(alpha = 0.35f), Color.Transparent)),
    radius = r * 1.15f,
    center = c,
  )
  // Fluffy white-gold body
  drawCircle(
    brush = Brush.radialGradient(listOf(Color(0xFFFFFFFF), Color(0xFFFDE68A), Color(0xFFF59E0B))),
    radius = r * 0.68f,
    center = Offset(c.x, c.y + r * 0.08f),
  )
  // Red comb
  drawCircle(Color(0xFFEF4444), radius = r * 0.22f, center = Offset(c.x - r * 0.18f, c.y - r * 0.56f))
  drawCircle(Color(0xFFDC2626), radius = r * 0.25f, center = Offset(c.x, c.y - r * 0.62f))
  drawCircle(Color(0xFFEF4444), radius = r * 0.20f, center = Offset(c.x + r * 0.18f, c.y - r * 0.54f))
  // Eyes
  drawCircle(Color(0xFF0F172A), radius = r * 0.11f, center = Offset(c.x - r * 0.22f, c.y - r * 0.06f))
  drawCircle(Color(0xFF0F172A), radius = r * 0.11f, center = Offset(c.x + r * 0.22f, c.y - r * 0.06f))
  drawCircle(Color.White, radius = r * 0.04f, center = Offset(c.x - r * 0.25f, c.y - r * 0.09f))
  drawCircle(Color.White, radius = r * 0.04f, center = Offset(c.x + r * 0.19f, c.y - r * 0.09f))
  // Orange beak
  val beak = Path().apply {
    moveTo(c.x - r * 0.18f, c.y + r * 0.08f)
    lineTo(c.x + r * 0.18f, c.y + r * 0.08f)
    lineTo(c.x, c.y + r * 0.34f)
    close()
  }
  drawPath(beak, color = Color(0xFFF97316))
}

fun DrawScope.drawSandal(c: Offset, r: Float, golden: Boolean) {
  rotate(-24f, pivot = c) {
    val bodyColors = if (golden) {
      listOf(Color(0xFFFEF08A), Color(0xFFF59E0B), Color(0xFFB45309))
    } else {
      listOf(Color(0xFFF87171), Color(0xFFDC2626), Color(0xFF7F1D1D))
    }
    // Sole
    drawRoundRect(
      brush = Brush.verticalGradient(bodyColors),
      topLeft = Offset(c.x - r * 0.44f, c.y - r * 0.85f),
      size = Size(r * 0.88f, r * 1.70f),
      cornerRadius = CornerRadius(r * 0.42f, r * 0.42f),
    )
    // Inner footbed
    drawRoundRect(
      color = if (golden) Color(0xFFFFFBEB).copy(alpha = 0.7f) else Color(0xFFFECACA).copy(alpha = 0.55f),
      topLeft = Offset(c.x - r * 0.32f, c.y - r * 0.68f),
      size = Size(r * 0.64f, r * 1.36f),
      cornerRadius = CornerRadius(r * 0.32f, r * 0.32f),
    )
    // Y-strap
    val strapColor = if (golden) Color(0xFFEF4444) else Color(0xFFFDE047)
    drawLine(strapColor, Offset(c.x, c.y - r * 0.42f), Offset(c.x - r * 0.36f, c.y + r * 0.16f), strokeWidth = r * 0.2f, cap = StrokeCap.Round)
    drawLine(strapColor, Offset(c.x, c.y - r * 0.42f), Offset(c.x + r * 0.36f, c.y + r * 0.16f), strokeWidth = r * 0.2f, cap = StrokeCap.Round)
    drawCircle(Color.White, radius = r * 0.10f, center = Offset(c.x, c.y - r * 0.42f))
  }
}

private fun DrawScope.drawKingCrownIcon(c: Offset, r: Float) {
  drawCircle(
    brush = Brush.radialGradient(listOf(Color(0xFFFDE047).copy(alpha = 0.35f), Color.Transparent)),
    radius = r * 1.15f,
    center = c,
  )
  drawMiniCrown(Offset(c.x, c.y + r * 0.18f), r * 1.05f)
  // Cool shades beneath crown
  drawRoundRect(Color(0xFF0F172A), Offset(c.x - r * 0.56f, c.y + r * 0.22f), Size(r * 0.48f, r * 0.26f), CornerRadius(r * 0.08f, r * 0.08f))
  drawRoundRect(Color(0xFF0F172A), Offset(c.x + r * 0.08f, c.y + r * 0.22f), Size(r * 0.48f, r * 0.26f), CornerRadius(r * 0.08f, r * 0.08f))
  drawLine(Color(0xFFFDE047), Offset(c.x - r * 0.08f, c.y + r * 0.32f), Offset(c.x + r * 0.08f, c.y + r * 0.32f), strokeWidth = r * 0.08f)
}

private fun DrawScope.drawNuclearCloud(c: Offset, r: Float) {
  // Stem
  drawRoundRect(
    brush = Brush.verticalGradient(listOf(Color(0xFFA3E635), Color(0xFF4D7C0F))),
    topLeft = Offset(c.x - r * 0.24f, c.y - r * 0.05f),
    size = Size(r * 0.48f, r * 0.85f),
    cornerRadius = CornerRadius(r * 0.12f, r * 0.12f),
  )
  // Mushroom cap
  drawCircle(Color(0xFF84CC16), radius = r * 0.46f, center = Offset(c.x - r * 0.34f, c.y - r * 0.18f))
  drawCircle(Color(0xFF84CC16), radius = r * 0.46f, center = Offset(c.x + r * 0.34f, c.y - r * 0.18f))
  drawCircle(
    brush = Brush.radialGradient(listOf(Color(0xFFFEF08A), Color(0xFFA3E635), Color(0xFF3F6212))),
    radius = r * 0.56f,
    center = Offset(c.x, c.y - r * 0.34f),
  )
}

fun DrawScope.drawBebekSultan(c: Offset, r: Float) {
  drawOval(
    brush = Brush.radialGradient(listOf(Color(0xFFFEF08A), Color(0xFFFACC15), Color(0xFFD97706))),
    topLeft = Offset(c.x - r * 0.64f, c.y - r * 0.04f),
    size = Size(r * 1.28f, r * 0.78f),
  )
  drawCircle(
    brush = Brush.radialGradient(listOf(Color(0xFFFEF08A), Color(0xFFFACC15))),
    radius = r * 0.42f,
    center = Offset(c.x + r * 0.18f, c.y - r * 0.26f),
  )
  drawOval(Color(0xFFF97316), Offset(c.x + r * 0.44f, c.y - r * 0.30f), Size(r * 0.38f, r * 0.20f))
  drawCircle(Color(0xFF0F172A), radius = r * 0.08f, center = Offset(c.x + r * 0.32f, c.y - r * 0.36f))
  drawMiniCrown(Offset(c.x + r * 0.16f, c.y - r * 0.62f), r * 0.38f)
}

private fun DrawScope.drawDivineGlove(c: Offset, r: Float) {
  drawCircle(
    brush = Brush.radialGradient(listOf(Color(0xFFFDE047).copy(alpha = 0.5f), Color.Transparent)),
    radius = r * 1.2f,
    center = c,
  )
  drawRoundRect(
    brush = Brush.radialGradient(listOf(Color(0xFFFCA5A5), Color(0xFFDC2626), Color(0xFF7F1D1D))),
    topLeft = Offset(c.x - r * 0.58f, c.y - r * 0.62f),
    size = Size(r * 1.16f, r * 0.96f),
    cornerRadius = CornerRadius(r * 0.38f, r * 0.38f),
  )
  drawRoundRect(
    brush = Brush.linearGradient(listOf(Color(0xFFFEF08A), Color(0xFFF59E0B))),
    topLeft = Offset(c.x - r * 0.42f, c.y + r * 0.28f),
    size = Size(r * 0.84f, r * 0.40f),
    cornerRadius = CornerRadius(r * 0.12f, r * 0.12f),
  )
  drawCircle(Color.White.copy(alpha = 0.4f), radius = r * 0.16f, center = Offset(c.x - r * 0.22f, c.y - r * 0.30f))
}

fun DrawScope.drawMagicCarpet(c: Offset, r: Float) {
  rotate(-12f, pivot = c) {
    drawRoundRect(
      brush = Brush.linearGradient(listOf(Color(0xFF9333EA), Color(0xFF6B21A8), Color(0xFF4C1D95))),
      topLeft = Offset(c.x - r * 0.84f, c.y - r * 0.46f),
      size = Size(r * 1.68f, r * 0.92f),
      cornerRadius = CornerRadius(r * 0.14f, r * 0.14f),
    )
    drawRoundRect(
      color = Color(0xFFFBBF24),
      topLeft = Offset(c.x - r * 0.68f, c.y - r * 0.32f),
      size = Size(r * 1.36f, r * 0.64f),
      cornerRadius = CornerRadius(r * 0.08f, r * 0.08f),
      style = Stroke(width = r * 0.11f),
    )
    // Gold diamond center
    val dm = Path().apply {
      moveTo(c.x, c.y - r * 0.24f)
      lineTo(c.x + r * 0.28f, c.y)
      lineTo(c.x, c.y + r * 0.24f)
      lineTo(c.x - r * 0.28f, c.y)
      close()
    }
    drawPath(dm, color = Color(0xFFFDE047))
  }
}

private fun DrawScope.drawRemoteControl(c: Offset, r: Float) {
  drawRoundRect(
    brush = Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF0F172A))),
    topLeft = Offset(c.x - r * 0.42f, c.y - r * 0.78f),
    size = Size(r * 0.84f, r * 1.56f),
    cornerRadius = CornerRadius(r * 0.2f, r * 0.2f),
  )
  // Big red PAUSE/POWER button
  drawCircle(Color(0xFFEF4444), radius = r * 0.22f, center = Offset(c.x, c.y - r * 0.36f))
  drawRect(Color.White, Offset(c.x - r * 0.08f, c.y - r * 0.46f), Size(r * 0.06f, r * 0.20f))
  drawRect(Color.White, Offset(c.x + r * 0.02f, c.y - r * 0.46f), Size(r * 0.06f, r * 0.20f))
  // Signal arcs
  drawArc(
    color = Color(0xFF67E8F9),
    startAngle = -140f,
    sweepAngle = 100f,
    useCenter = false,
    topLeft = Offset(c.x - r * 0.44f, c.y - r * 1.05f),
    size = Size(r * 0.88f, r * 0.48f),
    style = Stroke(width = r * 0.1f, cap = StrokeCap.Round),
  )
  // Keypad dots
  for (row in 0..1) for (col in 0..1) {
    drawCircle(
      Color(0xFF38BDF8),
      radius = r * 0.09f,
      center = Offset(c.x + (col - 0.5f) * r * 0.36f, c.y + r * (0.14f + row * 0.28f)),
    )
  }
}

fun DrawScope.drawShameHelmet(c: Offset, r: Float) {
  // Cute dome helmet with blush cheeks
  drawArc(
    brush = Brush.radialGradient(listOf(Color(0xFFFDA4AF), Color(0xFFE11D48))),
    startAngle = 180f,
    sweepAngle = 180f,
    useCenter = true,
    topLeft = Offset(c.x - r * 0.72f, c.y - r * 0.54f),
    size = Size(r * 1.44f, r * 1.44f),
  )
  drawRoundRect(
    color = Color(0xFF1E293B),
    topLeft = Offset(c.x - r * 0.60f, c.y + r * 0.04f),
    size = Size(r * 1.20f, r * 0.30f),
    cornerRadius = CornerRadius(r * 0.12f, r * 0.12f),
  )
  // Shy blush ovals
  drawCircle(Color(0xFFFECDD3), radius = r * 0.14f, center = Offset(c.x - r * 0.34f, c.y + r * 0.42f))
  drawCircle(Color(0xFFFECDD3), radius = r * 0.14f, center = Offset(c.x + r * 0.34f, c.y + r * 0.42f))
}

private fun DrawScope.drawWalkingFridge(c: Offset, r: Float) {
  drawRoundRect(
    brush = Brush.linearGradient(listOf(Color(0xFFE0F2FE), Color(0xFF38BDF8), Color(0xFF0284C7))),
    topLeft = Offset(c.x - r * 0.54f, c.y - r * 0.80f),
    size = Size(r * 1.08f, r * 1.46f),
    cornerRadius = CornerRadius(r * 0.16f, r * 0.16f),
  )
  drawLine(Color(0xFF0369A1), Offset(c.x - r * 0.52f, c.y - r * 0.14f), Offset(c.x + r * 0.52f, c.y - r * 0.14f), strokeWidth = r * 0.09f)
  drawLine(Color.White, Offset(c.x + r * 0.28f, c.y - r * 0.56f), Offset(c.x + r * 0.28f, c.y - r * 0.30f), strokeWidth = r * 0.11f, cap = StrokeCap.Round)
  drawLine(Color.White, Offset(c.x + r * 0.28f, c.y + r * 0.08f), Offset(c.x + r * 0.28f, c.y + r * 0.42f), strokeWidth = r * 0.11f, cap = StrokeCap.Round)
  // Cute running legs
  drawLine(Color(0xFF0F172A), Offset(c.x - r * 0.26f, c.y + r * 0.66f), Offset(c.x - r * 0.38f, c.y + r * 0.88f), strokeWidth = r * 0.12f, cap = StrokeCap.Round)
  drawLine(Color(0xFF0F172A), Offset(c.x + r * 0.26f, c.y + r * 0.66f), Offset(c.x + r * 0.38f, c.y + r * 0.88f), strokeWidth = r * 0.12f, cap = StrokeCap.Round)
}

private fun DrawScope.drawTuyulCloak(c: Offset, r: Float) {
  val cloak = Path().apply {
    moveTo(c.x, c.y - r * 0.82f)
    lineTo(c.x + r * 0.68f, c.y + r * 0.72f)
    lineTo(c.x + r * 0.22f, c.y + r * 0.52f)
    lineTo(c.x, c.y + r * 0.76f)
    lineTo(c.x - r * 0.22f, c.y + r * 0.52f)
    lineTo(c.x - r * 0.68f, c.y + r * 0.72f)
    close()
  }
  drawPath(
    cloak,
    brush = Brush.verticalGradient(listOf(Color(0xFFA78BFA), Color(0xFF5B21B6), Color(0xFF1E1B4B).copy(alpha = 0.85f))),
  )
  // Glowing sneaky eyes inside hood
  drawCircle(Color(0xFFA7F3D0), radius = r * 0.10f, center = Offset(c.x - r * 0.18f, c.y - r * 0.14f))
  drawCircle(Color(0xFFA7F3D0), radius = r * 0.10f, center = Offset(c.x + r * 0.18f, c.y - r * 0.14f))
}

private fun DrawScope.drawDangdutMic(c: Offset, r: Float) {
  rotate(32f, pivot = c) {
    drawRoundRect(
      brush = Brush.verticalGradient(listOf(Color(0xFFCBD5E1), Color(0xFF334155))),
      topLeft = Offset(c.x - r * 0.16f, c.y - r * 0.08f),
      size = Size(r * 0.32f, r * 0.90f),
      cornerRadius = CornerRadius(r * 0.12f, r * 0.12f),
    )
    drawCircle(
      brush = Brush.radialGradient(listOf(Color(0xFFFDE047), Color(0xFFEC4899), Color(0xFF831843))),
      radius = r * 0.42f,
      center = Offset(c.x, c.y - r * 0.34f),
    )
    drawLine(Color.White.copy(alpha = 0.55f), Offset(c.x - r * 0.34f, c.y - r * 0.34f), Offset(c.x + r * 0.34f, c.y - r * 0.34f), strokeWidth = r * 0.08f)
  }
}

private fun DrawScope.drawRewindClock(c: Offset, r: Float) {
  drawCircle(
    brush = Brush.radialGradient(listOf(Color(0xFFE0F2FE), Color(0xFF0EA5E9))),
    radius = r * 0.72f,
    center = c,
  )
  drawCircle(
    color = Color(0xFFF59E0B),
    radius = r * 0.72f,
    center = c,
    style = Stroke(width = r * 0.16f),
  )
  drawLine(Color(0xFF0F172A), c, Offset(c.x, c.y - r * 0.42f), strokeWidth = r * 0.12f, cap = StrokeCap.Round)
  drawLine(Color(0xFF0F172A), c, Offset(c.x - r * 0.34f, c.y + r * 0.14f), strokeWidth = r * 0.12f, cap = StrokeCap.Round)
  // Rewind arc
  drawArc(
    color = Color(0xFFFEF08A),
    startAngle = 190f,
    sweepAngle = 150f,
    useCenter = false,
    topLeft = Offset(c.x - r * 0.96f, c.y - r * 0.96f),
    size = Size(r * 1.92f, r * 1.92f),
    style = Stroke(width = r * 0.12f, cap = StrokeCap.Round),
  )
}

private fun DrawScope.drawReviveCard(c: Offset, r: Float) {
  rotate(-8f, pivot = c) {
    drawRoundRect(
      brush = Brush.linearGradient(listOf(Color(0xFFFEF08A), Color(0xFFF59E0B), Color(0xFFEF4444))),
      topLeft = Offset(c.x - r * 0.62f, c.y - r * 0.80f),
      size = Size(r * 1.24f, r * 1.60f),
      cornerRadius = CornerRadius(r * 0.18f, r * 0.18f),
    )
    drawRoundRect(
      color = Color(0xFFFFFBEB),
      topLeft = Offset(c.x - r * 0.48f, c.y - r * 0.64f),
      size = Size(r * 0.96f, r * 1.28f),
      cornerRadius = CornerRadius(r * 0.12f, r * 0.12f),
    )
    // Shield heart emblem
    drawCircle(Color(0xFFEF4444), radius = r * 0.24f, center = Offset(c.x, c.y - r * 0.08f))
    drawMiniCrown(Offset(c.x, c.y - r * 0.36f), r * 0.32f)
  }
}

private fun DrawScope.drawMiniCrown(baseCenter: Offset, width: Float) {
  val hw = width / 2f
  val h = width * 0.62f
  val path = Path().apply {
    moveTo(baseCenter.x - hw, baseCenter.y)
    lineTo(baseCenter.x - hw * 1.05f, baseCenter.y - h * 0.8f)
    lineTo(baseCenter.x - hw * 0.38f, baseCenter.y - h * 0.35f)
    lineTo(baseCenter.x, baseCenter.y - h * 1.05f)
    lineTo(baseCenter.x + hw * 0.38f, baseCenter.y - h * 0.35f)
    lineTo(baseCenter.x + hw * 1.05f, baseCenter.y - h * 0.8f)
    lineTo(baseCenter.x + hw, baseCenter.y)
    close()
  }
  drawPath(path, brush = Brush.verticalGradient(listOf(Color(0xFFFEF08A), Color(0xFFF59E0B))))
  drawPath(path, color = Color(0xFF92400E), style = Stroke(width = 1.8f))
}

@Composable
fun RareSkillHudButton(
  item: RareItemId,
  cooldownSec: Float,
  activeSec: Float,
  reviveArmed: Boolean,
  reviveUsed: Boolean,
  buttonSize: Dp = 62.dp,
  onActivate: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val rarityCol = Color(item.rarity.badgeHex)
  val ready = if (item.isPassiveOncePerMatch) reviveArmed && !reviveUsed else cooldownSec <= 0f
  val active = activeSec > 0f
  val sweep = if (item.cooldownSec > 0f && cooldownSec > 0f) {
    (1f - (cooldownSec / item.cooldownSec)).coerceIn(0f, 1f) * 360f
  } else 360f

  Box(
    modifier = modifier
      .size(buttonSize)
      .clip(CircleShape)
      .testTag("rare_skill_button")
      .clickable(enabled = !item.isPassiveOncePerMatch || reviveArmed) { onActivate() },
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val c = Offset(size.width / 2f, size.height / 2f)
      val r = size.minDimension / 2f
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            if (active) Color(item.accentHex).copy(alpha = 0.6f)
            else if (ready) rarityCol.copy(alpha = 0.42f)
            else Color(0xFF0F172A).copy(alpha = 0.85f),
            Color(0xFF061526),
          ),
        ),
        radius = r * 0.96f,
        center = c,
      )
      drawArc(
        color = if (active) Color(0xFFFDE047) else rarityCol.copy(alpha = if (ready) 1f else 0.35f),
        startAngle = -90f,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = Offset(3f, 3f),
        size = Size(size.width - 6f, size.height - 6f),
        style = Stroke(width = if (active) 5f else 3.5f, cap = StrokeCap.Round),
      )
    }

    RareItemIcon(
      item = item,
      modifier = Modifier.size(buttonSize * 0.56f),
    )

    if (!ready) {
      val label = if (item.isPassiveOncePerMatch) "HABIS" else "${cooldownSec.roundToInt()}s"
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
        color = Color.White,
      )
    }
  }
}

@Composable
fun RareSkillPreviewCanvas(
  item: RareItemId,
  modifier: Modifier = Modifier,
) {
  val infinite = rememberInfiniteTransition(label = "rare_preview")
  val phase by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
    label = "phase",
  )

  Canvas(modifier = modifier) {
    val c = Offset(size.width / 2f, size.height / 2f)
    val r = minOf(size.width, size.height) * 0.34f
    val rarityColor = Color(item.rarity.badgeHex)

    // Rotating rarity aura rays
    for (i in 0 until 8) {
      val a = (phase * 360f) + i * 45f
      val rad = a * PI.toFloat() / 180f
      drawLine(
        color = rarityColor.copy(alpha = 0.25f),
        start = c,
        end = Offset(c.x + cos(rad) * r * 1.9f, c.y + sin(rad) * r * 1.9f),
        strokeWidth = 6f,
        cap = StrokeCap.Round,
      )
    }

    // Pulsing glow orb
    val pulse = 1f + sin(phase * 2f * PI.toFloat()) * 0.1f
    drawCircle(
      brush = Brush.radialGradient(
        listOf(Color(item.accentHex).copy(alpha = 0.45f), rarityColor.copy(alpha = 0.16f), Color.Transparent),
      ),
      radius = r * 1.65f * pulse,
      center = c,
    )

    // Orbiting comic sparkles
    for (i in 0 until 5) {
      val a = (phase * 2f * PI.toFloat()) + i * (2f * PI.toFloat() / 5f)
      val ox = c.x + cos(a) * r * 1.35f
      val oy = c.y + sin(a) * r * 0.9f
      drawCircle(Color(0xFFFDE047), radius = 4f + (i % 2) * 2f, center = Offset(ox, oy))
    }

    // Animated floating rare icon
    val bobY = sin(phase * 2f * PI.toFloat()) * 10f
    val ic = Offset(c.x, c.y + bobY)
    when (item) {
      RareItemId.GOLDEN_TOILET_KING -> drawGoldenToilet(ic, r)
      RareItemId.AYAM_SULTAN -> drawAyamSultan(ic, r)
      RareItemId.SENDAL_EMAK -> drawSandal(ic, r, golden = false)
      RareItemId.SENDAL_SULTAN_ABADI -> drawSandal(ic, r, golden = true)
      RareItemId.RAJA_NGANGGUR -> drawKingCrownIcon(ic, r)
      RareItemId.KENTUT_NUKLIR -> drawNuclearCloud(ic, r)
      RareItemId.BEBEK_SULTAN -> drawBebekSultan(ic, r)
      RareItemId.SARUNG_TINJU_DEWA -> drawDivineGlove(ic, r)
      RareItemId.KARPET_SULTAN -> drawMagicCarpet(ic, r)
      RareItemId.REMOTE_EMAK -> drawRemoteControl(ic, r)
      RareItemId.HELM_ANTI_MALU -> drawShameHelmet(ic, r)
      RareItemId.KULKAS_BERJALAN -> drawWalkingFridge(ic, r)
      RareItemId.JUBAH_TUYUL -> drawTuyulCloak(ic, r)
      RareItemId.MIC_DANGDUT -> drawDangdutMic(ic, r)
      RareItemId.JAM_MUNDUR -> drawRewindClock(ic, r)
      RareItemId.KARTU_BEBAS_MATI -> drawReviveCard(ic, r)
    }
  }
}
