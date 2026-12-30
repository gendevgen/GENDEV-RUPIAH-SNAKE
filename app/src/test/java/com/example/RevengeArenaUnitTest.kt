package com.example

import com.example.game.engine.GameEngine
import com.example.game.model.AiPersonality
import com.example.game.model.AiSkillTier
import com.example.game.model.GameCatalog
import com.example.game.model.GameMode
import com.example.game.revenge.DuelFighterAiArchetype
import com.example.game.revenge.DuelFighterSnapshot
import com.example.game.revenge.DuelOutcome
import com.example.game.revenge.RevengeCatalog
import com.example.game.revenge.RevengeDuelEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RevengeArenaUnitTest {

  private fun playerSnap() = DuelFighterSnapshot(
    snakeId = 1,
    name = "Pemain",
    personality = AiPersonality.PROFESIONAL,
    skillTier = AiSkillTier.PROFESIONAL,
    headHex = 0xFF10B981,
    bodyHex = 0xFF34D399,
    stripeHex = 0xFF059669,
    hasCrown = false,
    isBoss = false,
  )

  private fun oppSnap(
    name: String = "Bang Jago",
    personality: AiPersonality = AiPersonality.AGRESIF,
    tier: AiSkillTier = AiSkillTier.PINTAR,
  ) = DuelFighterSnapshot(
    snakeId = 2,
    name = name,
    personality = personality,
    skillTier = tier,
    headHex = 0xFFEF4444,
    bodyHex = 0xFFFB7185,
    stripeHex = 0xFF991B1B,
    hasCrown = false,
    isBoss = false,
  )

  @Test
  fun `jab left and hook right consume stamina and reduce opponent HP`() {
    val duel = RevengeDuelEngine(
      playerSnapshot = playerSnap(),
      opponentSnapshot = oppSnap(),
      rng = Random(11),
      forcedArchetype = DuelFighterAiArchetype.ROOKIE,
    )
    // Bring fighters into punch range and pause AI reaction long enough to verify clean hit
    duel.player.x = -60f
    duel.opponent.x = 60f
    duel.opponent.aiThinkTimer = 5f

    assertTrue(duel.playerJabLeft())
    assertTrue("Jab should consume stamina", duel.player.stamina < 90f)
    repeat(20) { duel.step(RevengeDuelEngine.FIXED_DT) }

    assertTrue("Opponent HP should drop after landing jab", duel.opponent.hp < 100f)
  }

  @Test
  fun `dodge evades incoming attack and rewards stamina`() {
    val duel = RevengeDuelEngine(
      playerSnapshot = playerSnap(),
      opponentSnapshot = oppSnap(),
      rng = Random(21),
      forcedArchetype = DuelFighterAiArchetype.AGGRESSIVE,
    )
    duel.player.x = -55f
    duel.opponent.x = 55f
    duel.opponent.aiThinkTimer = 5f
    assertTrue(duel.triggerAttack(duel.opponent, com.example.game.revenge.DuelAction.HOOK_RIGHT))
    assertTrue(duel.playerDodge())
    repeat(18) { duel.step(RevengeDuelEngine.FIXED_DT) }

    assertEquals("Dodging should avoid HP damage", 100f, duel.player.hp, 0.01f)
  }

  @Test
  fun `guard greatly reduces incoming damage`() {
    val duel = RevengeDuelEngine(
      playerSnapshot = playerSnap(),
      opponentSnapshot = oppSnap(),
      rng = Random(31),
      forcedArchetype = DuelFighterAiArchetype.AGGRESSIVE,
    )
    duel.player.x = -55f
    duel.opponent.x = 55f
    duel.opponent.aiThinkTimer = 5f
    duel.setPlayerGuard(true)
    duel.triggerAttack(duel.opponent, com.example.game.revenge.DuelAction.HOOK_RIGHT)
    repeat(24) { duel.step(RevengeDuelEngine.FIXED_DT) }

    assertTrue("Guarding should take less than 8 dmg from a 17 dmg hook", duel.player.hp > 92f)
  }

  @Test
  fun `coward AI flees when HP drops and grants OPPONENT_FLED`() {
    val duel = RevengeDuelEngine(
      playerSnapshot = playerSnap(),
      opponentSnapshot = oppSnap(name = "Budi Santai", personality = AiPersonality.PENJELAJAH, tier = AiSkillTier.PEMULA),
      rng = Random(5),
      forcedArchetype = DuelFighterAiArchetype.COWARD,
    )
    duel.opponent.hp = 40f
    duel.opponent.aiThinkTimer = 0f
    repeat(180) {
      if (!duel.isFinished) duel.step(RevengeDuelEngine.FIXED_DT)
    }
    assertTrue("Coward AI should finish duel by fleeing", duel.isFinished)
    assertEquals(DuelOutcome.OPPONENT_FLED, duel.result?.outcome)
  }

  @Test
  fun `timeout resolves winner based on remaining HP`() {
    val duel = RevengeDuelEngine(
      playerSnapshot = playerSnap(),
      opponentSnapshot = oppSnap(),
      rng = Random(9),
      forcedArchetype = DuelFighterAiArchetype.DEFENSIVE,
    )
    duel.player.hp = 78f
    duel.opponent.hp = 44f
    duel.timeRemainingSec = 0.01f
    duel.step(RevengeDuelEngine.FIXED_DT)

    assertTrue(duel.isFinished)
    assertEquals(DuelOutcome.WIN, duel.result?.outcome)
  }

  @Test
  fun `anti-farming daily bonus cap limits repeated duel rewards`() {
    val fullCap = RevengeCatalog.computeBalancedBonus(
      outcome = DuelOutcome.WIN,
      alreadyEarnedToday = RevengeCatalog.DAILY_DUEL_BONUS_CAP,
      matchDurationSec = 40f,
    )
    assertEquals(0L, fullCap)

    val shortMatch = RevengeCatalog.computeBalancedBonus(
      outcome = DuelOutcome.WIN,
      alreadyEarnedToday = 0L,
      matchDurationSec = 5f,
    )
    val normalMatch = RevengeCatalog.computeBalancedBonus(
      outcome = DuelOutcome.WIN,
      alreadyEarnedToday = 0L,
      matchDurationSec = 40f,
    )
    assertTrue("Very short matches should pay less bonus to stop farming", shortMatch < normalMatch)
  }

  @Test
  fun `main game collision triggers duel choice without reviving player`() {
    val engine = GameEngine(
      mode = GameMode.CLASSIC,
      playerName = "Tester",
      playerSkin = GameCatalog.skins.first(),
      playerPet = GameCatalog.pets.first(),
      startingLoadout = emptyList(),
      bankBalance = 100_000L,
      rng = Random(123),
    )
    val rival = engine.snakes[1]
    engine.player.invulnerableTimer = 0f
    rival.invulnerableTimer = 0f
    // Place player head directly onto rival body segment #4
    val bodySeg = rival.segments[4]
    engine.player.segments[0].x = bodySeg.x
    engine.player.segments[0].y = bodySeg.y

    repeat(45) { engine.step(GameEngine.FIXED_DT) }

    assertFalse("Player must stay dead in main match", engine.player.alive)
    assertTrue("Duel offer should trigger after collision death", engine.awaitingDuelChoice)
    assertNotNull("Killer snapshot must be captured", engine.killerFighterSnapshot())
  }

  @Test
  fun `simultaneous punches damage both fighters fairly`() {
    val duel = RevengeDuelEngine(
      playerSnapshot = playerSnap(),
      opponentSnapshot = oppSnap(),
      rng = Random(42),
      forcedArchetype = DuelFighterAiArchetype.PRO,
    )
    duel.player.x = -55f
    duel.opponent.x = 55f
    duel.opponent.aiThinkTimer = 5f
    assertTrue(duel.playerJabLeft())
    assertTrue(duel.triggerAttack(duel.opponent, com.example.game.revenge.DuelAction.JAB_LEFT))
    repeat(18) { duel.step(RevengeDuelEngine.FIXED_DT) }

    assertTrue("Player should take damage from simultaneous punch", duel.player.hp < 100f)
    assertTrue("Opponent should take damage from simultaneous punch", duel.opponent.hp < 100f)
  }
}
