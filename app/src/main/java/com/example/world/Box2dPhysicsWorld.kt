package com.example.world

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.physics.box2d.Body
import com.badlogic.gdx.physics.box2d.BodyDef
import com.badlogic.gdx.physics.box2d.Box2D
import com.badlogic.gdx.physics.box2d.CircleShape
import com.badlogic.gdx.physics.box2d.FixtureDef
import com.badlogic.gdx.physics.box2d.PolygonShape
import com.badlogic.gdx.physics.box2d.World
import com.example.domain.model.KingdomSite
import com.example.domain.model.StructurePiece
import com.example.domain.model.StructureType
import com.example.domain.model.WorldProp
import kotlin.math.abs

/**
 * Genuine Box2D fixed-timestep physics engine driving TERRAFOLD's solid collision simulation.
 * - Converts all Aethelgard curtain walls, 8 gatehouse side stone tower pillars, corner watchtowers,
 *   buildings, fountains, bandit fort walls, nearby trees/boulders, and structures into static Box2D bodies.
 * - Steps a bullet-flagged dynamic Hero body at fixed 1/60s to mathematically prevent clipping or
 *   tunneling through stone walls even during rapid dodge/dash moves while sliding smoothly around corners.
 * - Safely degrades to null-op (fallback to WorldCollisionSolver) on JVM unit test hosts without JNI .so.
 */
class Box2dPhysicsWorld {

    private var world: World? = null
    private var heroBody: Body? = null
    private val staticKingdomBodies = mutableListOf<Body>()
    private val dynamicObstacleBodies = mutableMapOf<String, Body>()
    private var accumulator = 0f

    var isActive: Boolean = false
        private set

    fun initialize(startX: Float, startZ: Float, heroRadius: Float = 0.62f): Boolean {
        if (isActive && world != null) return true
        return try {
            Box2D.init()
            val w = World(Vector2(0f, 0f), true)
            val heroDef = BodyDef().apply {
                type = BodyDef.BodyType.DynamicBody
                position.set(startX, startZ)
                fixedRotation = true
                bullet = true // Prevents tunneling on fast dodge/dash!
                linearDamping = 10f
            }
            val body = w.createBody(heroDef)
            val shape = CircleShape().apply { radius = heroRadius }
            body.createFixture(FixtureDef().apply {
                this.shape = shape
                density = 1.0f
                friction = 0.0f // Smooth sliding along walls and gatehouse arches!
                restitution = 0.0f
            })
            shape.dispose()
            world = w
            heroBody = body
            isActive = true
            true
        } catch (_: Throwable) {
            isActive = false
            world = null
            heroBody = null
            false
        }
    }

    fun rebuildStaticKingdom(sites: List<KingdomSite>) {
        val w = world ?: return
        staticKingdomBodies.forEach { w.destroyBody(it) }
        staticKingdomBodies.clear()

        for (site in sites) {
            // Solid curtain walls, 8 gatehouse side tower pillars & bandit fort walls
            for (b in site.wallColliders) {
                val cx = (b.minX + b.maxX) * 0.5f
                val cz = (b.minZ + b.maxZ) * 0.5f
                val hw = ((b.maxX - b.minX) * 0.5f).coerceAtLeast(0.15f)
                val hz = ((b.maxZ - b.minZ) * 0.5f).coerceAtLeast(0.15f)
                staticKingdomBodies.add(createStaticBox(w, cx, cz, hw, hz))
            }

            // Solid buildings, watchtowers, fountains, wells & carts
            for (b in site.buildings) {
                when (b.spriteName) {
                    "kingdom_wall", "kingdom_gatehouse", "kingdom_banner",
                    "prop_war_banner", "kingdom_lantern", "dungeon_portal" -> Unit
                    "kingdom_fountain", "kingdom_well" ->
                        staticKingdomBodies.add(createStaticCircle(w, b.x, b.z, b.widthWorld * 0.36f))
                    "kingdom_cart" ->
                        staticKingdomBodies.add(createStaticCircle(w, b.x, b.z, b.widthWorld * 0.30f))
                    "kingdom_watchtower" ->
                        staticKingdomBodies.add(createStaticCircle(w, b.x, b.z - b.widthWorld * 0.06f, b.widthWorld * 0.39f))
                    else -> {
                        val hw = b.widthWorld * 0.42f
                        val zMin = b.z - b.widthWorld * 0.34f
                        val zMax = b.z + b.widthWorld * 0.09f
                        staticKingdomBodies.add(createStaticBox(w, b.x, (zMin + zMax) * 0.5f, hw, (zMax - zMin) * 0.5f))
                    }
                }
            }
        }
    }

    /**
     * Synchronizes nearby solid props & player-built structures within 24m of the hero into Box2D static bodies.
     */
    fun syncNearbyObstacles(heroX: Float, heroZ: Float, props: List<WorldProp>, structures: List<StructurePiece>) {
        val w = world ?: return
        val keepKeys = mutableSetOf<String>()

        for (p in props) {
            if (abs(p.x - heroX) > 24f || abs(p.z - heroZ) > 24f) continue
            val r = when (p.type) {
                com.example.domain.model.PropType.OAK_TREE,
                com.example.domain.model.PropType.CONIFER_TREE,
                com.example.domain.model.PropType.PALM_TREE,
                com.example.domain.model.PropType.DEAD_TREE -> 0.65f * p.scale
                com.example.domain.model.PropType.BOULDER,
                com.example.domain.model.PropType.ORE_VEIN -> 0.88f * p.scale
                com.example.domain.model.PropType.CRYSTAL_SPIRE,
                com.example.domain.model.PropType.LEY_MONOLITH,
                com.example.domain.model.PropType.VOLCANIC_VENT -> 0.85f * p.scale
                com.example.domain.model.PropType.CAMP_OUTPOST -> 1.55f * p.scale
                else -> 0f
            }
            if (r <= 0f) continue
            val key = "p_${p.id}"
            keepKeys.add(key)
            if (key !in dynamicObstacleBodies) {
                dynamicObstacleBodies[key] = createStaticCircle(w, p.x, p.z, r)
            }
        }

        for (st in structures) {
            if (abs(st.x - heroX) > 24f || abs(st.z - heroZ) > 24f) continue
            val sType = StructureType.entries.firstOrNull { it.id == st.typeId } ?: continue
            val r = when (sType) {
                StructureType.FOUNDATION, StructureType.DOORWAY, StructureType.PITCHED_ROOF -> 0f
                StructureType.ARCH_WALL -> 1.35f
                StructureType.CAMPFIRE -> 0.65f
                StructureType.STORAGE_CHEST -> 0.80f
                StructureType.WORKBENCH -> 1.05f
                StructureType.ALCHEMY_ALTAR -> 0.90f
            }
            if (r <= 0f) continue
            val key = "s_${st.id}"
            keepKeys.add(key)
            if (key !in dynamicObstacleBodies) {
                dynamicObstacleBodies[key] = createStaticCircle(w, st.x, st.z, r)
            }
        }

        val iter = dynamicObstacleBodies.entries.iterator()
        while (iter.hasNext()) {
            val (k, body) = iter.next()
            if (k !in keepKeys) {
                w.destroyBody(body)
                iter.remove()
            }
        }
    }

    fun teleportHero(x: Float, z: Float) {
        heroBody?.setTransform(x, z, 0f)
        heroBody?.setLinearVelocity(0f, 0f)
    }

    /**
     * Steps the hero body using Box2D fixed-timestep integration (1/60s), clamping deep water.
     */
    fun stepHero(
        desiredVelX: Float,
        desiredVelZ: Float,
        dt: Float,
        heightSampler: (Float, Float) -> Float
    ): Pair<Float, Float>? {
        val w = world ?: return null
        val hb = heroBody ?: return null

        val preX = hb.position.x
        val preZ = hb.position.y

        // Reject velocity component leading strictly into deep water
        var vx = desiredVelX
        var vz = desiredVelZ
        val probeX = preX + vx * 0.16f
        val probeZ = preZ + vz * 0.16f
        if (heightSampler(probeX, probeZ) < WorldGenerator.WATER_LEVEL - 0.55f) {
            if (heightSampler(probeX, preZ) >= WorldGenerator.WATER_LEVEL - 0.55f) {
                vz = 0f
            } else if (heightSampler(preX, probeZ) >= WorldGenerator.WATER_LEVEL - 0.55f) {
                vx = 0f
            } else {
                vx = 0f
                vz = 0f
            }
        }

        hb.setLinearVelocity(vx, vz)
        accumulator += dt.coerceIn(0f, 0.05f)
        val step = 1f / 60f
        while (accumulator >= step) {
            w.step(step, 6, 2)
            accumulator -= step
        }

        val outX = hb.position.x
        val outZ = hb.position.y
        return if (heightSampler(outX, outZ) < WorldGenerator.WATER_LEVEL - 0.55f) {
            hb.setTransform(preX, preZ, 0f)
            preX to preZ
        } else {
            outX to outZ
        }
    }

    private fun createStaticBox(w: World, cx: Float, cz: Float, hw: Float, hz: Float): Body {
        val def = BodyDef().apply {
            type = BodyDef.BodyType.StaticBody
            position.set(cx, cz)
        }
        val body = w.createBody(def)
        val poly = PolygonShape().apply { setAsBox(hw, hz) }
        body.createFixture(poly, 0f)
        poly.dispose()
        return body
    }

    private fun createStaticCircle(w: World, cx: Float, cz: Float, r: Float): Body {
        val def = BodyDef().apply {
            type = BodyDef.BodyType.StaticBody
            position.set(cx, cz)
        }
        val body = w.createBody(def)
        val circle = CircleShape().apply { radius = r.coerceAtLeast(0.15f) }
        body.createFixture(circle, 0f)
        circle.dispose()
        return body
    }

    fun dispose() {
        staticKingdomBodies.clear()
        dynamicObstacleBodies.clear()
        world?.dispose()
        world = null
        heroBody = null
        isActive = false
    }
}
