package com.example

import com.example.domain.catalog.GameCatalog
import com.example.domain.model.BiomeType
import com.example.domain.model.ChunkCoord
import com.example.domain.model.CreatureAiState
import com.example.domain.model.CreatureEntity
import com.example.domain.model.RegionState
import com.example.domain.model.SimulationLod
import com.example.domain.model.SpellId
import com.example.domain.model.StatusEffect
import com.example.domain.model.StructurePiece
import com.example.domain.model.StructureType
import com.example.domain.model.SurvivalDifficulty
import com.example.domain.model.WeatherType
import com.example.gameplay.BuildingSystem
import com.example.gameplay.CombatAndAiSystem
import com.example.gameplay.CraftingSystem
import com.example.gameplay.EconomySystem
import com.example.gameplay.MagicSystem
import com.example.gameplay.SurvivalSystem
import com.example.simulation.CausalSimulationEngine
import com.example.world.WorldGenerator
import com.example.world.WorldStreamingManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TerrafoldDomainTests {

    @Test
    fun `world seed generation is deterministic and reaches diverse biomes`() {
        val genA = WorldGenerator(987654L)
        val genB = WorldGenerator(987654L)
        val genOther = WorldGenerator(123456L)

        val sA = genA.sampleTerrain(42f, -35f)
        val sB = genB.sampleTerrain(42f, -35f)
        val sO = genOther.sampleTerrain(42f, -35f)

        assertEquals(sA.height, sB.height, 0.0001f)
        assertEquals(sA.primaryBiome, sB.primaryBiome)
        assertNotEquals(sA.height, sO.height)

        val found = mutableSetOf<BiomeType>()
        for (z in -2400..2400 step 120) {
            for (x in -2400..2400 step 120) {
                found.add(genA.sampleTerrain(x.toFloat(), z.toFloat()).primaryBiome)
            }
        }
        assertTrue("Expected at least 6 of 8 biomes reachable, found: $found", found.size >= 6)
    }

    @Test
    fun `causal drought chain reduces moisture flora fauna and raises settlement prices`() {
        val sim = CausalSimulationEngine(42L)
        var region = RegionState(
            cx = 1, cz = 0,
            primaryBiomeId = BiomeType.MEADOW_SAVANNA.id,
            soilMoisture = 0.45f,
            temperatureC = 28f,
            humidity = 0.45f,
            floraBiomass = 70f,
            herbivorePopulation = 14f,
            predatorPopulation = 4f,
            essenceLevel = 50f,
            anomalyIntensity = 0.1f,
            lodTier = SimulationLod.NEAR
        )
        val startFlora = region.floraBiomass
        val settlement = GameCatalog.createInitialSettlements().first()
        val initialBerryBuy = settlement.commodities.first { it.templateId == "wild_berry" }.currentBuyPrice

        repeat(40) { step ->
            region = sim.advanceRegionEcology(region, WeatherType.ASHFALL, 12f, 0.12f, step * 0.12f)
            sim.advanceSettlementEconomy(settlement, region, WeatherType.ASHFALL, 0.12f)
        }

        assertTrue("Moisture should drop during drought", region.soilMoisture < 0.25f)
        assertTrue("Flora should shrink during drought", region.floraBiomass < startFlora)
        assertEquals("drought", settlement.marketEventTag)
        val afterBerryBuy = settlement.commodities.first { it.templateId == "wild_berry" }.currentBuyPrice
        assertTrue("Berry price should rise under drought ($initialBerryBuy -> $afterBerryBuy)", afterBerryBuy >= initialBerryBuy)
    }

    @Test
    fun `magic casting consumes essence raises anomaly and triggers overload`() {
        val player = GameCatalog.createStarterPlayer(0f, 3f, 0f).apply { essence = 100f }
        var region = RegionState(0, 0, BiomeType.ARCANE_SANCTUARY.id, 0.6f, 14f, 0.6f, 60f, 8f, 2f, 90f, 0.82f)
        val out = MagicSystem.castSpell(player, SpellId.LEY_SURGE, region) { region = it }

        assertTrue(out.success)
        assertTrue(out.overload)
        assertTrue(region.anomalyIntensity > 0.85f)
        assertTrue(player.essence < 100f)
    }

    @Test
    fun `material property experimental craft computes blended stats`() {
        val player = GameCatalog.createStarterPlayer(0f, 3f, 0f).apply {
            addItem("obsidian", 1)
            addItem("essence_shard", 1)
        }
        val res = CraftingSystem.experimentBlend(player, "obsidian", "essence_shard")
        assertTrue(res.success)
        assertNotNull(res.item)
        assertNotNull(res.blendedProps)
        assertTrue(res.blendedProps!!.essenceCapacity > 0.7f)
    }

    @Test
    fun `economy trade updates coins stock and faction reputation`() {
        val player = GameCatalog.createStarterPlayer(0f, 3f, 0f)
        val settlement = GameCatalog.createInitialSettlements().first()
        val beforeRep = settlement.reputation
        val beforeCoins = player.coins
        val ok = EconomySystem.buyFromSettlement(player, settlement, "wild_berry", 1)
        assertTrue(ok)
        assertTrue(player.coins < beforeCoins)
        assertTrue(settlement.reputation > beforeRep)
    }

    @Test
    fun `building campfire deducts materials and advances quest`() {
        val player = GameCatalog.createStarterPlayer(0f, 3f, 0f)
        val quests = GameCatalog.createInitialQuests().toMutableList()
        val structures = mutableListOf<StructurePiece>()
        val placed = BuildingSystem.placePiece(StructureType.CAMPFIRE, player, 2f, 3f, 2f, 0f, structures, quests)
        assertNotNull(placed)
        assertTrue(quests.first { it.id == "q_hearth" }.completed)
        assertFalse(BuildingSystem.canPlace(StructureType.CAMPFIRE, player, 2f, 2f, 0.1f, structures))
    }

    @Test
    fun `performLocalMigration supports all four cardinal directions`() {
        val directions = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        val sim = CausalSimulationEngine(101L)
        for ((dx, dz) in directions) {
            val gen = WorldGenerator(101L)
            val streaming = WorldStreamingManager(gen)
            streaming.updateStreaming(0f, 0f, 1)

            val center = ChunkCoord(0, 0)
            val target = ChunkCoord(dx, dz)
            // Keep all neighbors barren except the single cardinal target under test
            for ((coord, reg) in streaming.regionStates.entries.toList()) {
                streaming.regionStates[coord] = reg.copy(floraBiomass = 20f, herbivorePopulation = 1f)
            }
            streaming.regionStates[center] = streaming.getOrCreateRegion(center).copy(
                floraBiomass = 30f,
                herbivorePopulation = 10f
            )
            streaming.regionStates[target] = streaming.getOrCreateRegion(target).copy(
                floraBiomass = 85f,
                herbivorePopulation = 2f
            )

            sim.performLocalMigration(streaming)

            assertTrue(
                "Expected herbivores to leave center toward ($dx, $dz)",
                streaming.getOrCreateRegion(center).herbivorePopulation < 10f
            )
            assertTrue(
                "Expected herbivores to arrive at ($dx, $dz)",
                streaming.getOrCreateRegion(target).herbivorePopulation > 2f
            )
        }
    }

    @Test
    fun `survival system applies rain wet effect campfire warmth shelter and starvation damage`() {
        val player = GameCatalog.createStarterPlayer(0f, 3f, 0f).apply {
            hunger = 1f
            hydration = 1f
            stamina = 40f
        }
        // In rain without shelter -> WET, slower stamina regen when blocking
        SurvivalSystem.tickSurvival(player, 10f, WeatherType.RAIN, SurvivalDifficulty.BALANCED, emptyList(), 1.0f, false, true)
        assertTrue(player.activeStatusEffects.contains(StatusEffect.WET.id))
        val blockingStamina = player.stamina
        assertEquals(44f, blockingStamina, 0.05f)

        // Near shelter + campfire -> SHELTERED, not WET, warmer body temp
        val structures = listOf(
            StructurePiece("s1", StructureType.ARCH_WALL.id, 1f, 3f, 0f, 0f),
            StructurePiece("s2", StructureType.CAMPFIRE.id, 2f, 3f, 0f, 0f)
        )
        val tempBefore = player.bodyTempC
        SurvivalSystem.tickSurvival(player, 4f, WeatherType.RAIN, SurvivalDifficulty.BALANCED, structures, 2.0f, false, false)
        assertFalse(player.activeStatusEffects.contains(StatusEffect.WET.id))
        assertTrue(player.activeStatusEffects.contains(StatusEffect.SHELTERED.id))
        assertTrue(player.bodyTempC > tempBefore - 0.5f)

        // Starving & dehydrated drains health
        player.hunger = 0f
        player.hydration = 0f
        val hpBefore = player.health
        SurvivalSystem.tickSurvival(player, 18f, WeatherType.CLEAR, SurvivalDifficulty.BALANCED, emptyList(), 2.0f, false, false)
        assertTrue("Expected starvation/dehydration HP drain ($hpBefore -> ${player.health})", player.health < hpBefore)
    }

    @Test
    fun `combat AI handles telegraph strike block dodge flee and guardian quest`() {
        val flat = { _: Float, _: Float -> 0f }
        val playerUnblocked = GameCatalog.createStarterPlayer(0f, 0f, 0f)
        val wolfA = CreatureEntity("w1", "moss_wolf", 0f, 0f, 2f, hp = 50f, maxHp = 50f, aiState = CreatureAiState.TELEGRAPH, stateTimer = 0.01f)
        val hitA = CombatAndAiSystem.tickCreatures(mutableListOf(wolfA), playerUnblocked, SurvivalDifficulty.BALANCED, false, false, flat, 0.05f)
        assertTrue(hitA)
        val unblockedLoss = 100f - playerUnblocked.health

        val playerBlocked = GameCatalog.createStarterPlayer(0f, 0f, 0f)
        val wolfB = CreatureEntity("w2", "moss_wolf", 0f, 0f, 2f, hp = 50f, maxHp = 50f, aiState = CreatureAiState.TELEGRAPH, stateTimer = 0.01f)
        CombatAndAiSystem.tickCreatures(mutableListOf(wolfB), playerBlocked, SurvivalDifficulty.BALANCED, true, false, flat, 0.05f)
        val blockedLoss = 100f - playerBlocked.health
        assertTrue("Blocking should sharply reduce damage ($blockedLoss vs $unblockedLoss)", blockedLoss < unblockedLoss * 0.5f)

        val playerDodging = GameCatalog.createStarterPlayer(0f, 0f, 0f)
        val wolfC = CreatureEntity("w3", "moss_wolf", 0f, 0f, 2f, hp = 50f, maxHp = 50f, aiState = CreatureAiState.TELEGRAPH, stateTimer = 0.01f)
        val hitDodge = CombatAndAiSystem.tickCreatures(mutableListOf(wolfC), playerDodging, SurvivalDifficulty.BALANCED, false, true, flat, 0.05f)
        assertFalse(hitDodge)
        assertEquals(100f, playerDodging.health, 0.01f)

        // Passive herbivore flees from nearby player
        val stag = CreatureEntity("s1", "vale_stag", 0f, 0f, 3f, hp = 35f, maxHp = 35f, aiState = CreatureAiState.GRAZE, stateTimer = 2f)
        CombatAndAiSystem.tickCreatures(mutableListOf(stag), playerUnblocked, SurvivalDifficulty.BALANCED, false, false, flat, 0.05f)
        assertEquals(CreatureAiState.FLEE, stag.aiState)

        // Defeating ruin_guardian completes quest q_guardian
        val killer = GameCatalog.createStarterPlayer(0f, 0f, 0f).apply { yawDeg = 0f }
        val guardian = CreatureEntity("g1", "ruin_guardian", 0f, 0f, -2.5f, hp = 10f, maxHp = 120f)
        val quests = GameCatalog.createInitialQuests().toMutableList()
        val hits = CombatAndAiSystem.tryHitCreatures(killer, mutableListOf(guardian), 4.5f, 35f, quests)
        assertEquals(1, hits.size)
        assertEquals(CreatureAiState.DEAD, guardian.aiState)
        assertTrue(quests.first { it.id == "q_guardian" }.completed)
    }

    @Test
    fun `world streaming honors hysteresis LOD tiers and persists harvested props`() {
        val gen = WorldGenerator(555L)
        val streaming = WorldStreamingManager(gen)

        assertTrue(streaming.updateStreaming(0f, 0f, loadRadius = 1))
        assertEquals(9, streaming.activeChunks.size)
        assertEquals(SimulationLod.NEAR, streaming.getOrCreateRegion(ChunkCoord(0, 0)).lodTier)

        // Harvest a prop inside chunk (0,0)
        val origin = ChunkCoord(0, 0)
        val initialProps = streaming.activeChunks[origin]!!.props
        assertTrue(initialProps.any { it.harvestable })
        val harvestedId = initialProps.first { it.harvestable }.id
        streaming.markPropHarvested(origin, harvestedId)
        assertFalse(streaming.activeChunks[origin]!!.props.any { it.id == harvestedId })

        // Move far enough to unload chunk (0,0) beyond loadRadius + 1 hysteresis
        val farX = WorldGenerator.CHUNK_SIZE * 4f
        assertTrue(streaming.updateStreaming(farX, 0f, loadRadius = 1))
        assertFalse(streaming.activeChunks.containsKey(origin))
        assertEquals(SimulationLod.FAR, streaming.getOrCreateRegion(origin).lodTier)

        // Return to (0,0) -> harvested prop must remain gone
        streaming.updateStreaming(0f, 0f, loadRadius = 1)
        assertTrue(streaming.activeChunks.containsKey(origin))
        assertFalse(streaming.activeChunks[origin]!!.props.any { it.id == harvestedId })
    }
}
