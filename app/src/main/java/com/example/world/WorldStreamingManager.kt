package com.example.world

import com.example.domain.model.ChunkCoord
import com.example.domain.model.RegionState
import com.example.domain.model.SimulationLod
import com.example.domain.model.WorldProp
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.abs

data class ActiveChunk(
    val coord: ChunkCoord,
    val props: List<WorldProp>,
    val region: RegionState
)

/**
 * Manages seamless chunk streaming around the player, prioritizes nearby chunks,
 * enforces load/unload radius, and preserves persistent region state deltas.
 */
class WorldStreamingManager(
    val generator: WorldGenerator,
    private val maxCachedRegions: Int = 144
) {
    val activeChunks = ConcurrentHashMap<ChunkCoord, ActiveChunk>()
    val regionStates = ConcurrentHashMap<ChunkCoord, RegionState>()

    fun seedSavedRegions(saved: Collection<RegionState>) {
        regionStates.clear()
        saved.forEach { state ->
            regionStates[ChunkCoord(state.cx, state.cz)] = state
        }
    }

    fun getOrCreateRegion(coord: ChunkCoord): RegionState {
        return regionStates.getOrPut(coord) {
            generator.generateInitialRegionState(coord)
        }
    }

    /**
     * Updates active chunks & simulation LOD tiers relative to player position.
     * Returns true if the set of active chunks changed (so renderer can rebuild meshes).
     */
    fun updateStreaming(
        playerX: Float,
        playerZ: Float,
        loadRadius: Int
    ): Boolean {
        val center = generator.worldToChunk(playerX, playerZ)
        var changed = false

        // Load needed chunks sorted by Chebyshev distance from player
        val needed = mutableListOf<ChunkCoord>()
        for (dz in -loadRadius..loadRadius) {
            for (dx in -loadRadius..loadRadius) {
                needed.add(ChunkCoord(center.cx + dx, center.cz + dz))
            }
        }
        needed.sortBy { abs(it.cx - center.cx) + abs(it.cz - center.cz) }

        for (coord in needed) {
            val existing = activeChunks[coord]
            val region = getOrCreateRegion(coord)
            val dist = max(abs(coord.cx - center.cx), abs(coord.cz - center.cz))
            val newLod = when {
                dist <= 1 -> SimulationLod.NEAR
                dist <= loadRadius -> SimulationLod.MID
                else -> SimulationLod.FAR
            }
            if (region.lodTier != newLod) {
                regionStates[coord] = region.copy(lodTier = newLod)
            }
            if (existing == null) {
                val props = generator.generateChunkProps(coord, region.harvestedNodeIds)
                activeChunks[coord] = ActiveChunk(coord, props, regionStates[coord] ?: region)
                changed = true
            }
        }

        // Unload far chunks beyond loadRadius + 1 (hysteresis prevents thrashing)
        val unloadRadius = loadRadius + 1
        val toRemove = activeChunks.keys.filter { coord ->
            max(abs(coord.cx - center.cx), abs(coord.cz - center.cz)) > unloadRadius
        }
        for (coord in toRemove) {
            activeChunks.remove(coord)
            val reg = regionStates[coord]
            if (reg != null) {
                regionStates[coord] = reg.copy(lodTier = SimulationLod.FAR)
            }
            changed = true
        }

        // Mark sleeping regions if cache exceeds budget (keep modified/settlement regions)
        if (regionStates.size > maxCachedRegions) {
            val farEntries = regionStates.entries
                .filter { !activeChunks.containsKey(it.key) && it.value.settlementId == null && it.value.harvestedNodeIds.isEmpty() }
                .sortedByDescending { max(abs(it.key.cx - center.cx), abs(it.key.cz - center.cz)) }
            val excess = regionStates.size - maxCachedRegions
            farEntries.take(excess).forEach {
                regionStates[it.key] = it.value.copy(lodTier = SimulationLod.SLEEPING)
            }
        }

        return changed
    }

    fun markPropHarvested(coord: ChunkCoord, propId: String) {
        val region = getOrCreateRegion(coord)
        region.harvestedNodeIds.add(propId)
        val active = activeChunks[coord]
        if (active != null) {
            activeChunks[coord] = active.copy(
                props = active.props.filterNot { it.id == propId },
                region = region
            )
        }
    }

    fun snapshotRegions(): List<RegionState> = regionStates.values.toList()
}
