package com.example.game.model

import kotlin.math.abs

enum class RupiahDenomination(
  val code: String,
  val label: String,
  val shortLabel: String,
  val value: Long,
  val points: Int,
  val weight: Int,
  val width: Float,
  val height: Float,
  val primaryHex: Long,
  val secondaryHex: Long,
  val accentHex: Long,
  val isRare: Boolean,
) {
  RP_5K(
    code = "5k",
    label = "Rp5.000",
    shortLabel = "5K",
    value = 5_000L,
    points = 5,
    weight = 42,
    width = 30f,
    height = 18f,
    primaryHex = 0xFFD99B26,
    secondaryHex = 0xFFFFE08A,
    accentHex = 0xFF7B4B00,
    isRare = false,
  ),
  RP_10K(
    code = "10k",
    label = "Rp10.000",
    shortLabel = "10K",
    value = 10_000L,
    points = 10,
    weight = 27,
    width = 33f,
    height = 19f,
    primaryHex = 0xFF8B5CF6,
    secondaryHex = 0xFFE3D5FF,
    accentHex = 0xFF3E187C,
    isRare = false,
  ),
  RP_20K(
    code = "20k",
    label = "Rp20.000",
    shortLabel = "20K",
    value = 20_000L,
    points = 20,
    weight = 16,
    width = 36f,
    height = 21f,
    primaryHex = 0xFF10B981,
    secondaryHex = 0xFFB8FFE2,
    accentHex = 0xFF065239,
    isRare = false,
  ),
  RP_50K(
    code = "50k",
    label = "Rp50.000",
    shortLabel = "50K",
    value = 50_000L,
    points = 50,
    weight = 11,
    width = 40f,
    height = 23f,
    primaryHex = 0xFF0EA5E9,
    secondaryHex = 0xFFC2ECFF,
    accentHex = 0xFF0B416A,
    isRare = true,
  ),
  RP_100K(
    code = "100k",
    label = "Rp100.000",
    shortLabel = "100K",
    value = 100_000L,
    points = 100,
    weight = 4,
    width = 44f,
    height = 25f,
    primaryHex = 0xFFEF4444,
    secondaryHex = 0xFFFFD6D6,
    accentHex = 0xFF7A0C16,
    isRare = true,
  );

  companion object {
    val totalWeight: Int = entries.sumOf { it.weight }

    fun fromValue(v: Long): RupiahDenomination =
      entries.firstOrNull { it.value == v } ?: RP_5K

    fun pickWeighted(roll: Int): RupiahDenomination {
      var cursor = ((roll % totalWeight) + totalWeight) % totalWeight
      for (item in entries) {
        if (cursor < item.weight) return item
        cursor -= item.weight
      }
      return RP_5K
    }
  }
}

enum class ItemRarity(
  val label: String,
  val badgeHex: Long,
  val glowHex: Long = badgeHex,
  val chestWeightTenths: Int = 0, // Tenths of a percent (sum = 1000 => 100.0%)
  val particleCount: Int = 10,
) {
  COMMON("Common", 0xFF22C55E, 0xFF86EFAC, chestWeightTenths = 400, particleCount = 8),
  RARE("Rare", 0xFF38BDF8, 0xFF7DD3FC, chestWeightTenths = 260, particleCount = 12),
  EPIC("Epic", 0xFFA855F7, 0xFFD8B4FE, chestWeightTenths = 150, particleCount = 16),
  LEGENDARY("Legendary", 0xFFF59E0B, 0xFFFDE047, chestWeightTenths = 95, particleCount = 22),
  MYTHIC("Mythic", 0xFFEC4899, 0xFFF9A8D4, chestWeightTenths = 58, particleCount = 28),
  DIVINE("Divine", 0xFF06B6D4, 0xFFFEF08A, chestWeightTenths = 29, particleCount = 34),
  FORBIDDEN("Forbidden", 0xFFEF4444, 0xFF991B1B, chestWeightTenths = 8, particleCount = 42);

  val chestChancePercent: Float get() = chestWeightTenths / 10f
}

enum class ItemId(
  val title: String,
  val shortTag: String,
  val description: String,
  val price: Long,
  val rarity: ItemRarity,
  val cooldownSec: Float,
  val durationSec: Float,
  val range: Float,
  val iconHex: Long,
  val counterHint: String,
  val isOffensive: Boolean,
) {
  BOXING_GLOVE(
    title = "Sarung Tinju",
    shortTag = "TINJU",
    description = "Dorong lawan jauh dengan pukulan pegas lucu!",
    price = 80_000L,
    rarity = ItemRarity.COMMON,
    cooldownSec = 6f,
    durationSec = 0.5f,
    range = 240f,
    iconHex = 0xFFEF4444,
    counterHint = "Bubble Shield / Mode Hantu",
    isOffensive = true,
  ),
  BANANA_PEEL(
    title = "Kulit Pisang",
    shortTag = "PISANG",
    description = "Jatuhkan jebakan licin yang bikin lawan tergelincir.",
    price = 60_000L,
    rarity = ItemRarity.COMMON,
    cooldownSec = 5.5f,
    durationSec = 10f,
    range = 95f,
    iconHex = 0xFFFACC15,
    counterHint = "Hindari garis jalur",
    isOffensive = true,
  ),
  SHOCK_SPRING(
    title = "Pegas Kejut",
    shortTag = "PEGAS",
    description = "Lontarkan ular ke depan untuk kabur atau menyalip!",
    price = 90_000L,
    rarity = ItemRarity.COMMON,
    cooldownSec = 5f,
    durationSec = 1.1f,
    range = 160f,
    iconHex = 0xFF38BDF8,
    counterHint = "Jaga jarak belok",
    isOffensive = false,
  ),
  BUBBLE_SHIELD(
    title = "Bubble Shield",
    shortTag = "SHIELD",
    description = "Melindungi dari 1 tabrakan mematikan sementara.",
    price = 120_000L,
    rarity = ItemRarity.RARE,
    cooldownSec = 10f,
    durationSec = 5.5f,
    range = 80f,
    iconHex = 0xFF22D3EE,
    counterHint = "Tunggu durasi habis",
    isOffensive = false,
  ),
  RUPIAH_MAGNET(
    title = "Magnet Rupiah",
    shortTag = "MAGNET",
    description = "Menarik semua lembaran Rupiah di sekitar ular.",
    price = 150_000L,
    rarity = ItemRarity.RARE,
    cooldownSec = 9f,
    durationSec = 5.0f,
    range = 290f,
    iconHex = 0xFF10B981,
    counterHint = "Cepat ambil uang langka",
    isOffensive = false,
  ),
  GHOST_MODE(
    title = "Mode Hantu",
    shortTag = "HANTU",
    description = "Tembus tubuh ular lain dalam wujud semi-transparan!",
    price = 180_000L,
    rarity = ItemRarity.RARE,
    cooldownSec = 12f,
    durationSec = 3.8f,
    range = 0f,
    iconHex = 0xFFC084FC,
    counterHint = "Jangan terjebak saat berakhir",
    isOffensive = false,
  ),
  FART_BOMB(
    title = "Bom Kentut",
    shortTag = "KENTUT",
    description = "Lepas awan asap hijau yang mengaburkan pandangan lawan.",
    price = 110_000L,
    rarity = ItemRarity.COMMON,
    cooldownSec = 8.5f,
    durationSec = 5.0f,
    range = 220f,
    iconHex = 0xFF84CC16,
    counterHint = "Menjauh dari awan",
    isOffensive = true,
  ),
  BUTT_ROCKET(
    title = "Roket Bokong",
    shortTag = "ROKET",
    description = "Turbo ledakan ekstra cepat dengan jejak api kartun!",
    price = 160_000L,
    rarity = ItemRarity.EPIC,
    cooldownSec = 8f,
    durationSec = 2.6f,
    range = 0f,
    iconHex = 0xFFF97316,
    counterHint = "Pasang Kulit Pisang",
    isOffensive = false,
  ),
  KING_CROWN(
    title = "Mahkota Raja",
    shortTag = "RAJA",
    description = "Aura intimidasi bikin ular kecil kabur & poin +25%.",
    price = 420_000L,
    rarity = ItemRarity.LEGENDARY,
    cooldownSec = 16f,
    durationSec = 6.5f,
    range = 330f,
    iconHex = 0xFFFBBF24,
    counterHint = "Kepung dari sisi buta",
    isOffensive = true,
  ),
  RAINBOW_LIGHTNING(
    title = "Petir Pelangi",
    shortTag = "PETIR",
    description = "Dash kilat warna-warni yang menyetrum ular dekat.",
    price = 480_000L,
    rarity = ItemRarity.LEGENDARY,
    cooldownSec = 14f,
    durationSec = 2.0f,
    range = 260f,
    iconHex = 0xFFEC4899,
    counterHint = "Bubble Shield",
    isOffensive = true,
  ),
  BLACK_HOLE(
    title = "Lubang Hitam",
    shortTag = "HOLE",
    description = "Menyedot uang dan ular kecil ke pusaran gravitasi!",
    price = 550_000L,
    rarity = ItemRarity.LEGENDARY,
    cooldownSec = 18f,
    durationSec = 4.5f,
    range = 310f,
    iconHex = 0xFF6366F1,
    counterHint = "Gunakan Pegas/Roket keluar",
    isOffensive = true,
  ),
  DRAGON_BREATH(
    title = "Napas Naga",
    shortTag = "NAGA",
    description = "Semburan api kartun yang mengacaukan kemudi lawan.",
    price = 500_000L,
    rarity = ItemRarity.LEGENDARY,
    cooldownSec = 15f,
    durationSec = 3.2f,
    range = 280f,
    iconHex = 0xFFFB7185,
    counterHint = "Belok tegak lurus",
    isOffensive = true,
  );
}

enum class ItemCombo(
  val title: String,
  val recipeLabel: String,
  val effectSummary: String,
  val firstItem: ItemId,
  val secondItem: ItemId?,
  val requiresGoldenTreasure: Boolean = false,
) {
  SUPER_DASH(
    title = "SUPER DASH!",
    recipeLabel = "Roket Bokong + Petir Pelangi",
    effectSummary = "Ledakan turbo pelangi ekstra cepat + kebal dorongan!",
    firstItem = ItemId.BUTT_ROCKET,
    secondItem = ItemId.RAINBOW_LIGHTNING,
  ),
  MONEY_VACUUM(
    title = "MONEY VACUUM!",
    recipeLabel = "Magnet Rupiah + Golden Treasure",
    effectSummary = "Radius sedot raksasa & bonus nilai Rupiah 1.5x!",
    firstItem = ItemId.RUPIAH_MAGNET,
    secondItem = null,
    requiresGoldenTreasure = true,
  ),
  GHOST_CHAOS(
    title = "GHOST CHAOS!",
    recipeLabel = "Bom Kentut + Mode Hantu",
    effectSummary = "Tembus lawan sambil menebar badai asap bingung!",
    firstItem = ItemId.FART_BOMB,
    secondItem = ItemId.GHOST_MODE,
  ),
  SUPER_PUNCH(
    title = "SUPER PUNCH!",
    recipeLabel = "Sarung Tinju + Pegas Kejut",
    effectSummary = "Terjang maju dan hempas lawan 2x lebih jauh!",
    firstItem = ItemId.BOXING_GLOVE,
    secondItem = ItemId.SHOCK_SPRING,
  );

  companion object {
    fun detect(
      activated: ItemId,
      activeEffects: Set<ItemId>,
      goldenTreasureActive: Boolean,
    ): ItemCombo? {
      if (activated == ItemId.RUPIAH_MAGNET && goldenTreasureActive) return MONEY_VACUUM
      for (combo in entries) {
        if (combo.requiresGoldenTreasure) continue
        val other = combo.secondItem ?: continue
        if (activated == combo.firstItem && other in activeEffects) return combo
        if (activated == other && combo.firstItem in activeEffects) return combo
      }
      return null
    }
  }
}

enum class GameMode(
  val title: String,
  val tagline: String,
  val arenaRadius: Float,
  val botCount: Int,
  val startLength: Int,
  val foodTarget: Int,
  val chaosFactor: Float,
  val bankBonusMultiplier: Float,
  val badgeHex: Long,
) {
  CLASSIC(
    title = "Classic",
    tagline = "Arena ular klasik penuh Rupiah & rival cerdas",
    arenaRadius = 1550f,
    botCount = 12,
    startLength = 14,
    foodTarget = 115,
    chaosFactor = 0.6f,
    bankBonusMultiplier = 1.0f,
    badgeHex = 0xFF10B981,
  ),
  CHAOS(
    title = "Chaos",
    tagline = "Item liar, hujan uang, meteor & ledakan nonstop!",
    arenaRadius = 1500f,
    botCount = 14,
    startLength = 16,
    foodTarget = 150,
    chaosFactor = 2.0f,
    bankBonusMultiplier = 1.25f,
    badgeHex = 0xFFF97316,
  ),
  GIANT_BATTLE(
    title = "Giant Battle",
    tagline = "Semua mulai raksasa — satu kepungan langsung jackpot!",
    arenaRadius = 1800f,
    botCount = 10,
    startLength = 34,
    foodTarget = 160,
    chaosFactor = 1.0f,
    bankBonusMultiplier = 1.35f,
    badgeHex = 0xFF8B5CF6,
  ),
  SURVIVAL(
    title = "Survival",
    tagline = "Zona bahaya menyempit, bertahan jadi yang terakhir!",
    arenaRadius = 1450f,
    botCount = 13,
    startLength = 15,
    foodTarget = 95,
    chaosFactor = 1.15f,
    bankBonusMultiplier = 1.4f,
    badgeHex = 0xFFEF4444,
  ),
  TEAM_BATTLE(
    title = "Team Battle",
    tagline = "Tim Merah vs Tim Biru — lindungi kawan & sikat lawan!",
    arenaRadius = 1650f,
    botCount = 13,
    startLength = 16,
    foodTarget = 135,
    chaosFactor = 0.9f,
    bankBonusMultiplier = 1.3f,
    badgeHex = 0xFF0EA5E9,
  ),
  BOSS_BATTLE(
    title = "Boss Battle",
    tagline = "Hadapi Naga Sultan raksasa & rebut harta emasnya!",
    arenaRadius = 1650f,
    botCount = 9,
    startLength = 18,
    foodTarget = 140,
    chaosFactor = 1.4f,
    bankBonusMultiplier = 1.6f,
    badgeHex = 0xFFF59E0B,
  ),
}

enum class AiPersonality(
  val title: String,
  val aggression: Float,
  val bravery: Float,
  val greed: Float,
  val caution: Float,
  val trickiness: Float,
) {
  PEMULA("Pemula", 0.15f, 0.25f, 0.85f, 0.40f, 0.10f),
  PENJELAJAH("Penjelajah", 0.25f, 0.45f, 0.90f, 0.65f, 0.20f),
  PEMBURU("Pemburu", 0.78f, 0.72f, 0.60f, 0.55f, 0.55f),
  DEFENSIF("Defensif", 0.22f, 0.35f, 0.70f, 0.92f, 0.45f),
  AGRESIF("Agresif", 0.92f, 0.88f, 0.45f, 0.30f, 0.60f),
  LICIK("Licik", 0.62f, 0.60f, 0.72f, 0.70f, 0.95f),
  PROFESIONAL("Profesional", 0.68f, 0.68f, 0.82f, 0.88f, 0.78f),
  MASTER("Master", 0.80f, 0.80f, 0.88f, 0.95f, 0.92f),
}

enum class AiSkillTier(
  val label: String,
  val basePercent: Int,
  val reactionDelaySec: Float,
  val perceptionRadius: Float,
  val steeringNoise: Float,
  val dodgeSkill: Float,
  val comboChance: Float,
) {
  PEMULA("Pemula", 25, 0.38f, 340f, 0.42f, 0.30f, 0.05f),
  MENENGAH("Menengah", 35, 0.25f, 440f, 0.26f, 0.54f, 0.18f),
  PINTAR("Pintar", 25, 0.16f, 540f, 0.14f, 0.74f, 0.38f),
  PROFESIONAL("Profesional", 12, 0.10f, 650f, 0.07f, 0.88f, 0.62f),
  MASTER("Master", 3, 0.05f, 760f, 0.025f, 0.96f, 0.85f),
}

enum class ArenaEventType(
  val title: String,
  val subtitle: String,
  val durationSec: Float,
  val accentHex: Long,
) {
  MONEY_RAIN(
    title = "MONEY RAIN!",
    subtitle = "Hujan Rupiah turun di area bercahaya!",
    durationSec = 10f,
    accentHex = 0xFF10B981,
  ),
  GOLDEN_TREASURE(
    title = "GOLDEN TREASURE!",
    subtitle = "Peti emas muncul! Aktifkan Magnet untuk combo!",
    durationSec = 12f,
    accentHex = 0xFFF59E0B,
  ),
  DANGER_ZONE(
    title = "DANGER ZONE!",
    subtitle = "Zona merah berbahaya — segera ke tengah!",
    durationSec = 11f,
    accentHex = 0xFFEF4444,
  ),
  LUCKY_METEOR(
    title = "LUCKY METEOR!",
    subtitle = "Meteor jackpot membawa Rp100.000 & Rp50.000!",
    durationSec = 9f,
    accentHex = 0xFFA855F7,
  ),
}

enum class GraphicsQuality(val label: String, val maxParticles: Int, val drawPatterns: Boolean, val drawGlow: Boolean) {
  LOW("Low", 40, false, false),
  MEDIUM("Medium", 90, true, false),
  HIGH("High", 160, true, true),
}

enum class ControlScheme(val label: String) {
  VIRTUAL_JOYSTICK("Joystick"),
  TOUCH_STEER("Sentuh"),
  KEYBOARD("Keyboard"),
}

data class SnakeSkin(
  val id: String,
  val name: String,
  val description: String,
  val price: Long,
  val headHex: Long,
  val bodyHex: Long,
  val stripeHex: Long,
  val accentHex: Long,
  val hasCrown: Boolean = false,
  val isFree: Boolean = false,
)

data class PetCompanion(
  val id: String,
  val name: String,
  val perkLabel: String,
  val price: Long,
  val bodyHex: Long,
  val earHex: Long,
  val magnetBonus: Float,
  val walletBonus: Float,
  val isFree: Boolean = false,
)

data class BossDef(
  val id: String,
  val name: String,
  val title: String,
  val bounty: Long,
  val headHex: Long,
  val bodyHex: Long,
  val stripeHex: Long,
  val startLength: Int,
)

data class AchievementDef(
  val id: String,
  val title: String,
  val description: String,
  val rewardBank: Long,
  val target: Int,
)

data class DailyChallengeDef(
  val id: String,
  val title: String,
  val description: String,
  val target: Int,
  val rewardBank: Long,
  val metric: String,
)

object GameCatalog {
  val skins: List<SnakeSkin> = listOf(
    SnakeSkin("emerald_classic", "Zamrud Nusantara", "Ular hijau ceria khas arena Rupiah", 0L, 0xFF10B981, 0xFF34D399, 0xFF059669, 0xFFFDE047, isFree = true),
    SnakeSkin("chili_turbo", "Cabai Rawit", "Merah menyala super pedas di tikungan!", 180_000L, 0xFFEF4444, 0xFFFB7185, 0xFFB91C1C, 0xFFFACC15),
    SnakeSkin("ocean_garuda", "Biru Samudra", "Tenang, licin, jago memotong jalur", 260_000L, 0xFF0EA5E9, 0xFF38BDF8, 0xFF0369A1, 0xFFE0F2FE),
    SnakeSkin("sultan_gold", "Sultan Emas", "Mahkota berkilau khusus pengumpul 100K", 650_000L, 0xFFF59E0B, 0xFFFCD34D, 0xFFB45309, 0xFFFFFFFF, hasCrown = true),
    SnakeSkin("neon_disco", "Disko Pelangi", "Irama neon malam minggu di arena!", 480_000L, 0xFFA855F7, 0xFFEC4899, 0xFF38BDF8, 0xFFFDE047),
    SnakeSkin("mie_instan", "Si Mi Instan", "Kuning keriting penuh energi lembur!", 320_000L, 0xFFFACC15, 0xFFFDE047, 0xFFD97706, 0xFFEF4444),
  )

  val pets: List<PetCompanion> = listOf(
    PetCompanion("none", "Tanpa Pet", "Fokus solo dulu", 0L, 0xFF94A3B8, 0xFFCBD5E1, 0f, 0f, isFree = true),
    PetCompanion("kucing_koin", "Kucing Koin", "+18% radius tarik uang", 240_000L, 0xFFFBBF24, 0xFFFB7185, 0.18f, 0.0f),
    PetCompanion("bebek_bank", "Bebek Bankir", "+10% bonus simpan Bank", 380_000L, 0xFF38BDF8, 0xFFFACC15, 0.05f, 0.10f),
    PetCompanion("naga_mini", "Naga Mini", "+15% magnet & +8% Bank", 720_000L, 0xFFA855F7, 0xFFFDE047, 0.15f, 0.08f),
  )

  val bosses: List<BossDef> = listOf(
    BossDef("naga_sultan", "Naga Sultan", "Raja Emas Arena", 500_000L, 0xFFF59E0B, 0xFF7C3AED, 0xFFFDE047, 52),
    BossDef("cobra_kripto", "Kobra Neon", "Penjaga Petir Pelangi", 650_000L, 0xFFEC4899, 0xFF06B6D4, 0xFFFFFFFF, 58),
    BossDef("python_konglomerat", "Piton Konglomerat", "Pemilik Brankas Merah", 800_000L, 0xFFEF4444, 0xFF1E293B, 0xFFFBBF24, 64),
  )

  val achievements: List<AchievementDef> = listOf(
    AchievementDef("first_match", "Pemain Baru", "Selesaikan pertandingan pertamamu", 50_000L, 1),
    AchievementDef("ko_hunter", "Penakluk Rival", "Kalahkan 5 ular lawan", 150_000L, 5),
    AchievementDef("bank_millionaire", "Tabungan Sejuta", "Capai saldo Bank Rp1.000.000", 200_000L, 1_000_000),
    AchievementDef("combo_master", "Ahli Kombinasi", "Aktifkan kombinasi item rahasia 1x", 180_000L, 1),
    AchievementDef("boss_slayer", "Pembasmi Boss", "Kalahkan 1 Boss Arena", 400_000L, 1),
    AchievementDef("long_snake", "Ular Sultan", "Capai panjang ular 60+ segmen", 250_000L, 60),
    AchievementDef("collector_500", "Kolektor Rupiah", "Kumpulkan 100 lembaran uang", 220_000L, 100),
    AchievementDef("sama_sama_apes", "SAMA-SAMA APES", "Alami Double KO bersama lawan!", 150_000L, 1),
  )

  val rivalRoster: List<Pair<String, AiPersonality>> = listOf(
    "Mas Ucup" to AiPersonality.PENJELAJAH,
    "Mba Rina" to AiPersonality.DEFENSIF,
    "Bang Jago" to AiPersonality.AGRESIF,
    "Si Licik" to AiPersonality.LICIK,
    "Dokter Kobra" to AiPersonality.PROFESIONAL,
    "Sultan Dede" to AiPersonality.MASTER,
    "Bocil Turbo" to AiPersonality.PEMULA,
    "Om Kopi" to AiPersonality.PEMBURU,
    "Neng Cuan" to AiPersonality.PROFESIONAL,
    "Kang Bakso" to AiPersonality.PENJELAJAH,
    "Ratu Pisang" to AiPersonality.LICIK,
    "Tante Gas" to AiPersonality.AGRESIF,
    "Budi Santai" to AiPersonality.PEMULA,
    "Siska Pro" to AiPersonality.PEMBURU,
    "Pak RT" to AiPersonality.DEFENSIF,
    "Cak Lontong" to AiPersonality.LICIK,
  )

  fun dailyChallengesFor(daySeed: Int): List<DailyChallengeDef> {
    val s = abs(daySeed)
    return listOf(
      DailyChallengeDef(
        id = "dc_bills_$s",
        title = "Pemburu Lembaran",
        description = "Kumpulkan ${20 + (s % 15)} lembar Rupiah hari ini",
        target = 20 + (s % 15),
        rewardBank = 120_000L,
        metric = "bills",
      ),
      DailyChallengeDef(
        id = "dc_ko_$s",
        title = "Raja Kepung",
        description = "Kalahkan ${2 + (s % 3)} ular rival",
        target = 2 + (s % 3),
        rewardBank = 180_000L,
        metric = "kills",
      ),
      DailyChallengeDef(
        id = "dc_bank_$s",
        title = "Setoran Aman",
        description = "Setor Rp${(150 + (s % 4) * 50)}.000 ke Bank",
        target = (150 + (s % 4) * 50) * 1000,
        rewardBank = 150_000L,
        metric = "banked",
      ),
    )
  }

  fun skinById(id: String): SnakeSkin = skins.firstOrNull { it.id == id } ?: skins.first()
  fun petById(id: String): PetCompanion = pets.firstOrNull { it.id == id } ?: pets.first()
}

fun formatRupiah(amount: Long): String {
  val negative = amount < 0
  val digits = abs(amount).toString()
  val sb = StringBuilder()
  for (i in digits.indices) {
    if (i > 0 && (digits.length - i) % 3 == 0) {
      sb.append('.')
    }
    sb.append(digits[i])
  }
  return if (negative) "-Rp$sb" else "Rp$sb"
}
