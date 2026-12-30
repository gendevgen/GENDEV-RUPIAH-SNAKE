package com.example.ui.render

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.graphics.nativeCanvas
import com.example.game.engine.ArenaHazard
import com.example.game.engine.GameEngine
import com.example.game.engine.HazardType
import com.example.game.engine.RupiahFood
import com.example.game.engine.SnakeEntity
import com.example.game.model.ArenaEventType
import com.example.game.model.GameCatalog
import com.example.game.model.GraphicsQuality
import com.example.game.rare.RareArenaObject
import com.example.game.rare.RareHazardKind
import com.example.game.rare.SnakeExpression
import com.example.ui.components.drawAyamSultan
import com.example.ui.components.drawBebekSultan
import com.example.ui.components.drawGoldenToilet
import com.example.ui.components.drawMagicCarpet
import com.example.ui.components.drawSandal
import com.example.ui.components.drawSculptedBananaPeel
import com.example.ui.components.drawShameHelmet
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun ArenaCanvas(
  engine: GameEngine,
  frameTick: Long,
  quality: GraphicsQuality,
  modifier: Modifier = Modifier,
) {
  val labelPaint = remember {
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = android.graphics.Color.WHITE
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
  }
  val notePaint = remember {
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
  }

  Canvas(modifier = modifier.fillMaxSize()) {
    // Reading frameTick triggers smooth per-frame redraw
    val tick = frameTick
    if (tick < 0L) return@Canvas

    val vw = size.width
    val vh = size.height
    val cx = vw / 2f
    val cy = vh / 2f

    // Aspect-aware camera zoom so both Portrait and Landscape give fair tactical FOV!
    val camX = engine.player.headX
    val camY = engine.player.headY
    val baseZoom = (minOf(vw, vh) / 860f).coerceIn(0.68f, 1.18f)
    val zoom = baseZoom * (if (engine.mode.arenaRadius > 1700f) 0.90f else 1.0f)

    // Background deep twilight gradient
    drawRect(
      brush = Brush.radialGradient(
        colors = listOf(Color(0xFF0E3558), Color(0xFF061B30)),
        center = Offset(cx, cy),
        radius = maxOf(vw, vh) * 0.72f,
      ),
    )

    // Subtle scrolled arena dot grid (spatial speed sense!)
    val gridStep = 90f * zoom
    val startX = ((-camX * zoom + cx) % gridStep) - gridStep
    val startY = ((-camY * zoom + cy) % gridStep) - gridStep
    val dotColor = Color(0xFF1E527D).copy(alpha = 0.42f)
    var gx = startX
    while (gx < vw + gridStep) {
      var gy = startY
      while (gy < vh + gridStep) {
        drawCircle(color = dotColor, radius = 2.6f, center = Offset(gx, gy))
        gy += gridStep
      }
      gx += gridStep
    }

    fun toScreen(wx: Float, wy: Float): Offset =
      Offset(cx + (wx - camX) * zoom, cy + (wy - camY) * zoom)

    val arenaScreenCenter = toScreen(0f, 0f)

    // Arena outer boundary wall
    drawCircle(
      color = Color(0xFF0A2742).copy(alpha = 0.35f),
      radius = engine.arenaRadius * zoom,
      center = arenaScreenCenter,
    )
    drawCircle(
      color = Color(0xFFFB7185),
      radius = engine.arenaRadius * zoom,
      center = arenaScreenCenter,
      style = Stroke(width = 14f * zoom),
    )
    drawCircle(
      color = Color(0xFFFDE047).copy(alpha = 0.55f),
      radius = (engine.arenaRadius - 12f) * zoom,
      center = arenaScreenCenter,
      style = Stroke(width = 3f * zoom),
    )

    // Shrinking danger zone ring (Survival or Danger Zone event)
    if (engine.dangerRadius < engine.arenaRadius - 8f) {
      val pulse = 0.45f + 0.25f * sin(engine.elapsedSec * 5f)
      drawCircle(
        color = Color(0xFFEF4444).copy(alpha = pulse),
        radius = engine.dangerRadius * zoom,
        center = arenaScreenCenter,
        style = Stroke(width = 8f * zoom),
      )
    }

    // Active Money Rain spotlight
    engine.activeEvent?.let { ev ->
      if (ev.type == ArenaEventType.MONEY_RAIN) {
        val pos = toScreen(ev.x, ev.y)
        val pulse = 0.16f + 0.08f * sin(ev.pulsePhase)
        drawCircle(
          color = Color(0xFF10B981).copy(alpha = pulse),
          radius = ev.radius * zoom,
          center = pos,
        )
        drawCircle(
          color = Color(0xFF34D399).copy(alpha = 0.65f),
          radius = ev.radius * zoom,
          center = pos,
          style = Stroke(width = 4f),
        )
      }
    }

    // Draw stylized Rupiah banknotes (with viewport culling)
    val cullDist = maxOf(vw, vh) * 0.68f / zoom
    for (food in engine.foods) {
      if (kotlin.math.abs(food.x - camX) > cullDist || kotlin.math.abs(food.y - camY) > cullDist) continue
      val pos = toScreen(food.x, food.y)
      drawRupiahBill(food, pos, zoom, quality.drawGlow, notePaint)
    }

    // Draw hazards & treasures
    for (hz in engine.hazards) {
      if (kotlin.math.abs(hz.x - camX) > cullDist + hz.radius || kotlin.math.abs(hz.y - camY) > cullDist + hz.radius) continue
      val pos = toScreen(hz.x, hz.y)
      drawHazard(hz, pos, zoom, engine.elapsedSec, notePaint)
    }

    // Draw insane rare item objects (Golden Toilet, Ayam Sultan, Homing Sandal, Waves, Beams)
    for (ro in engine.rareObjects) {
      if (ro.kind != RareHazardKind.REMOTE_BEAM &&
        (kotlin.math.abs(ro.x - camX) > cullDist + ro.radius || kotlin.math.abs(ro.y - camY) > cullDist + ro.radius)
      ) continue
      drawRareArenaObject(ro, engine, ::toScreen, zoom, engine.elapsedSec, notePaint)
    }

    // Draw snakes (draw player on top for clarity!)
    for (snake in engine.snakes) {
      if (!snake.alive || snake.isPlayer) continue
      drawSnake(snake, ::toScreen, zoom, engine.elapsedSec, quality, labelPaint)
    }
    if (engine.player.alive) {
      drawSnake(engine.player, ::toScreen, zoom, engine.elapsedSec, quality, labelPaint)
    }

    // Draw particles
    for (p in engine.particlePool.items) {
      if (!p.active) continue
      val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
      val pos = toScreen(p.x, p.y)
      drawCircle(
        color = Color(p.colorHex).copy(alpha = alpha),
        radius = p.size * zoom * (0.5f + alpha * 0.5f),
        center = pos,
      )
    }

    // Draw floating texts
    for (ft in engine.floatingTextPool.items) {
      if (!ft.active) continue
      val alpha = ((ft.life / ft.maxLife).coerceIn(0f, 1f) * 255).toInt()
      val pos = toScreen(ft.x, ft.y)
      labelPaint.textSize = 26f * ft.scale * zoom
      labelPaint.color = android.graphics.Color.argb(alpha, 0, 0, 0)
      drawContext.canvas.nativeCanvas.drawText(ft.text, pos.x + 2f, pos.y + 2f, labelPaint)
      val c = ft.colorHex.toInt()
      labelPaint.color = android.graphics.Color.argb(
        alpha,
        (c shr 16) and 0xFF,
        (c shr 8) and 0xFF,
        c and 0xFF,
      )
      drawContext.canvas.nativeCanvas.drawText(ft.text, pos.x, pos.y, labelPaint)
    }

    // Subtle danger-zone edge warning pulse if player is outside safe circle
    if (engine.player.alive && hypot(engine.player.headX, engine.player.headY) > engine.dangerRadius) {
      val warnAlpha = 0.14f + 0.12f * sin(engine.elapsedSec * 9f)
      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(Color.Transparent, Color(0xFFEF4444).copy(alpha = warnAlpha)),
          center = Offset(cx, cy),
          radius = maxOf(vw, vh) * 0.65f,
        ),
      )
    }
  }
}

private fun DrawScope.drawRupiahBill(
  food: RupiahFood,
  center: Offset,
  zoom: Float,
  drawGlow: Boolean,
  paint: Paint,
) {
  val d = food.denomination
  val bob = sin(food.phase) * 3.5f * zoom
  val w = d.width * zoom
  val h = d.height * zoom
  val pos = Offset(center.x, center.y + bob)

  if (drawGlow && d.isRare) {
    val pulse = 0.22f + 0.14f * sin(food.phase * 1.8f)
    drawCircle(
      color = Color(d.secondaryHex).copy(alpha = pulse),
      radius = w * 0.92f,
      center = pos,
    )
  }

  rotate(degrees = Math.toDegrees(food.rotation.toDouble()).toFloat(), pivot = pos) {
    // Drop shadow
    drawRoundRect(
      color = Color.Black.copy(alpha = 0.28f),
      topLeft = Offset(pos.x - w / 2f + 2f, pos.y - h / 2f + 3f),
      size = Size(w, h),
      cornerRadius = CornerRadius(4f * zoom, 4f * zoom),
    )
    // Main stylized note paper
    drawRoundRect(
      color = Color(d.primaryHex),
      topLeft = Offset(pos.x - w / 2f, pos.y - h / 2f),
      size = Size(w, h),
      cornerRadius = CornerRadius(4f * zoom, 4f * zoom),
    )
    // Inner cream/highlight frame
    drawRoundRect(
      color = Color(d.secondaryHex),
      topLeft = Offset(pos.x - w * 0.42f, pos.y - h * 0.36f),
      size = Size(w * 0.84f, h * 0.72f),
      cornerRadius = CornerRadius(3f * zoom, 3f * zoom),
    )
    // Center ornamental band
    drawRoundRect(
      color = Color(d.primaryHex),
      topLeft = Offset(pos.x - w * 0.26f, pos.y - h * 0.36f),
      size = Size(w * 0.52f, h * 0.72f),
      cornerRadius = CornerRadius(2f * zoom, 2f * zoom),
    )
    // Cartoon seal circles
    drawCircle(color = Color(d.accentHex).copy(alpha = 0.7f), radius = h * 0.15f, center = Offset(pos.x - w * 0.34f, pos.y))
    drawCircle(color = Color(d.accentHex).copy(alpha = 0.7f), radius = h * 0.15f, center = Offset(pos.x + w * 0.34f, pos.y))

    // Denomination label ("5K" .. "100K")
    paint.textSize = (h * 0.58f).coerceAtLeast(10f)
    paint.color = android.graphics.Color.WHITE
    val yText = pos.y - (paint.descent() + paint.ascent()) / 2f
    drawContext.canvas.nativeCanvas.drawText(d.shortLabel, pos.x, yText, paint)
  }

  // Sparkling star for rare 50K & 100K notes
  if (d.isRare) {
    val sp = (sin(food.phase * 2.5f) * 0.5f + 0.5f) * 4.5f * zoom
    val sx = pos.x + w * 0.38f
    val sy = pos.y - h * 0.44f
    drawLine(Color(0xFFFDE047), Offset(sx - sp, sy), Offset(sx + sp, sy), strokeWidth = 2f)
    drawLine(Color(0xFFFDE047), Offset(sx, sy - sp), Offset(sx, sy + sp), strokeWidth = 2f)
  }
}

private fun DrawScope.drawHazard(
  hz: ArenaHazard,
  pos: Offset,
  zoom: Float,
  elapsed: Float,
  paint: Paint,
) {
  val r = hz.radius * zoom
  when (hz.type) {
    HazardType.BANANA_PEEL -> {
      val pulse = 0.25f + 0.14f * sin(elapsed * 5f + hz.id)
      // Subtle caution ring beneath the sculpted banana peel
      drawCircle(
        color = Color(0xFFFACC15).copy(alpha = pulse),
        radius = r * 1.18f,
        center = pos,
        style = Stroke(width = 2.6f * zoom),
      )
      drawSculptedBananaPeel(pos, r * 1.05f)
    }
    HazardType.FART_CLOUD -> {
      val a = (hz.life / hz.maxLife).coerceIn(0f, 1f) * 0.56f
      val wobble = sin(elapsed * 5f + hz.id) * 6f * zoom
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFFA3E635).copy(alpha = a), Color(0xFF4D7C0F).copy(alpha = a * 0.55f), Color.Transparent),
          center = pos,
          radius = r * 1.15f,
        ),
        radius = r * 1.15f,
        center = pos,
      )
      drawCircle(color = Color(0xFFBEF264).copy(alpha = a * 0.55f), radius = r * 0.52f, center = Offset(pos.x + wobble, pos.y - wobble * 0.5f))
      drawCircle(color = Color(0xFF65A30D).copy(alpha = a * 0.45f), radius = r * 0.42f, center = Offset(pos.x - wobble, pos.y + wobble * 0.4f))
    }
    HazardType.BLACK_HOLE -> {
      val spin = elapsed * 240f
      rotate(spin, pivot = pos) {
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0xFF020617), Color(0xFF4F46E5), Color(0xFFA855F7).copy(alpha = 0f)),
            center = pos,
            radius = r * 2.2f,
          ),
          radius = r * 2.2f,
          center = pos,
        )
        drawArc(
          color = Color(0xFFC084FC),
          startAngle = 0f,
          sweepAngle = 140f,
          useCenter = false,
          topLeft = Offset(pos.x - r, pos.y - r),
          size = Size(r * 2f, r * 2f),
          style = Stroke(width = 5f * zoom, cap = StrokeCap.Round),
        )
      }
      drawCircle(color = Color.Black, radius = r * 0.52f, center = pos)
    }
    HazardType.DRAGON_FLAME -> {
      val a = (hz.life / hz.maxLife).coerceIn(0f, 1f)
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFFFEF08A).copy(alpha = a), Color(0xFFF97316).copy(alpha = a * 0.85f), Color(0xFFEF4444).copy(alpha = 0f)),
          center = pos,
          radius = r * 1.1f,
        ),
        radius = r * 1.1f,
        center = pos,
      )
    }
    HazardType.GOLDEN_CHEST -> {
      val pulse = 1f + sin(elapsed * 6f) * 0.08f
      drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFFDE047).copy(alpha = 0.42f), Color.Transparent)),
        radius = r * 2.1f * pulse,
        center = pos,
      )
      drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFB45309), Color(0xFF78350F))),
        topLeft = Offset(pos.x - r * 0.88f, pos.y - r * 0.66f),
        size = Size(r * 1.76f, r * 1.32f),
        cornerRadius = CornerRadius(7f * zoom, 7f * zoom),
      )
      drawLine(Color(0xFFFBBF24), Offset(pos.x - r * 0.86f, pos.y - r * 0.05f), Offset(pos.x + r * 0.86f, pos.y - r * 0.05f), strokeWidth = 4f * zoom)
      drawRoundRect(
        brush = Brush.linearGradient(listOf(Color(0xFFFEF08A), Color(0xFFF59E0B), Color(0xFFB45309))),
        topLeft = Offset(pos.x - r * 0.88f, pos.y - r * 0.66f),
        size = Size(r * 1.76f, r * 1.32f),
        cornerRadius = CornerRadius(7f * zoom, 7f * zoom),
        style = Stroke(width = 4.2f * zoom),
      )
      drawRoundRect(
        color = Color(0xFFFEF08A),
        topLeft = Offset(pos.x - 6.5f * zoom, pos.y - 7.5f * zoom),
        size = Size(13f * zoom, 15f * zoom),
        cornerRadius = CornerRadius(3f * zoom, 3f * zoom),
      )
      drawCircle(Color(0xFF78350F), radius = 2.6f * zoom, center = Offset(pos.x, pos.y))
    }
    HazardType.METEOR_MARKER -> {
      val prog = 1f - (hz.life / hz.maxLife).coerceIn(0f, 1f)
      drawCircle(
        color = Color(0xFFA855F7).copy(alpha = 0.22f + prog * 0.25f),
        radius = r * (1f - prog * 0.35f),
        center = pos,
      )
      drawCircle(
        color = Color(0xFFFDE047),
        radius = r,
        center = pos,
        style = Stroke(width = 5f * zoom),
      )
      paint.textSize = 22f * zoom
      paint.color = android.graphics.Color.YELLOW
      drawContext.canvas.nativeCanvas.drawText("!", pos.x, pos.y + 8f * zoom, paint)
    }
  }
}

private fun DrawScope.drawSnake(
  snake: SnakeEntity,
  toScreen: (Float, Float) -> Offset,
  zoom: Float,
  elapsed: Float,
  quality: GraphicsQuality,
  labelPaint: Paint,
) {
  val alpha = when {
    snake.isInvisible() -> if (snake.isPlayer) 0.34f else 0.14f
    snake.isGhost() -> 0.48f
    else -> 1f
  }
  val rainbowMode = snake.hasRainbow()
  val bodyColor = Color(snake.bodyHex).copy(alpha = alpha)
  val stripeColor = Color(snake.stripeHex).copy(alpha = alpha)
  val headColor = Color(snake.headHex).copy(alpha = alpha)

  // Draw Pet companion floating alongside player head
  if (snake.isPlayer && snake.petId != "none") {
    val pet = GameCatalog.petById(snake.petId)
    val perp = snake.angle + (PI / 2.0).toFloat()
    val bob = sin(elapsed * 5f) * 4f
    val petPos = toScreen(
      snake.headX + cos(perp) * 34f - cos(snake.angle) * 14f,
      snake.headY + sin(perp) * 34f - sin(snake.angle) * 14f + bob,
    )
    drawCircle(color = Color(pet.bodyHex), radius = 10f * zoom, center = petPos)
    drawCircle(color = Color(pet.earHex), radius = 4f * zoom, center = Offset(petPos.x - 5f * zoom, petPos.y - 8f * zoom))
    drawCircle(color = Color(pet.earHex), radius = 4f * zoom, center = Offset(petPos.x + 5f * zoom, petPos.y - 8f * zoom))
    drawCircle(color = Color.Black, radius = 1.8f * zoom, center = Offset(petPos.x + 3f * zoom, petPos.y - 1f * zoom))
  }

  // Draw segments from tail to head
  for (i in snake.segments.lastIndex downTo 1) {
    val seg = snake.segments[i]
    val p = toScreen(seg.x, seg.y)
    val taper = if (i > snake.segments.size - 5) {
      0.58f + ((snake.segments.size - i).toFloat() / 5f) * 0.42f
    } else 1f
    val r = snake.bodyRadius * taper * zoom
    val segColor = when {
      rainbowMode -> Color.hsv(((elapsed * 220f) + i * 24f) % 360f, 0.85f, 1f).copy(alpha = alpha)
      quality.drawPatterns && i % 3 == 0 -> stripeColor
      else -> bodyColor
    }
    // Cartoon outline
    drawCircle(color = Color(0xFF061526).copy(alpha = alpha * 0.72f), radius = r + 2.2f * zoom, center = p)
    drawCircle(color = segColor, radius = r, center = p)
  }

  // Flying Magic Carpet beneath snake
  if (snake.isFlyingCarpet()) {
    val hp = toScreen(snake.headX, snake.headY)
    rotate(Math.toDegrees(snake.angle.toDouble()).toFloat(), pivot = hp) {
      drawMagicCarpet(hp, (snake.headRadius + 24f) * zoom)
    }
  }

  // Head
  val headPos = toScreen(snake.headX, snake.headY)
  val hr = snake.headRadius * zoom

  // Bebek Sultan riding body
  if (snake.hasDuckRide() && snake.segments.size > 3) {
    val segIdx = minOf(3, snake.segments.lastIndex)
    val dp = toScreen(snake.segments[segIdx].x, snake.segments[segIdx].y)
    drawBebekSultan(Offset(dp.x, dp.y - 10f * zoom), 18f * zoom)
  }

  // Rocket flame jet behind head/tail
  if (snake.hasRocket() && snake.segments.size > 1) {
    val tail = snake.segments.last()
    val tp = toScreen(tail.x, tail.y)
    drawCircle(color = Color(0xFFF97316), radius = 13f * zoom, center = tp)
    drawCircle(color = Color(0xFFFDE047), radius = 8f * zoom, center = tp)
  }

  // Intimidation Crown Aura
  if (snake.hasCrownAura()) {
    drawCircle(
      color = Color(0xFFFBBF24).copy(alpha = 0.2f),
      radius = 88f * zoom,
      center = headPos,
    )
    drawCircle(
      color = Color(0xFFFDE047).copy(alpha = 0.65f),
      radius = 88f * zoom,
      center = headPos,
      style = Stroke(width = 3f),
    )
  }

  // Sleek rotating magnetic field aura (dual flux arcs + attraction nodes!)
  if (snake.hasMagnet()) {
    val mr = (46f + sin(elapsed * 7f) * 6f) * zoom
    val outerMr = mr * 1.48f
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(Color(0xFF10B981).copy(alpha = 0.20f), Color(0xFF06B6D4).copy(alpha = 0.08f), Color.Transparent),
        center = headPos,
        radius = outerMr,
      ),
      radius = outerMr,
      center = headPos,
    )
    rotate(degrees = elapsed * 130f, pivot = headPos) {
      drawArc(
        color = Color(0xFF34D399).copy(alpha = 0.85f),
        startAngle = 0f,
        sweepAngle = 72f,
        useCenter = false,
        topLeft = Offset(headPos.x - mr, headPos.y - mr),
        size = Size(mr * 2f, mr * 2f),
        style = Stroke(width = 3.6f * zoom, cap = StrokeCap.Round),
      )
      drawArc(
        color = Color(0xFF38BDF8).copy(alpha = 0.85f),
        startAngle = 180f,
        sweepAngle = 72f,
        useCenter = false,
        topLeft = Offset(headPos.x - mr, headPos.y - mr),
        size = Size(mr * 2f, mr * 2f),
        style = Stroke(width = 3.6f * zoom, cap = StrokeCap.Round),
      )
    }
    rotate(degrees = -elapsed * 90f, pivot = headPos) {
      drawArc(
        color = Color(0xFFFDE047).copy(alpha = 0.65f),
        startAngle = 70f,
        sweepAngle = 55f,
        useCenter = false,
        topLeft = Offset(headPos.x - outerMr * 0.85f, headPos.y - outerMr * 0.85f),
        size = Size(outerMr * 1.7f, outerMr * 1.7f),
        style = Stroke(width = 2.6f * zoom, cap = StrokeCap.Round),
      )
      drawArc(
        color = Color(0xFFFB7185).copy(alpha = 0.65f),
        startAngle = 250f,
        sweepAngle = 55f,
        useCenter = false,
        topLeft = Offset(headPos.x - outerMr * 0.85f, headPos.y - outerMr * 0.85f),
        size = Size(outerMr * 1.7f, outerMr * 1.7f),
        style = Stroke(width = 2.6f * zoom, cap = StrokeCap.Round),
      )
    }
  }

  // Cute forked tongue
  val tLen = (hr + 7f * zoom + sin(elapsed * 14f + snake.id) * 3f * zoom)
  val tx = headPos.x + cos(snake.angle) * tLen
  val ty = headPos.y + sin(snake.angle) * tLen
  drawLine(
    color = Color(0xFFFB7185).copy(alpha = alpha),
    start = Offset(headPos.x + cos(snake.angle) * hr * 0.7f, headPos.y + sin(snake.angle) * hr * 0.7f),
    end = Offset(tx, ty),
    strokeWidth = 3f * zoom,
    cap = StrokeCap.Round,
  )

  // Head circle + cartoon border
  drawCircle(color = Color(0xFF061526).copy(alpha = alpha * 0.85f), radius = hr + 2.8f * zoom, center = headPos)
  drawCircle(color = headColor, radius = hr, center = headPos)

  // Glossy eyes pointing forward (wider when boosting, dizzy when slipped!)
  val perp = snake.angle + (PI / 2.0).toFloat()
  val eyeOff = hr * 0.46f
  val fwd = hr * 0.34f
  val leftEye = Offset(headPos.x + cos(snake.angle) * fwd + cos(perp) * eyeOff, headPos.y + sin(snake.angle) * fwd + sin(perp) * eyeOff)
  val rightEye = Offset(headPos.x + cos(snake.angle) * fwd - cos(perp) * eyeOff, headPos.y + sin(snake.angle) * fwd - sin(perp) * eyeOff)
  val er = hr * (if (snake.isBoosting || snake.hasRocket()) 0.37f else 0.33f)

  // Cute rosy blush cheeks
  val blushOff = hr * 0.68f
  val blushFwd = hr * 0.10f
  drawCircle(
    color = Color(0xFFFB7185).copy(alpha = 0.55f * alpha),
    radius = hr * 0.19f,
    center = Offset(headPos.x + cos(snake.angle) * blushFwd + cos(perp) * blushOff, headPos.y + sin(snake.angle) * blushFwd + sin(perp) * blushOff),
  )
  drawCircle(
    color = Color(0xFFFB7185).copy(alpha = 0.55f * alpha),
    radius = hr * 0.19f,
    center = Offset(headPos.x + cos(snake.angle) * blushFwd - cos(perp) * blushOff, headPos.y + sin(snake.angle) * blushFwd - sin(perp) * blushOff),
  )

  drawCircle(Color.White.copy(alpha = alpha), radius = er, center = leftEye)
  drawCircle(Color.White.copy(alpha = alpha), radius = er, center = rightEye)
  val pupilShift = if (snake.confuseTimer > 0f || snake.slipTimer > 0f) sin(elapsed * 18f) * er * 0.35f else er * 0.25f
  drawCircle(
    Color(0xFF0F172A).copy(alpha = alpha),
    radius = er * 0.52f,
    center = Offset(leftEye.x + cos(snake.angle) * pupilShift, leftEye.y + sin(snake.angle) * pupilShift),
  )
  drawCircle(
    Color(0xFF0F172A).copy(alpha = alpha),
    radius = er * 0.52f,
    center = Offset(rightEye.x + cos(snake.angle) * pupilShift, rightEye.y + sin(snake.angle) * pupilShift),
  )
  // Eye sparkle glint for lively cartoon charm
  drawCircle(Color.White.copy(alpha = alpha), radius = er * 0.18f, center = Offset(leftEye.x - er * 0.18f, leftEye.y - er * 0.18f))
  drawCircle(Color.White.copy(alpha = alpha), radius = er * 0.18f, center = Offset(rightEye.x - er * 0.18f, rightEye.y - er * 0.18f))

  // Dizzy spinning stars when slipped or stunned
  if (snake.slipTimer > 0f || snake.stunTimer > 0f) {
    for (s in 0..2) {
      val a = elapsed * 8f + s * 2.1f
      drawCircle(
        color = Color(0xFFFDE047),
        radius = 4f * zoom,
        center = Offset(headPos.x + cos(a) * (hr + 9f * zoom), headPos.y - hr - 8f * zoom + sin(a) * 4f * zoom),
      )
    }
  }

  // Team Battle subtle collar ring for instant fair clarity
  if (snake.teamId == 1 || snake.teamId == 2) {
    val teamCol = if (snake.teamId == 1) Color(0xFFEF4444) else Color(0xFF38BDF8)
    drawCircle(color = teamCol, radius = hr + 5f * zoom, center = headPos, style = Stroke(width = 2.5f * zoom))
  }

  // Spawn protection translucent pulsing ring (fair visibility!)
  if (snake.invulnerableTimer > 0f) {
    val pulse = 0.45f + 0.35f * sin(elapsed * 14f)
    drawCircle(
      color = Color(0xFFE0F2FE).copy(alpha = pulse),
      radius = hr + 11f * zoom,
      center = headPos,
      style = Stroke(width = 3.2f * zoom),
    )
  }

  // Crown for Sultan skin, Master tier, or Boss
  if (snake.hasCrown || snake.hasCrownAura()) {
    val crownPath = Path().apply {
      val cx = headPos.x
      val cy = headPos.y - hr - 3f * zoom
      moveTo(cx - 10f * zoom, cy + 5f * zoom)
      lineTo(cx - 11f * zoom, cy - 5f * zoom)
      lineTo(cx - 4f * zoom, cy)
      lineTo(cx, cy - 8f * zoom)
      lineTo(cx + 4f * zoom, cy)
      lineTo(cx + 11f * zoom, cy - 5f * zoom)
      lineTo(cx + 10f * zoom, cy + 5f * zoom)
      close()
    }
    drawPath(crownPath, color = Color(0xFFFBBF24))
    drawPath(crownPath, color = Color(0xFF92400E), style = Stroke(width = 2f))
  }

  // Bubble Shield dome
  if (snake.hasBubbleShield()) {
    drawCircle(color = Color(0xFF22D3EE).copy(alpha = 0.22f), radius = hr + 12f * zoom, center = headPos)
    drawCircle(color = Color(0xFF67E8F9), radius = hr + 12f * zoom, center = headPos, style = Stroke(width = 3.2f))
  }

  // Helm Anti Malu visual
  if (snake.helmetBlushTimer > 0f || (snake.showShameHelmetOnDeath && !snake.alive)) {
    drawShameHelmet(Offset(headPos.x, headPos.y - hr * 0.25f), hr * 1.15f)
  }

  // Remote Emak Freeze Ice Block
  if (snake.freezeTimer > 0f) {
    drawRoundRect(
      color = Color(0xFF67E8F9).copy(alpha = 0.45f),
      topLeft = Offset(headPos.x - hr * 1.35f, headPos.y - hr * 1.35f),
      size = Size(hr * 2.7f, hr * 2.7f),
      cornerRadius = CornerRadius(10f * zoom, 10f * zoom),
    )
    drawRoundRect(
      color = Color(0xFFE0F2FE),
      topLeft = Offset(headPos.x - hr * 1.35f, headPos.y - hr * 1.35f),
      size = Size(hr * 2.7f, hr * 2.7f),
      cornerRadius = CornerRadius(10f * zoom, 10f * zoom),
      style = Stroke(width = 3f * zoom),
    )
  }

  // Mic Dangdut dancing halo
  if (snake.danceTimer > 0f) {
    val wobble = sin(elapsed * 20f) * 8f * zoom
    drawCircle(Color(0xFFEC4899), radius = 4.5f * zoom, center = Offset(headPos.x - hr - 8f * zoom, headPos.y - hr + wobble))
    drawCircle(Color(0xFFFDE047), radius = 4.5f * zoom, center = Offset(headPos.x + hr + 8f * zoom, headPos.y - hr - wobble))
  }

  // Reverse control spinning arrow indicator (Sendal Emak)
  if (snake.reverseControlTimer > 0f) {
    rotate(elapsed * 320f, pivot = Offset(headPos.x, headPos.y - hr - 10f * zoom)) {
      drawArc(
        color = Color(0xFFEF4444),
        startAngle = 0f,
        sweepAngle = 250f,
        useCenter = false,
        topLeft = Offset(headPos.x - 10f * zoom, headPos.y - hr - 20f * zoom),
        size = Size(20f * zoom, 20f * zoom),
        style = Stroke(width = 3f * zoom, cap = StrokeCap.Round),
      )
    }
  }

  // Name tag (offset safely above crown and dizzy stars so visuals never overlap!)
  val showCrown = snake.hasCrown || snake.hasCrownAura()
  val showDizzy = snake.slipTimer > 0f || snake.stunTimer > 0f || snake.reverseControlTimer > 0f || snake.expression == SnakeExpression.FROZEN
  val tagOffset = hr + when {
    showCrown && showDizzy -> 26f
    showCrown -> 18f
    showDizzy -> 20f
    else -> 12f
  } * zoom
  val tag = if (snake.isBoss) "BOSS ${snake.name}" else snake.name
  labelPaint.textSize = (if (snake.isBoss) 20f else 15f) * zoom
  labelPaint.color = android.graphics.Color.argb(190, 0, 0, 0)
  drawContext.canvas.nativeCanvas.drawText(tag, headPos.x + 1f, headPos.y - tagOffset + 1f, labelPaint)
  labelPaint.color = when {
    snake.isBoss -> android.graphics.Color.rgb(253, 224, 71)
    snake.isPlayer -> android.graphics.Color.rgb(167, 243, 208)
    snake.teamId == 1 -> android.graphics.Color.rgb(254, 202, 202)
    snake.teamId == 2 -> android.graphics.Color.rgb(186, 230, 253)
    else -> android.graphics.Color.WHITE
  }
  drawContext.canvas.nativeCanvas.drawText(tag, headPos.x, headPos.y - tagOffset, labelPaint)
}

private fun DrawScope.drawRareArenaObject(
  ro: RareArenaObject,
  engine: GameEngine,
  toScreen: (Float, Float) -> Offset,
  zoom: Float,
  elapsed: Float,
  paint: Paint,
) {
  val pos = toScreen(ro.x, ro.y)
  val r = ro.radius * zoom
  val lifeRatio = (ro.life / ro.maxLife).coerceIn(0f, 1f)
  when (ro.kind) {
    RareHazardKind.GOLDEN_TOILET -> {
      drawCircle(
        color = Color(0xFFFDE047).copy(alpha = 0.22f + 0.12f * sin(elapsed * 6f)),
        radius = r * 1.4f,
        center = pos,
      )
      drawGoldenToilet(pos, r * 1.05f)
    }
    RareHazardKind.SANDAL_SHADOW -> {
      rotate(Math.toDegrees(ro.angle.toDouble()).toFloat(), pivot = pos) {
        drawRoundRect(
          color = Color(0xFF0F172A).copy(alpha = 0.55f * lifeRatio),
          topLeft = Offset(pos.x - r * 0.45f, pos.y - r * 0.85f),
          size = Size(r * 0.9f, r * 1.7f),
          cornerRadius = CornerRadius(r * 0.4f, r * 0.4f),
        )
      }
    }
    RareHazardKind.SANDAL_HOMING -> {
      rotate(Math.toDegrees(ro.angle.toDouble()).toFloat(), pivot = pos) {
        drawSandal(pos, r * 1.15f, golden = ro.golden)
      }
    }
    RareHazardKind.AYAM_SULTAN_CHICKEN -> {
      drawCircle(Color(0xFFF97316).copy(alpha = 0.26f), radius = r * 1.45f, center = pos)
      drawAyamSultan(pos, r * 1.25f)
    }
    RareHazardKind.NUCLEAR_FART_CLOUD -> {
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            Color(0xFFFEF08A).copy(alpha = lifeRatio * 0.72f),
            Color(0xFF84CC16).copy(alpha = lifeRatio * 0.55f),
            Color(0xFF3F6212).copy(alpha = 0f),
          ),
          center = pos,
          radius = r * 1.15f,
        ),
        radius = r * 1.15f,
        center = pos,
      )
      drawCircle(
        color = Color(0xFFA3E635).copy(alpha = lifeRatio * 0.65f),
        radius = r,
        center = pos,
        style = Stroke(width = 4f * zoom),
      )
    }
    RareHazardKind.ICE_WAVE -> {
      drawCircle(
        color = Color(0xFF38BDF8).copy(alpha = lifeRatio * 0.85f),
        radius = r,
        center = pos,
        style = Stroke(width = 8f * zoom),
      )
      drawCircle(
        color = Color(0xFFE0F2FE).copy(alpha = lifeRatio * 0.3f),
        radius = r,
        center = pos,
      )
    }
    RareHazardKind.DANGDUT_WAVE -> {
      drawCircle(
        color = Color(0xFFEC4899).copy(alpha = lifeRatio * 0.85f),
        radius = r,
        center = pos,
        style = Stroke(width = 7f * zoom),
      )
      drawCircle(
        color = Color(0xFFFDE047).copy(alpha = lifeRatio * 0.65f),
        radius = r * 0.72f,
        center = pos,
        style = Stroke(width = 4f * zoom),
      )
    }
    RareHazardKind.DIVINE_GLOVE_WAVE -> {
      drawCircle(
        brush = Brush.radialGradient(
          listOf(Color(0xFFFDE047).copy(alpha = lifeRatio * 0.65f), Color(0xFFEF4444).copy(alpha = 0f)),
          center = pos,
          radius = r * 1.2f,
        ),
        radius = r * 1.2f,
        center = pos,
      )
      drawCircle(
        color = Color(0xFFFDE047).copy(alpha = lifeRatio),
        radius = r,
        center = pos,
        style = Stroke(width = 9f * zoom),
      )
    }
    RareHazardKind.REMOTE_BEAM -> {
      val owner = engine.snakes.firstOrNull { it.id == ro.ownerId } ?: return
      val target = engine.snakes.firstOrNull { it.id == ro.targetId } ?: return
      val p1 = toScreen(owner.headX, owner.headY)
      val p2 = toScreen(target.headX, target.headY)
      drawLine(
        color = Color(0xFF67E8F9).copy(alpha = lifeRatio),
        start = p1,
        end = p2,
        strokeWidth = 8f * zoom,
        cap = StrokeCap.Round,
      )
      paint.textSize = 18f * zoom
      paint.color = android.graphics.Color.CYAN
      drawContext.canvas.nativeCanvas.drawText("CUKUP!", (p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f - 12f, paint)
    }
  }
}

@Composable
fun MinimapCanvas(
  engine: GameEngine,
  frameTick: Long,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    if (frameTick < 0L) return@Canvas
    val r = minOf(size.width, size.height) / 2f - 4f
    val cx = size.width / 2f
    val cy = size.height / 2f
    val scale = r / engine.arenaRadius

    drawCircle(color = Color(0xFF061B30).copy(alpha = 0.82f), radius = r, center = Offset(cx, cy))
    drawCircle(color = Color(0xFF38BDF8).copy(alpha = 0.6f), radius = r, center = Offset(cx, cy), style = Stroke(width = 2f))

    if (engine.dangerRadius < engine.arenaRadius - 10f) {
      drawCircle(
        color = Color(0xFFEF4444).copy(alpha = 0.7f),
        radius = engine.dangerRadius * scale,
        center = Offset(cx, cy),
        style = Stroke(width = 1.6f),
      )
    }

    // Active event dot
    engine.activeEvent?.let { ev ->
      val ex = cx + ev.x * scale
      val ey = cy + ev.y * scale
      if (hypot(ex - cx, ey - cy) <= r) {
        drawCircle(color = Color(ev.type.accentHex).copy(alpha = 0.4f), radius = (ev.radius * scale).coerceAtLeast(6f), center = Offset(ex, ey))
      }
    }

    // Rival & player dots
    for (snake in engine.snakes) {
      if (!snake.alive) continue
      val sx = cx + snake.headX * scale
      val sy = cy + snake.headY * scale
      val dotColor = when {
        snake.isPlayer -> Color(0xFF34D399)
        snake.isBoss -> Color(0xFFFDE047)
        snake.teamId == 1 -> Color(0xFFEF4444)
        snake.teamId == 2 -> Color(0xFF38BDF8)
        else -> Color(0xFFFB7185)
      }
      val dotR = when {
        snake.isPlayer -> 4.2f
        snake.isBoss -> 5.0f
        else -> 2.4f
      }
      var dx = snake.headX * scale
      var dy = snake.headY * scale
      val dist = hypot(dx, dy)
      val maxD = (r - dotR).coerceAtLeast(1f)
      if (dist > maxD) {
        dx = dx / dist * maxD
        dy = dy / dist * maxD
      }
      drawCircle(color = dotColor, radius = dotR, center = Offset(cx + dx, cy + dy))
    }
  }
}
