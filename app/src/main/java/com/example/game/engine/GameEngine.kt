package com.example.game.engine

import com.example.game.ai.DifficultyDirector
import com.example.game.ai.SnakeAiController
import com.example.game.model.AiPersonality
import com.example.game.model.AiSkillTier
import com.example.game.model.ArenaEventType
import com.example.game.model.BossDef
import com.example.game.model.GameCatalog
import com.example.game.model.GameMode
import com.example.game.model.ItemCombo
import com.example.game.model.ItemId
import com.example.game.model.PetCompanion
import com.example.game.model.RupiahDenomination
import com.example.game.model.SnakeSkin
import com.example.game.model.formatRupiah
import com.example.game.rare.RareArenaObject
import com.example.game.rare.RareItemId
import com.example.game.rare.RareSkillProcessor
import com.example.game.revenge.DoubleKoInfo
import com.example.game.revenge.DuelFighterSnapshot
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin fixed-timestep 60Hz game simulation engine.
 * Completely decoupled from Compose UI, Rendering, and Room.
 */
class GameEngine(
  val mode: GameMode,
  private val playerName: String,
  private val playerSkin: SnakeSkin,
  private val playerPet: PetCompanion,
  private val startingLoadout: List<ItemId>,
  private val bankBalance: Long,
  private val playerTeamChoice: Int = 1, // 1 = Red, 2 = Blue for Team Battle
  private val selectedBoss: BossDef = GameCatalog.bosses.first(),
  private val difficultyDirector: DifficultyDirector = DifficultyDirector(),
  private val maxParticles: Int = 100,
  private val rng: Random = Random.Default,
  private val existingGrudges: Map<String, Int> = emptyMap(),
  private val playerRareSkill: RareItemId? = null,
) {
  companion object {
    const val FIXED_DT = 1f / 60f
    private const val MAX_DROPPED_FOOD_PER_DEATH = 38
    private const val TURN_RATE = 4.6f
  }

  val arenaRadius: Float = mode.arenaRadius
  var dangerRadius: Float = mode.arenaRadius
  var elapsedSec: Float = 0f
  var isPaused: Boolean = false
  var isMatchOver: Boolean = false
  var matchResult: MatchResult? = null

  private var nextSnakeId = 1
  private var nextFoodId = 1
  private var nextHazardId = 1
  private var eventSpawnTimer = if (mode == GameMode.CHAOS) 8f else 15f
  private var replayRecordTimer = 0f
  private var deathDelayTimer = 0f
  private var killerName: String? = null
  private var killerSnakeSnapshot: DuelFighterSnapshot? = null
  var doubleKoInfo: DoubleKoInfo? = null
  var isDoubleKoSlowMo: Boolean = false
  var awaitingDuelChoice: Boolean = false
  var doubleKoReadyForOverlay: Boolean = false
  private var doubleKoSlowMoTimer: Float = 0f
  private var bossDefeated = false
  private var bossMaxLengthRef = selectedBoss.startLength
  private var bannerTimer = 0f
  var bannerNotice: String? = null

  val snakes = ArrayList<SnakeEntity>(20)
  val foods = ArrayList<RupiahFood>(260)
  val hazards = ArrayList<ArenaHazard>(48)
  val replayFrames = ArrayList<ReplayFrame>(90)
  val defeatedRivals = ArrayList<String>(16)
  val soundQueue = ArrayList<SoundEvent>(16)
  val rareObjects = ArrayList<RareArenaObject>(24)
  private var nextRareObjId = 1
  var activeEvent: ArenaEventState? = null

  private val rareHost = object : RareSkillProcessor.Host {
    override val arenaRadius: Float get() = this@GameEngine.arenaRadius
    override val snakes: List<SnakeEntity> get() = this@GameEngine.snakes
    override val rareObjects: MutableList<RareArenaObject> get() = this@GameEngine.rareObjects
    override fun nextRareObjectId(): Int = nextRareObjId++
    override fun burstParticles(x: Float, y: Float, colorHex: Long, count: Int) =
      this@GameEngine.burstParticles(x, y, colorHex, count)
    override fun showFloatingText(x: Float, y: Float, text: String, colorHex: Long, scale: Float) =
      this@GameEngine.showFloatingText(x, y, text, colorHex, scale)
    override fun showBanner(message: String) = this@GameEngine.showBanner(message)
    override fun addSound(event: SoundEvent) { soundQueue.add(event) }
    override fun popBubbleShield(snake: SnakeEntity, hitX: Float, hitY: Float) =
      this@GameEngine.popBubbleShield(snake, hitX, hitY)
  }

  val particlePool = ObjectPool(
    capacity = 180,
    factory = { Particle() },
    isActive = { it.active },
  )
  val floatingTextPool = ObjectPool(
    capacity = 40,
    factory = { FloatingText() },
    isActive = { it.active },
  )

  private val segmentGrid = SpatialHashGrid<SegmentRef>(140f)
  private val foodGrid = SpatialHashGrid<RupiahFood>(150f)
  private val collisionBuffer = ArrayList<SegmentRef>(48)
  private val foodQueryBuffer = ArrayList<RupiahFood>(32)
  private val aiController = SnakeAiController()

  var playerInputAngle: Float? = null
  var playerWantsBoost: Boolean = false

  val player: SnakeEntity
    get() = snakes.first()

  init {
    spawnParticipants()
    seedInitialFood()
    if (mode == GameMode.BOSS_BATTLE) {
      showBanner("BOSS ${selectedBoss.name.uppercase()} MUNCUL!")
    } else if (mode == GameMode.CHAOS) {
      showBanner("MODE CHAOS! ITEM & EVENT NONSTOP!")
    } else if (mode == GameMode.SURVIVAL) {
      showBanner("ZONA BAHAYA AKAN MENYEMPIT!")
    } else if (mode == GameMode.TEAM_BATTLE) {
      showBanner(if (playerTeamChoice == 1) "TIM MERAH! SERANG BIRU!" else "TIM BIRU! SERANG MERAH!")
    }
  }

  private fun spawnParticipants() {
    val pTeam = if (mode == GameMode.TEAM_BATTLE) playerTeamChoice else 0
    val p = SnakeEntity(
      id = nextSnakeId++,
      name = playerName.ifBlank { "Pemain" },
      isPlayer = true,
      isBoss = false,
      teamId = pTeam,
      personality = AiPersonality.PROFESIONAL,
      skillTier = AiSkillTier.PROFESIONAL,
      headHex = playerSkin.headHex,
      bodyHex = playerSkin.bodyHex,
      stripeHex = playerSkin.stripeHex,
      accentHex = playerSkin.accentHex,
      hasCrown = playerSkin.hasCrown,
      petId = playerPet.id,
    )
    p.inventory.addAll(startingLoadout.take(4))
    p.rareSkillId = playerRareSkill
    if (playerRareSkill == RareItemId.KARTU_BEBAS_MATI) {
      p.reviveCardArmed = true
      p.reviveCardUsed = false
    } else if (playerRareSkill == RareItemId.HELM_ANTI_MALU) {
      p.showShameHelmetOnDeath = true
    }
    p.baseSpeed = 178f
    placeSnake(p, 0f, 0f, 0f, mode.startLength)
    p.invulnerableTimer = 2.6f
    snakes.add(p)

    // Spawn Boss in Boss Battle
    if (mode == GameMode.BOSS_BATTLE) {
      val boss = SnakeEntity(
        id = nextSnakeId++,
        name = selectedBoss.name,
        isPlayer = false,
        isBoss = true,
        teamId = 0,
        personality = AiPersonality.MASTER,
        skillTier = AiSkillTier.MASTER,
        headHex = selectedBoss.headHex,
        bodyHex = selectedBoss.bodyHex,
        stripeHex = selectedBoss.stripeHex,
        accentHex = 0xFFFFFFFF,
        hasCrown = true,
      )
      boss.headRadius = 25f
      boss.bodyRadius = 21f
      boss.segmentSpacing = 14f
      boss.baseSpeed = 165f
      boss.wallet = selectedBoss.bounty
      boss.inventory.addAll(listOf(ItemId.DRAGON_BREATH, ItemId.BLACK_HOLE, ItemId.KING_CROWN))
      boss.rareSkillId = RareItemId.SARUNG_TINJU_DEWA
      val angle = rng.nextFloat() * 2f * PI.toFloat()
      placeSnake(boss, cos(angle) * 620f, sin(angle) * 620f, angle + PI.toFloat(), selectedBoss.startLength)
      bossMaxLengthRef = boss.length
      snakes.add(boss)
    }

    // Spawn Rival AI bots
    val botPalette = listOf(
      Triple(0xFFEF4444L, 0xFFFB7185L, 0xFF991B1BL),
      Triple(0xFF0EA5E9L, 0xFF38BDF8L, 0xFF075985L),
      Triple(0xFFA855F7L, 0xFFD8B4FEL, 0xFF581C87L),
      Triple(0xFFF97316L, 0xFFFDBA74L, 0xFF9A3412L),
      Triple(0xFFEC4899L, 0xFFF9A8D4L, 0xFF9D174DL),
      Triple(0xFF14B8A6L, 0xFF5EEAD4L, 0xFF115E59L),
      Triple(0xFFEAB308L, 0xFFFDE047L, 0xFF854D0EL),
      Triple(0xFF6366F1L, 0xFFA5B4FCL, 0xFF312E81L),
    )

    val roster = GameCatalog.rivalRoster.shuffled(rng)
    for (i in 0 until mode.botCount) {
      val (name, personality) = roster[i % roster.size]
      val tier = difficultyDirector.pickSkillTier(rng)
      val team = if (mode == GameMode.TEAM_BATTLE) {
        if (i % 2 == 0) 2 else 1
      } else 0
      val palette = when (team) {
        1 -> Triple(0xFFEF4444L, 0xFFFB7185L, 0xFF7F1D1DL)
        2 -> Triple(0xFF0EA5E9L, 0xFF7DD3FCL, 0xFF0C4A6EL)
        else -> botPalette[i % botPalette.size]
      }
      val bot = SnakeEntity(
        id = nextSnakeId++,
        name = name,
        isPlayer = false,
        isBoss = false,
        teamId = team,
        personality = personality,
        skillTier = tier,
        headHex = palette.first,
        bodyHex = palette.second,
        stripeHex = palette.third,
        accentHex = 0xFFFFFFFFL,
        hasCrown = tier == AiSkillTier.MASTER,
      )
      bot.baseSpeed = 170f + (tier.ordinal * 3f) // Symmetric & fair: 170..182 vs player 178
      bot.wallet = (40_000L + rng.nextInt(5) * 25_000L)
      if (mode == GameMode.CHAOS) {
        bot.inventory.add(ItemId.entries[rng.nextInt(ItemId.entries.size)])
      } else if (rng.nextFloat() < 0.55f) {
        bot.inventory.add(ItemId.entries[rng.nextInt(8)])
      }
      val tierRarePool = RareItemId.forTierPool(tier)
      if (tierRarePool.isNotEmpty() && (mode == GameMode.CHAOS || rng.nextFloat() < 0.42f)) {
        bot.rareSkillId = tierRarePool[rng.nextInt(tierRarePool.size)]
      }
      existingGrudges[name]?.let { score ->
        if (score > 0) bot.grudgeMap[player.id] = score
      }
      val spawnAngle = (i.toFloat() / mode.botCount) * 2f * PI.toFloat()
      val spawnDist = 360f + rng.nextFloat() * (arenaRadius - 580f)
      placeSnake(
        bot,
        cos(spawnAngle) * spawnDist,
        sin(spawnAngle) * spawnDist,
        spawnAngle + PI.toFloat() + (rng.nextFloat() - 0.5f) * 0.8f,
        (mode.startLength + rng.nextInt(-2, 6)).coerceAtLeast(10),
      )
      bot.invulnerableTimer = 1.5f
      snakes.add(bot)
    }
  }

  private fun placeSnake(snake: SnakeEntity, x: Float, y: Float, angle: Float, length: Int) {
    snake.segments.clear()
    snake.angle = angle
    snake.targetAngle = angle
    for (i in 0 until length) {
      snake.segments.add(
        Vec2(
          x - cos(angle) * i * snake.segmentSpacing,
          y - sin(angle) * i * snake.segmentSpacing,
        ),
      )
    }
    snake.maxLength = max(snake.maxLength, length)
    snake.alive = true
  }

  private fun seedInitialFood() {
    repeat(mode.foodTarget) {
      spawnRandomFood()
    }
  }

  private fun spawnRandomFood(
    cx: Float = 0f,
    cy: Float = 0f,
    spreadRadius: Float = arenaRadius - 90f,
    forcedDenom: RupiahDenomination? = null,
    isDropped: Boolean = false,
  ): RupiahFood {
    val angle = rng.nextFloat() * 2f * PI.toFloat()
    val dist = kotlin.math.sqrt(rng.nextFloat()) * spreadRadius
    var fx = cx + cos(angle) * dist
    var fy = cy + sin(angle) * dist
    val fromOrigin = hypot(fx, fy)
    if (fromOrigin > arenaRadius - 70f) {
      val clamp = (arenaRadius - 70f) / fromOrigin
      fx *= clamp
      fy *= clamp
    }
    val denom = forcedDenom ?: RupiahDenomination.pickWeighted(rng.nextInt(RupiahDenomination.totalWeight))
    val food = RupiahFood(
      id = nextFoodId++,
      x = fx,
      y = fy,
      denomination = denom,
      phase = rng.nextFloat() * 6.28f,
      rotation = (rng.nextFloat() - 0.5f) * 0.55f,
      spinSpeed = (rng.nextFloat() - 0.5f) * 1.4f,
      isDropped = isDropped,
      ttl = if (isDropped) 26f else 120f,
    )
    foods.add(food)
    return food
  }

  fun step(dt: Float = FIXED_DT) {
    if (isPaused || isMatchOver || awaitingDuelChoice || doubleKoReadyForOverlay) return
    val rawDt = dt.coerceIn(0f, 0.05f)
    if (isDoubleKoSlowMo) {
      doubleKoSlowMoTimer += rawDt
      val slowDt = rawDt * 0.22f
      elapsedSec += slowDt
      updateParticlesAndTexts(slowDt)
      if (doubleKoSlowMoTimer >= 1.25f) {
        isDoubleKoSlowMo = false
        doubleKoReadyForOverlay = true
        finishMatch()
      }
      return
    }
    val clampedDt = rawDt
    elapsedSec += clampedDt

    // Banner decay
    if (bannerTimer > 0f) {
      bannerTimer -= clampedDt
      if (bannerTimer <= 0f) bannerNotice = null
    }

    // Survival shrinking boundary
    if (mode == GameMode.SURVIVAL) {
      dangerRadius = max(460f, arenaRadius - elapsedSec * 10f)
    } else if (activeEvent?.type == ArenaEventType.DANGER_ZONE) {
      dangerRadius = max(560f, arenaRadius - 290f)
    } else {
      dangerRadius += (arenaRadius - dangerRadius) * clampedDt * 1.5f
    }

    // Rebuild spatial grids
    segmentGrid.clear()
    for (snake in snakes) {
      if (!snake.alive) continue
      for (i in 0 until snake.segments.size) {
        val seg = snake.segments[i]
        segmentGrid.insert(seg.x, seg.y, SegmentRef(snake, i, seg.x, seg.y))
      }
    }
    foodGrid.clear()
    for (food in foods) {
      foodGrid.insert(food.x, food.y, food)
    }

    // Update arena random events
    updateArenaEvents(clampedDt)

    // Update player & bots
    for (snake in snakes) {
      if (!snake.alive) {
        if (!snake.isPlayer && !snake.isBoss && mode != GameMode.SURVIVAL) {
          snake.respawnTimer -= clampedDt
          if (snake.respawnTimer <= 0f) {
            val (rx, ry, ra) = findSafeRespawnPoint()
            placeSnake(snake, rx, ry, ra, (mode.startLength - 2).coerceAtLeast(10))
            snake.wallet = 35_000L
            snake.invulnerableTimer = 2.4f
          }
        }
        continue
      }

      if (snake.isPlayer) {
        playerInputAngle?.let { snake.targetAngle = it }
        snake.isBoosting = playerWantsBoost && snake.boostEnergy > 4f
      } else {
        aiController.updateBot(
          bot = snake,
          dt = clampedDt,
          snakes = snakes,
          segmentGrid = segmentGrid,
          foodGrid = foodGrid,
          hazards = hazards,
          arenaRadius = arenaRadius,
          dangerRadius = dangerRadius,
          activeEvent = activeEvent,
          rng = rng,
          onUseItem = { bot, item -> activateItem(bot, item) },
        )
        if (rng.nextFloat() < clampedDt * 0.9f) {
          RareSkillProcessor.evaluateBotRareSkill(snake, rareHost, rng)
        }
      }

      updateSnakePhysics(snake, clampedDt)
    }

    // Update foods (floating, magnet pull, black hole pull)
    updateFoods(clampedDt)

    // Update hazards (banana, fart cloud, black hole, dragon flame, chest, meteor)
    updateHazards(clampedDt)
    RareSkillProcessor.updateRareObjects(rareHost, clampedDt)

    // Resolve food pickups & collisions
    resolveFoodPickups()
    resolveSnakeCollisions()

    // Update particles & floating texts
    updateParticlesAndTexts(clampedDt)

    // Replenish baseline food count
    while (foods.size < mode.foodTarget) {
      spawnRandomFood()
    }

    // Record compact replay summary every 1.5s
    replayRecordTimer -= clampedDt
    if (replayRecordTimer <= 0f) {
      replayRecordTimer = 1.5f
      if (replayFrames.size < 90) {
        replayFrames.add(
          ReplayFrame(
            timeSec = elapsedSec,
            playerX = player.headX,
            playerY = player.headY,
            playerLength = player.length,
            playerWallet = player.wallet,
            rank = currentRankOf(player),
          ),
        )
      }
    }

    // Check match end conditions
    if (!player.alive) {
      deathDelayTimer += clampedDt
      if (doubleKoInfo != null && !isDoubleKoSlowMo && !doubleKoReadyForOverlay) {
        isDoubleKoSlowMo = true
        doubleKoSlowMoTimer = 0f
        showBanner("DOUBLE KO!!! DUA-DUANYA TIDAK SELAMAT!")
      } else if (deathDelayTimer >= 0.48f && killerSnakeSnapshot != null && doubleKoInfo == null) {
        awaitingDuelChoice = true
      } else if (deathDelayTimer >= 0.85f && killerSnakeSnapshot == null && doubleKoInfo == null) {
        finishMatch()
      }
    } else if (mode == GameMode.BOSS_BATTLE && bossDefeated) {
      deathDelayTimer += clampedDt
      if (deathDelayTimer >= 1.2f) {
        finishMatch()
      }
    } else if (mode == GameMode.SURVIVAL && snakes.count { it.alive } <= 1) {
      finishMatch()
    }
  }

  private fun updateSnakePhysics(snake: SnakeEntity, dt: Float) {
    // Decrement timers
    if (snake.invulnerableTimer > 0f) snake.invulnerableTimer = max(0f, snake.invulnerableTimer - dt)
    if (snake.slipTimer > 0f) snake.slipTimer = max(0f, snake.slipTimer - dt)
    if (snake.confuseTimer > 0f) snake.confuseTimer = max(0f, snake.confuseTimer - dt)
    if (snake.stunTimer > 0f) snake.stunTimer = max(0f, snake.stunTimer - dt)
    if (snake.fearTimer > 0f) snake.fearTimer = max(0f, snake.fearTimer - dt)
    if (snake.activeComboTimer > 0f) {
      snake.activeComboTimer -= dt
      if (snake.activeComboTimer <= 0f) snake.activeCombo = null
    }

    // Item cooldowns & active durations
    val cdIter = snake.cooldowns.entries.iterator()
    while (cdIter.hasNext()) {
      val e = cdIter.next()
      val next = e.value - dt
      if (next <= 0f) cdIter.remove() else e.setValue(next)
    }
    val efIter = snake.activeEffects.entries.iterator()
    while (efIter.hasNext()) {
      val e = efIter.next()
      val next = e.value - dt
      if (next <= 0f) {
        efIter.remove()
        if (e.key == ItemId.BUBBLE_SHIELD) {
          snake.shieldCharges = 0
        }
      } else {
        e.setValue(next)
      }
    }

    RareSkillProcessor.updateSnakeRareTimers(snake, dt)

    // Determine effective steering
    var desired = snake.targetAngle
    if (snake.reverseControlTimer > 0f) {
      desired = SnakeAiController.normalizeAngle(desired + PI.toFloat())
    }
    if (snake.fleeGasTimer > 0f) {
      desired = atan2(snake.headY - snake.fleeGasY, snake.headX - snake.fleeGasX)
    }
    if (snake.saluteTimer > 0f) {
      desired = atan2(snake.saluteTargetY - snake.headY, snake.saluteTargetX - snake.headX)
    }
    if (snake.danceTimer > 0f) {
      desired = SnakeAiController.normalizeAngle(desired + sin(elapsedSec * 16f + snake.id) * 0.85f)
    }
    if (snake.confuseTimer > 0f) {
      desired = SnakeAiController.normalizeAngle(desired + sin(elapsedSec * 7f + snake.id) * 0.95f)
    }
    if (snake.slipTimer > 0f) {
      desired = SnakeAiController.normalizeAngle(snake.angle + sin(elapsedSec * 18f) * 0.65f)
    }

    val diff = SnakeAiController.normalizeAngle(desired - snake.angle)
    val maxTurn = TURN_RATE * (if (snake.isBoss) 0.72f else 1f) * dt
    snake.angle = SnakeAiController.normalizeAngle(snake.angle + diff.coerceIn(-maxTurn, maxTurn))

    // Speed calculation with item boosts
    var speedMult = 1f
    if (snake.isBoosting && snake.boostEnergy > 1f) {
      speedMult *= 1.55f
      snake.boostEnergy = max(0f, snake.boostEnergy - 32f * dt)
      if (rng.nextFloat() < 0.35f) {
        spawnParticle(snake.headX, snake.headY, snake.stripeHex, 5f, 0.25f)
      }
    } else {
      snake.boostEnergy = min(100f, snake.boostEnergy + 18f * dt)
    }
    if (snake.hasSpring()) speedMult *= 1.38f
    if (snake.hasRocket()) speedMult *= 1.72f
    if (snake.hasRainbow()) speedMult *= 1.68f
    if (snake.activeCombo == ItemCombo.SUPER_DASH) speedMult *= 1.22f
    if (snake.hasDuckRide()) speedMult *= 1.18f
    if (snake.isFlyingCarpet()) speedMult *= 1.15f
    if (snake.slowIceTimer > 0f) speedMult *= 0.50f
    if (snake.saluteTimer > 0f) speedMult *= 0.25f
    if (snake.stunTimer > 0f) speedMult *= 0.45f
    if (snake.freezeTimer > 0f) speedMult = 0f

    snake.speed = snake.baseSpeed * speedMult

    // Dragon breath emits cartoon flame hazard ahead (bounded cap for low-end stability)
    if (snake.hasDragonBreath() && hazards.size < 64 && rng.nextFloat() < 0.2f) {
      val fx = snake.headX + cos(snake.angle) * 48f
      val fy = snake.headY + sin(snake.angle) * 48f
      hazards.add(
        ArenaHazard(
          id = nextHazardId++,
          type = HazardType.DRAGON_FLAME,
          ownerId = snake.id,
          x = fx,
          y = fy,
          radius = 38f,
          life = 0.75f,
          maxLife = 0.75f,
          angle = snake.angle,
        ),
      )
    }

    // Move head with knockback impulse decay
    val head = snake.segments[0]
    val nextX = head.x + (cos(snake.angle) * snake.speed + snake.knockbackVx) * dt
    val nextY = head.y + (sin(snake.angle) * snake.speed + snake.knockbackVy) * dt
    snake.knockbackVx *= 0.86f
    snake.knockbackVy *= 0.86f

    // Arena wall collision
    val dist = hypot(nextX, nextY)
    val wallLimit = arenaRadius - snake.headRadius
    if (dist > wallLimit) {
      if (snake.hasBubbleShield() || snake.isGhost() || snake.invulnerableTimer > 0f) {
        val clamp = wallLimit / dist
        head.x = nextX * clamp
        head.y = nextY * clamp
        // Bounce inward gently
        snake.angle = atan2(-head.y, -head.x)
        snake.targetAngle = snake.angle
      } else if (RareSkillProcessor.tryConsumeReviveCard(snake, rareHost)) {
        val clamp = wallLimit / dist
        head.x = nextX * clamp
        head.y = nextY * clamp
        snake.angle = atan2(-head.y, -head.x)
        snake.targetAngle = snake.angle
      } else {
        killSnake(snake, null)
        return
      }
    } else {
      head.x = nextX
      head.y = nextY
    }

    // Danger zone ticking penalty in Survival / Danger Zone event (computed post-clamp & respects spawn protection)
    val postDist = hypot(head.x, head.y)
    if (postDist > dangerRadius && snake.invulnerableTimer <= 0f) {
      if (snake.segments.size > 6 && rng.nextFloat() < dt * 2.5f) {
        snake.segments.removeAt(snake.segments.lastIndex)
        spawnParticle(head.x, head.y, 0xFFEF4444, 7f, 0.35f)
      } else if (snake.segments.size <= 6 && !snake.isGhost()) {
        killSnake(snake, null)
        return
      }
    }

    // Follow-the-leader body kinematics with constant segment spacing
    val spacing = snake.segmentSpacing
    for (i in 1 until snake.segments.size) {
      val prev = snake.segments[i - 1]
      val curr = snake.segments[i]
      val dx = prev.x - curr.x
      val dy = prev.y - curr.y
      val d = hypot(dx, dy)
      if (d > spacing && d > 0.001f) {
        val move = (d - spacing) / d
        curr.x += dx * move
        curr.y += dy * move
      }
    }

    // Apply pending growth smoothly
    while (snake.growthDebt >= 1f && snake.segments.size < 140) {
      val tail = snake.segments.last()
      snake.segments.add(Vec2(tail.x, tail.y))
      snake.growthDebt -= 1f
      snake.maxLength = max(snake.maxLength, snake.segments.size)
    }

    // Boss special rhythm
    if (snake.isBoss) {
      snake.bossPhaseTimer += dt
      if (snake.bossPhaseTimer >= 7.5f) {
        snake.bossPhaseTimer = 0f
        activateItem(snake, ItemId.DRAGON_BREATH)
        showFloatingText(snake.headX, snake.headY - 40f, "NAGA MENGAMUK!", 0xFFFDE047, 1.3f)
      }
    }
  }

  private fun updateFoods(dt: Float) {
    val iter = foods.iterator()
    while (iter.hasNext()) {
      val f = iter.next()
      f.phase += dt * 3.1f
      f.rotation += f.spinSpeed * dt
      f.x += f.vx * dt
      f.y += f.vy * dt
      f.vx *= 0.91f
      f.vy *= 0.91f
      f.ttl -= dt
      if (f.ttl <= 0f) {
        iter.remove()
        continue
      }

      // Magnet pull from active snakes
      for (snake in snakes) {
        if (!snake.alive) continue
        var pullRadius = if (snake.isPlayer) 62f * (1f + playerPet.magnetBonus) else 44f
        var pullForce = 220f
        if (snake.hasMagnet()) {
          pullRadius = ItemId.RUPIAH_MAGNET.range
          pullForce = 460f
          if (snake.activeCombo == ItemCombo.MONEY_VACUUM) {
            pullRadius = 460f
            pullForce = 700f
          }
        }
        val dx = snake.headX - f.x
        val dy = snake.headY - f.y
        val d = hypot(dx, dy)
        if (d < pullRadius && d > 2f) {
          val factor = (1f - d / pullRadius) * pullForce * dt
          f.x += (dx / d) * factor
          f.y += (dy / d) * factor
        }
      }

      // Black hole gravity pull
      for (hz in hazards) {
        if (hz.type != HazardType.BLACK_HOLE) continue
        val dx = hz.x - f.x
        val dy = hz.y - f.y
        val d = hypot(dx, dy)
        if (d < hz.radius * 3.4f && d > 5f) {
          val pull = 280f * dt
          f.x += (dx / d) * pull
          f.y += (dy / d) * pull
        }
      }

      // Keep pulled bills strictly inside the arena walls
      val fDist = hypot(f.x, f.y)
      val maxFoodDist = arenaRadius - 45f
      if (fDist > maxFoodDist && fDist > 0.001f) {
        val clamp = maxFoodDist / fDist
        f.x *= clamp
        f.y *= clamp
      }
    }
  }

  private fun updateHazards(dt: Float) {
    val iter = hazards.iterator()
    while (iter.hasNext()) {
      val hz = iter.next()
      hz.life -= dt
      if (hz.life <= 0f) {
        if (hz.type == HazardType.METEOR_MARKER) {
          // Meteor lands and bursts jackpot Rupiah!
          repeat(5) {
            val d = if (it < 2) RupiahDenomination.RP_100K else RupiahDenomination.RP_50K
            spawnRandomFood(hz.x, hz.y, 120f, forcedDenom = d, isDropped = true)
          }
          burstParticles(hz.x, hz.y, 0xFFA855F7, 16)
          showFloatingText(hz.x, hz.y, "JACKPOT METEOR!", 0xFFFDE047, 1.35f)
        }
        iter.remove()
        continue
      }

      val ownerTeam = if (hz.ownerId > 0) snakes.firstOrNull { it.id == hz.ownerId }?.teamId ?: 0 else 0
      for (snake in snakes) {
        if (!snake.alive) continue
        val isFriendlyHazard = snake.id == hz.ownerId || (ownerTeam != 0 && snake.teamId == ownerTeam)
        val dist = hypot(snake.headX - hz.x, snake.headY - hz.y)
        when (hz.type) {
          HazardType.BANANA_PEEL -> {
            if (!isFriendlyHazard && snake.invulnerableTimer <= 0f && dist < hz.radius + snake.headRadius && !snake.isGhost()) {
              snake.slipTimer = 1.6f
              if (snake.isPlayer) soundQueue.add(SoundEvent(SoundEventType.SLIP))
              showFloatingText(snake.headX, snake.headY - 26f, "TERGELINCIR!", 0xFFFACC15, 1.0f)
              burstParticles(hz.x, hz.y, 0xFFFACC15, 10)
              iter.remove()
              break
            }
          }
          HazardType.FART_CLOUD -> {
            if (!isFriendlyHazard && snake.invulnerableTimer <= 0f && dist < hz.radius + snake.headRadius && !snake.isGhost()) {
              snake.confuseTimer = 1.4f
            }
          }
          HazardType.DRAGON_FLAME -> {
            if (!isFriendlyHazard && snake.invulnerableTimer <= 0f && dist < hz.radius + snake.headRadius && !snake.isGhost()) {
              if (!snake.hasBubbleShield()) {
                snake.confuseTimer = 1.1f
                snake.stunTimer = 0.45f
              }
            }
          }
          HazardType.BLACK_HOLE -> {
            if (!isFriendlyHazard && snake.invulnerableTimer <= 0f && dist < hz.radius * 3.0f && dist > 12f && !snake.isGhost()) {
              // Pulls smaller snakes more strongly
              val resist = if (snake.isBoss || snake.activeCombo == ItemCombo.SUPER_DASH) 0.15f else 1f
              val sizeFactor = (24f / snake.length.coerceAtLeast(10)).coerceIn(0.35f, 1.4f)
              val pull = 260f * sizeFactor * resist * dt
              snake.knockbackVx += ((hz.x - snake.headX) / dist) * pull * 6f
              snake.knockbackVy += ((hz.y - snake.headY) / dist) * pull * 6f
            }
          }
          HazardType.GOLDEN_CHEST -> {
            if (dist < hz.radius + snake.headRadius + 16f) {
              val reward = 180_000L
              snake.wallet += reward
              snake.growthDebt += 3f
              repeat(7) {
                val denom = if (it % 2 == 0) RupiahDenomination.RP_50K else RupiahDenomination.RP_100K
                val bill = spawnRandomFood(hz.x, hz.y, 90f, forcedDenom = denom, isDropped = true)
                val a = (it.toFloat() / 7f) * 6.28f
                bill.vx = cos(a) * 190f
                bill.vy = sin(a) * 190f
              }
              burstParticles(hz.x, hz.y, 0xFFF59E0B, 20)
              showFloatingText(hz.x, hz.y - 20f, "+${formatRupiah(reward)}", 0xFFFDE047, 1.3f)
              soundQueue.add(SoundEvent(SoundEventType.TREASURE))
              iter.remove()
              break
            }
          }
          HazardType.METEOR_MARKER -> Unit
        }
      }
    }
  }

  private fun resolveFoodPickups() {
    val iter = foods.iterator()
    while (iter.hasNext()) {
      val f = iter.next()
      var eaten = false
      for (snake in snakes) {
        if (!snake.alive) continue
        val dist = hypot(snake.headX - f.x, snake.headY - f.y)
        val pickupRadius = snake.headRadius + f.denomination.height * 0.65f + 4f
        if (dist <= pickupRadius) {
          var gain = f.denomination.value
          if (snake.hasCrownAura()) gain = (gain * 1.25f).toLong()
          if (snake.hasDuckRide()) gain = (gain * 1.20f).toLong()
          if (snake.activeCombo == ItemCombo.MONEY_VACUUM) gain = (gain * 1.5f).toLong()
          snake.wallet += gain
          snake.score += f.denomination.points
          snake.billsEaten++
          snake.growthDebt += (f.denomination.points / 18f).coerceIn(0.32f, 2.2f)
          snake.boostEnergy = min(100f, snake.boostEnergy + f.denomination.points * 0.25f)

          if (snake.isPlayer) {
            soundQueue.add(
              SoundEvent(
                if (f.denomination.isRare) SoundEventType.EAT_BIG else SoundEventType.EAT_SMALL,
              ),
            )
            showFloatingText(
              f.x,
              f.y - 12f,
              "+${f.denomination.shortLabel}",
              f.denomination.secondaryHex,
              if (f.denomination.isRare) 1.2f else 0.92f,
            )
          }
          burstParticles(f.x, f.y, f.denomination.primaryHex, if (f.denomination.isRare) 9 else 4)
          eaten = true
          break
        }
      }
      if (eaten) iter.remove()
    }
  }

  private fun resolveSnakeCollisions() {
    // Rebuild quick head query checks using spatial hash
    val deaths = ArrayList<Pair<SnakeEntity, SnakeEntity?>>()

    for (snake in snakes) {
      if (!snake.alive || snake.invulnerableTimer > 0f || snake.isGhost()) continue
      segmentGrid.queryRadius(snake.headX, snake.headY, snake.headRadius + 38f, collisionBuffer)

      // Pick the best colliding segment deterministically (prefer head-on index 0 over body hits!)
      var bestRef: SegmentRef? = null
      var bestDist = Float.POSITIVE_INFINITY
      for (ref in collisionBuffer) {
        val other = ref.snake
        if (!other.alive || other.id == snake.id) continue
        if (other.isGhost() || other.invulnerableTimer > 0f) continue
        if (snake.teamId != 0 && snake.teamId == other.teamId) continue

        val d = hypot(snake.headX - ref.x, snake.headY - ref.y)
        val hitDist = snake.headRadius * 0.78f + (if (ref.index == 0) other.headRadius * 0.78f else other.bodyRadius * 0.80f)
        if (d < hitDist) {
          val better = when {
            bestRef == null -> true
            ref.index == 0 && bestRef.index != 0 -> true
            ref.index != 0 && bestRef.index == 0 -> false
            else -> d < bestDist
          }
          if (better) {
            bestRef = ref
            bestDist = d
          }
        }
      }

      val ref = bestRef ?: continue
      val other = ref.snake
      if (snake.hasBubbleShield()) {
        popBubbleShield(snake, ref.x, ref.y)
        continue
      }

      if (ref.index == 0) {
        if (other.hasBubbleShield()) {
          popBubbleShield(other, snake.headX, snake.headY)
          // Bounce self safely on rival shield pop
          val pushAngle = atan2(snake.headY - other.headY, snake.headX - other.headX)
          snake.knockbackVx = cos(pushAngle) * 240f
          snake.knockbackVy = sin(pushAngle) * 240f
          continue
        }
        // Head-to-head: equal or nearly-equal clash triggers hilarious DOUBLE KO!
        if (kotlin.math.abs(snake.length - other.length) <= 1 && (snake.isPlayer || other.isPlayer)) {
          deaths.add(snake to other)
          deaths.add(other to snake)
          if (doubleKoInfo == null) {
            val opp = if (snake.isPlayer) other else snake
            doubleKoInfo = DoubleKoInfo(playerName = player.name, opponentName = opp.name)
            killerSnakeSnapshot = snapshotOf(opp)
          }
        } else if (snake.length < other.length) {
          deaths.add(snake to other)
        } else if (snake.length == other.length) {
          val push = atan2(snake.headY - other.headY, snake.headX - other.headX)
          snake.knockbackVx = cos(push) * 220f
          snake.knockbackVy = sin(push) * 220f
        }
      } else {
        // Head hit rival body
        deaths.add(snake to other)
      }
    }

    for ((victim, killer) in deaths) {
      if (victim.alive) {
        if (RareSkillProcessor.tryConsumeReviveCard(victim, rareHost)) {
          continue
        }
        killSnake(victim, killer)
      }
    }
  }

  private fun popBubbleShield(snake: SnakeEntity, hitX: Float, hitY: Float) {
    snake.shieldCharges = 0
    snake.activeEffects.remove(ItemId.BUBBLE_SHIELD)
    snake.invulnerableTimer = 1.2f
    val pushAngle = atan2(snake.headY - hitY, snake.headX - hitX)
    snake.knockbackVx = cos(pushAngle) * 280f
    snake.knockbackVy = sin(pushAngle) * 280f
    burstParticles(snake.headX, snake.headY, 0xFF22D3EE, 14)
    showFloatingText(snake.headX, snake.headY - 28f, "SHIELD PECAH!", 0xFF22D3EE, 1.15f)
    if (snake.isPlayer) soundQueue.add(SoundEvent(SoundEventType.SHIELD_BREAK))
  }

  private fun killSnake(victim: SnakeEntity, killer: SnakeEntity?) {
    if (!victim.alive) return
    victim.alive = false
    victim.respawnTimer = 4.0f

    if (victim.isPlayer) {
      killerName = killer?.name ?: "Batas Arena"
      if (killer != null && killer.id != victim.id) {
        killerSnakeSnapshot = snapshotOf(killer)
      }
      soundQueue.add(SoundEvent(SoundEventType.PLAYER_DIE))
    }

    if (killer != null && killer.alive) {
      killer.kills++
      val bounty = (victim.wallet * 0.35f).toLong().coerceAtLeast(25_000L)
      killer.wallet += bounty
      killer.score += 120
      killer.growthDebt += 2f
      if (killer.isPlayer) {
        defeatedRivals.add(victim.name)
        soundQueue.add(SoundEvent(SoundEventType.KO))
        showFloatingText(victim.headX, victim.headY - 24f, "KO! +${formatRupiah(bounty)}", 0xFFFDE047, 1.35f)
      }
      // Track rival grudge
      victim.grudgeMap[killer.id] = (victim.grudgeMap[killer.id] ?: 0) + 1
    }

    if (victim.isBoss) {
      bossDefeated = true
      showBanner("${victim.name.uppercase()} DIKALAHKAN!")
    }

    // Drop a share of victim Wallet as collectible Rupiah bills
    val dropCount = (victim.segments.size / 2).coerceIn(8, MAX_DROPPED_FOOD_PER_DEATH)
    for (i in 0 until dropCount) {
      val segIdx = (i * victim.segments.size / dropCount).coerceIn(0, victim.segments.lastIndex)
      val seg = victim.segments[segIdx]
      val denom = when {
        victim.isBoss -> if (i % 2 == 0) RupiahDenomination.RP_100K else RupiahDenomination.RP_50K
        i % 4 == 0 && victim.wallet > 120_000L -> RupiahDenomination.RP_50K
        i % 3 == 0 -> RupiahDenomination.RP_20K
        else -> RupiahDenomination.RP_10K
      }
      spawnRandomFood(seg.x, seg.y, 26f, forcedDenom = denom, isDropped = true)
    }

    // Retain only a small portion if victim respawns later; player banks Wallet at results
    if (!victim.isPlayer) {
      victim.wallet = (victim.wallet * 0.45f).toLong()
    }
    burstParticles(victim.headX, victim.headY, victim.headHex, 24)
  }

  fun activateItem(snake: SnakeEntity, item: ItemId): Boolean {
    if (!snake.alive) return false
    if (item !in snake.inventory) return false
    if ((snake.cooldowns[item] ?: 0f) > 0f) return false

    // Detect secret combo BEFORE inserting active effect
    val combo = ItemCombo.detect(
      activated = item,
      activeEffects = snake.activeEffects.keys,
      goldenTreasureActive = activeEvent?.type == ArenaEventType.GOLDEN_TREASURE,
    )
    if (combo != null) {
      snake.activeCombo = combo
      snake.activeComboTimer = 5.5f
      snake.combosTriggered++
      showFloatingText(snake.headX, snake.headY - 46f, combo.title, 0xFFFDE047, 1.45f)
      if (snake.isPlayer) {
        showBanner("KOMBO RAHASIA: ${combo.title}")
        soundQueue.add(SoundEvent(SoundEventType.COMBO))
      }
    } else if (snake.isPlayer) {
      soundQueue.add(SoundEvent(SoundEventType.ITEM_USE))
    }

    snake.cooldowns[item] = item.cooldownSec
    if (item.durationSec > 0f) {
      snake.activeEffects[item] = item.durationSec
    }

    when (item) {
      ItemId.BOXING_GLOVE -> {
        val knockPower = if (combo == ItemCombo.SUPER_PUNCH) 760f else 420f
        if (combo == ItemCombo.SUPER_PUNCH) {
          snake.knockbackVx = cos(snake.angle) * 260f
          snake.knockbackVy = sin(snake.angle) * 260f
        }
        var hitAny = false
        for (other in snakes) {
          if (!other.alive || other.id == snake.id || other.isGhost() || other.invulnerableTimer > 0f) continue
          if (snake.teamId != 0 && snake.teamId == other.teamId) continue
          val d = hypot(other.headX - snake.headX, other.headY - snake.headY)
          if (d < item.range) {
            if (other.hasBubbleShield()) {
              popBubbleShield(other, snake.headX, snake.headY)
              hitAny = true
              continue
            }
            val a = atan2(other.headY - snake.headY, other.headX - snake.headX)
            other.knockbackVx += cos(a) * knockPower
            other.knockbackVy += sin(a) * knockPower
            other.stunTimer = 0.55f
            burstParticles(other.headX, other.headY, 0xFFEF4444, 14)
            hitAny = true
          }
        }
        if (hitAny && snake.isPlayer) soundQueue.add(SoundEvent(SoundEventType.PUNCH))
        showFloatingText(snake.headX, snake.headY - 24f, "BUK! TINJU!", 0xFFFB7185, 1.15f)
      }
      ItemId.BANANA_PEEL -> {
        val tail = snake.segments.lastOrNull() ?: Vec2(snake.headX, snake.headY)
        hazards.add(
          ArenaHazard(
            id = nextHazardId++,
            type = HazardType.BANANA_PEEL,
            ownerId = snake.id,
            x = tail.x,
            y = tail.y,
            radius = 24f,
            life = item.durationSec,
            maxLife = item.durationSec,
          ),
        )
      }
      ItemId.SHOCK_SPRING -> {
        snake.knockbackVx = cos(snake.angle) * 320f
        snake.knockbackVy = sin(snake.angle) * 320f
        burstParticles(snake.headX, snake.headY, 0xFF38BDF8, 12)
      }
      ItemId.BUBBLE_SHIELD -> {
        snake.shieldCharges = 1
      }
      ItemId.RUPIAH_MAGNET -> {
        burstParticles(snake.headX, snake.headY, 0xFF10B981, 14)
      }
      ItemId.GHOST_MODE -> {
        if (combo == ItemCombo.GHOST_CHAOS) {
          hazards.add(
            ArenaHazard(
              id = nextHazardId++,
              type = HazardType.FART_CLOUD,
              ownerId = snake.id,
              x = snake.headX,
              y = snake.headY,
              radius = 165f,
              life = 6f,
              maxLife = 6f,
            ),
          )
        }
      }
      ItemId.FART_BOMB -> {
        val bx = snake.headX - cos(snake.angle) * 35f
        val by = snake.headY - sin(snake.angle) * 35f
        val cloudRadius = if (combo == ItemCombo.GHOST_CHAOS) 165f else 115f
        hazards.add(
          ArenaHazard(
            id = nextHazardId++,
            type = HazardType.FART_CLOUD,
            ownerId = snake.id,
            x = bx,
            y = by,
            radius = cloudRadius,
            life = item.durationSec,
            maxLife = item.durationSec,
          ),
        )
        burstParticles(bx, by, 0xFF84CC16, 16)
        showFloatingText(bx, by - 16f, "PFFFT!!", 0xFFA3E635, 1.2f)
      }
      ItemId.BUTT_ROCKET -> {
        burstParticles(snake.headX, snake.headY, 0xFFF97316, 18)
      }
      ItemId.KING_CROWN -> {
        burstParticles(snake.headX, snake.headY, 0xFFFBBF24, 18)
      }
      ItemId.RAINBOW_LIGHTNING -> {
        for (other in snakes) {
          if (!other.alive || other.id == snake.id || other.isGhost() || other.invulnerableTimer > 0f) continue
          if (snake.teamId != 0 && snake.teamId == other.teamId) continue
          val d = hypot(other.headX - snake.headX, other.headY - snake.headY)
          if (d < item.range && !other.hasBubbleShield()) {
            other.stunTimer = 0.8f
            burstParticles(other.headX, other.headY, 0xFFEC4899, 10)
          }
        }
      }
      ItemId.BLACK_HOLE -> {
        val hx = snake.headX + cos(snake.angle) * 145f
        val hy = snake.headY + sin(snake.angle) * 145f
        hazards.add(
          ArenaHazard(
            id = nextHazardId++,
            type = HazardType.BLACK_HOLE,
            ownerId = snake.id,
            x = hx,
            y = hy,
            radius = 90f,
            life = item.durationSec,
            maxLife = item.durationSec,
          ),
        )
      }
      ItemId.DRAGON_BREATH -> {
        burstParticles(snake.headX, snake.headY, 0xFFFB7185, 14)
      }
    }
    return true
  }

  fun activateRareSkill(snake: SnakeEntity): Boolean =
    RareSkillProcessor.activateRareSkill(snake, rareHost, rng)

  private fun updateArenaEvents(dt: Float) {
    val current = activeEvent
    if (current != null) {
      current.remainingSec -= dt
      current.pulsePhase += dt * 4f
      if (current.type == ArenaEventType.MONEY_RAIN && foods.size < mode.foodTarget + 85 && rng.nextFloat() < dt * 9f) {
        val denom = if (rng.nextFloat() < 0.25f) RupiahDenomination.RP_50K else RupiahDenomination.RP_20K
        spawnRandomFood(current.x, current.y, current.radius, forcedDenom = denom)
      }
      if (current.remainingSec <= 0f) {
        activeEvent = null
      }
      return
    }

    eventSpawnTimer -= dt
    if (eventSpawnTimer <= 0f) {
      eventSpawnTimer = (20f / mode.chaosFactor).coerceIn(9f, 26f)
      val type = ArenaEventType.entries[rng.nextInt(ArenaEventType.entries.size)]
      val angle = rng.nextFloat() * 2f * PI.toFloat()
      val dist = rng.nextFloat() * (arenaRadius * 0.42f)
      val ex = cos(angle) * dist
      val ey = sin(angle) * dist
      triggerArenaEvent(type, ex, ey)
    }
  }

  fun triggerArenaEvent(type: ArenaEventType, x: Float = 0f, y: Float = 0f) {
    activeEvent = ArenaEventState(
      type = type,
      x = x,
      y = y,
      radius = if (type == ArenaEventType.MONEY_RAIN) 310f else 220f,
      remainingSec = type.durationSec,
      totalSec = type.durationSec,
    )
    showBanner("${type.title} ${type.subtitle}")
    soundQueue.add(SoundEvent(SoundEventType.EVENT_START))
    when (type) {
      ArenaEventType.GOLDEN_TREASURE -> {
        hazards.add(
          ArenaHazard(
            id = nextHazardId++,
            type = HazardType.GOLDEN_CHEST,
            ownerId = -1,
            x = x,
            y = y,
            radius = 34f,
            life = type.durationSec,
            maxLife = type.durationSec,
          ),
        )
      }
      ArenaEventType.LUCKY_METEOR -> {
        hazards.add(
          ArenaHazard(
            id = nextHazardId++,
            type = HazardType.METEOR_MARKER,
            ownerId = -1,
            x = x,
            y = y,
            radius = 110f,
            life = 2.6f,
            maxLife = 2.6f,
          ),
        )
      }
      ArenaEventType.MONEY_RAIN, ArenaEventType.DANGER_ZONE -> Unit
    }
  }

  fun drainSounds(): List<SoundEvent> {
    if (soundQueue.isEmpty()) return emptyList()
    val copy = ArrayList(soundQueue)
    soundQueue.clear()
    return copy
  }

  private fun showBanner(message: String) {
    bannerNotice = message
    bannerTimer = 3.2f
  }

  private fun spawnParticle(x: Float, y: Float, colorHex: Long, size: Float, life: Float) {
    val activeCount = particlePool.items.count { it.active }
    if (activeCount >= maxParticles) return
    val p = particlePool.acquire()
    val a = rng.nextFloat() * 6.28f
    val spd = 45f + rng.nextFloat() * 145f
    p.active = true
    p.x = x
    p.y = y
    p.vx = cos(a) * spd
    p.vy = sin(a) * spd
    p.colorHex = colorHex
    p.size = size
    p.life = life
    p.maxLife = life
  }

  private fun burstParticles(x: Float, y: Float, colorHex: Long, count: Int) {
    repeat(count) {
      spawnParticle(x, y, colorHex, 4f + rng.nextFloat() * 6f, 0.35f + rng.nextFloat() * 0.35f)
    }
  }

  private fun showFloatingText(x: Float, y: Float, text: String, colorHex: Long, scale: Float = 1f) {
    val ft = floatingTextPool.acquire()
    ft.active = true
    ft.x = x
    ft.y = y
    ft.text = text
    ft.colorHex = colorHex
    ft.life = 1.0f
    ft.maxLife = 1.0f
    ft.scale = scale
  }

  private fun updateParticlesAndTexts(dt: Float) {
    for (p in particlePool.items) {
      if (!p.active) continue
      p.x += p.vx * dt
      p.y += p.vy * dt
      p.vx *= 0.94f
      p.vy *= 0.94f
      p.life -= dt
      if (p.life <= 0f) p.active = false
    }
    for (ft in floatingTextPool.items) {
      if (!ft.active) continue
      ft.y -= 36f * dt
      ft.life -= dt
      if (ft.life <= 0f) ft.active = false
    }
  }

  private fun rankSortKey(snake: SnakeEntity): Long =
    if (snake.alive) snake.length * 10_000L + (snake.wallet / 100L)
    else -(10_000_000L - (snake.maxLength * 1_000L + (snake.wallet / 1_000L)).coerceAtMost(9_999_999L))

  fun currentRankOf(target: SnakeEntity): Int {
    val sorted = snakes.sortedByDescending(::rankSortKey)
    val idx = sorted.indexOfFirst { it.id == target.id }
    return if (idx >= 0) idx + 1 else snakes.size
  }

  fun finishMatch(): MatchResult {
    if (matchResult != null) return matchResult!!
    isMatchOver = true
    val finalRank = currentRankOf(player)
    difficultyDirector.recordMatch(finalRank, snakes.size, player.kills)
    val bonusMult = mode.bankBonusMultiplier + playerPet.walletBonus + (if (bossDefeated) 0.5f else 0f)
    val safeWallet = player.wallet.coerceAtLeast(0L)
    val bankBonus = (safeWallet * (bonusMult - 1f)).toLong().coerceAtLeast(0L) +
      (if (bossDefeated) selectedBoss.bounty.coerceAtLeast(0L) else 0L)
    val result = MatchResult(
      mode = mode,
      playerName = player.name,
      walletEarned = safeWallet,
      bankBonusAmount = bankBonus,
      finalRank = finalRank,
      totalParticipants = snakes.size,
      maxLength = player.maxLength,
      billsEaten = player.billsEaten,
      kills = player.kills,
      combosTriggered = player.combosTriggered,
      bossDefeated = bossDefeated,
      bossId = if (mode == GameMode.BOSS_BATTLE) selectedBoss.id else null,
      durationSec = elapsedSec,
      killerName = killerName,
      defeatedRivals = defeatedRivals.toList(),
      replaySummary = replayFrames.toList(),
      killerSnapshot = killerSnakeSnapshot,
      doubleKoTriggered = doubleKoInfo != null,
      rareSkillsUsed = player.rareSkillsUsedCount,
      usedShameHelmet = player.showShameHelmetOnDeath && !player.alive,
    )
    matchResult = result
    return result
  }

  fun playerFighterSnapshot(): DuelFighterSnapshot = snapshotOf(player)

  fun killerFighterSnapshot(): DuelFighterSnapshot? = killerSnakeSnapshot

  fun dismissDuelChoice() {
    awaitingDuelChoice = false
    finishMatch()
  }

  private fun findSafeRespawnPoint(): Triple<Float, Float, Float> {
    val maxR = (dangerRadius - 180f).coerceAtLeast(220f)
    repeat(12) {
      val a = rng.nextFloat() * 2f * PI.toFloat()
      val d = 380f + rng.nextFloat() * (maxR - 380f).coerceAtLeast(100f)
      val cx = cos(a) * d
      val cy = sin(a) * d
      val farFromPlayer = !player.alive || hypot(cx - player.headX, cy - player.headY) > 380f
      val farFromOthers = snakes.all { !it.alive || hypot(cx - it.headX, cy - it.headY) > 220f }
      if (farFromPlayer && farFromOthers) {
        return Triple(cx, cy, a + PI.toFloat())
      }
    }
    val fallbackAngle = rng.nextFloat() * 2f * PI.toFloat()
    return Triple(cos(fallbackAngle) * (maxR * 0.75f), sin(fallbackAngle) * (maxR * 0.75f), fallbackAngle + PI.toFloat())
  }

  private fun snapshotOf(s: SnakeEntity): DuelFighterSnapshot = DuelFighterSnapshot(
    snakeId = s.id,
    name = s.name,
    personality = s.personality,
    skillTier = s.skillTier,
    headHex = s.headHex,
    bodyHex = s.bodyHex,
    stripeHex = s.stripeHex,
    hasCrown = s.hasCrown,
    isBoss = s.isBoss,
  )

  fun buildHudSnapshot(): HudSnapshot {
    val sorted = snakes
      .sortedByDescending(::rankSortKey)
      .map {
        LeaderboardEntry(
          snakeId = it.id,
          name = it.name,
          length = it.length,
          wallet = it.wallet,
          isPlayer = it.isPlayer,
          isBoss = it.isBoss,
          teamId = it.teamId,
          alive = it.alive,
          personality = it.personality,
          skillTier = it.skillTier,
          kills = it.kills,
        )
      }
    val rank = sorted.indexOfFirst { it.isPlayer }.takeIf { it >= 0 }?.plus(1) ?: snakes.size
    val boss = snakes.firstOrNull { it.isBoss }
    val bossHp = boss?.let {
      if (!it.alive) 0f else (it.length.toFloat() / bossMaxLengthRef.coerceAtLeast(1)).coerceIn(0f, 1.5f)
    }
    val tierCounts = snakes.filter { !it.isPlayer && !it.isBoss }.groupingBy { it.skillTier }.eachCount()
    val tierSummary = AiSkillTier.entries.joinToString(" · ") { "${it.label.take(3)}:${tierCounts[it] ?: 0}" }

    return HudSnapshot(
      mode = mode,
      elapsedSec = elapsedSec,
      wallet = player.wallet,
      bank = bankBalance,
      playerLength = player.length,
      rank = rank,
      totalSnakes = snakes.size,
      boostEnergy = player.boostEnergy,
      isPlayerAlive = player.alive,
      kills = player.kills,
      billsEaten = player.billsEaten,
      teamRedScore = snakes.filter { it.teamId == 1 }.sumOf { it.wallet },
      teamBlueScore = snakes.filter { it.teamId == 2 }.sumOf { it.wallet },
      bossHpPercent = bossHp,
      bossName = boss?.name,
      activeEvent = activeEvent,
      activeComboText = player.activeCombo?.title,
      bannerNotice = bannerNotice,
      playerInventory = player.inventory.toList(),
      playerCooldowns = player.cooldowns.toMap(),
      playerActiveEffects = player.activeEffects.toMap(),
      playerShieldCharges = player.shieldCharges,
      playerConfused = player.confuseTimer > 0f,
      playerSlipped = player.slipTimer > 0f,
      leaderboard = sorted.take(6),
      dangerRadius = dangerRadius,
      arenaRadius = arenaRadius,
      difficultyLabel = difficultyDirector.label(),
      aiTierDistribution = tierSummary,
      equippedRareSkill = player.rareSkillId,
      rareSkillCooldown = player.rareCooldown,
      rareSkillActiveSec = player.rareActiveTimer,
      reviveCardArmed = player.reviveCardArmed,
      reviveCardUsed = player.reviveCardUsed,
      playerReversed = player.reverseControlTimer > 0f,
      playerFrozen = player.freezeTimer > 0f,
      playerDancing = player.danceTimer > 0f,
    )
  }
}
