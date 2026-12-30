package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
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
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.formatRupiah
import com.example.game.revenge.DuelAction
import com.example.game.revenge.DuelFighterState
import com.example.game.revenge.DuelResult
import com.example.game.revenge.RevengeCatalog
import com.example.game.revenge.RevengeDuelEngine
import com.example.ui.theme.ArcadeNavyCard
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletAccent
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun RevengeArenaScreen(
  engine: RevengeDuelEngine,
  frameTick: Long,
  duelResult: DuelResult?,
  bonusCredited: Long,
  victoryPoseId: String,
  onFrame: (Float) -> Unit,
  onJabLeft: () -> Unit,
  onHookRight: () -> Unit,
  onDodge: () -> Unit,
  onGuardChange: (Boolean) -> Unit,
  onContinueToResults: () -> Unit,
) {
  BackHandler {
    if (duelResult != null) onContinueToResults()
  }

  LaunchedEffect(duelResult) {
    if (duelResult != null) onGuardChange(false)
  }

  LaunchedEffect(engine, duelResult) {
    if (duelResult != null) return@LaunchedEffect
    var lastNs = 0L
    while (true) {
      withFrameNanos { nowNs ->
        if (lastNs != 0L) {
          onFrame((nowNs - lastNs) / 1_000_000_000f)
        }
        lastNs = nowNs
      }
    }
  }

  val textPaint = remember {
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
  }

  val poseLabel = remember(victoryPoseId) {
    RevengeCatalog.victoryPoseById(victoryPoseId).label
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(Color(0xFF190B3A), Color(0xFF0E1D40), Color(0xFF070D21)),
        ),
      ),
  ) {
    // Spirit-world floating boxing ring canvas
    Canvas(modifier = Modifier.fillMaxSize()) {
      if (frameTick < 0L) return@Canvas
      val w = size.width
      val h = size.height
      val isLandscape = w > h
      val shakeX = sin(engine.elapsedSec * 70f) * engine.screenShake
      val shakeY = cos(engine.elapsedSec * 65f) * engine.screenShake * 0.6f
      val ringCx = w / 2f + shakeX
      val ringCy = h * (if (isLandscape) 0.58f else 0.53f) + shakeY
      val ringW = (w * (if (isLandscape) 0.72f else 0.92f)).coerceAtMost(780f)
      val ringH = if (isLandscape) 118f else 152f
      val scale = (minOf(ringW / 540f, h / (if (isLandscape) 560f else 840f))).coerceIn(0.58f, 1.18f)

      // Soft afterlife spotlight
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFF7C3AED).copy(alpha = 0.35f), Color.Transparent),
          center = Offset(ringCx, ringCy - 80f),
          radius = ringW * 0.65f,
        ),
        radius = ringW * 0.65f,
        center = Offset(ringCx, ringCy - 80f),
      )

      // Swaying ghost spectators behind the ring!
      drawGhostCrowd(ringCx, ringCy - 108f * scale, ringW * 0.88f, engine.elapsedSec, engine.crowdExcitement)

      // Floating ring shadow
      drawOval(
        color = Color.Black.copy(alpha = 0.36f),
        topLeft = Offset(ringCx - ringW * 0.44f, ringCy + ringH * 0.58f),
        size = Size(ringW * 0.88f, 34f),
      )

      // Ring platform mat
      drawRoundRect(
        color = Color(0xFF312E81),
        topLeft = Offset(ringCx - ringW / 2f, ringCy - 22f),
        size = Size(ringW, ringH),
        cornerRadius = CornerRadius(26f, 26f),
      )
      drawRoundRect(
        color = Color(0xFF4F46E5),
        topLeft = Offset(ringCx - ringW * 0.46f, ringCy - 12f),
        size = Size(ringW * 0.92f, ringH * 0.62f),
        cornerRadius = CornerRadius(18f, 18f),
      )
      // Back neon ropes
      for (ry in 0..2) {
        val y = ringCy - (42f + ry * 24f) * scale
        drawLine(
          color = if (ry == 1) Color(0xFFFDE047) else Color(0xFFC084FC),
          start = Offset(ringCx - ringW * 0.46f, y),
          end = Offset(ringCx + ringW * 0.46f, y),
          strokeWidth = 4f,
        )
      }
      // Glowing marquee ring lights along the apron!
      for (li in 0..8) {
        val lx = ringCx - ringW * 0.42f + (li / 8f) * (ringW * 0.84f)
        val ly = ringCy + ringH * 0.62f
        val blink = ((engine.elapsedSec * 6f).toInt() + li) % 2 == 0
        drawCircle(
          color = if (blink) Color(0xFFFDE047) else Color(0xFFFB7185),
          radius = if (blink) 5.5f else 4f,
          center = Offset(lx, ly),
        )
      }
      // Comic starburst impact flash on strong punch/counter!
      if (engine.screenShake > 3.5f) {
        val fx = ringCx + ((engine.player.x + engine.opponent.x) / 2f) * scale
        val fy = ringCy - 36f * scale
        drawCircle(
          color = Color(0xFFFDE047).copy(alpha = (engine.screenShake / 14f).coerceIn(0.15f, 0.65f)),
          radius = (42f + engine.screenShake * 3.5f) * scale,
          center = Offset(fx, fy),
        )
      }

      // Corner posts
      drawRoundRect(color = Color(0xFFF59E0B), topLeft = Offset(ringCx - ringW * 0.47f, ringCy - 110f * scale), size = Size(14f, 110f * scale), cornerRadius = CornerRadius(6f, 6f))
      drawRoundRect(color = Color(0xFFF59E0B), topLeft = Offset(ringCx + ringW * 0.47f - 14f, ringCy - 110f * scale), size = Size(14f, 110f * scale), cornerRadius = CornerRadius(6f, 6f))

      // Ghost fighters!
      drawGhostBoxer(
        fighter = engine.player,
        centerX = ringCx + engine.player.x * scale,
        baseY = ringCy + 8f,
        scale = scale,
        elapsed = engine.elapsedSec,
        facingRight = true,
        gloveColor = Color(engine.playerGlove.colorHex),
        gloveTrim = Color(engine.playerGlove.trimHex),
        costumeTint = Color(engine.playerCostume.tintHex),
        costumeGlow = Color(engine.playerCostume.glowHex),
      )
      drawGhostBoxer(
        fighter = engine.opponent,
        centerX = ringCx + engine.opponent.x * scale,
        baseY = ringCy + 8f,
        scale = scale,
        elapsed = engine.elapsedSec,
        facingRight = false,
        gloveColor = Color(0xFF38BDF8),
        gloveTrim = Color(0xFFFFFFFF),
        costumeTint = Color(0xFFF1F5F9),
        costumeGlow = Color(0xFFFB7185),
      )

      // Hit star particles
      for (p in engine.particles) {
        if (!p.active) continue
        val a = (p.life / p.maxLife).coerceIn(0f, 1f)
        drawCircle(
          color = Color(p.colorHex).copy(alpha = a),
          radius = p.size * scale * (0.5f + a * 0.6f),
          center = Offset(ringCx + p.x * scale, ringCy + p.y * scale),
        )
      }

      // Comic pop texts ("POW!", "BUK!", "COUNTER!")
      for (t in engine.popTexts) {
        if (!t.active) continue
        val a = ((t.life / t.maxLife).coerceIn(0f, 1f) * 255).toInt()
        val px = ringCx + t.x * scale
        val py = ringCy + t.y * scale
        textPaint.textSize = 26f * scale
        textPaint.color = android.graphics.Color.argb(a, 0, 0, 0)
        drawContext.canvas.nativeCanvas.drawText(t.text, px + 2f, py + 2f, textPaint)
        val c = t.colorHex.toInt()
        textPaint.color = android.graphics.Color.argb(a, (c shr 16) and 0xFF, (c shr 8) and 0xFF, c and 0xFF)
        drawContext.canvas.nativeCanvas.drawText(t.text, px, py, textPaint)
      }
    }

    // HUD & controls
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top HP / Stamina / Timer bar
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color(0xCC1E1B4B),
          border = androidx.compose.foundation.BorderStroke(1.5.dp, GoldSecondary),
        ) {
          Text(
            text = "REVENGE ARENA  •  ${engine.timeRemainingSec.roundToInt()}s",
            style = MaterialTheme.typography.titleMedium,
            color = GoldBright,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
          )
        }
        Spacer(modifier = Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          // Player bars
          Column(modifier = Modifier.weight(1f)) {
            Text(
              engine.player.name,
              style = MaterialTheme.typography.labelLarge,
              color = EmeraldBright,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            LinearProgressIndicator(
              progress = { (engine.player.hp / engine.player.maxHp).coerceIn(0f, 1f) },
              modifier = Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)),
              color = EmeraldPrimary,
              trackColor = Color(0xFF1E293B),
            )
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
              progress = { (engine.player.stamina / engine.player.maxStamina).coerceIn(0f, 1f) },
              modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
              color = CyanAccent,
              trackColor = Color(0xFF1E293B),
            )
          }

          Text("VS", style = MaterialTheme.typography.titleLarge, color = GoldBright, fontWeight = FontWeight.Bold)

          // Opponent bars
          Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            Text(
              "${engine.opponent.name} (${engine.opponentArchetype.label})",
              style = MaterialTheme.typography.labelSmall,
              color = Color(0xFFFB7185),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            LinearProgressIndicator(
              progress = { (engine.opponent.hp / engine.opponent.maxHp).coerceIn(0f, 1f) },
              modifier = Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)),
              color = Color(0xFFEF4444),
              trackColor = Color(0xFF1E293B),
            )
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
              progress = { (engine.opponent.stamina / engine.opponent.maxStamina).coerceIn(0f, 1f) },
              modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
              color = GoldSecondary,
              trackColor = Color(0xFF1E293B),
            )
          }
        }

        Spacer(modifier = Modifier.height(8.dp))
        AnimatedVisibility(visible = engine.commentaryTimer > 0f || engine.isFinished) {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = VioletAccent.copy(alpha = 0.88f),
          ) {
            Text(
              text = engine.commentary,
              style = MaterialTheme.typography.labelLarge,
              color = Color.White,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )
          }
        }
      }

      // Bottom Boxing Controls (generous 56dp+ tactile arcade buttons)
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Duel hantu hanya bonus komedi — tidak mengubah hasil kematian utama atau mengurangi Bank.",
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = onJabLeft,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444), contentColor = Color.White),
            shape = RoundedCornerShape(18.dp),
            contentPadding = PaddingValues(horizontal = 4.dp),
            modifier = Modifier
              .weight(1f)
              .height(60.dp)
              .testTag("duel_jab_left"),
          ) {
            Text("KIRI", style = MaterialTheme.typography.labelLarge, maxLines = 1)
          }
          Button(
            onClick = onHookRight,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF97316), contentColor = TextDark),
            shape = RoundedCornerShape(18.dp),
            contentPadding = PaddingValues(horizontal = 4.dp),
            modifier = Modifier
              .weight(1f)
              .height(60.dp)
              .testTag("duel_hook_right"),
          ) {
            Text("KANAN", style = MaterialTheme.typography.labelLarge, maxLines = 1)
          }
          Button(
            onClick = onDodge,
            colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = TextDark),
            shape = RoundedCornerShape(18.dp),
            contentPadding = PaddingValues(horizontal = 4.dp),
            modifier = Modifier
              .weight(1f)
              .height(60.dp)
              .testTag("duel_dodge"),
          ) {
            Text("HINDAR", style = MaterialTheme.typography.labelLarge, maxLines = 1)
          }
          Box(
            modifier = Modifier
              .weight(1f)
              .height(60.dp)
              .clip(RoundedCornerShape(18.dp))
              .background(GoldSecondary)
              .border(2.dp, GoldBright, RoundedCornerShape(18.dp))
              .testTag("duel_guard")
              .pointerInput(Unit) {
                awaitEachGesture {
                  awaitFirstDown(requireUnconsumed = false)
                  onGuardChange(true)
                  do {
                    val ev = awaitPointerEvent()
                  } while (ev.changes.any { it.pressed })
                  onGuardChange(false)
                }
              },
            contentAlignment = Alignment.Center,
          ) {
            Text("TAHAN", style = MaterialTheme.typography.labelLarge, color = TextDark)
          }
        }
      }
    }

    // Duel Result Dialog
    if (duelResult != null) {
      AlertDialog(
        onDismissRequest = {},
        containerColor = ArcadeNavyCard,
        title = {
          Text(
            "${duelResult.outcome.title} ${if (duelResult.outcome.name == "WIN") poseLabel else ""}",
            style = MaterialTheme.typography.headlineMedium,
            color = Color(duelResult.outcome.badgeHex),
          )
        },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Gelar: ${duelResult.outcome.medalTitle}", style = MaterialTheme.typography.titleMedium, color = GoldBright)
            Text(duelResult.commentary, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Text("HP Akhir: Kamu ${duelResult.playerHpLeft} vs ${duelResult.opponentName} ${duelResult.opponentHpLeft}", color = TextSecondary)
            Text("Kombo Maks ${duelResult.maxCombo} • Counter ${duelResult.countersLanded}", color = CyanAccent)
            Text(
              "Bonus Duel ke Bank: +${formatRupiah(bonusCredited)}",
              style = MaterialTheme.typography.titleMedium,
              color = EmeraldBright,
            )
            if (bonusCredited == 0L) {
              Text("(Batas bonus harian duel tercapai — anti farming aktif)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
          }
        },
        confirmButton = {
          Button(
            onClick = onContinueToResults,
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = TextDark),
            modifier = Modifier.testTag("duel_continue_button"),
          ) {
            Text("LIHAT HASIL MATCH")
          }
        },
      )
    }
  }
}

private fun DrawScope.drawGhostCrowd(
  cx: Float,
  baseY: Float,
  width: Float,
  elapsed: Float,
  excitement: Float,
) {
  val count = 11
  for (i in 0 until count) {
    val t = i.toFloat() / (count - 1)
    val x = cx - width / 2f + t * width
    val bounce = sin(elapsed * (3.5f + excitement * 9f) + i * 1.1f) * (4f + excitement * 14f)
    val y = baseY - bounce
    val tint = if (i % 2 == 0) Color(0xFF93C5FD) else Color(0xFFD8B4FE)
    drawCircle(color = tint.copy(alpha = 0.42f), radius = 15f, center = Offset(x, y))
    drawCircle(color = tint.copy(alpha = 0.34f), radius = 12f, center = Offset(x, y + 14f))
    drawCircle(color = Color(0xFF0F172A), radius = 2.4f, center = Offset(x - 4f, y - 2f))
    drawCircle(color = Color(0xFF0F172A), radius = 2.4f, center = Offset(x + 4f, y - 2f))
  }
}

private fun DrawScope.drawGhostBoxer(
  fighter: DuelFighterState,
  centerX: Float,
  baseY: Float,
  scale: Float,
  elapsed: Float,
  facingRight: Boolean,
  gloveColor: Color,
  gloveTrim: Color,
  costumeTint: Color,
  costumeGlow: Color,
) {
  val dir = if (facingRight) 1f else -1f
  val hover = sin(elapsed * 4.5f + (if (facingRight) 0f else 2f)) * 7f * scale
  val tilt = when (fighter.action) {
    DuelAction.STUNNED -> -18f * dir
    DuelAction.DODGE -> -22f * dir
    DuelAction.KO -> -68f * dir
    DuelAction.TAUNT -> sin(elapsed * 22f) * 14f
    DuelAction.VICTORY -> sin(elapsed * 10f) * 8f
    else -> 0f
  }
  val bodyAlpha = if (fighter.hitFlashTimer > 0f) 0.95f else 0.72f
  val cy = baseY - 56f * scale + hover

  rotate(degrees = tilt, pivot = Offset(centerX, cy + 28f * scale)) {
    // Spirit ectoplasm glow
    drawCircle(
      color = costumeGlow.copy(alpha = 0.25f),
      radius = 46f * scale,
      center = Offset(centerX, cy),
    )

    // Ghost wispy lower tail
    val tailPath = Path().apply {
      moveTo(centerX - 24f * scale, cy + 12f * scale)
      lineTo(centerX + 24f * scale, cy + 12f * scale)
      lineTo(centerX + 18f * scale, cy + 50f * scale)
      lineTo(centerX + 6f * scale, cy + 38f * scale)
      lineTo(centerX - 6f * scale, cy + 54f * scale)
      lineTo(centerX - 18f * scale, cy + 38f * scale)
      close()
    }
    drawPath(tailPath, color = costumeTint.copy(alpha = bodyAlpha * 0.65f))

    // Ghost snake torso
    drawCircle(
      color = (if (fighter.hitFlashTimer > 0f) Color.White else Color(fighter.bodyHex)).copy(alpha = bodyAlpha),
      radius = 27f * scale,
      center = Offset(centerX, cy + 6f * scale),
    )
    // Head preserving skin identity
    val headY = cy - 26f * scale
    drawCircle(
      color = (if (fighter.hitFlashTimer > 0f) Color.White else Color(fighter.headHex)).copy(alpha = 0.88f),
      radius = 26f * scale,
      center = Offset(centerX, headY),
    )
    drawCircle(
      color = costumeTint.copy(alpha = 0.45f),
      radius = 28f * scale,
      center = Offset(centerX, headY),
      style = Stroke(width = 3f),
    )

    // Expressive cartoon eyes!
    val eyeX = centerX + 7f * dir * scale
    val eyeY = headY - 4f * scale
    when (fighter.expression) {
      "KO" -> {
        drawLine(Color.Black, Offset(eyeX - 6f * scale, eyeY - 6f * scale), Offset(eyeX + 6f * scale, eyeY + 6f * scale), strokeWidth = 3f)
        drawLine(Color.Black, Offset(eyeX + 6f * scale, eyeY - 6f * scale), Offset(eyeX - 6f * scale, eyeY + 6f * scale), strokeWidth = 3f)
      }
      "OUCH" -> {
        drawArc(Color.Black, startAngle = 10f, sweepAngle = 160f, useCenter = false, topLeft = Offset(eyeX - 7f * scale, eyeY - 5f * scale), size = Size(14f * scale, 10f * scale), style = Stroke(width = 3f))
      }
      else -> {
        drawCircle(Color.White, radius = 8f * scale, center = Offset(eyeX, eyeY))
        drawCircle(Color(0xFF0F172A), radius = 4f * scale, center = Offset(eyeX + 2.5f * dir * scale, eyeY))
      }
    }

    // Crown
    if (fighter.hasCrown) {
      val cp = Path().apply {
        val top = headY - 24f * scale
        moveTo(centerX - 13f * scale, top + 6f * scale)
        lineTo(centerX - 14f * scale, top - 8f * scale)
        lineTo(centerX - 5f * scale, top - 1f * scale)
        lineTo(centerX, top - 12f * scale)
        lineTo(centerX + 5f * scale, top - 1f * scale)
        lineTo(centerX + 14f * scale, top - 8f * scale)
        lineTo(centerX + 13f * scale, top + 6f * scale)
        close()
      }
      drawPath(cp, color = Color(0xFFFBBF24))
    }

    // Boxing gloves extending sharply during punches!
    val punchExt = when (fighter.action) {
      DuelAction.JAB_LEFT -> 68f * scale
      DuelAction.HOOK_RIGHT -> 92f * scale
      DuelAction.GUARD -> 12f * scale
      else -> 32f * scale
    }
    val guardLift = if (fighter.isGuarding) -22f * scale else 0f
    val gloveCenter = Offset(centerX + dir * punchExt, cy - 8f * scale + guardLift)
    drawLine(
      color = costumeTint.copy(alpha = 0.7f),
      start = Offset(centerX + dir * 16f * scale, cy + 2f * scale),
      end = gloveCenter,
      strokeWidth = 9f * scale,
      cap = StrokeCap.Round,
    )
    drawCircle(color = gloveColor, radius = 19f * scale, center = gloveCenter)
    drawCircle(color = gloveTrim, radius = 19f * scale, center = gloveCenter, style = Stroke(width = 3.5f))
    if (fighter.isGuarding) {
      drawCircle(color = Color(0xFF67E8F9).copy(alpha = 0.3f), radius = 34f * scale, center = gloveCenter)
    }

    // Dizzy spinning stars when stunned or KO'd
    if (fighter.dizzyStarsTimer > 0f || fighter.action == DuelAction.KO) {
      for (s in 0..2) {
        val a = elapsed * 6f + s * 2.1f
        val sx = centerX + cos(a) * 28f * scale
        val sy = headY - 30f * scale + sin(a) * 8f * scale
        drawCircle(color = Color(0xFFFDE047), radius = 5f * scale, center = Offset(sx, sy))
      }
    }
  }
}
