package com.example.world

import com.example.domain.model.BiomeType
import com.example.domain.model.ChunkCoord
import com.example.domain.model.PropType
import com.example.domain.model.RegionState
import com.example.domain.model.SimulationLod
import com.example.domain.model.TerrainSample
import com.example.domain.model.WorldProp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Generates seamless, organic non-blocky terrain and all 8 biome families
 * deterministically from a 64-bit world seed.
 * Rivers carve naturally toward basins; spawn clearing stays gentle near (0,0).
 */
class WorldGenerator(val seed: Long, val generatorVersion: Int = 1) {

    private val noise = DeterministicNoise(seed)

    companion object {
        const val CHUNK_SIZE = 32f
        const val WATER_LEVEL = 0.0f
        const val GENERATOR_SCALE = 0.0038
    }

    fun sampleTerrain(worldX: Float, worldZ: Float): TerrainSample {
        val x = worldX.toDouble()
        val z = worldZ.toDouble()

        // Domain warping creates sweeping organic valleys and cliffs
        val warpX = noise.fbm(x * 0.0028, z * 0.0028, 3, salt = 101L) * 42.0
        val warpZ = noise.fbm(x * 0.0028 + 31.4, z * 0.0028 - 17.2, 3, salt = 211L) * 42.0
        val wx = x + warpX
        val wz = z + warpZ

        // Macro climate & anomaly fields (spread so all 8 biomes are reachable!)
        val tempRaw = noise.fbm(wx * GENERATOR_SCALE * 0.72 + 12.0, wz * GENERATOR_SCALE * 0.72 - 8.0, 4, salt = 307L)
        val moistRaw = noise.fbm(wx * GENERATOR_SCALE * 0.78 - 22.0, wz * GENERATOR_SCALE * 0.78 + 19.0, 4, salt = 409L)
        val anomalyRaw = noise.fbm(wx * GENERATOR_SCALE * 0.92 + 53.0, wz * GENERATOR_SCALE * 0.92 + 41.0, 3, salt = 503L)
        val volcanicRaw = noise.fbm(wx * GENERATOR_SCALE * 0.85 - 47.0, wz * GENERATOR_SCALE * 0.85 - 33.0, 3, salt = 613L)

        // Blend gently toward temperate near origin (0,0) so spawn is hospitable yet diverse nearby
        val distOrigin = sqrt(worldX * worldX + worldZ * worldZ)
        val spawnBias = (1.0 - (distOrigin / 140.0).coerceIn(0.0, 1.0)).toFloat()

        val temperature = (0.52 + tempRaw * 0.72).coerceIn(0.0, 1.0).toFloat() * (1f - spawnBias * 0.45f) + 0.56f * (spawnBias * 0.45f)
        val moisture = (0.52 + moistRaw * 0.68).coerceIn(0.0, 1.0).toFloat() * (1f - spawnBias * 0.45f) + 0.64f * (spawnBias * 0.45f)
        val anomaly = ((anomalyRaw + 0.15) * 0.95).coerceIn(0.0, 1.0).toFloat()
        val volcanic = ((volcanicRaw - 0.12) * 1.15).coerceIn(0.0, 1.0).toFloat()

        // Continuous organic river carving using zero-crossing ridge
        val riverNoise = abs(noise.fbm(wx * 0.0046, wz * 0.0046, 3, salt = 701L))
        val riverFactor = (1.0 - (riverNoise / 0.072).coerceIn(0.0, 1.0)).toFloat()

        val baseHeight = computeRawHeight(wx, wz, distOrigin, riverFactor, volcanic)

        // Finite difference normals for smooth lighting and slope blending
        val eps = 0.8f
        val hx = computeRawHeight(wx + eps, wz, distOrigin, riverFactor, volcanic)
        val hz = computeRawHeight(wx, wz + eps, distOrigin, riverFactor, volcanic)
        val nx = baseHeight - hx
        val ny = eps
        val nz = baseHeight - hz
        val invLen = 1f / sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
        val normX = nx * invLen
        val normY = ny * invLen
        val normZ = nz * invLen
        val slope = (1f - normY).coerceIn(0f, 1f)

        val (primary, secondary, blend) = classifyBiomeBlend(baseHeight, temperature, moisture, anomaly, volcanic, riverFactor)

        return TerrainSample(
            height = baseHeight,
            normalX = normX,
            normalY = normY,
            normalZ = normZ,
            slope = slope,
            temperature = (temperature * 52f) - 14f, // -14°C .. +38°C baseline
            moisture = moisture,
            anomaly = anomaly,
            riverFactor = riverFactor,
            primaryBiome = primary,
            secondaryBiome = secondary,
            blendWeight = blend
        )
    }

    fun sampleHeightFast(worldX: Float, worldZ: Float): Float {
        val x = worldX.toDouble()
        val z = worldZ.toDouble()
        val warpX = noise.fbm(x * 0.0028, z * 0.0028, 3, salt = 101L) * 42.0
        val warpZ = noise.fbm(x * 0.0028 + 31.4, z * 0.0028 - 17.2, 3, salt = 211L) * 42.0
        val wx = x + warpX
        val wz = z + warpZ
        val volcanicRaw = noise.fbm(wx * GENERATOR_SCALE * 0.85 - 47.0, wz * GENERATOR_SCALE * 0.85 - 33.0, 3, salt = 613L)
        val volcanic = ((volcanicRaw - 0.12) * 1.15).coerceIn(0.0, 1.0).toFloat()
        val riverNoise = abs(noise.fbm(wx * 0.0046, wz * 0.0046, 3, salt = 701L))
        val riverFactor = (1.0 - (riverNoise / 0.072).coerceIn(0.0, 1.0)).toFloat()
        val distOrigin = sqrt(worldX * worldX + worldZ * worldZ)
        return computeRawHeight(wx, wz, distOrigin, riverFactor, volcanic)
    }

    private fun computeRawHeight(wx: Double, wz: Double, distOrigin: Float, riverFactor: Float, volcanic: Float): Float {
        val continental = noise.fbm(wx * 0.0036, wz * 0.0036, 4, salt = 809L)
        val rolling = noise.fbm(wx * 0.018, wz * 0.018, 4, salt = 907L) * 6.5
        val detail = noise.fbm(wx * 0.065, wz * 0.065, 2, salt = 997L) * 1.25
        val mountain = noise.ridged(wx * 0.009, wz * 0.009, 4, salt = 1019L)

        var h = (continental * 14.0 + rolling + detail).toFloat() + 3.2f
        val mountainMask = ((continental + 0.18) * 1.6).coerceIn(0.0, 1.0).toFloat()
        h += (mountain * mountain * 24.0 * mountainMask).toFloat()

        // Volcanic caldera rim and sunken center
        if (volcanic > 0.55f) {
            val v = (volcanic - 0.55f) / 0.45f
            val crater = if (v > 0.65f) -((v - 0.65f) * 20f) else v * 14f
            h += crater
        }

        // Smooth river carving descending toward water level
        if (riverFactor > 0.01f) {
            val carve = riverFactor * riverFactor * 6.2f
            h -= carve
        }

        // Gentle sanctuary basin near origin (0,0) for clean spawn view overlooking river & peaks
        if (distOrigin < 55f) {
            val t = (distOrigin / 55f).let { it * it * (3f - 2f * it) }
            val safeHeight = 2.6f + rolling.toFloat() * 0.25f
            h = safeHeight * (1f - t) + h * t
        }
        return h
    }

    private fun classifyBiomeBlend(
        height: Float,
        temperature: Float,
        moisture: Float,
        anomaly: Float,
        volcanic: Float,
        riverFactor: Float
    ): Triple<BiomeType, BiomeType, Float> {
        val scores = FloatArray(BiomeType.entries.size)
        for (biome in BiomeType.entries) {
            val s = when (biome) {
                BiomeType.ARCANE_SANCTUARY -> (anomaly - 0.52f) * 3.1f
                BiomeType.VOLCANIC_CALDERA -> (volcanic - 0.45f) * 2.7f + (temperature - 0.45f) * 0.5f
                BiomeType.WETLAND_RIVER -> {
                    val lowBonus = if (height < 2.2f) (2.2f - height) * 0.55f else 0f
                    riverFactor * 1.9f + (moisture - 0.58f) * 1.6f + lowBonus
                }
                BiomeType.SNOWY_TUNDRA -> (0.36f - temperature) * 3.0f + (height * 0.02f)
                BiomeType.ALPINE_PEAKS -> ((height - 13f) / 14f) * 1.9f
                BiomeType.ARID_DESERT -> (temperature - 0.55f) * 2.1f + (0.42f - moisture) * 2.1f
                BiomeType.MEADOW_SAVANNA -> 0.55f - abs(moisture - 0.42f) * 1.4f - abs(temperature - 0.58f) * 1.1f
                BiomeType.TEMPERATE_FOREST -> 0.60f - abs(moisture - 0.68f) * 1.3f - abs(temperature - 0.48f) * 1.1f
            }
            scores[biome.ordinal] = s
        }

        var bestIdx = 0
        var secondIdx = 1
        if (scores[1] > scores[0]) {
            bestIdx = 1
            secondIdx = 0
        }
        for (i in 2 until scores.size) {
            if (scores[i] > scores[bestIdx]) {
                secondIdx = bestIdx
                bestIdx = i
            } else if (scores[i] > scores[secondIdx]) {
                secondIdx = i
            }
        }
        val diff = (scores[bestIdx] - scores[secondIdx]).coerceIn(0f, 1.0f)
        val blend = (1f - diff).coerceIn(0f, 0.5f)
        return Triple(BiomeType.entries[bestIdx], BiomeType.entries[secondIdx], blend)
    }

    fun generateInitialRegionState(coord: ChunkCoord): RegionState {
        val centerX = coord.cx * CHUNK_SIZE + CHUNK_SIZE * 0.5f
        val centerZ = coord.cz * CHUNK_SIZE + CHUNK_SIZE * 0.5f
        val sample = sampleTerrain(centerX, centerZ)
        val hasSettlement = isSettlementChunk(coord)
        val biome = sample.primaryBiome
        val floraBase = when (biome) {
            BiomeType.TEMPERATE_FOREST -> 84f
            BiomeType.WETLAND_RIVER -> 76f
            BiomeType.ARCANE_SANCTUARY -> 68f
            BiomeType.MEADOW_SAVANNA -> 62f
            BiomeType.ALPINE_PEAKS -> 34f
            BiomeType.SNOWY_TUNDRA -> 26f
            BiomeType.ARID_DESERT -> 16f
            BiomeType.VOLCANIC_CALDERA -> 14f
        }
        val herbBase = (floraBase * 0.16f).coerceAtLeast(1.5f)
        val predBase = (herbBase * 0.28f).coerceAtLeast(0.5f)
        return RegionState(
            cx = coord.cx,
            cz = coord.cz,
            primaryBiomeId = biome.id,
            soilMoisture = sample.moisture,
            temperatureC = sample.temperature,
            humidity = (sample.moisture * 0.85f).coerceIn(0.1f, 0.98f),
            floraBiomass = floraBase,
            herbivorePopulation = herbBase,
            predatorPopulation = predBase,
            essenceLevel = 45f + sample.anomaly * 55f,
            anomalyIntensity = sample.anomaly,
            settlementId = if (hasSettlement) "outpost_${coord.cx}_${coord.cz}" else null,
            lastSimulatedDay = 0f,
            lodTier = SimulationLod.FAR
        )
    }

    fun isSettlementChunk(coord: ChunkCoord): Boolean {
        // Guaranteed friendly starting outpost adjacent to spawn (0, 0)
        if (coord.cx == 1 && coord.cz == 0) return true
        val v = noise.deterministicUnit(coord.cx, coord.cz, 99, 1337L)
        return abs(coord.cx) >= 2 && abs(coord.cz) >= 2 && v > 0.955f
    }

    fun generateChunkProps(coord: ChunkCoord, harvestedIds: Set<String> = emptySet()): List<WorldProp> {
        val props = mutableListOf<WorldProp>()
        val baseX = coord.cx * CHUNK_SIZE
        val baseZ = coord.cz * CHUNK_SIZE
        // Sparse realistic resource candidate budget (down from 14 -> 5 with RNG skip filter!)
        val density = 5

        // Place guaranteed landmarks & 2 gentle starter nodes near spawn for the tutorial
        if (coord.cx == 0 && coord.cz == 0) {
            if ("tutorial_berry" !in harvestedIds) {
                val bx = -10.5f; val bz = -8.5f
                props.add(
                    WorldProp(
                        id = "tutorial_berry",
                        type = PropType.BERRY_BUSH,
                        x = -5.5f, y = sampleHeightFast(-5.5f, 59.5f), z = 59.5f,
                        scale = 1.08f, rotationY = 0f,
                        harvestable = true, resourceTemplateId = "wild_berry",
                        biome = BiomeType.TEMPERATE_FOREST
                    )
                )
            }
            if ("tutorial_twigs" !in harvestedIds) {
                props.add(
                    WorldProp(
                        id = "tutorial_twigs",
                        type = PropType.REED_CLUSTER,
                        x = 5.0f, y = sampleHeightFast(5.0f, 58.0f), z = 58.0f,
                        scale = 0.92f, rotationY = 0.3f,
                        harvestable = true, resourceTemplateId = "dry_wood",
                        biome = BiomeType.TEMPERATE_FOREST
                    )
                )
            }
            if ("tutorial_stones" !in harvestedIds) {
                props.add(
                    WorldProp(
                        id = "tutorial_stones",
                        type = PropType.HERB_PATCH,
                        x = -9.0f, y = sampleHeightFast(-9.0f, 62.5f), z = 62.5f,
                        scale = 0.95f, rotationY = 0.1f,
                        harvestable = true, resourceTemplateId = "iron_stone",
                        biome = BiomeType.TEMPERATE_FOREST
                    )
                )
            }
            if ("tutorial_timber" !in harvestedIds) {
                val tx = 11.5f; val tz = 63.0f
                props.add(
                    WorldProp(
                        id = "tutorial_timber",
                        type = PropType.OAK_TREE,
                        x = tx, y = sampleHeightFast(tx, tz), z = tz,
                        scale = 1.0f, rotationY = 0.2f,
                        harvestable = true, resourceTemplateId = "timber",
                        biome = BiomeType.TEMPERATE_FOREST
                    )
                )
            }
            if ("landmark_origin_ley" !in harvestedIds) {
                val leyX = -19f; val leyZ = 68f
                props.add(
                    WorldProp(
                        id = "landmark_origin_ley",
                        type = PropType.LEY_MONOLITH,
                        x = leyX, y = sampleHeightFast(leyX, leyZ), z = leyZ,
                        scale = 1.25f, rotationY = 0f,
                        harvestable = true, resourceTemplateId = "essence_shard",
                        biome = BiomeType.ARCANE_SANCTUARY
                    )
                )
            }
        }

        if (isSettlementChunk(coord)) {
            val ox = baseX + CHUNK_SIZE * 0.5f
            val oz = baseZ + CHUNK_SIZE * 0.5f
            val oy = sampleHeightFast(ox, oz).coerceAtLeast(WATER_LEVEL + 0.5f)
            // Avoid placing camp beacon inside compact 96x96m Aethelgard walls
            if (abs(ox) > 58f || abs(oz) > 58f) {
                props.add(
                    WorldProp(
                        id = "outpost_beacon_${coord.cx}_${coord.cz}",
                        type = PropType.CAMP_OUTPOST,
                        x = ox, y = oy, z = oz,
                        scale = 1.35f, rotationY = 0f,
                        harvestable = false, biome = BiomeType.MEADOW_SAVANNA
                    )
                )
            }
        }

        for (i in 0 until density) {
            val spawnChance = noise.deterministicUnit(coord.cx, coord.cz, i, 1511L)
            if (spawnChance > 0.66f) continue // Realistic gaps — never littered!

            val u = noise.deterministicUnit(coord.cx, coord.cz, i, 2003L)
            val v = noise.deterministicUnit(coord.cx, coord.cz, i, 3001L)
            val r = noise.deterministicUnit(coord.cx, coord.cz, i, 4007L)
            val rarityRoll = noise.deterministicUnit(coord.cx, coord.cz, i, 7919L)
            val px = baseX + 2.5f + u * (CHUNK_SIZE - 5f)
            val pz = baseZ + 2.5f + v * (CHUNK_SIZE - 5f)
            // Keep South/North/East/West gate approach roads clean and passable
            if (abs(px) < 7.5f && pz in -66f..66f) continue
            if (abs(pz) < 7.5f && px in -66f..66f) continue
            // Keep inside of compact 96x96m Aethelgard completely clear of wild trees/rocks
            if (abs(px) <= 53f && abs(pz) <= 53f) continue

            val sample = sampleTerrain(px, pz)
            if (sample.height < WATER_LEVEL - 0.1f || sample.slope > 0.42f) continue

            val id = "prop_${coord.cx}_${coord.cz}_$i"
            if (id in harvestedIds) continue

            val rarity = com.example.domain.model.ItemRarity.rollFromUnit(rarityRoll)
            val typeAndRes = pickPropForBiome(sample.primaryBiome, r, sample.height) ?: continue
            val (type, baseResId) = typeAndRes
            // Enforce rarity gate on rare/epic veins so they truly feel exciting to discover!
            val resId = when {
                baseResId in setOf("essence_shard", "obsidian", "frost_crystal") && rarity == com.example.domain.model.ItemRarity.COMMON -> continue
                baseResId in setOf("iron_ore", "copper_ore") && rarityRoll > 0.48f -> "iron_stone"
                else -> baseResId
            }
            val scale = 0.80f + noise.deterministicUnit(coord.cx, coord.cz, i, 5009L) * 0.52f
            props.add(
                WorldProp(
                    id = id,
                    type = type,
                    x = px,
                    y = sample.height,
                    z = pz,
                    scale = scale,
                    rotationY = r * (2f * PI.toFloat()),
                    harvestable = resId != null,
                    resourceTemplateId = resId,
                    biome = sample.primaryBiome
                )
            )
        }
        return props
    }

    private fun pickPropForBiome(biome: BiomeType, roll: Float, height: Float): Pair<PropType, String?>? {
        return when (biome) {
            BiomeType.TEMPERATE_FOREST -> when {
                roll < 0.42f -> PropType.OAK_TREE to "timber"
                roll < 0.62f -> PropType.CONIFER_TREE to "timber"
                roll < 0.74f -> PropType.BERRY_BUSH to "wild_berry"
                roll < 0.84f -> PropType.HERB_PATCH to "medicinal_herb"
                roll < 0.94f -> PropType.BOULDER to "iron_stone"
                else -> PropType.ORE_VEIN to "iron_ore"
            }
            BiomeType.MEADOW_SAVANNA -> when {
                roll < 0.24f -> PropType.OAK_TREE to "timber"
                roll < 0.46f -> PropType.HERB_PATCH to "medicinal_herb"
                roll < 0.66f -> PropType.BERRY_BUSH to "wild_berry"
                roll < 0.84f -> PropType.BOULDER to "iron_stone"
                else -> PropType.ORE_VEIN to "copper_ore"
            }
            BiomeType.ALPINE_PEAKS -> when {
                roll < 0.28f -> PropType.CONIFER_TREE to "timber"
                roll < 0.58f -> PropType.BOULDER to "iron_stone"
                roll < 0.82f -> PropType.ORE_VEIN to "iron_ore"
                else -> if (height > 15f) PropType.CRYSTAL_SPIRE to "essence_shard" else null
            }
            BiomeType.WETLAND_RIVER -> when {
                roll < 0.40f -> PropType.REED_CLUSTER to "fiber_reed"
                roll < 0.62f -> PropType.OAK_TREE to "timber"
                roll < 0.80f -> PropType.HERB_PATCH to "medicinal_herb"
                else -> PropType.BOULDER to "iron_stone"
            }
            BiomeType.ARID_DESERT -> when {
                roll < 0.22f -> PropType.PALM_TREE to "timber"
                roll < 0.44f -> PropType.DEAD_TREE to "dry_wood"
                roll < 0.72f -> PropType.BOULDER to "sandstone"
                else -> PropType.ORE_VEIN to "copper_ore"
            }
            BiomeType.VOLCANIC_CALDERA -> when {
                roll < 0.34f -> PropType.VOLCANIC_VENT to "obsidian"
                roll < 0.62f -> PropType.ORE_VEIN to "obsidian"
                roll < 0.84f -> PropType.DEAD_TREE to "dry_wood"
                else -> PropType.BOULDER to "iron_stone"
            }
            BiomeType.SNOWY_TUNDRA -> when {
                roll < 0.35f -> PropType.CONIFER_TREE to "timber"
                roll < 0.62f -> PropType.BOULDER to "iron_stone"
                roll < 0.80f -> PropType.CRYSTAL_SPIRE to "frost_crystal"
                else -> PropType.ORE_VEIN to "iron_ore"
            }
            BiomeType.ARCANE_SANCTUARY -> when {
                roll < 0.38f -> PropType.CRYSTAL_SPIRE to "essence_shard"
                roll < 0.56f -> PropType.LEY_MONOLITH to "essence_shard"
                roll < 0.74f -> PropType.OAK_TREE to "aether_wood"
                roll < 0.88f -> PropType.HERB_PATCH to "lumin_herb"
                else -> PropType.RUIN_ARCH to null
            }
        }
    }

    /**
     * Generates a square ARGB pixel grid representing biome distribution around (centerX, centerZ).
     * Used directly by the New World seed preview & in-game Atlas!
     */
    fun generatePreviewPixels(width: Int, height: Int, centerX: Float = 0f, centerZ: Float = 0f, worldSpan: Float = 640f): IntArray {
        val pixels = IntArray(width * height)
        val half = worldSpan * 0.5f
        for (py in 0 until height) {
            val wz = centerZ - half + (py.toFloat() / (height - 1).coerceAtLeast(1)) * worldSpan
            for (px in 0 until width) {
                val wx = centerX - half + (px.toFloat() / (width - 1).coerceAtLeast(1)) * worldSpan
                val sample = sampleTerrain(wx, wz)
                val baseColor = if (sample.height < WATER_LEVEL) {
                    val depth = ((WATER_LEVEL - sample.height) / 5f).coerceIn(0f, 1f)
                    mixColor(0xFF2B7A85.toInt(), 0xFF0E2B3A.toInt(), depth)
                } else {
                    val shade = (0.72f + sample.height * 0.015f - sample.slope * 0.35f).coerceIn(0.45f, 1.25f)
                    val blended = mixColor(sample.primaryBiome.mapColorArgb, sample.secondaryBiome.mapColorArgb, sample.blendWeight * 0.65f)
                    scaleColor(blended, shade)
                }
                pixels[py * width + px] = baseColor
            }
        }
        return pixels
    }

    private fun mixColor(a: Int, b: Int, t: Float): Int {
        val k = t.coerceIn(0f, 1f)
        val ar = (a ushr 16) and 0xFF; val ag = (a ushr 8) and 0xFF; val ab = a and 0xFF
        val br = (b ushr 16) and 0xFF; val bg = (b ushr 8) and 0xFF; val bb = b and 0xFF
        val r = (ar + (br - ar) * k).toInt().coerceIn(0, 255)
        val g = (ag + (bg - ag) * k).toInt().coerceIn(0, 255)
        val bl = (ab + (bb - ab) * k).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or bl
    }

    private fun scaleColor(c: Int, factor: Float): Int {
        val r = (((c ushr 16) and 0xFF) * factor).toInt().coerceIn(0, 255)
        val g = (((c ushr 8) and 0xFF) * factor).toInt().coerceIn(0, 255)
        val b = ((c and 0xFF) * factor).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    fun worldToChunk(worldX: Float, worldZ: Float): ChunkCoord =
        ChunkCoord(
            cx = kotlin.math.floor(worldX / CHUNK_SIZE).toInt(),
            cz = kotlin.math.floor(worldZ / CHUNK_SIZE).toInt()
        )
}
