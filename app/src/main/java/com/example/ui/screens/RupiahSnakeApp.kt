package com.example.ui.screens
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.model.ControlScheme
import com.example.game.model.GraphicsQuality
import com.example.ui.theme.RupiahSnakeTheme
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.GameViewModel

@Composable
fun RupiahSnakeApp(vm: GameViewModel = viewModel()) {
  val currentScreen by vm.currentScreen.collectAsStateWithLifecycle()
  val profile by vm.profile.collectAsStateWithLifecycle()
  val ownedItems by vm.ownedItems.collectAsStateWithLifecycle()
  val unlockedKeys by vm.unlockedKeys.collectAsStateWithLifecycle()
  val rivals by vm.rivals.collectAsStateWithLifecycle()
  val history by vm.history.collectAsStateWithLifecycle()
  val dailyProgress by vm.dailyProgress.collectAsStateWithLifecycle()
  val selectedMode by vm.selectedMode.collectAsStateWithLifecycle()
  val selectedTeam by vm.selectedTeam.collectAsStateWithLifecycle()
  val selectedBoss by vm.selectedBoss.collectAsStateWithLifecycle()
  val engine by vm.engine.collectAsStateWithLifecycle()
  val hud by vm.hudSnapshot.collectAsStateWithLifecycle()
  val frameTick by vm.frameTick.collectAsStateWithLifecycle()
  val isPaused by vm.isPaused.collectAsStateWithLifecycle()
  val matchResult by vm.matchResult.collectAsStateWithLifecycle()
  val lastDeposited by vm.lastDeposited.collectAsStateWithLifecycle()
  val pendingDuelOffer by vm.pendingDuelOffer.collectAsStateWithLifecycle()
  val doubleKoOverlay by vm.doubleKoOverlay.collectAsStateWithLifecycle()
  val duelEngine by vm.duelEngine.collectAsStateWithLifecycle()
  val duelFrameTick by vm.duelFrameTick.collectAsStateWithLifecycle()
  val duelResult by vm.duelResult.collectAsStateWithLifecycle()
  val duelBonusCredited by vm.duelBonusCredited.collectAsStateWithLifecycle()
  val ownedRareItems by vm.ownedRareItems.collectAsStateWithLifecycle()
  val chestLogs by vm.chestLogs.collectAsStateWithLifecycle()
  val lastChestOutcome by vm.lastChestOutcome.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(Unit) {
    vm.toastMessage.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  val quality = runCatching { GraphicsQuality.valueOf(profile.graphicsQuality) }.getOrDefault(GraphicsQuality.MEDIUM)
  val controlScheme = runCatching { ControlScheme.valueOf(profile.controlScheme) }.getOrDefault(ControlScheme.VIRTUAL_JOYSTICK)

  Scaffold(
    snackbarHost = { SnackbarHost(snackbarHostState) },
    modifier = Modifier.fillMaxSize(),
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(
          if (currentScreen == AppScreen.ARENA || currentScreen == AppScreen.REVENGE_ARENA) {
            androidx.compose.foundation.layout.PaddingValues()
          } else innerPadding,
        ),
    ) {
      when (currentScreen) {
        AppScreen.MENU -> MainMenuScreen(
          profile = profile,
          selectedMode = selectedMode,
          onPlay = { vm.startMatch(selectedMode) },
          onOpenModeSelect = { vm.navigateTo(AppScreen.MODE_SELECT) },
          onNavigate = { vm.navigateTo(it) },
        )
        AppScreen.MODE_SELECT -> ModeSelectScreen(
          selectedMode = selectedMode,
          selectedTeam = selectedTeam,
          selectedBoss = selectedBoss,
          onSelectMode = vm::selectMode,
          onSelectTeam = vm::selectTeam,
          onSelectBoss = vm::selectBoss,
          onStartMode = vm::startMatch,
          onBack = { vm.navigateTo(AppScreen.MENU) },
        )
        AppScreen.ARENA -> {
          val activeEngine = engine
          if (activeEngine != null) {
            ArenaScreen(
              engine = activeEngine,
              hud = hud,
              frameTick = frameTick,
              isPaused = isPaused,
              matchResult = matchResult,
              lastDeposited = lastDeposited,
              pendingDuelOffer = pendingDuelOffer,
              doubleKoOverlay = doubleKoOverlay,
              quality = quality,
              controlScheme = controlScheme,
              onFrame = vm::onFrame,
              onSteer = vm::setSteering,
              onBoost = vm::setBoost,
              onUseItem = vm::useItemSlot,
              onUseRareSkill = vm::useRareSkill,
              onAcceptDuel = vm::acceptRevengeDuel,
              onSkipDuel = vm::skipRevengeDuel,
              onPauseToggle = vm::togglePause,
              onRestart = { vm.startMatch(activeEngine.mode) },
              onBankAndExit = vm::bankAndExitMatch,
              onBackToMenu = vm::navigateBackToMenu,
            )
          }
        }
        AppScreen.REVENGE_ARENA -> {
          val activeDuel = duelEngine
          if (activeDuel != null) {
            RevengeArenaScreen(
              engine = activeDuel,
              frameTick = duelFrameTick,
              duelResult = duelResult,
              bonusCredited = duelBonusCredited,
              victoryPoseId = profile.activeVictoryPoseId,
              onFrame = vm::onDuelFrame,
              onJabLeft = vm::duelJabLeft,
              onHookRight = vm::duelHookRight,
              onDodge = vm::duelDodge,
              onGuardChange = vm::duelGuard,
              onContinueToResults = vm::closeRevengeArenaToResults,
            )
          }
        }
        AppScreen.SHOP -> RareShopScreen(
          profile = profile,
          ownedArenaItems = ownedItems,
          ownedRareItems = ownedRareItems,
          chestLogs = chestLogs,
          lastChestOutcome = lastChestOutcome,
          onBuyArenaItem = vm::buyItem,
          onBuyRareItem = vm::buyRareItem,
          onEquipRareItem = vm::equipRareItem,
          onOpenChest = vm::openMysteryChest,
          onDismissChest = vm::dismissChestOutcome,
          onBack = { vm.navigateTo(AppScreen.MENU) },
        )
        AppScreen.INVENTORY -> InventoryScreen(
          profile = profile,
          ownedItems = ownedItems,
          onToggleEquip = vm::toggleEquipItem,
          onUpgradeSlot = vm::upgradeInventorySlot,
          onBack = { vm.navigateTo(AppScreen.MENU) },
        )
        AppScreen.COLLECTION -> CollectionScreen(
          profile = profile,
          unlockedKeys = unlockedKeys,
          onSelectSkin = vm::buyOrEquipSkin,
          onSelectPet = vm::buyOrEquipPet,
          onBuyRevengeCosmetic = vm::buyOrEquipRevengeCosmetic,
          onBack = { vm.navigateTo(AppScreen.MENU) },
        )
        AppScreen.ACHIEVEMENTS -> AchievementsScreen(
          profile = profile,
          unlockedKeys = unlockedKeys,
          dailyProgress = dailyProgress,
          onClaimDaily = vm::claimDaily,
          onBack = { vm.navigateTo(AppScreen.MENU) },
        )
        AppScreen.STATS -> StatsScreen(
          profile = profile,
          rivals = rivals,
          history = history,
          onBack = { vm.navigateTo(AppScreen.MENU) },
        )
        AppScreen.SETTINGS -> SettingsScreen(
          profile = profile,
          onSave = vm::updateSettings,
          onBack = { vm.navigateTo(AppScreen.MENU) },
        )
      }
    }
  }
}
