package com.example.game.ai

import com.example.game.engine.ArenaEventState
import com.example.game.engine.ArenaHazard
import com.example.game.engine.HazardType
import com.example.game.engine.RupiahFood
import com.example.game.engine.SegmentRef
import com.example.game.engine.SnakeEntity
import com.example.game.engine.SpatialHashGrid
import com.example.game.model.AiPersonality
import com.example.game.model.AiSkillTier
import com.example.game.model.ArenaEventType
import com.example.game.model.ItemId
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Adjusts AI composition fairly based on recent player performance (no hidden cheating).
 */
class DifficultyDirector {
  var performanceScore: Float = 0.5f // 0..1

  fun recordMatch(finalRank: Int, totalPlayers: Int, kills: Int) {
    val rankNorm = if (totalPlayers > 1) {
      1f - ((finalRank - 1).toFloat() / (totalPlayers - 1).toFloat())
    } else 0.5f
    val killBonus = (kills.coerceAtMost(8) / 8f) * 0.25f
    val sample = (rankNorm * 0.75f + killBonus).coerceIn(0f, 1f)
    performanceScore = (performanceScore * 0.65f + sample * 0.35f).coerceIn(0.15f, 0.95f)
  }

  fun pickSkillTier(rng: Random): AiSkillTier {
    // Baseline: 25% Pemula, 35% Menengah, 25% Pintar, 12% Profesional, 3% Master
    val shift = (performanceScore - 0.5f) * 20f // -7..+9
    val wPemula = (25f - shift).coerceAtLeast(10f)
    val wMenengah = 35f
    val wPintar = (25f + shift * 0.55f).coerceAtLeast(15f)
    val wPro = (12f + shift * 0.35f).coerceAtLeast(5f)
    val wMaster = (3f + shift * 0.22f).coerceAtLeast(2f)
    val total = wPemula + wMenengah + wPintar + wPro + wMaster
    var roll = rng.nextFloat() * total
    if (roll < wPemula) return AiSkillTier.PEMULA
    roll -= wPemula
    if (roll < wMenengah) return AiSkillTier.MENENGAH
    roll -= wMenengah
    if (roll < wPintar) return AiSkillTier.PINTAR
    roll -= wPintar
    if (roll < wPro) return AiSkillTier.PROFESIONAL
    return AiSkillTier.MASTER
  }

  fun label(): String = when {
    performanceScore < 0.35f -> "Santai"
    performanceScore < 0.60f -> "Seimbang"
    performanceScore < 0.78f -> "Kompetitif"
    else -> "Tantangan Pro"
  }
}

/**
 * Behavior Tree + Utility AI controller with human-like perception limits,
 * reaction delay, personality traits, rival memory, and bot economy usage.
 */
class SnakeAiController {
  private val nearbySegments = ArrayList<SegmentRef>(64)
  private val nearbyFoods = ArrayList<RupiahFood>(48)

  fun updateBot(
    bot: SnakeEntity,
    dt: Float,
    snakes: List<SnakeEntity>,
    segmentGrid: SpatialHashGrid<SegmentRef>,
    foodGrid: SpatialHashGrid<RupiahFood>,
    hazards: List<ArenaHazard>,
    arenaRadius: Float,
    dangerRadius: Float,
    activeEvent: ArenaEventState?,
    rng: Random,
    onUseItem: (SnakeEntity, ItemId) -> Boolean,
  ) {
    if (!bot.alive) return

    // Bot economy shopper: spends its own wallet on items fitting its personality
    bot.botShopTimer -= dt
    if (bot.botShopTimer <= 0f) {
      bot.botShopTimer = 6f + rng.nextFloat() * 7f
      tryBotPurchase(bot, rng)
    }

    // Periodic utility check for item usage
    bot.aiItemDecisionTimer -= dt
    if (bot.aiItemDecisionTimer <= 0f) {
      bot.aiItemDecisionTimer = (0.85f + bot.skillTier.reactionDelaySec * 2f)
      evaluateItemUse(bot, snakes, hazards, activeEvent, rng, onUseItem)
    }

    // Throttled human reaction time for steering decisions
    bot.aiDecisionTimer -= dt
    if (bot.aiDecisionTimer > 0f) return
    bot.aiDecisionTimer = bot.skillTier.reactionDelaySec * (0.75f + rng.nextFloat() * 0.55f)

    val viewRadius = if (bot.isBoss) 780f else bot.skillTier.perceptionRadius
    segmentGrid.queryRadius(bot.headX, bot.headY, viewRadius * 0.78f, nearbySegments)
    foodGrid.queryRadius(bot.headX, bot.headY, viewRadius, nearbyFoods)

    // --- BEHAVIOR TREE NODE 1: Emergency boundary / danger zone survival ---
    val distCenter = hypot(bot.headX, bot.headY)
    val safeLimit = minOf(arenaRadius - 110f, dangerRadius - 95f)
    if (distCenter > safeLimit) {
      val toCenter = atan2(-bot.headY, -bot.headX)
      bot.targetAngle = toCenter + (rng.nextFloat() - 0.5f) * bot.skillTier.steeringNoise * 0.6f
      bot.isBoosting = distCenter > safeLimit + 65f && bot.boostEnergy > 25f
      bot.aiStateLabel = "EscapeZone"
      return
    }

    // --- BEHAVIOR TREE NODE 2: Intimidated by King Crown aura or huge rival ---
    val crownThreat = snakes.firstOrNull {
      it.alive && it.id != bot.id && !sameTeam(bot, it) && it.hasCrownAura() &&
        it.length < bot.length * 1.4f &&
        hypot(it.headX - bot.headX, it.headY - bot.headY) < 300f &&
        !bot.isBoss
    }
    if (crownThreat != null && bot.length < crownThreat.length) {
      val fleeAngle = atan2(bot.headY - crownThreat.headY, bot.headX - crownThreat.headX)
      bot.targetAngle = fleeAngle + (rng.nextFloat() - 0.5f) * bot.skillTier.steeringNoise
      bot.isBoosting = bot.boostEnergy > 30f
      bot.aiStateLabel = "FleeCrown"
      return
    }

    // --- BEHAVIOR TREE NODE 3: Utility scoring over candidate steering angles ---
    val bestFood = pickBestFood(bot, nearbyFoods, hazards)
    val huntTarget = pickHuntTarget(bot, snakes, viewRadius)
    val chest = hazards.firstOrNull {
      it.type == HazardType.GOLDEN_CHEST &&
        hypot(it.x - bot.headX, it.y - bot.headY) < viewRadius * 1.1f
    }

    val wantHunt = huntTarget != null && (
      bot.isBoss ||
        (bot.personality.aggression * 0.65f + (if ((bot.grudgeMap[huntTarget.id] ?: 0) > 0) 0.35f else 0f) >
          0.42f && bot.length >= huntTarget.length * 0.72f)
      )

    val desiredGoalAngle: Float
    var wantBoost = false

    when {
      chest != null && (bot.personality.greed > 0.45f || bot.isBoss) -> {
        desiredGoalAngle = atan2(chest.y - bot.headY, chest.x - bot.headX)
        wantBoost = bot.boostEnergy > 45f && hypot(chest.x - bot.headX, chest.y - bot.headY) < 280f
        bot.aiStateLabel = "LootChest"
      }
      wantHunt && huntTarget != null -> {
        // Predictive intercept scaled by skill tier (never exact future knowledge!)
        val lead = if (bot.skillTier.dodgeSkill > 0.7f) 65f else 25f
        val aimX = huntTarget.headX + cos(huntTarget.angle) * lead
        val aimY = huntTarget.headY + sin(huntTarget.angle) * lead
        // Tricky/pro bots aim slightly ahead to cut off path
        val cutOffset = if (bot.personality.trickiness > 0.6f) 38f else 0f
        val tx = aimX + cos(huntTarget.angle + 0.35f) * cutOffset
        val ty = aimY + sin(huntTarget.angle + 0.35f) * cutOffset
        desiredGoalAngle = atan2(ty - bot.headY, tx - bot.headX)
        val dist = hypot(huntTarget.headX - bot.headX, huntTarget.headY - bot.headY)
        wantBoost = dist in 90f..260f && bot.boostEnergy > 38f && bot.personality.bravery > 0.4f
        bot.aiStateLabel = if ((bot.grudgeMap[huntTarget.id] ?: 0) > 0) "Revenge" else "Hunt"
      }
      bestFood != null -> {
        desiredGoalAngle = atan2(bestFood.y - bot.headY, bestFood.x - bot.headX)
        val dist = hypot(bestFood.x - bot.headX, bestFood.y - bot.headY)
        wantBoost = bestFood.denomination.isRare && dist < 240f && bot.boostEnergy > 40f
        bot.aiStateLabel = "Forage"
      }
      activeEvent?.type == ArenaEventType.MONEY_RAIN -> {
        desiredGoalAngle = atan2(activeEvent.y - bot.headY, activeEvent.x - bot.headX)
        wantBoost = bot.boostEnergy > 50f
        bot.aiStateLabel = "MoneyRain"
      }
      else -> {
        // Gentle orbital wander
        val drift = (rng.nextFloat() - 0.5f) * 0.9f
        desiredGoalAngle = bot.angle + drift
        bot.aiStateLabel = "Explore"
      }
    }

    // Score 9 candidate angles balancing goal attraction vs obstacle avoidance
    var bestAngle = desiredGoalAngle
    var bestUtility = Float.NEGATIVE_INFINITY
    val feelerDist = 115f + bot.speed * 0.32f
    val offsets = floatArrayOf(0f, -0.35f, 0.35f, -0.72f, 0.72f, -1.15f, 1.15f, -1.65f, 1.65f)

    for (offset in offsets) {
      val cand = normalizeAngle(desiredGoalAngle + offset)
      val dirX = cos(cand)
      val dirY = sin(cand)
      val fx1 = bot.headX + dirX * (feelerDist * 0.55f)
      val fy1 = bot.headY + dirY * (feelerDist * 0.55f)
      val fx2 = bot.headX + dirX * feelerDist
      val fy2 = bot.headY + dirY * feelerDist

      var score = (1f - kotlin.math.abs(offset) / PI.toFloat()) * 45f

      // Boundary & danger penalty
      val fDist = hypot(fx2, fy2)
      if (fDist > safeLimit) {
        score -= (fDist - safeLimit) * 0.85f
      }

      // Body collision avoidance (unless ghost mode active)
      if (!bot.isGhost()) {
        val dodgeWeight = 90f * (0.45f + bot.skillTier.dodgeSkill * 0.75f)
        for (seg in nearbySegments) {
          if (seg.snake.id == bot.id) continue
          if (sameTeam(bot, seg.snake)) continue
          val d1 = hypot(fx1 - seg.x, fy1 - seg.y)
          val d2 = hypot(fx2 - seg.x, fy2 - seg.y)
          val hit = seg.snake.bodyRadius + bot.headRadius + 24f
          if (d1 < hit) score -= dodgeWeight * 1.6f
          else if (d2 < hit + 18f) score -= dodgeWeight * 0.85f
        }
      }

      // Hazard avoidance (banana peels, fart clouds, black holes)
      for (hz in hazards) {
        when (hz.type) {
          HazardType.BANANA_PEEL, HazardType.FART_CLOUD, HazardType.DRAGON_FLAME -> {
            val d = hypot(fx1 - hz.x, fy1 - hz.y)
            if (d < hz.radius + 32f) {
              score -= 55f * bot.personality.caution
            }
          }
          HazardType.BLACK_HOLE -> {
            if (hz.ownerId != bot.id) {
              val d = hypot(fx1 - hz.x, fy1 - hz.y)
              if (d < hz.radius + 80f) score -= 75f
            }
          }
          else -> Unit
        }
      }

      if (score > bestUtility) {
        bestUtility = score
        bestAngle = cand
      }
    }

    // Apply human-like steering noise & slight mistake chance for lower tiers
    val noise = (rng.nextFloat() - 0.5f) * bot.skillTier.steeringNoise
    bot.targetAngle = normalizeAngle(bestAngle + noise)
    bot.isBoosting = wantBoost && bestUtility > 5f
    bot.aiTargetX = bot.headX + cos(bot.targetAngle) * 120f
    bot.aiTargetY = bot.headY + sin(bot.targetAngle) * 120f
  }

  private fun pickBestFood(
    bot: SnakeEntity,
    foods: List<RupiahFood>,
    hazards: List<ArenaHazard>,
  ): RupiahFood? {
    var best: RupiahFood? = null
    var bestScore = Float.NEGATIVE_INFINITY
    for (food in foods) {
      val d = hypot(food.x - bot.headX, food.y - bot.headY)
      if (d < 4f) continue
      var hazardPenalty = 0f
      for (hz in hazards) {
        if (hz.type == HazardType.BLACK_HOLE && hz.ownerId != bot.id &&
          hypot(food.x - hz.x, food.y - hz.y) < hz.radius * 0.8f
        ) {
          hazardPenalty += 60f
        }
      }
      val valueWeight = food.denomination.points * (1.2f + bot.personality.greed * 0.8f)
      val score = (valueWeight * 3.5f) / (d * 0.045f + 1.5f) - hazardPenalty
      if (score > bestScore) {
        bestScore = score
        best = food
      }
    }
    return best
  }

  private fun pickHuntTarget(
    bot: SnakeEntity,
    snakes: List<SnakeEntity>,
    viewRadius: Float,
  ): SnakeEntity? {
    var best: SnakeEntity? = null
    var bestScore = Float.NEGATIVE_INFINITY
    for (other in snakes) {
      if (!other.alive || other.id == bot.id || other.isGhost()) continue
      if (sameTeam(bot, other)) continue
      val d = hypot(other.headX - bot.headX, other.headY - bot.headY)
      if (d > viewRadius) continue
      val grudge = (bot.grudgeMap[other.id] ?: 0) * 35f
      val sizeEdge = if (bot.length > other.length) 25f else -10f
      val wealthBait = (other.wallet / 25_000f).coerceAtMost(45f)
      val score = grudge + sizeEdge + wealthBait - d * 0.11f
      if (score > bestScore) {
        bestScore = score
        best = other
      }
    }
    return best
  }

  private fun evaluateItemUse(
    bot: SnakeEntity,
    snakes: List<SnakeEntity>,
    hazards: List<ArenaHazard>,
    activeEvent: ArenaEventState?,
    rng: Random,
    onUseItem: (SnakeEntity, ItemId) -> Boolean,
  ) {
    if (bot.inventory.isEmpty()) return

    val nearestEnemy = snakes
      .filter { it.alive && it.id != bot.id && !sameTeam(bot, it) }
      .minByOrNull { hypot(it.headX - bot.headX, it.headY - bot.headY) }
    val enemyDist = nearestEnemy?.let { hypot(it.headX - bot.headX, it.headY - bot.headY) } ?: 9999f

    for (item in bot.inventory.toList()) {
      if ((bot.cooldowns[item] ?: 0f) > 0f) continue
      val trigger = when (item) {
        ItemId.BUBBLE_SHIELD -> enemyDist < 140f && bot.personality.caution > 0.35f
        ItemId.GHOST_MODE -> enemyDist < 120f && (bot.length < (nearestEnemy?.length ?: 0) || bot.aiStateLabel == "EscapeZone")
        ItemId.RUPIAH_MAGNET -> activeEvent?.type == ArenaEventType.GOLDEN_TREASURE || activeEvent?.type == ArenaEventType.MONEY_RAIN || rng.nextFloat() < 0.22f
        ItemId.BOXING_GLOVE -> enemyDist < 190f
        ItemId.BANANA_PEEL -> enemyDist < 180f && rng.nextFloat() < 0.55f
        ItemId.FART_BOMB -> enemyDist < 200f && rng.nextFloat() < 0.5f
        ItemId.SHOCK_SPRING, ItemId.BUTT_ROCKET -> (enemyDist < 150f || bot.aiStateLabel == "Hunt" || bot.aiStateLabel == "LootChest") && rng.nextFloat() < 0.55f
        ItemId.KING_CROWN -> bot.length >= 22 && enemyDist < 280f
        ItemId.RAINBOW_LIGHTNING -> enemyDist < 230f && rng.nextFloat() < bot.skillTier.comboChance + 0.25f
        ItemId.BLACK_HOLE -> enemyDist < 280f && rng.nextFloat() < 0.45f
        ItemId.DRAGON_BREATH -> enemyDist < 260f && rng.nextFloat() < 0.55f
      }
      if (trigger && onUseItem(bot, item)) {
        break
      }
    }

    // Ignore unused hazards warning by referencing active danger count subtly
    if (hazards.isEmpty() && bot.isBoss && rng.nextFloat() < 0.1f) {
      bot.aiStateLabel = "BossPatrol"
    }
  }

  private fun tryBotPurchase(bot: SnakeEntity, rng: Random) {
    if (bot.inventory.size >= 3 || bot.wallet < 70_000L) return
    val preferred = when (bot.personality) {
      AiPersonality.AGRESIF, AiPersonality.PEMBURU -> listOf(ItemId.BOXING_GLOVE, ItemId.BUTT_ROCKET, ItemId.DRAGON_BREATH, ItemId.RAINBOW_LIGHTNING)
      AiPersonality.DEFENSIF -> listOf(ItemId.BUBBLE_SHIELD, ItemId.GHOST_MODE, ItemId.SHOCK_SPRING)
      AiPersonality.LICIK -> listOf(ItemId.BANANA_PEEL, ItemId.FART_BOMB, ItemId.GHOST_MODE, ItemId.BLACK_HOLE)
      AiPersonality.PENJELAJAH, AiPersonality.PEMULA -> listOf(ItemId.RUPIAH_MAGNET, ItemId.BANANA_PEEL, ItemId.SHOCK_SPRING)
      AiPersonality.PROFESIONAL, AiPersonality.MASTER -> listOf(ItemId.KING_CROWN, ItemId.BUTT_ROCKET, ItemId.RAINBOW_LIGHTNING, ItemId.RUPIAH_MAGNET, ItemId.BUBBLE_SHIELD)
    }
    val affordable = preferred.filter { it.price <= bot.wallet && it !in bot.inventory }
    val pick = affordable.getOrNull(rng.nextInt(max(1, affordable.size))) ?: return
    if (bot.wallet >= pick.price) {
      bot.wallet -= pick.price
      bot.inventory.add(pick)
    }
  }

  private fun sameTeam(a: SnakeEntity, b: SnakeEntity): Boolean =
    a.teamId != 0 && a.teamId == b.teamId

  companion object {
    fun normalizeAngle(rad: Float): Float {
      if (!rad.isFinite()) return 0f
      val pi = PI.toFloat()
      val twoPi = pi * 2f
      var a = rad % twoPi
      if (a > pi) a -= twoPi
      if (a < -pi) a += twoPi
      return a
    }
  }
}
