package com.example

import com.example.domain.catalog.GameCatalog
import com.example.domain.model.CloakColor
import com.example.domain.model.DistrictType
import com.example.domain.model.HeroClass
import com.example.domain.model.KingdomGenerator
import com.example.domain.model.KingdomType
import com.example.domain.model.PropType
import com.example.gameplay.HarvestToolKind
import com.example.gameplay.HarvestingSystem
import com.example.world.WorldCollisionSolver
import com.example.world.WorldGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhysicsAndKingdomTest {

    @Test
    fun `aethelgard is compact 96x96m with 16 wall colliders waystone portal and 20 plus named npcs`() {
        val gen = WorldGenerator(12345L)
        val sites = KingdomGenerator.generateWorldKingdoms(gen)
        val citadel = sites.first { it.type == KingdomType.ROYAL_CITADEL }

        assertEquals(48f, citadel.radius, 0.01f)
        assertEquals(48f, citadel.gateZSouth ?: 0f, 0.01f)
        assertEquals(16, citadel.wallColliders.size)
        assertTrue(
            "Aethelgard must feature a central Waystone Portal",
            citadel.districts.any { it.district == DistrictType.WAYSTONE_PORTAL }
        )

        val sanctums = sites.filter { it.type == KingdomType.BOSS_SANCTUM }
        assertEquals("Expected 3 boss dungeon sanctums", 3, sanctums.size)
        assertTrue(
            "Every boss sanctum must have a return Waystone Portal",
            sanctums.all { s -> s.districts.any { it.district == DistrictType.WAYSTONE_PORTAL } }
        )

        val npcs = KingdomGenerator.generateAmbientNpcs(sites, gen)
        val friendlyInCitadel = npcs.filter {
            it.isFriendly && it.displayName.isNotEmpty() && it.id.startsWith(citadel.id)
        }
        val hostiles = npcs.filter { !it.isFriendly }

        assertTrue("Expected >= 20 named friendly NPCs in/guarding Aethelgard, got ${friendlyInCitadel.size}", friendlyInCitadel.size >= 20)
        assertTrue("Expected hostile bandits/cultists at bandit forts, got ${hostiles.size}", hostiles.size >= 6)

        val solver = WorldCollisionSolver().apply { rebuildStaticKingdomColliders(sites) }
        val guards = npcs.filter { it.roleTag == "Guard" && it.id.startsWith(citadel.id) }
        for (g in guards) {
            assertFalse("Guard ${g.displayName} spawned inside solid obstacle at (${g.x}, ${g.z})", solver.isInsideStaticObstacle(g.x, g.z, 0.55f))
        }
    }

    @Test
    fun `all 4 curtain walls and gatehouse side pillars block clipping while open arches allow passage`() {
        val gen = WorldGenerator(777L)
        val sites = KingdomGenerator.generateWorldKingdoms(gen)
        val solver = WorldCollisionSolver().apply { rebuildStaticKingdomColliders(sites) }
        val flatGround = { _: Float, _: Float -> 5f }

        fun move(sx: Float, sz: Float, tx: Float, tz: Float): Pair<Float, Float> =
            solver.resolveMove(sx, sz, tx, tz, 0.65f, emptyList(), emptyList(), flatGround, blockDeepWater = true)

        // South wall (z = 48) & pillars (gateHalf = 6, pillarWidth = 6.2)
        assertTrue("South wall must block", move(-25f, 58f, -25f, 38f).second > 49.5f)
        assertTrue("South gate west pillar must block", move(-9f, 58f, -9f, 38f).second > 50f)
        assertTrue("South gate east pillar must block", move(9f, 58f, 9f, 38f).second > 50f)
        assertTrue("South gate center arch must allow passage", move(0f, 58f, 0f, 38f).second < 40f)

        // North wall (z = -48) & arch (opens cleanly into courtyard north of Throne Keep back wall at z=-40.52)
        assertTrue("North wall must block", move(25f, -58f, 25f, -38f).second < -50f)
        assertTrue("North gate center arch must allow passage", move(0f, -58f, 0f, -43f).second > -44f)
        assertTrue("Throne keep back wall must stop passage", move(0f, -58f, 0f, -36f).second < -40.5f)

        // West wall (x = -48) & arch (z = 0)
        assertTrue("West wall must block", move(-58f, 25f, -38f, 25f).first < -50f)
        assertTrue("West gate center arch must allow passage", move(-58f, 0f, -38f, 0f).first > -40f)

        // East wall (x = 48) & arch (z = 0)
        assertTrue("East wall must block", move(58f, 25f, 38f, 25f).first > 50f)
        assertTrue("East gate center arch must allow passage", move(58f, 0f, 38f, 0f).first < 40f)
    }

    @Test
    fun `harvesting enforces logical tools and multi hit felling`() {
        val hero = GameCatalog.createStarterPlayer(0f, 3f, 24f, "Raka", HeroClass.WARRIOR, CloakColor.CRIMSON)

        // Trees require AXE; Ore/Boulders require PICKAXE; Berries/Twigs are hand-gatherable
        assertEquals(HarvestToolKind.AXE, HarvestingSystem.requiredToolFor(PropType.OAK_TREE))
        assertEquals(HarvestToolKind.PICKAXE, HarvestingSystem.requiredToolFor(PropType.ORE_VEIN))
        assertEquals(HarvestToolKind.PICKAXE, HarvestingSystem.requiredToolFor(PropType.BOULDER))
        assertEquals(HarvestToolKind.NONE, HarvestingSystem.requiredToolFor(PropType.BERRY_BUSH))
        assertEquals(HarvestToolKind.NONE, HarvestingSystem.requiredToolFor(PropType.HERB_PATCH))

        // Bare-handed cannot fell trees or mine ore
        assertEquals(0, HarvestingSystem.bestToolTier(hero, HarvestToolKind.AXE))
        assertEquals(0, HarvestingSystem.bestToolTier(hero, HarvestToolKind.PICKAXE))
        assertEquals(1, HarvestingSystem.bestToolTier(hero, HarvestToolKind.NONE))

        // Stone tools unlock tier 1 (3 hits)
        hero.addItem("stone_axe", 1)
        hero.addItem("stone_pickaxe", 1)
        assertEquals(1, HarvestingSystem.bestToolTier(hero, HarvestToolKind.AXE))
        assertEquals(3, HarvestingSystem.hitsRequired(PropType.OAK_TREE, 1))
        assertEquals(3, HarvestingSystem.hitsRequired(PropType.ORE_VEIN, 1))

        // Iron tools unlock tier 2 (2 hits + bonus yield)
        hero.addItem("iron_axe", 1)
        assertEquals(2, HarvestingSystem.bestToolTier(hero, HarvestToolKind.AXE))
        assertEquals(2, HarvestingSystem.hitsRequired(PropType.OAK_TREE, 2))
        assertTrue(HarvestingSystem.yieldFor(PropType.OAK_TREE, 2, 0) > HarvestingSystem.yieldFor(PropType.OAK_TREE, 1, 0))
    }

    @Test
    fun `bandit fort stone wall blocks clipping solidly`() {
        val gen = WorldGenerator(555L)
        val sites = KingdomGenerator.generateWorldKingdoms(gen)
        val fort = sites.first { it.type == KingdomType.BANDIT_FORT }
        val solver = WorldCollisionSolver().apply { rebuildStaticKingdomColliders(sites) }
        val flatGround = { _: Float, _: Float -> 5f }

        val res = solver.resolveMove(
            startX = fort.centerX, startZ = fort.centerZ - 4f,
            targetX = fort.centerX, targetZ = fort.centerZ - 20f,
            entityRadius = 0.65f, props = emptyList(), structures = emptyList(),
            heightSampler = flatGround, blockDeepWater = true
        )
        assertTrue("Bandit fort wall must stop hero at z > fort.z - 9.5, got ${res.second}", res.second > fort.centerZ - 9.5f)
    }

    @Test
    fun `deep water blocks entity movement`() {
        val solver = WorldCollisionSolver()
        val deepWater = { _: Float, z: Float -> if (z < -10f) WorldGenerator.WATER_LEVEL - 2.0f else WorldGenerator.WATER_LEVEL + 2.0f }

        val res = solver.resolveMove(
            startX = 0f, startZ = -8f,
            targetX = 0f, targetZ = -16f,
            entityRadius = 0.65f,
            props = emptyList(),
            structures = emptyList(),
            heightSampler = deepWater,
            blockDeepWater = true
        )
        assertTrue("Deep water should prevent walking past shore, ended at z=${res.second}", res.second >= -10.5f)
    }

    @Test
    fun `sparse rng world generation reduces clutter drastically`() {
        val gen = WorldGenerator(4242L)
        var totalProps = 0
        var chunksChecked = 0
        for (cz in 1..4) {
            for (cx in 2..5) {
                totalProps += gen.generateChunkProps(com.example.domain.model.ChunkCoord(cx, cz), emptySet()).size
                chunksChecked++
            }
        }
        val avg = totalProps.toFloat() / chunksChecked
        assertTrue("Expected sparse realistic RNG props (< 5 avg per chunk), got $avg", avg < 5.0f)
    }

    @Test
    fun `starter hero begins unequipped with class tailored stats and cloak`() {
        val mage = GameCatalog.createStarterPlayer(0f, 3f, 0f, "Lyra", HeroClass.MAGE, CloakColor.ARCANE)
        assertNull("Starter weapon must be unequipped inside bag", mage.equippedWeaponId)
        assertNull("Starter cloak must be unequipped inside bag", mage.equippedArmorId)
        assertEquals("Lyra", mage.heroName)
        assertEquals(HeroClass.MAGE.id, mage.heroClassId)
        assertEquals(CloakColor.ARCANE.id, mage.cloakColorId)
        assertEquals(HeroClass.MAGE.baseEssence, mage.maxEssence, 0.01f)
        assertTrue("Starter weapon should be in inventory", mage.itemCount(HeroClass.MAGE.starterWeaponId) >= 1)
        assertTrue("Starter cloak should be in inventory", mage.itemCount("traveler_cloak") >= 1)
        assertFalse("Should not start with royal charter", mage.itemCount("royal_charter") > 0)
    }
}
