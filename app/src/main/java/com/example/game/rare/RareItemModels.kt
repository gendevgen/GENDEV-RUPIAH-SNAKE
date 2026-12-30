package com.example.game.rare

import com.example.game.model.AiSkillTier
import com.example.game.model.ItemRarity
import kotlin.random.Random

/**
 * Modular catalog for "SLITHER FUN – INSANE RARE ITEMS & FUNNY SKILL SYSTEM".
 * Decoupled from core movement/collision so new items can be added effortlessly.
 */
enum class RareItemId(
  val title: String,
  val shortTag: String,
  val rarity: ItemRarity,
  val price: Long,
  val cooldownSec: Float,
  val durationSec: Float,
  val range: Float,
  val iconHex: Long,
  val accentHex: Long,
  val comicCallout: String,
  val description: String,
  val counterHint: String,
  val isPassiveOncePerMatch: Boolean = false,
  val isSecret: Boolean = false,
  val secretHint: String = "",
) {
  GOLDEN_TOILET_KING(
    title = "Golden Toilet King",
    shortTag = "TOILET",
    rarity = ItemRarity.MYTHIC,
    price = 50_000L,
    cooldownSec = 14f,
    durationSec = 12f,
    range = 100f,
    iconHex = 0xFFFBBF24,
    accentHex = 0xFFFEF08A,
    comicCallout = "WADUH!",
    description = "Jatuhkan toilet emas! Musuh yang menabrak terpeleset & berputar lucu.",
    counterHint = "Hindari area atau Karpet Sultan",
  ),
  AYAM_SULTAN(
    title = "Ayam Sultan",
    shortTag = "AYAM",
    rarity = ItemRarity.DIVINE,
    price = 100_000L,
    cooldownSec = 18f,
    durationSec = 6.5f,
    range = 380f,
    iconHex = 0xFFF97316,
    accentHex = 0xFFFDE047,
    comicCallout = "KUKURUYUK!",
    description = "Panggil ayam raksasa yang mengejar lawan sambil berkokok & menabrak!",
    counterHint = "Boost menjauh atau Bubble Shield",
  ),
  SENDAL_EMAK(
    title = "Sendal Emak",
    shortTag = "SENDAL",
    rarity = ItemRarity.FORBIDDEN,
    price = 250_000L,
    cooldownSec = 20f,
    durationSec = 3.0f,
    range = 460f,
    iconHex = 0xFFEF4444,
    accentHex = 0xFFFCA5A5,
    comicCallout = "AMPUN EMAK!",
    description = "Lempar sendal otomatis! Kontrol musuh terbalik selama 3 detik.",
    counterHint = "Jubah Tuyul / Bubble Shield",
  ),
  RAJA_NGANGGUR(
    title = "Raja Nganggur",
    shortTag = "RAJA",
    rarity = ItemRarity.MYTHIC,
    price = 75_000L,
    cooldownSec = 16f,
    durationSec = 2.0f,
    range = 310f,
    iconHex = 0xFFF59E0B,
    accentHex = 0xFFC084FC,
    comicCallout = "SULTAN TURUN!",
    description = "Mahkota kerajaan memaksa musuh sekitar memberi hormat 2 detik.",
    counterHint = "Keluar dari lingkaran aura",
  ),
  KENTUT_NUKLIR(
    title = "Kentut Nuklir",
    shortTag = "NUKLIR",
    rarity = ItemRarity.DIVINE,
    price = 150_000L,
    cooldownSec = 19f,
    durationSec = 5.5f,
    range = 240f,
    iconHex = 0xFF84CC16,
    accentHex = 0xFFFEF08A,
    comicCallout = "WADUH!",
    description = "Awan gas jamur raksasa yang membuat semua musuh lari terbirit-birit.",
    counterHint = "Karpet Sultan / kabur cepat",
  ),
  BEBEK_SULTAN(
    title = "Bebek Sultan",
    shortTag = "BEBEK",
    rarity = ItemRarity.MYTHIC,
    price = 90_000L,
    cooldownSec = 15f,
    durationSec = 6.5f,
    range = 0f,
    iconHex = 0xFFFACC15,
    accentHex = 0xFF38BDF8,
    comicCallout = "KWEK SULTAN!",
    description = "Bebek emas menunggangi tubuh ular: +18% kecepatan & +20% nilai Rupiah!",
    counterHint = "Potong jalur saat durasi habis",
  ),
  SARUNG_TINJU_DEWA(
    title = "Sarung Tinju Dewa",
    shortTag = "DEWA",
    rarity = ItemRarity.FORBIDDEN,
    price = 300_000L,
    cooldownSec = 21f,
    durationSec = 1.0f,
    range = 330f,
    iconHex = 0xFFDC2626,
    accentHex = 0xFFFDE047,
    comicCallout = "KENA KAU!",
    description = "Pukulan sarung tinju raksasa dengan knockback komedi dahsyat!",
    counterHint = "Jaga jarak atau Bubble Shield",
  ),
  KARPET_SULTAN(
    title = "Karpet Sultan",
    shortTag = "KARPET",
    rarity = ItemRarity.MYTHIC,
    price = 120_000L,
    cooldownSec = 17f,
    durationSec = 3.8f,
    range = 0f,
    iconHex = 0xFFA855F7,
    accentHex = 0xFFFBBF24,
    comicCallout = "SULTAN TURUN!",
    description = "Terbang di atas karpet ajaib untuk melewati rintangan & ular lain!",
    counterHint = "Tetap terkurung batas dinding arena",
  ),
  REMOTE_EMAK(
    title = "Remote Emak",
    shortTag = "REMOTE",
    rarity = ItemRarity.DIVINE,
    price = 160_000L,
    cooldownSec = 19f,
    durationSec = 2.1f,
    range = 340f,
    iconHex = 0xFF06B6D4,
    accentHex = 0xFF67E8F9,
    comicCallout = "CUKUP!",
    description = "Tekan tombol PAUSE! Membekukan musuh sekitar sementara.",
    counterHint = "Bubble Shield / jangan berkerumun",
  ),
  HELM_ANTI_MALU(
    title = "Helm Anti Malu",
    shortTag = "HELM",
    rarity = ItemRarity.LEGENDARY,
    price = 65_000L,
    cooldownSec = 13f,
    durationSec = 4.0f,
    range = 140f,
    iconHex = 0xFFFB7185,
    accentHex = 0xFFFDE047,
    comicCallout = "ADUH! MALU!",
    description = "Perisai malu-malu dorong lawan & animasi helm lucu saat kalah!",
    counterHint = "Tunggu efek pelindung habis",
  ),
  KULKAS_BERJALAN(
    title = "Kulkas Berjalan",
    shortTag = "KULKAS",
    rarity = ItemRarity.MYTHIC,
    price = 110_000L,
    cooldownSec = 16f,
    durationSec = 3.2f,
    range = 290f,
    iconHex = 0xFF38BDF8,
    accentHex = 0xFFE0F2FE,
    comicCallout = "WADUH! BEKU!",
    description = "Gelombang es kartun yang memperlambat gerak lawan sebesar 50%!",
    counterHint = "Boost atau Karpet Sultan",
  ),
  JUBAH_TUYUL(
    title = "Jubah Tuyul",
    shortTag = "TUYUL",
    rarity = ItemRarity.DIVINE,
    price = 175_000L,
    cooldownSec = 20f,
    durationSec = 3.2f,
    range = 0f,
    iconHex = 0xFF8B5CF6,
    accentHex = 0xFFA7F3D0,
    comicCallout = "HILANG!",
    description = "Menghilang sementara dan meninggalkan bayangan sandal pengecoh!",
    counterHint = "Amati bayangan sandalnya",
  ),
  MIC_DANGDUT(
    title = "Mic Dangdut",
    shortTag = "DANGDUT",
    rarity = ItemRarity.LEGENDARY,
    price = 55_000L,
    cooldownSec = 13.5f,
    durationSec = 2.6f,
    range = 290f,
    iconHex = 0xFFEC4899,
    accentHex = 0xFFFDE047,
    comicCallout = "TARIK SIS!",
    description = "Alunan dangdut singkat memaksa ular musuh berjoget goyang!",
    counterHint = "Menjauh dari radius speaker",
  ),
  JAM_MUNDUR(
    title = "Jam Mundur",
    shortTag = "MUNDUR",
    rarity = ItemRarity.FORBIDDEN,
    price = 280_000L,
    cooldownSec = 24f,
    durationSec = 2.5f,
    range = 0f,
    iconHex = 0xFF0EA5E9,
    accentHex = 0xFFF59E0B,
    comicCallout = "REWIND!",
    description = "Kembalikan posisi ular hidup ke 2,5 detik lalu. Tidak membatalkan kematian!",
    counterHint = "Tidak bekerja setelah mati",
  ),
  KARTU_BEBAS_MATI(
    title = "Kartu Bebas Mati",
    shortTag = "KARTU",
    rarity = ItemRarity.FORBIDDEN,
    price = 350_000L,
    cooldownSec = 0f,
    durationSec = 2.2f,
    range = 0f,
    iconHex = 0xFFFDE047,
    accentHex = 0xFFEF4444,
    comicCallout = "SELAMAT!",
    description = "Pasif 1x per pertandingan: selamat dari 1 tabrakan fatal lalu hangus!",
    counterHint = "Hanya berlaku 1x per match",
    isPassiveOncePerMatch = true,
  ),
  SENDAL_SULTAN_ABADI(
    title = "Sendal Sultan Abadi",
    shortTag = "ABADI",
    rarity = ItemRarity.FORBIDDEN,
    price = 0L,
    cooldownSec = 22f,
    durationSec = 2.6f,
    range = 480f,
    iconHex = 0xFFFBBF24,
    accentHex = 0xFFEF4444,
    comicCallout = "SULTAN TURUN!",
    description = "ITEM RAHASIA! Melempar 3 sendal emas ke musuh sekaligus + hujan konfeti!",
    counterHint = "Bubble Shield / Jubah Tuyul",
    isSecret = true,
    secretHint = "Miliki Sendal Emak & Karpet Sultan, lalu capai 10 KO atau Double KO!",
  );

  companion object {
    val shopVisible: List<RareItemId> = entries.filter { !it.isSecret }
    val secretItems: List<RareItemId> = entries.filter { it.isSecret }

    fun fromNameOrNull(name: String): RareItemId? =
      entries.firstOrNull { it.name == name }

    fun forTierPool(tier: AiSkillTier): List<RareItemId> = when (tier) {
      AiSkillTier.PEMULA -> emptyList()
      AiSkillTier.MENENGAH -> listOf(MIC_DANGDUT, HELM_ANTI_MALU)
      AiSkillTier.PINTAR -> listOf(MIC_DANGDUT, HELM_ANTI_MALU, GOLDEN_TOILET_KING, RAJA_NGANGGUR, BEBEK_SULTAN, KULKAS_BERJALAN)
      AiSkillTier.PROFESIONAL -> shopVisible.filter { it.rarity != ItemRarity.FORBIDDEN }
      AiSkillTier.MASTER -> shopVisible.filter { it != KARTU_BEBAS_MATI && it != JAM_MUNDUR }
    }
  }
}

enum class SnakeExpression {
  NORMAL,
  HAPPY,
  SHOCKED,
  DIZZY,
  SHY,
  ROYAL,
  DANCING,
  FROZEN,
  SCARED,
}

enum class RareHazardKind {
  GOLDEN_TOILET,
  SANDAL_HOMING,
  SANDAL_SHADOW,
  AYAM_SULTAN_CHICKEN,
  NUCLEAR_FART_CLOUD,
  ICE_WAVE,
  DANGDUT_WAVE,
  DIVINE_GLOVE_WAVE,
  REMOTE_BEAM,
}

class RareArenaObject(
  var id: Int = 0,
  var kind: RareHazardKind = RareHazardKind.GOLDEN_TOILET,
  var ownerId: Int = -1,
  var targetId: Int = -1,
  var x: Float = 0f,
  var y: Float = 0f,
  var vx: Float = 0f,
  var vy: Float = 0f,
  var radius: Float = 32f,
  var maxRadius: Float = 32f,
  var life: Float = 5f,
  var maxLife: Float = 5f,
  var angle: Float = 0f,
  var golden: Boolean = false,
)

data class ChestRewardOutcome(
  val rarity: ItemRarity,
  val rareItem: RareItemId?,
  val standardItemName: String?,
  val coinRebate: Long,
  val isDuplicate: Boolean,
  val summaryTitle: String,
  val summaryDetail: String,
)

/**
 * 100% offline, transparent-probability Mystery Chest roller (NO real money, NO infinite coin exploit).
 * Duplicate rebate is strictly capped below CHEST_PRICE so opening chests can never farm unlimited coins.
 */
object MysteryChestEngine {
  const val CHEST_PRICE = 45_000L

  val transparentOdds: List<Pair<ItemRarity, Float>> =
    ItemRarity.entries.map { it to it.chestChancePercent }

  fun duplicateRebateFor(rarity: ItemRarity): Long = when (rarity) {
    ItemRarity.COMMON -> 12_000L
    ItemRarity.RARE -> 16_000L
    ItemRarity.EPIC -> 20_000L
    ItemRarity.LEGENDARY -> 26_000L
    ItemRarity.MYTHIC -> 30_000L
    ItemRarity.DIVINE -> 34_000L
    ItemRarity.FORBIDDEN -> 38_000L
  }

  fun pickRarity(rollTenths: Int): ItemRarity {
    var cursor = ((rollTenths % 1000) + 1000) % 1000
    for (rarity in ItemRarity.entries) {
      if (cursor < rarity.chestWeightTenths) return rarity
      cursor -= rarity.chestWeightTenths
    }
    return ItemRarity.COMMON
  }

  fun roll(
    ownedRareIds: Set<String>,
    rng: Random = Random.Default,
  ): ChestRewardOutcome {
    val rarity = pickRarity(rng.nextInt(1000))
    return when (rarity) {
      ItemRarity.COMMON -> ChestRewardOutcome(
        rarity = rarity,
        rareItem = null,
        standardItemName = listOf("BANANA_PEEL", "BOXING_GLOVE", "FART_BOMB").random(rng),
        coinRebate = duplicateRebateFor(rarity),
        isDuplicate = false,
        summaryTitle = "Item Common + Bonus Koin",
        summaryDetail = "Dapat 1 item arena & +Rp12.000!",
      )
      ItemRarity.RARE -> ChestRewardOutcome(
        rarity = rarity,
        rareItem = null,
        standardItemName = listOf("BUBBLE_SHIELD", "RUPIAH_MAGNET", "GHOST_MODE").random(rng),
        coinRebate = duplicateRebateFor(rarity),
        isDuplicate = false,
        summaryTitle = "Item Rare + Bonus Koin",
        summaryDetail = "Dapat 1 item arena langka & +Rp16.000!",
      )
      ItemRarity.EPIC -> ChestRewardOutcome(
        rarity = rarity,
        rareItem = null,
        standardItemName = "BUTT_ROCKET",
        coinRebate = duplicateRebateFor(rarity),
        isDuplicate = false,
        summaryTitle = "Roket Epik + Bonus Koin",
        summaryDetail = "Dapat Roket Bokong & +Rp20.000!",
      )
      ItemRarity.LEGENDARY, ItemRarity.MYTHIC, ItemRarity.DIVINE, ItemRarity.FORBIDDEN -> {
        val pool = RareItemId.shopVisible.filter { it.rarity == rarity }
        val picked = pool.random(rng)
        val duplicate = picked.name in ownedRareIds
        val rebate = if (duplicate) duplicateRebateFor(rarity) else 0L
        ChestRewardOutcome(
          rarity = rarity,
          rareItem = picked,
          standardItemName = null,
          coinRebate = rebate,
          isDuplicate = duplicate,
          summaryTitle = if (duplicate) "Duplikat: ${picked.title}" else picked.title,
          summaryDetail = if (duplicate) {
            "Sudah dimiliki! Diganti cashback Rp${"%,d".format(rebate).replace(',', '.')}."
          } else {
            "ITEM ${rarity.label.uppercase()} BARU! ${picked.description}"
          },
        )
      }
    }
  }
}

enum class RareShopTab(val label: String) {
  ALL("Semua Item"),
  LEGENDARY("Legendary"),
  MYTHIC("Mythic"),
  DIVINE("Divine"),
  FORBIDDEN("Forbidden"),
  CHEST("Mystery Chest"),
  COLLECTION("Koleksi Saya"),
  ARENA_ITEMS("Item Arena"),
}
