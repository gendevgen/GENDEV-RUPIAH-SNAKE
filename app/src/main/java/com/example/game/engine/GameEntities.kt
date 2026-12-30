package com.example.game.engine

import com.example.game.model.AiPersonality
import com.example.game.model.AiSkillTier
import com.example.game.model.ArenaEventType
import com.example.game.model.GameMode
import com.example.game.model.ItemCombo
import com.example.game.model.ItemId
import com.example.game.model.RupiahDenomination
import com.example.game.rare.RareItemId
import com.example.game.rare.SnakeExpression

data class Vec2(var x: Float = 0f, var y: Float = 0f)

class SnakeEntity(
  val id: Int,
  val name: String,
  val isPlayer: Boolean,
  val isBoss: Boolean,
  val teamId: Int, // 0 = free-for-all, 1 = Red, 2 = Blue
  val personality: AiPersonality,
  val skillTier: AiSkillTier,
  val headHex: Long,
  val bodyHex: Long,
  val stripeHex: Long,
  val accentHex: Long,
  val hasCrown: Boolean,
  val petId: String = "none",
) {
  val segments: ArrayList<Vec2> = ArrayList(80)
  var angle: Float = 0f
  var targetAngle: Float = 0f
  var baseSpeed: Float = 178f
  var speed: Float = 178f
  var segmentSpacing: Float = 11f
  var headRadius: Float = 15f
  var bodyRadius: Float = 12.5f
  var boostEnergy: Float = 100f
  var isBoosting: Boolean = false
  var alive: Boolean = true
  var respawnTimer: Float = 0f
  var growthDebt: Float = 0f

  var wallet: Long = 0L
  var score: Long = 0L
  var kills: Int = 0
  var billsEaten: Int = 0
  var combosTriggered: Int = 0
  var maxLength: Int = 14
  var invulnerableTimer: Float = 0f
  var slipTimer: Float = 0f
  var confuseTimer: Float = 0f
  var knockbackVx: Float = 0f
  var knockbackVy: Float = 0f
  var shieldCharges: Int = 0
  var stunTimer: Float = 0f
  var bossPhaseTimer: Float = 0f
  var lastAttackerId: Int = -1
  var fearTimer: Float = 0f

  // Active item slots & cooldowns
  val inventory: ArrayList<ItemId> = ArrayList(4)
  val cooldowns: HashMap<ItemId, Float> = HashMap()
  val activeEffects: HashMap<ItemId, Float> = HashMap()
  var activeCombo: ItemCombo? = null
  var activeComboTimer: Float = 0f

  // AI memory & decision throttling
  var aiDecisionTimer: Float = 0f
  var aiItemDecisionTimer: Float = 1.5f
  var aiStateLabel: String = "Forage"
  var aiTargetX: Float = 0f
  var aiTargetY: Float = 0f
  val grudgeMap: HashMap<Int, Int> = HashMap()
  var botShopTimer: Float = 8f

  // Insane Rare Items & Funny Skill System state (max 1 active primary rare skill)
  var rareSkillId: RareItemId? = null
  var rareCooldown: Float = 0f
  var rareActiveTimer: Float = 0f
  var rareSkillsUsedCount: Int = 0
  var reverseControlTimer: Float = 0f
  var saluteTimer: Float = 0f
  var saluteTargetX: Float = 0f
  var saluteTargetY: Float = 0f
  var freezeTimer: Float = 0f
  var slowIceTimer: Float = 0f
  var danceTimer: Float = 0f
  var fleeGasTimer: Float = 0f
  var fleeGasX: Float = 0f
  var fleeGasY: Float = 0f
  var invisibilityTimer: Float = 0f
  var flyingCarpetTimer: Float = 0f
  var duckRideTimer: Float = 0f
  var helmetBlushTimer: Float = 0f
  var showShameHelmetOnDeath: Boolean = false
  var reviveCardArmed: Boolean = false
  var reviveCardUsed: Boolean = false
  var positionHistoryTimer: Float = 0f
  val positionHistory: ArrayDeque<Vec2> = ArrayDeque(16)
  var expression: SnakeExpression = SnakeExpression.NORMAL

  val headX: Float get() = if (segments.isNotEmpty()) segments[0].x else 0f
  val headY: Float get() = if (segments.isNotEmpty()) segments[0].y else 0f
  val length: Int get() = segments.size

  fun isGhost(): Boolean = (activeEffects[ItemId.GHOST_MODE] ?: 0f) > 0f || invisibilityTimer > 0f || flyingCarpetTimer > 0f
  fun isFlyingCarpet(): Boolean = flyingCarpetTimer > 0f
  fun isInvisible(): Boolean = invisibilityTimer > 0f
  fun hasDuckRide(): Boolean = duckRideTimer > 0f
  fun hasMagnet(): Boolean = (activeEffects[ItemId.RUPIAH_MAGNET] ?: 0f) > 0f
  fun hasCrownAura(): Boolean = (activeEffects[ItemId.KING_CROWN] ?: 0f) > 0f
  fun hasRocket(): Boolean = (activeEffects[ItemId.BUTT_ROCKET] ?: 0f) > 0f
  fun hasRainbow(): Boolean = (activeEffects[ItemId.RAINBOW_LIGHTNING] ?: 0f) > 0f
  fun hasSpring(): Boolean = (activeEffects[ItemId.SHOCK_SPRING] ?: 0f) > 0f
  fun hasDragonBreath(): Boolean = (activeEffects[ItemId.DRAGON_BREATH] ?: 0f) > 0f
  fun hasBubbleShield(): Boolean = shieldCharges > 0 || (activeEffects[ItemId.BUBBLE_SHIELD] ?: 0f) > 0f || helmetBlushTimer > 0f
}

class RupiahFood(
  var id: Int = 0,
  var x: Float = 0f,
  var y: Float = 0f,
  var vx: Float = 0f,
  var vy: Float = 0f,
  var denomination: RupiahDenomination = RupiahDenomination.RP_5K,
  var phase: Float = 0f,
  var rotation: Float = 0f,
  var spinSpeed: Float = 0f,
  var isDropped: Boolean = false,
  var ttl: Float = 90f,
)

enum class HazardType {
  BANANA_PEEL,
  FART_CLOUD,
  BLACK_HOLE,
  DRAGON_FLAME,
  GOLDEN_CHEST,
  METEOR_MARKER,
}

class ArenaHazard(
  var id: Int = 0,
  var type: HazardType = HazardType.BANANA_PEEL,
  var ownerId: Int = -1,
  var x: Float = 0f,
  var y: Float = 0f,
  var radius: Float = 26f,
  var life: Float = 8f,
  var maxLife: Float = 8f,
  var angle: Float = 0f,
  var power: Float = 1f,
)

class Particle(
  var active: Boolean = false,
  var x: Float = 0f,
  var y: Float = 0f,
  var vx: Float = 0f,
  var vy: Float = 0f,
  var size: Float = 6f,
  var colorHex: Long = 0xFFFDE047,
  var life: Float = 0.5f,
  var maxLife: Float = 0.5f,
)

class FloatingText(
  var active: Boolean = false,
  var x: Float = 0f,
  var y: Float = 0f,
  var text: String = "",
  var colorHex: Long = 0xFFFFFFFF,
  var life: Float = 1.0f,
  var maxLife: Float = 1.0f,
  var scale: Float = 1f,
)

data class ArenaEventState(
  val type: ArenaEventType,
  var x: Float,
  var y: Float,
  var radius: Float,
  var remainingSec: Float,
  var totalSec: Float,
  var pulsePhase: Float = 0f,
)

data class ReplayFrame(
  val timeSec: Float,
  val playerX: Float,
  val playerY: Float,
  val playerLength: Int,
  val playerWallet: Long,
  val rank: Int,
)

data class LeaderboardEntry(
  val snakeId: Int,
  val name: String,
  val length: Int,
  val wallet: Long,
  val isPlayer: Boolean,
  val isBoss: Boolean,
  val teamId: Int,
  val alive: Boolean,
  val personality: AiPersonality,
  val skillTier: AiSkillTier,
  val kills: Int,
)

data class SoundEvent(
  val type: SoundEventType,
  val intensity: Float = 1f,
)

enum class SoundEventType {
  EAT_SMALL,
  EAT_BIG,
  ITEM_USE,
  COMBO,
  KO,
  PLAYER_DIE,
  EVENT_START,
  SLIP,
  SHIELD_BREAK,
  PUNCH,
  TREASURE,
  RARE_TOILET,
  RARE_CHICKEN,
  RARE_SANDAL,
  RARE_ROYAL,
  RARE_NUKE_FART,
  RARE_DUCK,
  RARE_GOD_GLOVE,
  RARE_CARPET,
  RARE_REMOTE,
  RARE_HELMET,
  RARE_ICE,
  RARE_TUYUL,
  RARE_DANGDUT,
  RARE_REWIND,
  RARE_REVIVE,
}

data class MatchResult(
  val mode: GameMode,
  val playerName: String,
  val walletEarned: Long,
  val bankBonusAmount: Long,
  val finalRank: Int,
  val totalParticipants: Int,
  val maxLength: Int,
  val billsEaten: Int,
  val kills: Int,
  val combosTriggered: Int,
  val bossDefeated: Boolean,
  val bossId: String?,
  val durationSec: Float,
  val killerName: String?,
  val defeatedRivals: List<String>,
  val replaySummary: List<ReplayFrame>,
  val killerSnapshot: com.example.game.revenge.DuelFighterSnapshot? = null,
  val doubleKoTriggered: Boolean = false,
  val rareSkillsUsed: Int = 0,
  val usedShameHelmet: Boolean = false,
)

data class HudSnapshot(
  val mode: GameMode,
  val elapsedSec: Float,
  val wallet: Long,
  val bank: Long,
  val playerLength: Int,
  val rank: Int,
  val totalSnakes: Int,
  val boostEnergy: Float,
  val isPlayerAlive: Boolean,
  val kills: Int,
  val billsEaten: Int,
  val teamRedScore: Long,
  val teamBlueScore: Long,
  val bossHpPercent: Float?,
  val bossName: String?,
  val activeEvent: ArenaEventState?,
  val activeComboText: String?,
  val bannerNotice: String?,
  val playerInventory: List<ItemId>,
  val playerCooldowns: Map<ItemId, Float>,
  val playerActiveEffects: Map<ItemId, Float>,
  val playerShieldCharges: Int,
  val playerConfused: Boolean,
  val playerSlipped: Boolean,
  val leaderboard: List<LeaderboardEntry>,
  val dangerRadius: Float,
  val arenaRadius: Float,
  val difficultyLabel: String,
  val aiTierDistribution: String,
  // Rare Skill HUD snapshot
  val equippedRareSkill: RareItemId? = null,
  val rareSkillCooldown: Float = 0f,
  val rareSkillActiveSec: Float = 0f,
  val reviveCardArmed: Boolean = false,
  val reviveCardUsed: Boolean = false,
  val playerReversed: Boolean = false,
  val playerFrozen: Boolean = false,
  val playerDancing: Boolean = false,
)
