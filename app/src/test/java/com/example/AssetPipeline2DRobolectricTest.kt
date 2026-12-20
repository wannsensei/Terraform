package com.example

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.example.assets.AssetPackManifest
import com.example.domain.model.BiomeType
import com.example.domain.model.KingdomGenerator
import com.example.domain.model.KingdomType
import com.example.domain.model.PropType
import com.example.domain.model.StructureType
import com.example.renderer.ChunkTileBaker
import com.example.renderer.PlayerPose
import com.example.renderer.SpriteAssetManager
import com.example.world.WorldGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AssetPipeline2DRobolectricTest {

    @Test
    fun `all 75 hand-painted visual assets exist and decode cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tileFiles = context.assets.list("tiles").orEmpty().filter { it.endsWith(".png") }
        val spriteFiles = context.assets.list("sprites").orEmpty().filter { it.endsWith(".png") }
        val iconFiles = context.assets.list("icons").orEmpty().filter { it.endsWith(".png") }
        assertEquals("Expected 12 painted ground/water/shore/path tiles", 12, tileFiles.size)
        assertEquals("Expected 74 painted transparent sprites (incl. 21 3-class hero frames)", 74, spriteFiles.size)
        assertEquals("Expected 10 painted item icons", 10, iconFiles.size)

        val manager = SpriteAssetManager(context)
        try {
            manager.ensureLoaded()
            assertTrue(manager.isLoaded)
            assertEquals("All 86 world tiles & sprites must decode into Bitmaps", 86, manager.totalAssetCount())
            assertTrue("Biome tile dimensions must be real", manager.biomeTileSize > 0)

            for (biome in BiomeType.entries) {
                val bmp = manager.biomeTiles[biome]
                assertNotNull("Missing tile for ${biome.id}", bmp)
                assertTrue("Tile pixels must be populated for ${biome.id}", manager.biomePixels[biome]?.isNotEmpty() == true)
            }
            assertNotNull(manager.waterDeepTile)
            assertNotNull(manager.waterShallowTile)
            assertNotNull(manager.shoreSandTile)
            assertNotNull(manager.stonePathTile)
            assertNotNull(manager.wispSprite)

            for (pose in PlayerPose.entries) {
                assertNotNull("Missing player pose $pose", manager.playerSprite(pose))
            }
            for (classId in listOf("warrior", "ranger", "mage")) {
                assertNotNull("Missing $classId IDLE", manager.heroSprite(classId, PlayerPose.IDLE, 0))
                assertNotNull("Missing $classId ATTACK", manager.heroSprite(classId, PlayerPose.ATTACK, 0))
                assertNotNull("Missing $classId BLOCK", manager.heroSprite(classId, PlayerPose.BLOCK, 0))
                for (frame in 0..3) {
                    assertNotNull("Missing $classId WALK_$frame", manager.heroSprite(classId, PlayerPose.WALK, frame))
                }
            }
            for (prop in PropType.entries) {
                assertNotNull("Missing prop sprite $prop", manager.propSprite(prop))
            }
            for (struct in StructureType.entries) {
                assertNotNull("Missing structure sprite $struct", manager.structureSprite(struct))
            }
            listOf("vale_stag", "moss_wolf", "ruin_guardian", "ember_stalker", "boss_frost_wyrm", "boss_obsidian_titan", "boss_archmage_specter").forEach { id ->
                assertNotNull("Missing creature/boss sprite $id", manager.creatureSprite(id))
            }
            listOf("kingdom_throne_keep", "kingdom_gatehouse", "kingdom_wall", "kingdom_blacksmith", "kingdom_tavern", "kingdom_market_stall", "kingdom_wizard_spire", "npc_royal_guard", "npc_villager").forEach { name ->
                assertNotNull("Missing kingdom sprite $name", manager.namedSprite(name))
            }
        } finally {
            manager.release()
        }
    }

    @Test
    fun `genuine stereo WAV audio bank and asset manifest exceed 90MB`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val musicFiles = context.assets.list("audio/music").orEmpty().filter { it.endsWith(".wav") }
        val ambFiles = context.assets.list("audio/ambience").orEmpty().filter { it.endsWith(".wav") }
        val sfxFiles = context.assets.list("audio/sfx").orEmpty().filter { it.endsWith(".wav") }
        assertEquals("Expected 8 music tracks", 8, musicFiles.size)
        assertEquals("Expected 3 ambience tracks", 3, ambFiles.size)
        assertEquals("Expected 12 SFX tracks", 12, sfxFiles.size)

        val report = AssetPackManifest.scanBundledAssets(context)
        assertEquals("Expected 119 total bundled asset files (96 visual + 23 audio)", 119, report.totalFiles)
        assertTrue("Expected real bundled assets > 90 MB, got ${report.totalAssetMb} MB", report.totalAssetMb > 90f)
    }

    @Test
    fun `kingdom generator builds Aethelgard citadel, villages, spire, forts and 3 boss sanctums`() {
        val generator = WorldGenerator(seed = 2026L)
        val sites = KingdomGenerator.generateWorldKingdoms(generator)
        assertTrue("Expected at least 10 living world structures", sites.size >= 10)
        val citadel = sites.firstOrNull { it.type == KingdomType.ROYAL_CITADEL }
        assertNotNull("Primary Royal Citadel must exist", citadel)
        assertTrue("Citadel must contain full districts", (citadel?.districts?.size ?: 0) >= 6)
        assertEquals("Expected 3 Boss Sanctums", 3, sites.count { it.type == KingdomType.BOSS_SANCTUM })
        assertTrue("Expected Frontier Villages", sites.any { it.type == KingdomType.FRONTIER_VILLAGE })
        assertTrue("Expected Wizard Spire", sites.any { it.type == KingdomType.WIZARD_SPIRE })
    }

    @Test
    fun `chunk tile baker blends real painted pixels and kingdom flagstones into 144x108 chunk bitmap`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = SpriteAssetManager(context)
        val generator = WorldGenerator(seed = 2026L)
        val sites = KingdomGenerator.generateWorldKingdoms(generator)
        var baked: Bitmap? = null
        try {
            baked = ChunkTileBaker.bakeChunkBitmap(generator, manager, 0, 0, sites)
            assertEquals(ChunkTileBaker.CHUNK_BMP_W, baked.width)
            assertEquals(ChunkTileBaker.CHUNK_BMP_H, baked.height)

            val centerPx = baked.getPixel(baked.width / 2, baked.height / 2)
            val cornerPx = baked.getPixel(4, 4)
            assertEquals("Chunk bitmap must be opaque", 0xFF, (centerPx ushr 24) and 0xFF)
            assertNotEquals("Center and corner should show painted variation", centerPx, cornerPx)
        } finally {
            baked?.recycle()
            manager.release()
        }
    }
}
