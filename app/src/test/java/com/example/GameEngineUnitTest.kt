package com.example

import com.example.game.ai.DifficultyDirector
import com.example.game.engine.GameEngine
import com.example.game.engine.HazardType
import com.example.game.model.AiSkillTier
import com.example.game.model.ArenaEventType
import com.example.game.model.GameCatalog
import com.example.game.model.GameMode
import com.example.game.model.ItemCombo
import com.example.game.model.ItemId
import com.example.game.model.RupiahDenomination
import com.example.game.model.formatRupiah
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot
import kotlin.random.Random

class GameEngineUnitTest {

  private fun newEngine(
    mode: GameMode = GameMode.CLASSIC,
    loadout: List<ItemId> = listOf(ItemId.BOXING_GLOVE, ItemId.SHOCK_SPRING, ItemId.RUPIAH_MAGNET),
    seed: Int = 42,
  ): GameEngine = GameEngine(
    mode = mode,
    playerName = "Tester",
    playerSkin = GameCatalog.skins.first(),
    playerPet = GameCatalog.pets.first(),
    startingLoadout = loadout,
    bankBalance = 300_000L,
    rng = Random(seed),
  )

  @Test
  fun `rupiah formatting uses Indonesian dot separators`() {
    assertEquals("Rp0", formatRupiah(0L))
    assertEquals("Rp5.000", formatRupiah(5_000L))
    assertEquals("Rp2.750.000", formatRupiah(2_750_000L))
    assertEquals("Rp18.450.000", formatRupiah(18_450_000L))
  }

  @Test
  fun `rupiah denomination distribution keeps 100k rarest`() {
    val counts = mutableMapOf<RupiahDenomination, Int>()
    val rng = Random(123)
    repeat(2000) {
      val d = RupiahDenomination.pickWeighted(rng.nextInt(RupiahDenomination.totalWeight))
      counts[d] = (counts[d] ?: 0) + 1
    }
    val c5k = counts[RupiahDenomination.RP_5K] ?: 0
    val c100k = counts[RupiahDenomination.RP_100K] ?: 0
    assertTrue("Expected Rp5.000 ($c5k) far more common than Rp100.000 ($c100k)", c5k > c100k * 4)
  }

  @Test
  fun `player moves forward smoothly and consumes boost energy`() {
    val engine = newEngine()
    val startX = engine.player.headX
    val startY = engine.player.headY
    engine.playerInputAngle = 0f
    engine.playerWantsBoost = true

    repeat(30) { engine.step(GameEngine.FIXED_DT) }

    val moved = hypot(engine.player.headX - startX, engine.player.headY - startY)
    assertTrue("Player should move forward noticeably, moved=$moved", moved > 80f)
    assertTrue("Boosting should drain boost energy", engine.player.boostEnergy < 95f)
  }

  @Test
  fun `eating rupiah increases wallet, billsEaten, and growth`() {
    val engine = newEngine()
    val initialLen = engine.player.length
    val bill = engine.foods.first()
    bill.x = engine.player.headX + 4f
    bill.y = engine.player.headY
    bill.denomination = RupiahDenomination.RP_100K

    repeat(10) { engine.step(GameEngine.FIXED_DT) }

    assertTrue("Wallet should increase by at least 100k", engine.player.wallet >= 100_000L)
    assertTrue("Bills eaten should increment", engine.player.billsEaten >= 1)
    assertTrue("Snake should grow after eating Rp100k", engine.player.length > initialLen)
  }

  @Test
  fun `item cooldown prevents immediate reuse`() {
    val engine = newEngine(loadout = listOf(ItemId.BOXING_GLOVE))
    assertTrue(engine.activateItem(engine.player, ItemId.BOXING_GLOVE))
    assertFalse("Cooldown should block instant second use", engine.activateItem(engine.player, ItemId.BOXING_GLOVE))
    assertTrue((engine.player.cooldowns[ItemId.BOXING_GLOVE] ?: 0f) > 0f)
  }

  @Test
  fun `all four secret item combinations trigger properly`() {
    // SUPER_DASH
    assertEquals(
      ItemCombo.SUPER_DASH,
      ItemCombo.detect(ItemId.RAINBOW_LIGHTNING, setOf(ItemId.BUTT_ROCKET), goldenTreasureActive = false),
    )
    // MONEY_VACUUM
    assertEquals(
      ItemCombo.MONEY_VACUUM,
      ItemCombo.detect(ItemId.RUPIAH_MAGNET, emptySet(), goldenTreasureActive = true),
    )
    // GHOST_CHAOS
    assertEquals(
      ItemCombo.GHOST_CHAOS,
      ItemCombo.detect(ItemId.GHOST_MODE, setOf(ItemId.FART_BOMB), goldenTreasureActive = false),
    )
    // SUPER_PUNCH
    assertEquals(
      ItemCombo.SUPER_PUNCH,
      ItemCombo.detect(ItemId.BOXING_GLOVE, setOf(ItemId.SHOCK_SPRING), goldenTreasureActive = false),
    )
    // Negative case
    assertNull(ItemCombo.detect(ItemId.RUPIAH_MAGNET, emptySet(), goldenTreasureActive = false))
  }

  @Test
  fun `arena events spawn corresponding hazards`() {
    val engine = newEngine()
    engine.triggerArenaEvent(ArenaEventType.GOLDEN_TREASURE, 100f, 100f)
    assertEquals(ArenaEventType.GOLDEN_TREASURE, engine.activeEvent?.type)
    assertTrue(engine.hazards.any { it.type == HazardType.GOLDEN_CHEST })

    engine.triggerArenaEvent(ArenaEventType.LUCKY_METEOR, -120f, 80f)
    assertTrue(engine.hazards.any { it.type == HazardType.METEOR_MARKER })
  }

  @Test
  fun `difficulty director produces balanced tier distribution`() {
    val director = DifficultyDirector()
    val rng = Random(77)
    val counts = mutableMapOf<AiSkillTier, Int>()
    repeat(1000) {
      val t = director.pickSkillTier(rng)
      counts[t] = (counts[t] ?: 0) + 1
    }
    assertTrue("Pemula should be plentiful", (counts[AiSkillTier.PEMULA] ?: 0) > 150)
    assertTrue("Menengah should be largest or strong tier", (counts[AiSkillTier.MENENGAH] ?: 0) > 250)
    assertTrue("Master should remain rare", (counts[AiSkillTier.MASTER] ?: 0) < 100)
  }

  @Test
  fun `boss battle and team battle initialize correctly`() {
    val bossEngine = newEngine(mode = GameMode.BOSS_BATTLE)
    assertTrue("Boss battle must contain a Boss snake", bossEngine.snakes.any { it.isBoss })

    val teamEngine = newEngine(mode = GameMode.TEAM_BATTLE)
    assertTrue("Team battle must have Red team snakes", teamEngine.snakes.any { it.teamId == 1 })
    assertTrue("Team battle must have Blue team snakes", teamEngine.snakes.any { it.teamId == 2 })
  }

  @Test
  fun `multi-bot AI simulation runs cleanly with no NaN coordinates`() {
    val engine = newEngine(mode = GameMode.CHAOS, seed = 999)
    engine.playerInputAngle = 0.5f
    repeat(420) { // 7 seconds at 60Hz
      engine.step(GameEngine.FIXED_DT)
    }
    for (s in engine.snakes) {
      assertFalse("Snake ${s.name} X must not be NaN", s.headX.isNaN())
      assertFalse("Snake ${s.name} Y must not be NaN", s.headY.isNaN())
    }
    val hud = engine.buildHudSnapshot()
    assertTrue(hud.totalSnakes >= GameMode.CHAOS.botCount)
    assertNotNull(hud.leaderboard)
  }

  @Test
  fun `match result computes bank bonus accurately`() {
    val engine = newEngine(mode = GameMode.BOSS_BATTLE)
    engine.player.wallet = 200_000L
    val result = engine.finishMatch()
    assertEquals(200_000L, result.walletEarned)
    assertTrue("Boss mode should award positive bank bonus", result.bankBonusAmount > 0L)
  }

  @Test
  fun `fairness keeps bot speeds close to player and initial spawns safe`() {
    val engine = newEngine(mode = GameMode.CLASSIC, seed = 2026)
    val pSpeed = engine.player.baseSpeed
    for (bot in engine.snakes.filter { !it.isPlayer }) {
      val diff = kotlin.math.abs(bot.baseSpeed - pSpeed)
      assertTrue("Bot ${bot.name} speed (${bot.baseSpeed}) must stay fair near player ($pSpeed)", diff <= 12f)
      val spawnDist = hypot(bot.headX - engine.player.headX, bot.headY - engine.player.headY)
      assertTrue("Bot ${bot.name} must spawn safely away from player ($spawnDist)", spawnDist >= 320f)
    }
  }

  @Test
  fun `head-on collision respects rival invulnerability and bubble shield`() {
    // Invulnerable rival must never trigger Double KO
    val e1 = newEngine(mode = GameMode.CLASSIC, seed = 101)
    val r1 = e1.snakes[1]
    e1.player.invulnerableTimer = 0f
    r1.invulnerableTimer = 2.0f
    e1.player.segments[0].x = r1.headX
    e1.player.segments[0].y = r1.headY
    e1.step(GameEngine.FIXED_DT)
    assertTrue("Player must survive colliding with invulnerable rival", e1.player.alive)
    assertTrue("Invulnerable rival must survive", r1.alive)
    assertNull("Double KO must not trigger on invulnerable rival", e1.doubleKoInfo)

    // Shielded rival must pop shield instead of triggering Double KO
    val e2 = newEngine(mode = GameMode.CLASSIC, seed = 102)
    val r2 = e2.snakes[1]
    e2.player.invulnerableTimer = 0f
    r2.invulnerableTimer = 0f
    r2.shieldCharges = 1
    r2.activeEffects[ItemId.BUBBLE_SHIELD] = 4f
    e2.player.segments[0].x = r2.headX
    e2.player.segments[0].y = r2.headY
    e2.step(GameEngine.FIXED_DT)
    assertTrue("Player must survive hitting shielded rival head-on", e2.player.alive)
    assertTrue("Rival must survive when shield pops", r2.alive)
    assertEquals("Rival shield charge should be consumed", 0, r2.shieldCharges)
    assertNull("Double KO must not trigger on shielded rival", e2.doubleKoInfo)
  }

  @Test
  fun `rank calculation matches between HUD snapshot and match result even when dead`() {
    val engine = newEngine(mode = GameMode.CLASSIC, seed = 303)
    engine.player.alive = false
    val hudRank = engine.buildHudSnapshot().rank
    val engineRank = engine.currentRankOf(engine.player)
    assertEquals("HUD rank and engine rank must agree when player is dead", hudRank, engineRank)
  }

  @Test
  fun `money rain food spawning stays bounded under cap`() {
    val engine = newEngine(mode = GameMode.CHAOS, seed = 404)
    engine.triggerArenaEvent(ArenaEventType.MONEY_RAIN, 0f, 0f)
    repeat(900) { engine.step(GameEngine.FIXED_DT) }
    val cap = engine.mode.foodTarget + 85
    assertTrue("Foods (${engine.foods.size}) must stay within reasonable cap ($cap + bursts)", engine.foods.size <= cap + 45)
  }
}
