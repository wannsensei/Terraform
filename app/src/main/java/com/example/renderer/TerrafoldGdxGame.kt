package com.example.renderer

import android.graphics.Bitmap
import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Animation
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.utils.Array as GdxArray
import com.example.domain.catalog.GameCatalog
import com.example.domain.model.BiomeType
import com.example.domain.model.ChunkCoord
import com.example.domain.model.CreatureAiState
import com.example.domain.model.DistrictType
import com.example.domain.model.PropType
import com.example.domain.model.StructureType
import com.example.domain.model.WeatherType
import com.example.localization.AppLanguage
import com.example.world.WorldGenerator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private class GdxHeroAnimSet(
    val idle: TextureRegion,
    val walk: Animation<TextureRegion>,
    val attack: TextureRegion,
    val block: TextureRegion
)

private class GdxDrawItem {
    var sortZ = 0f
    var wx = 0f
    var wy = 0f
    var wz = 0f
    var region: TextureRegion? = null
    var targetWidthM = 2f
    var anchorY = 0.88f
    var shadowRadiusM = 0.7f
    var flipX = false
    var bobPx = 0f
    var leanDeg = 0f
    var hitFlash = false
    var hpRatio = -1f
    var isBoss = false
    var isAlly = false
    var isHero = false
    var isGhost = false
    var ghostValid = false
    var ringColorArgb = 0
    var glowType = 0
    var telegraphPulse = 0f
}

/**
 * Genuine libGDX OpenGL ES 2.0 2D 3/4 oblique game renderer for TERRAFOLD.
 * Uses OrthographicCamera, SpriteBatch (depth-sorted), Animation<TextureRegion> (real 4-frame
 * walk cycles for Warrior/Ranger/Mage), ShapeRenderer (shadows, VFX, weather, waypoint arrow),
 * and BitmapFont (NPC nameplates & floating combat text).
 *
 * Coordinate convention (Y-up in libGDX world pixels):
 *   screenX =  worldX * PPM_X
 *   screenY = -worldZ * PPM_Z + (worldY - WATER_LEVEL) * PPM_Y
 */
class TerrafoldGdxGame(
    private val engine: Terrafold2DEngine
) : ApplicationAdapter() {

    private lateinit var camera: OrthographicCamera
    private lateinit var batch: SpriteBatch
    private lateinit var shapes: ShapeRenderer
    private lateinit var font: BitmapFont
    private val layout = GlyphLayout()

    private val ownedTextures = mutableListOf<Texture>()
    private val chunkTextures = mutableMapOf<ChunkCoord, Texture>()
    private val heroAnims = mutableMapOf<String, GdxHeroAnimSet>()
    private val propRegions = mutableMapOf<PropType, TextureRegion>()
    private val structRegions = mutableMapOf<StructureType, TextureRegion>()
    private val creatureRegions = mutableMapOf<String, TextureRegion>()
    private val namedRegions = mutableMapOf<String, TextureRegion>()
    private val iconRegions = mutableMapOf<String, TextureRegion>()
    private var wispRegion: TextureRegion? = null
    private var fallbackHero: TextureRegion? = null

    private val drawPool = ArrayList<GdxDrawItem>(512)
    private val drawQueue = ArrayList<GdxDrawItem>(512)
    private var poolIdx = 0

    private val ppmX = 36f
    private val ppmZ = 27f // 0.75 oblique 3/4 tilt!
    private val ppmY = 14f

    private var camX = 0f
    private var camY = 0f
    private var timeSec = 0f
    private var frameCount = 0
    private var fpsAccum = 0f
    private val tmpColor = Color()
    private val overlayMatrix = Matrix4()

    override fun create() {
        camera = OrthographicCamera()
        camera.setToOrtho(false, Gdx.graphics.width.toFloat(), Gdx.graphics.height.toFloat())
        batch = SpriteBatch(2048)
        shapes = ShapeRenderer(2048)
        font = BitmapFont().apply {
            region.texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
            data.setScale(1.35f)
        }
        loadTextures()
    }

    private fun loadTexture(assetPath: String, crispPixel: Boolean = true): Texture? {
        return try {
            val fh = Gdx.files.internal(assetPath)
            if (!fh.exists()) return null
            val tex = Texture(fh)
            val filter = if (crispPixel) Texture.TextureFilter.Nearest else Texture.TextureFilter.Linear
            tex.setFilter(filter, filter)
            ownedTextures.add(tex)
            tex
        } catch (_: Throwable) {
            null
        }
    }

    private fun loadRegion(assetPath: String, crispPixel: Boolean = true): TextureRegion? =
        loadTexture(assetPath, crispPixel)?.let { TextureRegion(it) }

    private fun loadTextures() {
        // 1. Load 3 unique hero class animation sets (4-frame walk Animation<TextureRegion>!)
        fallbackHero = loadRegion("sprites/player_idle.png", crispPixel = true)
        for (clsId in listOf("warrior", "ranger", "mage")) {
            val idle = loadRegion("sprites/hero_${clsId}_idle.png", crispPixel = true) ?: fallbackHero ?: continue
            val atk = loadRegion("sprites/hero_${clsId}_attack.png", crispPixel = true) ?: idle
            val blk = loadRegion("sprites/hero_${clsId}_block.png", crispPixel = true) ?: idle
            val frames = GdxArray<TextureRegion>()
            for (i in 0..3) {
                loadRegion("sprites/hero_${clsId}_walk_${i}.png", crispPixel = true)?.let { frames.add(it) }
            }
            if (frames.size == 0) frames.add(idle)
            val walkAnim = Animation(0.14f, frames, Animation.PlayMode.LOOP)
            heroAnims[clsId] = GdxHeroAnimSet(idle, walkAnim, atk, blk)
        }

        // 2. Props
        mapOf(
            PropType.OAK_TREE to "prop_oak_tree",
            PropType.CONIFER_TREE to "prop_conifer_tree",
            PropType.PALM_TREE to "prop_palm_tree",
            PropType.DEAD_TREE to "prop_dead_tree",
            PropType.REED_CLUSTER to "prop_reed_cluster",
            PropType.CRYSTAL_SPIRE to "prop_crystal_spire",
            PropType.BOULDER to "prop_boulder",
            PropType.HERB_PATCH to "prop_herb_patch",
            PropType.BERRY_BUSH to "prop_berry_bush",
            PropType.ORE_VEIN to "prop_ore_vein",
            PropType.RUIN_ARCH to "prop_ruin_arch",
            PropType.CAMP_OUTPOST to "prop_camp_outpost",
            PropType.LEY_MONOLITH to "prop_ley_monolith",
            PropType.VOLCANIC_VENT to "prop_volcanic_vent"
        ).forEach { (type, name) -> loadRegion("sprites/$name.png", crispPixel = false)?.let { propRegions[type] = it } }

        // 3. Structures
        mapOf(
            StructureType.FOUNDATION to "struct_foundation",
            StructureType.ARCH_WALL to "struct_arch_wall",
            StructureType.DOORWAY to "struct_doorway",
            StructureType.PITCHED_ROOF to "struct_pitched_roof",
            StructureType.CAMPFIRE to "struct_campfire",
            StructureType.STORAGE_CHEST to "struct_storage_chest",
            StructureType.WORKBENCH to "struct_workbench",
            StructureType.ALCHEMY_ALTAR to "struct_alchemy_altar"
        ).forEach { (type, name) -> loadRegion("sprites/$name.png", crispPixel = false)?.let { structRegions[type] = it } }

        // 4. Creatures & Bosses
        listOf("vale_stag", "moss_wolf", "ruin_guardian", "ember_stalker").forEach { id ->
            loadRegion("sprites/creature_$id.png", crispPixel = false)?.let { creatureRegions[id] = it }
        }
        wispRegion = loadRegion("sprites/creature_arcane_wisp.png", crispPixel = false)

        // 5. Kingdom buildings, NPCs, enemies & regional bosses
        val extraNames = listOf(
            "kingdom_wall", "kingdom_gatehouse", "kingdom_throne_keep", "kingdom_watchtower",
            "kingdom_blacksmith", "kingdom_tavern", "kingdom_market_stall", "kingdom_wizard_spire",
            "kingdom_banner", "kingdom_fountain", "kingdom_well", "kingdom_lantern",
            "kingdom_cart", "dungeon_portal", "prop_war_banner",
            "npc_royal_guard", "npc_villager", "enemy_bandit", "enemy_cultist",
            "boss_frost_wyrm", "boss_obsidian_titan", "boss_archmage_specter"
        )
        for (name in extraNames) {
            loadRegion("sprites/$name.png", crispPixel = false)?.let { reg ->
                namedRegions[name] = reg
                if (name.startsWith("boss_")) creatureRegions[name] = reg
            }
        }

        // 6. Item icons for in-world loot badges
        listOf(
            "icon_timber.png", "icon_iron_ore.png", "icon_essence_shard.png",
            "icon_wild_berry.png", "icon_healing_tonic.png", "icon_essence_elixir.png",
            "icon_iron_blade.png", "icon_obsidian_edge.png", "icon_arcane_staff.png",
            "icon_royal_crown.png"
        ).forEach { fn -> loadRegion("icons/$fn", crispPixel = true)?.let { iconRegions[fn] = it } }
    }

    override fun resize(width: Int, height: Int) {
        camera.setToOrtho(false, width.toFloat(), height.toFloat())
    }

    private fun toGx(wx: Float): Float = wx * ppmX
    private fun toGy(wx: Float, wy: Float, wz: Float): Float = -wz * ppmZ + (wy - WorldGenerator.WATER_LEVEL) * ppmY

    private fun acquire(): GdxDrawItem {
        if (poolIdx >= drawPool.size) drawPool.add(GdxDrawItem())
        return drawPool[poolIdx++]
    }

    private fun flushChunkUploads() {
        if (engine.clearRequested) {
            engine.clearRequested = false
            chunkTextures.values.forEach { it.dispose() }
            chunkTextures.clear()
        }
        val remIt = engine.pendingRemovals.iterator()
        while (remIt.hasNext()) {
            val c = remIt.next()
            remIt.remove()
            chunkTextures.remove(c)?.dispose()
        }
        val snap = engine.snapshot
        val heroCx = if (snap != null) (snap.player.x / WorldGenerator.CHUNK_SIZE) else 0f
        val heroCz = if (snap != null) (snap.player.z / WorldGenerator.CHUNK_SIZE) else 0f
        val orderedKeys = engine.pendingUploads.keys.sortedBy { c ->
            val dx = (c.cx + 0.5f) - heroCx
            val dz = (c.cz + 0.5f) - heroCz
            dx * dx + dz * dz
        }
        var uploaded = 0
        for (coord in orderedKeys) {
            if (uploaded >= 8) break
            val removed = engine.pendingUploads.remove(coord) ?: continue
            if (!removed.isRecycled) {
                val tex = bitmapToTexture(removed)
                removed.recycle()
                if (tex != null) {
                    chunkTextures.put(coord, tex)?.dispose()
                }
            }
            uploaded++
        }
    }

    private fun bitmapToTexture(bmp: Bitmap): Texture? {
        return try {
            val w = bmp.width
            val h = bmp.height
            val argb = IntArray(w * h)
            bmp.getPixels(argb, 0, w, 0, 0, w, h)
            val pix = Pixmap(w, h, Pixmap.Format.RGBA8888)
            val buf = pix.pixels
            buf.clear()
            // Bulk RGBA byte write (~15x faster than per-pixel drawPixel JNI calls!)
            val rowBytes = ByteArray(w * h * 4)
            var outIdx = 0
            for (i in argb.indices) {
                val c = argb[i]
                rowBytes[outIdx++] = ((c ushr 16) and 0xFF).toByte() // R
                rowBytes[outIdx++] = ((c ushr 8) and 0xFF).toByte()  // G
                rowBytes[outIdx++] = (c and 0xFF).toByte()           // B
                rowBytes[outIdx++] = ((c ushr 24) and 0xFF).toByte() // A
            }
            buf.put(rowBytes)
            buf.rewind()
            val tex = Texture(pix)
            tex.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
            pix.dispose()
            tex
        } catch (_: Throwable) {
            null
        }
    }

    override fun render() {
        val dt = Gdx.graphics.deltaTime.coerceIn(0.001f, 0.05f)
        timeSec += dt
        val startNs = System.nanoTime()

        flushChunkUploads()

        val snap = engine.snapshot
        Gdx.gl.glClearColor(0.07f, 0.12f, 0.10f, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)
        if (snap == null) return

        val screenW = Gdx.graphics.width.toFloat().coerceAtLeast(1f)
        val screenH = Gdx.graphics.height.toFloat().coerceAtLeast(1f)
        camera.zoom = (1f / snap.zoom.coerceIn(0.7f, 1.8f)) * (1080f / screenH).coerceIn(0.65f, 1.45f)

        val targetX = toGx(snap.player.x)
        val targetY = toGy(snap.player.x, snap.player.y, snap.player.z) + 28f
        if (camX == 0f && camY == 0f) {
            camX = targetX; camY = targetY
        } else {
            val lerp = (1f - kotlin.math.exp(-10.5f * dt))
            camX += (targetX - camX) * lerp
            camY += (targetY - camY) * lerp
        }
        val shakeX = if (snap.screenShake > 0.01f) sin(timeSec * 62f) * snap.screenShake * 10f else 0f
        val shakeY = if (snap.screenShake > 0.01f) cos(timeSec * 57f) * snap.screenShake * 8f else 0f
        camera.position.set(camX + shakeX, camY + shakeY, 0f)
        camera.update()

        var drawCalls = 0
        val halfSpanW = (screenW * camera.zoom * 0.56f) / ppmX + 12f
        val halfSpanZ = (screenH * camera.zoom * 0.62f) / ppmZ + 14f
        val minVisX = snap.player.x - halfSpanW
        val maxVisX = snap.player.x + halfSpanW
        val minVisZ = snap.player.z - halfSpanZ
        val maxVisZ = snap.player.z + halfSpanZ

        // 1. Baked terrain chunks via SpriteBatch
        batch.projectionMatrix = camera.combined
        batch.begin()
        val chunkW = WorldGenerator.CHUNK_SIZE * ppmX
        val chunkH = WorldGenerator.CHUNK_SIZE * ppmZ
        for ((coord, tex) in chunkTextures) {
            val wx0 = coord.cx * WorldGenerator.CHUNK_SIZE
            val wz0 = coord.cz * WorldGenerator.CHUNK_SIZE
            if (wx0 + WorldGenerator.CHUNK_SIZE < minVisX - 8f || wx0 > maxVisX + 8f ||
                wz0 + WorldGenerator.CHUNK_SIZE < minVisZ - 8f || wz0 > maxVisZ + 8f
            ) continue
            val gx = toGx(wx0)
            val gyTop = toGy(wx0, WorldGenerator.WATER_LEVEL, wz0)
            batch.draw(tex, gx, gyTop - chunkH, chunkW + 1f, chunkH + 1f)
            drawCalls++
        }
        batch.end()

        // 2. Collect Y/Z-sorted drawable entities
        poolIdx = 0
        drawQueue.clear()

        for (p in snap.props) {
            if (p.x < minVisX || p.x > maxVisX || p.z < minVisZ || p.z > maxVisZ) continue
            val reg = propRegions[p.type] ?: continue
            val item = acquire()
            item.sortZ = p.z; item.wx = p.x; item.wy = p.y; item.wz = p.z; item.region = reg
            item.flipX = false; item.bobPx = 0f; item.leanDeg = 0f; item.hitFlash = false
            item.hpRatio = -1f; item.isBoss = false; item.isAlly = false; item.isHero = false
            item.isGhost = false; item.telegraphPulse = 0f; item.glowType = 0
            item.ringColorArgb = if (p.id == snap.highlightedPropId) snap.highlightedPropRarityColorArgb else 0
            when (p.type) {
                PropType.OAK_TREE -> { item.targetWidthM = 4.5f * p.scale; item.anchorY = 0.90f; item.shadowRadiusM = 1.65f * p.scale }
                PropType.CONIFER_TREE -> { item.targetWidthM = 3.8f * p.scale; item.anchorY = 0.92f; item.shadowRadiusM = 1.4f * p.scale }
                PropType.PALM_TREE -> { item.targetWidthM = 4.2f * p.scale; item.anchorY = 0.90f; item.shadowRadiusM = 1.4f * p.scale }
                PropType.DEAD_TREE -> { item.targetWidthM = 3.6f * p.scale; item.anchorY = 0.92f; item.shadowRadiusM = 1.25f * p.scale }
                PropType.REED_CLUSTER -> { item.targetWidthM = 2.0f * p.scale; item.anchorY = 0.90f; item.shadowRadiusM = 0.65f * p.scale }
                PropType.CRYSTAL_SPIRE -> { item.targetWidthM = 3.1f * p.scale; item.anchorY = 0.90f; item.shadowRadiusM = 1.2f * p.scale; item.glowType = 2 }
                PropType.BOULDER -> { item.targetWidthM = 2.8f * p.scale; item.anchorY = 0.85f; item.shadowRadiusM = 1.25f * p.scale }
                PropType.HERB_PATCH -> { item.targetWidthM = 1.6f * p.scale; item.anchorY = 0.85f; item.shadowRadiusM = 0.65f * p.scale }
                PropType.BERRY_BUSH -> { item.targetWidthM = 1.9f * p.scale; item.anchorY = 0.86f; item.shadowRadiusM = 0.85f * p.scale }
                PropType.ORE_VEIN -> { item.targetWidthM = 2.8f * p.scale; item.anchorY = 0.86f; item.shadowRadiusM = 1.25f * p.scale }
                PropType.RUIN_ARCH -> { item.targetWidthM = 6.2f * p.scale; item.anchorY = 0.88f; item.shadowRadiusM = 2.2f * p.scale }
                PropType.CAMP_OUTPOST -> { item.targetWidthM = 6.6f * p.scale; item.anchorY = 0.86f; item.shadowRadiusM = 2.6f * p.scale; item.glowType = 1 }
                PropType.LEY_MONOLITH -> { item.targetWidthM = 3.6f * p.scale; item.anchorY = 0.92f; item.shadowRadiusM = 1.45f * p.scale; item.glowType = 2 }
                PropType.VOLCANIC_VENT -> { item.targetWidthM = 3.8f * p.scale; item.anchorY = 0.88f; item.shadowRadiusM = 1.55f * p.scale; item.glowType = 1 }
            }
            drawQueue.add(item)
        }

        for (st in snap.structures) {
            if (st.x < minVisX || st.x > maxVisX || st.z < minVisZ || st.z > maxVisZ) continue
            val sType = StructureType.entries.firstOrNull { it.id == st.typeId } ?: continue
            val reg = structRegions[sType] ?: continue
            val item = acquire()
            item.sortZ = if (sType == StructureType.FOUNDATION) st.z - 0.6f else st.z
            item.wx = st.x; item.wy = st.y; item.wz = st.z; item.region = reg
            item.flipX = false; item.bobPx = 0f; item.leanDeg = 0f; item.hitFlash = false
            item.hpRatio = -1f; item.isBoss = false; item.isAlly = false; item.isHero = false
            item.isGhost = false; item.ringColorArgb = 0; item.telegraphPulse = 0f
            item.glowType = if (sType == StructureType.CAMPFIRE) 1 else if (sType == StructureType.ALCHEMY_ALTAR) 2 else 0
            item.targetWidthM = when (sType) {
                StructureType.PITCHED_ROOF -> 4.4f
                StructureType.CAMPFIRE -> 2.4f
                StructureType.STORAGE_CHEST -> 2.2f
                StructureType.WORKBENCH -> 2.9f
                StructureType.ALCHEMY_ALTAR -> 2.4f
                else -> 3.8f
            }
            item.anchorY = if (sType == StructureType.FOUNDATION) 0.72f else 0.88f
            item.shadowRadiusM = item.targetWidthM * 0.42f
            drawQueue.add(item)
        }

        for (site in snap.kingdomSites) {
            if (site.centerX + site.radius + 14f < minVisX || site.centerX - site.radius - 14f > maxVisX ||
                site.centerZ + site.radius + 14f < minVisZ || site.centerZ - site.radius - 14f > maxVisZ
            ) continue
            for (b in site.buildings) {
                if (b.x < minVisX - 10f || b.x > maxVisX + 10f || b.z < minVisZ - 10f || b.z > maxVisZ + 10f) continue
                val reg = namedRegions[b.spriteName] ?: continue
                val item = acquire()
                item.sortZ = b.z + b.depthBias
                item.wx = b.x; item.wy = b.y; item.wz = b.z; item.region = reg
                item.targetWidthM = b.widthWorld
                item.anchorY = when (b.spriteName) {
                    "kingdom_fountain", "kingdom_well" -> 0.80f
                    "kingdom_banner", "kingdom_lantern", "prop_war_banner" -> 0.94f
                    else -> 0.88f
                }
                item.shadowRadiusM = b.widthWorld * 0.42f
                item.flipX = false; item.bobPx = 0f; item.leanDeg = if (b.waveFlag) sin(timeSec * 2.5f + b.x) * 3f else 0f
                item.hitFlash = false; item.hpRatio = -1f; item.isBoss = false; item.isAlly = false; item.isHero = false
                item.isGhost = false; item.ringColorArgb = 0; item.telegraphPulse = 0f
                item.glowType = when {
                    b.emissiveArcane -> 2
                    b.emissiveWarm -> 1
                    else -> 0
                }
                drawQueue.add(item)
            }
        }

        for (c in snap.creatures) {
            if (c.aiState == CreatureAiState.DEAD) continue
            if (c.x < minVisX || c.x > maxVisX || c.z < minVisZ || c.z > maxVisZ) continue
            val sp = GameCatalog.species[c.speciesId] ?: continue
            val reg = creatureRegions[c.speciesId] ?: continue
            val item = acquire()
            item.sortZ = c.z; item.wx = c.x; item.wy = c.y; item.wz = c.z; item.region = reg
            item.targetWidthM = 2.45f * sp.scale; item.anchorY = 0.92f; item.shadowRadiusM = 0.88f * sp.scale
            item.flipX = c.speciesId != "ruin_guardian" && sin(Math.toRadians(c.rotationY.toDouble())).toFloat() < -0.05f
            item.bobPx = abs(sin(timeSec * 5.2f + c.id.hashCode())) * 4f; item.leanDeg = 0f
            item.hitFlash = c.hitFlash > 0f
            item.telegraphPulse = if (c.aiState == CreatureAiState.TELEGRAPH) (0.55f + 0.45f * sin(timeSec * 22f)) else 0f
            val isBoss = c.speciesId.startsWith("boss_")
            item.hpRatio = if (c.hp < c.maxHp || isBoss) (c.hp / c.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f) else -1f
            item.isBoss = isBoss; item.isAlly = false; item.isHero = false; item.isGhost = false
            item.ringColorArgb = if (isBoss) 0xD0C23A49.toInt() else 0
            item.glowType = if (isBoss || c.speciesId == "ruin_guardian") 2 else 0
            drawQueue.add(item)
        }

        for (npc in snap.ambientNpcs) {
            if (!npc.alive || npc.x < minVisX || npc.x > maxVisX || npc.z < minVisZ || npc.z > maxVisZ) continue
            val reg = namedRegions[npc.spriteName] ?: continue
            val item = acquire()
            item.sortZ = npc.z; item.wx = npc.x; item.wy = npc.y; item.wz = npc.z; item.region = reg
            item.targetWidthM = if (npc.roleTag == "King") 2.65f else 2.25f
            item.anchorY = 0.94f; item.shadowRadiusM = if (npc.roleTag == "King") 0.85f else 0.72f
            item.flipX = !npc.facingRight; item.bobPx = abs(sin(timeSec * 3.8f + npc.phase)) * (if (npc.isStationary) 1.4f else 2.8f)
            item.leanDeg = 0f; item.hitFlash = npc.hitFlash > 0f
            item.hpRatio = if (!npc.isFriendly && npc.hp < npc.maxHp) (npc.hp / npc.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f) else -1f
            item.isBoss = false; item.isAlly = npc.isFriendly && npc.spriteName == "npc_royal_guard"; item.isHero = false; item.isGhost = false
            item.ringColorArgb = when {
                npc.id == snap.highlightedNpcId -> 0xFFF3CE74.toInt()
                !npc.isFriendly -> 0xAAE34F4F.toInt()
                else -> 0
            }
            item.telegraphPulse = 0f; item.glowType = if (npc.roleTag == "Mage") 2 else 0
            drawQueue.add(item)
        }

        for (comp in snap.companions) {
            if (comp.hp <= 0f || comp.x < minVisX || comp.x > maxVisX || comp.z < minVisZ || comp.z > maxVisZ) continue
            val reg = namedRegions[comp.spriteName] ?: fallbackHero ?: continue
            val item = acquire()
            item.sortZ = comp.z; item.wx = comp.x; item.wy = comp.y; item.wz = comp.z; item.region = reg
            item.targetWidthM = 2.38f; item.anchorY = 0.94f; item.shadowRadiusM = 0.76f
            item.flipX = !comp.facingRight; item.bobPx = abs(sin(timeSec * 5f + comp.id.hashCode())) * 3.5f
            item.leanDeg = 0f; item.hitFlash = comp.hitFlash > 0f
            item.hpRatio = (comp.hp / comp.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
            item.isBoss = false; item.isAlly = true; item.isHero = false; item.isGhost = false
            item.ringColorArgb = 0x99E4BD62.toInt(); item.telegraphPulse = 0f; item.glowType = 2
            drawQueue.add(item)
        }

        wispRegion?.let { wisp ->
            val count = if (snap.currentBiome == BiomeType.ARCANE_SANCTUARY) 3 else 1
            for (i in 0 until count) {
                val wx = snap.player.x + cos(timeSec * 0.45f + i * 2.1f) * (6.5f + i * 2.5f)
                val wz = snap.player.z + sin(timeSec * 0.38f + i * 2.1f) * (5.2f + i * 1.8f)
                val item = acquire()
                item.sortZ = wz + 0.05f; item.wx = wx; item.wy = engine.heightSampler(wx, wz) + 1.3f + sin(timeSec * 2.6f + i) * 0.35f; item.wz = wz
                item.region = wisp; item.targetWidthM = 1.25f; item.anchorY = 0.55f; item.shadowRadiusM = 0.32f
                item.flipX = sin(timeSec * 0.45f + i * 2.1f) > 0f; item.bobPx = 0f; item.leanDeg = 0f
                item.hitFlash = false; item.hpRatio = -1f; item.isBoss = false; item.isAlly = false; item.isHero = false; item.isGhost = false
                item.ringColorArgb = 0; item.telegraphPulse = 0f; item.glowType = 2
                drawQueue.add(item)
            }
        }

        // Hero driven by real libGDX Animation<TextureRegion> (4-frame walk cycle per class!)
        val animSet = heroAnims[snap.heroClassId] ?: heroAnims["ranger"]
        val heroRegion = if (animSet != null) {
            when {
                snap.swingAnim > 0.10f -> animSet.attack
                snap.isBlocking -> animSet.block
                snap.isMoving && snap.jumpHeight < 0.08f -> animSet.walk.getKeyFrame(snap.walkPhase * 0.14f, true)
                else -> animSet.idle
            }
        } else fallbackHero

        if (heroRegion != null) {
            val isAtk = snap.swingAnim > 0.10f
            val item = acquire()
            item.sortZ = snap.player.z
            item.wx = snap.player.x; item.wy = snap.player.y + snap.jumpHeight; item.wz = snap.player.z
            item.region = heroRegion
            item.targetWidthM = when {
                isAtk && snap.heroClassId == "warrior" -> 3.85f
                isAtk && snap.heroClassId == "mage" -> 3.55f
                isAtk -> 2.85f
                else -> 2.75f
            }
            item.anchorY = 0.95f; item.shadowRadiusM = 0.80f
            item.flipX = !snap.facingRight
            item.bobPx = if (snap.isMoving && snap.jumpHeight < 0.08f) abs(sin(snap.walkPhase * 1.4f)) * 4f else sin(timeSec * 2.5f) * 1.6f
            item.leanDeg = if (snap.isMoving && snap.jumpHeight < 0.08f) (if (snap.facingRight) -3f else 3f) else 0f
            item.hitFlash = false; item.hpRatio = -1f; item.isBoss = false; item.isAlly = false; item.isHero = true; item.isGhost = false
            item.ringColorArgb = snap.heroCloakColorArgb; item.telegraphPulse = 0f
            item.glowType = if (snap.isBlocking || (isAtk && snap.heroClassId == "mage")) 2 else 0
            drawQueue.add(item)
        }

        // Build holographic preview
        val preview = snap.buildPreview
        val pType = snap.buildPreviewType
        if (preview != null && pType != null) {
            structRegions[pType]?.let { reg ->
                val item = acquire()
                item.sortZ = preview.third + 0.02f; item.wx = preview.first; item.wy = preview.second; item.wz = preview.third
                item.region = reg; item.targetWidthM = 3.2f; item.anchorY = 0.88f; item.shadowRadiusM = 1.25f
                item.flipX = false; item.bobPx = 0f; item.leanDeg = 0f; item.hitFlash = false; item.hpRatio = -1f
                item.isBoss = false; item.isAlly = false; item.isHero = false; item.isGhost = true; item.ghostValid = snap.buildPreviewValid
                item.ringColorArgb = if (snap.buildPreviewValid) 0xCC3AE8B2.toInt() else 0xCCE84848.toInt()
                item.telegraphPulse = 0f; item.glowType = 0
                drawQueue.add(item)
            }
        }

        drawQueue.sortBy { it.sortZ }

        // 3. Draw shadows, glows & ground rings using ShapeRenderer
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
        shapes.projectionMatrix = camera.combined
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        for (item in drawQueue) {
            val gx = toGx(item.wx)
            val gy = toGy(item.wx, engine.heightSampler(item.wx, item.wz), item.wz)
            val srX = item.shadowRadiusM * ppmX
            val srY = srX * 0.36f
            shapes.setColor(0f, 0f, 0f, 0.34f)
            shapes.ellipse(gx - srX + srX * 0.12f, gy - srY, srX * 2f, srY * 2f)

            if (item.glowType > 0) {
                val pulse = 0.88f + sin(timeSec * (if (item.glowType == 1) 8f else 2.6f) + item.wx) * 0.12f
                val rad = ppmX * (if (item.glowType == 1) 3.4f else 2.6f) * pulse
                if (item.glowType == 1) shapes.setColor(1f, 0.62f, 0.22f, 0.16f)
                else shapes.setColor(0.24f, 0.88f, 0.92f, 0.15f)
                shapes.ellipse(gx - rad, gy - rad * 0.52f, rad * 2f, rad * 1.04f)
            }
        }
        shapes.end()

        shapes.begin(ShapeRenderer.ShapeType.Line)
        Gdx.gl.glLineWidth(3.5f)
        for (item in drawQueue) {
            val gx = toGx(item.wx)
            val gy = toGy(item.wx, engine.heightSampler(item.wx, item.wz), item.wz)
            if (item.ringColorArgb != 0) {
                setColorArgb(item.ringColorArgb, 0.86f)
                shapes.color = tmpColor
                val r = item.shadowRadiusM * ppmX * (if (item.isHero) 1.22f else 1.18f)
                shapes.ellipse(gx - r, gy - r * 0.44f, r * 2f, r * 0.88f)
            }
            if (item.telegraphPulse > 0f) {
                shapes.setColor(1f, 0.28f, 0.26f, item.telegraphPulse * 0.85f)
                val r = 1.7f * ppmX * (0.85f + item.telegraphPulse * 0.25f)
                shapes.ellipse(gx - r, gy - r * 0.5f, r * 2f, r)
            }
        }
        snap.highlightedDistrictPos?.let { (dx, dy, dz) ->
            val pulse = 0.9f + 0.14f * sin(timeSec * 5f)
            val r = 1.65f * ppmX * pulse
            shapes.setColor(0.95f, 0.81f, 0.45f, 0.92f)
            shapes.ellipse(toGx(dx) - r, toGy(dx, dy, dz) - r * 0.48f, r * 2f, r * 0.96f)
        }
        // Pulsing arcane teleport ring on every Waystone Portal & Boss Gate within view
        for (site in snap.kingdomSites) {
            if (abs(site.centerX - snap.player.x) > 88f || abs(site.centerZ - snap.player.z) > 88f) continue
            for (spot in site.districts) {
                if (spot.district == DistrictType.WAYSTONE_PORTAL || spot.district == DistrictType.DUNGEON_GATE) {
                    val p = 0.85f + 0.18f * sin(timeSec * 4.5f)
                    val r = 2.0f * ppmX * p
                    if (spot.district == DistrictType.WAYSTONE_PORTAL) {
                        shapes.setColor(0.24f, 0.94f, 0.88f, 0.88f)
                    } else {
                        shapes.setColor(0.95f, 0.30f, 0.36f, 0.88f)
                    }
                    shapes.ellipse(toGx(spot.x) - r, toGy(spot.x, spot.y, spot.z) - r * 0.46f, r * 2f, r * 0.92f)
                }
            }
        }
        shapes.end()

        // 4. Draw Y-sorted sprites via SpriteBatch
        batch.begin()
        for (item in drawQueue) {
            val reg = item.region ?: continue
            val gx = toGx(item.wx)
            val gy = toGy(item.wx, item.wy, item.wz) + item.bobPx
            val dw = item.targetWidthM * ppmX
            val dh = dw * (reg.regionHeight.toFloat() / reg.regionWidth.coerceAtLeast(1).toFloat())
            val drawX = gx - dw * 0.5f
            val drawY = gy - dh * (1f - item.anchorY)

            when {
                item.isGhost && item.ghostValid -> batch.setColor(0.3f, 1f, 0.72f, 0.62f)
                item.isGhost -> batch.setColor(1f, 0.35f, 0.35f, 0.62f)
                item.hitFlash -> batch.setColor(1f, 0.82f, 0.82f, 1f)
                else -> batch.setColor(1f, 1f, 1f, 1f)
            }

            if (item.flipX) {
                batch.draw(reg, drawX + dw, drawY, -dw * 0.5f, dh * 0.1f, -dw, dh, 1f, 1f, item.leanDeg)
            } else {
                batch.draw(reg, drawX, drawY, dw * 0.5f, dh * 0.1f, dw, dh, 1f, 1f, item.leanDeg)
            }
            drawCalls++
        }
        batch.setColor(1f, 1f, 1f, 1f)
        batch.end()

        // 5. Class Attack VFX, dust puffs, HP bars, waypoint beacon & orbiting guiding arrow
        drawVfxAndWaypoints(snap)

        // 6. Weather & atmospheric wash
        drawWeatherAndAtmosphere(snap, screenW, screenH)

        // 7. Crisp NPC nameplates, item pickup label & floating damage numbers
        drawWorldText(snap)

        // Diagnostics every 0.5s
        frameCount++
        fpsAccum += dt
        if (fpsAccum >= 0.5f) {
            val fps = (frameCount / fpsAccum).toInt()
            val frameMs = (System.nanoTime() - startNs) / 1_000_000f
            frameCount = 0; fpsAccum = 0f
            engine.onDiagnostics(RenderDiagnostics(fps, frameMs, chunkTextures.size, drawCalls))
        }
    }

    private fun drawVfxAndWaypoints(snap: RenderFrame2DSnapshot) {
        Gdx.gl.glEnable(GL20.GL_BLEND)
        shapes.projectionMatrix = camera.combined

        // Filled VFX: dust puffs, mage orb, waypoint arrow triangle
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        if (snap.isMoving && snap.jumpHeight < 0.08f) {
            val dir = if (snap.facingRight) -1f else 1f
            val fx = toGx(snap.player.x) + dir * ppmX * 0.35f
            val fy = toGy(snap.player.x, snap.player.y, snap.player.z) + 4f
            for (d in 0..2) {
                val p = (timeSec * 3.8f + d * 0.33f) % 1f
                shapes.setColor(0.91f, 0.86f, 0.76f, (1f - p) * 0.55f)
                shapes.circle(fx + dir * p * 26f, fy + p * 12f, 4f + p * 7f)
            }
        }
        if (snap.swingAnim > 0.04f && snap.heroClassId == "mage") {
            val progress = 1f - snap.swingAnim.coerceIn(0f, 1f)
            val dir = if (snap.facingRight) 1f else -1f
            val ox = toGx(snap.player.x) + dir * (1.2f + progress * 4.2f) * ppmX
            val oy = toGy(snap.player.x, snap.player.y + 1.15f + snap.jumpHeight, snap.player.z)
            shapes.setColor(0.35f, 0.88f, 0.96f, snap.swingAnim * 0.85f)
            shapes.circle(ox, oy, 20f)
            shapes.setColor(1f, 0.91f, 0.54f, snap.swingAnim)
            shapes.circle(ox, oy, 10f)
        }

        // Orbiting hero guiding arrow + bobbing target chevron pin
        snap.waypointPos?.let { (tx, ty, tz) ->
            val dx = tx - snap.player.x
            val dz = tz - snap.player.z
            val distM = sqrt(dx * dx + dz * dz)
            if (distM > 2.2f) {
                setColorArgb(snap.waypointColorArgb, 0.96f)
                shapes.color = tmpColor
                val pinX = toGx(tx)
                val pinY = toGy(tx, ty + 2.8f, tz) + sin(timeSec * 5.5f) * 9f
                shapes.triangle(pinX, pinY - 18f, pinX - 13f, pinY + 4f, pinX + 13f, pinY + 4f)

                val hsx = toGx(snap.player.x)
                val hsy = toGy(snap.player.x, snap.player.y + 0.9f, snap.player.z)
                val ang = atan2((-dz).toDouble(), dx.toDouble()).toFloat()
                val orbitR = (2.65f * ppmX).coerceIn(78f, 118f)
                val ax = hsx + cos(ang) * orbitR
                val ay = hsy + sin(ang) * orbitR * 0.72f
                val tipX = ax + cos(ang) * 18f
                val tipY = ay + sin(ang) * 18f
                val lx = ax + cos(ang + 2.45f) * 14f
                val ly = ay + sin(ang + 2.45f) * 14f
                val rx = ax + cos(ang - 2.45f) * 14f
                val ry = ay + sin(ang - 2.45f) * 14f
                shapes.triangle(tipX, tipY, lx, ly, rx, ry)
            }
        }
        // Overhead HP bars for damaged enemies/bosses/companions
        for (item in drawQueue) {
            if (item.hpRatio in 0f..0.99f || item.isBoss) {
                val reg = item.region ?: continue
                val bw = (if (item.isBoss) 3.4f else 1.6f) * ppmX
                val bh = if (item.isBoss) 9f else 6f
                val dh = item.targetWidthM * ppmX * (reg.regionHeight.toFloat() / reg.regionWidth.coerceAtLeast(1).toFloat())
                val bx = toGx(item.wx) - bw * 0.5f
                val by = toGy(item.wx, item.wy, item.wz) + dh * item.anchorY + 8f
                shapes.setColor(0.08f, 0.05f, 0.04f, 0.85f)
                shapes.rect(bx - 1.5f, by - 1.5f, bw + 3f, bh + 3f)
                if (item.isAlly) shapes.setColor(0.26f, 0.78f, 0.48f, 1f) else shapes.setColor(0.89f, 0.31f, 0.31f, 1f)
                shapes.rect(bx, by, bw * item.hpRatio.coerceIn(0f, 1f), bh)
            }
        }
        shapes.end()

        // Lined VFX: warrior sword slash arc, ranger arrow streak, waypoint beacon ring
        shapes.begin(ShapeRenderer.ShapeType.Line)
        Gdx.gl.glLineWidth(5f)
        if (snap.swingAnim > 0.04f) {
            val progress = 1f - snap.swingAnim.coerceIn(0f, 1f)
            val dir = if (snap.facingRight) 1f else -1f
            val hsx = toGx(snap.player.x)
            val hsy = toGy(snap.player.x, snap.player.y + 1.15f + snap.jumpHeight, snap.player.z)
            when (snap.heroClassId) {
                "warrior" -> {
                    val r = (1.5f + progress * 1.4f) * ppmX
                    shapes.setColor(1f, 0.86f, 0.50f, snap.swingAnim)
                    val startA = if (snap.facingRight) -65f + progress * 25f else 115f - progress * 25f
                    shapes.arc(hsx + dir * r * 0.25f, hsy, r, startA, 130f, 18)
                }
                "ranger" -> {
                    val travel = (0.9f + progress * 4.5f) * ppmX
                    val ax = hsx + dir * travel
                    shapes.setColor(0.51f, 0.96f, 0.65f, snap.swingAnim)
                    shapes.line(ax - dir * 52f, hsy, ax + dir * 24f, hsy)
                    shapes.line(ax + dir * 28f, hsy, ax + dir * 10f, hsy + 8f)
                    shapes.line(ax + dir * 28f, hsy, ax + dir * 10f, hsy - 8f)
                }
            }
        }
        snap.castBurstPos?.takeIf { snap.castBurstAlpha > 0.02f }?.let { (bx, by, bz) ->
            val r = (1.2f + (1f - snap.castBurstAlpha) * 3.8f) * ppmX
            shapes.setColor(0.30f, 0.94f, 0.88f, snap.castBurstAlpha)
            shapes.ellipse(toGx(bx) - r, toGy(bx, by, bz) - r * 0.6f, r * 2f, r * 1.2f)
        }
        snap.waypointPos?.let { (tx, ty, tz) ->
            val dx = tx - snap.player.x
            val dz = tz - snap.player.z
            if (dx * dx + dz * dz > 4.8f) {
                setColorArgb(snap.waypointColorArgb, 0.92f)
                shapes.color = tmpColor
                val pulse = 0.86f + 0.18f * sin(timeSec * 6f)
                val br = 1.65f * ppmX * pulse
                shapes.ellipse(toGx(tx) - br, toGy(tx, ty, tz) - br * 0.48f, br * 2f, br * 0.96f)
            }
        }
        shapes.end()
    }

    private fun drawWeatherAndAtmosphere(snap: RenderFrame2DSnapshot, w: Float, h: Float) {
        val weather = snap.climate.weather()
        val sunAngle = (snap.climate.timeOfDay - 0.25f) * 2.0 * PI
        val sunY = sin(sunAngle).toFloat()
        val nightFactor = (1f - ((sunY + 0.12f) / 0.65f).coerceIn(0f, 1f)).coerceIn(0f, 1f)
        val twilight = (1f - abs(sunY - 0.08f) / 0.28f).coerceIn(0f, 1f)

        overlayMatrix.setToOrtho2D(0f, 0f, w, h)
        shapes.projectionMatrix = overlayMatrix
        Gdx.gl.glEnable(GL20.GL_BLEND)
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        if (twilight > 0.05f) {
            shapes.setColor(1f, 0.52f, 0.27f, twilight * 0.16f)
            shapes.rect(0f, 0f, w, h)
        }
        if (nightFactor > 0.05f) {
            shapes.setColor(0.05f, 0.09f, 0.19f, nightFactor * 0.42f)
            shapes.rect(0f, 0f, w, h)
        }
        val budget = engine.activeParticleBudget
        val count = when (weather) {
            WeatherType.CLEAR -> (budget / 8).coerceIn(16, 36)
            WeatherType.RAIN, WeatherType.STORM -> (budget / 2).coerceIn(48, 140)
            else -> (budget / 3).coerceIn(28, 90)
        }
        for (i in 0 until count) {
            val sx = (i * 197.3f + i * i * 0.7f) % w
            val sy = (i * 131.7f) % h
            when (weather) {
                WeatherType.SNOW -> {
                    shapes.setColor(0.96f, 0.98f, 1f, 0.78f)
                    shapes.circle((sx + sin(timeSec * 1.4f + i) * 32f + w) % w, (sy - timeSec * 90f + h * 100f) % h, 3f)
                }
                WeatherType.ARCANE_STORM -> {
                    shapes.setColor(0.24f, 0.93f, 0.88f, 0.78f)
                    shapes.circle((sx + cos(timeSec * 1.6f + i) * 36f + w) % w, (sy + timeSec * 110f) % h, 3.2f)
                }
                WeatherType.ASHFALL -> {
                    shapes.setColor(1f, 0.51f, 0.22f, 0.65f)
                    shapes.circle((sx + sin(timeSec * 1.2f + i) * 28f + w) % w, (sy - timeSec * 65f + h * 100f) % h, 2.8f)
                }
                WeatherType.CLEAR -> {
                    val a = 0.20f + 0.14f * sin(timeSec * 2.2f + i)
                    shapes.setColor(0.97f, 0.88f, 0.57f, a)
                    shapes.circle((sx + sin(timeSec * 0.7f + i) * 24f + w) % w, (sy + cos(timeSec * 0.5f + i) * 18f + h) % h, 2.5f)
                }
                else -> Unit
            }
        }
        shapes.end()

        if (weather == WeatherType.RAIN || weather == WeatherType.STORM) {
            shapes.begin(ShapeRenderer.ShapeType.Line)
            Gdx.gl.glLineWidth(2f)
            shapes.setColor(0.80f, 0.90f, 0.98f, 0.55f)
            val spd = if (weather == WeatherType.STORM) 920f else 680f
            for (i in 0 until count) {
                val x = ((i * 197.3f - timeSec * 160f) % w + w) % w
                val y = ((i * 131.7f - timeSec * spd) % h + h) % h
                shapes.line(x, y, x - 8f, y - 24f)
            }
            shapes.end()
        }
    }

    private fun drawWorldText(snap: RenderFrame2DSnapshot) {
        val lang = if (snap.isIndonesian) AppLanguage.ID else AppLanguage.EN

        // 1. Dark-wood backing plaques for crystal-clear building & district signs
        shapes.projectionMatrix = camera.combined
        Gdx.gl.glEnable(GL20.GL_BLEND)
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        for (site in snap.kingdomSites) {
            if (abs(site.centerX - snap.player.x) > 85f || abs(site.centerZ - snap.player.z) > 85f) continue
            for (spot in site.districts) {
                val dx = spot.x - snap.player.x
                val dz = spot.z - snap.player.z
                if (dx * dx + dz * dz > 3800f) continue
                val signText = spot.district.shortSign(lang)
                layout.setText(font, signText)
                val sx = toGx(spot.x)
                val sy = toGy(spot.x, spot.y + 4.3f, spot.z) + 46f
                val pw = layout.width + 20f
                val ph = layout.height + 12f
                shapes.setColor(0.11f, 0.07f, 0.04f, 0.84f)
                shapes.rect(sx - pw * 0.5f, sy - ph + 4f, pw, ph)
            }
        }
        shapes.end()

        shapes.begin(ShapeRenderer.ShapeType.Line)
        Gdx.gl.glLineWidth(2f)
        for (site in snap.kingdomSites) {
            if (abs(site.centerX - snap.player.x) > 85f || abs(site.centerZ - snap.player.z) > 85f) continue
            for (spot in site.districts) {
                val dx = spot.x - snap.player.x
                val dz = spot.z - snap.player.z
                if (dx * dx + dz * dz > 3800f) continue
                val signText = spot.district.shortSign(lang)
                layout.setText(font, signText)
                val sx = toGx(spot.x)
                val sy = toGy(spot.x, spot.y + 4.3f, spot.z) + 46f
                val pw = layout.width + 20f
                val ph = layout.height + 12f
                when (spot.district) {
                    DistrictType.WAYSTONE_PORTAL -> shapes.setColor(0.26f, 0.94f, 0.88f, 0.95f)
                    DistrictType.DUNGEON_GATE -> shapes.setColor(0.95f, 0.34f, 0.36f, 0.95f)
                    DistrictType.TAVERN_INN -> shapes.setColor(0.98f, 0.65f, 0.28f, 0.95f)
                    DistrictType.BLACKSMITH_FORGE -> shapes.setColor(0.95f, 0.56f, 0.25f, 0.95f)
                    DistrictType.GRAND_MARKET -> shapes.setColor(0.36f, 0.86f, 0.52f, 0.95f)
                    else -> shapes.setColor(0.95f, 0.81f, 0.45f, 0.95f)
                }
                shapes.rect(sx - pw * 0.5f, sy - ph + 4f, pw, ph)
            }
        }
        shapes.end()

        batch.projectionMatrix = camera.combined
        batch.begin()

        // Building sign labels (unmistakable purpose for every building!)
        for (site in snap.kingdomSites) {
            if (abs(site.centerX - snap.player.x) > 85f || abs(site.centerZ - snap.player.z) > 85f) continue
            for (spot in site.districts) {
                val dx = spot.x - snap.player.x
                val dz = spot.z - snap.player.z
                if (dx * dx + dz * dz > 3800f) continue
                val signText = spot.district.shortSign(lang)
                layout.setText(font, signText)
                val sx = toGx(spot.x)
                val sy = toGy(spot.x, spot.y + 4.3f, spot.z) + 46f
                when (spot.district) {
                    DistrictType.WAYSTONE_PORTAL -> font.setColor(0.42f, 0.98f, 0.93f, 1f)
                    DistrictType.DUNGEON_GATE -> font.setColor(1f, 0.56f, 0.56f, 1f)
                    DistrictType.TAVERN_INN -> font.setColor(1f, 0.82f, 0.48f, 1f)
                    DistrictType.BLACKSMITH_FORGE -> font.setColor(1f, 0.72f, 0.42f, 1f)
                    DistrictType.GRAND_MARKET -> font.setColor(0.54f, 0.96f, 0.68f, 1f)
                    else -> font.setColor(0.99f, 0.90f, 0.60f, 1f)
                }
                font.draw(batch, signText, sx - layout.width * 0.5f, sy - 2f)
            }
        }

        // Nearby NPC nameplates
        for (npc in snap.ambientNpcs) {
            if (!npc.alive || npc.displayName.isEmpty()) continue
            val dx = npc.x - snap.player.x
            val dz = npc.z - snap.player.z
            if (dx * dx + dz * dz > 900f) continue
            val x = toGx(npc.x)
            val y = toGy(npc.x, npc.y + 2.85f, npc.z) + 18f
            layout.setText(font, npc.displayName)
            font.setColor(0f, 0f, 0f, 0.85f)
            font.draw(batch, npc.displayName, x - layout.width * 0.5f + 1.5f, y - 1.5f)
            if (!npc.isFriendly) font.setColor(1f, 0.68f, 0.68f, 1f) else font.setColor(0.96f, 0.92f, 0.83f, 1f)
            font.draw(batch, npc.displayName, x - layout.width * 0.5f, y)
        }

        // Waypoint distance label beside hero orbiting arrow
        snap.waypointPos?.let { (tx, _, tz) ->
            val dx = tx - snap.player.x
            val dz = tz - snap.player.z
            val distM = sqrt(dx * dx + dz * dz)
            if (distM > 2.2f) {
                val ang = atan2((-dz).toDouble(), dx.toDouble()).toFloat()
                val orbitR = (2.65f * ppmX).coerceIn(78f, 118f)
                val ax = toGx(snap.player.x) + cos(ang) * orbitR
                val ay = toGy(snap.player.x, snap.player.y + 0.9f, snap.player.z) + sin(ang) * orbitR * 0.72f - 18f
                val lbl = "${distM.toInt()}m"
                layout.setText(font, lbl)
                font.setColor(0f, 0f, 0f, 0.9f)
                font.draw(batch, lbl, ax - layout.width * 0.5f + 1.5f, ay - 1.5f)
                setColorArgb(snap.waypointColorArgb, 1f)
                font.color = tmpColor
                font.draw(batch, lbl, ax - layout.width * 0.5f, ay)
            }
        }

        // Floating painted icon badge above nearest pickupable prop
        val targetId = snap.highlightedPropId
        val targetLabel = snap.highlightedPropLabel
        if (targetId != null && targetLabel != null) {
            snap.props.firstOrNull { it.id == targetId }?.let { prop ->
                val bob = sin(timeSec * 4.5f) * 5f
                val x = toGx(prop.x)
                val y = toGy(prop.x, prop.y + 2.5f, prop.z) + 22f + bob
                val iconReg = snap.highlightedPropIconFile?.let { iconRegions[it] }
                layout.setText(font, targetLabel)
                if (iconReg != null) {
                    batch.draw(iconReg, x - layout.width * 0.5f - 32f, y - 24f, 28f, 28f)
                }
                font.setColor(0f, 0f, 0f, 0.9f)
                font.draw(batch, targetLabel, x - layout.width * 0.5f + 1.5f, y - 1.5f)
                setColorArgb(snap.highlightedPropRarityColorArgb, 1f)
                font.color = tmpColor
                font.draw(batch, targetLabel, x - layout.width * 0.5f, y)
            }
        }

        // Floating combat/gold/heal numbers
        for (ft in snap.floatingTexts) {
            val p = (ft.ageSec / ft.maxAgeSec).coerceIn(0f, 1f)
            val a = (1f - p * p).coerceIn(0f, 1f)
            val x = toGx(ft.x)
            val y = toGy(ft.x, ft.y + 2.2f + p * 2.4f, ft.z)
            layout.setText(font, ft.text)
            font.setColor(0f, 0f, 0f, a * 0.9f)
            font.draw(batch, ft.text, x - layout.width * 0.5f + 1.5f, y - 1.5f)
            setColorArgb(ft.colorArgb, a)
            font.color = tmpColor
            font.draw(batch, ft.text, x - layout.width * 0.5f, y)
        }
        batch.end()
    }

    private fun setColorArgb(argb: Int, alphaOverride: Float) {
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        tmpColor.set(r, g, b, alphaOverride)
    }

    override fun dispose() {
        chunkTextures.values.forEach { it.dispose() }
        chunkTextures.clear()
        ownedTextures.forEach { it.dispose() }
        ownedTextures.clear()
        batch.dispose()
        shapes.dispose()
        font.dispose()
    }
}
