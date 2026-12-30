package com.example.game.revenge

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

enum class RevengeSoundType {
  BELL,
  PUNCH,
  COUNTER,
  BOUNCE,
  CHEER,
  KO,
  FLEE,
  BLOCK,
  TAUNT,
}

class DuelFighterState(
  val name: String,
  val isPlayer: Boolean,
  val headHex: Long,
  val bodyHex: Long,
  val stripeHex: Long,
  val hasCrown: Boolean,
  val archetype: DuelFighterAiArchetype = DuelFighterAiArchetype.PRO,
) {
  var hp: Float = 100f
  val maxHp: Float = 100f
  var stamina: Float = 100f
  val maxStamina: Float = 100f
  var x: Float = if (isPlayer) -120f else 120f
  var knockbackX: Float = 0f
  var action: DuelAction = DuelAction.IDLE
  var actionTimer: Float = 0f
  var actionDuration: Float = 0f
  var hitApplied: Boolean = false
  var cooldownTimer: Float = 0f
  var comboCount: Int = 0
  var comboWindowTimer: Float = 0f
  var maxCombo: Int = 0
  var countersLanded: Int = 0
  var dizzyStarsTimer: Float = 0f
  var hitFlashTimer: Float = 0f
  var aiThinkTimer: Float = 0.45f
  var expression: String = "SERIOUS" // SERIOUS, ANGRY, OUCH, SMUG, SCARED, KO, HAPPY

  val isBusy: Boolean get() = actionTimer > 0f && action != DuelAction.IDLE && action != DuelAction.GUARD
  val isDodging: Boolean get() = action == DuelAction.DODGE && actionTimer > 0f
  val isGuarding: Boolean get() = action == DuelAction.GUARD && actionTimer > 0f
  val isStunned: Boolean get() = action == DuelAction.STUNNED && actionTimer > 0f
  val isAttacking: Boolean get() = (action == DuelAction.JAB_LEFT || action == DuelAction.HOOK_RIGHT) && actionTimer > 0f
}

data class DuelStarParticle(
  var active: Boolean = false,
  var x: Float = 0f,
  var y: Float = 0f,
  var vx: Float = 0f,
  var vy: Float = 0f,
  var size: Float = 8f,
  var colorHex: Long = 0xFFFDE047,
  var life: Float = 0.5f,
  var maxLife: Float = 0.5f,
)

data class DuelPopText(
  var active: Boolean = false,
  var x: Float = 0f,
  var y: Float = 0f,
  var text: String = "",
  var colorHex: Long = 0xFFFFFFFF,
  var life: Float = 0.9f,
  var maxLife: Float = 0.9f,
)

/**
 * Pure Kotlin 60Hz 1v1 ghost boxing simulation engine for GENDEV REVENGE ARENA.
 * Completely decoupled from UI, Rendering, and Database.
 */
class RevengeDuelEngine(
  val playerSnapshot: DuelFighterSnapshot,
  val opponentSnapshot: DuelFighterSnapshot,
  val playerGlove: BoxingGloveCosmetic = RevengeCatalog.gloves.first(),
  val playerCostume: GhostCostumeCosmetic = RevengeCatalog.costumes.first(),
  val playerHitEffect: HitEffectCosmetic = RevengeCatalog.hitEffects.first(),
  val alreadyEarnedBonusToday: Long = 0L,
  val mainMatchDurationSec: Float = 30f,
  private val rng: Random = Random.Default,
  forcedArchetype: DuelFighterAiArchetype? = null,
) {
  companion object {
    const val FIXED_DT = 1f / 60f
    const val ATTACK_RANGE = 235f
    const val RING_HALF_WIDTH = 215f
  }

  val opponentArchetype: DuelFighterAiArchetype = forcedArchetype
    ?: RevengeCatalog.mapArchetype(opponentSnapshot.personality, opponentSnapshot.skillTier)

  val player = DuelFighterState(
    name = playerSnapshot.name,
    isPlayer = true,
    headHex = playerSnapshot.headHex,
    bodyHex = playerSnapshot.bodyHex,
    stripeHex = playerSnapshot.stripeHex,
    hasCrown = playerSnapshot.hasCrown,
  )

  val opponent = DuelFighterState(
    name = opponentSnapshot.name,
    isPlayer = false,
    headHex = opponentSnapshot.headHex,
    bodyHex = opponentSnapshot.bodyHex,
    stripeHex = opponentSnapshot.stripeHex,
    hasCrown = opponentSnapshot.hasCrown,
    archetype = opponentArchetype,
  )

  var timeRemainingSec: Float = RevengeCatalog.DUEL_DURATION_SEC
  var elapsedSec: Float = 0f
  var isFinished: Boolean = false
  var result: DuelResult? = null
  var commentary: String = RevengeCatalog.commentaryStart[rng.nextInt(RevengeCatalog.commentaryStart.size)]
  var commentaryTimer: Float = 2.6f
  var screenShake: Float = 0f
  var crowdExcitement: Float = 0.25f // 0..1 animates ghost spectators!
  var fleeTriggered: Boolean = false
  var pendingPlayerGuard: Boolean = false

  val particles = ArrayList<DuelStarParticle>(36).apply { repeat(36) { add(DuelStarParticle()) } }
  val popTexts = ArrayList<DuelPopText>(12).apply { repeat(12) { add(DuelPopText()) } }
  val soundQueue = ArrayList<RevengeSoundType>(8)

  init {
    soundQueue.add(RevengeSoundType.BELL)
    // Coward archetype may immediately announce reluctance
    if (opponentArchetype == DuelFighterAiArchetype.COWARD) {
      opponent.expression = "SCARED"
    } else if (opponentArchetype == DuelFighterAiArchetype.ARROGANT) {
      opponent.expression = "SMUG"
    }
  }

  fun playerJabLeft(): Boolean = triggerAttack(player, DuelAction.JAB_LEFT)
  fun playerHookRight(): Boolean = triggerAttack(player, DuelAction.HOOK_RIGHT)
  fun playerDodge(): Boolean = triggerDodge(player)
  fun setPlayerGuard(holding: Boolean) {
    pendingPlayerGuard = holding
    if (holding && !player.isBusy && !player.isStunned && !isFinished) {
      player.action = DuelAction.GUARD
      player.actionTimer = 0.25f
      player.expression = "SERIOUS"
    } else if (!holding && player.action == DuelAction.GUARD) {
      player.action = DuelAction.IDLE
      player.actionTimer = 0f
    }
  }

  fun triggerAttack(fighter: DuelFighterState, type: DuelAction): Boolean {
    if (isFinished || fighter.isBusy || fighter.isStunned || fighter.cooldownTimer > 0f) return false
    val staminaCost = if (type == DuelAction.JAB_LEFT) 14f else 22f
    if (fighter.stamina < staminaCost) return false

    fighter.stamina = max(0f, fighter.stamina - staminaCost)
    fighter.action = type
    val dur = if (type == DuelAction.JAB_LEFT) 0.28f else 0.38f
    fighter.actionDuration = dur
    fighter.actionTimer = dur
    fighter.hitApplied = false
    fighter.cooldownTimer = if (type == DuelAction.JAB_LEFT) 0.20f else 0.32f
    fighter.expression = "ANGRY"
    return true
  }

  fun triggerDodge(fighter: DuelFighterState): Boolean {
    if (isFinished || fighter.isBusy || fighter.isStunned || fighter.cooldownTimer > 0f) return false
    val cost = 18f
    if (fighter.stamina < cost) return false
    fighter.stamina = max(0f, fighter.stamina - cost)
    fighter.action = DuelAction.DODGE
    fighter.actionDuration = 0.36f
    fighter.actionTimer = 0.36f
    fighter.cooldownTimer = 0.28f
    fighter.knockbackX = if (fighter.isPlayer) -155f else 155f
    fighter.expression = "SERIOUS"
    return true
  }

  fun triggerTaunt(fighter: DuelFighterState) {
    if (isFinished || fighter.isBusy || fighter.isStunned) return
    fighter.action = DuelAction.TAUNT
    fighter.actionDuration = 0.85f
    fighter.actionTimer = 0.85f
    fighter.expression = "SMUG"
    soundQueue.add(RevengeSoundType.TAUNT)
    setComment(RevengeCatalog.commentaryTaunt[rng.nextInt(RevengeCatalog.commentaryTaunt.size)])
    spawnPopText(fighter.x, -95f, "WLEE!", 0xFFFDE047)
  }

  fun step(dt: Float = FIXED_DT) {
    if (isFinished) return
    val clamped = dt.coerceIn(0f, 0.05f)
    elapsedSec += clamped
    timeRemainingSec = max(0f, timeRemainingSec - clamped)
    screenShake = max(0f, screenShake - clamped * 28f)
    crowdExcitement = max(0.20f, crowdExcitement - clamped * 0.25f)

    if (commentaryTimer > 0f) {
      commentaryTimer -= clamped
    }

    if (pendingPlayerGuard && !player.isBusy && !player.isStunned) {
      player.action = DuelAction.GUARD
      player.actionTimer = 0.2f
    }

    updateOpponentAi(clamped)
    updateFighter(player, clamped)
    updateFighter(opponent, clamped)

    // Symmetric 2-phase hit resolution so simultaneous punches clash fairly (no player-first bias!)
    val pHit = evaluateHit(player, opponent)
    val oHit = evaluateHit(opponent, player)
    if (pHit != null) applyHit(pHit)
    if (oHit != null) applyHit(oHit)
    keepInRingAndSeparate()
    updateEffects(clamped)

    // Check KO or flee or timeout
    when {
      fleeTriggered && opponent.x >= RING_HALF_WIDTH - 24f -> {
        finishDuel(DuelOutcome.OPPONENT_FLED)
      }
      player.hp <= 0f && opponent.hp <= 0f -> {
        finishDuel(DuelOutcome.DRAW)
      }
      opponent.hp <= 0f -> {
        finishDuel(DuelOutcome.WIN)
      }
      player.hp <= 0f -> {
        finishDuel(DuelOutcome.LOSE)
      }
      timeRemainingSec <= 0f -> {
        val outcome = when {
          abs(player.hp - opponent.hp) < 1f -> DuelOutcome.DRAW
          player.hp > opponent.hp -> DuelOutcome.WIN
          else -> DuelOutcome.LOSE
        }
        finishDuel(outcome)
      }
    }
  }

  private fun updateFighter(f: DuelFighterState, dt: Float) {
    if (f.cooldownTimer > 0f) f.cooldownTimer = max(0f, f.cooldownTimer - dt)
    if (f.dizzyStarsTimer > 0f) f.dizzyStarsTimer = max(0f, f.dizzyStarsTimer - dt)
    if (f.hitFlashTimer > 0f) f.hitFlashTimer = max(0f, f.hitFlashTimer - dt)
    if (f.comboWindowTimer > 0f) {
      f.comboWindowTimer -= dt
      if (f.comboWindowTimer <= 0f) f.comboCount = 0
    }

    // Regenerate stamina slower while guarding
    val regenRate = if (f.isGuarding) 9f else 24f
    f.stamina = min(f.maxStamina, f.stamina + regenRate * dt)

    if (f.actionTimer > 0f) {
      f.actionTimer -= dt
      if (f.actionTimer <= 0f && f.action != DuelAction.FLEE && f.action != DuelAction.KO && f.action != DuelAction.VICTORY) {
        f.action = DuelAction.IDLE
        f.expression = if (f.hp < 35f) "SCARED" else "SERIOUS"
      }
    }

    // Apply knockback & natural center-drift spacing
    f.x += f.knockbackX * dt
    f.knockbackX *= 0.84f

    if (f.action == DuelAction.FLEE) {
      f.x += 230f * dt
      f.expression = "SCARED"
    } else if (!f.isStunned && !f.isDodging) {
      val homeX = if (f.isPlayer) -92f else 92f
      f.x += (homeX - f.x) * dt * 2.6f
    }
  }

  private data class PendingDuelHit(
    val attacker: DuelFighterState,
    val defender: DuelFighterState,
    val attackAction: DuelAction,
    val isCounter: Boolean,
    val defenderDodging: Boolean,
    val defenderGuarding: Boolean,
  )

  private fun evaluateHit(attacker: DuelFighterState, defender: DuelFighterState): PendingDuelHit? {
    if (!attacker.isAttacking || attacker.hitApplied) return null
    val progress = 1f - (attacker.actionTimer / attacker.actionDuration.coerceAtLeast(0.01f))
    if (progress < 0.35f) return null
    attacker.hitApplied = true

    val dist = abs(defender.x - attacker.x)
    // Rookie AI whiffs occasionally for comedy!
    val rookieWhiff = !attacker.isPlayer && attacker.archetype == DuelFighterAiArchetype.ROOKIE && rng.nextFloat() < 0.28f
    if (dist > ATTACK_RANGE || rookieWhiff) {
      spawnPopText((attacker.x + defender.x) / 2f, -68f, "MELESET!", 0xFF94A3B8)
      return null
    }

    val isCounter = defender.isAttacking || defender.action == DuelAction.TAUNT
    return PendingDuelHit(
      attacker = attacker,
      defender = defender,
      attackAction = attacker.action,
      isCounter = isCounter,
      defenderDodging = defender.isDodging,
      defenderGuarding = defender.isGuarding,
    )
  }

  private fun applyHit(hit: PendingDuelHit) {
    val attacker = hit.attacker
    val defender = hit.defender

    if (hit.defenderDodging) {
      spawnPopText(defender.x, -82f, "WUSHH! HINDAR!", 0xFF38BDF8)
      // Reward clean dodge with bonus stamina for counter-attack!
      defender.stamina = min(defender.maxStamina, defender.stamina + 16f)
      soundQueue.add(RevengeSoundType.BOUNCE)
      return
    }

    var damage = if (hit.attackAction == DuelAction.JAB_LEFT) 10f else 17f
    if (hit.isCounter) {
      damage *= 1.45f
      attacker.countersLanded++
      soundQueue.add(RevengeSoundType.COUNTER)
    }

    if (hit.defenderGuarding) {
      damage *= 0.28f
      defender.stamina = max(0f, defender.stamina - 8f)
      defender.knockbackX = if (defender.isPlayer) -90f else 90f
      spawnPopText(defender.x, -76f, "TAHAN!", 0xFF67E8F9)
      soundQueue.add(RevengeSoundType.BLOCK)
    } else {
      attacker.comboCount = if (attacker.comboWindowTimer > 0f) attacker.comboCount + 1 else 1
      attacker.comboWindowTimer = 2.0f
      attacker.maxCombo = max(attacker.maxCombo, attacker.comboCount)
      if (attacker.comboCount >= 3) {
        damage += 4f
      }
      defender.dizzyStarsTimer = if (hit.attackAction == DuelAction.HOOK_RIGHT || hit.isCounter) 1.0f else 0.4f
      defender.hitFlashTimer = 0.16f
      defender.action = DuelAction.STUNNED
      defender.actionDuration = if (hit.attackAction == DuelAction.HOOK_RIGHT) 0.34f else 0.20f
      defender.actionTimer = defender.actionDuration
      defender.expression = "OUCH"
      defender.knockbackX = (if (defender.isPlayer) -1f else 1f) * (if (hit.attackAction == DuelAction.HOOK_RIGHT) 320f else 190f)
      screenShake = if (hit.isCounter || hit.attackAction == DuelAction.HOOK_RIGHT) 11f else 6f
      crowdExcitement = min(1f, crowdExcitement + 0.32f)
      burstStars(defender.x, -30f, if (attacker.isPlayer) playerHitEffect.sparkHex else 0xFFFDE047, if (hit.isCounter) 10 else 6)
      val hitLabel = when {
        hit.isCounter -> "COUNTER! -${damage.toInt()}"
        attacker.comboCount >= 3 -> "KOMBO x${attacker.comboCount}! -${damage.toInt()}"
        hit.attackAction == DuelAction.HOOK_RIGHT -> "POW! -${damage.toInt()}"
        else -> "BUK! -${damage.toInt()}"
      }
      spawnPopText(defender.x, -86f, hitLabel, if (hit.isCounter) 0xFFFDE047 else 0xFFFB7185)
      if (!hit.isCounter) soundQueue.add(RevengeSoundType.PUNCH)
      if (rng.nextFloat() < 0.45f) {
        setComment(RevengeCatalog.commentaryHit[rng.nextInt(RevengeCatalog.commentaryHit.size)])
      }
    }

    defender.hp = max(0f, defender.hp - damage)
  }

  private fun updateOpponentAi(dt: Float) {
    if (fleeTriggered) return
    opponent.aiThinkTimer -= dt
    if (opponent.aiThinkTimer > 0f) return

    val dist = abs(player.x - opponent.x)

    // Coward AI may flee when low HP or randomly early in the match!
    if (opponentArchetype == DuelFighterAiArchetype.COWARD &&
      (opponent.hp < 55f || (elapsedSec > 5.5f && rng.nextFloat() < 0.28f))
    ) {
      fleeTriggered = true
      opponent.action = DuelAction.FLEE
      opponent.actionTimer = 5f
      setComment(RevengeCatalog.commentaryFlee[rng.nextInt(RevengeCatalog.commentaryFlee.size)])
      soundQueue.add(RevengeSoundType.FLEE)
      spawnPopText(opponent.x, -92f, "KABURRR!", 0xFFC084FC)
      return
    }

    when (opponentArchetype) {
      DuelFighterAiArchetype.ROOKIE -> {
        opponent.aiThinkTimer = 0.72f + rng.nextFloat() * 0.45f
        val roll = rng.nextFloat()
        if (roll < 0.55f) triggerAttack(opponent, DuelAction.JAB_LEFT)
        else if (roll < 0.80f) triggerAttack(opponent, DuelAction.HOOK_RIGHT)
        else triggerDodge(opponent)
      }
      DuelFighterAiArchetype.AGGRESSIVE -> {
        opponent.aiThinkTimer = 0.36f + rng.nextFloat() * 0.24f
        if (dist <= ATTACK_RANGE && rng.nextFloat() < 0.82f) {
          val move = if (rng.nextFloat() < 0.58f) DuelAction.JAB_LEFT else DuelAction.HOOK_RIGHT
          triggerAttack(opponent, move)
        } else {
          triggerDodge(opponent)
        }
      }
      DuelFighterAiArchetype.DEFENSIVE -> {
        opponent.aiThinkTimer = 0.45f + rng.nextFloat() * 0.25f
        if (player.isAttacking && rng.nextFloat() < 0.68f) {
          if (rng.nextBoolean()) {
            triggerDodge(opponent)
          } else {
            opponent.action = DuelAction.GUARD
            opponent.actionTimer = 0.55f
          }
        } else if (rng.nextFloat() < 0.48f) {
          triggerAttack(opponent, DuelAction.JAB_LEFT)
        }
      }
      DuelFighterAiArchetype.PRO -> {
        opponent.aiThinkTimer = 0.34f + rng.nextFloat() * 0.20f
        when {
          player.isAttacking && rng.nextFloat() < 0.58f -> triggerDodge(opponent)
          player.isStunned || player.action == DuelAction.TAUNT -> triggerAttack(opponent, DuelAction.HOOK_RIGHT)
          opponent.comboCount == 1 -> triggerAttack(opponent, DuelAction.HOOK_RIGHT)
          else -> triggerAttack(opponent, DuelAction.JAB_LEFT)
        }
      }
      DuelFighterAiArchetype.COWARD -> {
        opponent.aiThinkTimer = 0.55f + rng.nextFloat() * 0.3f
        if (player.isAttacking) triggerDodge(opponent)
        else triggerAttack(opponent, DuelAction.JAB_LEFT)
      }
      DuelFighterAiArchetype.ARROGANT -> {
        opponent.aiThinkTimer = 0.48f + rng.nextFloat() * 0.32f
        val roll = rng.nextFloat()
        if (roll < 0.26f && opponent.hp > 40f) {
          triggerTaunt(opponent)
        } else if (roll < 0.72f) {
          triggerAttack(opponent, DuelAction.HOOK_RIGHT)
        } else {
          triggerAttack(opponent, DuelAction.JAB_LEFT)
        }
      }
    }
  }

  private fun keepInRingAndSeparate() {
    val minGap = 92f
    player.x = player.x.coerceIn(-RING_HALF_WIDTH, RING_HALF_WIDTH)
    if (!fleeTriggered) {
      opponent.x = opponent.x.coerceIn(-RING_HALF_WIDTH, RING_HALF_WIDTH)
      if (opponent.x - player.x < minGap) {
        val mid = (player.x + opponent.x) / 2f
        val left = (mid - minGap / 2f).coerceIn(-RING_HALF_WIDTH, RING_HALF_WIDTH - minGap)
        val right = (left + minGap).coerceAtMost(RING_HALF_WIDTH)
        player.x = left
        opponent.x = right
      }
    }
  }

  private fun updateEffects(dt: Float) {
    for (p in particles) {
      if (!p.active) continue
      p.x += p.vx * dt
      p.y += p.vy * dt
      p.vy += 180f * dt
      p.life -= dt
      if (p.life <= 0f) p.active = false
    }
    for (t in popTexts) {
      if (!t.active) continue
      t.y -= 42f * dt
      t.life -= dt
      if (t.life <= 0f) t.active = false
    }
  }

  private fun burstStars(x: Float, y: Float, colorHex: Long, count: Int) {
    var spawned = 0
    for (p in particles) {
      if (p.active) continue
      val a = rng.nextFloat() * 6.28f
      val spd = 85f + rng.nextFloat() * 175f
      p.active = true
      p.x = x
      p.y = y
      p.vx = kotlin.math.cos(a) * spd
      p.vy = kotlin.math.sin(a) * spd - 60f
      p.size = 6f + rng.nextFloat() * 5f
      p.colorHex = colorHex
      p.life = 0.45f + rng.nextFloat() * 0.25f
      p.maxLife = p.life
      spawned++
      if (spawned >= count) break
    }
  }

  private fun spawnPopText(x: Float, y: Float, text: String, colorHex: Long) {
    val slot = popTexts.firstOrNull { !it.active } ?: popTexts.first()
    slot.active = true
    slot.x = x
    slot.y = y
    slot.text = text
    slot.colorHex = colorHex
    slot.life = 0.85f
    slot.maxLife = 0.85f
  }

  private fun setComment(msg: String) {
    commentary = msg
    commentaryTimer = 2.2f
  }

  fun drainSounds(): List<RevengeSoundType> {
    if (soundQueue.isEmpty()) return emptyList()
    val copy = ArrayList(soundQueue)
    soundQueue.clear()
    return copy
  }

  fun finishDuel(outcome: DuelOutcome): DuelResult {
    if (result != null) return result!!
    isFinished = true
    crowdExcitement = 1f
    when (outcome) {
      DuelOutcome.WIN -> {
        player.action = DuelAction.VICTORY
        player.expression = "HAPPY"
        opponent.action = DuelAction.KO
        opponent.expression = "KO"
        setComment(RevengeCatalog.commentaryWin[rng.nextInt(RevengeCatalog.commentaryWin.size)])
        soundQueue.add(RevengeSoundType.CHEER)
        soundQueue.add(RevengeSoundType.KO)
      }
      DuelOutcome.LOSE -> {
        player.action = DuelAction.KO
        player.expression = "KO"
        opponent.action = DuelAction.VICTORY
        opponent.expression = "SMUG"
        setComment("WADUH! KENA MENTAL! ${opponent.name} MENANG!")
        soundQueue.add(RevengeSoundType.KO)
      }
      DuelOutcome.DRAW -> {
        player.action = DuelAction.KO
        opponent.action = DuelAction.KO
        player.expression = "KO"
        opponent.expression = "KO"
        setComment(RevengeCatalog.commentaryDoubleKo)
        soundQueue.add(RevengeSoundType.KO)
      }
      DuelOutcome.OPPONENT_FLED -> {
        player.action = DuelAction.VICTORY
        player.expression = "HAPPY"
        setComment("${opponent.name} KABUR! TUKANG KABUR!")
        soundQueue.add(RevengeSoundType.CHEER)
      }
    }

    val bonus = RevengeCatalog.computeBalancedBonus(
      outcome = outcome,
      alreadyEarnedToday = alreadyEarnedBonusToday,
      matchDurationSec = mainMatchDurationSec,
    )
    val res = DuelResult(
      outcome = outcome,
      opponentName = opponent.name,
      opponentArchetype = opponentArchetype,
      playerHpLeft = player.hp.toInt(),
      opponentHpLeft = opponent.hp.toInt(),
      bonusRupiah = bonus,
      commentary = commentary,
      maxCombo = player.maxCombo,
      countersLanded = player.countersLanded,
      durationSec = elapsedSec,
    )
    result = res
    return res
  }
}
