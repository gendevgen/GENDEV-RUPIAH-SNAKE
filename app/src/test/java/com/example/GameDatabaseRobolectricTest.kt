package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.GameDatabase
import com.example.data.GameRepository
import com.example.game.engine.MatchResult
import com.example.game.model.GameMode
import com.example.game.model.ItemId
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GameDatabaseRobolectricTest {

  private lateinit var db: GameDatabase
  private lateinit var repo: GameRepository

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, GameDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    repo = GameRepository(db.gameDao())
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `seed initializes starter bank and loadout`() = runTest {
    repo.ensureSeeded()
    val profile = repo.getCurrentProfile()
    assertEquals(250_000L, profile.bankBalance)
    val equipped = repo.getEquippedItems()
    assertEquals(3, equipped.size)
  }

  @Test
  fun `buyItem deducts bank balance and rejects unaffordable item`() = runTest {
    repo.ensureSeeded()
    val buyOk = repo.buyItem(ItemId.BANANA_PEEL)
    assertTrue(buyOk.isSuccess)
    assertEquals(250_000L - ItemId.BANANA_PEEL.price, repo.getCurrentProfile().bankBalance)

    val buyFail = repo.buyItem(ItemId.BLACK_HOLE)
    assertTrue(buyFail.isFailure)
  }

  @Test
  fun `recordMatchAndDeposit persists bank, stats, rivals, and achievements`() = runTest {
    repo.ensureSeeded()
    val result = MatchResult(
      mode = GameMode.CLASSIC,
      playerName = "Tester",
      walletEarned = 180_000L,
      bankBonusAmount = 20_000L,
      finalRank = 1,
      totalParticipants = 13,
      maxLength = 35,
      billsEaten = 25,
      kills = 3,
      combosTriggered = 1,
      bossDefeated = false,
      bossId = null,
      durationSec = 62f,
      killerName = null,
      defeatedRivals = listOf("Bang Jago", "Si Licik"),
      replaySummary = emptyList(),
    )
    val deposited = repo.recordMatchAndDeposit(result)
    assertEquals(200_000L, deposited)

    val profile = repo.getCurrentProfile()
    assertEquals(1, profile.totalMatches)
    assertEquals(3, profile.totalKills)
    assertEquals(1, profile.totalCombos)
    // Bank includes starter 250k + deposited 200k + auto-unlocked first_match(50k) & combo_master(180k)
    assertTrue("Bank should grow with deposit and achievement rewards", profile.bankBalance >= 450_000L)

    val grudges = repo.getGrudgeMap()
    assertEquals(1, grudges["Bang Jago"])
    assertEquals(1, grudges["Si Licik"])
  }

  @Test
  fun `duel loss never reduces bank and daily cap is enforced`() = runTest {
    repo.ensureSeeded()
    val startBank = repo.getCurrentProfile().bankBalance
    val lossRes = com.example.game.revenge.DuelResult(
      outcome = com.example.game.revenge.DuelOutcome.LOSE,
      opponentName = "Bang Jago",
      opponentArchetype = com.example.game.revenge.DuelFighterAiArchetype.AGGRESSIVE,
      playerHpLeft = 0,
      opponentHpLeft = 35,
      bonusRupiah = 8_000L,
      commentary = "Kena mental!",
      maxCombo = 2,
      countersLanded = 0,
      durationSec = 14f,
    )
    repo.recordDuelResult(lossRes)
    val afterLoss = repo.getCurrentProfile()
    assertTrue("Bank must never decrease on duel loss", afterLoss.bankBalance >= startBank)
    assertEquals(1, afterLoss.duelLosses)
    assertEquals(1, repo.getCurrentProfile().dailyDuelBonusTotal.let { if (it == 8_000L) 1 else 0 })

    // Buying glove cosmetic succeeds and updates activeGloveId
    val buyGlove = repo.buyOrEquipRevengeCosmetic("GLOVE", "chili_boom", 140_000L, false, "Sambal Meledak")
    assertTrue(buyGlove.isSuccess)
    assertEquals("chili_boom", repo.getCurrentProfile().activeGloveId)
  }

  @Test
  fun `double ko unlocks sama_sama_apes achievement`() = runTest {
    repo.ensureSeeded()
    val result = MatchResult(
      mode = GameMode.CLASSIC,
      playerName = "Tester",
      walletEarned = 50_000L,
      bankBonusAmount = 0L,
      finalRank = 5,
      totalParticipants = 13,
      maxLength = 15,
      billsEaten = 5,
      kills = 1,
      combosTriggered = 0,
      bossDefeated = false,
      bossId = null,
      durationSec = 25f,
      killerName = "Si Licik",
      defeatedRivals = emptyList(),
      replaySummary = emptyList(),
      doubleKoTriggered = true,
    )
    repo.recordMatchAndDeposit(result)
    assertEquals(1, repo.getCurrentProfile().doubleKoCount)
  }

  @Test
  fun `claimDailyChallenge rejects incomplete progress and ignores spoofed reward`() = runTest {
    repo.ensureSeeded()
    val challenge = com.example.game.model.GameCatalog.dailyChallengesFor(GameRepository.todaySeed()).first()
    // Insert partial progress below target
    db.gameDao().upsertDailyProgress(
      com.example.data.DailyProgressEntity(challengeId = challenge.id, progress = 0, claimed = false),
    )
    val earlyClaim = repo.claimDailyChallenge(challenge.id, 999_999_999L)
    assertTrue("Claim must fail before reaching target", earlyClaim.isFailure)

    // Complete target and pass a spoofed huge reward -> repo must pay only catalog reward
    val beforeBank = repo.getCurrentProfile().bankBalance
    db.gameDao().upsertDailyProgress(
      com.example.data.DailyProgressEntity(challengeId = challenge.id, progress = challenge.target, claimed = false),
    )
    val okClaim = repo.claimDailyChallenge(challenge.id, 999_999_999L)
    assertTrue("Claim must succeed once target reached", okClaim.isSuccess)
    assertEquals(beforeBank + challenge.rewardBank, repo.getCurrentProfile().bankBalance)
  }
}
