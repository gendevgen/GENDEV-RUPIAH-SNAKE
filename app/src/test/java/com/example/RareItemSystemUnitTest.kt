package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.GameDatabase
import com.example.data.GameRepository
import com.example.game.engine.GameEngine
import com.example.game.engine.Vec2
import com.example.game.model.GameCatalog
import com.example.game.model.GameMode
import com.example.game.model.ItemRarity
import com.example.game.rare.MysteryChestEngine
import com.example.game.rare.RareHazardKind
import com.example.game.rare.RareItemId
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.hypot
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RareItemSystemUnitTest {
  private lateinit var db: GameDatabase
  private lateinit var repo: GameRepository

  @Before
  fun setUp() {
    val ctx = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(ctx, GameDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    repo = GameRepository(db.gameDao())
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `all 7 rarities exist and chest odds sum to 100 percent without coin exploit`() {
    assertEquals(7, ItemRarity.entries.size)
    val totalTenths = ItemRarity.entries.sumOf { it.chestWeightTenths }
    assertEquals(1000, totalTenths)
    assertEquals(ItemRarity.FORBIDDEN, ItemRarity.entries.minBy { it.chestWeightTenths })
    for (rarity in ItemRarity.entries) {
      assertTrue(
        "Duplicate rebate for $rarity must be strictly below CHEST_PRICE",
        MysteryChestEngine.duplicateRebateFor(rarity) < MysteryChestEngine.CHEST_PRICE,
      )
    }
  }

  @Test
  fun `buyRareItem, equipRareItem, secret item protection, and chest open persist safely`() = runTest {
    repo.ensureSeeded()
    // Cannot buy hidden secret item directly
    val secretBuy = repo.buyRareItem(RareItemId.SENDAL_SULTAN_ABADI)
    assertTrue(secretBuy.isFailure)

    // Buy Golden Toilet King (50k)
    val buyOk = repo.buyRareItem(RareItemId.GOLDEN_TOILET_KING)
    assertTrue(buyOk.isSuccess)
    assertEquals(200_000L, repo.getCurrentProfile().bankBalance)
    assertEquals(RareItemId.GOLDEN_TOILET_KING, repo.getActiveRareSkill())

    // Duplicate purchase rejected
    assertTrue(repo.buyRareItem(RareItemId.GOLDEN_TOILET_KING).isFailure)

    // Open Mystery Chest deducts cost and logs pull
    val chestRes = repo.openMysteryChest(Random(42))
    assertTrue(chestRes.isSuccess)
    assertEquals(1, repo.getCurrentProfile().totalChestsOpened)
  }

  @Test
  fun `secret item unlocks when combo rare items and combat feat are met`() = runTest {
    repo.ensureSeeded()
    val profile = repo.getCurrentProfile().copy(bankBalance = 1_000_000L, totalKills = 12)
    db.gameDao().upsertProfile(profile)

    assertTrue(repo.buyRareItem(RareItemId.SENDAL_EMAK).isSuccess)
    assertTrue(repo.buyRareItem(RareItemId.KARPET_SULTAN).isSuccess)
    val unlocked = db.gameDao().getOwnedRareItem(RareItemId.SENDAL_SULTAN_ABADI.name)
    assertNotNull(unlocked)
    assertTrue(unlocked!!.unlocked)
  }

  @Test
  fun `jam mundur rewinds alive player and refuses to revive dead player`() {
    val engine = GameEngine(
      mode = GameMode.CLASSIC,
      playerName = "Tester",
      playerSkin = GameCatalog.skins.first(),
      playerPet = GameCatalog.pets.first(),
      startingLoadout = emptyList(),
      bankBalance = 500_000L,
      rng = Random(7),
      playerRareSkill = RareItemId.JAM_MUNDUR,
    )
    engine.player.positionHistory.addLast(Vec2(-120f, -80f))
    engine.player.segments[0].x = 200f
    engine.player.segments[0].y = 140f

    assertTrue(engine.activateRareSkill(engine.player))
    val distToPast = hypot(engine.player.headX - (-120f), engine.player.headY - (-80f))
    assertTrue("Rewind should snap back near past position", distToPast < 10f)
    assertTrue("Cooldown must start immediately", engine.player.rareCooldown > 0f)
    assertFalse("Second immediate activation must fail", engine.activateRareSkill(engine.player))

    // Reset cooldown, kill player, verify JAM_MUNDUR CANNOT revive
    engine.player.rareCooldown = 0f
    engine.player.alive = false
    assertFalse(engine.activateRareSkill(engine.player))
    assertFalse(engine.player.alive)
  }

  @Test
  fun `kartu bebas mati saves player once per match then stays consumed`() {
    val engine = GameEngine(
      mode = GameMode.CLASSIC,
      playerName = "Tester",
      playerSkin = GameCatalog.skins.first(),
      playerPet = GameCatalog.pets.first(),
      startingLoadout = emptyList(),
      bankBalance = 500_000L,
      rng = Random(9),
      playerRareSkill = RareItemId.KARTU_BEBAS_MATI,
    )
    assertTrue(engine.player.reviveCardArmed)
    assertFalse(engine.player.reviveCardUsed)

    // Move beyond wall to trigger fatal boundary collision
    engine.player.invulnerableTimer = 0f
    engine.player.segments[0].x = engine.arenaRadius + 40f
    engine.player.segments[0].y = 0f
    engine.step()

    assertTrue("First fatal collision must be saved by Kartu Bebas Mati", engine.player.alive)
    assertFalse(engine.player.reviveCardArmed)
    assertTrue(engine.player.reviveCardUsed)

    // Second fatal collision after invuln expires must kill player normally
    engine.player.invulnerableTimer = 0f
    engine.player.segments[0].x = engine.arenaRadius + 40f
    engine.player.segments[0].y = 0f
    engine.step()
    assertFalse("Kartu Bebas Mati must only work once per match", engine.player.alive)
  }

  @Test
  fun `rare skills spawn expected objects and enforce cooldowns`() {
    val engine = GameEngine(
      mode = GameMode.CLASSIC,
      playerName = "Tester",
      playerSkin = GameCatalog.skins.first(),
      playerPet = GameCatalog.pets.first(),
      startingLoadout = emptyList(),
      bankBalance = 500_000L,
      rng = Random(11),
      playerRareSkill = RareItemId.SENDAL_EMAK,
    )
    // Place rival nearby so Sendal Emak homes in
    val rival = engine.snakes[1]
    rival.invulnerableTimer = 0f
    rival.segments[0].x = engine.player.headX + 120f
    rival.segments[0].y = engine.player.headY

    assertTrue(engine.activateRareSkill(engine.player))
    assertTrue(engine.rareObjects.any { it.kind == RareHazardKind.SANDAL_HOMING })
    assertTrue(engine.player.rareCooldown > 0f)
    assertFalse(engine.activateRareSkill(engine.player))

    // Test Remote Emak freeze + text trigger
    engine.player.rareSkillId = RareItemId.REMOTE_EMAK
    engine.player.rareCooldown = 0f
    assertTrue(engine.activateRareSkill(engine.player))
    assertTrue("Remote Emak must freeze nearby enemy", rival.freezeTimer > 0f)

    // Test Mic Dangdut dance trigger
    engine.player.rareSkillId = RareItemId.MIC_DANGDUT
    engine.player.rareCooldown = 0f
    assertTrue(engine.activateRareSkill(engine.player))
    assertTrue("Mic Dangdut must make nearby enemy dance", rival.danceTimer > 0f)
  }
}
