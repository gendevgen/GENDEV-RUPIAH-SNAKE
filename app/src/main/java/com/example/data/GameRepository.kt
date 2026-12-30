package com.example.data

import com.example.game.engine.MatchResult
import com.example.game.model.ControlScheme
import com.example.game.model.GameCatalog
import com.example.game.model.GraphicsQuality
import com.example.game.model.ItemId
import com.example.game.model.formatRupiah
import com.example.game.rare.ChestRewardOutcome
import com.example.game.rare.MysteryChestEngine
import com.example.game.rare.RareItemId
import com.example.game.revenge.DuelOutcome
import com.example.game.revenge.DuelResult
import com.example.game.revenge.RevengeCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Calendar

class GameRepository(private val dao: GameDao) {
  private val economyMutex = Mutex()
  val profileFlow: Flow<PlayerProfileEntity> = dao.observeProfile().map { it ?: PlayerProfileEntity() }
  val ownedItemsFlow: Flow<List<OwnedItemEntity>> = dao.observeOwnedItems()
  val unlockedFlow: Flow<Set<String>> = dao.observeUnlocked().map { list -> list.map { it.key }.toSet() }
  val rivalsFlow: Flow<List<RivalRecordEntity>> = dao.observeRivals()
  val historyFlow: Flow<List<MatchHistoryEntity>> = dao.observeMatchHistory()
  val dailyProgressFlow: Flow<Map<String, DailyProgressEntity>> =
    dao.observeDailyProgress().map { list -> list.associateBy { it.challengeId } }
  val ownedRareItemsFlow: Flow<List<OwnedRareItemEntity>> = dao.observeOwnedRareItems()
  val chestLogsFlow: Flow<List<ChestLogEntity>> = dao.observeChestLogs()

  suspend fun ensureSeeded() {
    val existing = dao.getProfile()
    if (existing == null) {
      dao.upsertProfile(PlayerProfileEntity())
      dao.upsertUnlocked(UnlockedCosmeticEntity("SKIN:emerald_classic"))
      dao.upsertUnlocked(UnlockedCosmeticEntity("PET:none"))
      dao.upsertUnlocked(UnlockedCosmeticEntity("GLOVE:red_classic"))
      dao.upsertUnlocked(UnlockedCosmeticEntity("COSTUME:mist_white"))
      dao.upsertUnlocked(UnlockedCosmeticEntity("HITFX:comic_stars"))
      dao.upsertUnlocked(UnlockedCosmeticEntity("POSE:champ_flex"))
      // Starter playful item loadout so players immediately experience funny items!
      dao.upsertOwnedItem(OwnedItemEntity(ItemId.BOXING_GLOVE.name, count = 2, equippedOrder = 0))
      dao.upsertOwnedItem(OwnedItemEntity(ItemId.BANANA_PEEL.name, count = 2, equippedOrder = 1))
      dao.upsertOwnedItem(OwnedItemEntity(ItemId.RUPIAH_MAGNET.name, count = 1, equippedOrder = 2))
    }
  }

  suspend fun getCurrentProfile(): PlayerProfileEntity {
    ensureSeeded()
    return dao.getProfile() ?: PlayerProfileEntity()
  }

  suspend fun getEquippedItems(): List<ItemId> {
    val profile = getCurrentProfile()
    return dao.getOwnedItems()
      .filter { it.equippedOrder >= 0 && it.count > 0 }
      .sortedBy { it.equippedOrder }
      .take(profile.maxInventorySlots)
      .mapNotNull { runCatching { ItemId.valueOf(it.itemId) }.getOrNull() }
  }

  suspend fun getActiveRareSkill(): RareItemId? {
    val profile = getCurrentProfile()
    val rareId = RareItemId.fromNameOrNull(profile.activeRareSkillId) ?: return null
    val owned = dao.getOwnedRareItem(rareId.name)
    return if (owned?.unlocked == true) rareId else null
  }

  suspend fun getGrudgeMap(): Map<String, Int> =
    dao.getAllRivals().associate { it.name to it.grudgeLevel }

  suspend fun buyItem(itemId: ItemId): Result<String> {
    val profile = getCurrentProfile()
    if (profile.bankBalance < itemId.price) {
      return Result.failure(IllegalStateException("Saldo Bank belum cukup! Butuh ${formatRupiah(itemId.price)}"))
    }
    val ownedList = dao.getOwnedItems()
    val existing = ownedList.firstOrNull { it.itemId == itemId.name }
    val equippedCount = ownedList.count { it.equippedOrder >= 0 }
    val autoEquip = if (existing == null && equippedCount < profile.maxInventorySlots) {
      equippedCount
    } else {
      existing?.equippedOrder ?: -1
    }
    dao.upsertProfile(profile.copy(bankBalance = profile.bankBalance - itemId.price))
    dao.upsertOwnedItem(
      OwnedItemEntity(
        itemId = itemId.name,
        count = (existing?.count ?: 0) + 1,
        equippedOrder = autoEquip,
      ),
    )
    return Result.success("${itemId.title} dibeli!")
  }

  suspend fun toggleEquipItem(itemId: ItemId): Result<String> {
    val profile = getCurrentProfile()
    val ownedList = dao.getOwnedItems()
    val target = ownedList.firstOrNull { it.itemId == itemId.name }
      ?: return Result.failure(IllegalStateException("Beli item ini dulu di Toko"))
    if (target.equippedOrder >= 0) {
      dao.upsertOwnedItem(target.copy(equippedOrder = -1))
      // Re-compact slot indices
      ownedList.filter { it.equippedOrder >= 0 && it.itemId != itemId.name }
        .sortedBy { it.equippedOrder }
        .forEachIndexed { idx, row -> dao.upsertOwnedItem(row.copy(equippedOrder = idx)) }
      return Result.success("${itemId.title} dilepas")
    }
    if (target.count <= 0) {
      return Result.failure(IllegalStateException("Stok item habis. Beli dulu di Toko."))
    }
    val equipped = ownedList.filter { it.equippedOrder >= 0 }
    if (equipped.size >= profile.maxInventorySlots) {
      return Result.failure(IllegalStateException("Slot aktif penuh (${profile.maxInventorySlots} item). Lepas satu dulu."))
    }
    dao.upsertOwnedItem(target.copy(equippedOrder = equipped.size))
    return Result.success("${itemId.title} dipasang!")
  }

  suspend fun upgradeInventorySlot(): Result<String> {
    val profile = getCurrentProfile()
    if (profile.maxInventorySlots >= 4) {
      return Result.failure(IllegalStateException("Slot inventaris sudah maksimal (4)"))
    }
    val cost = 450_000L
    if (profile.bankBalance < cost) {
      return Result.failure(IllegalStateException("Butuh ${formatRupiah(cost)} di Bank"))
    }
    dao.upsertProfile(profile.copy(bankBalance = profile.bankBalance - cost, maxInventorySlots = 4))
    return Result.success("Slot aktif ditambah menjadi 4!")
  }

  suspend fun buyOrEquipSkin(skinId: String): Result<String> {
    val skin = GameCatalog.skinById(skinId)
    val profile = getCurrentProfile()
    val key = "SKIN:${skin.id}"
    val unlocked = dao.getUnlocked().any { it.key == key } || skin.isFree
    if (!unlocked) {
      if (profile.bankBalance < skin.price) {
        return Result.failure(IllegalStateException("Saldo Bank belum cukup! Butuh ${formatRupiah(skin.price)}"))
      }
      dao.upsertProfile(profile.copy(bankBalance = profile.bankBalance - skin.price, activeSkinId = skin.id))
      dao.upsertUnlocked(UnlockedCosmeticEntity(key))
      return Result.success("Skin ${skin.name} terbuka & dipakai!")
    }
    dao.upsertProfile(profile.copy(activeSkinId = skin.id))
    return Result.success("Skin ${skin.name} dipakai!")
  }

  suspend fun buyOrEquipPet(petId: String): Result<String> {
    val pet = GameCatalog.petById(petId)
    val profile = getCurrentProfile()
    val key = "PET:${pet.id}"
    val unlocked = dao.getUnlocked().any { it.key == key } || pet.isFree
    if (!unlocked) {
      if (profile.bankBalance < pet.price) {
        return Result.failure(IllegalStateException("Saldo Bank belum cukup! Butuh ${formatRupiah(pet.price)}"))
      }
      dao.upsertProfile(profile.copy(bankBalance = profile.bankBalance - pet.price, activePetId = pet.id))
      dao.upsertUnlocked(UnlockedCosmeticEntity(key))
      return Result.success("Pet ${pet.name} bergabung!")
    }
    dao.upsertProfile(profile.copy(activePetId = pet.id))
    return Result.success("Pet ${pet.name} dipilih!")
  }

  suspend fun recordMatchAndDeposit(result: MatchResult): Long {
    val profile = getCurrentProfile()
    val safeWallet = result.walletEarned.coerceAtLeast(0L)
    val safeBonus = result.bankBonusAmount.coerceAtLeast(0L)
    val deposited = (safeWallet + safeBonus).coerceAtLeast(0L)
    val updated = profile.copy(
      bankBalance = profile.bankBalance + deposited,
      totalMatches = profile.totalMatches + 1,
      totalKills = profile.totalKills + result.kills,
      totalBills = profile.totalBills + result.billsEaten,
      totalCombos = profile.totalCombos + result.combosTriggered,
      totalBanked = profile.totalBanked + deposited,
      bestLength = maxOf(profile.bestLength, result.maxLength),
      bestWallet = maxOf(profile.bestWallet, result.walletEarned),
      bossesDefeated = profile.bossesDefeated + (if (result.bossDefeated) 1 else 0),
      doubleKoCount = profile.doubleKoCount + (if (result.doubleKoTriggered) 1 else 0),
      totalRareSkillsUsed = profile.totalRareSkillsUsed + result.rareSkillsUsed.coerceAtLeast(0),
    )
    dao.upsertProfile(updated)

    if (result.bossDefeated && result.bossId != null) {
      dao.upsertUnlocked(UnlockedCosmeticEntity("BOSS:${result.bossId}"))
    }

    // Update persistent rival memories
    result.defeatedRivals.forEach { rivalName ->
      val current = dao.getRival(rivalName)
      val personality = GameCatalog.rivalRoster.firstOrNull { it.first == rivalName }?.second?.title ?: "Pemburu"
      dao.upsertRival(
        RivalRecordEntity(
          name = rivalName,
          personality = personality,
          winsAgainstPlayer = current?.winsAgainstPlayer ?: 0,
          lossesToPlayer = (current?.lossesToPlayer ?: 0) + 1,
          grudgeLevel = (current?.grudgeLevel ?: 0) + 1,
          lastSeenMs = System.currentTimeMillis(),
        ),
      )
    }
    result.killerName?.takeIf { it != "Batas Arena" }?.let { killer ->
      val current = dao.getRival(killer)
      val personality = GameCatalog.rivalRoster.firstOrNull { it.first == killer }?.second?.title ?: "Agresif"
      dao.upsertRival(
        RivalRecordEntity(
          name = killer,
          personality = personality,
          winsAgainstPlayer = (current?.winsAgainstPlayer ?: 0) + 1,
          lossesToPlayer = current?.lossesToPlayer ?: 0,
          grudgeLevel = current?.grudgeLevel ?: 0,
          lastSeenMs = System.currentTimeMillis(),
        ),
      )
    }

    // Save compact replay summary string
    val highlights = result.replaySummary
      .take(12)
      .joinToString(" | ") { "${it.timeSec.toInt()}s: #${it.rank} (${it.playerLength} seg)" }
    dao.insertMatchHistory(
      MatchHistoryEntity(
        modeName = result.mode.title,
        finalRank = result.finalRank,
        totalParticipants = result.totalParticipants,
        walletEarned = result.walletEarned,
        bankDeposited = deposited,
        maxLength = result.maxLength,
        billsEaten = result.billsEaten,
        kills = result.kills,
        combosTriggered = result.combosTriggered,
        durationSec = result.durationSec.toInt(),
        replaySummary = highlights.ifBlank { "Match cepat" },
      ),
    )

    // Update local daily challenges
    val daySeed = todaySeed()
    GameCatalog.dailyChallengesFor(daySeed).forEach { def ->
      val delta = when (def.metric) {
        "bills" -> result.billsEaten.coerceAtLeast(0)
        "kills" -> result.kills.coerceAtLeast(0)
        "banked" -> deposited.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
        else -> 0
      }
      if (delta > 0) {
        val prev = dao.getDailyProgress(def.id)
        val nextProgress = ((prev?.progress ?: 0).toLong() + delta.toLong())
          .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        dao.upsertDailyProgress(
          DailyProgressEntity(
            challengeId = def.id,
            progress = nextProgress,
            claimed = prev?.claimed ?: false,
          ),
        )
      }
    }

    // Auto-check achievements & secret rare items
    checkAndUnlockAchievements(updated)
    checkAndUnlockSecretItems(updated)
    return deposited
  }

  private suspend fun checkAndUnlockAchievements(profile: PlayerProfileEntity) {
    val unlocked = dao.getUnlocked().map { it.key }.toSet()
    var bonus = 0L
    for (ach in GameCatalog.achievements) {
      val key = "ACH:${ach.id}"
      if (key in unlocked) continue
      val met = when (ach.id) {
        "first_match" -> profile.totalMatches >= ach.target
        "ko_hunter" -> profile.totalKills >= ach.target
        "bank_millionaire" -> profile.bankBalance >= ach.target
        "combo_master" -> profile.totalCombos >= ach.target
        "boss_slayer" -> profile.bossesDefeated >= ach.target
        "long_snake" -> profile.bestLength >= ach.target
        "collector_500" -> profile.totalBills >= ach.target
        RevengeCatalog.DOUBLE_KO_ACHIEVEMENT_ID -> profile.doubleKoCount >= ach.target
        else -> false
      }
      if (met) {
        dao.upsertUnlocked(UnlockedCosmeticEntity(key))
        bonus += ach.rewardBank
      }
    }
    if (bonus > 0L) {
      dao.upsertProfile(profile.copy(bankBalance = profile.bankBalance + bonus))
    }
  }

  suspend fun claimDailyChallenge(challengeId: String, reward: Long): Result<String> {
    val def = GameCatalog.dailyChallengesFor(todaySeed()).firstOrNull { it.id == challengeId }
      ?: return Result.failure(IllegalStateException("Misi harian sudah berganti"))
    val prog = dao.getDailyProgress(challengeId)
      ?: return Result.failure(IllegalStateException("Belum selesai"))
    if (prog.claimed) return Result.failure(IllegalStateException("Sudah diklaim"))
    if (prog.progress < def.target) {
      return Result.failure(IllegalStateException("Progres belum cukup (${prog.progress}/${def.target})"))
    }
    val verifiedReward = def.rewardBank.coerceAtLeast(0L)
    val profile = getCurrentProfile()
    dao.upsertDailyProgress(prog.copy(claimed = true))
    dao.upsertProfile(profile.copy(bankBalance = profile.bankBalance + verifiedReward))
    return Result.success("Hadiah ${formatRupiah(verifiedReward)} masuk Bank!")
  }

  suspend fun updateSettings(
    playerName: String? = null,
    graphicsQuality: GraphicsQuality? = null,
    controlScheme: ControlScheme? = null,
    soundEnabled: Boolean? = null,
  ) {
    val profile = getCurrentProfile()
    dao.upsertProfile(
      profile.copy(
        name = playerName?.take(18)?.ifBlank { profile.name } ?: profile.name,
        graphicsQuality = graphicsQuality?.name ?: profile.graphicsQuality,
        controlScheme = controlScheme?.name ?: profile.controlScheme,
        soundEnabled = soundEnabled ?: profile.soundEnabled,
      ),
    )
  }

  suspend fun getDailyDuelBonusEarned(): Long {
    val profile = getCurrentProfile()
    return if (profile.dailyDuelBonusDate == todaySeed()) profile.dailyDuelBonusTotal else 0L
  }

  suspend fun recordDuelResult(result: DuelResult): Long {
    val profile = getCurrentProfile()
    val today = todaySeed()
    val prevDaily = if (profile.dailyDuelBonusDate == today) profile.dailyDuelBonusTotal else 0L
    val allowedBonus = result.bonusRupiah
      .coerceAtLeast(0L)
      .coerceAtMost((RevengeCatalog.DAILY_DUEL_BONUS_CAP - prevDaily).coerceAtLeast(0L))

    // Bank balance NEVER decreases from losing a duel!
    val updated = profile.copy(
      bankBalance = profile.bankBalance + allowedBonus,
      duelWins = profile.duelWins + (if (result.outcome == DuelOutcome.WIN) 1 else 0),
      duelLosses = profile.duelLosses + (if (result.outcome == DuelOutcome.LOSE) 1 else 0),
      duelDraws = profile.duelDraws + (if (result.outcome == DuelOutcome.DRAW) 1 else 0),
      duelFlees = profile.duelFlees + (if (result.outcome == DuelOutcome.OPPONENT_FLED) 1 else 0),
      dailyDuelBonusDate = today,
      dailyDuelBonusTotal = prevDaily + allowedBonus,
    )
    dao.upsertProfile(updated)

    // Update rival record from duel outcome
    val existingRival = dao.getRival(result.opponentName)
    val personality = GameCatalog.rivalRoster.firstOrNull { it.first == result.opponentName }?.second?.title ?: "Agresif"
    dao.upsertRival(
      RivalRecordEntity(
        name = result.opponentName,
        personality = personality,
        winsAgainstPlayer = (existingRival?.winsAgainstPlayer ?: 0) + (if (result.outcome == DuelOutcome.LOSE) 1 else 0),
        lossesToPlayer = (existingRival?.lossesToPlayer ?: 0) + (if (result.outcome == DuelOutcome.WIN || result.outcome == DuelOutcome.OPPONENT_FLED) 1 else 0),
        grudgeLevel = (existingRival?.grudgeLevel ?: 0) + (if (result.outcome == DuelOutcome.WIN) 1 else 0),
        lastSeenMs = System.currentTimeMillis(),
      ),
    )
    return allowedBonus
  }

  suspend fun buyOrEquipRevengeCosmetic(
    kind: String, // GLOVE, COSTUME, HITFX, POSE
    id: String,
    price: Long,
    isFree: Boolean,
    label: String,
  ): Result<String> {
    if (kind !in setOf("GLOVE", "COSTUME", "HITFX", "POSE")) {
      return Result.failure(IllegalArgumentException("Jenis kosmetik tidak valid"))
    }
    val safePrice = price.coerceAtLeast(0L)
    val profile = getCurrentProfile()
    val key = "$kind:$id"
    val unlocked = isFree || dao.getUnlocked().any { it.key == key }
    if (!unlocked) {
      if (profile.bankBalance < safePrice) {
        return Result.failure(IllegalStateException("Saldo Bank belum cukup! Butuh ${formatRupiah(safePrice)}"))
      }
      dao.upsertUnlocked(UnlockedCosmeticEntity(key))
    }
    val nextBank = if (!unlocked) profile.bankBalance - safePrice else profile.bankBalance
    val updated = when (kind) {
      "GLOVE" -> profile.copy(bankBalance = nextBank, activeGloveId = id)
      "COSTUME" -> profile.copy(bankBalance = nextBank, activeGhostCostumeId = id)
      "HITFX" -> profile.copy(bankBalance = nextBank, activeHitEffectId = id)
      else -> profile.copy(bankBalance = nextBank, activeVictoryPoseId = id)
    }
    dao.upsertProfile(updated)
    return Result.success(if (!unlocked) "$label terbuka & dipakai!" else "$label dipakai!")
  }

  suspend fun buyRareItem(itemId: RareItemId): Result<String> = economyMutex.withLock {
    if (itemId.isSecret) {
      return Result.failure(IllegalStateException("Item rahasia tidak dijual di toko!"))
    }
    val profile = getCurrentProfile()
    val existing = dao.getOwnedRareItem(itemId.name)
    if (existing?.unlocked == true) {
      return Result.failure(IllegalStateException("${itemId.title} sudah kamu miliki!"))
    }
    if (profile.bankBalance < itemId.price) {
      return Result.failure(IllegalStateException("Saldo Bank belum cukup! Butuh ${formatRupiah(itemId.price)}"))
    }
    val updated = profile.copy(
      bankBalance = profile.bankBalance - itemId.price,
      totalRareSpent = profile.totalRareSpent + itemId.price,
      activeRareSkillId = profile.activeRareSkillId.ifBlank { itemId.name },
    )
    dao.upsertProfile(updated)
    dao.upsertOwnedRareItem(
      OwnedRareItemEntity(
        itemId = itemId.name,
        unlocked = true,
        purchaseCount = (existing?.purchaseCount ?: 0) + 1,
        acquiredVia = "SHOP",
      ),
    )
    checkAndUnlockSecretItems(updated)
    return Result.success("${itemId.title} berhasil dibeli!")
  }

  suspend fun equipRareItem(itemId: RareItemId): Result<String> = economyMutex.withLock {
    val profile = getCurrentProfile()
    val owned = dao.getOwnedRareItem(itemId.name)
    if (owned?.unlocked != true) {
      return Result.failure(IllegalStateException("Belum dimiliki! Beli atau buka Mystery Chest."))
    }
    val nextId = if (profile.activeRareSkillId == itemId.name) "" else itemId.name
    dao.upsertProfile(profile.copy(activeRareSkillId = nextId))
    return Result.success(
      if (nextId.isEmpty()) "${itemId.title} dilepas dari slot skill" else "${itemId.title} dipasang sebagai skill utama!",
    )
  }

  suspend fun openMysteryChest(rng: kotlin.random.Random = kotlin.random.Random.Default): Result<ChestRewardOutcome> =
    economyMutex.withLock {
      val profile = getCurrentProfile()
      if (profile.bankBalance < MysteryChestEngine.CHEST_PRICE) {
        return Result.failure(
          IllegalStateException("Saldo Bank belum cukup! Butuh ${formatRupiah(MysteryChestEngine.CHEST_PRICE)}"),
        )
      }
      val ownedRareSet = dao.getOwnedRareItems().filter { it.unlocked }.map { it.itemId }.toSet()
      val outcome = MysteryChestEngine.roll(ownedRareSet, rng)

      val nextBalance = (profile.bankBalance - MysteryChestEngine.CHEST_PRICE + outcome.coinRebate)
        .coerceAtLeast(0L)
      var nextActiveRare = profile.activeRareSkillId

      if (outcome.rareItem != null && !outcome.isDuplicate) {
        dao.upsertOwnedRareItem(
          OwnedRareItemEntity(
            itemId = outcome.rareItem.name,
            unlocked = true,
            purchaseCount = 1,
            acquiredVia = "CHEST",
          ),
        )
        if (nextActiveRare.isBlank()) {
          nextActiveRare = outcome.rareItem.name
        }
      } else if (outcome.standardItemName != null) {
        val prevStd = dao.getOwnedItems().firstOrNull { it.itemId == outcome.standardItemName }
        dao.upsertOwnedItem(
          OwnedItemEntity(
            itemId = outcome.standardItemName,
            count = (prevStd?.count ?: 0) + 1,
            equippedOrder = prevStd?.equippedOrder ?: -1,
          ),
        )
      }

      val updatedProfile = profile.copy(
        bankBalance = nextBalance,
        totalChestsOpened = profile.totalChestsOpened + 1,
        totalRareSpent = profile.totalRareSpent + MysteryChestEngine.CHEST_PRICE,
        activeRareSkillId = nextActiveRare,
      )
      dao.upsertProfile(updatedProfile)
      dao.insertChestLog(
        ChestLogEntity(
          rarityName = outcome.rarity.name,
          rewardTitle = outcome.summaryTitle,
          isDuplicate = outcome.isDuplicate,
          coinRebate = outcome.coinRebate,
        ),
      )
      checkAndUnlockSecretItems(updatedProfile)
      return Result.success(outcome)
    }

  suspend fun checkAndUnlockSecretItems(profile: PlayerProfileEntity): RareItemId? {
    val ownedRare = dao.getOwnedRareItems().filter { it.unlocked }.map { it.itemId }.toSet()
    val secret = RareItemId.SENDAL_SULTAN_ABADI
    if (secret.name in ownedRare) return null
    val hasComboItems = RareItemId.SENDAL_EMAK.name in ownedRare && RareItemId.KARPET_SULTAN.name in ownedRare
    val hasFeat = profile.totalKills >= 10 || profile.doubleKoCount >= 1
    if (hasComboItems && hasFeat) {
      dao.upsertOwnedRareItem(
        OwnedRareItemEntity(
          itemId = secret.name,
          unlocked = true,
          purchaseCount = 0,
          acquiredVia = "SECRET",
        ),
      )
      return secret
    }
    return null
  }

  companion object {
    fun todaySeed(): Int {
      val cal = Calendar.getInstance()
      return cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
    }
  }
}
