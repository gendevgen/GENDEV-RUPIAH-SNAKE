package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.engine.GameEngine
import com.example.game.engine.HudSnapshot
import com.example.game.engine.MatchResult
import com.example.game.model.ControlScheme
import com.example.game.model.GameMode
import com.example.game.model.GraphicsQuality
import com.example.game.model.ItemId
import com.example.game.model.formatRupiah
import com.example.game.revenge.DoubleKoInfo
import com.example.game.revenge.DuelFighterSnapshot
import com.example.ui.components.ModernBoostButton
import com.example.ui.components.ModernItemSlotButton
import com.example.ui.components.ModernJoystick
import com.example.ui.components.RareSkillHudButton
import com.example.ui.render.ArenaCanvas
import com.example.ui.render.MinimapCanvas
import com.example.ui.theme.ArcadeNavyCard
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.atan2

@Composable
fun ArenaScreen(
  engine: GameEngine,
  hud: HudSnapshot?,
  frameTick: Long,
  isPaused: Boolean,
  matchResult: MatchResult?,
  lastDeposited: Long,
  pendingDuelOffer: DuelFighterSnapshot?,
  doubleKoOverlay: DoubleKoInfo?,
  quality: GraphicsQuality,
  controlScheme: ControlScheme,
  onFrame: (Float) -> Unit,
  onSteer: (Float?) -> Unit,
  onBoost: (Boolean) -> Unit,
  onUseItem: (ItemId) -> Unit,
  onUseRareSkill: () -> Unit = {},
  onAcceptDuel: () -> Unit,
  onSkipDuel: () -> Unit,
  onPauseToggle: () -> Unit,
  onRestart: () -> Unit,
  onBankAndExit: () -> Unit,
  onBackToMenu: () -> Unit,
) {
  BackHandler {
    when {
      pendingDuelOffer != null || doubleKoOverlay != null -> Unit
      matchResult != null -> onBackToMenu()
      else -> onPauseToggle()
    }
  }

  val focusRequester = remember { FocusRequester() }
  LaunchedEffect(Unit) {
    runCatching { focusRequester.requestFocus() }
  }

  // Release boost whenever game pauses or overlays appear so it never gets stuck
  LaunchedEffect(isPaused, matchResult, pendingDuelOffer, doubleKoOverlay) {
    if (isPaused || matchResult != null || pendingDuelOffer != null || doubleKoOverlay != null) {
      onBoost(false)
    }
  }

  // Fixed-timestep 60Hz game loop driven cleanly by Choreographer frame clock
  LaunchedEffect(engine, isPaused, matchResult, pendingDuelOffer, doubleKoOverlay) {
    if (isPaused || matchResult != null || pendingDuelOffer != null || doubleKoOverlay != null) return@LaunchedEffect
    var lastNs = 0L
    while (true) {
      withFrameNanos { nowNs ->
        if (lastNs != 0L) {
          val dt = (nowNs - lastNs) / 1_000_000_000f
          onFrame(dt)
        }
        lastNs = nowNs
      }
    }
  }

  var pressedKeys by remember { mutableStateOf(setOf<Key>()) }
  var keyBoostActive by remember { mutableStateOf(false) }
  val gameMovementKeys = remember {
    setOf(
      Key.DirectionLeft, Key.DirectionRight, Key.DirectionUp, Key.DirectionDown,
      Key.A, Key.W, Key.S, Key.D, Key.Spacebar, Key.ShiftLeft,
    )
  }
  LaunchedEffect(pressedKeys) {
    var dx = 0f
    var dy = 0f
    if (Key.DirectionLeft in pressedKeys || Key.A in pressedKeys) dx -= 1f
    if (Key.DirectionRight in pressedKeys || Key.D in pressedKeys) dx += 1f
    if (Key.DirectionUp in pressedKeys || Key.W in pressedKeys) dy -= 1f
    if (Key.DirectionDown in pressedKeys || Key.S in pressedKeys) dy += 1f
    if (dx != 0f || dy != 0f) onSteer(atan2(dy, dx))
    val wantKeyBoost = Key.Spacebar in pressedKeys || Key.ShiftLeft in pressedKeys
    if (wantKeyBoost != keyBoostActive) {
      keyBoostActive = wantKeyBoost
      onBoost(wantKeyBoost)
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .focusRequester(focusRequester)
      .focusable()
      .onPreviewKeyEvent { ev ->
        val isActionKey = ev.key in setOf(Key.One, Key.Two, Key.Three, Key.Four, Key.R, Key.Escape, Key.P)
        val isHandled = ev.key in gameMovementKeys || isActionKey
        if (!isHandled) return@onPreviewKeyEvent false
        when (ev.type) {
          KeyEventType.KeyDown -> {
            if (ev.key in gameMovementKeys) {
              pressedKeys = pressedKeys + ev.key
            }
            val inv = hud?.playerInventory.orEmpty()
            when (ev.key) {
              Key.One -> inv.getOrNull(0)?.let(onUseItem)
              Key.Two -> inv.getOrNull(1)?.let(onUseItem)
              Key.Three -> inv.getOrNull(2)?.let(onUseItem)
              Key.Four -> inv.getOrNull(3)?.let(onUseItem)
              Key.R -> onUseRareSkill()
              Key.Escape, Key.P -> if (pendingDuelOffer == null && doubleKoOverlay == null && matchResult == null) onPauseToggle()
            }
            true
          }
          KeyEventType.KeyUp -> {
            if (ev.key in gameMovementKeys) {
              pressedKeys = pressedKeys - ev.key
            }
            true
          }
          else -> false
        }
      },
  ) {
    // Live 2D Cartoon Canvas with Double KO slow-motion zoom!
    val slowMoZoom = if (engine.isDoubleKoSlowMo) 1.24f else 1.0f
    ArenaCanvas(
      engine = engine,
      frameTick = frameTick,
      quality = quality,
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer {
          scaleX = slowMoZoom
          scaleY = slowMoZoom
        }
        .then(
          if (controlScheme == ControlScheme.TOUCH_STEER) {
            Modifier.pointerInput(Unit) {
              detectDragGestures { change, _ ->
                val cx = size.width / 2f
                val cy = size.height / 2f
                onSteer(atan2(change.position.y - cy, change.position.x - cx))
              }
            }
          } else Modifier,
        ),
    )

    // Safe HUD overlay adapted for Portrait and Landscape
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(12.dp),
    ) {
      val isLandscape = maxWidth > maxHeight
      // Top Left: Wallet / Bank / Length / Rank
      if (hud != null) {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = Color(0xCC061B30),
          border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.55f)),
          modifier = Modifier.align(Alignment.TopStart),
        ) {
          Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
              "WALLET: ${formatRupiah(hud.wallet)}",
              style = MaterialTheme.typography.labelLarge,
              color = GoldBright,
              fontSize = 13.sp,
            )
            Text(
              "BANK: ${formatRupiah(hud.bank)}",
              style = MaterialTheme.typography.labelSmall,
              color = EmeraldBright,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              "PANJANG: ${hud.playerLength}  •  RANK: #${hud.rank}/${hud.totalSnakes}",
              style = MaterialTheme.typography.labelSmall,
              color = TextPrimary,
            )
            if (hud.playerReversed || hud.playerFrozen || hud.playerDancing) {
              Spacer(modifier = Modifier.height(2.dp))
              val statusTxt = when {
                hud.playerFrozen -> "BEKU! CUKUP!"
                hud.playerReversed -> "KONTROL TERBALIK!"
                else -> "ASIK JOGET!"
              }
              Text(statusTxt, style = MaterialTheme.typography.labelSmall, color = Color(0xFFFB7185))
            }
            if (hud.mode == GameMode.TEAM_BATTLE) {
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                "MERAH ${formatRupiah(hud.teamRedScore)} vs BIRU ${formatRupiah(hud.teamBlueScore)}",
                style = MaterialTheme.typography.labelSmall,
                color = CyanAccent,
              )
            }
            if (hud.bossHpPercent != null && hud.bossName != null) {
              Spacer(modifier = Modifier.height(4.dp))
              Text("BOSS: ${hud.bossName}", style = MaterialTheme.typography.labelSmall, color = GoldBright)
              LinearProgressIndicator(
                progress = { hud.bossHpPercent.coerceIn(0f, 1f) },
                modifier = Modifier
                  .width(150.dp)
                  .height(6.dp)
                  .clip(RoundedCornerShape(3.dp)),
                color = Color(0xFFF59E0B),
                trackColor = Color(0xFF334155),
              )
            }
          }
        }

        // Top Right: Pause + Minimap + Compact Leaderboard
        Column(
          modifier = Modifier.align(Alignment.TopEnd),
          horizontalAlignment = Alignment.End,
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MinimapCanvas(
              engine = engine,
              frameTick = frameTick,
              modifier = Modifier.size(66.dp),
            )
            Surface(
              shape = CircleShape,
              color = Color(0xCC061B30),
              border = androidx.compose.foundation.BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.7f)),
            ) {
              IconButton(
                onClick = onPauseToggle,
                modifier = Modifier.testTag("pause_button"),
              ) {
                Icon(Icons.Filled.Pause, contentDescription = "Pause", tint = TextPrimary)
              }
            }
          }

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xB8061B30),
          ) {
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
              hud.leaderboard.take(4).forEachIndexed { i, entry ->
                Text(
                  "#${i + 1} ${entry.name.take(9)} (${entry.length})",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (entry.isPlayer) EmeraldBright else TextSecondary,
                  fontSize = 10.sp,
                )
              }
            }
          }
        }

        // Top Center: Dynamic Event / Combo Notice Banner (placed safely away from corners on Portrait & Landscape)
        val bannerTopPad = when {
          isLandscape -> 6.dp
          hud.bossHpPercent != null || hud.mode == GameMode.TEAM_BATTLE -> 166.dp
          else -> 144.dp
        }
        AnimatedVisibility(
          visible = hud.bannerNotice != null || hud.activeComboText != null,
          modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = bannerTopPad),
        ) {
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xE6F59E0B),
            modifier = Modifier.widthIn(max = if (isLandscape) 280.dp else maxWidth - 24.dp),
          ) {
            Text(
              text = hud.activeComboText ?: hud.bannerNotice.orEmpty(),
              style = MaterialTheme.typography.labelLarge,
              color = TextDark,
              textAlign = TextAlign.Center,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )
          }
        }

        // Bottom Left: Sleek Tactical Dual-Ring Joystick
        if (controlScheme == ControlScheme.VIRTUAL_JOYSTICK) {
          ModernJoystick(
            onDirection = onSteer,
            diameter = if (isLandscape) 122.dp else 128.dp,
            modifier = Modifier
              .align(Alignment.BottomStart)
              .padding(start = 6.dp, bottom = 6.dp),
          )
        }

        // Bottom Right: Modern Reactor Boost + Glassmorphic Item Slots (2x2 on narrow Portrait so Joystick never overlaps!)
        val useCompactGrid = !isLandscape && maxWidth < 460.dp && hud.playerInventory.size > 2
        Column(
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 4.dp, bottom = 6.dp),
          horizontalAlignment = Alignment.End,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (useCompactGrid) {
            val rows = hud.playerInventory.chunked(2)
            Column(
              verticalArrangement = Arrangement.spacedBy(6.dp),
              horizontalAlignment = Alignment.End,
            ) {
              rows.forEach { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  rowItems.forEach { item ->
                    ModernItemSlotButton(
                      item = item,
                      cd = hud.playerCooldowns[item] ?: 0f,
                      active = (hud.playerActiveEffects[item] ?: 0f) > 0f,
                      slotSize = 50.dp,
                      onUseItem = onUseItem,
                    )
                  }
                }
              }
            }
          } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              hud.playerInventory.forEach { item ->
                ModernItemSlotButton(
                  item = item,
                  cd = hud.playerCooldowns[item] ?: 0f,
                  active = (hud.playerActiveEffects[item] ?: 0f) > 0f,
                  slotSize = 56.dp,
                  onUseItem = onUseItem,
                )
              }
            }
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            hud.equippedRareSkill?.let { rare ->
              RareSkillHudButton(
                item = rare,
                cooldownSec = hud.rareSkillCooldown,
                activeSec = hud.rareSkillActiveSec,
                reviveArmed = hud.reviveCardArmed,
                reviveUsed = hud.reviveCardUsed,
                buttonSize = if (isLandscape) 60.dp else 64.dp,
                onActivate = onUseRareSkill,
              )
            }
            ModernBoostButton(
              boostEnergy = hud.boostEnergy,
              onBoostChange = onBoost,
              buttonSize = if (isLandscape) 76.dp else 82.dp,
            )
          }
        }
      }
    }

    // Pause Dialog
    if (isPaused && matchResult == null) {
      AlertDialog(
        onDismissRequest = onPauseToggle,
        containerColor = ArcadeNavyCard,
        title = { Text("Permainan Dijeda", style = MaterialTheme.typography.headlineMedium, color = TextPrimary) },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Wallet saat ini: ${formatRupiah(hud?.wallet ?: 0L)}", color = GoldBright)
            Text("Kesulitan AI: ${hud?.difficultyLabel ?: "Seimbang"}", color = CyanAccent)
            Text("Distribusi AI: ${hud?.aiTierDistribution.orEmpty()}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
          }
        },
        confirmButton = {
          Button(
            onClick = onPauseToggle,
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = TextDark),
          ) { Text("LANJUT") }
        },
        dismissButton = {
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = onRestart) { Text("ULANG", color = CyanAccent, maxLines = 1) }
            TextButton(onClick = onBankAndExit) { Text("SIMPAN", color = GoldBright, maxLines = 1) }
          }
        },
      )
    }

    // Post-Death Revenge Duel Offer Dialog
    if (pendingDuelOffer != null && matchResult == null) {
      AlertDialog(
        onDismissRequest = {},
        containerColor = Color(0xFF1E1B4B),
        title = {
          Text(
            "KAMU DITABRAK ${pendingDuelOffer.name.uppercase()}!",
            style = MaterialTheme.typography.headlineMedium,
            color = GoldBright,
          )
        },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              "Arwah ularmu siap naik ke ring tinju komedi! Mau balas dendam di GENDEV REVENGE ARENA?",
              style = MaterialTheme.typography.bodyLarge,
              color = TextPrimary,
            )
            Text(
              "Duel tidak menghidupkan kembali ular dan tidak mengurangi saldo Bank.",
              style = MaterialTheme.typography.labelSmall,
              color = CyanAccent,
            )
          }
        },
        confirmButton = {
          Button(
            onClick = onAcceptDuel,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444), contentColor = Color.White),
            modifier = Modifier.testTag("accept_duel_button"),
          ) {
            Text("DUEL! 🥊", style = MaterialTheme.typography.titleMedium)
          }
        },
        dismissButton = {
          Button(
            onClick = onSkipDuel,
            colors = ButtonDefaults.buttonColors(containerColor = ArcadeNavyCard, contentColor = TextPrimary),
            modifier = Modifier.testTag("skip_duel_button"),
          ) {
            Text("BIARKAN 👋", style = MaterialTheme.typography.labelLarge)
          }
        },
      )
    }

    // Double KO Cinematic Overlay ("DUA-DUANYA TIDAK SELAMAT!")
    if (doubleKoOverlay != null) {
      AlertDialog(
        onDismissRequest = {},
        containerColor = Color(0xFF311042),
        title = {
          Text(
            "DOUBLE KO!!!",
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 30.sp),
            color = GoldBright,
          )
        },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              doubleKoOverlay.message,
              style = MaterialTheme.typography.titleLarge,
              color = Color(0xFFFB7185),
            )
            Text(
              "${doubleKoOverlay.playerName} vs ${doubleKoOverlay.opponentName}",
              style = MaterialTheme.typography.bodyLarge,
              color = TextPrimary,
            )
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = GoldSecondary.copy(alpha = 0.22f),
            ) {
              Text(
                "Pencapaian Terbuka: ${doubleKoOverlay.achievementTitle}",
                style = MaterialTheme.typography.labelLarge,
                color = GoldBright,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              )
            }
          }
        },
        confirmButton = {
          Button(
            onClick = onRestart,
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = TextDark),
            modifier = Modifier.testTag("double_ko_restart_button"),
          ) { Text("MAIN BARU") }
        },
        dismissButton = {
          TextButton(onClick = onBackToMenu) {
            Text("MENU", color = GoldBright)
          }
        },
      )
    }

    // Match Results Dialog
    if (matchResult != null && doubleKoOverlay == null && pendingDuelOffer == null) {
      AlertDialog(
        onDismissRequest = {},
        containerColor = ArcadeNavyCard,
        title = {
          Text(
            if (matchResult.bossDefeated) "VICTORY! BOSS KALAH!" else "Pertandingan Selesai",
            style = MaterialTheme.typography.headlineMedium,
            color = GoldBright,
          )
        },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Peringkat Akhir: #${matchResult.finalRank} / ${matchResult.totalParticipants}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text("Wallet Didapat: ${formatRupiah(matchResult.walletEarned)}", color = GoldBright)
            Text("Bonus Mode & Pet: +${formatRupiah(matchResult.bankBonusAmount)}", color = CyanAccent)
            Text(
              "Masuk Bank Aman: +${formatRupiah(lastDeposited.takeIf { it > 0L } ?: (matchResult.walletEarned + matchResult.bankBonusAmount))}",
              style = MaterialTheme.typography.titleMedium,
              color = EmeraldBright,
            )
            Text(
              "Panjang Maks ${matchResult.maxLength} • KO ${matchResult.kills} • ${matchResult.billsEaten} Lembar • Kombo ${matchResult.combosTriggered}",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
          }
        },
        confirmButton = {
          Button(
            onClick = onRestart,
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = TextDark),
            modifier = Modifier.testTag("play_again_button"),
          ) { Text("MAIN LAGI") }
        },
        dismissButton = {
          TextButton(onClick = onBackToMenu, modifier = Modifier.testTag("back_menu_button")) {
            Text("MENU", color = GoldBright)
          }
        },
      )
    }
  }
}
