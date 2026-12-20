package com.example.renderer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LightingColorFilter
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import com.example.domain.catalog.GameCatalog
import com.example.domain.model.AmbientNpc
import com.example.domain.model.BiomeType
import com.example.domain.model.ChunkCoord
import com.example.domain.model.ClimateState
import com.example.domain.model.CompanionState
import com.example.domain.model.CreatureAiState
import com.example.domain.model.CreatureEntity
import com.example.domain.model.FloatingTextEvent
import com.example.domain.model.GraphicsTier
import com.example.domain.model.KingdomSite
import com.example.domain.model.PlayerState
import com.example.domain.model.PropType
import com.example.domain.model.StructurePiece
import com.example.domain.model.StructureType
import com.example.domain.model.WeatherType
import com.example.domain.model.WorldProp
import com.example.world.WorldGenerator
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

data class RenderFrame2DSnapshot(
    val player: PlayerState,
    val climate: ClimateState,
    val currentBiome: BiomeType,
    val activeCoords: Set<ChunkCoord>,
    val props: List<WorldProp>,
    val structures: List<StructurePiece>,
    val creatures: List<CreatureEntity>,
    val kingdomSites: List<KingdomSite> = emptyList(),
    val ambientNpcs: List<AmbientNpc> = emptyList(),
    val companions: List<CompanionState> = emptyList(),
    val floatingTexts: List<FloatingTextEvent> = emptyList(),
    val isMoving: Boolean = false,
    val isBlocking: Boolean = false,
    val isDodging: Boolean = false,
    val facingRight: Boolean = true,
    val jumpHeight: Float = 0f,
    val walkPhase: Float = 0f,
    val swingAnim: Float = 0f,
    val castBurstPos: Triple<Float, Float, Float>? = null,
    val castBurstAlpha: Float = 0f,
    val screenShake: Float = 0f,
    val buildPreview: Triple<Float, Float, Float>? = null,
    val buildPreviewType: StructureType? = null,
    val buildPreviewValid: Boolean = false,
    val zoom: Float = 1.05f,
    val highlightedPropId: String? = null,
    val highlightedPropIconFile: String? = null,
    val highlightedPropLabel: String? = null,
    val highlightedPropRarityColorArgb: Int = 0xFFF3CE74.toInt(),
    val highlightedDistrictPos: Triple<Float, Float, Float>? = null,
    val highlightedNpcId: String? = null,
    val heroCloakColorArgb: Int = 0xFF3E9E56.toInt(),
    val heroClassId: String = "ranger",
    val waypointPos: Triple<Float, Float, Float>? = null,
    val waypointLabel: String? = null,
    val waypointColorArgb: Int = 0xFFF3CE74.toInt(),
    val isIndonesian: Boolean = true
)

data class RenderDiagnostics(
    val fps: Int = 0,
    val frameTimeMs: Float = 0f,
    val activeChunkMeshes: Int = 0,
    val drawCalls: Int = 0
)

/**
 * Bakes each 48m world chunk into a crisp seamless painterly Bitmap using the real hand-painted
 * biome/water/shore/stone_path PNG tiles with smooth biome blending and gentle topographic shading.
 */
object ChunkTileBaker {
    // 144x108 preserves crisp painterly tile detail while keeping RAM low & bake time < 12ms on worker threads
    const val CHUNK_BMP_W = 144
    const val CHUNK_BMP_H = 108

    fun bakeChunkBitmap(
        generator: WorldGenerator,
        assets: SpriteAssetManager,
        cx: Int,
        cz: Int,
        kingdomSites: List<KingdomSite> = emptyList()
    ): Bitmap {
        assets.ensureLoaded()
        val tileSize = assets.biomeTileSize.coerceAtLeast(1)
        val outPixels = IntArray(CHUNK_BMP_W * CHUNK_BMP_H)
        val baseX = cx * WorldGenerator.CHUNK_SIZE
        val baseZ = cz * WorldGenerator.CHUNK_SIZE
        val isOutpost = generator.isSettlementChunk(ChunkCoord(cx, cz))
        val outpostX = baseX + WorldGenerator.CHUNK_SIZE * 0.5f
        val outpostZ = baseZ + WorldGenerator.CHUNK_SIZE * 0.5f

        val waterDeep = assets.waterDeepPixels
        val waterShallow = assets.waterShallowPixels
        val shoreSand = assets.shoreSandPixels
        val stonePath = assets.stonePathPixels
        val fallbackPx = assets.biomePixels[BiomeType.TEMPERATE_FOREST]
        val nearbySites = kingdomSites.filter { site ->
            val dx = abs(site.centerX - (baseX + WorldGenerator.CHUNK_SIZE * 0.5f))
            val dz = abs(site.centerZ - (baseZ + WorldGenerator.CHUNK_SIZE * 0.5f))
            dx < site.radius + WorldGenerator.CHUNK_SIZE && dz < site.radius + WorldGenerator.CHUNK_SIZE
        }

        for (py in 0 until CHUNK_BMP_H) {
            val wz = baseZ + (py + 0.5f) / CHUNK_BMP_H * WorldGenerator.CHUNK_SIZE
            val ty = (floor(wz * 22f).toInt() % tileSize + tileSize) % tileSize
            val rowOff = py * CHUNK_BMP_W
            for (px in 0 until CHUNK_BMP_W) {
                val wx = baseX + (px + 0.5f) / CHUNK_BMP_W * WorldGenerator.CHUNK_SIZE
                val tx = (floor(wx * 22f).toInt() % tileSize + tileSize) % tileSize
                val tIdx = ty * tileSize + tx

                val s = generator.sampleTerrain(wx, wz)
                val pArr = assets.biomePixels[s.primaryBiome] ?: fallbackPx
                val qArr = assets.biomePixels[s.secondaryBiome] ?: pArr

                var c = if (pArr != null && qArr != null) {
                    lerpColor(pArr[tIdx], qArr[tIdx], s.blendWeight)
                } else {
                    s.primaryBiome.mapColorArgb
                }

                // Shoreline sand blend near rivers/lakes
                val waterDelta = s.height - WorldGenerator.WATER_LEVEL
                if (waterDelta < 1.15f && waterDelta >= -0.05f && s.primaryBiome != BiomeType.VOLCANIC_CALDERA && shoreSand.isNotEmpty()) {
                    val shoreAmt = ((1.15f - waterDelta) / 1.2f).coerceIn(0f, 0.85f)
                    c = lerpColor(c, shoreSand[tIdx], shoreAmt)
                }

                // Shallow -> deep painted water caustics
                if (waterDelta < 0f && waterShallow.isNotEmpty() && waterDeep.isNotEmpty()) {
                    val depth = (-waterDelta / 3.0f).coerceIn(0f, 1f)
                    c = lerpColor(waterShallow[tIdx], waterDeep[tIdx], depth)
                    if (waterDelta > -0.28f) {
                        val foam = (1f - (-waterDelta / 0.28f)) * 0.45f
                        c = lerpColor(c, 0xFFEAF7FA.toInt(), foam)
                    }
                } else if (stonePath.isNotEmpty()) {
                    var roadBlend = 0f
                    if (isOutpost) {
                        val d = sqrt((wx - outpostX) * (wx - outpostX) + (wz - outpostZ) * (wz - outpostZ))
                        if (d < 8.5f) roadBlend = maxOf(roadBlend, ((8.5f - d) / 2.2f).coerceIn(0f, 0.90f))
                    }
                    // Cobblestone boulevards & plazas inside every kingdom/village/sanctum
                    for (site in nearbySites) {
                        if (site.type == com.example.domain.model.KingdomType.ROYAL_CITADEL) {
                            val cx = site.centerX
                            val cz = site.centerZ
                            val half = site.radius // 48m compact royal walled courtyard
                            // Full crisp paved royal courtyard inside the stone walls
                            if (abs(wx - cx) <= half - 1.5f && abs(wz - cz) <= half - 1.5f) {
                                roadBlend = maxOf(roadBlend, 0.88f)
                            }
                            // Bright royal North-South avenue through South & North gates
                            val nsRoad = pointToSegmentDist(wx, wz, cx, cz + half + 18f, cx, cz - half - 14f)
                            if (nsRoad < 5.6f) roadBlend = maxOf(roadBlend, ((5.6f - nsRoad) / 1.8f).coerceIn(0f, 0.96f))
                            // West-East avenue through West & East gates
                            val ewRoad = pointToSegmentDist(wx, wz, cx - half - 12f, cz, cx + half + 12f, cz)
                            if (ewRoad < 4.8f) roadBlend = maxOf(roadBlend, ((4.8f - ewRoad) / 1.8f).coerceIn(0f, 0.94f))
                            // Central grand fountain & Waystone plaza
                            val dp = sqrt((wx - cx) * (wx - cx) + (wz - cz) * (wz - cz))
                            if (dp < 22f) roadBlend = maxOf(roadBlend, ((22f - dp) / 3.0f).coerceIn(0f, 0.96f))
                        } else {
                            val d = sqrt((wx - site.centerX) * (wx - site.centerX) + (wz - site.centerZ) * (wz - site.centerZ))
                            val plazaR = site.radius * 0.82f
                            if (d < plazaR) {
                                roadBlend = maxOf(roadBlend, ((plazaR - d) / 3.2f).coerceIn(0f, 0.94f))
                            }
                        }
                    }
                    if (roadBlend > 0.01f) {
                        c = lerpColor(c, stonePath[tIdx], roadBlend)
                    }
                }

                // Soft oblique sunlight directional shading from terrain normal (top-left warm key light)
                val sunDot = (-s.normalX * 0.55f + s.normalY * 0.72f - s.normalZ * 0.42f).coerceIn(0.45f, 1.0f)
                val shade = (0.76f + sunDot * 0.30f).coerceIn(0.68f, 1.12f)
                val r = (((c ushr 16) and 0xFF) * shade).toInt().coerceIn(0, 255)
                val g = (((c ushr 8) and 0xFF) * shade).toInt().coerceIn(0, 255)
                val b = ((c and 0xFF) * shade).toInt().coerceIn(0, 255)
                outPixels[rowOff + px] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return Bitmap.createBitmap(outPixels, CHUNK_BMP_W, CHUNK_BMP_H, Bitmap.Config.ARGB_8888)
    }

    private fun lerpColor(a: Int, b: Int, t: Float): Int {
        val f = t.coerceIn(0f, 1f)
        val u = 1f - f
        val ar = (a ushr 16) and 0xFF; val ag = (a ushr 8) and 0xFF; val ab = a and 0xFF
        val br = (b ushr 16) and 0xFF; val bg = (b ushr 8) and 0xFF; val bb = b and 0xFF
        return (0xFF shl 24) or
            (((ar * u + br * f).toInt()) shl 16) or
            (((ag * u + bg * f).toInt()) shl 8) or
            (ab * u + bb * f).toInt()
    }

    private fun pointToSegmentDist(px: Float, pz: Float, ax: Float, az: Float, bx: Float, bz: Float): Float {
        val abx = bx - ax; val abz = bz - az
        val lenSq = abx * abx + abz * abz
        if (lenSq < 0.0001f) return sqrt((px - ax) * (px - ax) + (pz - az) * (pz - az))
        val t = (((px - ax) * abx + (pz - az) * abz) / lenSq).coerceIn(0f, 1f)
        val cx = ax + t * abx; val cz = az + t * abz
        return sqrt((px - cx) * (px - cx) + (pz - cz) * (pz - cz))
    }
}

/**
 * Thread-safe bridge owned by TerrafoldViewModel so baked chunk bitmaps and quality settings
 * survive Android View recreation without risking recycled-bitmap draw races.
 */
class Terrafold2DEngine(
    context: Context,
    val heightSampler: (Float, Float) -> Float,
    val onDiagnostics: (RenderDiagnostics) -> Unit
) {
    val assets = SpriteAssetManager(context.applicationContext)
    @Volatile var snapshot: RenderFrame2DSnapshot? = null
    @Volatile var activeParticleBudget: Int = GraphicsTier.HIGH.maxParticles
        private set

    internal val pendingUploads = ConcurrentHashMap<ChunkCoord, Bitmap>()
    internal val pendingRemovals = ConcurrentHashMap.newKeySet<ChunkCoord>()
    @Volatile internal var clearRequested: Boolean = false

    fun queueChunkBitmap(coord: ChunkCoord, bmp: Bitmap) {
        pendingRemovals.remove(coord)
        pendingUploads.put(coord, bmp)?.let { old ->
            if (old !== bmp && !old.isRecycled) old.recycle()
        }
    }

    fun queueChunkRemove(coord: ChunkCoord) {
        pendingUploads.remove(coord)?.let { if (!it.isRecycled) it.recycle() }
        pendingRemovals.add(coord)
    }

    fun clearAllChunks() {
        pendingUploads.values.forEach { if (!it.isRecycled) it.recycle() }
        pendingUploads.clear()
        pendingRemovals.clear()
        clearRequested = true
    }

    fun setQualityTier(tier: GraphicsTier) {
        activeParticleBudget = tier.maxParticles.coerceIn(48, GraphicsTier.ULTRA.maxParticles)
    }

    fun trimPendingUploads() {
        pendingUploads.values.forEach { if (!it.isRecycled) it.recycle() }
        pendingUploads.clear()
    }

    fun release() {
        clearAllChunks()
        assets.release()
    }
}

/**
 * Hardware-accelerated 2D 3/4 Oblique Top-Down world renderer using genuine painted PNG sprites.
 * Zero OpenGL shader overhead, zero EGL context-loss bugs, silky smooth even in browser emulators.
 */
class Terrafold2DWorldView(
    context: Context,
    private val engine: Terrafold2DEngine
) : View(context) {

    private val assets: SpriteAssetManager get() = engine.assets
    private val heightSampler: (Float, Float) -> Float get() = engine.heightSampler
    private val chunkBitmaps = HashMap<ChunkCoord, Bitmap>()
    private val renderQueue = ArrayList<DrawableItem>(128)

    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val flashPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
        colorFilter = LightingColorFilter(0xFFFFFFFF.toInt(), 0x00AA4444)
    }
    private val ghostValidPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
        alpha = 165
        colorFilter = LightingColorFilter(0xFF7BF5CC.toInt(), 0x00103828)
    }
    private val ghostInvalidPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
        alpha = 165
        colorFilter = LightingColorFilter(0xFFFF8888.toInt(), 0x00401010)
    }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55060C09 }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val particlePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val overlayPaint = Paint()
    private val hpBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xAA1A110C.toInt() }
    private val hpFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE34F4F.toInt() }
    private val allyHpFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF42C77A.toInt() }
    private val floatTextStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
        color = 0xDD1A110C.toInt()
        textAlign = Paint.Align.CENTER
        textSize = 34f
        isFakeBoldText = true
    }
    private val floatTextFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        textAlign = Paint.Align.CENTER
        textSize = 34f
        isFakeBoldText = true
    }
    private val lootBadgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xEE22160F.toInt() }
    private val lootBadgeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = 0xFFF3CE74.toInt()
    }
    private val lootBadgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFF6EBD3.toInt()
        textSize = 26f
        isFakeBoldText = true
        textAlign = Paint.Align.LEFT
    }
    private val npcNameBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xBB1A110C.toInt() }
    private val npcNameTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFF6EBD3.toInt()
        textSize = 20f
        isFakeBoldText = true
        textAlign = Paint.Align.LEFT
    }
    private val npcDotPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val dstRect = RectF()
    private val srcRect = Rect()
    private val campfireGlowShader = RadialGradient(0f, 0f, 1f, intArrayOf(0x66FFA63D, 0x22FF7A21, 0x00FF7A21), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
    private val arcaneGlowShader = RadialGradient(0f, 0f, 1f, intArrayOf(0x6638E8D8, 0x1E26B3AA, 0x0026B3AA), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
    private val glowMatrix = android.graphics.Matrix()

    // Cached base screen scale values updated per frame
    private var pxPerMeterX = 38f
    private var pxPerMeterZ = 28.5f // 0.75 oblique 3/4 vertical tilt!
    private var camX = 0f
    private var camZ = 0f
    private var camY = 0f
    private var halfW = 1f
    private var halfH = 1f
    private var drawCalls = 0
    private var isActive = true
    private var startNs = System.nanoTime()
    private var lastFpsNs = System.nanoTime()
    private var frameCount = 0

    // Dust step puffs
    private data class Puff(var x: Float, var z: Float, var life: Float)
    private val stepPuffs = ArrayList<Puff>(16)
    private var puffTimer = 0f
    private var lastTickNs = System.nanoTime()

    private class DrawableItem(
        var sortZ: Float = 0f,
        var wx: Float = 0f,
        var wy: Float = 0f,
        var wz: Float = 0f,
        var bitmap: Bitmap? = null,
        var targetWidthM: Float = 2f,
        var anchorY: Float = 0.90f,
        var shadowRadiusM: Float = 1.0f,
        var flipX: Boolean = false,
        var swayAmp: Float = 0f,
        var swayPhase: Float = 0f,
        var bobPx: Float = 0f,
        var hitFlash: Boolean = false,
        var telegraphPulse: Float = 0f,
        var hpRatio: Float = -1f,
        var glowType: Int = 0, // 0 none, 1 fire, 2 arcane
        var isGhost: Boolean = false,
        var ghostValid: Boolean = false,
        var isAlly: Boolean = false,
        var isBoss: Boolean = false,
        var isHarvestNearby: Boolean = false,
        var isHighlightedPickup: Boolean = false,
        var isHero: Boolean = false,
        var customRingColor: Int = 0
    )

    private val itemPool = ArrayList<DrawableItem>(180)
    private var poolIdx = 0

    private fun acquireItem(): DrawableItem {
        if (poolIdx >= itemPool.size) itemPool.add(DrawableItem())
        return itemPool[poolIdx++]
    }

    private fun drainPendingChunkOps() {
        if (engine.clearRequested) {
            engine.clearRequested = false
            chunkBitmaps.values.forEach { if (!it.isRecycled) it.recycle() }
            chunkBitmaps.clear()
        }
        val remIter = engine.pendingRemovals.iterator()
        while (remIter.hasNext()) {
            val coord = remIter.next()
            remIter.remove()
            chunkBitmaps.remove(coord)?.let { if (!it.isRecycled) it.recycle() }
        }
        var uploaded = 0
        val upIter = engine.pendingUploads.entries.iterator()
        while (upIter.hasNext() && uploaded < 4) {
            val (coord, bmp) = upIter.next()
            upIter.remove()
            chunkBitmaps.remove(coord)?.let { if (it !== bmp && !it.isRecycled) it.recycle() }
            if (!bmp.isRecycled) chunkBitmaps[coord] = bmp
            uploaded++
        }
    }

    fun setRunning(running: Boolean) {
        isActive = running
        if (running) postInvalidateOnAnimation()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isActive = true
        postInvalidateOnAnimation()
    }

    override fun onDetachedFromWindow() {
        isActive = false
        super.onDetachedFromWindow()
    }

    private fun worldToScreenX(wx: Float): Float = halfW + (wx - camX) * pxPerMeterX
    private fun worldToScreenY(wx: Float, wy: Float, wz: Float): Float =
        halfH + (wz - camZ) * pxPerMeterZ - (wy - camY) * (pxPerMeterX * 0.16f)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val frameStartNs = System.nanoTime()
        val dt = ((frameStartNs - lastTickNs) / 1_000_000_000f).coerceIn(0.005f, 0.08f)
        lastTickNs = frameStartNs
        val timeSec = (frameStartNs - startNs) / 1_000_000_000f
        drawCalls = 0

        canvas.drawColor(0xFF0E1B1A.toInt())
        drainPendingChunkOps()
        val snap = engine.snapshot ?: run {
            if (isActive) postInvalidateOnAnimation()
            return
        }
        if (!assets.isLoaded) {
            assets.ensureLoaded()
        }

        // Responsive density-aware pixel scale (keeps framing crisp across phones & tablets!)
        val densityBase = (resources.displayMetrics.density * 14f).coerceIn(22f, 46f)
        val zoom = snap.zoom.coerceIn(0.70f, 1.55f)
        pxPerMeterX = densityBase * zoom
        pxPerMeterZ = pxPerMeterX * 0.74f // Signature 3/4 oblique top-down tilt!
        halfW = width * 0.5f
        halfH = height * 0.54f // Bias hero slightly lower-center so more horizon/north shows ahead!

        val shakeX = if (snap.screenShake > 0f) sin(timeSec * 55f) * snap.screenShake * 10f else 0f
        val shakeY = if (snap.screenShake > 0f) cos(timeSec * 63f) * snap.screenShake * 8f else 0f
        camX = snap.player.x + shakeX / pxPerMeterX
        camZ = snap.player.z + shakeY / pxPerMeterZ
        camY = snap.player.y

        val climate = snap.climate
        val weather = climate.weather()
        val windMag = sqrt(climate.windX * climate.windX + climate.windZ * climate.windZ)

        // 1. Draw cached painterly terrain chunk bitmaps (only 4–9 draw calls!)
        val chunkSize = WorldGenerator.CHUNK_SIZE
        for ((coord, bmp) in chunkBitmaps) {
            if (bmp.isRecycled) continue
            val wx0 = coord.cx * chunkSize
            val wz0 = coord.cz * chunkSize
            val sx0 = worldToScreenX(wx0)
            val sx1 = worldToScreenX(wx0 + chunkSize)
            val sy0 = worldToScreenY(wx0, camY, wz0)
            val sy1 = worldToScreenY(wx0, camY, wz0 + chunkSize)
            if (sx1 < -20f || sx0 > width + 20f || sy1 < -20f || sy0 > height + 20f) continue
            // Slight 1px overlap avoids hairline seams between adjacent chunks
            dstRect.set(sx0 - 1f, sy0 - 1f, sx1 + 1f, sy1 + 1f)
            srcRect.set(0, 0, bmp.width, bmp.height)
            canvas.drawBitmap(bmp, srcRect, dstRect, bitmapPaint)
            drawCalls++
        }

        // 2. Animated water shimmer glints & gentle footsteps dust puffs
        drawWaterShimmer(canvas, timeSec)
        if (snap.isMoving && snap.jumpHeight < 0.1f) {
            puffTimer += dt
            if (puffTimer >= 0.14f) {
                puffTimer = 0f
                if (stepPuffs.size < 16) stepPuffs.add(Puff(snap.player.x, snap.player.z + 0.1f, 0.55f))
            }
        }
        val iter = stepPuffs.iterator()
        while (iter.hasNext()) {
            val puff = iter.next()
            puff.life -= dt
            if (puff.life <= 0f) { iter.remove(); continue }
            val a = (puff.life / 0.55f).coerceIn(0f, 1f)
            particlePaint.color = Color.argb((a * 115f).toInt(), 218, 206, 178)
            val sx = worldToScreenX(puff.x)
            val sy = worldToScreenY(puff.x, heightSampler(puff.x, puff.z), puff.z)
            canvas.drawCircle(sx, sy, (1f - a * 0.4f) * 0.34f * pxPerMeterX, particlePaint)
            drawCalls++
        }

        // 3. Collect all props, structures, creatures, hero & build ghost for Y/Z-sorted depth drawing
        renderQueue.clear()
        poolIdx = 0
        val cullPad = 14f
        val minVisX = camX - halfW / pxPerMeterX - cullPad
        val maxVisX = camX + halfW / pxPerMeterX + cullPad
        val minVisZ = camZ - halfH / pxPerMeterZ - cullPad
        val maxVisZ = camZ + (height - halfH) / pxPerMeterZ + cullPad

        for (p in snap.props) {
            if (p.x < minVisX || p.x > maxVisX || p.z < minVisZ || p.z > maxVisZ) continue
            val bmp = assets.propSprite(p.type) ?: continue
            val item = acquireItem()
            item.sortZ = p.z
            item.wx = p.x; item.wy = p.y; item.wz = p.z
            item.bitmap = bmp
            item.hitFlash = false
            item.telegraphPulse = 0f
            item.hpRatio = -1f
            item.bobPx = 0f
            item.isGhost = false
            item.isAlly = false
            item.isBoss = false
            val pdx = p.x - snap.player.x
            val pdz = p.z - snap.player.z
            item.isHarvestNearby = p.harvestable && (pdx * pdx + pdz * pdz) < 81f
            item.isHighlightedPickup = p.harvestable && p.id == snap.highlightedPropId
            item.flipX = (p.id.hashCode() and 1) != 0 && p.type != PropType.CAMP_OUTPOST
            item.swayPhase = p.x * 0.35f + p.z * 0.21f
            when (p.type) {
                PropType.OAK_TREE -> { item.targetWidthM = 5.4f * p.scale; item.anchorY = 0.90f; item.shadowRadiusM = 1.9f * p.scale; item.swayAmp = 0.032f * windMag; item.glowType = 0 }
                PropType.CONIFER_TREE -> { item.targetWidthM = 4.5f * p.scale; item.anchorY = 0.92f; item.shadowRadiusM = 1.5f * p.scale; item.swayAmp = 0.025f * windMag; item.glowType = 0 }
                PropType.PALM_TREE -> { item.targetWidthM = 4.8f * p.scale; item.anchorY = 0.92f; item.shadowRadiusM = 1.4f * p.scale; item.swayAmp = 0.045f * windMag; item.glowType = 0 }
                PropType.DEAD_TREE -> { item.targetWidthM = 4.2f * p.scale; item.anchorY = 0.92f; item.shadowRadiusM = 1.3f * p.scale; item.swayAmp = 0f; item.glowType = 0 }
                PropType.REED_CLUSTER -> { item.targetWidthM = 2.1f * p.scale; item.anchorY = 0.92f; item.shadowRadiusM = 0.7f * p.scale; item.swayAmp = 0.06f * windMag; item.glowType = 0 }
                PropType.CRYSTAL_SPIRE -> { item.targetWidthM = 2.7f * p.scale; item.anchorY = 0.92f; item.shadowRadiusM = 0.95f * p.scale; item.swayAmp = 0f; item.glowType = 2 }
                PropType.LEY_MONOLITH -> { item.targetWidthM = 3.8f * p.scale; item.anchorY = 0.93f; item.shadowRadiusM = 1.3f * p.scale; item.swayAmp = 0f; item.glowType = 2 }
                PropType.BOULDER, PropType.ORE_VEIN -> { item.targetWidthM = 2.6f * p.scale; item.anchorY = 0.88f; item.shadowRadiusM = 1.15f * p.scale; item.swayAmp = 0f; item.glowType = 0 }
                PropType.BERRY_BUSH, PropType.HERB_PATCH -> { item.targetWidthM = 2.0f * p.scale; item.anchorY = 0.88f; item.shadowRadiusM = 0.82f * p.scale; item.swayAmp = 0.028f * windMag; item.glowType = if (p.biome == BiomeType.ARCANE_SANCTUARY) 2 else 0 }
                PropType.RUIN_ARCH -> { item.targetWidthM = 5.4f * p.scale; item.anchorY = 0.91f; item.shadowRadiusM = 2.0f * p.scale; item.swayAmp = 0f; item.glowType = 2 }
                PropType.CAMP_OUTPOST -> { item.targetWidthM = 6.2f * p.scale; item.anchorY = 0.89f; item.shadowRadiusM = 2.6f * p.scale; item.swayAmp = 0f; item.glowType = 1 }
                PropType.VOLCANIC_VENT -> { item.targetWidthM = 3.8f * p.scale; item.anchorY = 0.88f; item.shadowRadiusM = 1.55f * p.scale; item.swayAmp = 0f; item.glowType = 1 }
            }
            renderQueue.add(item)
        }

        for (st in snap.structures) {
            if (st.x < minVisX || st.x > maxVisX || st.z < minVisZ || st.z > maxVisZ) continue
            val sType = StructureType.entries.firstOrNull { it.id == st.typeId } ?: continue
            val bmp = assets.structureSprite(sType) ?: continue
            val item = acquireItem()
            item.sortZ = if (sType == StructureType.FOUNDATION) st.z - 0.6f else st.z
            item.wx = st.x; item.wy = st.y; item.wz = st.z
            item.bitmap = bmp
            item.hitFlash = false
            item.telegraphPulse = 0f
            item.hpRatio = -1f
            item.bobPx = 0f
            item.flipX = false
            item.swayAmp = 0f
            item.isGhost = false
            item.isAlly = false
            item.isBoss = false
            item.isHarvestNearby = false
            item.isHighlightedPickup = false
            when (sType) {
                StructureType.FOUNDATION -> { item.targetWidthM = 3.8f; item.anchorY = 0.72f; item.shadowRadiusM = 1.6f; item.glowType = 0 }
                StructureType.ARCH_WALL -> { item.targetWidthM = 3.8f; item.anchorY = 0.90f; item.shadowRadiusM = 1.5f; item.glowType = 0 }
                StructureType.DOORWAY -> { item.targetWidthM = 3.1f; item.anchorY = 0.92f; item.shadowRadiusM = 1.1f; item.glowType = 0 }
                StructureType.PITCHED_ROOF -> { item.targetWidthM = 4.4f; item.anchorY = 0.86f; item.shadowRadiusM = 1.9f; item.glowType = 0 }
                StructureType.CAMPFIRE -> { item.targetWidthM = 2.4f; item.anchorY = 0.82f; item.shadowRadiusM = 1.0f; item.glowType = 1 }
                StructureType.STORAGE_CHEST -> { item.targetWidthM = 2.2f; item.anchorY = 0.86f; item.shadowRadiusM = 0.95f; item.glowType = 0 }
                StructureType.WORKBENCH -> { item.targetWidthM = 2.9f; item.anchorY = 0.87f; item.shadowRadiusM = 1.25f; item.glowType = 0 }
                StructureType.ALCHEMY_ALTAR -> { item.targetWidthM = 2.4f; item.anchorY = 0.90f; item.shadowRadiusM = 1.05f; item.glowType = 2 }
            }
            renderQueue.add(item)
        }

        for (c in snap.creatures) {
            if (c.aiState == CreatureAiState.DEAD) continue
            if (c.x < minVisX || c.x > maxVisX || c.z < minVisZ || c.z > maxVisZ) continue
            val sp = GameCatalog.species[c.speciesId] ?: continue
            val bmp = assets.creatureSprite(c.speciesId) ?: continue
            val item = acquireItem()
            item.sortZ = c.z
            item.wx = c.x; item.wy = c.y; item.wz = c.z
            item.bitmap = bmp
            item.targetWidthM = 2.45f * sp.scale
            item.anchorY = 0.92f
            item.shadowRadiusM = 0.88f * sp.scale
            item.flipX = c.speciesId != "ruin_guardian" && sin(Math.toRadians(c.rotationY.toDouble())).toFloat() < -0.05f
            item.swayAmp = 0f
            item.bobPx = abs(sin(timeSec * 5.2f + c.id.hashCode())) * 4f
            item.hitFlash = c.hitFlash > 0f
            item.telegraphPulse = if (c.aiState == CreatureAiState.TELEGRAPH) (0.55f + 0.45f * sin(timeSec * 22f)) else 0f
            val isBoss = c.speciesId.startsWith("boss_")
            item.hpRatio = if (c.hp < c.maxHp || isBoss) (c.hp / c.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f) else -1f
            item.glowType = if (c.speciesId == "ruin_guardian" || c.speciesId == "boss_frost_wyrm" || c.speciesId == "boss_archmage_specter") 2
                else if (c.speciesId == "ember_stalker" || c.speciesId == "boss_obsidian_titan") 1 else 0
            item.isGhost = false
            item.isAlly = false
            item.isBoss = isBoss
            item.isHarvestNearby = false
            item.isHighlightedPickup = false
            renderQueue.add(item)
        }

        // Kingdom walls, gatehouses, throne keeps, taverns, forges, stalls, spires, fountains & portals
        for (site in snap.kingdomSites) {
            if (site.centerX + site.radius + 14f < minVisX || site.centerX - site.radius - 14f > maxVisX ||
                site.centerZ + site.radius + 14f < minVisZ || site.centerZ - site.radius - 14f > maxVisZ) continue
            for (b in site.buildings) {
                if (b.x < minVisX - 8f || b.x > maxVisX + 8f || b.z < minVisZ - 8f || b.z > maxVisZ + 8f) continue
                val bmp = assets.namedSprite(b.spriteName) ?: continue
                val item = acquireItem()
                item.sortZ = b.z + b.depthBias
                item.wx = b.x; item.wy = b.y; item.wz = b.z
                item.bitmap = bmp
                item.targetWidthM = b.widthWorld
                item.anchorY = when (b.spriteName) {
                    "kingdom_fountain", "kingdom_well" -> 0.80f
                    "kingdom_banner", "kingdom_lantern", "prop_war_banner" -> 0.94f
                    else -> 0.88f
                }
                item.shadowRadiusM = b.widthWorld * 0.42f
                item.flipX = false
                item.swayAmp = if (b.waveFlag) 0.045f * windMag.coerceAtLeast(0.45f) else 0f
                item.swayPhase = b.x * 0.25f + b.z * 0.17f
                item.bobPx = 0f
                item.hitFlash = false
                item.telegraphPulse = 0f
                item.hpRatio = -1f
                item.glowType = when {
                    b.emissiveArcane -> 2
                    b.emissiveWarm -> 1
                    else -> 0
                }
                item.isGhost = false
                item.isAlly = false
                item.isBoss = false
                item.isHarvestNearby = false
                item.isHighlightedPickup = false
                renderQueue.add(item)
            }
        }

        // Ambient patrolling guards, villagers, bandits & cultists
        for (npc in snap.ambientNpcs) {
            if (!npc.alive) continue
            if (npc.x < minVisX || npc.x > maxVisX || npc.z < minVisZ || npc.z > maxVisZ) continue
            val bmp = assets.namedSprite(npc.spriteName) ?: continue
            val item = acquireItem()
            item.sortZ = npc.z
            item.wx = npc.x; item.wy = npc.y; item.wz = npc.z
            item.bitmap = bmp
            item.targetWidthM = if (npc.roleTag == "King") 2.65f else 2.25f
            item.anchorY = 0.94f
            item.shadowRadiusM = if (npc.roleTag == "King") 0.85f else 0.72f
            item.flipX = !npc.facingRight
            item.swayAmp = 0f
            item.bobPx = abs(sin(timeSec * 3.8f + npc.phase)) * (if (npc.isStationary) 1.4f else 2.8f)
            item.hitFlash = npc.hitFlash > 0f
            item.telegraphPulse = 0f
            item.hpRatio = if (!npc.isFriendly && npc.hp < npc.maxHp) (npc.hp / npc.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f) else -1f
            item.glowType = if (npc.roleTag == "Mage") 2 else 0
            item.isGhost = false
            item.isAlly = npc.isFriendly && npc.spriteName == "npc_royal_guard"
            item.isBoss = false
            item.isHarvestNearby = false
            item.isHighlightedPickup = npc.id == snap.highlightedNpcId
            item.isHero = false
            item.customRingColor = if (!npc.isFriendly) 0xAAE34F4F.toInt() else 0
            renderQueue.add(item)
        }

        // Recruited AI Companions fighting beside the hero!
        for (comp in snap.companions) {
            if (comp.hp <= 0f) continue
            if (comp.x < minVisX || comp.x > maxVisX || comp.z < minVisZ || comp.z > maxVisZ) continue
            val bmp = assets.namedSprite(comp.spriteName) ?: assets.playerSprite(PlayerPose.IDLE) ?: continue
            val item = acquireItem()
            item.sortZ = comp.z
            item.wx = comp.x; item.wy = comp.y; item.wz = comp.z
            item.bitmap = bmp
            item.targetWidthM = 2.38f
            item.anchorY = 0.94f
            item.shadowRadiusM = 0.76f
            item.flipX = !comp.facingRight
            item.swayAmp = 0f
            item.bobPx = abs(sin(timeSec * 5.0f + comp.id.hashCode())) * 3.5f
            item.hitFlash = comp.hitFlash > 0f
            item.telegraphPulse = 0f
            item.hpRatio = (comp.hp / comp.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
            item.glowType = 2
            item.isGhost = false
            item.isAlly = true
            item.isBoss = false
            item.isHarvestNearby = false
            item.isHighlightedPickup = false
            renderQueue.add(item)
        }

        // Ambient decorative arcane wisps near the hero in arcane biome or twilight/night
        assets.wispSprite?.let { wisp ->
            val count = if (snap.currentBiome == BiomeType.ARCANE_SANCTUARY) 3 else 1
            for (i in 0 until count) {
                val wx = snap.player.x + cos(timeSec * 0.45f + i * 2.1f) * (6.5f + i * 2.5f)
                val wz = snap.player.z + sin(timeSec * 0.38f + i * 2.1f) * (5.2f + i * 1.8f)
                val item = acquireItem()
                item.sortZ = wz + 0.05f
                item.wx = wx; item.wy = heightSampler(wx, wz) + 1.3f + sin(timeSec * 2.6f + i) * 0.35f; item.wz = wz
                item.bitmap = wisp
                item.targetWidthM = 1.25f
                item.anchorY = 0.55f
                item.shadowRadiusM = 0.32f
                item.flipX = sin(timeSec * 0.45f + i * 2.1f) > 0f
                item.swayAmp = 0.04f
                item.swayPhase = timeSec * 2f + i
                item.bobPx = 0f
                item.hitFlash = false
                item.telegraphPulse = 0f
                item.hpRatio = -1f
                item.glowType = 2
                item.isGhost = false
                item.isHarvestNearby = false
                item.isHighlightedPickup = false
                renderQueue.add(item)
            }
        }

        // Hero Traveler sprite — unique artwork for Ksatria (warrior), Penjelajah (ranger), Alkimia (mage) with 4-frame walk cycle!
        val heroPose = when {
            snap.swingAnim > 0.10f -> PlayerPose.ATTACK
            snap.isBlocking -> PlayerPose.BLOCK
            snap.isMoving && snap.jumpHeight < 0.08f -> PlayerPose.WALK
            else -> PlayerPose.IDLE
        }
        val walkFrameIdx = ((snap.walkPhase / 1.15f).toInt() and 3)
        assets.heroSprite(snap.heroClassId, heroPose, walkFrameIdx)?.let { heroBmp ->
            val item = acquireItem()
            item.sortZ = snap.player.z
            item.wx = snap.player.x
            item.wy = snap.player.y + snap.jumpHeight
            item.wz = snap.player.z
            item.bitmap = heroBmp
            item.targetWidthM = when {
                heroPose == PlayerPose.ATTACK && snap.heroClassId == "warrior" -> 3.85f
                heroPose == PlayerPose.ATTACK && snap.heroClassId == "mage" -> 3.55f
                heroPose == PlayerPose.ATTACK -> 2.85f
                else -> 2.75f
            }
            item.anchorY = 0.95f
            item.shadowRadiusM = 0.80f
            item.flipX = !snap.facingRight
            // Subtle stride lean on moving hero + organic breathing when idle
            item.swayAmp = if (heroPose == PlayerPose.WALK) (if (snap.facingRight) -0.028f else 0.028f) else 0f
            item.swayPhase = snap.walkPhase * 2f
            item.bobPx = if (heroPose == PlayerPose.WALK) abs(sin(snap.walkPhase * 1.4f)) * 4.5f else sin(timeSec * 2.5f) * 1.8f
            item.hitFlash = false
            item.telegraphPulse = 0f
            item.hpRatio = -1f
            item.glowType = when {
                snap.isBlocking -> 2
                heroPose == PlayerPose.ATTACK && snap.heroClassId == "mage" -> 2
                else -> 0
            }
            item.isGhost = false
            item.isHarvestNearby = false
            item.isHighlightedPickup = false
            item.isHero = true
            item.customRingColor = snap.heroCloakColorArgb
            renderQueue.add(item)
        }

        // Build placement holographic sprite preview
        val preview = snap.buildPreview
        val previewType = snap.buildPreviewType
        if (preview != null && previewType != null) {
            assets.structureSprite(previewType)?.let { pBmp ->
                val item = acquireItem()
                item.sortZ = preview.third + 0.02f
                item.wx = preview.first; item.wy = preview.second; item.wz = preview.third
                item.bitmap = pBmp
                item.targetWidthM = if (previewType == StructureType.CAMPFIRE || previewType == StructureType.STORAGE_CHEST) 2.4f else 3.8f
                item.anchorY = 0.88f
                item.shadowRadiusM = 1.25f
                item.flipX = false
                item.swayAmp = 0f
                item.bobPx = 0f
                item.hitFlash = false
                item.telegraphPulse = 0f
                item.hpRatio = -1f
                item.glowType = 0
                item.isGhost = true
                item.ghostValid = snap.buildPreviewValid
                item.isHarvestNearby = false
                item.isHighlightedPickup = false
                renderQueue.add(item)
            }
        }

        renderQueue.sortBy { it.sortZ }

        // Render sorted shadows + glows + sprites!
        for (item in renderQueue) {
            val bmp = item.bitmap ?: continue
            val sx = worldToScreenX(item.wx)
            val groundY = worldToScreenY(item.wx, heightSampler(item.wx, item.wz), item.wz)
            val sy = worldToScreenY(item.wx, item.wy, item.wz) - item.bobPx

            // Soft oblique ground contact shadow
            val srX = item.shadowRadiusM * pxPerMeterX
            val srY = srX * 0.36f
            dstRect.set(sx - srX + srX * 0.14f, groundY - srY + 2f, sx + srX + srX * 0.14f, groundY + srY + 2f)
            canvas.drawOval(dstRect, shadowPaint)

            // Warm campfire / arcane ground glow pool
            if (item.glowType > 0) {
                val pulse = 0.88f + sin(timeSec * (if (item.glowType == 1) 8f else 2.6f) + item.wx) * 0.12f
                val rad = pxPerMeterX * (if (item.glowType == 1) 4.4f else 3.2f) * pulse
                glowMatrix.setScale(rad, rad * 0.72f)
                glowMatrix.postTranslate(sx, groundY - rad * 0.08f)
                val shader = if (item.glowType == 1) campfireGlowShader else arcaneGlowShader
                shader.setLocalMatrix(glowMatrix)
                glowPaint.shader = shader
                canvas.drawOval(sx - rad, groundY - rad * 0.72f, sx + rad, groundY + rad * 0.72f, glowPaint)
            }

            // Hostile telegraph warning circle on ground
            if (item.telegraphPulse > 0f) {
                val r = 1.65f * pxPerMeterX * (0.85f + item.telegraphPulse * 0.25f)
                ringPaint.color = Color.argb((item.telegraphPulse * 220f).toInt().coerceIn(0, 255), 255, 72, 66)
                canvas.drawOval(sx - r, groundY - r * 0.55f, sx + r, groundY + r * 0.55f, ringPaint)
            }

            if (item.isGhost) {
                val r = item.shadowRadiusM * pxPerMeterX * 1.15f
                ringPaint.color = if (item.ghostValid) 0xCC3AE8B2.toInt() else 0xCCE84848.toInt()
                canvas.drawOval(sx - r, groundY - r * 0.5f, sx + r, groundY + r * 0.5f, ringPaint)
            } else if (item.isBoss) {
                val pulse = 0.90f + 0.14f * sin(timeSec * 5.5f)
                val r = item.shadowRadiusM * pxPerMeterX * 1.32f * pulse
                ringPaint.color = 0xD0C23A49.toInt()
                ringPaint.strokeWidth = 6f
                canvas.drawOval(sx - r, groundY - r * 0.44f, sx + r, groundY + r * 0.44f, ringPaint)
                ringPaint.strokeWidth = 4f
            } else if (item.isAlly) {
                val r = item.shadowRadiusM * pxPerMeterX * 1.05f
                ringPaint.color = 0x99E4BD62.toInt()
                ringPaint.strokeWidth = 3f
                canvas.drawOval(sx - r, groundY - r * 0.44f, sx + r, groundY + r * 0.44f, ringPaint)
                ringPaint.strokeWidth = 4f
            } else if (item.isHero) {
                val r = item.shadowRadiusM * pxPerMeterX * 1.18f
                val cc = item.customRingColor
                ringPaint.color = Color.argb(200, Color.red(cc), Color.green(cc), Color.blue(cc))
                ringPaint.strokeWidth = 4.5f
                canvas.drawOval(sx - r, groundY - r * 0.44f, sx + r, groundY + r * 0.44f, ringPaint)
                ringPaint.strokeWidth = 4f
            } else if (item.isHighlightedPickup) {
                val pulse = 0.92f + 0.14f * sin(timeSec * 6.5f)
                val r = (item.shadowRadiusM * 1.28f * pulse).coerceAtLeast(1.1f) * pxPerMeterX
                ringPaint.color = snap.highlightedPropRarityColorArgb
                ringPaint.strokeWidth = 5f
                canvas.drawOval(sx - r, groundY - r * 0.46f, sx + r, groundY + r * 0.46f, ringPaint)
                ringPaint.strokeWidth = 4f
            } else if (item.customRingColor != 0) {
                val r = item.shadowRadiusM * pxPerMeterX * 1.08f
                ringPaint.color = item.customRingColor
                ringPaint.strokeWidth = 3f
                canvas.drawOval(sx - r, groundY - r * 0.44f, sx + r, groundY + r * 0.44f, ringPaint)
                ringPaint.strokeWidth = 4f
            } else if (item.isHarvestNearby) {
                val pulse = 0.55f + 0.35f * sin(timeSec * 3.8f + item.swayPhase)
                val r = (item.shadowRadiusM * 1.08f).coerceAtLeast(0.85f) * pxPerMeterX
                ringPaint.color = Color.argb((pulse * 130f).toInt(), 243, 206, 116)
                ringPaint.strokeWidth = 2.5f
                canvas.drawOval(sx - r, groundY - r * 0.44f, sx + r, groundY + r * 0.44f, ringPaint)
                ringPaint.strokeWidth = 4f
            }

            val drawW = item.targetWidthM * pxPerMeterX
            val drawH = drawW * (bmp.height.toFloat() / bmp.width.coerceAtLeast(1).toFloat())
            val toDraw = if (item.flipX) assets.flippedHorizontal(bmp) else bmp
            val paint = when {
                item.isGhost && item.ghostValid -> ghostValidPaint
                item.isGhost -> ghostInvalidPaint
                item.hitFlash -> flashPaint
                else -> bitmapPaint
            }

            if (item.swayAmp > 0.001f) {
                canvas.save()
                val skewX = sin(timeSec * 2.1f + item.swayPhase) * item.swayAmp
                canvas.skew(skewX, 0f)
                val adjustedSx = sx - sy * skewX
                dstRect.set(adjustedSx - drawW * 0.5f, sy - drawH * item.anchorY, adjustedSx + drawW * 0.5f, sy + drawH * (1f - item.anchorY))
                canvas.drawBitmap(toDraw, null, dstRect, paint)
                canvas.restore()
            } else {
                dstRect.set(sx - drawW * 0.5f, sy - drawH * item.anchorY, sx + drawW * 0.5f, sy + drawH * (1f - item.anchorY))
                canvas.drawBitmap(toDraw, null, dstRect, paint)
            }
            drawCalls++

            // Compact overhead HP bar for damaged creatures, companions, and bosses
            if (item.hpRatio in 0f..0.99f || item.isBoss) {
                val bw = (if (item.isBoss) 3.4f else 1.6f) * pxPerMeterX
                val bh = if (item.isBoss) 10f else 7f
                val bx = sx - bw * 0.5f
                val by = sy - drawH * item.anchorY - (if (item.isBoss) 18f else 12f)
                canvas.drawRoundRect(bx - 1.5f, by - 1.5f, bx + bw + 1.5f, by + bh + 1.5f, 4f, 4f, hpBgPaint)
                canvas.drawRoundRect(bx, by, bx + bw * item.hpRatio.coerceIn(0f, 1f), by + bh, 3f, 3f, if (item.isAlly) allyHpFillPaint else hpFillPaint)
            }
        }

        // 4. Class-specific Attack VFX + footstep dust puffs + spell burst ring
        if (snap.isMoving && snap.jumpHeight < 0.08f) {
            val dirSign = if (snap.facingRight) -1f else 1f
            val footX = worldToScreenX(snap.player.x) + dirSign * pxPerMeterX * 0.35f
            val footY = worldToScreenY(snap.player.x, snap.player.y, snap.player.z) + 4f
            for (d in 0..2) {
                val p = ((timeSec * 3.8f + d * 0.33f) % 1f)
                val puffX = footX + dirSign * p * 26f
                val puffY = footY - p * 10f - sin(p * 3.14f) * 6f
                val alpha = ((1f - p) * 125f).toInt().coerceIn(0, 125)
                particlePaint.color = Color.argb(alpha, 232, 220, 194)
                canvas.drawCircle(puffX, puffY, 4f + p * 7f, particlePaint)
            }
        }
        if (snap.swingAnim > 0.04f) {
            val hsx = worldToScreenX(snap.player.x)
            val hsy = worldToScreenY(snap.player.x, snap.player.y + 1.15f + snap.jumpHeight, snap.player.z)
            val progress = 1f - snap.swingAnim.coerceIn(0f, 1f)
            val alpha = (snap.swingAnim.coerceIn(0f, 1f) * 240f).toInt()
            val dir = if (snap.facingRight) 1f else -1f
            when (snap.heroClassId) {
                "warrior" -> {
                    val r = (1.6f + progress * 1.45f) * pxPerMeterX
                    val oval = RectF(hsx + dir * r * 0.25f - r, hsy - r * 0.72f, hsx + dir * r * 0.25f + r, hsy + r * 0.72f)
                    ringPaint.color = Color.argb(alpha, 255, 220, 128)
                    ringPaint.strokeWidth = 10f * snap.swingAnim + 3f
                    val startAngle = if (snap.facingRight) -68f + progress * 30f else 112f - progress * 30f
                    canvas.drawArc(oval, startAngle, 136f, false, ringPaint)
                    ringPaint.strokeWidth = 4f
                }
                "ranger" -> {
                    val len = 3.2f * pxPerMeterX
                    val travel = progress * 4.4f * pxPerMeterX
                    val ax = hsx + dir * (0.9f * pxPerMeterX + travel)
                    ringPaint.color = Color.argb(alpha, 130, 245, 165)
                    ringPaint.strokeWidth = 5f
                    canvas.drawLine(ax - dir * len * 0.55f, hsy, ax + dir * len * 0.28f, hsy, ringPaint)
                    // Arrowhead tip
                    val tipX = ax + dir * len * 0.34f
                    canvas.drawLine(tipX, hsy, tipX - dir * 16f, hsy - 8f, ringPaint)
                    canvas.drawLine(tipX, hsy, tipX - dir * 16f, hsy + 8f, ringPaint)
                    ringPaint.strokeWidth = 4f
                }
                else -> { // mage arcane bolt streak + crystal glow
                    val travel = progress * 4.1f * pxPerMeterX
                    val ox = hsx + dir * (1.2f * pxPerMeterX + travel)
                    val orbR = 14f + sin(timeSec * 30f) * 3f
                    particlePaint.color = Color.argb(alpha, 90, 225, 245)
                    canvas.drawCircle(ox, hsy, orbR * 1.45f, particlePaint)
                    particlePaint.color = Color.argb(alpha, 255, 232, 138)
                    canvas.drawCircle(ox, hsy, orbR * 0.72f, particlePaint)
                }
            }
            drawCalls++
        }

        val burst = snap.castBurstPos
        if (burst != null && snap.castBurstAlpha > 0.02f) {
            val bsx = worldToScreenX(burst.first)
            val bsy = worldToScreenY(burst.first, burst.second, burst.third)
            val radius = (1.2f + (1f - snap.castBurstAlpha) * 3.8f) * pxPerMeterX
            ringPaint.color = Color.argb((snap.castBurstAlpha * 235f).toInt().coerceIn(0, 255), 76, 240, 224)
            ringPaint.strokeWidth = 6f * snap.castBurstAlpha + 2f
            canvas.drawOval(bsx - radius, bsy - radius * 0.62f, bsx + radius, bsy + radius * 0.62f, ringPaint)
            ringPaint.strokeWidth = 4f
            drawCalls++
        }

        // 5. Weather particles (respecting GraphicsTier budget)
        drawWeatherParticles(canvas, weather, timeSec)

        // 6. Dynamic Time-of-Day & Weather Atmospheric Wash
        drawDayNightOverlay(canvas, climate.timeOfDay, weather)

        // 6b. In-world glowing Kingdom District ground ring
        snap.highlightedDistrictPos?.let { (dx, dy, dz) ->
            val dsx = worldToScreenX(dx)
            val dsy = worldToScreenY(dx, dy, dz)
            val pulse = 0.90f + 0.14f * sin(timeSec * 5.0f)
            val r = 1.65f * pxPerMeterX * pulse
            ringPaint.color = 0xE6F3CE74.toInt()
            ringPaint.strokeWidth = 5f
            canvas.drawOval(dsx - r, dsy - r * 0.48f, dsx + r, dsy + r * 0.48f, ringPaint)
            ringPaint.strokeWidth = 4f
        }

        // 6b1. World-space pulsing Waypoint Beacon & Floating Guiding Arrow toward tutorial/quest/Atlas target!
        snap.waypointPos?.let { (tx, ty, tz) ->
            val wCol = snap.waypointColorArgb
            val dx = tx - snap.player.x
            val dz = tz - snap.player.z
            val distM = sqrt(dx * dx + dz * dz)
            if (distM > 2.2f) {
                val tsx = worldToScreenX(tx)
                val tsy = worldToScreenY(tx, ty, tz)
                // If target is near or inside viewport, draw pulsing beacon ring + bobbing chevron pin
                if (tsx > -120f && tsx < width + 120f && tsy > -120f && tsy < height + 120f) {
                    val pulse = 0.86f + 0.18f * sin(timeSec * 6.0f)
                    val br = 1.7f * pxPerMeterX * pulse
                    ringPaint.color = wCol
                    ringPaint.strokeWidth = 5.5f
                    canvas.drawOval(tsx - br, tsy - br * 0.48f, tsx + br, tsy + br * 0.48f, ringPaint)
                    ringPaint.strokeWidth = 4f
                    val pinY = tsy - 2.8f * pxPerMeterZ + sin(timeSec * 5.5f) * 9f
                    val arrowPath = android.graphics.Path().apply {
                        moveTo(tsx, pinY + 20f)
                        lineTo(tsx - 13f, pinY)
                        lineTo(tsx + 13f, pinY)
                        close()
                    }
                    particlePaint.color = wCol
                    canvas.drawPath(arrowPath, particlePaint)
                    ringPaint.color = 0xFF1E130B.toInt()
                    ringPaint.strokeWidth = 2.6f
                    canvas.drawPath(arrowPath, ringPaint)
                    ringPaint.strokeWidth = 4f
                }

                // Always draw a crisp orbiting directional arrow around the hero so player NEVER gets lost!
                val hsx = worldToScreenX(snap.player.x)
                val hsy = worldToScreenY(snap.player.x, snap.player.y + 0.9f, snap.player.z)
                val ang = kotlin.math.atan2(dz.toDouble(), dx.toDouble()).toFloat()
                val orbitR = (2.75f * pxPerMeterX).coerceIn(72f, 130f)
                val ax = hsx + cos(ang) * orbitR
                val ay = hsy + sin(ang) * orbitR * 0.72f
                canvas.save()
                canvas.translate(ax, ay)
                canvas.rotate(Math.toDegrees(ang.toDouble()).toFloat())
                val tip = android.graphics.Path().apply {
                    moveTo(18f, 0f)
                    lineTo(-10f, -11f)
                    lineTo(-5f, 0f)
                    lineTo(-10f, 11f)
                    close()
                }
                particlePaint.color = wCol
                canvas.drawPath(tip, particlePaint)
                ringPaint.color = 0xFF1A1008.toInt()
                ringPaint.strokeWidth = 2.4f
                canvas.drawPath(tip, ringPaint)
                ringPaint.strokeWidth = 4f
                canvas.restore()

                val dLabel = "${distM.toInt()}m"
                floatTextStroke.textSize = 24f
                floatTextFill.textSize = 24f
                floatTextFill.color = wCol
                canvas.drawText(dLabel, ax, ay + 30f, floatTextStroke)
                canvas.drawText(dLabel, ax, ay + 30f, floatTextFill)
                floatTextStroke.textSize = 30f
                floatTextFill.textSize = 30f
            }
        }

        // 6b2. Crisp overhead NPC nameplates + colored role dots (only within 32m so screen stays clean!)
        for (npc in snap.ambientNpcs) {
            if (!npc.alive || npc.displayName.isEmpty()) continue
            val ndx = npc.x - snap.player.x
            val ndz = npc.z - snap.player.z
            if (ndx * ndx + ndz * ndz > 1024f) continue
            val nsx = worldToScreenX(npc.x)
            val nsy = worldToScreenY(npc.x, npc.y + 2.55f, npc.z)
            if (nsx < -80f || nsx > width + 80f || nsy < -40f || nsy > height + 40f) continue
            val roleColor = when {
                !npc.isFriendly -> 0xFFE34F4F.toInt()
                npc.roleTag == "King" || npc.roleTag == "Merchant" || npc.roleTag == "Smith" || npc.roleTag == "Vault" || npc.roleTag == "Innkeeper" -> 0xFFF3CE74.toInt()
                npc.roleTag == "Mage" || npc.roleTag == "Apothecary" -> 0xFF45C6D6.toInt()
                else -> 0xFF42C77A.toInt()
            }
            val tw = npcNameTextPaint.measureText(npc.displayName)
            val padH = 9f
            val dotR = 5f
            val bw = padH + dotR * 2f + 6f + tw + padH
            val bh = 28f
            val left = nsx - bw * 0.5f
            val top = nsy - bh * 0.5f
            dstRect.set(left, top, left + bw, top + bh)
            canvas.drawRoundRect(dstRect, 9f, 9f, npcNameBgPaint)
            npcDotPaint.color = roleColor
            canvas.drawCircle(left + padH + dotR, top + bh * 0.5f, dotR, npcDotPaint)
            val fm = npcNameTextPaint.fontMetrics
            val ty = top + (bh - fm.bottom - fm.top) * 0.5f
            npcNameTextPaint.color = if (!npc.isFriendly) 0xFFFFB2B2.toInt() else 0xFFF6EBD3.toInt()
            canvas.drawText(npc.displayName, left + padH + dotR * 2f + 6f, ty, npcNameTextPaint)
        }

        // 6c. Crisp floating painted item-icon badge above the nearest pickupable prop
        val targetId = snap.highlightedPropId
        val targetLabel = snap.highlightedPropLabel
        if (targetId != null && targetLabel != null) {
            val targetProp = snap.props.firstOrNull { it.id == targetId }
            if (targetProp != null) {
                val bob = sin(timeSec * 4.5f) * 5f
                val px = worldToScreenX(targetProp.x)
                val py = worldToScreenY(targetProp.x, targetProp.y + 2.35f, targetProp.z) + bob
                val iconBmp = assets.iconSprite(snap.highlightedPropIconFile)
                val textW = lootBadgeTextPaint.measureText(targetLabel)
                val iconSz = if (iconBmp != null) 34f else 0f
                val padX = 12f
                val badgeW = padX + iconSz + (if (iconBmp != null) 8f else 0f) + textW + padX
                val badgeH = 44f
                val left = px - badgeW * 0.5f
                val top = py - badgeH * 0.5f
                dstRect.set(left, top, left + badgeW, top + badgeH)
                canvas.drawRoundRect(dstRect, 14f, 14f, lootBadgeBgPaint)
                lootBadgeBorderPaint.color = snap.highlightedPropRarityColorArgb
                canvas.drawRoundRect(dstRect, 14f, 14f, lootBadgeBorderPaint)
                var textX = left + padX
                if (iconBmp != null) {
                    val iconDst = RectF(left + padX, top + 5f, left + padX + iconSz, top + 5f + iconSz)
                    canvas.drawBitmap(iconBmp, null, iconDst, bitmapPaint)
                    textX += iconSz + 8f
                }
                val fm = lootBadgeTextPaint.fontMetrics
                val textY = top + (badgeH - fm.bottom - fm.top) * 0.5f
                canvas.drawText(targetLabel, textX, textY, lootBadgeTextPaint)
                drawCalls++
            }
        }

        // 7. Crisp outlined floating combat, gold, heal & XP text
        for (ft in snap.floatingTexts) {
            val progress = (ft.ageSec / ft.maxAgeSec).coerceIn(0f, 1f)
            val alpha = ((1f - progress * progress) * 255f).toInt().coerceIn(0, 255)
            val fx = worldToScreenX(ft.x)
            val fy = worldToScreenY(ft.x, ft.y + 2.2f + progress * 2.4f, ft.z)
            floatTextStroke.alpha = alpha
            floatTextFill.color = Color.argb(alpha, Color.red(ft.colorArgb), Color.green(ft.colorArgb), Color.blue(ft.colorArgb))
            canvas.drawText(ft.text, fx, fy, floatTextStroke)
            canvas.drawText(ft.text, fx, fy, floatTextFill)
        }

        // Diagnostics every 500ms
        frameCount++
        val now = System.nanoTime()
        if (now - lastFpsNs >= 500_000_000L) {
            val fps = ((frameCount * 1_000_000_000.0) / (now - lastFpsNs)).toInt()
            val frameMs = (now - frameStartNs) / 1_000_000f
            frameCount = 0
            lastFpsNs = now
            engine.onDiagnostics(RenderDiagnostics(fps, frameMs, chunkBitmaps.size, drawCalls))
        }

        if (isActive) postInvalidateOnAnimation()
    }

    private fun drawWaterShimmer(canvas: Canvas, timeSec: Float) {
        particlePaint.color = 0x35EAFBFF
        val w = width.toFloat()
        val h = height.toFloat()
        // Only check gentle grid across screen center so shimmer is virtually free
        val step = 110
        var sy = 40
        while (sy < h) {
            var sx = 40
            while (sx < w) {
                val wx = camX + (sx - halfW) / pxPerMeterX
                val wz = camZ + (sy - halfH) / pxPerMeterZ
                if (heightSampler(wx, wz) < WorldGenerator.WATER_LEVEL - 0.1f) {
                    val drift = sin(timeSec * 2.2f + wx * 0.5f + wz * 0.4f) * 14f
                    val len = 14f + sin(timeSec * 3.1f + wz) * 6f
                    canvas.drawRoundRect(sx + drift - len, sy.toFloat(), sx + drift + len, sy + 3f, 2f, 2f, particlePaint)
                }
                sx += step
            }
            sy += step
        }
    }

    private fun drawWeatherParticles(canvas: Canvas, weather: WeatherType, timeSec: Float) {
        val w = width.toFloat().coerceAtLeast(1f)
        val h = height.toFloat().coerceAtLeast(1f)
        val budget = engine.activeParticleBudget
        val count = when (weather) {
            WeatherType.CLEAR -> (budget / 8).coerceIn(18, 42)
            WeatherType.RAIN, WeatherType.STORM -> (budget / 2).coerceIn(48, 180)
            else -> (budget / 3).coerceIn(32, 120)
        }
        for (i in 0 until count) {
            val seedX = (i * 197.3f + (i * i * 0.7f)) % w
            val seedY = (i * 131.7f) % h
            when (weather) {
                WeatherType.RAIN, WeatherType.STORM -> {
                    val speed = if (weather == WeatherType.STORM) 920f else 680f
                    val px = (seedX - timeSec * 160f) % w
                    val py = (seedY + timeSec * speed) % h
                    val x = if (px < 0f) px + w else px
                    val y = if (py < 0f) py + h else py
                    particlePaint.color = 0x88CBE6FA.toInt()
                    particlePaint.strokeWidth = 2.5f
                    canvas.drawLine(x, y, x - 8f, y + 24f, particlePaint)
                }
                WeatherType.SNOW -> {
                    val px = (seedX + sin(timeSec * 1.4f + i) * 32f + w) % w
                    val py = (seedY + timeSec * 90f) % h
                    particlePaint.color = 0xD0F5FAFF.toInt()
                    canvas.drawCircle(px, py, 3.2f + (i % 3), particlePaint)
                }
                WeatherType.ASHFALL -> {
                    val px = (seedX + sin(timeSec * 1.2f + i) * 28f + w) % w
                    val py = (seedY + timeSec * 65f) % h
                    particlePaint.color = if (i % 3 == 0) 0xCCFF8238.toInt() else 0xAA88766E.toInt()
                    canvas.drawCircle(px, py, 2.8f + (i % 2), particlePaint)
                }
                WeatherType.ARCANE_STORM -> {
                    val px = (seedX + cos(timeSec * 1.6f + i) * 36f + w) % w
                    val py = (seedY - timeSec * 110f + h * 100f) % h
                    particlePaint.color = 0xCC3CEEE0.toInt()
                    canvas.drawCircle(px, py, 3.5f + (i % 3), particlePaint)
                }
                WeatherType.CLEAR -> {
                    val px = (seedX + sin(timeSec * 0.7f + i) * 24f + w) % w
                    val py = (seedY + cos(timeSec * 0.5f + i) * 18f + h) % h
                    val a = (50 + (sin(timeSec * 2.2f + i) * 35f).toInt()).coerceIn(15, 95)
                    particlePaint.color = Color.argb(a, 248, 224, 145)
                    canvas.drawCircle(px, py, 2.6f, particlePaint)
                }
            }
        }
        drawCalls++
    }

    private fun drawDayNightOverlay(canvas: Canvas, timeOfDay: Float, weather: WeatherType) {
        val sunAngle = (timeOfDay - 0.25f) * 2.0 * PI
        val sunY = sin(sunAngle).toFloat()
        val nightFactor = (1f - ((sunY + 0.12f) / 0.65f).coerceIn(0f, 1f)).coerceIn(0f, 1f)
        val twilight = (1f - abs(sunY - 0.08f) / 0.28f).coerceIn(0f, 1f)

        if (twilight > 0.05f) {
            overlayPaint.color = Color.argb((twilight * 42f).toInt(), 255, 132, 68)
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), overlayPaint)
        }
        if (nightFactor > 0.05f) {
            overlayPaint.color = Color.argb((nightFactor * 118f).toInt(), 12, 24, 48)
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), overlayPaint)
        }
        if (weather == WeatherType.STORM || weather == WeatherType.ARCANE_STORM) {
            val col = if (weather == WeatherType.ARCANE_STORM) Color.argb(46, 18, 92, 98) else Color.argb(54, 18, 28, 38)
            overlayPaint.color = col
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), overlayPaint)
        }
    }
}
