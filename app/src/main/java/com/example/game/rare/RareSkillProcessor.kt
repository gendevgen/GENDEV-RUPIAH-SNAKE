package com.example.game.rare

import com.example.game.engine.SnakeEntity
import com.example.game.engine.SoundEvent
import com.example.game.engine.SoundEventType
import com.example.game.engine.Vec2
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Modular execution engine for all 16 Rare Items & Funny Skills.
 * Keeps GameEngine clean and guarantees new items can be added cleanly.
 */
object RareSkillProcessor {
  const val MAX_RARE_OBJECTS = 42

  interface Host {
    val arenaRadius: Float
    val snakes: List<SnakeEntity>
    val rareObjects: MutableList<RareArenaObject>
    fun nextRareObjectId(): Int
    fun burstParticles(x: Float, y: Float, colorHex: Long, count: Int)
    fun showFloatingText(x: Float, y: Float, text: String, colorHex: Long, scale: Float)
    fun showBanner(message: String)
    fun addSound(event: SoundEvent)
    fun popBubbleShield(snake: SnakeEntity, hitX: Float, hitY: Float)
  }

  fun updateSnakeRareTimers(snake: SnakeEntity, dt: Float) {
    if (snake.rareCooldown > 0f) snake.rareCooldown = max(0f, snake.rareCooldown - dt)
    if (snake.rareActiveTimer > 0f) snake.rareActiveTimer = max(0f, snake.rareActiveTimer - dt)
    if (snake.reverseControlTimer > 0f) snake.reverseControlTimer = max(0f, snake.reverseControlTimer - dt)
    if (snake.saluteTimer > 0f) snake.saluteTimer = max(0f, snake.saluteTimer - dt)
    if (snake.freezeTimer > 0f) snake.freezeTimer = max(0f, snake.freezeTimer - dt)
    if (snake.slowIceTimer > 0f) snake.slowIceTimer = max(0f, snake.slowIceTimer - dt)
    if (snake.danceTimer > 0f) snake.danceTimer = max(0f, snake.danceTimer - dt)
    if (snake.fleeGasTimer > 0f) snake.fleeGasTimer = max(0f, snake.fleeGasTimer - dt)
    if (snake.invisibilityTimer > 0f) snake.invisibilityTimer = max(0f, snake.invisibilityTimer - dt)
    if (snake.flyingCarpetTimer > 0f) snake.flyingCarpetTimer = max(0f, snake.flyingCarpetTimer - dt)
    if (snake.duckRideTimer > 0f) snake.duckRideTimer = max(0f, snake.duckRideTimer - dt)
    if (snake.helmetBlushTimer > 0f) snake.helmetBlushTimer = max(0f, snake.helmetBlushTimer - dt)

    // Record compact position history every 0.25s (~3.0s window) for JAM_MUNDUR
    if (snake.alive && snake.segments.isNotEmpty()) {
      snake.positionHistoryTimer += dt
      if (snake.positionHistoryTimer >= 0.25f) {
        snake.positionHistoryTimer = 0f
        if (snake.positionHistory.size >= 12) snake.positionHistory.removeFirst()
        snake.positionHistory.addLast(Vec2(snake.headX, snake.headY))
      }
    }

    // Derive expressive cartoon face state
    snake.expression = when {
      snake.freezeTimer > 0f -> SnakeExpression.FROZEN
      snake.danceTimer > 0f -> SnakeExpression.DANCING
      snake.helmetBlushTimer > 0f -> SnakeExpression.SHY
      snake.saluteTimer > 0f || snake.fleeGasTimer > 0f -> SnakeExpression.SCARED
      snake.reverseControlTimer > 0f || snake.slipTimer > 0f || snake.stunTimer > 0f -> SnakeExpression.DIZZY
      snake.hasCrownAura() || snake.rareSkillId == RareItemId.RAJA_NGANGGUR && snake.rareActiveTimer > 0f -> SnakeExpression.ROYAL
      snake.hasDuckRide() || snake.isFlyingCarpet() -> SnakeExpression.HAPPY
      snake.isBoosting -> SnakeExpression.SHOCKED
      else -> SnakeExpression.NORMAL
    }
  }

  /**
   * Returns true if KARTU_BEBAS_MATI saved the snake from a fatal collision (1x per match only).
   */
  fun tryConsumeReviveCard(snake: SnakeEntity, host: Host): Boolean {
    if (!snake.reviveCardArmed || snake.reviveCardUsed) return false
    snake.reviveCardArmed = false
    snake.reviveCardUsed = true
    snake.invulnerableTimer = 2.2f
    snake.rareActiveTimer = 2.2f
    snake.rareSkillsUsedCount++
    // Bounce safely back toward arena center
    val backAngle = atan2(-snake.headY, -snake.headX)
    snake.knockbackVx = cos(backAngle) * 340f
    snake.knockbackVy = sin(backAngle) * 340f
    host.burstParticles(snake.headX, snake.headY, 0xFFFDE047, 26)
    host.showFloatingText(snake.headX, snake.headY - 34f, "SELAMAT! KARTU BEBAS MATI!", 0xFFFDE047, 1.35f)
    if (snake.isPlayer) {
      host.showBanner("KARTU BEBAS MATI TERPAKAI! (1x per match)")
      host.addSound(SoundEvent(SoundEventType.RARE_REVIVE))
    }
    return true
  }

  fun activateRareSkill(snake: SnakeEntity, host: Host, rng: Random): Boolean {
    val item = snake.rareSkillId ?: return false
    if (!snake.alive) return false
    if (item.isPassiveOncePerMatch) {
      if (snake.isPlayer) {
        host.showFloatingText(
          snake.headX,
          snake.headY - 28f,
          if (snake.reviveCardArmed) "KARTU SIAP (1x)" else "SUDAH TERPAKAI",
          0xFFFDE047,
          1.05f,
        )
      }
      return false
    }
    if (snake.rareCooldown > 0f) return false

    snake.rareCooldown = item.cooldownSec
    snake.rareActiveTimer = min(item.durationSec, 6.5f)
    snake.rareSkillsUsedCount++

    when (item) {
      RareItemId.GOLDEN_TOILET_KING -> {
        val tail = snake.segments.lastOrNull() ?: Vec2(snake.headX, snake.headY)
        spawnObj(host) {
          RareArenaObject(
            id = host.nextRareObjectId(),
            kind = RareHazardKind.GOLDEN_TOILET,
            ownerId = snake.id,
            x = tail.x,
            y = tail.y,
            radius = 30f,
            maxRadius = 30f,
            life = item.durationSec,
            maxLife = item.durationSec,
          )
        }
        host.burstParticles(tail.x, tail.y, item.iconHex, 16)
        if (snake.isPlayer) host.addSound(SoundEvent(SoundEventType.RARE_TOILET))
        host.showFloatingText(tail.x, tail.y - 24f, "TOILET EMAS!", item.accentHex, 1.15f)
      }

      RareItemId.AYAM_SULTAN -> {
        val target = findNearestEnemy(snake, host.snakes, item.range * 1.4f)
        val sx = snake.headX + cos(snake.angle) * 42f
        val sy = snake.headY + sin(snake.angle) * 42f
        spawnObj(host) {
          RareArenaObject(
            id = host.nextRareObjectId(),
            kind = RareHazardKind.AYAM_SULTAN_CHICKEN,
            ownerId = snake.id,
            targetId = target?.id ?: -1,
            x = sx,
            y = sy,
            radius = 32f,
            maxRadius = 32f,
            life = item.durationSec,
            maxLife = item.durationSec,
            angle = snake.angle,
          )
        }
        host.burstParticles(sx, sy, item.iconHex, 18)
        if (snake.isPlayer) host.addSound(SoundEvent(SoundEventType.RARE_CHICKEN))
        host.showFloatingText(sx, sy - 30f, item.comicCallout, item.accentHex, 1.3f)
      }

      RareItemId.SENDAL_EMAK -> {
        val target = findNearestEnemy(snake, host.snakes, item.range)
        val aim = if (target != null) atan2(target.headY - snake.headY, target.headX - snake.headX) else snake.angle
        spawnObj(host) {
          RareArenaObject(
            id = host.nextRareObjectId(),
            kind = RareHazardKind.SANDAL_HOMING,
            ownerId = snake.id,
            targetId = target?.id ?: -1,
            x = snake.headX + cos(aim) * 28f,
            y = snake.headY + sin(aim) * 28f,
            vx = cos(aim) * 440f,
            vy = sin(aim) * 440f,
            radius = 22f,
            maxRadius = 22f,
            life = 2.6f,
            maxLife = 2.6f,
            angle = aim,
          )
        }
        if (snake.isPlayer) host.addSound(SoundEvent(SoundEventType.RARE_SANDAL))
        host.showFloatingText(snake.headX, snake.headY - 26f, "WUSS! SENDAL!", item.accentHex, 1.2f)
      }

      RareItemId.RAJA_NGANGGUR -> {
        for (other in host.snakes) {
          if (!isValidEnemy(snake, other)) continue
          val d = hypot(other.headX - snake.headX, other.headY - snake.headY)
          if (d <= item.range) {
            if (other.hasBubbleShield()) {
              host.popBubbleShield(other, snake.headX, snake.headY)
            } else {
              other.saluteTimer = item.durationSec
              other.saluteTargetX = snake.headX
              other.saluteTargetY = snake.headY
              host.showFloatingText(other.headX, other.headY - 26f, "SIAP BAGINDA!", item.accentHex, 1.0f)
            }
          }
        }
        host.burstParticles(snake.headX, snake.headY, item.iconHex, 24)
        if (snake.isPlayer) host.addSound(SoundEvent(SoundEventType.RARE_ROYAL))
        host.showFloatingText(snake.headX, snake.headY - 34f, item.comicCallout, item.accentHex, 1.35f)
      }

      RareItemId.KENTUT_NUKLIR -> {
        val bx = snake.headX - cos(snake.angle) * 32f
        val by = snake.headY - sin(snake.angle) * 32f
        spawnObj(host) {
          RareArenaObject(
            id = host.nextRareObjectId(),
            kind = RareHazardKind.NUCLEAR_FART_CLOUD,
            ownerId = snake.id,
            x = bx,
            y = by,
            radius = 52f,
            maxRadius = item.range,
            life = item.durationSec,
            maxLife = item.durationSec,
          )
        }
        host.burstParticles(bx, by, item.iconHex, 28)
        if (snake.isPlayer) host.addSound(SoundEvent(SoundEventType.RARE_NUKE_FART))
        host.showFloatingText(bx, by - 28f, "DUAR! WADUH!", item.accentHex, 1.4f)
      }

      RareItemId.BEBEK_SULTAN -> {
        snake.duckRideTimer = item.durationSec
        host.burstParticles(snake.headX, snake.headY, item.iconHex, 18)
        if (snake.isPlayer) host.addSound(SoundEvent(SoundEventType.RARE_DUCK))
        host.showFloatingText(snake.headX, snake.headY - 30f, item.comicCallout, item.accentHex, 1.25f)
      }

      RareItemId.SARUNG_TINJU_DEWA -> {
        spawnObj(host) {
          RareArenaObject(
            id = host.nextRareObjectId(),
            kind = RareHazardKind.DIVINE_GLOVE_WAVE,
            ownerId = snake.id,
            x = snake.headX + cos(snake.angle) * 56f,
            y = snake.headY + sin(snake.angle) * 56f,
            radius = 65f,
            maxRadius = item.range * 0.72f,
            life = 0.55f,
            maxLife = 0.55f,
            angle = snake.angle,
          )
        }
        for (other in host.snakes) {
          if (!isValidEnemy(snake, other)) continue
          val d = hypot(other.headX - snake.headX, other.headY - snake.headY)
          if (d <= item.range) {
            if (other.hasBubbleShield()) {
              host.popBubbleShield(other, snake.headX, snake.headY)
            } else {
              val a = atan2(other.headY - snake.headY, other.headX - snake.headX)
              other.knockbackVx += cos(a) * 840f
              other.knockbackVy += sin(a) * 840f
              other.stunTimer = 0.85f
              host.burstParticles(other.headX, other.headY, 0xFFFDE047, 18)
              host.showFloatingText(other.headX, other.headY - 26f, "ADUH!", 0xFFFB7185, 1.25f)
            }
          }
        }
        if (snake.isPlayer) host.addSound(SoundEvent(SoundEventType.RARE_GOD_GLOVE))
        host.showFloatingText(snake.headX, snake.headY - 34f, item.comicCallout, item.accentHex, 1.35f)
      }

      RareItemId.KARPET_SULTAN -> {
        snake.flyingCarpetTimer = item.durationSec
        host.burstParticles(snake.headX, snake.headY, item.iconHex, 20)
        if (snake.isPlayer) host.addSound(SoundEvent(SoundEventType.RARE_CARPET))
        host.showFloatingText(snake.headX, snake.headY - 32f, "TERBANG!", item.accentHex, 1.25f)
      }

      RareItemId.REMOTE_EMAK -> {
        var hitAny = false
        for (other in host.snakes) {
          if (!isValidEnemy(snake, other)) continue
          val d = hypot(other.headX - snake.headX, other.headY - snake.headY)
          if (d <= item.range) {
            if (other.hasBubbleShield()) {
              host.popBubbleShield(other, snake.headX, snake.headY)
            } else {
              other.freezeTimer = item.durationSec
              spawnObj(host) {
                RareArenaObject(
                  id = host.nextRareObjectId(),
                  kind = RareHazardKind.REMOTE_BEAM,
                  ownerId = snake.id,
                  targetId = other.id,
                  x = snake.headX,
                  y = snake.headY,
                  radius = 12f,
                  maxRadius = 12f,
                  life = 0.5f,
                  maxLife = 0.5f,
                )
              }
              host.showFloatingText(other.headX, other.headY - 30f, "CUKUP!", item.accentHex, 1.45f)
              hitAny = true
            }
          }
        }
        if (!hitAny) {
          host.showFloatingText(snake.headX, snake.headY - 28f, "KLIK! CUKUP!", item.accentHex, 1.15f)
        }
        host.burstParticles(snake.headX, snake.headY, item.iconHex, 18)
        if (snake.isPlayer) host.addSound(SoundEvent(SoundEventType.RARE_REMOTE))
      }

      RareItemId.HELM_ANTI_MALU -> {
        snake.helmetBlushTimer = item.durationSec
        snake.showShameHelmetOnDeath = true
        for (other in host.snakes) {
          if (!isValidEnemy(snake, other)) continue
          val d = hypot(other.headX - snake.headX, other.headY - snake.headY)
          if (d <= item.range) {
            val a = atan2(other.headY - snake.headY, other.headX - snake.headX)
            other.knockbackVx += cos(a) * 380f
            other.knockbackVy += sin(a) * 380f
          }
        }
        host.burstParticles(snake.headX, snake.headY, item.iconHex, 16)
        if (snake.isPlayer) host.addSound(SoundEvent(SoundEventType.RARE_HELMET))
        host.showFloatingText(snake.headX, snake.headY - 30f, item.comicCallout, item.accentHex, 1.15f)
      }

      RareItemId.KULKAS_BERJALAN -> {
        spawnObj(host) {
          RareArenaObject(
            id = host.nextRareObjectId(),
            kind = RareHazardKind.ICE_WAVE,
            ownerId = snake.id,
            x = snake.headX,
            y = snake.headY,
            radius = 36f,
            maxRadius = item.range,
            life = 0.8f,
            maxLife = 0.8f,
          )
        }
        for (other in host.snakes) {
          if (!isValidEnemy(snake, other)) continue
          val d = hypot(other.headX - snake.headX, other.headY - snake.headY)
          if (d <= item.range) {
            other.slowIceTimer = item.durationSec
            host.showFloatingText(other.headX, other.headY - 26f, "BRRR!", item.accentHex, 1.1f)
          }
        }
        host.burstParticles(snake.headX, snake.headY, item.iconHex, 24)
        if (snake.isPlayer) host.addSound(SoundEvent(SoundEventType.RARE_ICE))
      }

      RareItemId.JUBAH_TUYUL -> {
        snake.invisibilityTimer = item.durationSec
        // Leave 2 funny sandal shadow decoys behind
        for (i in 0..1) {
          val offset = (i - 0.5f) * 36f
          val perp = snake.angle + (PI / 2.0).toFloat()
          val dx = snake.headX + cos(perp) * offset - cos(snake.angle) * 20f
          val dy = snake.headY + sin(perp) * offset - sin(snake.angle) * 20f
          spawnObj(host) {
            RareArenaObject(
              id = host.nextRareObjectId(),
              kind = RareHazardKind.SANDAL_SHADOW,
              ownerId = snake.id,
              x = dx,
              y = dy,
              radius = 22f,
              maxRadius = 22f,
              life = 6.5f,
              maxLife = 6.5f,
              angle = snake.angle,
            )
          }
        }
        host.burstParticles(snake.headX, snake.headY, item.iconHex, 16)
        if (snake.isPlayer) host.addSound(SoundEvent(SoundEventType.RARE_TUYUL))
        host.showFloatingText(snake.headX, snake.headY - 28f, "HILANG!", item.accentHex, 1.2f)
      }

      RareItemId.MIC_DANGDUT -> {
        spawnObj(host) {
          RareArenaObject(
            id = host.nextRareObjectId(),
            kind = RareHazardKind.DANGDUT_WAVE,
            ownerId = snake.id,
            x = snake.headX,
            y = snake.headY,
            radius = 40f,
            maxRadius = item.range,
            life = 0.9f,
            maxLife = 0.9f,
          )
        }
        for (other in host.snakes) {
          if (!isValidEnemy(snake, other)) continue
          val d = hypot(other.headX - snake.headX, other.headY - snake.headY)
          if (d <= item.range) {
            other.danceTimer = item.durationSec
            host.showFloatingText(other.headX, other.headY - 26f, "JOGET!", item.accentHex, 1.15f)
          }
        }
        host.burstParticles(snake.headX, snake.headY, item.iconHex, 22)
        if (snake.isPlayer) host.addSound(SoundEvent(SoundEventType.RARE_DANGDUT))
        host.showFloatingText(snake.headX, snake.headY - 34f, item.comicCallout, item.accentHex, 1.3f)
      }

      RareItemId.JAM_MUNDUR -> {
        // Explicit safety rule: ONLY works when alive! Never revives or cancels death!
        val past = snake.positionHistory.firstOrNull()
        if (past != null) {
          val oldX = snake.headX
          val oldY = snake.headY
          val dx = past.x - oldX
          val dy = past.y - oldY
          // Clamp inside arena wall safely
          var targetX = past.x
          var targetY = past.y
          val d = hypot(targetX, targetY)
          val maxR = host.arenaRadius - snake.headRadius - 12f
          if (d > maxR && d > 0.001f) {
            targetX *= maxR / d
            targetY *= maxR / d
          }
          for (seg in snake.segments) {
            seg.x += (targetX - oldX)
            seg.y += (targetY - oldY)
            val sd = hypot(seg.x, seg.y)
            if (sd > maxR && sd > 0.001f) {
              seg.x *= maxR / sd
              seg.y *= maxR / sd
            }
          }
          snake.invulnerableTimer = max(snake.invulnerableTimer, 0.75f)
          host.burstParticles(oldX, oldY, 0xFF38BDF8, 14)
          host.burstParticles(targetX, targetY, 0xFFF59E0B, 18)
          host.showFloatingText(targetX, targetY - 30f, "REWIND!", item.accentHex, 1.35f)
        } else {
          snake.rareCooldown = 4f
          host.showFloatingText(snake.headX, snake.headY - 26f, "BELUM ADA JEJAK!", item.accentHex, 1.0f)
        }
        if (snake.isPlayer) host.addSound(SoundEvent(SoundEventType.RARE_REWIND))
      }

      RareItemId.SENDAL_SULTAN_ABADI -> {
        val baseAngle = snake.angle
        for (spread in floatArrayOf(-0.32f, 0f, 0.32f)) {
          val target = findNearestEnemy(snake, host.snakes, item.range)
          val aim = baseAngle + spread
          spawnObj(host) {
            RareArenaObject(
              id = host.nextRareObjectId(),
              kind = RareHazardKind.SANDAL_HOMING,
              ownerId = snake.id,
              targetId = target?.id ?: -1,
              x = snake.headX + cos(aim) * 26f,
              y = snake.headY + sin(aim) * 26f,
              vx = cos(aim) * 470f,
              vy = sin(aim) * 470f,
              radius = 24f,
              maxRadius = 24f,
              life = 2.8f,
              maxLife = 2.8f,
              angle = aim,
              golden = true,
            )
          }
        }
        host.burstParticles(snake.headX, snake.headY, 0xFFFDE047, 30)
        if (snake.isPlayer) {
          host.addSound(SoundEvent(SoundEventType.RARE_SANDAL))
          host.showBanner("SENDAL SULTAN ABADI!")
        }
      }

      RareItemId.KARTU_BEBAS_MATI -> Unit
    }
    return true
  }

  fun updateRareObjects(host: Host, dt: Float) {
    val iter = host.rareObjects.iterator()
    while (iter.hasNext()) {
      val obj = iter.next()
      obj.life -= dt
      if (obj.life <= 0f) {
        iter.remove()
        continue
      }

      val owner = host.snakes.firstOrNull { it.id == obj.ownerId }
      val ownerTeam = owner?.teamId ?: 0

      when (obj.kind) {
        RareHazardKind.GOLDEN_TOILET -> {
          for (snake in host.snakes) {
            if (!snake.alive || snake.id == obj.ownerId || (ownerTeam != 0 && snake.teamId == ownerTeam)) continue
            if (snake.invulnerableTimer > 0f || snake.isFlyingCarpet() || snake.isGhost()) continue
            if (hypot(snake.headX - obj.x, snake.headY - obj.y) < obj.radius + snake.headRadius) {
              snake.slipTimer = 2.4f
              host.burstParticles(obj.x, obj.y, 0xFFFBBF24, 14)
              host.showFloatingText(snake.headX, snake.headY - 26f, "WADUH!", 0xFFFDE047, 1.25f)
              if (snake.isPlayer) host.addSound(SoundEvent(SoundEventType.SLIP))
              iter.remove()
              break
            }
          }
        }

        RareHazardKind.SANDAL_SHADOW -> {
          for (snake in host.snakes) {
            if (!snake.alive || snake.id == obj.ownerId || (ownerTeam != 0 && snake.teamId == ownerTeam)) continue
            if (snake.invulnerableTimer > 0f || snake.isFlyingCarpet() || snake.isGhost()) continue
            if (hypot(snake.headX - obj.x, snake.headY - obj.y) < obj.radius + snake.headRadius) {
              snake.confuseTimer = 1.6f
              host.showFloatingText(snake.headX, snake.headY - 24f, "KETIPU!", 0xFFA7F3D0, 1.05f)
              iter.remove()
              break
            }
          }
        }

        RareHazardKind.SANDAL_HOMING -> {
          val target = host.snakes.firstOrNull { it.id == obj.targetId && it.alive }
          if (target != null) {
            val aim = atan2(target.headY - obj.y, target.headX - obj.x)
            val spd = hypot(obj.vx, obj.vy).coerceAtLeast(430f)
            obj.vx += (cos(aim) * spd - obj.vx) * dt * 6f
            obj.vy += (sin(aim) * spd - obj.vy) * dt * 6f
          }
          obj.x += obj.vx * dt
          obj.y += obj.vy * dt
          obj.angle += dt * 16f

          var hit = false
          for (snake in host.snakes) {
            if (!snake.alive || snake.id == obj.ownerId || (ownerTeam != 0 && snake.teamId == ownerTeam)) continue
            if (snake.invulnerableTimer > 0f || snake.isInvisible() || snake.isFlyingCarpet()) continue
            if (hypot(snake.headX - obj.x, snake.headY - obj.y) < obj.radius + snake.headRadius) {
              if (snake.hasBubbleShield()) {
                host.popBubbleShield(snake, obj.x, obj.y)
              } else {
                snake.reverseControlTimer = if (obj.golden) 2.6f else 3.0f
                val pushA = atan2(snake.headY - obj.y, snake.headX - obj.x)
                snake.knockbackVx += cos(pushA) * (if (obj.golden) 320f else 220f)
                snake.knockbackVy += sin(pushA) * (if (obj.golden) 320f else 220f)
                host.burstParticles(obj.x, obj.y, if (obj.golden) 0xFFFDE047 else 0xFFEF4444, 16)
                host.showFloatingText(snake.headX, snake.headY - 30f, "AMPUN EMAK!", 0xFFFCA5A5, 1.3f)
              }
              hit = true
              break
            }
          }
          if (hit) iter.remove()
        }

        RareHazardKind.AYAM_SULTAN_CHICKEN -> {
          val target = host.snakes.firstOrNull { it.id == obj.targetId && it.alive && !it.isInvisible() }
            ?: owner?.let { findNearestEnemy(it, host.snakes, 460f) }?.also { obj.targetId = it.id }
          val desiredAngle = if (target != null) {
            atan2(target.headY - obj.y, target.headX - obj.x)
          } else obj.angle
          obj.angle = desiredAngle
          obj.x += cos(desiredAngle) * 290f * dt
          obj.y += sin(desiredAngle) * 290f * dt

          if (target != null && hypot(target.headX - obj.x, target.headY - obj.y) < obj.radius + target.headRadius) {
            if (target.invulnerableTimer <= 0f && !target.isFlyingCarpet()) {
              if (target.hasBubbleShield()) {
                host.popBubbleShield(target, obj.x, obj.y)
              } else {
                target.slipTimer = 1.6f
                target.knockbackVx += cos(desiredAngle) * 420f
                target.knockbackVy += sin(desiredAngle) * 420f
                host.burstParticles(target.headX, target.headY, 0xFFF97316, 16)
                host.showFloatingText(target.headX, target.headY - 28f, "KUKURUYUK!", 0xFFFDE047, 1.25f)
              }
              iter.remove()
            }
          }
        }

        RareHazardKind.NUCLEAR_FART_CLOUD -> {
          val prog = 1f - (obj.life / obj.maxLife).coerceIn(0f, 1f)
          obj.radius = 52f + (obj.maxRadius - 52f) * min(1f, prog * 2.2f)
          for (snake in host.snakes) {
            if (!snake.alive || snake.id == obj.ownerId || (ownerTeam != 0 && snake.teamId == ownerTeam)) continue
            if (snake.invulnerableTimer > 0f || snake.isFlyingCarpet() || snake.isGhost()) continue
            if (hypot(snake.headX - obj.x, snake.headY - obj.y) < obj.radius + snake.headRadius) {
              snake.fleeGasTimer = 1.5f
              snake.fleeGasX = obj.x
              snake.fleeGasY = obj.y
            }
          }
        }

        RareHazardKind.ICE_WAVE, RareHazardKind.DANGDUT_WAVE, RareHazardKind.DIVINE_GLOVE_WAVE -> {
          val prog = 1f - (obj.life / obj.maxLife).coerceIn(0f, 1f)
          obj.radius = 36f + (obj.maxRadius - 36f) * prog
        }

        RareHazardKind.REMOTE_BEAM -> Unit
      }
    }
  }

  fun evaluateBotRareSkill(bot: SnakeEntity, host: Host, rng: Random) {
    val rare = bot.rareSkillId ?: return
    if (rare.isPassiveOncePerMatch || bot.rareCooldown > 0f || !bot.alive) return
    val enemy = findNearestEnemy(bot, host.snakes, rare.range.coerceAtLeast(240f))
    val wantUse = when (rare) {
      RareItemId.KARPET_SULTAN, RareItemId.BEBEK_SULTAN, RareItemId.JUBAH_TUYUL ->
        rng.nextFloat() < 0.08f
      RareItemId.JAM_MUNDUR ->
        bot.positionHistory.size >= 8 && bot.confuseTimer > 0f
      else -> enemy != null && rng.nextFloat() < (0.14f + bot.skillTier.comboChance * 0.16f)
    }
    if (wantUse) {
      activateRareSkill(bot, host, rng)
    }
  }

  private fun isValidEnemy(owner: SnakeEntity, other: SnakeEntity): Boolean {
    if (!other.alive || other.id == owner.id) return false
    if (owner.teamId != 0 && owner.teamId == other.teamId) return false
    if (other.invulnerableTimer > 0f || other.isInvisible() || other.isFlyingCarpet()) return false
    return true
  }

  private fun findNearestEnemy(owner: SnakeEntity, snakes: List<SnakeEntity>, maxRange: Float): SnakeEntity? {
    var best: SnakeEntity? = null
    var bestD = maxRange
    for (s in snakes) {
      if (!isValidEnemy(owner, s)) continue
      val d = hypot(s.headX - owner.headX, s.headY - owner.headY)
      if (d < bestD) {
        bestD = d
        best = s
      }
    }
    return best
  }

  private fun spawnObj(host: Host, factory: () -> RareArenaObject) {
    if (host.rareObjects.size >= MAX_RARE_OBJECTS) {
      host.rareObjects.removeAt(0)
    }
    host.rareObjects.add(factory())
  }
}
