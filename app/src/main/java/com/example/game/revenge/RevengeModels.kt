package com.example.game.revenge

import com.example.game.model.AiPersonality
import com.example.game.model.AiSkillTier

enum class DuelOutcome(
  val title: String,
  val medalTitle: String,
  val badgeHex: Long,
  val baseBonus: Long,
) {
  WIN(
    title = "MENANG TELAK!",
    medalTitle = "Revenge Winner",
    badgeHex = 0xFF10B981,
    baseBonus = 45_000L,
  ),
  LOSE(
    title = "KALAH TIPIS...",
    medalTitle = "Korban Balas Dendam",
    badgeHex = 0xFFEF4444,
    baseBonus = 8_000L,
  ),
  DRAW(
    title = "DOUBLE KO!",
    medalTitle = "Medali Double KO",
    badgeHex = 0xFFF59E0B,
    baseBonus = 25_000L,
  ),
  OPPONENT_FLED(
    title = "LAWAN KABUR!",
    medalTitle = "Tukang Kabur",
    badgeHex = 0xFFA855F7,
    baseBonus = 20_000L,
  ),
}

enum class DuelAction {
  IDLE,
  JAB_LEFT,
  HOOK_RIGHT,
  DODGE,
  GUARD,
  STUNNED,
  TAUNT,
  FLEE,
  KO,
  VICTORY,
}

enum class DuelFighterAiArchetype(val label: String) {
  ROOKIE("Pemula"),
  AGGRESSIVE("Agresif"),
  DEFENSIVE("Defensif"),
  PRO("Profesional"),
  COWARD("Penakut"),
  ARROGANT("Sombong"),
}

data class DuelFighterSnapshot(
  val snakeId: Int,
  val name: String,
  val personality: AiPersonality,
  val skillTier: AiSkillTier,
  val headHex: Long,
  val bodyHex: Long,
  val stripeHex: Long,
  val hasCrown: Boolean,
  val isBoss: Boolean,
)

data class BoxingGloveCosmetic(
  val id: String,
  val name: String,
  val price: Long,
  val colorHex: Long,
  val trimHex: Long,
  val isFree: Boolean = false,
)

data class GhostCostumeCosmetic(
  val id: String,
  val name: String,
  val price: Long,
  val tintHex: Long,
  val glowHex: Long,
  val isFree: Boolean = false,
)

data class HitEffectCosmetic(
  val id: String,
  val name: String,
  val price: Long,
  val sparkHex: Long,
  val isFree: Boolean = false,
)

data class VictoryPoseCosmetic(
  val id: String,
  val name: String,
  val price: Long,
  val label: String,
  val isFree: Boolean = false,
)

object RevengeCatalog {
  const val DAILY_DUEL_BONUS_CAP = 180_000L
  const val DUEL_DURATION_SEC = 25f
  const val DOUBLE_KO_ACHIEVEMENT_ID = "sama_sama_apes"

  val gloves: List<BoxingGloveCosmetic> = listOf(
    BoxingGloveCosmetic("red_classic", "Merah Klasik", 0L, 0xFFEF4444, 0xFFFFFFFF, isFree = true),
    BoxingGloveCosmetic("gold_sultan", "Emas Sultan", 160_000L, 0xFFF59E0B, 0xFFFDE047),
    BoxingGloveCosmetic("neon_cyber", "Neon Pelangi", 220_000L, 0xFF06B6D4, 0xFFEC4899),
    BoxingGloveCosmetic("chili_boom", "Sambal Meledak", 140_000L, 0xFFF97316, 0xFFFACC15),
  )

  val costumes: List<GhostCostumeCosmetic> = listOf(
    GhostCostumeCosmetic("mist_white", "Kabut Putih", 0L, 0xFFE2E8F0, 0xFF93C5FD, isFree = true),
    GhostCostumeCosmetic("mint_spirit", "Arwah Zamrud", 150_000L, 0xFF6EE7B7, 0xFF10B981),
    GhostCostumeCosmetic("royal_ectoplasm", "Raja Ektoplasma", 260_000L, 0xFFD8B4FE, 0xFFFBBF24),
  )

  val hitEffects: List<HitEffectCosmetic> = listOf(
    HitEffectCosmetic("comic_stars", "Bintang Komik", 0L, 0xFFFDE047, isFree = true),
    HitEffectCosmetic("rupiah_burst", "Ledakan Koin", 180_000L, 0xFF34D399),
    HitEffectCosmetic("lightning_pow", "Petir POW!", 240_000L, 0xFF38BDF8),
  )

  val victoryPoses: List<VictoryPoseCosmetic> = listOf(
    VictoryPoseCosmetic("champ_flex", "Flex Juara", 0L, "JUARA!", isFree = true),
    VictoryPoseCosmetic("sultan_wave", "Salam Sultan", 120_000L, "SULTAN!",),
    VictoryPoseCosmetic("ghost_dance", "Joget Arwah", 190_000L, "ASEK!"),
  )

  val commentaryStart = listOf(
    "BALAS DENDAM DIMULAI!",
    "DING! DING! WAKTU TINJU ARWAH!",
    "SIAPA RAJA RING HANTU?",
  )
  val commentaryHit = listOf(
    "WADUH! KENA MENTAL!",
    "BUK! BINTANGNYA MUTER!",
    "ULAR INI TERNYATA JAGO TINJU!",
    "OHHH! COUNTER MANTAP!",
  )
  val commentaryTaunt = listOf(
    "SINI KALAU BERANI!",
    "CUMA SEGITU DOANG?",
    "HEHE, GAMPANG BANGET!",
  )
  val commentaryFlee = listOf(
    "AMPUN BANG, KABURRR!",
    "ADUH SAKIT, PULANG DULU!",
  )
  val commentaryWin = listOf(
    "JUARA DUNIA AKHIRAT!",
    "DENDAM TERBALASKAN!",
  )
  val commentaryDoubleKo = "DUA-DUANYA TIDAK SELAMAT!"

  fun gloveById(id: String): BoxingGloveCosmetic = gloves.firstOrNull { it.id == id } ?: gloves.first()
  fun costumeById(id: String): GhostCostumeCosmetic = costumes.firstOrNull { it.id == id } ?: costumes.first()
  fun hitEffectById(id: String): HitEffectCosmetic = hitEffects.firstOrNull { it.id == id } ?: hitEffects.first()
  fun victoryPoseById(id: String): VictoryPoseCosmetic = victoryPoses.firstOrNull { it.id == id } ?: victoryPoses.first()

  /**
   * Anti-farming cap: limits bonus virtual Rupiah earned per calendar day from duels.
   */
  fun computeBalancedBonus(
    outcome: DuelOutcome,
    alreadyEarnedToday: Long,
    matchDurationSec: Float,
  ): Long {
    val remainingCap = (DAILY_DUEL_BONUS_CAP - alreadyEarnedToday).coerceAtLeast(0L)
    if (remainingCap <= 0L) return 0L
    // Very short matches grant reduced bonus to discourage intentional instant-death farming
    val antiSpamScale = if (matchDurationSec < 12f) 0.5f else 1.0f
    val raw = (outcome.baseBonus * antiSpamScale).toLong()
    return raw.coerceAtMost(remainingCap)
  }

  fun mapArchetype(personality: AiPersonality, skillTier: AiSkillTier): DuelFighterAiArchetype = when {
    skillTier == AiSkillTier.PEMULA && personality == AiPersonality.PEMULA -> DuelFighterAiArchetype.ROOKIE
    personality == AiPersonality.DEFENSIF -> DuelFighterAiArchetype.DEFENSIVE
    personality == AiPersonality.PENJELAJAH && skillTier == AiSkillTier.PEMULA -> DuelFighterAiArchetype.COWARD
    personality == AiPersonality.LICIK -> DuelFighterAiArchetype.ARROGANT
    personality == AiPersonality.AGRESIF || personality == AiPersonality.PEMBURU -> DuelFighterAiArchetype.AGGRESSIVE
    skillTier == AiSkillTier.PROFESIONAL || skillTier == AiSkillTier.MASTER -> DuelFighterAiArchetype.PRO
    else -> DuelFighterAiArchetype.AGGRESSIVE
  }
}

data class DuelResult(
  val outcome: DuelOutcome,
  val opponentName: String,
  val opponentArchetype: DuelFighterAiArchetype,
  val playerHpLeft: Int,
  val opponentHpLeft: Int,
  val bonusRupiah: Long,
  val commentary: String,
  val maxCombo: Int,
  val countersLanded: Int,
  val durationSec: Float,
)

data class DoubleKoInfo(
  val playerName: String,
  val opponentName: String,
  val message: String = RevengeCatalog.commentaryDoubleKo,
  val achievementTitle: String = "SAMA-SAMA APES",
)
