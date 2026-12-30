package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundSynthesizer
import com.example.data.ChestLogEntity
import com.example.data.DailyProgressEntity
import com.example.data.GameDatabase
import com.example.data.GameRepository
import com.example.data.MatchHistoryEntity
import com.example.data.OwnedItemEntity
import com.example.data.OwnedRareItemEntity
import com.example.data.PlayerProfileEntity
import com.example.data.RivalRecordEntity
import com.example.game.ai.DifficultyDirector
import com.example.game.engine.GameEngine
import com.example.game.engine.HudSnapshot
import com.example.game.engine.MatchResult
import com.example.game.model.BossDef
import com.example.game.model.ControlScheme
import com.example.game.model.GameCatalog
import com.example.game.model.GameMode
import com.example.game.model.GraphicsQuality
import com.example.game.model.ItemId
import com.example.game.rare.ChestRewardOutcome
import com.example.game.rare.RareItemId
import com.example.game.revenge.DoubleKoInfo
import com.example.game.revenge.DuelFighterSnapshot
import com.example.game.revenge.DuelResult
import com.example.game.revenge.RevengeCatalog
import com.example.game.revenge.RevengeDuelEngine
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppScreen {
  MENU,
  MODE_SELECT,
  ARENA,
  REVENGE_ARENA,
  SHOP,
  INVENTORY,
  COLLECTION,
  ACHIEVEMENTS,
  STATS,
  SETTINGS,
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
  private val db = GameDatabase.getInstance(application)
  private val repository = GameRepository(db.gameDao())
  private val sound = SoundSynthesizer()
  private val difficultyDirector = DifficultyDirector()

  val profile: StateFlow<PlayerProfileEntity> = repository.profileFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerProfileEntity())
  val ownedItems: StateFlow<List<OwnedItemEntity>> = repository.ownedItemsFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
  val unlockedKeys: StateFlow<Set<String>> = repository.unlockedFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), setOf("SKIN:emerald_classic", "PET:none"))
  val rivals: StateFlow<List<RivalRecordEntity>> = repository.rivalsFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
  val history: StateFlow<List<MatchHistoryEntity>> = repository.historyFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
  val dailyProgress: StateFlow<Map<String, DailyProgressEntity>> = repository.dailyProgressFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())
  val ownedRareItems: StateFlow<List<OwnedRareItemEntity>> = repository.ownedRareItemsFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
  val chestLogs: StateFlow<List<ChestLogEntity>> = repository.chestLogsFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val _lastChestOutcome = MutableStateFlow<ChestRewardOutcome?>(null)
  val lastChestOutcome: StateFlow<ChestRewardOutcome?> = _lastChestOutcome.asStateFlow()

  private val _currentScreen = MutableStateFlow(AppScreen.MENU)
  val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

  private val _selectedMode = MutableStateFlow(GameMode.CLASSIC)
  val selectedMode: StateFlow<GameMode> = _selectedMode.asStateFlow()

  private val _selectedTeam = MutableStateFlow(1)
  val selectedTeam: StateFlow<Int> = _selectedTeam.asStateFlow()

  private val _selectedBoss = MutableStateFlow(GameCatalog.bosses.first())
  val selectedBoss: StateFlow<BossDef> = _selectedBoss.asStateFlow()

  private val _engine = MutableStateFlow<GameEngine?>(null)
  val engine: StateFlow<GameEngine?> = _engine.asStateFlow()

  private val _hudSnapshot = MutableStateFlow<HudSnapshot?>(null)
  val hudSnapshot: StateFlow<HudSnapshot?> = _hudSnapshot.asStateFlow()

  private val _matchResult = MutableStateFlow<MatchResult?>(null)
  val matchResult: StateFlow<MatchResult?> = _matchResult.asStateFlow()

  private val _lastDeposited = MutableStateFlow(0L)
  val lastDeposited: StateFlow<Long> = _lastDeposited.asStateFlow()

  private val _isPaused = MutableStateFlow(false)
  val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

  private val _frameTick = MutableStateFlow(0L)
  val frameTick: StateFlow<Long> = _frameTick.asStateFlow()

  private val _pendingDuelOffer = MutableStateFlow<DuelFighterSnapshot?>(null)
  val pendingDuelOffer: StateFlow<DuelFighterSnapshot?> = _pendingDuelOffer.asStateFlow()

  private val _doubleKoOverlay = MutableStateFlow<DoubleKoInfo?>(null)
  val doubleKoOverlay: StateFlow<DoubleKoInfo?> = _doubleKoOverlay.asStateFlow()

  private val _duelEngine = MutableStateFlow<RevengeDuelEngine?>(null)
  val duelEngine: StateFlow<RevengeDuelEngine?> = _duelEngine.asStateFlow()

  private val _duelFrameTick = MutableStateFlow(0L)
  val duelFrameTick: StateFlow<Long> = _duelFrameTick.asStateFlow()

  private val _duelResult = MutableStateFlow<DuelResult?>(null)
  val duelResult: StateFlow<DuelResult?> = _duelResult.asStateFlow()

  private val _duelBonusCredited = MutableStateFlow(0L)
  val duelBonusCredited: StateFlow<Long> = _duelBonusCredited.asStateFlow()

  private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

  private var accumulator = 0f
  private var duelAccumulator = 0f
  private var hudThrottleTimer = 0f
  private var matchSaved = false
  private var duelSaved = false
  private var isStartingMatch = false
  private var isEnteringDuel = false

  init {
    viewModelScope.launch {
      repository.ensureSeeded()
      profile.collect { sound.enabled = it.soundEnabled }
    }
  }

  fun navigateTo(screen: AppScreen) {
    _currentScreen.value = screen
  }

  fun navigateBackToMenu() {
    isStartingMatch = false
    isEnteringDuel = false
    matchSaved = false
    duelSaved = false
    accumulator = 0f
    duelAccumulator = 0f
    hudThrottleTimer = 0f
    _isPaused.value = false
    _engine.value = null
    _hudSnapshot.value = null
    _matchResult.value = null
    _lastDeposited.value = 0L
    _pendingDuelOffer.value = null
    _doubleKoOverlay.value = null
    _duelEngine.value = null
    _duelResult.value = null
    _duelBonusCredited.value = 0L
    _frameTick.value = 0L
    _duelFrameTick.value = 0L
    _currentScreen.value = AppScreen.MENU
  }

  fun selectMode(mode: GameMode) {
    _selectedMode.value = mode
  }

  fun selectTeam(teamId: Int) {
    _selectedTeam.value = teamId
  }

  fun selectBoss(boss: BossDef) {
    _selectedBoss.value = boss
  }

  fun startMatch(mode: GameMode = _selectedMode.value) {
    if (isStartingMatch) return
    isStartingMatch = true
    viewModelScope.launch {
      try {
        val currentProfile = repository.getCurrentProfile()
        val equipped = repository.getEquippedItems()
        val activeRare = repository.getActiveRareSkill()
        val grudges = repository.getGrudgeMap()
        val skin = GameCatalog.skinById(currentProfile.activeSkinId)
        val pet = GameCatalog.petById(currentProfile.activePetId)
        val quality = runCatching { GraphicsQuality.valueOf(currentProfile.graphicsQuality) }
          .getOrDefault(GraphicsQuality.MEDIUM)

        sound.enabled = currentProfile.soundEnabled
        _selectedMode.value = mode
        _matchResult.value = null
        _lastDeposited.value = 0L
        _pendingDuelOffer.value = null
        _doubleKoOverlay.value = null
        _duelEngine.value = null
        _duelResult.value = null
        _duelBonusCredited.value = 0L
        _isPaused.value = false
        matchSaved = false
        duelSaved = false
        isEnteringDuel = false
        accumulator = 0f
        duelAccumulator = 0f
        hudThrottleTimer = 0f

        val newEngine = GameEngine(
          mode = mode,
          playerName = currentProfile.name,
          playerSkin = skin,
          playerPet = pet,
          startingLoadout = equipped,
          bankBalance = currentProfile.bankBalance,
          playerTeamChoice = _selectedTeam.value,
          selectedBoss = _selectedBoss.value,
          difficultyDirector = difficultyDirector,
          maxParticles = quality.maxParticles,
          existingGrudges = grudges,
          playerRareSkill = activeRare,
        )
        _engine.value = newEngine
        _hudSnapshot.value = newEngine.buildHudSnapshot()
        _currentScreen.value = AppScreen.ARENA
      } finally {
        isStartingMatch = false
      }
    }
  }

  fun onFrame(deltaSec: Float) {
    val eng = _engine.value ?: return
    if (_isPaused.value || eng.isMatchOver) return

    accumulator += deltaSec.coerceIn(0f, 0.05f)
    var steps = 0
    while (accumulator >= GameEngine.FIXED_DT && steps < 4) {
      eng.step(GameEngine.FIXED_DT)
      accumulator -= GameEngine.FIXED_DT
      steps++
    }

    // Drain procedural SFX queue
    val events = eng.drainSounds()
    for (ev in events) {
      sound.play(ev.type)
    }

    _frameTick.value = _frameTick.value + 1

    hudThrottleTimer += deltaSec
    if (hudThrottleTimer >= 0.08f || eng.isMatchOver) {
      hudThrottleTimer = 0f
      _hudSnapshot.value = eng.buildHudSnapshot()
    }

    if (eng.awaitingDuelChoice && _pendingDuelOffer.value == null && !matchSaved) {
      _pendingDuelOffer.value = eng.killerFighterSnapshot()
    }

    if (eng.doubleKoReadyForOverlay && _doubleKoOverlay.value == null) {
      _doubleKoOverlay.value = eng.doubleKoInfo
    }

    if (eng.isMatchOver && !matchSaved) {
      matchSaved = true
      val res = eng.finishMatch()
      _matchResult.value = res
      viewModelScope.launch {
        val dep = repository.recordMatchAndDeposit(res)
        _lastDeposited.value = dep
      }
    }
  }

  fun skipRevengeDuel() {
    _pendingDuelOffer.value = null
    val eng = _engine.value ?: return
    eng.dismissDuelChoice()
    if (!matchSaved) {
      matchSaved = true
      val res = eng.finishMatch()
      _matchResult.value = res
      viewModelScope.launch {
        val dep = repository.recordMatchAndDeposit(res)
        _lastDeposited.value = dep
      }
    }
  }

  fun acceptRevengeDuel() {
    if (isEnteringDuel) return
    val eng = _engine.value ?: return
    val opp = _pendingDuelOffer.value ?: eng.killerFighterSnapshot() ?: return
    isEnteringDuel = true
    _pendingDuelOffer.value = null

    // Lock in the main-match death result FIRST — duel NEVER revives or alters main match!
    if (!matchSaved) {
      matchSaved = true
      val res = eng.finishMatch()
      viewModelScope.launch {
        try {
          val dep = repository.recordMatchAndDeposit(res)
          val currentProfile = repository.getCurrentProfile()
          val earnedToday = repository.getDailyDuelBonusEarned()
          duelSaved = false
          duelAccumulator = 0f
          _duelResult.value = null
          _duelBonusCredited.value = 0L
          _duelEngine.value = RevengeDuelEngine(
            playerSnapshot = eng.playerFighterSnapshot(),
            opponentSnapshot = opp,
            playerGlove = RevengeCatalog.gloveById(currentProfile.activeGloveId),
            playerCostume = RevengeCatalog.costumeById(currentProfile.activeGhostCostumeId),
            playerHitEffect = RevengeCatalog.hitEffectById(currentProfile.activeHitEffectId),
            alreadyEarnedBonusToday = earnedToday,
            mainMatchDurationSec = eng.elapsedSec,
          )
          // Navigate FIRST, then populate _matchResult so Results dialog never flashes over Arena!
          _currentScreen.value = AppScreen.REVENGE_ARENA
          _lastDeposited.value = dep
          _matchResult.value = res
        } finally {
          isEnteringDuel = false
        }
      }
    } else {
      isEnteringDuel = false
    }
  }

  fun onDuelFrame(deltaSec: Float) {
    val d = _duelEngine.value ?: return
    if (d.isFinished) return
    duelAccumulator += deltaSec.coerceIn(0f, 0.05f)
    var steps = 0
    while (duelAccumulator >= RevengeDuelEngine.FIXED_DT && steps < 4) {
      d.step(RevengeDuelEngine.FIXED_DT)
      duelAccumulator -= RevengeDuelEngine.FIXED_DT
      steps++
    }
    d.drainSounds().forEach { sound.playRevenge(it) }
    _duelFrameTick.value = _duelFrameTick.value + 1

    if (d.isFinished && !duelSaved) {
      duelSaved = true
      val res = d.result ?: return
      _duelResult.value = res
      viewModelScope.launch {
        val credited = repository.recordDuelResult(res)
        _duelBonusCredited.value = credited
      }
    }
  }

  fun duelJabLeft() { _duelEngine.value?.playerJabLeft() }
  fun duelHookRight() { _duelEngine.value?.playerHookRight() }
  fun duelDodge() { _duelEngine.value?.playerDodge() }
  fun duelGuard(holding: Boolean) { _duelEngine.value?.setPlayerGuard(holding) }

  fun closeRevengeArenaToResults() {
    _duelEngine.value = null
    _duelResult.value = null
    _currentScreen.value = AppScreen.ARENA
  }

  fun buyOrEquipRevengeCosmetic(kind: String, id: String, price: Long, isFree: Boolean, label: String) {
    viewModelScope.launch {
      repository.buyOrEquipRevengeCosmetic(kind, id, price, isFree, label)
        .onSuccess { _toastMessage.tryEmit(it) }
        .onFailure { _toastMessage.tryEmit(it.message ?: "Gagal membuka item tinju") }
    }
  }

  fun setSteering(angleRad: Float?) {
    _engine.value?.playerInputAngle = angleRad
  }

  fun setBoost(boosting: Boolean) {
    _engine.value?.playerWantsBoost = boosting
  }

  fun useItemSlot(item: ItemId) {
    val eng = _engine.value ?: return
    if (eng.activateItem(eng.player, item)) {
      _hudSnapshot.value = eng.buildHudSnapshot()
    }
  }

  fun useRareSkill() {
    val eng = _engine.value ?: return
    if (eng.activateRareSkill(eng.player)) {
      _hudSnapshot.value = eng.buildHudSnapshot()
    }
  }

  fun togglePause() {
    val eng = _engine.value ?: return
    val next = !_isPaused.value
    _isPaused.value = next
    eng.isPaused = next
  }

  fun bankAndExitMatch() {
    val eng = _engine.value ?: run {
      navigateBackToMenu()
      return
    }
    if (!matchSaved && (eng.elapsedSec > 2f || !eng.player.alive)) {
      matchSaved = true
      val res = eng.finishMatch()
      viewModelScope.launch {
        val dep = repository.recordMatchAndDeposit(res)
        _toastMessage.tryEmit("Saldo tersimpan ke Bank: +${com.example.game.model.formatRupiah(dep)}")
        navigateBackToMenu()
      }
    } else {
      navigateBackToMenu()
    }
  }

  fun buyItem(item: ItemId) {
    viewModelScope.launch {
      repository.buyItem(item)
        .onSuccess { _toastMessage.tryEmit(it) }
        .onFailure { _toastMessage.tryEmit(it.message ?: "Gagal membeli item") }
    }
  }

  fun buyRareItem(item: RareItemId) {
    viewModelScope.launch {
      repository.buyRareItem(item)
        .onSuccess { _toastMessage.tryEmit(it) }
        .onFailure { _toastMessage.tryEmit(it.message ?: "Gagal membeli item langka") }
    }
  }

  fun equipRareItem(item: RareItemId) {
    viewModelScope.launch {
      repository.equipRareItem(item)
        .onSuccess { _toastMessage.tryEmit(it) }
        .onFailure { _toastMessage.tryEmit(it.message ?: "Gagal memasang skill langka") }
    }
  }

  fun openMysteryChest() {
    viewModelScope.launch {
      repository.openMysteryChest()
        .onSuccess { out ->
          sound.playChestReveal(out.rarity)
          _lastChestOutcome.value = out
        }
        .onFailure { _toastMessage.tryEmit(it.message ?: "Gagal membuka Mystery Chest") }
    }
  }

  fun dismissChestOutcome() {
    _lastChestOutcome.value = null
  }

  fun toggleEquipItem(item: ItemId) {
    viewModelScope.launch {
      repository.toggleEquipItem(item)
        .onSuccess { _toastMessage.tryEmit(it) }
        .onFailure { _toastMessage.tryEmit(it.message ?: "Gagal mengubah slot") }
    }
  }

  fun upgradeInventorySlot() {
    viewModelScope.launch {
      repository.upgradeInventorySlot()
        .onSuccess { _toastMessage.tryEmit(it) }
        .onFailure { _toastMessage.tryEmit(it.message ?: "Gagal upgrade slot") }
    }
  }

  fun buyOrEquipSkin(skinId: String) {
    viewModelScope.launch {
      repository.buyOrEquipSkin(skinId)
        .onSuccess { _toastMessage.tryEmit(it) }
        .onFailure { _toastMessage.tryEmit(it.message ?: "Gagal membuka skin") }
    }
  }

  fun buyOrEquipPet(petId: String) {
    viewModelScope.launch {
      repository.buyOrEquipPet(petId)
        .onSuccess { _toastMessage.tryEmit(it) }
        .onFailure { _toastMessage.tryEmit(it.message ?: "Gagal membuka pet") }
    }
  }

  fun claimDaily(challengeId: String, reward: Long) {
    viewModelScope.launch {
      repository.claimDailyChallenge(challengeId, reward)
        .onSuccess { _toastMessage.tryEmit(it) }
        .onFailure { _toastMessage.tryEmit(it.message ?: "Belum bisa diklaim") }
    }
  }

  fun updateSettings(
    playerName: String? = null,
    graphicsQuality: GraphicsQuality? = null,
    controlScheme: ControlScheme? = null,
    soundEnabled: Boolean? = null,
  ) {
    viewModelScope.launch {
      repository.updateSettings(playerName, graphicsQuality, controlScheme, soundEnabled)
      _toastMessage.tryEmit("Pengaturan disimpan!")
    }
  }
}
