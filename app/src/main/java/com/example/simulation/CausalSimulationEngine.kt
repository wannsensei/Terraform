package com.example.simulation

import com.example.domain.model.BiomeType
import com.example.domain.model.ChunkCoord
import com.example.domain.model.ClimateState
import com.example.domain.model.RegionState
import com.example.domain.model.SettlementState
import com.example.domain.model.SimulationLod
import com.example.domain.model.WeatherType
import com.example.world.WorldStreamingManager
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Core interconnected world simulation engine:
 * Weather/Season -> Soil Moisture & Temp -> Flora Growth/Dormancy ->
 * Herbivore Biomass & Migration -> Predator Population -> Settlement Stock & Market Prices.
 * Uses adaptive Simulation LOD so distant regions aggregate cheaply.
 */
class CausalSimulationEngine(private val seed: Long = 42L) {

    private val rng = Random(seed xor 0x5A5A5A5AL)
    private var simAccumulatorSec = 0f
    private var ecologyDayCursor = 0f
    var lastTickCostMs: Float = 0f
        private set

    companion object {
        // 1 in-game day lasts 240 real seconds (4 minutes) for rich observable daylight shifts
        const val DAY_DURATION_SEC = 240f
        const val REGION_TICK_INTERVAL_SEC = 1.0f
    }

    fun stepClimate(climate: ClimateState, dtSec: Float, avgAnomaly: Float): ClimateState {
        val clampedDt = dtSec.coerceIn(0f, 5f)
        var newTime = climate.timeOfDay + (clampedDt / DAY_DURATION_SEC)
        var newDay = climate.dayNumber
        while (newTime >= 1f) {
            newTime -= 1f
            newDay += 1
        }
        val newSeason = ((newDay - 1) / 5) % 4
        val seasonTemp = when (newSeason) {
            0 -> 1.5f; 1 -> 6.5f; 2 -> -1.0f; else -> -8.0f
        }
        val diurnalTemp = sin((newTime - 0.25f) * 2.0 * Math.PI).toFloat() * 5.5f

        var timer = climate.weatherTimerSec - clampedDt
        var weather = climate.weather()
        if (timer <= 0f) {
            weather = chooseNextWeather(newSeason, climate.globalHumidity, avgAnomaly)
            timer = 35f + rng.nextFloat() * 45f
        }

        val targetHumidity = (0.45f + (if (newSeason == 0 || newSeason == 2) 0.16f else 0f) +
            if (weather == WeatherType.RAIN || weather == WeatherType.STORM) 0.25f else -0.05f).coerceIn(0.12f, 0.96f)
        val humidity = climate.globalHumidity + (targetHumidity - climate.globalHumidity) * (clampedDt * 0.08f)

        val windAngle = newTime * 6.283f + newSeason * 1.1f
        val windMag = if (weather == WeatherType.STORM || weather == WeatherType.ARCANE_STORM) 1.6f else 0.7f

        return climate.copy(
            dayNumber = newDay,
            timeOfDay = newTime,
            seasonIndex = newSeason,
            weatherId = weather.id,
            weatherTimerSec = timer,
            globalTempOffsetC = seasonTemp + diurnalTemp + weather.tempDeltaC,
            globalHumidity = humidity,
            windX = kotlin.math.cos(windAngle) * windMag,
            windZ = sin(windAngle) * windMag
        )
    }

    private fun chooseNextWeather(season: Int, humidity: Float, avgAnomaly: Float): WeatherType {
        val roll = rng.nextFloat()
        if (avgAnomaly > 0.62f && roll < 0.26f) return WeatherType.ARCANE_STORM
        return when {
            season == 3 && roll < 0.45f -> WeatherType.SNOW
            humidity > 0.70f && roll < 0.25f -> WeatherType.STORM
            humidity > 0.52f && roll < 0.55f -> WeatherType.RAIN
            roll > 0.92f -> WeatherType.ASHFALL
            else -> WeatherType.CLEAR
        }
    }

    /**
     * Runs one budgeted simulation cycle over active/cached regions and updates settlement economy.
     */
    fun tickWorld(
        dtSec: Float,
        climate: ClimateState,
        streaming: WorldStreamingManager,
        settlements: MutableList<SettlementState>,
        eventLog: MutableList<String>
    ) {
        simAccumulatorSec += dtSec.coerceIn(0f, 5f)
        if (simAccumulatorSec < REGION_TICK_INTERVAL_SEC) return

        val startNs = System.nanoTime()
        val elapsedDayDelta = (simAccumulatorSec / DAY_DURATION_SEC).coerceAtMost(0.25f)
        ecologyDayCursor += elapsedDayDelta
        simAccumulatorSec = 0f

        val weather = climate.weather()
        val currentDay = climate.totalDayProgress()

        val entries = streaming.regionStates.entries.toList()
        for ((coord, region) in entries) {
            // Simulation LOD throttling
            val mult = when (region.lodTier) {
                SimulationLod.NEAR -> 1.0f
                SimulationLod.MID -> 0.75f
                SimulationLod.FAR -> 0.4f
                SimulationLod.SLEEPING -> continue
            }
            val updated = advanceRegionEcology(region, weather, climate.globalTempOffsetC, elapsedDayDelta * mult, currentDay)
            streaming.regionStates[coord] = updated
        }

        // Light cross-chunk herbivore migration between adjacent active chunks
        performLocalMigration(streaming)

        // Advance settlement economy & faction markets based on regional ecology!
        for (i in settlements.indices) {
            val s = settlements[i]
            val coord = ChunkCoord(s.regionCx, s.regionCz)
            val region = streaming.regionStates[coord]
            advanceSettlementEconomy(s, region, weather, elapsedDayDelta, eventLog)
        }

        lastTickCostMs = (System.nanoTime() - startNs) / 1_000_000f
    }

    /**
     * Pure deterministic step for a single region — directly testable in JUnit!
     */
    fun advanceRegionEcology(
        region: RegionState,
        weather: WeatherType,
        globalTempOffsetC: Float,
        dayDelta: Float,
        currentDay: Float
    ): RegionState {
        val biome = BiomeType.entries.firstOrNull { it.id == region.primaryBiomeId } ?: BiomeType.TEMPERATE_FOREST
        val tempC = (biome.baseTempC + globalTempOffsetC).coerceIn(-30f, 58f)

        // 1. Hydrology: rain boosts soilMoisture; high heat evaporates it
        val evap = max(0f, (tempC - 16f) * 0.0028f)
        val rainGain = weather.moistureRate * 1.4f
        val newMoisture = (region.soilMoisture + (rainGain - evap) * dayDelta * 6f).coerceIn(0.02f, 1.0f)
        val newHumidity = (region.humidity + (newMoisture - region.humidity) * (dayDelta * 2f).coerceIn(0f, 1f)).coerceIn(0.05f, 0.99f)

        // 2. Magic / Essence wells & anomaly feedback
        val anomalyDecay = if (weather == WeatherType.ARCANE_STORM) 0.04f else -0.015f
        val newAnomaly = (region.anomalyIntensity + anomalyDecay * dayDelta).coerceIn(0.03f, 1.0f)
        val essenceRegen = (1.5f + newAnomaly * 4.5f) * dayDelta
        val newEssence = (region.essenceLevel + essenceRegen).coerceIn(0f, 100f)

        // 3. Flora Biomass responds directly to moisture, temperature suitability, and arcane boost
        val tempFit = (1f - abs(tempC - biome.baseTempC.coerceIn(8f, 26f)) / 32f).coerceIn(0.15f, 1.0f)
        val growthFactor = (newMoisture * 1.35f * tempFit) + (newAnomaly * 0.18f)
        val droughtPenalty = if (newMoisture < 0.22f) (0.22f - newMoisture) * 45f else 0f
        val herbivoreGrazing = region.herbivorePopulation * 0.36f
        val floraDelta = ((growthFactor * 7.5f - droughtPenalty - herbivoreGrazing) * dayDelta)
        val newFlora = (region.floraBiomass + floraDelta).coerceIn(2f, 100f)

        // 4. Herbivore population tracks flora carrying capacity & predation
        val herbCarry = (newFlora * 0.22f).coerceAtLeast(1.0f)
        val predationLoss = region.predatorPopulation * region.herbivorePopulation * 0.045f
        val herbGrowth = (region.herbivorePopulation * 0.42f * (1f - region.herbivorePopulation / herbCarry)) - predationLoss
        val newHerb = (region.herbivorePopulation + herbGrowth * dayDelta).coerceIn(0.5f, 30f)

        // 5. Predator population follows herbivore biomass
        val predCarry = (newHerb * 0.34f).coerceAtLeast(0.4f)
        val predGrowth = region.predatorPopulation * 0.30f * (1f - region.predatorPopulation / predCarry)
        val newPred = (region.predatorPopulation + predGrowth * dayDelta).coerceIn(0.2f, 12f)

        return region.copy(
            soilMoisture = newMoisture,
            temperatureC = tempC,
            humidity = newHumidity,
            floraBiomass = newFlora,
            herbivorePopulation = newHerb,
            predatorPopulation = newPred,
            essenceLevel = newEssence,
            anomalyIntensity = newAnomaly,
            lastSimulatedDay = currentDay
        )
    }

    internal fun performLocalMigration(streaming: WorldStreamingManager) {
        val cardinalOffsets = arrayOf(
            1 to 0,
            -1 to 0,
            0 to 1,
            0 to -1
        )
        val activeKeys = streaming.activeChunks.keys.toList()
        for (coord in activeKeys) {
            val here = streaming.regionStates[coord] ?: continue
            if (here.herbivorePopulation < 3f) continue

            var bestNeighborCoord: ChunkCoord? = null
            var bestNeighbor: RegionState? = null
            var bestFlora = here.floraBiomass + 18f

            for ((dx, dz) in cardinalOffsets) {
                val candidateCoord = ChunkCoord(coord.cx + dx, coord.cz + dz)
                val candidate = streaming.regionStates[candidateCoord] ?: continue
                if (candidate.floraBiomass > bestFlora) {
                    bestFlora = candidate.floraBiomass
                    bestNeighborCoord = candidateCoord
                    bestNeighbor = candidate
                }
            }

            if (bestNeighborCoord != null && bestNeighbor != null) {
                val transfer = min(0.25f, (here.herbivorePopulation - 1f) * 0.1f)
                streaming.regionStates[coord] = here.copy(herbivorePopulation = here.herbivorePopulation - transfer)
                streaming.regionStates[bestNeighborCoord] = bestNeighbor.copy(herbivorePopulation = bestNeighbor.herbivorePopulation + transfer)
            }
        }
    }

    fun advanceSettlementEconomy(
        settlement: SettlementState,
        region: RegionState?,
        weather: WeatherType,
        dayDelta: Float,
        eventLog: MutableList<String>? = null
    ) {
        val moisture = region?.soilMoisture ?: 0.55f
        val flora = region?.floraBiomass ?: 60f
        val anomaly = region?.anomalyIntensity ?: 0.15f

        val newEvent = when {
            anomaly > 0.68f || weather == WeatherType.ARCANE_STORM -> "arcane_surge"
            moisture < 0.25f || flora < 28f -> "drought"
            flora > 78f && moisture > 0.58f -> "boom"
            else -> "stable"
        }
        if (settlement.marketEventTag != newEvent && eventLog != null) {
            eventLog.add(0, "[${settlement.name}] Market shift → $newEvent")
            if (eventLog.size > 12) eventLog.removeAt(eventLog.lastIndex)
        }
        settlement.marketEventTag = newEvent
        // Store event inside commodities pricing via supply modifiers
        val ecoProdMult = when (newEvent) {
            "drought" -> 0.45f
            "boom" -> 1.45f
            "arcane_surge" -> 0.85f
            else -> 1.0f
        }
        val repDiscount = (1f - (settlement.reputation / 400f)).coerceIn(0.75f, 1.25f)

        val updatedList = settlement.commodities.map { c ->
            val isFood = c.templateId == "wild_berry" || c.templateId == "cooked_ration" || c.templateId == "medicinal_herb"
            val isArcane = c.templateId == "essence_shard" || c.templateId == "healing_tonic"
            val prodMult = if (isFood) ecoProdMult else if (isArcane && newEvent == "arcane_surge") 1.55f else 1.0f
            val stockDelta = (c.productionPerDay * prodMult - c.consumptionPerDay) * dayDelta * 4.5f
            val newStock = (c.stock + stockDelta).roundToInt().coerceIn(0, c.targetStock * 3)
            val scarcityRatio = ((c.targetStock.toFloat() - newStock.toFloat()) / c.targetStock.coerceAtLeast(1)).coerceIn(-0.45f, 1.65f)
            val baseBuy = com.example.domain.catalog.GameCatalog.items[c.templateId]?.baseValue ?: 8
            val dynamicMult = (1f + scarcityRatio * 0.72f) * repDiscount
            val buyPrice = max(2, (baseBuy * dynamicMult * 1.35f).roundToInt())
            val sellPrice = max(1, (baseBuy * dynamicMult * 0.92f).roundToInt())
            c.copy(
                stock = newStock,
                currentBuyPrice = buyPrice,
                currentSellPrice = sellPrice
            )
        }
        settlement.commodities.clear()
        settlement.commodities.addAll(updatedList)
    }

    /**
     * Clamps elapsed offline time when loading a save to avoid wild numerical explosions.
     */
    fun applyOfflineCatchup(
        regions: Collection<RegionState>,
        weather: WeatherType,
        currentDay: Float
    ): List<RegionState> = regions.map { region ->
        val rawGap = (currentDay - region.lastSimulatedDay).coerceIn(0f, 3.0f)
        if (rawGap < 0.02f) region
        else advanceRegionEcology(region, weather, 0f, rawGap, currentDay)
    }
}
