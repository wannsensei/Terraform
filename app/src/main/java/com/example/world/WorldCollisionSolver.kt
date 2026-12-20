package com.example.world

import com.example.domain.model.KingdomSite
import com.example.domain.model.StructurePiece
import com.example.domain.model.StructureType
import com.example.domain.model.WorldProp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class BoxCollider(
    val minX: Float,
    val maxX: Float,
    val minZ: Float,
    val maxZ: Float,
    val tag: String = "wall"
)

data class CircleCollider(
    val x: Float,
    val z: Float,
    val radius: Float,
    val tag: String = "prop"
)

/**
 * Unified solid 2D/3D collision solver shared across player, dodge dashes,
 * AI companions, patrolling NPCs, and wild/bandit creatures.
 * Guarantees smooth wall sliding, passable open gatehouse archways,
 * solid buildings/props/structures, and deep-water movement clamping.
 */
class WorldCollisionSolver {

    private var staticBoxes: List<BoxCollider> = emptyList()
    private var staticCircles: List<CircleCollider> = emptyList()

    fun rebuildStaticKingdomColliders(sites: List<KingdomSite>) {
        val boxes = mutableListOf<BoxCollider>()
        val circles = mutableListOf<CircleCollider>()

        for (site in sites) {
            boxes.addAll(site.wallColliders)
            for (b in site.buildings) {
                when (b.spriteName) {
                    // Decorative ground/passable/small fixtures or walls/gatehouse pillars already explicitly modeled in site.wallColliders
                    "kingdom_wall", "kingdom_gatehouse", "kingdom_banner", "prop_war_banner",
                    "kingdom_lantern", "dungeon_portal" -> Unit
                    "kingdom_fountain", "kingdom_well" -> circles.add(CircleCollider(b.x, b.z, b.widthWorld * 0.36f, b.spriteName))
                    "kingdom_cart" -> circles.add(CircleCollider(b.x, b.z, b.widthWorld * 0.30f, b.spriteName))
                    "kingdom_watchtower" -> circles.add(CircleCollider(b.x, b.z - b.widthWorld * 0.06f, b.widthWorld * 0.39f, b.spriteName))
                    else -> {
                        val hw = b.widthWorld * 0.42f
                        val zMin = b.z - b.widthWorld * 0.34f
                        val zMax = b.z + b.widthWorld * 0.09f
                        boxes.add(BoxCollider(b.x - hw, b.x + hw, zMin, zMax, b.spriteName))
                    }
                }
            }
        }
        staticBoxes = boxes
        staticCircles = circles
    }

    fun isInsideStaticObstacle(x: Float, z: Float, entityRadius: Float): Boolean {
        for (b in staticBoxes) {
            val cx = x.coerceIn(b.minX, b.maxX)
            val cz = z.coerceIn(b.minZ, b.maxZ)
            val dx = x - cx
            val dz = z - cz
            if (dx * dx + dz * dz < entityRadius * entityRadius) return true
        }
        for (c in staticCircles) {
            val r = c.radius + entityRadius
            val dx = x - c.x
            val dz = z - c.z
            if (dx * dx + dz * dz < r * r) return true
        }
        return false
    }

    /**
     * Sub-stepped smooth sliding resolution against castle walls, buildings, trees, boulders,
     * player-built solid structures, and deep water. Prevents tunneling during fast dodge dashes.
     */
    fun resolveMove(
        startX: Float,
        startZ: Float,
        targetX: Float,
        targetZ: Float,
        entityRadius: Float,
        props: List<WorldProp>,
        structures: List<StructurePiece>,
        heightSampler: (Float, Float) -> Float,
        blockDeepWater: Boolean = true
    ): Pair<Float, Float> {
        val totalDx = targetX - startX
        val totalDz = targetZ - startZ
        val dist = sqrt(totalDx * totalDx + totalDz * totalDz)
        if (dist < 0.0001f) return startX to startZ

        val steps = max(1, (dist / 0.55f).toInt() + 1)
        var x = startX
        var z = startZ
        val stepDx = totalDx / steps
        val stepDz = totalDz / steps

        for (s in 0 until steps) {
            var nx = x + stepDx
            var nz = z + stepDz

            // 1. Deep-water containment (prevents walking straight into deep rivers/oceans)
            if (blockDeepWater && heightSampler(nx, nz) < WorldGenerator.WATER_LEVEL - 0.55f) {
                val tryX = heightSampler(nx, z) >= WorldGenerator.WATER_LEVEL - 0.55f
                val tryZ = heightSampler(x, nz) >= WorldGenerator.WATER_LEVEL - 0.55f
                when {
                    tryX && !tryZ -> nz = z
                    tryZ && !tryX -> nx = x
                    else -> { nx = x; nz = z }
                }
            }

            // 2. Push out smoothly from solid kingdom wall/building AABBs
            for (b in staticBoxes) {
                val res = pushOutFromBox(nx, nz, entityRadius, b)
                nx = res.first
                nz = res.second
            }

            // 3. Push out from solid circular landmarks (fountains, wells, watchtowers, carts)
            for (c in staticCircles) {
                val res = pushOutFromCircle(nx, nz, entityRadius, c.x, c.z, c.radius)
                nx = res.first
                nz = res.second
            }

            // 4. Push out from nearby solid world props (trees, boulders, ore veins, monoliths)
            for (p in props) {
                if (abs(p.x - nx) > 5f || abs(p.z - nz) > 5f) continue
                val pr = p.colliderRadius()
                if (pr <= 0f) continue
                val res = pushOutFromCircle(nx, nz, entityRadius, p.x, p.z, pr)
                nx = res.first
                nz = res.second
            }

            // 5. Push out from solid player-built structures (walls, chests, benches, altars, campfires)
            for (st in structures) {
                if (abs(st.x - nx) > 5f || abs(st.z - nz) > 5f) continue
                val sType = StructureType.entries.firstOrNull { it.id == st.typeId } ?: continue
                val sr = when (sType) {
                    StructureType.FOUNDATION, StructureType.DOORWAY, StructureType.PITCHED_ROOF -> 0f
                    StructureType.ARCH_WALL -> 1.35f
                    StructureType.CAMPFIRE -> 0.65f
                    StructureType.STORAGE_CHEST -> 0.80f
                    StructureType.WORKBENCH -> 1.05f
                    StructureType.ALCHEMY_ALTAR -> 0.90f
                }
                if (sr <= 0f) continue
                val res = pushOutFromCircle(nx, nz, entityRadius, st.x, st.z, sr)
                nx = res.first
                nz = res.second
            }

            x = nx
            z = nz
        }
        return x to z
    }

    private fun pushOutFromBox(x: Float, z: Float, r: Float, b: BoxCollider): Pair<Float, Float> {
        val closestX = x.coerceIn(b.minX, b.maxX)
        val closestZ = z.coerceIn(b.minZ, b.maxZ)
        val dx = x - closestX
        val dz = z - closestZ
        val distSq = dx * dx + dz * dz
        if (distSq >= r * r) return x to z

        if (distSq > 0.00001f) {
            val d = sqrt(distSq)
            val push = r - d
            return (x + (dx / d) * push) to (z + (dz / d) * push)
        }
        // Center is strictly inside AABB — eject toward closest face
        val penLeft = abs(x - b.minX)
        val penRight = abs(b.maxX - x)
        val penTop = abs(z - b.minZ)
        val penBottom = abs(b.maxZ - z)
        val m = min(min(penLeft, penRight), min(penTop, penBottom))
        return when (m) {
            penLeft -> (b.minX - r) to z
            penRight -> (b.maxX + r) to z
            penTop -> x to (b.minZ - r)
            else -> x to (b.maxZ + r)
        }
    }

    private fun pushOutFromCircle(x: Float, z: Float, r: Float, cx: Float, cz: Float, cr: Float): Pair<Float, Float> {
        val dx = x - cx
        val dz = z - cz
        val minDist = r + cr
        val distSq = dx * dx + dz * dz
        if (distSq >= minDist * minDist) return x to z
        val d = sqrt(distSq)
        if (d < 0.0001f) return (cx + minDist) to cz
        val push = minDist - d
        return (x + (dx / d) * push) to (z + (dz / d) * push)
    }

    fun WorldProp.colliderRadius(): Float = when (type) {
        com.example.domain.model.PropType.OAK_TREE,
        com.example.domain.model.PropType.CONIFER_TREE,
        com.example.domain.model.PropType.PALM_TREE,
        com.example.domain.model.PropType.DEAD_TREE -> 0.65f * scale
        com.example.domain.model.PropType.BOULDER,
        com.example.domain.model.PropType.ORE_VEIN -> 0.88f * scale
        com.example.domain.model.PropType.CRYSTAL_SPIRE,
        com.example.domain.model.PropType.LEY_MONOLITH,
        com.example.domain.model.PropType.VOLCANIC_VENT -> 0.85f * scale
        com.example.domain.model.PropType.CAMP_OUTPOST -> 1.55f * scale
        else -> 0f // Berries, herbs, reeds, ruin arches remain walkable!
    }
}
