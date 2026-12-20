package com.example.renderer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.domain.model.BiomeType
import com.example.domain.model.PropType
import com.example.domain.model.StructureType
import java.io.IOException

enum class PlayerPose { IDLE, WALK, ATTACK, BLOCK }

data class HeroClassSpriteSet(
    val idle: Bitmap? = null,
    val walkFrames: List<Bitmap> = emptyList(),
    val attack: Bitmap? = null,
    val block: Bitmap? = null
)

/**
 * Loads and caches all genuine hand-painted 2D PNG tiles and transparent sprites from APK assets/.
 * Every world surface, tree, landmark, building, class hero pose, and creature uses real artwork here.
 */
class SpriteAssetManager(private val context: Context) {

    @Volatile
    var isLoaded: Boolean = false
        private set

    val biomeTiles = mutableMapOf<BiomeType, Bitmap>()
    var waterDeepTile: Bitmap? = null
        private set
    var waterShallowTile: Bitmap? = null
        private set
    var shoreSandTile: Bitmap? = null
        private set
    var stonePathTile: Bitmap? = null
        private set

    // Raw ARGB pixel arrays for ultra-fast deterministic biome-blended chunk baking on CPU worker thread
    val biomePixels = mutableMapOf<BiomeType, IntArray>()
    var biomeTileSize: Int = 0
        private set
    var waterDeepPixels: IntArray = IntArray(0)
        private set
    var waterShallowPixels: IntArray = IntArray(0)
        private set
    var shoreSandPixels: IntArray = IntArray(0)
        private set
    var stonePathPixels: IntArray = IntArray(0)
        private set

    private val propSprites = mutableMapOf<PropType, Bitmap>()
    private val structureSprites = mutableMapOf<StructureType, Bitmap>()
    private val creatureSprites = mutableMapOf<String, Bitmap>()
    private val playerSprites = mutableMapOf<PlayerPose, Bitmap>()
    private val classHeroSprites = mutableMapOf<String, HeroClassSpriteSet>()
    private val namedSprites = mutableMapOf<String, Bitmap>()
    private val iconSprites = mutableMapOf<String, Bitmap>()
    var wispSprite: Bitmap? = null
        private set

    // Cached horizontally mirrored bitmaps to avoid matrix flipping allocation every frame
    private val flippedCache = mutableMapOf<Bitmap, Bitmap>()

    @Synchronized
    fun ensureLoaded() {
        if (isLoaded) return

        // 1. Load seamless ground/water/shore tiles + extract pixel arrays for seamless chunk blending
        for (biome in BiomeType.entries) {
            val bmp = loadBitmap("tiles/tile_${biome.id}.png") ?: continue
            biomeTiles[biome] = bmp
            val size = bmp.width
            if (biomeTileSize == 0) biomeTileSize = size
            val px = IntArray(bmp.width * bmp.height)
            bmp.getPixels(px, 0, bmp.width, 0, 0, bmp.width, bmp.height)
            biomePixels[biome] = px
        }

        waterDeepTile = loadBitmap("tiles/tile_water_deep.png")?.also { bmp ->
            waterDeepPixels = IntArray(bmp.width * bmp.height).also { bmp.getPixels(it, 0, bmp.width, 0, 0, bmp.width, bmp.height) }
        }
        waterShallowTile = loadBitmap("tiles/tile_water_shallow.png")?.also { bmp ->
            waterShallowPixels = IntArray(bmp.width * bmp.height).also { bmp.getPixels(it, 0, bmp.width, 0, 0, bmp.width, bmp.height) }
        }
        shoreSandTile = loadBitmap("tiles/tile_shore_sand.png")?.also { bmp ->
            shoreSandPixels = IntArray(bmp.width * bmp.height).also { bmp.getPixels(it, 0, bmp.width, 0, 0, bmp.width, bmp.height) }
        }
        stonePathTile = loadBitmap("tiles/tile_stone_path.png")?.also { bmp ->
            stonePathPixels = IntArray(bmp.width * bmp.height).also { bmp.getPixels(it, 0, bmp.width, 0, 0, bmp.width, bmp.height) }
        }

        // 2. Load flora, rock, crystal & landmark sprites
        loadBitmap("sprites/prop_oak_tree.png")?.let { propSprites[PropType.OAK_TREE] = it }
        loadBitmap("sprites/prop_conifer_tree.png")?.let { propSprites[PropType.CONIFER_TREE] = it }
        loadBitmap("sprites/prop_palm_tree.png")?.let { propSprites[PropType.PALM_TREE] = it }
        loadBitmap("sprites/prop_dead_tree.png")?.let { propSprites[PropType.DEAD_TREE] = it }
        loadBitmap("sprites/prop_reed_cluster.png")?.let { propSprites[PropType.REED_CLUSTER] = it }
        loadBitmap("sprites/prop_crystal_spire.png")?.let { propSprites[PropType.CRYSTAL_SPIRE] = it }
        loadBitmap("sprites/prop_boulder.png")?.let { propSprites[PropType.BOULDER] = it }
        loadBitmap("sprites/prop_herb_patch.png")?.let { propSprites[PropType.HERB_PATCH] = it }
        loadBitmap("sprites/prop_berry_bush.png")?.let { propSprites[PropType.BERRY_BUSH] = it }
        loadBitmap("sprites/prop_ore_vein.png")?.let { propSprites[PropType.ORE_VEIN] = it }
        loadBitmap("sprites/prop_ruin_arch.png")?.let { propSprites[PropType.RUIN_ARCH] = it }
        loadBitmap("sprites/prop_camp_outpost.png")?.let { propSprites[PropType.CAMP_OUTPOST] = it }
        loadBitmap("sprites/prop_ley_monolith.png")?.let { propSprites[PropType.LEY_MONOLITH] = it }
        loadBitmap("sprites/prop_volcanic_vent.png")?.let { propSprites[PropType.VOLCANIC_VENT] = it }

        // 3. Load modular building & functional structure sprites
        loadBitmap("sprites/struct_foundation.png")?.let { structureSprites[StructureType.FOUNDATION] = it }
        loadBitmap("sprites/struct_arch_wall.png")?.let { structureSprites[StructureType.ARCH_WALL] = it }
        loadBitmap("sprites/struct_doorway.png")?.let { structureSprites[StructureType.DOORWAY] = it }
        loadBitmap("sprites/struct_pitched_roof.png")?.let { structureSprites[StructureType.PITCHED_ROOF] = it }
        loadBitmap("sprites/struct_campfire.png")?.let { structureSprites[StructureType.CAMPFIRE] = it }
        loadBitmap("sprites/struct_storage_chest.png")?.let { structureSprites[StructureType.STORAGE_CHEST] = it }
        loadBitmap("sprites/struct_workbench.png")?.let { structureSprites[StructureType.WORKBENCH] = it }
        loadBitmap("sprites/struct_alchemy_altar.png")?.let { structureSprites[StructureType.ALCHEMY_ALTAR] = it }

        // 4. Load legacy fallback player poses + 3 unique class hero sprite sets (4-frame walk cycle + idle/attack/block!)
        loadBitmap("sprites/player_idle.png")?.let { playerSprites[PlayerPose.IDLE] = it }
        loadBitmap("sprites/player_walk.png")?.let { playerSprites[PlayerPose.WALK] = it }
        loadBitmap("sprites/player_attack.png")?.let { playerSprites[PlayerPose.ATTACK] = it }
        loadBitmap("sprites/player_block.png")?.let { playerSprites[PlayerPose.BLOCK] = it }

        for (clsId in listOf("warrior", "ranger", "mage")) {
            val idleBmp = loadBitmap("sprites/hero_${clsId}_idle.png")
            val walkFrames = (0..3).mapNotNull { idx -> loadBitmap("sprites/hero_${clsId}_walk_${idx}.png") }
            val attackBmp = loadBitmap("sprites/hero_${clsId}_attack.png")
            val blockBmp = loadBitmap("sprites/hero_${clsId}_block.png")
            classHeroSprites[clsId] = HeroClassSpriteSet(
                idle = idleBmp,
                walkFrames = walkFrames,
                attack = attackBmp,
                block = blockBmp
            )
        }

        loadBitmap("sprites/creature_vale_stag.png")?.let { creatureSprites["vale_stag"] = it }
        loadBitmap("sprites/creature_moss_wolf.png")?.let { creatureSprites["moss_wolf"] = it }
        loadBitmap("sprites/creature_ruin_guardian.png")?.let { creatureSprites["ruin_guardian"] = it }
        loadBitmap("sprites/creature_ember_stalker.png")?.let { creatureSprites["ember_stalker"] = it }
        wispSprite = loadBitmap("sprites/creature_arcane_wisp.png")

        // 5. Load Kingdom architecture, NPC, enemy & towering regional boss sprites
        val extraNames = listOf(
            "kingdom_wall", "kingdom_gatehouse", "kingdom_throne_keep", "kingdom_watchtower",
            "kingdom_blacksmith", "kingdom_tavern", "kingdom_market_stall", "kingdom_wizard_spire",
            "kingdom_banner", "kingdom_fountain", "kingdom_well", "kingdom_lantern",
            "kingdom_cart", "dungeon_portal", "prop_war_banner",
            "npc_royal_guard", "npc_villager", "enemy_bandit", "enemy_cultist",
            "boss_frost_wyrm", "boss_obsidian_titan", "boss_archmage_specter"
        )
        for (name in extraNames) {
            loadBitmap("sprites/$name.png")?.let { bmp ->
                namedSprites[name] = bmp
                if (name.startsWith("boss_")) {
                    creatureSprites[name] = bmp
                }
            }
        }

        // 6. Load hand-painted item icons for crisp in-world pickup indicators
        val iconNames = listOf(
            "icon_timber.png", "icon_iron_ore.png", "icon_essence_shard.png",
            "icon_wild_berry.png", "icon_healing_tonic.png", "icon_essence_elixir.png",
            "icon_iron_blade.png", "icon_obsidian_edge.png", "icon_arcane_staff.png",
            "icon_royal_crown.png"
        )
        for (icon in iconNames) {
            loadBitmap("icons/$icon")?.let { iconSprites[icon] = it }
        }

        isLoaded = true
    }

    fun propSprite(type: PropType): Bitmap? = propSprites[type]
    fun structureSprite(type: StructureType): Bitmap? = structureSprites[type]
    fun creatureSprite(speciesId: String): Bitmap? = creatureSprites[speciesId] ?: namedSprites[speciesId] ?: creatureSprites["vale_stag"]
    fun playerSprite(pose: PlayerPose): Bitmap? = playerSprites[pose] ?: playerSprites[PlayerPose.IDLE]
    fun heroSprite(classId: String, pose: PlayerPose, walkFrameIndex: Int = 0): Bitmap? {
        val set = classHeroSprites[classId] ?: classHeroSprites["ranger"]
        val candidate = when (pose) {
            PlayerPose.IDLE -> set?.idle
            PlayerPose.WALK -> set?.walkFrames?.takeIf { it.isNotEmpty() }?.let { frames ->
                frames[((walkFrameIndex % frames.size) + frames.size) % frames.size]
            } ?: set?.idle
            PlayerPose.ATTACK -> set?.attack ?: set?.idle
            PlayerPose.BLOCK -> set?.block ?: set?.idle
        }
        return candidate ?: playerSprite(pose)
    }
    fun namedSprite(name: String): Bitmap? = namedSprites[name]
    fun iconSprite(fileName: String?): Bitmap? = fileName?.let { iconSprites[it] }

    fun totalAssetCount(): Int =
        biomeTiles.size +
            listOfNotNull(waterDeepTile, waterShallowTile, shoreSandTile, stonePathTile, wispSprite).size +
            propSprites.size + structureSprites.size + creatureSprites.values.toSet().size +
            playerSprites.size + classHeroSprites.values.sumOf {
                it.walkFrames.size + listOfNotNull(it.idle, it.attack, it.block).size
            } + (namedSprites.values.toSet() - creatureSprites.values.toSet()).size

    fun flippedHorizontal(src: Bitmap): Bitmap {
        return flippedCache.getOrPut(src) {
            val matrix = android.graphics.Matrix().apply { preScale(-1f, 1f) }
            Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
        }
    }

    private fun loadBitmap(assetPath: String): Bitmap? {
        return try {
            context.assets.open(assetPath).use { stream ->
                val opts = BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                    inScaled = false
                }
                BitmapFactory.decodeStream(stream, null, opts)
            }
        } catch (_: IOException) {
            null
        }
    }

    @Synchronized
    fun release() {
        flippedCache.values.forEach { if (!it.isRecycled) it.recycle() }
        flippedCache.clear()
        biomeTiles.values.forEach { if (!it.isRecycled) it.recycle() }
        biomeTiles.clear()
        biomePixels.clear()
        listOfNotNull(waterDeepTile, waterShallowTile, shoreSandTile, stonePathTile, wispSprite)
            .forEach { if (!it.isRecycled) it.recycle() }
        waterDeepTile = null
        waterShallowTile = null
        shoreSandTile = null
        stonePathTile = null
        wispSprite = null
        propSprites.values.forEach { if (!it.isRecycled) it.recycle() }
        propSprites.clear()
        structureSprites.values.forEach { if (!it.isRecycled) it.recycle() }
        structureSprites.clear()
        creatureSprites.values.forEach { if (!it.isRecycled) it.recycle() }
        creatureSprites.clear()
        namedSprites.values.forEach { if (!it.isRecycled) it.recycle() }
        namedSprites.clear()
        playerSprites.values.forEach { if (!it.isRecycled) it.recycle() }
        playerSprites.clear()
        classHeroSprites.values.forEach { set ->
            set.idle?.takeIf { !it.isRecycled }?.recycle()
            set.attack?.takeIf { !it.isRecycled }?.recycle()
            set.block?.takeIf { !it.isRecycled }?.recycle()
            set.walkFrames.forEach { if (!it.isRecycled) it.recycle() }
        }
        classHeroSprites.clear()
        iconSprites.values.forEach { if (!it.isRecycled) it.recycle() }
        iconSprites.clear()
        isLoaded = false
    }
}
