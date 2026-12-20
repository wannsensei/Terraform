package com.example.runtime

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.assets.AssetManifestReport
import com.example.assets.AssetPackManifest
import com.example.audio.RealSfx
import com.example.audio.StreamingAudioManager
import com.example.domain.catalog.GameCatalog
import com.example.domain.model.AmbientNpc
import com.example.domain.model.BiomeType
import com.example.domain.model.CameraMode
import com.example.domain.model.ChunkCoord
import com.example.domain.model.ClimateState
import com.example.domain.model.CompanionState
import com.example.domain.model.CreatureAiState
import com.example.domain.model.CreatureEntity
import com.example.domain.model.CloakColor
import com.example.domain.model.DistrictType
import com.example.domain.model.FloatingTextEvent
import com.example.domain.model.GraphicsTier
import com.example.domain.model.HeroClass
import com.example.domain.model.ItemCategory
import com.example.domain.model.ItemInstance
import com.example.domain.model.ItemRarity
import com.example.domain.model.KingdomDistrictSpot
import com.example.domain.model.KingdomGenerator
import com.example.domain.model.KingdomSite
import com.example.domain.model.PlayerState
import com.example.domain.model.QuestState
import com.example.domain.model.RegionState
import com.example.domain.model.SettlementState
import com.example.domain.model.SimulationLod
import com.example.domain.model.SpellId
import com.example.domain.model.StructurePiece
import com.example.domain.model.StructureType
import com.example.domain.model.SurvivalDifficulty
import com.example.domain.model.TutorialStep
import com.example.domain.model.WorldMetadata
import com.example.domain.model.WorldProp
import com.example.domain.model.WorldSavePayload
import com.example.gameplay.BuildingSystem
import com.example.gameplay.CombatAndAiSystem
import com.example.gameplay.CraftingSystem
import com.example.gameplay.EconomySystem
import com.example.gameplay.HarvestToolKind
import com.example.gameplay.HarvestingSystem
import com.example.gameplay.MagicSystem
import com.example.gameplay.QuestSystem
import com.example.gameplay.SurvivalSystem
import com.example.localization.AppLanguage
import com.example.localization.Localization
import com.example.localization.LocalizedStrings
import com.example.persistence.database.TerrafoldDatabase
import com.example.persistence.database.WorldSlotEntity
import com.example.persistence.preferences.UserPreferencesStore
import com.example.persistence.preferences.UserSettings
import com.example.persistence.saves.IntegrityStatus
import com.example.persistence.saves.WorldSaveRepository
import com.example.persistence.security.SecurityEngine
import com.example.renderer.ChunkTileBaker
import com.example.renderer.RenderDiagnostics
import com.example.renderer.RenderFrame2DSnapshot
import com.example.renderer.Terrafold2DEngine
import com.example.renderer.TerrafoldGdxBridge
import com.example.simulation.CausalSimulationEngine
import com.example.world.Box2dPhysicsWorld
import com.example.world.WorldCollisionSolver
import com.example.world.WorldGenerator
import com.example.world.WorldStreamingManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class AppScreen {
    LANGUAGE_GATE,
    SPLASH,
    LOADING,
    MAIN_MENU,
    NEW_WORLD,
    CHARACTER_CREATOR,
    LOAD_WORLD,
    SETTINGS,
    CREDITS,
    PLAYING
}

enum class InGameTab { INVENTORY, CRAFT, BUILD, ATLAS, CHRONICLE, SKILLS }

data class LoadingState(
    val progress: Float = 0f,
    val statusText: String = "",
    val tipIndex: Int = 0
)

data class LootGainEvent(
    val id: Long,
    val templateId: String,
    val itemName: String,
    val qty: Int
)

data class GameHudState(
    val activeWorldName: String = "",
    val activeWorldId: String = "",
    val activeSeed: Long = 0L,
    val health: Float = 100f,
    val maxHealth: Float = 100f,
    val stamina: Float = 100f,
    val maxStamina: Float = 100f,
    val hunger: Float = 100f,
    val hydration: Float = 100f,
    val bodyTempC: Float = 36.8f,
    val essence: Float = 80f,
    val maxEssence: Float = 100f,
    val coins: Int = 65,
    val dayNumber: Int = 1,
    val timeOfDay: Float = 0.34f,
    val seasonIndex: Int = 0,
    val weatherId: String = "clear",
    val cameraMode: CameraMode = CameraMode.THIRD_PERSON,
    val currentBiome: BiomeType = BiomeType.TEMPERATE_FOREST,
    val currentRegion: RegionState? = null,
    val activeSpell: SpellId = SpellId.ARCANE_BOLT,
    val statusEffects: Set<String> = emptySet(),
    val nearInteractProp: WorldProp? = null,
    val nearWorkbench: Boolean = false,
    val nearAltar: Boolean = false,
    val nearSettlement: SettlementState? = null,
    val buildMode: Boolean = false,
    val selectedStructure: StructureType = StructureType.CAMPFIRE,
    val buildPreviewValid: Boolean = false,
    val isPaused: Boolean = false,
    val openTab: InGameTab? = null,
    val isDefeated: Boolean = false,
    val inventory: List<ItemInstance> = emptyList(),
    val equippedWeaponId: String? = null,
    val equippedArmorId: String? = null,
    val quests: List<QuestState> = emptyList(),
    val settlements: List<SettlementState> = emptyList(),
    val skillXp: Map<String, Int> = emptyMap(),
    val discoveredBiomes: Set<String> = emptySet(),
    val discoveredSpecies: Set<String> = emptySet(),
    val eventLog: List<String> = emptyList(),
    val toastMessage: String? = null,
    val integrityStatus: IntegrityStatus = IntegrityStatus.VERIFIED,
    val lastSha256: String = "",
    val encryptedSave: Boolean = true,
    val activeLodCounts: Map<SimulationLod, Int> = emptyMap(),
    val simTickMs: Float = 0f,
    val playerX: Float = 0f,
    val playerY: Float = 0f,
    val playerZ: Float = 0f,
    val renderDiagnostics: RenderDiagnostics = RenderDiagnostics(),
    val totalWorldBytes: Long = 0L,
    val nearbyDistrict: KingdomDistrictSpot? = null,
    val activeDistrict: KingdomDistrictSpot? = null,
    val insideKingdom: KingdomSite? = null,
    val kingdomSites: List<KingdomSite> = emptyList(),
    val companions: List<CompanionState> = emptyList(),
    val activeBoss: CreatureEntity? = null,
    val defeatedBossIds: Set<String> = emptySet(),
    val hasRoyalCharter: Boolean = false,
    val playerKingdomName: String = "",
    val nearestKingdomBearingDeg: Float = 0f,
    val nearestKingdomDistM: Int = 0,
    val nearestKingdomName: String = "",
    val assetManifest: AssetManifestReport? = null,
    val storageChestItems: List<ItemInstance> = emptyList(),
    val recentLoot: List<LootGainEvent> = emptyList(),
    val heroName: String = "Pengembara",
    val heroClassId: String = "ranger",
    val cloakColorId: String = "emerald",
    val heroDamage: Int = 10,
    val heroDefense: Int = 2,
    val nearbyNpc: AmbientNpc? = null,
    val tutorialStep: TutorialStep = TutorialStep.MOVE,
    val tutorialCompleted: Boolean = false,
    val waypointLabel: String = "",
    val waypointX: Float? = null,
    val waypointZ: Float? = null,
    val waypointDistM: Int = 0,
    val waypointColorArgb: Int = 0xFFF3CE74.toInt(),
    val discoveredSiteIds: Set<String> = emptySet(),
    val ambientNpcs: List<AmbientNpc> = emptyList(),
    val nearbyHostiles: List<CreatureEntity> = emptyList(),
    val heroYawDeg: Float = 0f,
    val isCustomWaypoint: Boolean = false
)

class TerrafoldViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = UserPreferencesStore(application)
    private val db = TerrafoldDatabase.getInstance(application)
    val saveRepo = WorldSaveRepository(
        worldsRootDir = File(application.filesDir, "terrafold/worlds"),
        worldSlotDao = db.worldSlotDao()
    )
    val streamAudio = StreamingAudioManager(application)

    private val _screen = MutableStateFlow(AppScreen.LANGUAGE_GATE)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _settings = MutableStateFlow(UserSettings())
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    private val _loading = MutableStateFlow(LoadingState())
    val loading: StateFlow<LoadingState> = _loading.asStateFlow()

    private val _worldSlots = MutableStateFlow<List<WorldSlotEntity>>(emptyList())
    val worldSlots: StateFlow<List<WorldSlotEntity>> = _worldSlots.asStateFlow()

    private val _hud = MutableStateFlow(GameHudState())
    val hud: StateFlow<GameHudState> = _hud.asStateFlow()

    private val _manifestHash = MutableStateFlow("")
    val manifestHash: StateFlow<String> = _manifestHash.asStateFlow()

    private var returnScreenAfterSettings: AppScreen = AppScreen.MAIN_MENU

    // Live mutable runtime state (never touched directly by Composables!)
    private var worldMeta: WorldMetadata? = null
    private var worldGenerator = WorldGenerator(42L)
    private var streaming = WorldStreamingManager(worldGenerator)
    private var simEngine = CausalSimulationEngine(42L)
    private var climate = ClimateState()
    private var player = PlayerState()
    private val settlements = mutableListOf<SettlementState>()
    private val structures = mutableListOf<StructurePiece>()
    private val quests = mutableListOf<QuestState>()
    private val creatures = mutableListOf<CreatureEntity>()
    private val storageChestItems = mutableMapOf<String, List<ItemInstance>>()
    private val eventLog = mutableListOf<String>()
    private var kingdomSites: List<KingdomSite> = emptyList()
    private val ambientNpcs = mutableListOf<AmbientNpc>()
    private val companions = mutableListOf<CompanionState>()
    private val defeatedBossIds = mutableSetOf<String>()
    private val floatingTexts = mutableListOf<FloatingTextEvent>()
    private var nextFloatTextId = 1L
    private var nextLootId = 1L
    private var hasRoyalCharter = false
    private var playerKingdomName = ""
    private var cachedManifest: AssetManifestReport? = null
    private var audioSyncTimer = 0f
    private val collisionSolver = WorldCollisionSolver()
    private val box2dWorld = Box2dPhysicsWorld()
    private var box2dSyncTimer = 0f
    private var tutorialStep: TutorialStep = TutorialStep.MOVE
    private var tutorialCompleted: Boolean = false
    private var tutorialWalkDistM: Float = 0f
    private var customWaypoint: Triple<String, Pair<Float, Float>, Int>? = null
    private val discoveredSiteIds = mutableSetOf<String>()
    private var pendingWorldName: String = ""
    private var pendingSeedText: String = ""
    private var pendingDifficulty: SurvivalDifficulty = SurvivalDifficulty.BALANCED
    private var cachedVisibleProps: List<WorldProp> = emptyList()

    // Real-time input vectors from touch controls
    @Volatile private var moveInputX = 0f
    @Volatile private var moveInputZ = 0f
    @Volatile private var isBlocking = false
    private var facingRight = true
    private var dodgeTimer = 0f
    private var verticalVel = 0f
    private var jumpHeight = 0f
    private var isGrounded = true
    private var swingAnim = 0f
    private var screenShake = 0f
    private var castBurstPos: Triple<Float, Float, Float>? = null
    private var castBurstAlpha = 0f
    private var walkPhase = 0f
    private var stepAudioTimer = 0f
    private var spellCooldown = 0f
    private var autosaveTimer = 0f
    private var hudEmitTimer = 0f
    private var playTimeSeconds = 0L
    private var playTimeFrac = 0f
    private var lastGraphicsTier: GraphicsTier? = null
    private var lastLoadedSha = ""
    private var gameLoopJob: Job? = null
    private var meshJob: Job? = null
    private val bakedCoords = mutableSetOf<ChunkCoord>()
    private val inFlightCoords = java.util.concurrent.ConcurrentHashMap.newKeySet<ChunkCoord>()
    private val propHitProgress = mutableMapOf<String, Int>()

    val engine2d = Terrafold2DEngine(
        context = application,
        heightSampler = { x, z -> worldGenerator.sampleHeightFast(x, z) },
        onDiagnostics = { diag -> _hud.update { it.copy(renderDiagnostics = diag) } }
    )

    init {
        viewModelScope.launch {
            val initial = prefs.settingsFlow.first()
            _settings.value = initial
            syncAudioSettings(initial)
            syncGraphicsTier(initial.graphicsTier)
            if (initial.languageSelected) {
                startBootSequence(initial.language)
            } else {
                _screen.value = AppScreen.LANGUAGE_GATE
            }
        }
        viewModelScope.launch {
            prefs.settingsFlow.collect { s ->
                _settings.value = s
                syncAudioSettings(s)
                syncGraphicsTier(s.graphicsTier)
            }
        }
        viewModelScope.launch {
            db.worldSlotDao().observeAllWorlds().collect { list ->
                _worldSlots.value = list
            }
        }
    }

    fun strings(): LocalizedStrings = Localization.get(_settings.value.language)

    fun confirmFirstLaunchLanguage(language: AppLanguage) {
        viewModelScope.launch {
            prefs.selectLanguage(language)
            streamAudio.playSfx(RealSfx.PARCHMENT_OPEN)
            startBootSequence(language)
        }
    }

    fun changeLanguage(language: AppLanguage) {
        viewModelScope.launch {
            prefs.selectLanguage(language)
            streamAudio.playSfx(RealSfx.PARCHMENT_OPEN)
        }
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch {
            prefs.update(transform)
        }
    }

    private fun syncAudioSettings(s: UserSettings) {
        streamAudio.masterVol = s.masterVolume
        streamAudio.musicVol = s.musicVolume
        streamAudio.sfxVol = s.sfxVolume
        streamAudio.ambienceVol = s.ambienceVolume
        streamAudio.applyVolumes()
    }

    private fun syncGraphicsTier(tier: GraphicsTier) {
        engine2d.setQualityTier(tier)
        if (lastGraphicsTier != null && lastGraphicsTier != tier && worldMeta != null) {
            streaming.updateStreaming(player.x, player.z, tier.chunkRadius)
            bakedCoords.clear()
            engine2d.clearAllChunks()
            rebuildChunkMeshesAsync()
        }
        lastGraphicsTier = tier
    }

    private fun resetTransientInputs() {
        isBlocking = false
        moveInputX = 0f
        moveInputZ = 0f
    }

    private fun startBootSequence(language: AppLanguage) {
        viewModelScope.launch {
            val str = Localization.get(language)
            _screen.value = AppScreen.SPLASH
            delay(850)
            _screen.value = AppScreen.LOADING

            // Stage 1: Real SHA-256 manifest verification
            _loading.value = LoadingState(0.15f, str.loadingManifest, 0)
            val hash = withContext(Dispatchers.Default) { SecurityEngine.computeStaticManifestFingerprint() }
            _manifestHash.value = hash
            delay(220)

            // Stage 2: Load stereo 44.1kHz WAV SoundPool & streaming music engine
            _loading.value = LoadingState(0.38f, str.loadingAudio, 1)
            withContext(Dispatchers.Default) {
                streamAudio.init()
                cachedManifest = AssetPackManifest.scanBundledAssets(getApplication())
            }
            _hud.update { it.copy(assetManifest = cachedManifest) }
            delay(200)

            // Stage 3: Room registry check
            _loading.value = LoadingState(0.62f, str.loadingDatabase, 2)
            withContext(Dispatchers.IO) { db.worldSlotDao().getAllWorldsOnce() }
            delay(180)

            // Stage 4: Load all 75+ genuine hand-painted 2D biome tiles, kingdom buildings, bosses & sprites
            _loading.value = LoadingState(0.84f, str.loadingBiomes, 3)
            withContext(Dispatchers.Default) {
                engine2d.assets.ensureLoaded()
                GameCatalog.items.size + GameCatalog.recipes.size + BiomeType.entries.size
            }
            delay(160)

            _loading.value = LoadingState(1.0f, str.loadingChunks, 4)
            delay(140)
            streamAudio.updateSceneContext(false, BiomeType.TEMPERATE_FOREST, climate.weather(), null, false)
            _screen.value = AppScreen.MAIN_MENU
        }
    }

    fun navigateTo(target: AppScreen) {
        streamAudio.playSfx(RealSfx.PARCHMENT_OPEN)
        if (_screen.value == AppScreen.PLAYING && target != AppScreen.PLAYING) {
            resetTransientInputs()
        }
        if (target == AppScreen.SETTINGS) {
            returnScreenAfterSettings = _screen.value
        }
        _screen.value = target
    }

    fun navigateBack() {
        streamAudio.playSfx(RealSfx.PARCHMENT_OPEN)
        when (_screen.value) {
            AppScreen.SETTINGS -> _screen.value = returnScreenAfterSettings
            AppScreen.CHARACTER_CREATOR -> _screen.value = AppScreen.NEW_WORLD
            AppScreen.NEW_WORLD, AppScreen.LOAD_WORLD, AppScreen.CREDITS -> _screen.value = AppScreen.MAIN_MENU
            AppScreen.PLAYING -> {
                if (_hud.value.activeDistrict != null) {
                    _hud.update { it.copy(activeDistrict = null) }
                } else if (_hud.value.openTab != null) {
                    _hud.update { it.copy(openTab = null) }
                } else if (_hud.value.buildMode) {
                    _hud.update { it.copy(buildMode = false) }
                } else {
                    togglePause()
                }
            }
            else -> Unit
        }
    }

    fun prepareNewWorldDraft(name: String, seedText: String, difficulty: SurvivalDifficulty) {
        pendingWorldName = name
        pendingSeedText = seedText
        pendingDifficulty = difficulty
        streamAudio.playSfx(RealSfx.PARCHMENT_OPEN)
        _screen.value = AppScreen.CHARACTER_CREATOR
    }

    fun createNewWorld(name: String, seedText: String, difficulty: SurvivalDifficulty) {
        prepareNewWorldDraft(name, seedText, difficulty)
    }

    fun confirmCreateWorldWithHero(heroName: String, heroClass: HeroClass, cloakColor: CloakColor) {
        val name = pendingWorldName
        val seedText = pendingSeedText
        val difficulty = pendingDifficulty
        viewModelScope.launch {
            val str = strings()
            _screen.value = AppScreen.LOADING
            _loading.value = LoadingState(0.2f, str.loadingBiomes, 0)

            val seed = seedText.trim().takeIf { it.isNotEmpty() }?.let {
                it.toLongOrNull() ?: it.hashCode().toLong() * 31L
            } ?: Random.nextLong(10000L, 999999999L)

            val id = "world_${UUID.randomUUID().toString().take(8)}"
            val now = System.currentTimeMillis()
            val gen = WorldGenerator(seed)
            val spawnX = KingdomGenerator.AETHELGARD_SPAWN_X
            val spawnZ = KingdomGenerator.AETHELGARD_SPAWN_Z
            val spawnY = gen.sampleHeightFast(spawnX, spawnZ).coerceAtLeast(WorldGenerator.WATER_LEVEL + 0.6f)
            val starterPlayer = GameCatalog.createStarterPlayer(
                spawnX = spawnX,
                spawnY = spawnY,
                spawnZ = spawnZ,
                heroName = heroName,
                heroClass = heroClass,
                cloakColor = cloakColor
            ).apply {
                cameraMode = _settings.value.defaultCamera.name
            }
            val meta = WorldMetadata(
                id = id,
                name = name.trim().ifEmpty { str.worldNameDefault },
                seed = seed,
                difficultyId = difficulty.id,
                createdAtEpochMs = now,
                lastPlayedAtEpochMs = now
            )

            _loading.value = LoadingState(0.55f, str.loadingChunks, 2)
            val initStream = WorldStreamingManager(gen)
            initStream.updateStreaming(spawnX, spawnZ, _settings.value.graphicsTier.chunkRadius)
            val initialCreatures = spawnInitialCreatures(gen)
            val payload = WorldSavePayload(
                metadata = meta,
                climate = ClimateState(),
                player = starterPlayer,
                regions = initStream.snapshotRegions(),
                settlements = GameCatalog.createInitialSettlements(),
                structures = emptyList(),
                quests = GameCatalog.createInitialQuests(),
                creatures = initialCreatures,
                lastEventLog = listOf("World forged · seed=$seed · ${starterPlayer.heroName} (${heroClass.id})"),
                tutorialStep = TutorialStep.MOVE.index,
                tutorialCompleted = false
            )
            _loading.value = LoadingState(0.85f, str.loadingDatabase, 4)
            val savedSha = saveRepo.saveWorld(payload).getOrDefault("")
            activateLoadedWorld(payload, IntegrityStatus.VERIFIED, savedSha)
        }
    }

    fun continueLatestWorld() {
        val latest = _worldSlots.value.firstOrNull() ?: return
        loadWorldById(latest.worldId)
    }

    fun loadWorldById(worldId: String) {
        viewModelScope.launch {
            val str = strings()
            _screen.value = AppScreen.LOADING
            _loading.value = LoadingState(0.35f, str.loadingDatabase, 1)
            val result = saveRepo.loadWorld(worldId)
            val payload = result.payload
            if (payload == null) {
                showToast(str.integrityError + ": " + (result.errorMessage ?: ""))
                _screen.value = AppScreen.LOAD_WORLD
                return@launch
            }
            _loading.value = LoadingState(0.75f, str.loadingChunks, 3)
            activateLoadedWorld(payload, result.status, result.sha256)
        }
    }

    private suspend fun activateLoadedWorld(payload: WorldSavePayload, status: IntegrityStatus, sha: String) {
        worldMeta = payload.metadata
        worldGenerator = WorldGenerator(payload.metadata.seed, payload.metadata.generatorVersion)
        kingdomSites = KingdomGenerator.generateWorldKingdoms(worldGenerator)
        collisionSolver.rebuildStaticKingdomColliders(kingdomSites)
        ambientNpcs.clear(); ambientNpcs.addAll(KingdomGenerator.generateAmbientNpcs(kingdomSites, worldGenerator))
        companions.clear(); companions.addAll(payload.companions)
        defeatedBossIds.clear(); defeatedBossIds.addAll(payload.defeatedBossIds)
        hasRoyalCharter = payload.hasRoyalCharter
        playerKingdomName = payload.playerKingdomName
        tutorialCompleted = payload.tutorialCompleted
        tutorialStep = if (payload.tutorialCompleted) TutorialStep.DONE else TutorialStep.fromIndex(payload.tutorialStep)
        floatingTexts.clear()

        streaming = WorldStreamingManager(worldGenerator)
        simEngine = CausalSimulationEngine(payload.metadata.seed)
        climate = payload.climate
        player = payload.player
        lastLoadedSha = sha
        TerrafoldGdxBridge.activeEngine = engine2d
        if (box2dWorld.initialize(player.x, player.z, heroRadius = 0.62f)) {
            box2dWorld.rebuildStaticKingdom(kingdomSites)
            box2dWorld.teleportHero(player.x, player.z)
        }
        box2dSyncTimer = 0f

        val caughtUp = withContext(Dispatchers.Default) {
            simEngine.applyOfflineCatchup(payload.regions, climate.weather(), climate.totalDayProgress())
        }
        streaming.seedSavedRegions(caughtUp)
        streaming.updateStreaming(player.x, player.z, _settings.value.graphicsTier.chunkRadius)

        settlements.clear(); settlements.addAll(payload.settlements)
        // Ensure kingdom settlements exist for migrated legacy saves
        GameCatalog.createInitialSettlements().forEach { defS ->
            if (settlements.none { it.id == defS.id }) settlements.add(defS)
        }
        structures.clear(); structures.addAll(payload.structures)
        quests.clear(); quests.addAll(payload.quests)
        creatures.clear(); creatures.addAll(payload.creatures)
        if (creatures.isEmpty()) creatures.addAll(spawnInitialCreatures(worldGenerator))
        storageChestItems.clear()
        storageChestItems.putAll(payload.storageChestItems)
        playTimeSeconds = payload.metadata.playTimeSeconds
        playTimeFrac = 0f
        hudEmitTimer = 0f
        resetTransientInputs()
        eventLog.clear(); eventLog.addAll(payload.lastEventLog)
        if (status == IntegrityStatus.RECOVERED_BACKUP) {
            eventLog.add(0, strings().integrityBackup)
        }

        bakedCoords.clear()
        inFlightCoords.clear()
        propHitProgress.clear()
        engine2d.clearAllChunks()
        // Pre-bake immediate chunks around spawn BEFORE showing the game screen -> instant crisp map!
        val centerCoord = worldGenerator.worldToChunk(player.x, player.z)
        val priorityCoords = streaming.activeChunks.keys
            .filter { kotlin.math.abs(it.cx - centerCoord.cx) <= 1 && kotlin.math.abs(it.cz - centerCoord.cz) <= 1 }
            .sortedBy {
                val dx = it.cx - centerCoord.cx
                val dz = it.cz - centerCoord.cz
                dx * dx + dz * dz
            }
        withContext(Dispatchers.Default) {
            engine2d.assets.ensureLoaded()
            for (c in priorityCoords) {
                val bmp = ChunkTileBaker.bakeChunkBitmap(worldGenerator, engine2d.assets, c.cx, c.cz, kingdomSites)
                bakedCoords.add(c)
                engine2d.queueChunkBitmap(c, bmp)
            }
        }
        rebuildChunkMeshesAsync()
        streamAudio.updateSceneContext(
            inGame = true,
            biome = worldGenerator.sampleTerrain(player.x, player.z).primaryBiome,
            weather = climate.weather(),
            insideKingdom = KingdomGenerator.isInsideKingdom(player.x, player.z, kingdomSites),
            bossActive = false
        )
        _hud.update {
            it.copy(
                activeWorldName = payload.metadata.name,
                activeWorldId = payload.metadata.id,
                activeSeed = payload.metadata.seed,
                isPaused = false,
                openTab = null,
                activeDistrict = null,
                buildMode = false,
                isDefeated = false,
                integrityStatus = status,
                lastSha256 = sha,
                totalWorldBytes = saveRepo.totalWorldDataBytes(),
                kingdomSites = kingdomSites,
                assetManifest = cachedManifest
            )
        }
        pushHudSnapshot()
        _screen.value = AppScreen.PLAYING
        startGameLoop()
    }

    private fun spawnInitialCreatures(gen: WorldGenerator): List<CreatureEntity> {
        val list = mutableListOf<CreatureEntity>()
        // Spawn wild beasts safely OUTSIDE the compact 96x96m Aethelgard walls!
        val spawns = listOf(
            Triple("vale_stag", -14f, 66f),
            Triple("vale_stag", 18f, 68f),
            Triple("moss_wolf", -34f, 76f),
            Triple("ruin_guardian", -24f, 84f),
            Triple("ember_stalker", 42f, 78f),
            Triple("vale_stag", 8f, -68f)
        )
        spawns.forEachIndexed { i, (spId, x, z) ->
            val sp = GameCatalog.species[spId] ?: return@forEachIndexed
            val y = gen.sampleHeightFast(x, z)
            list.add(CreatureEntity("c_$i", spId, x, y, z, hp = sp.maxHp, maxHp = sp.maxHp))
        }
        return list
    }

    private fun startGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (_screen.value == AppScreen.PLAYING) {
                val now = System.nanoTime()
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.005f, 0.08f)
                lastNs = now

                if (!_hud.value.isPaused && !_hud.value.isDefeated) {
                    stepGameplayFrame(dt)
                }
                delay(16L)
            }
        }
    }

    private fun stepGameplayFrame(dt: Float) {
        // 1. Player movement relative to camera yaw & real session playtime accumulation
        playTimeFrac += dt
        if (playTimeFrac >= 1f) {
            val whole = playTimeFrac.toLong()
            playTimeSeconds += whole
            playTimeFrac -= whole.toFloat()
        }

        val speed = if (isBlocking) 3.0f else if (dodgeTimer > 0f) 11.5f else 6.4f
        if (dodgeTimer > 0f) dodgeTimer = (dodgeTimer - dt).coerceAtLeast(0f)
        if (swingAnim > 0f) swingAnim = (swingAnim - dt * 3.8f).coerceAtLeast(0f)
        if (screenShake > 0f) screenShake = (screenShake - dt * 2.5f).coerceAtLeast(0f)
        if (castBurstAlpha > 0f) castBurstAlpha = (castBurstAlpha - dt * 2.2f).coerceAtLeast(0f)
        if (spellCooldown > 0f) spellCooldown = (spellCooldown - dt).coerceAtLeast(0f)

        // Screen-space 2D 3/4 movement: +X = right/east, joystick up (+moveInputZ) = north (-Z)
        val isMoving = (moveInputX * moveInputX + moveInputZ * moveInputZ) > 0.02f
        val moveX = moveInputX
        val moveZ = -moveInputZ

        // Pre-filter props once for both solid physics & rendering (keep wild trees outside kingdom walls)
        val visibleProps = streaming.activeChunks.values.flatMap { it.props }.filter { p ->
            KingdomGenerator.isInsideKingdom(p.x, p.z, kingdomSites) == null
        }
        cachedVisibleProps = visibleProps

        if (box2dWorld.isActive) {
            box2dSyncTimer += dt
            if (box2dSyncTimer >= 0.2f) {
                box2dSyncTimer = 0f
                box2dWorld.syncNearbyObstacles(player.x, player.z, visibleProps, structures)
            }
        }

        if (isMoving) {
            val len = sqrt(moveX * moveX + moveZ * moveZ).coerceAtLeast(0.001f)
            val analogFactor = len.coerceIn(0.28f, 1.0f)
            val nx = moveX / len
            val nz = moveZ / len
            val effSpeed = speed * analogFactor
            val targetX = player.x + nx * effSpeed * dt
            val targetZ = player.z + nz * effSpeed * dt
            val b2dResult = if (box2dWorld.isActive) {
                box2dWorld.stepHero(
                    desiredVelX = nx * effSpeed,
                    desiredVelZ = nz * effSpeed,
                    dt = dt,
                    heightSampler = { x, z -> worldGenerator.sampleHeightFast(x, z) }
                )
            } else null
            val resolved = b2dResult ?: collisionSolver.resolveMove(
                startX = player.x,
                startZ = player.z,
                targetX = targetX,
                targetZ = targetZ,
                entityRadius = 0.65f,
                props = visibleProps,
                structures = structures,
                heightSampler = { x, z -> worldGenerator.sampleHeightFast(x, z) },
                blockDeepWater = true
            )
            // Always verify against static kingdom wall colliders as a defense-in-depth guard
            val finalPos = if (b2dResult != null && collisionSolver.isInsideStaticObstacle(resolved.first, resolved.second, 0.50f)) {
                val safe = collisionSolver.resolveMove(
                    startX = player.x,
                    startZ = player.z,
                    targetX = resolved.first,
                    targetZ = resolved.second,
                    entityRadius = 0.65f,
                    props = visibleProps,
                    structures = structures,
                    heightSampler = { x, z -> worldGenerator.sampleHeightFast(x, z) },
                    blockDeepWater = true
                )
                box2dWorld.teleportHero(safe.first, safe.second)
                safe
            } else resolved
            val movedDx = finalPos.first - player.x
            val movedDz = finalPos.second - player.z
            val movedDist = sqrt(movedDx * movedDx + movedDz * movedDz)
            player.x = finalPos.first
            player.z = finalPos.second
            // Keep yawDeg aligned with forward vector (-sin(yaw), -cos(yaw)) so combat/spells/build match facing!
            player.yawDeg = Math.toDegrees(kotlin.math.atan2((-nx).toDouble(), (-nz).toDouble())).toFloat()
            if (kotlin.math.abs(nx) > 0.12f) facingRight = nx > 0f
            if (!tutorialCompleted && tutorialStep == TutorialStep.MOVE) {
                tutorialWalkDistM += movedDist
                if (tutorialWalkDistM >= 3.5f) advanceTutorialTo(TutorialStep.HARVEST)
            }
        }

        val groundY = worldGenerator.sampleHeightFast(player.x, player.z).coerceAtLeast(WorldGenerator.WATER_LEVEL - 0.6f)
        if (!isGrounded || verticalVel > 0f) {
            verticalVel -= 22f * dt
            jumpHeight += verticalVel * dt
            if (jumpHeight <= 0f) {
                jumpHeight = 0f
                verticalVel = 0f
                isGrounded = true
            }
        }
        player.y = groundY

        if (isMoving && isGrounded) {
            val analogFactor = sqrt(moveX * moveX + moveZ * moveZ).coerceIn(0.35f, 1.0f)
            walkPhase += dt * (8.5f * analogFactor + 2.5f)
            stepAudioTimer += dt
            if (stepAudioTimer >= (0.44f / analogFactor.coerceAtLeast(0.6f))) {
                stepAudioTimer = 0f
                streamAudio.playSfx(RealSfx.FOOTSTEP_STONE, 0.92f + Random.nextFloat() * 0.16f)
            }
        }

        // 2. Streaming check + biome discovery
        val chunkChanged = streaming.updateStreaming(player.x, player.z, _settings.value.graphicsTier.chunkRadius)
        if (chunkChanged) rebuildChunkMeshesAsync()

        val terrain = worldGenerator.sampleTerrain(player.x, player.z)
        if (player.discoveredBiomes.add(terrain.primaryBiome.id)) {
            QuestSystem.advanceQuest(quests, "q_biomes", 1, player)
            showToast("${strings().biomeDiscovered}: ${terrain.primaryBiome.displayName(_settings.value.language)}")
            eventLog.add(0, "Discovered ${terrain.primaryBiome.name}")
        }

        // 3. Climate & causal simulation tick
        val currChunk = worldGenerator.worldToChunk(player.x, player.z)
        val currRegion = streaming.getOrCreateRegion(currChunk)
        climate = simEngine.stepClimate(climate, dt, currRegion.anomalyIntensity)
        simEngine.tickWorld(dt, climate, streaming, settlements, eventLog)

        // 4. Survival loop
        val difficulty = SurvivalDifficulty.fromId(worldMeta?.difficultyId ?: SurvivalDifficulty.BALANCED.id)
        SurvivalSystem.tickSurvival(
            player = player,
            regionTempC = currRegion.temperatureC,
            weather = climate.weather(),
            difficulty = difficulty,
            structures = structures,
            dtSec = dt,
            isMoving = isMoving,
            isBlocking = isBlocking
        )

        // 5. Creature AI & combat threat + unified solid collision enforcement
        val preCreaturePos = creatures.map { it.x to it.z }
        val hitPlayer = CombatAndAiSystem.tickCreatures(
            creatures = creatures,
            player = player,
            difficulty = difficulty,
            isBlocking = isBlocking,
            isDodging = dodgeTimer > 0f,
            heightSampler = { x, z -> worldGenerator.sampleHeightFast(x, z) },
            dtSec = dt
        )
        for (i in creatures.indices) {
            val c = creatures[i]
            if (c.aiState == CreatureAiState.DEAD) continue
            val (px, pz) = preCreaturePos[i]
            if (px != c.x || pz != c.z) {
                val res = collisionSolver.resolveMove(
                    startX = px, startZ = pz, targetX = c.x, targetZ = c.z,
                    entityRadius = 0.72f, props = visibleProps, structures = structures,
                    heightSampler = { x, z -> worldGenerator.sampleHeightFast(x, z) },
                    blockDeepWater = true
                )
                c.x = res.first; c.z = res.second
                c.y = worldGenerator.sampleHeightFast(c.x, c.z)
            }
        }
        if (hitPlayer) {
            streamAudio.playSfx(RealSfx.SHIELD_BLOCK)
            addFloatingText(if (isBlocking) "BLOCK!" else "-HP", player.x, player.y, player.z, if (isBlocking) 0xFF63D4DB.toInt() else 0xFFE34F4F.toInt())
            triggerHaptic(55L)
            if (!_settings.value.reducedMotion) screenShake = 0.85f
        }

        // 5b. Living NPC patrols, hostile bandit combat, AI Companion follow/auto-combat & floating text decay
        tickAmbientNpcs(dt, difficulty, visibleProps)
        tickCompanions(dt, visibleProps)
        val ftIter = floatingTexts.iterator()
        while (ftIter.hasNext()) {
            val ft = ftIter.next()
            ft.ageSec += dt
            if (ft.ageSec >= ft.maxAgeSec) ftIter.remove()
        }

        // 5c. Sync streaming stereo 44.1kHz music & ambience to live biome/kingdom/boss context + discover safe hubs
        val insideSite = KingdomGenerator.isInsideKingdom(player.x, player.z, kingdomSites)
        kingdomSites.forEach { site ->
            if (site.type == com.example.domain.model.KingdomType.ROYAL_CITADEL) {
                discoveredSiteIds.add(site.id)
            } else if (dist2d(player.x, player.z, site.centerX, site.centerZ) <= site.radius + 26f) {
                if (discoveredSiteIds.add(site.id) && site.type != com.example.domain.model.KingdomType.BANDIT_FORT) {
                    showToast("${if (_settings.value.language == AppLanguage.ID) "Lokasi ditemukan:" else "Discovered:"} ${site.name}")
                }
            }
        }
        customWaypoint?.let { (_, coords, _) ->
            if (dist2d(player.x, player.z, coords.first, coords.second) < 5.5f) {
                customWaypoint = null
                streamAudio.playSfx(RealSfx.QUEST_COMPLETE)
                showToast(if (_settings.value.language == AppLanguage.ID) "Tiba di tujuan!" else "Arrived at waypoint!")
            }
        }
        if (!tutorialCompleted && tutorialStep == TutorialStep.ENTER_KINGDOM && insideSite?.type == com.example.domain.model.KingdomType.ROYAL_CITADEL) {
            advanceTutorialTo(TutorialStep.DONE)
        }
        val activeBoss = creatures.firstOrNull {
            it.aiState != CreatureAiState.DEAD && it.speciesId.startsWith("boss_") && dist2d(it.x, it.z, player.x, player.z) < 42f
        }
        audioSyncTimer += dt
        if (audioSyncTimer >= 1.2f) {
            audioSyncTimer = 0f
            streamAudio.updateSceneContext(true, terrain.primaryBiome, climate.weather(), insideSite, activeBoss != null)
        }

        if (player.health <= 0f) {
            _hud.update { it.copy(isDefeated = true) }
        }

        // 6. Autosave every 45s
        autosaveTimer += dt
        if (autosaveTimer >= 45f) {
            autosaveTimer = 0f
            saveCurrentWorld(silent = true)
        }

        // 7. Build preview placement coordinates in front of hero facing direction
        val yawRad = Math.toRadians(player.yawDeg.toDouble())
        val forwardX = -sin(yawRad).toFloat()
        val forwardZ = -cos(yawRad).toFloat()
        val preview = if (_hud.value.buildMode) {
            val px = player.x + forwardX * 4.2f
            val pz = player.z + forwardZ * 4.2f
            val py = worldGenerator.sampleHeightFast(px, pz)
            Triple(px, py, pz)
        } else null
        val previewSlope = if (preview != null) worldGenerator.sampleTerrain(preview.first, preview.third).slope else 0f
        val buildValid = preview != null &&
            !collisionSolver.isInsideStaticObstacle(preview.first, preview.third, 0.9f) &&
            BuildingSystem.canPlace(
                _hud.value.selectedStructure, player, preview.first, preview.third, previewSlope, structures
            )

        // 8. Push frame snapshot to hardware-accelerated 2D Canvas renderer
        val nearPropFrame = visibleProps.filter { it.harvestable }.minByOrNull {
            val dx = it.x - player.x; val dz = it.z - player.z
            dx * dx + dz * dz
        }?.takeIf {
            val dx = it.x - player.x; val dz = it.z - player.z
            dx * dx + dz * dz < 30f
        }
        val nearDistrictFrame = KingdomGenerator.nearestDistrict(player.x, player.z, kingdomSites)
        val nearNpcFrame = if (nearDistrictFrame == null) KingdomGenerator.nearestFriendlyNpc(player.x, player.z, ambientNpcs) else null
        val propResId = nearPropFrame?.resourceTemplateId
        val propRarity = propResId?.let { ItemRarity.fromTemplateId(it) } ?: ItemRarity.COMMON
        val propLabel = propResId?.let { "${GameCatalog.itemName(it, _settings.value.language)} ×${1 + propRarity.bonusYield.coerceAtMost(1)}" }
        val propIconFile = propResId?.let { com.example.presentation.hud.itemIconAssetFor(it) }
        val zoomLevel = if (player.cameraModeEnum() == CameraMode.FIRST_PERSON) 1.32f else 0.94f
        val cloakArgb = CloakColor.fromId(player.cloakColorId).colorArgb
        val activeWp = resolveActiveWaypoint(visibleProps)
        val wpWorldPos = activeWp?.let { (_, pos, _) ->
            Triple(pos.first, worldGenerator.sampleHeightFast(pos.first, pos.second), pos.second)
        }
        engine2d.snapshot = RenderFrame2DSnapshot(
            player = player.copy(),
            climate = climate,
            currentBiome = terrain.primaryBiome,
            activeCoords = streaming.activeChunks.keys.toSet(),
            props = visibleProps,
            structures = structures.toList(),
            creatures = creatures.toList(),
            kingdomSites = kingdomSites,
            ambientNpcs = ambientNpcs.toList(),
            companions = companions.toList(),
            floatingTexts = floatingTexts.toList(),
            isMoving = isMoving,
            isBlocking = isBlocking,
            isDodging = dodgeTimer > 0f,
            facingRight = facingRight,
            jumpHeight = jumpHeight,
            walkPhase = walkPhase,
            swingAnim = swingAnim,
            castBurstPos = castBurstPos,
            castBurstAlpha = castBurstAlpha,
            screenShake = if (_settings.value.reducedMotion) 0f else screenShake,
            buildPreview = preview,
            buildPreviewType = if (_hud.value.buildMode) _hud.value.selectedStructure else null,
            buildPreviewValid = buildValid,
            zoom = zoomLevel,
            highlightedPropId = if (nearDistrictFrame == null && nearNpcFrame == null) nearPropFrame?.id else null,
            highlightedPropIconFile = if (nearDistrictFrame == null && nearNpcFrame == null) propIconFile else null,
            highlightedPropLabel = if (nearDistrictFrame == null && nearNpcFrame == null) propLabel else null,
            highlightedPropRarityColorArgb = propRarity.borderColorArgb,
            highlightedDistrictPos = nearDistrictFrame?.let { Triple(it.x, it.y, it.z) },
            highlightedNpcId = nearNpcFrame?.id,
            heroCloakColorArgb = cloakArgb,
            heroClassId = player.heroClassId,
            waypointPos = wpWorldPos,
            waypointLabel = activeWp?.first,
            waypointColorArgb = activeWp?.third ?: 0xFFF3CE74.toInt(),
            isIndonesian = _settings.value.language == AppLanguage.ID
        )

        // Throttle Compose HUD snapshot emission to ~10 Hz to avoid 60Hz recomposition stutter
        hudEmitTimer += dt
        if (hudEmitTimer >= 0.10f) {
            hudEmitTimer = 0f
            pushHudSnapshot(terrain.primaryBiome, currRegion, visibleProps, buildValid)
        }
    }

    private fun pushHudSnapshot(
        biome: BiomeType = worldGenerator.sampleTerrain(player.x, player.z).primaryBiome,
        region: RegionState? = streaming.getOrCreateRegion(worldGenerator.worldToChunk(player.x, player.z)),
        visibleProps: List<WorldProp> = streaming.activeChunks.values.flatMap { it.props },
        buildValid: Boolean = false
    ) {
        val nearProp = visibleProps.filter { it.harvestable }.minByOrNull {
            val dx = it.x - player.x; val dz = it.z - player.z
            dx * dx + dz * dz
        }?.takeIf {
            val dx = it.x - player.x; val dz = it.z - player.z
            dx * dx + dz * dz < 30f
        }
        val nearBench = structures.any {
            it.typeId == StructureType.WORKBENCH.id && dist2d(it.x, it.z, player.x, player.z) < 7f
        }
        val nearAltar = structures.any {
            it.typeId == StructureType.ALCHEMY_ALTAR.id && dist2d(it.x, it.z, player.x, player.z) < 7f
        }
        val nearOutpost = settlements.firstOrNull { s ->
            val ox = s.regionCx * WorldGenerator.CHUNK_SIZE + WorldGenerator.CHUNK_SIZE * 0.5f
            val oz = s.regionCz * WorldGenerator.CHUNK_SIZE + WorldGenerator.CHUNK_SIZE * 0.5f
            dist2d(ox, oz, player.x, player.z) < 38f
        } ?: settlements.firstOrNull()

        val lodCounts = streaming.regionStates.values.groupingBy { it.lodTier }.eachCount()

        val nearDistrict = KingdomGenerator.nearestDistrict(player.x, player.z, kingdomSites)
        val nearNpc = if (nearDistrict == null) KingdomGenerator.nearestFriendlyNpc(player.x, player.z, ambientNpcs) else null
        val insideSite = KingdomGenerator.isInsideKingdom(player.x, player.z, kingdomSites)
        val activeBoss = creatures.firstOrNull {
            it.aiState != CreatureAiState.DEAD && it.speciesId.startsWith("boss_") && dist2d(it.x, it.z, player.x, player.z) < 42f
        }
        val (kName, kBearing, kDist) = KingdomGenerator.compassTargetFor(player.x, player.z, kingdomSites)

        val activeWp = resolveActiveWaypoint(visibleProps)
        val wpDist = activeWp?.let { (_, pos, _) -> dist2d(player.x, player.z, pos.first, pos.second).toInt() } ?: 0
        val nearHostiles = creatures.filter {
            it.aiState != CreatureAiState.DEAD && dist2d(it.x, it.z, player.x, player.z) < 85f
        }
        _hud.update {
            it.copy(
                health = player.health,
                maxHealth = player.maxHealth,
                stamina = player.stamina,
                maxStamina = player.maxStamina,
                hunger = player.hunger,
                hydration = player.hydration,
                bodyTempC = player.bodyTempC,
                essence = player.essence,
                maxEssence = player.maxEssence,
                coins = player.coins,
                dayNumber = climate.dayNumber,
                timeOfDay = climate.timeOfDay,
                seasonIndex = climate.seasonIndex,
                weatherId = climate.weatherId,
                cameraMode = player.cameraModeEnum(),
                currentBiome = biome,
                currentRegion = region,
                activeSpell = SpellId.entries.firstOrNull { sp -> sp.id == player.activeSpellId } ?: SpellId.ARCANE_BOLT,
                statusEffects = player.activeStatusEffects.toSet(),
                nearInteractProp = nearProp,
                nearWorkbench = nearBench,
                nearAltar = nearAltar,
                nearSettlement = nearOutpost,
                buildPreviewValid = buildValid,
                inventory = player.inventory.toList(),
                equippedWeaponId = player.equippedWeaponId,
                equippedArmorId = player.equippedArmorId,
                quests = quests.toList(),
                settlements = settlements.toList(),
                skillXp = player.skillXp.toMap(),
                discoveredBiomes = player.discoveredBiomes.toSet(),
                discoveredSpecies = player.discoveredSpecies.toSet(),
                eventLog = eventLog.toList(),
                activeLodCounts = lodCounts,
                simTickMs = simEngine.lastTickCostMs,
                playerX = player.x,
                playerY = player.y,
                playerZ = player.z,
                lastSha256 = lastLoadedSha,
                nearbyDistrict = nearDistrict,
                insideKingdom = insideSite,
                kingdomSites = kingdomSites,
                companions = companions.toList(),
                activeBoss = activeBoss,
                defeatedBossIds = defeatedBossIds.toSet(),
                hasRoyalCharter = hasRoyalCharter,
                playerKingdomName = playerKingdomName,
                nearestKingdomBearingDeg = kBearing,
                nearestKingdomDistM = kDist,
                nearestKingdomName = kName,
                storageChestItems = storageChestItems["royal_vault"].orEmpty(),
                heroName = player.heroName,
                heroClassId = player.heroClassId,
                cloakColorId = player.cloakColorId,
                heroDamage = CombatAndAiSystem.playerAttackDamage(player).toInt(),
                heroDefense = computeHeroDefense(),
                nearbyNpc = nearNpc,
                tutorialStep = tutorialStep,
                tutorialCompleted = tutorialCompleted,
                waypointLabel = activeWp?.first.orEmpty(),
                waypointX = activeWp?.second?.first,
                waypointZ = activeWp?.second?.second,
                waypointDistM = wpDist,
                waypointColorArgb = activeWp?.third ?: 0xFFF3CE74.toInt(),
                discoveredSiteIds = discoveredSiteIds.toSet(),
                ambientNpcs = ambientNpcs.filter { n -> n.alive },
                nearbyHostiles = nearHostiles,
                heroYawDeg = player.yawDeg,
                isCustomWaypoint = customWaypoint != null
            )
        }
    }

    private fun resolveActiveWaypoint(visibleProps: List<WorldProp>): Triple<String, Pair<Float, Float>, Int>? {
        customWaypoint?.let { return it }
        val isId = _settings.value.language == AppLanguage.ID
        val citadel = kingdomSites.firstOrNull { it.type == com.example.domain.model.KingdomType.ROYAL_CITADEL }
        val southGatePos = citadel?.let { it.centerX to (it.centerZ + it.radius + 4f) } ?: (0f to -23f)

        if (!tutorialCompleted) {
            return when (tutorialStep) {
                TutorialStep.MOVE -> Triple(
                    if (isId) "Jelajahi Portal Teleport" else "Visit Teleport Portal",
                    0f to -2.5f,
                    0xFF45C6D6.toInt()
                )
                TutorialStep.HARVEST -> {
                    val nearestHandNode = visibleProps.filter {
                        it.harvestable && HarvestingSystem.requiredToolFor(it.type) == HarvestToolKind.NONE
                    }.minByOrNull {
                        dist2d(player.x, player.z, it.x, it.z)
                    }
                    if (nearestHandNode != null) {
                        val name = nearestHandNode.resourceTemplateId?.let { GameCatalog.itemName(it, _settings.value.language) } ?: "Item"
                        Triple(if (isId) "Ambil $name" else "Gather $name", nearestHandNode.x to nearestHandNode.z, 0xFF42C77A.toInt())
                    } else {
                        Triple(if (isId) "Keluar Gerbang Selatan" else "Exit South Gate", southGatePos, 0xFFF3CE74.toInt())
                    }
                }
                TutorialStep.EQUIP_GEAR -> Triple(
                    if (isId) "Buka Hero & Pasang Gear" else "Open Hero & Equip Gear",
                    0f to -2.5f,
                    0xFF45C6D6.toInt()
                )
                TutorialStep.CRAFT_ITEM -> Triple(
                    if (isId) "Buat Kapak Batu di Racik" else "Craft Stone Axe",
                    -23f to 4f,
                    0xFFF3CE74.toInt()
                )
                TutorialStep.ENTER_KINGDOM -> Triple(
                    if (isId) "Coba Portal Teleport" else "Try Teleport Portal",
                    0f to -2.5f,
                    0xFF45C6D6.toInt()
                )
                TutorialStep.DONE -> null
            }
        }

        // Default post-tutorial guiding waypoint: nearest key district or Portal Teleport!
        val activeQuest = quests.firstOrNull { !it.completed }
        if (citadel != null) {
            val targetDist = when {
                activeQuest?.id == "q_trade" -> citadel.districts.firstOrNull { it.district == DistrictType.GRAND_MARKET }
                activeQuest?.id == "q_craft" || activeQuest?.id == "q_build" -> citadel.districts.firstOrNull { it.district == DistrictType.BLACKSMITH_FORGE }
                activeQuest?.id == "q_magic" -> citadel.districts.firstOrNull { it.district == DistrictType.APOTHECARY }
                activeQuest?.id == "q_boss" -> citadel.districts.firstOrNull { it.district == DistrictType.WAYSTONE_PORTAL }
                else -> null
            }
            if (targetDist != null) {
                return Triple(targetDist.district.label(_settings.value.language), targetDist.x to targetDist.z, if (targetDist.district == DistrictType.WAYSTONE_PORTAL) 0xFF45C6D6.toInt() else 0xFFF3CE74.toInt())
            }
            if (KingdomGenerator.isInsideKingdom(player.x, player.z, kingdomSites) == null) {
                return Triple(if (isId) "Gerbang Aethelgard" else "Aethelgard Gate", southGatePos, 0xFFF3CE74.toInt())
            }
        }
        return null
    }

    fun trackWaypoint(label: String, x: Float, z: Float, colorArgb: Int = 0xFF45C6D6.toInt()) {
        customWaypoint = Triple(label, x to z, colorArgb)
        streamAudio.playSfx(RealSfx.PARCHMENT_OPEN)
        showToast("${if (_settings.value.language == AppLanguage.ID) "Menuju:" else "Tracking:"} $label")
        pushHudSnapshot()
    }

    fun clearCustomWaypoint() {
        customWaypoint = null
        pushHudSnapshot()
    }

    fun fastTravelToSite(siteId: String) {
        val site = kingdomSites.firstOrNull { it.id == siteId } ?: return
        val isSafeHub = site.type == com.example.domain.model.KingdomType.ROYAL_CITADEL ||
            site.type == com.example.domain.model.KingdomType.FRONTIER_VILLAGE ||
            site.type == com.example.domain.model.KingdomType.WIZARD_SPIRE
        if (!isSafeHub) {
            showToast(if (_settings.value.language == AppLanguage.ID) "Tidak bisa fast travel ke wilayah berbahaya!" else "Cannot fast travel to hostile area!")
            return
        }
        if (site.id !in discoveredSiteIds && site.type != com.example.domain.model.KingdomType.ROYAL_CITADEL) {
            showToast(if (_settings.value.language == AppLanguage.ID) "Temukan lokasi ini dulu!" else "Discover this site first!")
            return
        }
        val destX = site.centerX
        val destZ = if (site.type == com.example.domain.model.KingdomType.ROYAL_CITADEL) {
            site.centerZ + site.radius + 9f // Safe South Gate apron!
        } else {
            site.centerZ + 12f
        }
        player.x = destX
        player.z = destZ
        player.y = worldGenerator.sampleHeightFast(destX, destZ).coerceAtLeast(WorldGenerator.WATER_LEVEL + 0.5f)
        box2dWorld.teleportHero(destX, destZ)
        box2dSyncTimer = 0.25f
        streaming.updateStreaming(player.x, player.z, _settings.value.graphicsTier.chunkRadius)
        rebuildChunkMeshesAsync()
        customWaypoint = null
        streamAudio.playSfx(RealSfx.SPELL_CAST, 1.15f)
        showToast("${if (_settings.value.language == AppLanguage.ID) "Perjalanan cepat ke" else "Fast traveled to"} ${site.name}")
        _hud.update { it.copy(openTab = null, activeDistrict = null) }
        pushHudSnapshot()
    }

    fun replayTutorial() {
        tutorialCompleted = false
        tutorialStep = TutorialStep.MOVE
        tutorialWalkDistM = 0f
        customWaypoint = null
        streamAudio.playSfx(RealSfx.PARCHMENT_OPEN)
        showToast(if (_settings.value.language == AppLanguage.ID) "Tutorial dimulai ulang!" else "Tutorial restarted!")
        saveCurrentWorld(silent = true)
        pushHudSnapshot()
    }

    fun teleportViaWaystone(siteId: String) {
        val site = kingdomSites.firstOrNull { it.id == siteId } ?: return
        val destX = site.centerX
        val destZ = when (site.type) {
            com.example.domain.model.KingdomType.ROYAL_CITADEL -> 12f // Central Fountain & Portal plaza!
            com.example.domain.model.KingdomType.BOSS_SANCTUM -> site.centerZ + 14f // Safe facing Boss Gate
            else -> site.centerZ + 11f
        }
        viewModelScope.launch {
            discoveredSiteIds.add(site.id)
            player.x = destX
            player.z = destZ
            player.y = worldGenerator.sampleHeightFast(destX, destZ).coerceAtLeast(WorldGenerator.WATER_LEVEL + 0.6f)
            box2dWorld.teleportHero(destX, destZ)
            box2dSyncTimer = 0.25f
            streaming.updateStreaming(player.x, player.z, _settings.value.graphicsTier.chunkRadius)
            // Pre-bake destination center chunk immediately so arrival never shows empty void!
            val destCoord = worldGenerator.worldToChunk(destX, destZ)
            val immediate = streaming.activeChunks.keys.filter {
                kotlin.math.abs(it.cx - destCoord.cx) <= 1 && kotlin.math.abs(it.cz - destCoord.cz) <= 1 && it !in bakedCoords
            }
            if (immediate.isNotEmpty()) {
                withContext(Dispatchers.Default) {
                    engine2d.assets.ensureLoaded()
                    for (c in immediate) {
                        val bmp = ChunkTileBaker.bakeChunkBitmap(worldGenerator, engine2d.assets, c.cx, c.cz, kingdomSites)
                        bakedCoords.add(c)
                        engine2d.queueChunkBitmap(c, bmp)
                    }
                }
            }
            rebuildChunkMeshesAsync()
            customWaypoint = null
            streamAudio.playSfx(RealSfx.SPELL_CAST, 1.25f)
            addFloatingText("✦ ${site.name}", player.x, player.y, player.z, 0xFF63D4DB.toInt())
            showToast("${if (_settings.value.language == AppLanguage.ID) "Teleport ke" else "Teleported to"} ${site.name}")
            _hud.update { it.copy(openTab = null, activeDistrict = null) }
            pushHudSnapshot()
        }
    }

    fun buyTool(toolId: String, costCoins: Int) {
        if (player.coins < costCoins) {
            showToast(if (_settings.value.language == AppLanguage.ID) "Emas tidak cukup ($costCoins g)!" else "Not enough gold (${costCoins}g)!")
            return
        }
        player.coins -= costCoins
        player.addItem(toolId, 1)
        streamAudio.playSfx(RealSfx.COIN_TRADE)
        val nm = GameCatalog.itemName(toolId, _settings.value.language)
        addFloatingText("+1 $nm", player.x, player.y, player.z, 0xFFF3CE74.toInt())
        showToast(if (_settings.value.language == AppLanguage.ID) "Membeli $nm!" else "Bought $nm!")
        pushHudSnapshot()
    }

    private fun rebuildChunkMeshesAsync() {
        val activeSet = streaming.activeChunks.keys.toSet()
        val toRemove = bakedCoords.filter { it !in activeSet }
        for (coord in toRemove) {
            bakedCoords.remove(coord)
            inFlightCoords.remove(coord)
            engine2d.queueChunkRemove(coord)
        }
        val center = worldGenerator.worldToChunk(player.x, player.z)
        val toBake = activeSet
            .filter { it !in bakedCoords && it !in inFlightCoords }
            .sortedBy {
                val dx = it.cx - center.cx
                val dz = it.cz - center.cz
                dx * dx + dz * dz
            }
        if (toBake.isEmpty()) return

        val gen = worldGenerator
        val sitesSnapshot = kingdomSites
        inFlightCoords.addAll(toBake)
        viewModelScope.launch(Dispatchers.Default) {
            engine2d.assets.ensureLoaded()
            for (coord in toBake) {
                if (coord !in streaming.activeChunks.keys) {
                    inFlightCoords.remove(coord)
                    continue
                }
                val bmp = ChunkTileBaker.bakeChunkBitmap(gen, engine2d.assets, coord.cx, coord.cz, sitesSnapshot)
                bakedCoords.add(coord)
                inFlightCoords.remove(coord)
                engine2d.queueChunkBitmap(coord, bmp)
            }
        }
    }

    // === Touch & Gameplay Actions ===

    fun setMoveInput(x: Float, z: Float) {
        moveInputX = x.coerceIn(-1f, 1f)
        moveInputZ = z.coerceIn(-1f, 1f)
    }

    fun rotateCamera(dxPx: Float, dyPx: Float) {
        if (dxPx * dxPx + dyPx * dyPx < 4f) return
        player.yawDeg = Math.toDegrees(kotlin.math.atan2((-dxPx).toDouble(), (-dyPx).toDouble())).toFloat()
        if (kotlin.math.abs(dxPx) > 1.5f) facingRight = dxPx > 0f
    }

    fun jump() {
        if (isGrounded && player.stamina >= 8f) {
            verticalVel = 7.6f
            isGrounded = false
            player.stamina = (player.stamina - 8f).coerceAtLeast(0f)
            streamAudio.playSfx(RealSfx.FOOTSTEP_STONE, 1.15f)
        }
    }

    fun toggleCameraMode() {
        player.cameraMode = if (player.cameraModeEnum() == CameraMode.FIRST_PERSON)
            CameraMode.THIRD_PERSON.name else CameraMode.FIRST_PERSON.name
        streamAudio.playSfx(RealSfx.PARCHMENT_OPEN)
        pushHudSnapshot()
    }

    fun setBlocking(blocking: Boolean) { isBlocking = blocking }

    fun dodge() {
        if (player.stamina < 18f || dodgeTimer > 0f) return
        player.stamina -= 18f
        dodgeTimer = 0.26f
        streamAudio.playSfx(RealSfx.FOOTSTEP_STONE, 1.25f)
        triggerHaptic(22L)
    }

    fun interactOrHarvest() {
        val nearDistrict = _hud.value.nearbyDistrict
        if (nearDistrict != null) {
            openActiveDistrict(nearDistrict)
            return
        }
        val nearNpc = _hud.value.nearbyNpc
        if (nearNpc != null) {
            streamAudio.playSfx(RealSfx.PARCHMENT_OPEN)
            val line = nearNpc.dialogueLine.ifEmpty { "Salam, pengelana!" }
            showToast("${nearNpc.displayName}: \"$line\"")
            addFloatingText("...", nearNpc.x, nearNpc.y, nearNpc.z, 0xFFF6EBD3.toInt())
            return
        }
        val prop = _hud.value.nearInteractProp ?: return
        val resId = prop.resourceTemplateId ?: return
        val lang = _settings.value.language
        val isId = lang == AppLanguage.ID
        val reqTool = HarvestingSystem.requiredToolFor(prop.type)
        val tier = HarvestingSystem.bestToolTier(player, reqTool)

        // Logical tool gating: cannot rip down giant trees or mine solid boulders bare-handed!
        if (tier <= 0) {
            val toolName = reqTool.label(lang)
            val msg = if (isId) {
                "Butuh $toolName! Buat di Racik (2 Kayu Kering + 2 Batu) atau beli 20g di Pandai Besi."
            } else {
                "Requires $toolName! Craft it (2 Drywood + 2 Stone) or buy for 20g at Blacksmith."
            }
            showToast(msg)
            addFloatingText(if (isId) "BUTUH ${toolName.uppercase()}!" else "NEED ${toolName.uppercase()}!", prop.x, prop.y, prop.z, 0xFFE34F4F.toInt())
            streamAudio.playSfx(RealSfx.SHIELD_BLOCK, 0.85f)
            triggerHaptic(32L)
            return
        }

        // Multi-hit realistic felling/mining for trees & boulders/ores
        val hitsNeeded = HarvestingSystem.hitsRequired(prop.type, tier)
        if (hitsNeeded > 1) {
            if (player.stamina < 6f) {
                showToast(if (isId) "Stamina habis! Tunggu sebentar." else "Low stamina!")
                return
            }
            player.stamina = (player.stamina - 6f).coerceAtLeast(0f)
            swingAnim = 0.85f
            val curHits = (propHitProgress[prop.id] ?: 0) + 1
            if (curHits < hitsNeeded) {
                propHitProgress[prop.id] = curHits
                val verb = when (reqTool) {
                    HarvestToolKind.AXE -> if (isId) "Tebang" else "Chop"
                    HarvestToolKind.PICKAXE -> if (isId) "Tambang" else "Mine"
                    else -> if (isId) "Ambil" else "Hit"
                }
                addFloatingText("$verb $curHits/$hitsNeeded", prop.x, prop.y, prop.z, 0xFFF3CE74.toInt())
                streamAudio.playSfx(RealSfx.SWORD_SLASH, if (reqTool == HarvestToolKind.PICKAXE) 1.35f else 0.78f)
                triggerHaptic(22L)
                if (!_settings.value.reducedMotion) screenShake = 0.22f
                pushHudSnapshot()
                return
            }
            propHitProgress.remove(prop.id)
        }

        val rarity = ItemRarity.fromTemplateId(resId)
        val qty = HarvestingSystem.yieldFor(prop.type, tier, rarity.bonusYield)
        val coord = worldGenerator.worldToChunk(prop.x, prop.z)
        streaming.markPropHarvested(coord, prop.id)
        player.addItem(resId, qty)
        player.skillXp["ecology"] = (player.skillXp["ecology"] ?: 0) + 15 + rarity.bonusYield * 5
        val reg = streaming.getOrCreateRegion(coord)
        streaming.regionStates[coord] = reg.copy(floraBiomass = (reg.floraBiomass - 4f).coerceAtLeast(2f))
        QuestSystem.advanceQuest(quests, "q_harvest", 1, player)
        streamAudio.playSfx(RealSfx.HARVEST)
        val itemLabel = GameCatalog.itemName(resId, lang)
        addFloatingText("+$qty $itemLabel", prop.x, prop.y, prop.z, rarity.borderColorArgb)
        pushLootGain(resId, itemLabel, qty)
        triggerHaptic(34L)
        if (!tutorialCompleted && tutorialStep == TutorialStep.HARVEST) {
            advanceTutorialTo(TutorialStep.EQUIP_GEAR)
        }
        pushHudSnapshot()
    }

    fun attack() {
        if (player.stamina < 8f) return
        player.stamina -= 8f
        swingAnim = 1.0f
        val (reach, sfx, pitch) = when (player.heroClassId) {
            "warrior" -> Triple(5.1f, RealSfx.SWORD_SLASH, 0.95f)
            "ranger" -> Triple(8.8f, RealSfx.SWORD_SLASH, 1.45f)
            else -> Triple(9.2f, RealSfx.SPELL_CAST, 1.18f)
        }
        streamAudio.playSfx(sfx, pitch)
        val dmg = CombatAndAiSystem.playerAttackDamage(player) * when (player.heroClassId) {
            "warrior" -> 1.12f
            "ranger" -> 0.98f
            else -> 1.02f
        }
        val hits = CombatAndAiSystem.tryHitCreatures(player, creatures, reach, dmg, quests)
        val banditHits = tryHitHostileNpcs(reach, dmg)
        val totalHits = hits.size + banditHits
        if (totalHits > 0) {
            triggerHaptic(45L)
            if (!_settings.value.reducedMotion) screenShake = 0.45f
            for (h in hits) {
                addFloatingText("-${dmg.toInt()}", h.x, h.y, h.z, 0xFFFFD86E.toInt())
                if (h.aiState == CreatureAiState.DEAD && h.speciesId.startsWith("boss_")) {
                    onBossDefeated(h)
                }
            }
            showToast("Hit $totalHits · -${dmg.toInt()} HP")
        }
        pushHudSnapshot()
    }

    fun castActiveSpell() {
        if (spellCooldown > 0f) return
        val spell = _hud.value.activeSpell
        val coord = worldGenerator.worldToChunk(player.x, player.z)
        val reg = streaming.getOrCreateRegion(coord)
        val outcome = MagicSystem.castSpell(player, spell, reg) { mutated ->
            streaming.regionStates[coord] = mutated
        }
        if (!outcome.success) {
            showToast("Essence low")
            return
        }
        spellCooldown = spell.cooldownSec
        streamAudio.playSfx(RealSfx.SPELL_CAST)
        triggerHaptic(35L)
        val rad = Math.toRadians(player.yawDeg.toDouble())
        castBurstPos = Triple(player.x - sin(rad).toFloat() * 3.5f, player.y, player.z - cos(rad).toFloat() * 3.5f)
        castBurstAlpha = 1.0f
        if (spell == SpellId.ARCANE_BOLT || spell == SpellId.LEY_SURGE) {
            val hits = CombatAndAiSystem.tryHitCreatures(player, creatures, 11.5f, outcome.damage, quests)
            tryHitHostileNpcs(11.5f, outcome.damage)
            for (h in hits) {
                addFloatingText("-${outcome.damage.toInt()} ✨", h.x, h.y, h.z, 0xFF63D4DB.toInt())
                if (h.aiState == CreatureAiState.DEAD && h.speciesId.startsWith("boss_")) {
                    onBossDefeated(h)
                }
            }
        }
        QuestSystem.advanceQuest(quests, "q_magic", 1, player)
        if (outcome.overload) showToast("Arcane Overload!")
        pushHudSnapshot()
    }

    fun cycleSpell() {
        val entries = SpellId.entries
        val next = entries[(entries.indexOf(_hud.value.activeSpell) + 1) % entries.size]
        player.activeSpellId = next.id
        streamAudio.playSfx(RealSfx.PARCHMENT_OPEN)
        pushHudSnapshot()
    }

    fun toggleBuildMode() {
        streamAudio.playSfx(RealSfx.PARCHMENT_OPEN)
        _hud.update { it.copy(buildMode = !it.buildMode, openTab = null, activeDistrict = null) }
    }

    fun selectStructure(type: StructureType) {
        streamAudio.playSfx(RealSfx.PARCHMENT_OPEN)
        _hud.update { it.copy(selectedStructure = type, buildMode = true, openTab = null, activeDistrict = null) }
    }

    fun placeSelectedStructure() {
        val type = _hud.value.selectedStructure
        val yawRad = Math.toRadians(player.yawDeg.toDouble())
        val px = player.x - sin(yawRad).toFloat() * 4.2f
        val pz = player.z - cos(yawRad).toFloat() * 4.2f
        val py = worldGenerator.sampleHeightFast(px, pz)
        val placed = BuildingSystem.placePiece(type, player, px, py, pz, player.yawDeg, structures, quests)
        if (placed != null) {
            streamAudio.playSfx(RealSfx.BUILD_WOOD)
            addFloatingText("+${type.id.replace('_', ' ')}", px, py, pz, 0xFFE4BD62.toInt())
            triggerHaptic(40L)
            showToast("Placed ${type.id.replace('_', ' ')}")
            pushHudSnapshot()
        } else {
            showToast(strings().buildInvalid)
        }
    }

    fun useOrEquipItem(templateId: String) {
        val tmpl = GameCatalog.items[templateId] ?: return
        when (tmpl.category) {
            ItemCategory.FOOD, ItemCategory.DRINK, ItemCategory.POTION -> {
                if (player.consumeItem(templateId, 1)) {
                    player.hunger = (player.hunger + tmpl.nutrition).coerceAtMost(100f)
                    player.hydration = (player.hydration + tmpl.hydration).coerceAtMost(100f)
                    player.health = (player.health + tmpl.heal).coerceAtMost(player.maxHealth)
                    player.essence = (player.essence + tmpl.essenceRestore).coerceAtMost(player.maxEssence)
                    if (tmpl.heal > 0f) addFloatingText("+${tmpl.heal.toInt()} HP", player.x, player.y, player.z, 0xFF42C77A.toInt())
                    streamAudio.playSfx(RealSfx.HARVEST)
                }
            }
            ItemCategory.WEAPON -> {
                player.equippedWeaponId = templateId
                streamAudio.playSfx(RealSfx.SWORD_SLASH, 1.2f)
                if (!tutorialCompleted && tutorialStep == TutorialStep.EQUIP_GEAR) advanceTutorialTo(TutorialStep.CRAFT_ITEM)
            }
            ItemCategory.ARMOR -> {
                player.equippedArmorId = templateId
                streamAudio.playSfx(RealSfx.SHIELD_BLOCK, 1.15f)
                if (!tutorialCompleted && tutorialStep == TutorialStep.EQUIP_GEAR) advanceTutorialTo(TutorialStep.CRAFT_ITEM)
            }
            else -> Unit
        }
        pushHudSnapshot()
    }

    fun unequipWeapon() {
        if (player.equippedWeaponId != null) {
            player.equippedWeaponId = null
            streamAudio.playSfx(RealSfx.PARCHMENT_OPEN)
            pushHudSnapshot()
        }
    }

    fun unequipArmor() {
        if (player.equippedArmorId != null) {
            player.equippedArmorId = null
            streamAudio.playSfx(RealSfx.PARCHMENT_OPEN)
            pushHudSnapshot()
        }
    }

    fun skipTutorial() {
        tutorialCompleted = true
        tutorialStep = TutorialStep.DONE
        streamAudio.playSfx(RealSfx.PARCHMENT_OPEN)
        saveCurrentWorld(silent = true)
        pushHudSnapshot()
    }

    private fun advanceTutorialTo(next: TutorialStep) {
        if (tutorialCompleted || next.index <= tutorialStep.index) return
        tutorialStep = next
        if (next == TutorialStep.DONE) {
            tutorialCompleted = true
            player.coins += 25
            streamAudio.playSfx(RealSfx.LEVEL_UP)
            showToast(if (_settings.value.language == AppLanguage.ID) "Tutorial selesai! +25g bonus" else "Tutorial complete! +25g bonus")
            saveCurrentWorld(silent = true)
        } else {
            streamAudio.playSfx(RealSfx.QUEST_COMPLETE)
        }
    }

    private fun computeHeroDefense(): Int {
        val armor = player.equippedArmorId?.let { GameCatalog.items[it] } ?: return 0
        return (armor.properties.computedThermalProtection() * 0.85f + armor.properties.hardness * 8f).toInt().coerceAtLeast(1)
    }

    fun craftRecipe(recipeId: String) {
        val recipe = GameCatalog.recipes.firstOrNull { it.id == recipeId } ?: return
        val res = CraftingSystem.craftRecipe(player, recipe, _hud.value.nearWorkbench, _hud.value.nearAltar)
        if (res.success) {
            streamAudio.playSfx(RealSfx.FORGE_HAMMER)
            val name = GameCatalog.itemName(recipe.resultTemplateId, _settings.value.language)
            showToast("+${recipe.resultCount} $name")
            pushLootGain(recipe.resultTemplateId, name, recipe.resultCount)
            if (!tutorialCompleted && tutorialStep == TutorialStep.CRAFT_ITEM) advanceTutorialTo(TutorialStep.ENTER_KINGDOM)
        } else {
            showToast(strings().buildInvalid)
        }
        pushHudSnapshot()
    }

    fun craftExperiment(matA: String, matB: String) {
        val res = CraftingSystem.experimentBlend(player, matA, matB)
        if (res.success && res.item != null) {
            streamAudio.playSfx(RealSfx.SPELL_CAST)
            val name = GameCatalog.itemName(res.item.templateId, _settings.value.language)
            showToast("Synthesized $name")
            pushLootGain(res.item.templateId, name, 1)
            if (!tutorialCompleted && tutorialStep == TutorialStep.CRAFT_ITEM) advanceTutorialTo(TutorialStep.ENTER_KINGDOM)
        } else {
            showToast(strings().buildInvalid)
        }
        pushHudSnapshot()
    }

    fun buyCommodity(settlementId: String, templateId: String) {
        val s = settlements.firstOrNull { it.id == settlementId } ?: return
        if (EconomySystem.buyFromSettlement(player, s, templateId, 1)) {
            QuestSystem.advanceQuest(quests, "q_trade", 1, player)
            streamAudio.playSfx(RealSfx.COIN_TRADE)
            val boughtName = GameCatalog.itemName(templateId, _settings.value.language)
            addFloatingText("+1 $boughtName", player.x, player.y, player.z, 0xFFF3CE74.toInt())
            pushLootGain(templateId, boughtName, 1)
            pushHudSnapshot()
        }
    }

    fun sellCommodity(settlementId: String, templateId: String) {
        val s = settlements.firstOrNull { it.id == settlementId } ?: return
        if (EconomySystem.sellToSettlement(player, s, templateId, 1)) {
            QuestSystem.advanceQuest(quests, "q_trade", 1, player)
            streamAudio.playSfx(RealSfx.COIN_TRADE)
            addFloatingText("+Gold", player.x, player.y, player.z, 0xFFF3CE74.toInt())
            pushHudSnapshot()
        }
    }

    // === Living Kingdom Districts, Companions, Forge, Tavern, Vault & Boss Encounters ===

    fun openActiveDistrict(spot: KingdomDistrictSpot? = _hud.value.nearbyDistrict) {
        if (spot == null) return
        resetTransientInputs()
        streamAudio.playSfx(RealSfx.PARCHMENT_OPEN)
        _hud.update { it.copy(activeDistrict = spot, openTab = null, isPaused = false) }
    }

    fun closeActiveDistrict() {
        streamAudio.playSfx(RealSfx.PARCHMENT_OPEN)
        _hud.update { it.copy(activeDistrict = null) }
    }

    fun recruitCompanion(name: String, role: String, costCoins: Int) {
        if (companions.size >= 3) {
            showToast(if (_settings.value.language == AppLanguage.ID) "Batas maksimal 3 pengawal!" else "Max 3 companions!")
            return
        }
        if (player.coins < costCoins) {
            showToast(if (_settings.value.language == AppLanguage.ID) "Koin emas tidak cukup!" else "Not enough gold!")
            return
        }
        player.coins -= costCoins
        val sprite = if (role == "guard") "npc_royal_guard" else "enemy_bandit"
        val dmg = if (role == "guard") 20f else 25f
        val maxHp = if (role == "guard") 160f else 115f
        companions.add(
            CompanionState(
                id = "comp_${UUID.randomUUID().toString().take(6)}",
                name = name,
                role = role,
                spriteName = sprite,
                x = player.x - 2.4f,
                y = player.y,
                z = player.z + 1.5f,
                hp = maxHp,
                maxHp = maxHp,
                damage = dmg
            )
        )
        streamAudio.playSfx(RealSfx.QUEST_COMPLETE)
        addFloatingText("+$name", player.x, player.y, player.z, 0xFFE4BD62.toInt())
        showToast(if (_settings.value.language == AppLanguage.ID) "$name bergabung!" else "$name joined your party!")
        pushHudSnapshot()
    }

    fun restAtTavern(costCoins: Int = 15) {
        if (player.coins < costCoins) {
            showToast(if (_settings.value.language == AppLanguage.ID) "Koin tidak cukup untuk menginap." else "Not enough gold to rest.")
            return
        }
        player.coins -= costCoins
        player.health = player.maxHealth
        player.stamina = player.maxStamina
        player.hunger = 100f
        player.hydration = 100f
        player.essence = player.maxEssence
        player.bodyTempC = 36.8f
        companions.forEach { it.hp = it.maxHp }
        climate = climate.copy(timeOfDay = 0.28f, dayNumber = climate.dayNumber + 1)
        streamAudio.playSfx(RealSfx.LEVEL_UP)
        addFloatingText("RESTED +HP", player.x, player.y, player.z, 0xFF42C77A.toInt())
        showToast(if (_settings.value.language == AppLanguage.ID) "Pulih penuh hingga fajar!" else "Fully restored until dawn!")
        pushHudSnapshot()
    }

    fun forgeUpgradeWeapon(costCoins: Int = 45, costOre: Int = 1) {
        val weaponId = player.equippedWeaponId ?: player.inventory.firstOrNull { GameCatalog.items[it.templateId]?.category == ItemCategory.WEAPON }?.templateId
        if (weaponId == null || player.coins < costCoins || player.itemCount("iron_ore") < costOre) {
            showToast(if (_settings.value.language == AppLanguage.ID) "Butuh senjata, $costOre Bijih Besi & ${costCoins}g" else "Need weapon, $costOre Iron Ore & ${costCoins}g")
            return
        }
        player.coins -= costCoins
        player.consumeItem("iron_ore", costOre)
        val idx = player.inventory.indexOfFirst { it.templateId == weaponId }
        if (idx >= 0) {
            val w = player.inventory[idx]
            player.inventory[idx] = w.copy(bonusDamage = w.bonusDamage + 6f, durability = w.maxDurability)
            streamAudio.playSfx(RealSfx.FORGE_HAMMER)
            addFloatingText("+6 DMG", player.x, player.y, player.z, 0xFFF3CE74.toInt())
            showToast(if (_settings.value.language == AppLanguage.ID) "Senjata ditempa +6 Damage!" else "Weapon forged +6 Damage!")
        }
        pushHudSnapshot()
    }

    fun forgeRepairAll(costCoins: Int = 20) {
        if (player.coins < costCoins) {
            showToast(if (_settings.value.language == AppLanguage.ID) "Koin emas tidak cukup!" else "Not enough gold!")
            return
        }
        player.coins -= costCoins
        for (i in player.inventory.indices) {
            val it = player.inventory[i]
            player.inventory[i] = it.copy(durability = it.maxDurability)
        }
        streamAudio.playSfx(RealSfx.FORGE_HAMMER)
        showToast(if (_settings.value.language == AppLanguage.ID) "Semua perlengkapan diperbaiki!" else "All gear repaired!")
        pushHudSnapshot()
    }

    fun apothecaryHealCure(costCoins: Int = 22) {
        if (player.coins < costCoins) {
            showToast(if (_settings.value.language == AppLanguage.ID) "Koin tidak cukup!" else "Not enough gold!")
            return
        }
        player.coins -= costCoins
        player.health = player.maxHealth
        player.essence = player.maxEssence
        player.activeStatusEffects.clear()
        streamAudio.playSfx(RealSfx.SPELL_CAST)
        addFloatingText("PURIFIED", player.x, player.y, player.z, 0xFF63D4DB.toInt())
        showToast(if (_settings.value.language == AppLanguage.ID) "Luka & kutukan sembuh!" else "Wounds & ailments purified!")
        pushHudSnapshot()
    }

    fun claimRoyalCharter(costCoins: Int = 180, kingdomTitle: String) {
        if (hasRoyalCharter) return
        if (player.coins < costCoins) {
            showToast(if (_settings.value.language == AppLanguage.ID) "Butuh ${costCoins}g untuk Piagam!" else "Need ${costCoins}g for Royal Charter!")
            return
        }
        player.coins -= costCoins
        hasRoyalCharter = true
        playerKingdomName = kingdomTitle.trim().ifEmpty { "Kerajaan ${worldMeta?.name ?: "Baru"}" }
        player.addItem("royal_charter", 1)
        streamAudio.playSfx(RealSfx.LEVEL_UP)
        addFloatingText("ROYAL CHARTER!", player.x, player.y, player.z, 0xFFF3CE74.toInt())
        showToast(if (_settings.value.language == AppLanguage.ID) "Piagam diterima! Anda kini Bangsawan." else "Royal Charter granted!")
        pushHudSnapshot()
    }

    fun depositToRoyalVault(templateId: String) {
        if (!player.consumeItem(templateId, 1)) return
        val cur = storageChestItems["royal_vault"].orEmpty().toMutableList()
        val idx = cur.indexOfFirst { it.templateId == templateId }
        if (idx >= 0) cur[idx] = cur[idx].copy(quantity = cur[idx].quantity + 1) else cur.add(ItemInstance(templateId, 1))
        storageChestItems["royal_vault"] = cur
        streamAudio.playSfx(RealSfx.COIN_TRADE)
        pushHudSnapshot()
    }

    fun withdrawFromRoyalVault(templateId: String) {
        val cur = storageChestItems["royal_vault"].orEmpty().toMutableList()
        val idx = cur.indexOfFirst { it.templateId == templateId }
        if (idx < 0) return
        val entry = cur[idx]
        if (entry.quantity <= 1) cur.removeAt(idx) else cur[idx] = entry.copy(quantity = entry.quantity - 1)
        storageChestItems["royal_vault"] = cur
        player.addItem(templateId, 1)
        streamAudio.playSfx(RealSfx.COIN_TRADE)
        pushHudSnapshot()
    }

    fun challengeSanctumBoss(spot: KingdomDistrictSpot) {
        val site = kingdomSites.firstOrNull { it.id == spot.siteId } ?: return
        val bossId = site.bossSpeciesId ?: return
        if (bossId in defeatedBossIds) {
            showToast(if (_settings.value.language == AppLanguage.ID) "Bos ini sudah ditaklukkan!" else "This boss is already vanquished!")
            return
        }
        val existing = creatures.firstOrNull { it.id == "boss_${site.id}" && it.aiState != CreatureAiState.DEAD }
        if (existing == null) {
            val sp = GameCatalog.species[bossId] ?: return
            val bx = site.centerX
            val bz = site.centerZ + 1.5f
            val by = worldGenerator.sampleHeightFast(bx, bz)
            creatures.add(CreatureEntity("boss_${site.id}", bossId, bx, by, bz, hp = sp.maxHp, maxHp = sp.maxHp, aiState = CreatureAiState.ALERT))
            streamAudio.playSfx(RealSfx.BOSS_ROAR)
            addFloatingText("⚔ ${site.bossTitle ?: "BOSS"}!", bx, by, bz, 0xFFE34F4F.toInt())
            showToast("${site.bossTitle ?: "BOSS"} bangkit!")
            if (!_settings.value.reducedMotion) screenShake = 0.9f
        }
        _hud.update { it.copy(activeDistrict = null) }
        streamAudio.updateSceneContext(true, site.biome, climate.weather(), site, true)
        pushHudSnapshot()
    }

    private fun onBossDefeated(boss: CreatureEntity) {
        defeatedBossIds.add(boss.speciesId)
        player.coins += 220
        player.addItem("royal_charter", 1)
        QuestSystem.advanceQuest(quests, "q_boss", 1, player)
        streamAudio.playSfx(RealSfx.LEVEL_UP)
        addFloatingText("VICTORY +220g!", boss.x, boss.y, boss.z, 0xFFF3CE74.toInt())
        pushLootGain("royal_charter", GameCatalog.itemName("royal_charter", _settings.value.language), 1)
        showToast(if (_settings.value.language == AppLanguage.ID) "Bos ditaklukkan! +220g & Relik" else "Boss vanquished! +220g & Relic")
        saveCurrentWorld(silent = true)
    }

    private fun tryHitHostileNpcs(range: Float, damage: Float): Int {
        var count = 0
        for (npc in ambientNpcs) {
            if (!npc.alive || npc.isFriendly) continue
            val d = dist2d(npc.x, npc.z, player.x, player.z)
            if (d > range) continue
            npc.hp = (npc.hp - damage).coerceAtLeast(0f)
            npc.hitFlash = 0.25f
            count++
            addFloatingText("-${damage.toInt()}", npc.x, npc.y, npc.z, 0xFFFFD86E.toInt())
            if (npc.hp <= 0f) {
                npc.alive = false
                player.coins += 35
                player.addItem("iron_ore", 1)
                pushLootGain("iron_ore", GameCatalog.itemName("iron_ore", _settings.value.language), 1)
                addFloatingText("+35g", npc.x, npc.y, npc.z, 0xFFF3CE74.toInt())
                streamAudio.playSfx(RealSfx.COIN_TRADE)
            }
        }
        return count
    }

    private fun tickAmbientNpcs(dt: Float, difficulty: SurvivalDifficulty, visibleProps: List<WorldProp>) {
        for (npc in ambientNpcs) {
            if (!npc.alive) continue
            if (npc.hitFlash > 0f) npc.hitFlash = (npc.hitFlash - dt).coerceAtLeast(0f)
            if (npc.attackCooldown > 0f) npc.attackCooldown = (npc.attackCooldown - dt).coerceAtLeast(0f)
            val distToPlayer = dist2d(npc.x, npc.z, player.x, player.z)

            if (!npc.isFriendly) {
                // Genuine hostile bandit / cultist AI: chase around obstacles & attack player!
                if (distToPlayer < 22f) {
                    val dx = player.x - npc.x
                    val dz = player.z - npc.z
                    npc.facingRight = dx >= 0f
                    if (distToPlayer > 2.7f) {
                        val d = distToPlayer.coerceAtLeast(0.01f)
                        val res = collisionSolver.resolveMove(
                            npc.x, npc.z, npc.x + (dx / d) * 4.2f * dt, npc.z + (dz / d) * 4.2f * dt,
                            0.62f, visibleProps, structures, { x, z -> worldGenerator.sampleHeightFast(x, z) }, true
                        )
                        npc.x = res.first; npc.z = res.second
                    } else if (npc.attackCooldown <= 0f) {
                        npc.attackCooldown = 1.55f
                        if (dodgeTimer <= 0f) {
                            val rawDmg = 13f * difficulty.enemyDamageMult
                            val reduced = (rawDmg - computeHeroDefense() * 0.45f).coerceAtLeast(3f) * (if (isBlocking) 0.35f else 1f)
                            player.health = (player.health - reduced).coerceAtLeast(0f)
                            streamAudio.playSfx(RealSfx.SHIELD_BLOCK)
                            addFloatingText(if (isBlocking) "BLOCK!" else "-${reduced.toInt()}", player.x, player.y, player.z, if (isBlocking) 0xFF63D4DB.toInt() else 0xFFE34F4F.toInt())
                            if (!_settings.value.reducedMotion) screenShake = 0.4f
                        }
                    }
                } else {
                    npc.phase += dt * 0.55f
                    val tx = npc.homeX + cos(npc.phase) * npc.patrolRadius
                    val tz = npc.homeZ + sin(npc.phase * 0.85f) * npc.patrolRadius * 0.7f
                    val res = collisionSolver.resolveMove(
                        npc.x, npc.z, tx, tz, 0.6f, visibleProps, structures,
                        { x, z -> worldGenerator.sampleHeightFast(x, z) }, true
                    )
                    npc.facingRight = res.first >= npc.x
                    npc.x = res.first; npc.z = res.second
                }
            } else if (npc.isStationary) {
                npc.phase += dt * 0.8f
                if (distToPlayer < 10f) npc.facingRight = player.x >= npc.x
            } else if (distToPlayer < 64f) {
                npc.phase += dt * 0.52f
                val tx = npc.homeX + cos(npc.phase) * npc.patrolRadius
                val tz = npc.homeZ + sin(npc.phase * 0.82f) * npc.patrolRadius * 0.75f
                val res = collisionSolver.resolveMove(
                    npc.x, npc.z, tx, tz, 0.6f, visibleProps, structures,
                    { x, z -> worldGenerator.sampleHeightFast(x, z) }, true
                )
                if (kotlin.math.abs(res.first - npc.x) > 0.002f) npc.facingRight = res.first >= npc.x
                npc.x = res.first; npc.z = res.second
            }
            npc.y = worldGenerator.sampleHeightFast(npc.x, npc.z)
        }
    }

    private fun tickCompanions(dt: Float, visibleProps: List<WorldProp>) {
        for ((i, comp) in companions.withIndex()) {
            if (comp.hp <= 0f) continue
            if (comp.hitFlash > 0f) comp.hitFlash = (comp.hitFlash - dt).coerceAtLeast(0f)
            if (comp.attackCooldown > 0f) comp.attackCooldown = (comp.attackCooldown - dt).coerceAtLeast(0f)

            val nearestHostile = creatures.firstOrNull {
                it.aiState != CreatureAiState.DEAD &&
                    GameCatalog.species[it.speciesId]?.hostile == true &&
                    dist2d(it.x, it.z, player.x, player.z) < 16f
            }
            val nearestBandit = if (nearestHostile == null) ambientNpcs.firstOrNull {
                !it.isFriendly && it.alive && dist2d(it.x, it.z, player.x, player.z) < 16f
            } else null

            if (nearestHostile != null) {
                val dx = nearestHostile.x - comp.x
                val dz = nearestHostile.z - comp.z
                val d = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
                if (d > 2.4f) {
                    val res = collisionSolver.resolveMove(
                        comp.x, comp.z, comp.x + (dx / d) * 6.0f * dt, comp.z + (dz / d) * 6.0f * dt,
                        0.6f, visibleProps, structures, { x, z -> worldGenerator.sampleHeightFast(x, z) }, true
                    )
                    comp.x = res.first; comp.z = res.second
                    comp.facingRight = dx >= 0f
                } else if (comp.attackCooldown <= 0f) {
                    comp.attackCooldown = 1.15f
                    nearestHostile.hp = (nearestHostile.hp - comp.damage).coerceAtLeast(0f)
                    nearestHostile.hitFlash = 0.25f
                    addFloatingText("-${comp.damage.toInt()}", nearestHostile.x, nearestHostile.y, nearestHostile.z, 0xFF7AD6EB.toInt())
                    if (nearestHostile.hp <= 0f) {
                        nearestHostile.aiState = CreatureAiState.DEAD
                        player.coins += 12
                        if (nearestHostile.speciesId.startsWith("boss_")) onBossDefeated(nearestHostile)
                    }
                }
            } else if (nearestBandit != null) {
                val dx = nearestBandit.x - comp.x
                val dz = nearestBandit.z - comp.z
                val d = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
                if (d > 2.4f) {
                    val res = collisionSolver.resolveMove(
                        comp.x, comp.z, comp.x + (dx / d) * 6.0f * dt, comp.z + (dz / d) * 6.0f * dt,
                        0.6f, visibleProps, structures, { x, z -> worldGenerator.sampleHeightFast(x, z) }, true
                    )
                    comp.x = res.first; comp.z = res.second
                    comp.facingRight = dx >= 0f
                } else if (comp.attackCooldown <= 0f) {
                    comp.attackCooldown = 1.15f
                    nearestBandit.hp = (nearestBandit.hp - comp.damage).coerceAtLeast(0f)
                    nearestBandit.hitFlash = 0.25f
                    addFloatingText("-${comp.damage.toInt()}", nearestBandit.x, nearestBandit.y, nearestBandit.z, 0xFF7AD6EB.toInt())
                    if (nearestBandit.hp <= 0f) {
                        nearestBandit.alive = false
                        player.coins += 30
                    }
                }
            } else {
                // Follow neatly in formation behind hero with solid collision
                val angle = i * 2.1f + 2.4f
                val targetX = player.x + cos(angle) * 3.1f
                val targetZ = player.z + sin(angle) * 2.5f
                val dx = targetX - comp.x
                val dz = targetZ - comp.z
                val d = sqrt(dx * dx + dz * dz)
                if (d > 1.2f) {
                    val spd = if (d > 8f) 9.5f else 5.8f
                    val res = collisionSolver.resolveMove(
                        comp.x, comp.z, comp.x + (dx / d) * spd * dt, comp.z + (dz / d) * spd * dt,
                        0.6f, visibleProps, structures, { x, z -> worldGenerator.sampleHeightFast(x, z) }, true
                    )
                    comp.x = res.first; comp.z = res.second
                    comp.facingRight = dx >= 0f
                }
                comp.hp = (comp.hp + 1.2f * dt).coerceAtMost(comp.maxHp)
            }
            comp.y = worldGenerator.sampleHeightFast(comp.x, comp.z)
        }
    }

    private fun addFloatingText(text: String, x: Float, y: Float, z: Float, colorArgb: Int) {
        if (floatingTexts.size > 16) floatingTexts.removeAt(0)
        floatingTexts.add(FloatingTextEvent(nextFloatTextId++, text, x, y, z, colorArgb))
    }

    private fun pushLootGain(templateId: String, itemName: String, qty: Int) {
        val entry = LootGainEvent(nextLootId++, templateId, itemName, qty)
        _hud.update { it.copy(recentLoot = (it.recentLoot + entry).takeLast(3)) }
        viewModelScope.launch {
            delay(2600)
            _hud.update { it.copy(recentLoot = it.recentLoot.filterNot { e -> e.id == entry.id }) }
        }
    }

    fun openTab(tab: InGameTab?) {
        streamAudio.playSfx(RealSfx.PARCHMENT_OPEN)
        if (tab != null) resetTransientInputs()
        _hud.update { it.copy(openTab = tab, isPaused = false, activeDistrict = null) }
    }

    fun togglePause() {
        val nextPause = !_hud.value.isPaused
        if (nextPause) resetTransientInputs()
        _hud.update { it.copy(isPaused = nextPause, openTab = null, activeDistrict = null) }
        if (nextPause) saveCurrentWorld(silent = true)
    }

    fun respawnPlayer() {
        val sx = KingdomGenerator.AETHELGARD_SPAWN_X
        val sz = KingdomGenerator.AETHELGARD_SPAWN_Z
        val y = worldGenerator.sampleHeightFast(sx, sz).coerceAtLeast(WorldGenerator.WATER_LEVEL + 0.6f)
        player.x = sx; player.y = y; player.z = sz
        box2dWorld.teleportHero(sx, sz)
        box2dSyncTimer = 0.25f
        player.health = player.maxHealth
        player.hunger = 85f; player.hydration = 85f
        player.bodyTempC = 36.8f
        companions.forEach { it.x = player.x - 2f; it.z = player.z + 1.5f; it.hp = it.maxHp }
        resetTransientInputs()
        _hud.update { it.copy(isDefeated = false) }
        pushHudSnapshot()
    }

    fun saveCurrentWorld(silent: Boolean = false) {
        val meta = worldMeta ?: return
        val updatedMeta = meta.copy(
            discoveredBiomesCount = player.discoveredBiomes.size,
            dayNumber = climate.dayNumber,
            playTimeSeconds = playTimeSeconds
        )
        worldMeta = updatedMeta
        viewModelScope.launch {
            val payload = WorldSavePayload(
                metadata = updatedMeta,
                climate = climate,
                player = player,
                regions = streaming.snapshotRegions(),
                settlements = settlements.toList(),
                structures = structures.toList(),
                quests = quests.toList(),
                creatures = creatures.toList(),
                storageChestItems = storageChestItems.toMap(),
                lastEventLog = eventLog.toList(),
                companions = companions.toList(),
                defeatedBossIds = defeatedBossIds.toList(),
                hasRoyalCharter = hasRoyalCharter,
                playerKingdomName = playerKingdomName,
                tutorialStep = tutorialStep.index,
                tutorialCompleted = tutorialCompleted
            )
            saveRepo.saveWorld(payload).onSuccess { sha ->
                lastLoadedSha = sha
                _hud.update { it.copy(lastSha256 = sha, totalWorldBytes = saveRepo.totalWorldDataBytes()) }
                if (!silent) {
                    streamAudio.playSfx(RealSfx.QUEST_COMPLETE)
                    showToast(strings().savedToast)
                }
            }.onFailure { err ->
                val isEncError = err is com.example.persistence.saves.SaveEncryptionException
                if (!silent || isEncError) {
                    showToast("${strings().saveErrorToast}${err.message}")
                }
            }
        }
    }

    fun quitToMenu() {
        resetTransientInputs()
        saveCurrentWorld(silent = true)
        streamAudio.updateSceneContext(false, BiomeType.TEMPERATE_FOREST, climate.weather(), null, false)
        gameLoopJob?.cancel()
        _screen.value = AppScreen.MAIN_MENU
    }

    fun deleteWorld(worldId: String) {
        viewModelScope.launch { saveRepo.deleteWorld(worldId) }
    }

    fun exportWorldToStream(worldId: String, stream: OutputStream) {
        viewModelScope.launch {
            saveRepo.exportToStream(worldId, stream)
                .onSuccess { showToast("Exported (SHA-256 verified)") }
                .onFailure { showToast("Export failed: ${it.message}") }
        }
    }

    fun importWorldFromStream(stream: InputStream) {
        viewModelScope.launch {
            saveRepo.importFromStream(stream)
                .onSuccess { showToast("Imported: ${it.metadata.name}") }
                .onFailure { showToast("Import failed: ${it.message}") }
        }
    }

    fun clearToast() {
        _hud.update { it.copy(toastMessage = null) }
    }

    private fun showToast(msg: String) {
        _hud.update { it.copy(toastMessage = msg) }
        viewModelScope.launch {
            delay(2800)
            _hud.update { if (it.toastMessage == msg) it.copy(toastMessage = null) else it }
        }
    }

    private fun triggerHaptic(ms: Long) {
        if (!_settings.value.hapticsEnabled) return
        val ctx = getApplication<Application>()
        runCatching {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(ms)
            }
        }
    }

    private fun dist2d(x1: Float, z1: Float, x2: Float, z2: Float): Float {
        val dx = x1 - x2; val dz = z1 - z2
        return sqrt(dx * dx + dz * dz)
    }

    fun onHostPause() {
        resetTransientInputs()
        streamAudio.pause()
        if (_screen.value == AppScreen.PLAYING) saveCurrentWorld(silent = true)
    }

    fun onHostResume() {
        streamAudio.resume()
    }

    fun onTrimMemory(@Suppress("UNUSED_PARAMETER") level: Int) {
        engine2d.trimPendingUploads()
        if (_screen.value == AppScreen.PLAYING && worldMeta != null) {
            saveCurrentWorld(silent = true)
        }
    }

    override fun onCleared() {
        box2dWorld.dispose()
        if (TerrafoldGdxBridge.activeEngine === engine2d) {
            TerrafoldGdxBridge.activeEngine = null
        }
        engine2d.release()
        streamAudio.release()
        super.onCleared()
    }
}
