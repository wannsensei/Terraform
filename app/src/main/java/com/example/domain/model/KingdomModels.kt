package com.example.domain.model

import com.example.localization.AppLanguage
import com.example.world.BoxCollider
import com.example.world.DeterministicNoise
import com.example.world.WorldGenerator
import com.squareup.moshi.JsonClass
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class KingdomType(val id: String) {
    ROYAL_CITADEL("royal_citadel"),
    FRONTIER_VILLAGE("frontier_village"),
    WIZARD_SPIRE("wizard_spire"),
    BANDIT_FORT("bandit_fort"),
    BOSS_SANCTUM("boss_sanctum"),
    PLAYER_KINGDOM("player_kingdom");

    fun label(lang: AppLanguage): String = when (this) {
        ROYAL_CITADEL -> if (lang == AppLanguage.ID) "Kerajaan Agung" else "Royal Citadel"
        FRONTIER_VILLAGE -> if (lang == AppLanguage.ID) "Desa Perbatasan" else "Frontier Village"
        WIZARD_SPIRE -> if (lang == AppLanguage.ID) "Menara Sihir" else "Wizard Spire"
        BANDIT_FORT -> if (lang == AppLanguage.ID) "Benteng Bandit" else "Bandit Fort"
        BOSS_SANCTUM -> if (lang == AppLanguage.ID) "Suaka Bos" else "Boss Sanctum"
        PLAYER_KINGDOM -> if (lang == AppLanguage.ID) "Kerajaan Anda" else "Your Kingdom"
    }
}

enum class DistrictType(val id: String, val portraitId: String) {
    THRONE_HALL("throne_hall", "king"),
    GRAND_MARKET("grand_market", "merchant"),
    BLACKSMITH_FORGE("blacksmith_forge", "blacksmith"),
    APOTHECARY("apothecary", "apothecary"),
    TAVERN_INN("tavern_inn", "innkeeper"),
    QUEST_BOARD("quest_board", "guard"),
    ROYAL_VAULT("royal_vault", "king"),
    DUNGEON_GATE("dungeon_gate", "boss"),
    WAYSTONE_PORTAL("waystone_portal", "apothecary");

    fun label(lang: AppLanguage): String = when (this) {
        THRONE_HALL -> if (lang == AppLanguage.ID) "Istana Raja" else "Throne Hall"
        GRAND_MARKET -> if (lang == AppLanguage.ID) "Pasar Kerajaan" else "Royal Market"
        BLACKSMITH_FORGE -> if (lang == AppLanguage.ID) "Pandai Besi" else "Blacksmith"
        APOTHECARY -> if (lang == AppLanguage.ID) "Menara Sihir" else "Wizard Spire"
        TAVERN_INN -> if (lang == AppLanguage.ID) "Tavern & Guild" else "Tavern & Guild"
        QUEST_BOARD -> if (lang == AppLanguage.ID) "Papan Misi" else "Quest Board"
        ROYAL_VAULT -> if (lang == AppLanguage.ID) "Brankas Istana" else "Royal Vault"
        DUNGEON_GATE -> if (lang == AppLanguage.ID) "Gerbang Bos" else "Boss Sanctum"
        WAYSTONE_PORTAL -> if (lang == AppLanguage.ID) "Portal Teleport" else "Teleport Portal"
    }

    fun shortSign(lang: AppLanguage): String = when (this) {
        THRONE_HALL -> if (lang == AppLanguage.ID) "ISTANA RAJA" else "THRONE KEEP"
        GRAND_MARKET -> if (lang == AppLanguage.ID) "PASAR" else "MARKET"
        BLACKSMITH_FORGE -> if (lang == AppLanguage.ID) "PANDAI BESI" else "BLACKSMITH"
        APOTHECARY -> if (lang == AppLanguage.ID) "MENARA SIHIR" else "MAGIC SPIRE"
        TAVERN_INN -> if (lang == AppLanguage.ID) "TAVERN & GUILD" else "TAVERN & GUILD"
        QUEST_BOARD -> if (lang == AppLanguage.ID) "PAPAN MISI" else "QUESTS"
        ROYAL_VAULT -> if (lang == AppLanguage.ID) "BRANKAS" else "VAULT"
        DUNGEON_GATE -> if (lang == AppLanguage.ID) "GERBANG BOS" else "BOSS GATE"
        WAYSTONE_PORTAL -> if (lang == AppLanguage.ID) "PORTAL TELEPORT" else "TELEPORT"
    }
}

data class KingdomBuildingProp(
    val id: String,
    val spriteName: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val widthWorld: Float,
    val depthBias: Float = 0f,
    val emissiveWarm: Boolean = false,
    val emissiveArcane: Boolean = false,
    val waveFlag: Boolean = false
)

data class KingdomDistrictSpot(
    val id: String,
    val siteId: String,
    val siteName: String,
    val settlementId: String,
    val district: DistrictType,
    val npcName: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val interactRadius: Float = 7.5f
)

data class KingdomSite(
    val id: String,
    val settlementId: String,
    val name: String,
    val type: KingdomType,
    val centerX: Float,
    val centerZ: Float,
    val radius: Float,
    val factionId: String,
    val biome: BiomeType,
    val bossSpeciesId: String? = null,
    val bossTitle: String? = null,
    val buildings: List<KingdomBuildingProp> = emptyList(),
    val districts: List<KingdomDistrictSpot> = emptyList(),
    val wallColliders: List<BoxCollider> = emptyList(),
    val gateZSouth: Float? = null
)

@JsonClass(generateAdapter = true)
data class CompanionState(
    val id: String,
    val name: String,
    val role: String, // "guard", "ranger", "mage"
    val spriteName: String,
    var x: Float,
    var y: Float,
    var z: Float,
    var hp: Float = 120f,
    var maxHp: Float = 120f,
    val damage: Float = 18f,
    var following: Boolean = true,
    var facingRight: Boolean = true,
    var hitFlash: Float = 0f,
    var attackCooldown: Float = 0f
)

data class AmbientNpc(
    val id: String,
    val spriteName: String,
    val displayName: String = "",
    val roleTag: String = "Citizen",
    val homeX: Float,
    val homeZ: Float,
    var x: Float,
    var y: Float,
    var z: Float,
    var phase: Float,
    var facingRight: Boolean = true,
    val isFriendly: Boolean = true,
    val isStationary: Boolean = false,
    val patrolRadius: Float = 4.5f,
    val districtId: String? = null,
    val dialogueLine: String = "",
    var hp: Float = 90f,
    val maxHp: Float = 90f,
    var alive: Boolean = true,
    var hitFlash: Float = 0f,
    var attackCooldown: Float = 0f
)

data class FloatingTextEvent(
    val id: Long,
    val text: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val colorArgb: Int,
    var ageSec: Float = 0f,
    val maxAgeSec: Float = 1.15f
)

/**
 * Generates deterministic living Kingdoms, compact Walled Citadel Aethelgard (96x96m!),
 * Frontier Villages, Wizard Spires, Bandit Forts, and 3 Boss Sanctums with real solid
 * wall colliders, open passable gatehouses, Waystone Teleport Portals, and 22+ living named NPCs.
 */
object KingdomGenerator {

    const val AETHELGARD_CX = 0f
    const val AETHELGARD_CZ = 0f
    const val AETHELGARD_HALF = 48f // Compact, bustling 96m x 96m walled royal citadel!
    const val AETHELGARD_SOUTH_GATE_Z = AETHELGARD_CZ + AETHELGARD_HALF // +48f
    const val AETHELGARD_SPAWN_X = 0f
    const val AETHELGARD_SPAWN_Z = 24f // Inside South Gate facing Fountain, Portal & Royal Keep!

    fun generateWorldKingdoms(generator: WorldGenerator): List<KingdomSite> {
        val sites = mutableListOf<KingdomSite>()
        val noise = DeterministicNoise(generator.seed xor 0x51A7F3L)

        // 1. COMPACT ROYAL CITADEL AETHELGARD — 96x96m, centered at (0, 0)!
        sites.add(
            buildAethelgardCitadel(
                id = "kingdom_aethelgard",
                settlementId = "aethel_citadel",
                name = "Aethelgard",
                cx = AETHELGARD_CX,
                cz = AETHELGARD_CZ,
                factionId = "crown_of_aethel",
                generator = generator
            )
        )

        // 2. Frontier Village safely outside west-south wall
        sites.add(
            buildFrontierVillage(
                id = "village_oakhollow",
                settlementId = "oakhollow_village",
                name = "Oakhollow",
                cx = -210f,
                cz = 62f,
                factionId = "hearth_guild",
                generator = generator
            )
        )

        // 3. Arcane Wizard Spire safely outside east wall
        sites.add(
            buildWizardSpire(
                id = "spire_aether",
                settlementId = "aether_spire",
                name = "Menara Aether",
                cx = 148f,
                cz = -22f,
                factionId = "arcane_conclave",
                generator = generator
            )
        )

        // 4. Three towering Boss Sanctums reachable via Waystone Portal OR overland!
        sites.add(
            buildBossSanctum(
                id = "sanctum_frost_wyrm",
                settlementId = "aethel_citadel",
                name = "Frostspire Sanctum",
                cx = 135f,
                cz = -185f,
                bossId = "boss_frost_wyrm",
                bossTitle = "Frost Wyrm Sovereign",
                biome = BiomeType.SNOWY_TUNDRA,
                generator = generator
            )
        )
        sites.add(
            buildBossSanctum(
                id = "sanctum_obsidian_titan",
                settlementId = "aethel_citadel",
                name = "Obsidian Caldera",
                cx = -165f,
                cz = 175f,
                bossId = "boss_obsidian_titan",
                bossTitle = "Obsidian Titan",
                biome = BiomeType.VOLCANIC_CALDERA,
                generator = generator
            )
        )
        sites.add(
            buildBossSanctum(
                id = "sanctum_archmage",
                settlementId = "aether_spire",
                name = "Reruntuhan Archmage",
                cx = 175f,
                cz = 160f,
                bossId = "boss_archmage_specter",
                bossTitle = "Archmage Specter",
                biome = BiomeType.ARCANE_SANCTUARY,
                generator = generator
            )
        )

        // 5. Outer Bandit Forts & Villages seeded clearly beyond Aethelgard walls
        val villageNames = listOf("Briarwatch", "Sunmere", "Stoneford", "Highcrest", "Thornvale", "Mistport")
        for (i in 0 until 4) {
            val angle = (i * (Math.PI * 0.5)) + 0.42 + (noise.deterministicUnit(i, 7, 1, 901L) * 0.45 - 0.22)
            val dist = 210f + noise.deterministicUnit(i, 11, 2, 902L) * 45f
            val kx = (cos(angle) * dist).toFloat()
            val kz = AETHELGARD_CZ + (sin(angle) * dist).toFloat()
            val isFort = i % 2 == 1
            if (isFort) {
                sites.add(
                    buildBanditFort(
                        id = "fort_bandit_$i",
                        settlementId = "aethel_citadel",
                        name = "Benteng ${villageNames[i % villageNames.size]}",
                        cx = kx, cz = kz,
                        generator = generator
                    )
                )
            } else {
                sites.add(
                    buildFrontierVillage(
                        id = "village_outer_$i",
                        settlementId = "oakhollow_village",
                        name = villageNames[(i + 2) % villageNames.size],
                        cx = kx, cz = kz,
                        factionId = "hearth_guild",
                        generator = generator
                    )
                )
            }
        }
        return sites
    }

    private fun safeY(generator: WorldGenerator, x: Float, z: Float): Float =
        generator.sampleHeightFast(x, z).coerceAtLeast(WorldGenerator.WATER_LEVEL + 0.6f)

    /**
     * Compact, unmistakable 96m x 96m medieval royal capital centered at (0, 0).
     * Every major building (Keep, Waystone Teleport Portal, Blacksmith, Wizard Spire,
     * Tavern & Guild, Market, Quest Board) sits within 1-2 screens of the central fountain!
     */
    private fun buildAethelgardCitadel(
        id: String,
        settlementId: String,
        name: String,
        cx: Float,
        cz: Float,
        factionId: String,
        generator: WorldGenerator
    ): KingdomSite {
        val half = AETHELGARD_HALF // 48m -> crisp 96m x 96m bustling courtyard!
        val gateHalf = 6.0f       // Clean 12m passable central gatehouse arch (side towers are SOLID!)
        val wallThick = 3.8f
        val wallOffsetNorth = -3.4f
        val wallOffsetSouth = 1.6f
        val pillarWidth = 6.2f
        val pillarDepth = 5.2f
        val buildings = mutableListOf<KingdomBuildingProp>()
        val wallColliders = mutableListOf<BoxCollider>()

        fun addProp(tag: String, sprite: String, wx: Float, wz: Float, w: Float, warm: Boolean = false, arcane: Boolean = false, flag: Boolean = false, depthBias: Float = 0f) {
            buildings.add(KingdomBuildingProp("${id}_$tag", sprite, wx, safeY(generator, wx, wz), wz, w, depthBias = depthBias, emissiveWarm = warm, emissiveArcane = arcane, waveFlag = flag))
        }

        // === Solid Curtain Wall Colliders (8 runs leaving 4 crisp 12m open arches!) ===
        wallColliders.add(BoxCollider(cx - half - 3f, cx - gateHalf, cz + half + wallOffsetNorth, cz + half + wallOffsetSouth, "wall_south_w"))
        wallColliders.add(BoxCollider(cx + gateHalf, cx + half + 3f, cz + half + wallOffsetNorth, cz + half + wallOffsetSouth, "wall_south_e"))
        wallColliders.add(BoxCollider(cx - half - 3f, cx - gateHalf, cz - half + wallOffsetNorth, cz - half + wallOffsetSouth, "wall_north_w"))
        wallColliders.add(BoxCollider(cx + gateHalf, cx + half + 3f, cz - half + wallOffsetNorth, cz - half + wallOffsetSouth, "wall_north_e"))
        wallColliders.add(BoxCollider(cx - half - wallThick, cx - half + wallThick, cz - half - 3f, cz - gateHalf, "wall_west_n"))
        wallColliders.add(BoxCollider(cx - half - wallThick, cx - half + wallThick, cz + gateHalf, cz + half + 3f, "wall_west_s"))
        wallColliders.add(BoxCollider(cx + half - wallThick, cx + half + wallThick, cz - half - 3f, cz - gateHalf, "wall_east_n"))
        wallColliders.add(BoxCollider(cx + half - wallThick, cx + half + wallThick, cz + gateHalf, cz + half + 3f, "wall_east_s"))

        // === 8 Solid Gatehouse Tower Pillars flanking every arch ===
        wallColliders.add(BoxCollider(cx - gateHalf - pillarWidth, cx - gateHalf, cz + half - pillarDepth, cz + half + 2.2f, "gate_south_pillar_w"))
        wallColliders.add(BoxCollider(cx + gateHalf, cx + gateHalf + pillarWidth, cz + half - pillarDepth, cz + half + 2.2f, "gate_south_pillar_e"))
        wallColliders.add(BoxCollider(cx - gateHalf - pillarWidth, cx - gateHalf, cz - half - pillarDepth, cz - half + 2.2f, "gate_north_pillar_w"))
        wallColliders.add(BoxCollider(cx + gateHalf, cx + gateHalf + pillarWidth, cz - half - pillarDepth, cz - half + 2.2f, "gate_north_pillar_e"))
        wallColliders.add(BoxCollider(cx - half - pillarDepth, cx - half + pillarDepth, cz - gateHalf - pillarWidth, cz - gateHalf, "gate_west_pillar_n"))
        wallColliders.add(BoxCollider(cx - half - pillarDepth, cx - half + pillarDepth, cz + gateHalf, cz + gateHalf + pillarWidth, "gate_west_pillar_s"))
        wallColliders.add(BoxCollider(cx + half - pillarDepth, cx + half + pillarDepth, cz - gateHalf - pillarWidth, cz - gateHalf, "gate_east_pillar_n"))
        wallColliders.add(BoxCollider(cx + half - pillarDepth, cx + half + pillarDepth, cz + gateHalf, cz + gateHalf + pillarWidth, "gate_east_pillar_s"))

        // Visual wall segments tightly overlapping (zero gaps!)
        var wx = cx - half + 14f
        var segIdx = 0
        while (wx <= cx + half - 14f) {
            if (abs(wx - cx) > gateHalf + 9f) {
                addProp("ws_$segIdx", "kingdom_wall", wx, cz + half, 22f)
                addProp("wn_$segIdx", "kingdom_wall", wx, cz - half, 22f)
                segIdx++
            }
            wx += 16f
        }
        var wz = cz - half + 14f
        segIdx = 0
        while (wz <= cz + half - 14f) {
            if (abs(wz - cz) > gateHalf + 9f) {
                addProp("ww_$segIdx", "kingdom_wall", cx - half, wz, 20f)
                addProp("we_$segIdx", "kingdom_wall", cx + half, wz, 20f)
                segIdx++
            }
            wz += 16f
        }

        // 4 Corner Bastion Watchtowers + 4 Open Gatehouses
        addProp("wt_sw", "kingdom_watchtower", cx - half, cz + half, 13f, warm = true)
        addProp("wt_se", "kingdom_watchtower", cx + half, cz + half, 13f, warm = true)
        addProp("wt_nw", "kingdom_watchtower", cx - half, cz - half, 13f, warm = true)
        addProp("wt_ne", "kingdom_watchtower", cx + half, cz - half, 13f, warm = true)
        addProp("gate_south", "kingdom_gatehouse", cx, cz + half, 22f, warm = true, depthBias = -2.5f)
        addProp("gate_north", "kingdom_gatehouse", cx, cz - half, 22f, warm = true, depthBias = -2.5f)
        addProp("gate_west", "kingdom_gatehouse", cx - half, cz, 20f, warm = true, depthBias = -2.5f)
        addProp("gate_east", "kingdom_gatehouse", cx + half, cz, 20f, warm = true, depthBias = -2.5f)

        // Warm royal avenue lanterns & waving heraldic banners framing the plaza!
        listOf(-18f, 12f, 34f, 56f).forEachIndexed { idx, bz ->
            addProp("ave_lw_$idx", "kingdom_lantern", cx - 7.5f, cz + bz, 3.2f, warm = true)
            addProp("ave_le_$idx", "kingdom_lantern", cx + 7.5f, cz + bz, 3.2f, warm = true)
        }
        listOf(-22f, 4f, 28f, 40f).forEachIndexed { idx, bz ->
            addProp("ban_w_$idx", "kingdom_banner", cx - 10.5f, cz + bz, 4.4f, flag = true)
            addProp("ban_e_$idx", "kingdom_banner", cx + 10.5f, cz + bz, 4.4f, flag = true)
        }

        // === NORTH: Royal Throne Keep ===
        addProp("throne_keep", "kingdom_throne_keep", cx, cz - 31f, 28f, warm = true)
        addProp("royal_guard_tower_w", "kingdom_watchtower", cx - 22f, cz - 29f, 11f, warm = true)
        addProp("royal_guard_tower_e", "kingdom_watchtower", cx + 22f, cz - 29f, 11f, warm = true)

        // === CENTER: Royal Fountain + Glowing Waystone Teleport Portal! ===
        addProp("grand_fountain", "kingdom_fountain", cx, cz + 5f, 8.8f)
        addProp("waystone_portal", "dungeon_portal", cx, cz - 8.5f, 9.2f, arcane = true)
        addProp("portal_l1", "kingdom_lantern", cx - 6.5f, cz - 6.5f, 3.0f, arcane = true)
        addProp("portal_l2", "kingdom_lantern", cx + 6.5f, cz - 6.5f, 3.0f, arcane = true)

        // === WEST: Blacksmith Forge & Royal Market ===
        addProp("great_forge", "kingdom_blacksmith", cx - 27f, cz - 6f, 16.5f, warm = true)
        addProp("market_stall_w1", "kingdom_market_stall", cx - 22f, cz + 17f, 12.5f)
        addProp("market_cart_1", "kingdom_cart", cx - 16f, cz + 29f, 6.8f)
        addProp("smith_well", "kingdom_well", cx - 34f, cz + 10f, 5.4f)

        // === EAST: Wizard Spire & Tavern / Guild Hall ===
        addProp("wizard_spire", "kingdom_wizard_spire", cx + 27f, cz - 8f, 14.5f, arcane = true)
        addProp("grand_tavern", "kingdom_tavern", cx + 23f, cz + 17f, 17.5f, warm = true)
        addProp("market_cart_2", "kingdom_cart", cx + 16f, cz + 30f, 6.8f)
        addProp("arcane_l1", "kingdom_lantern", cx + 19f, cz - 2f, 3.0f, arcane = true)
        addProp("tavern_l1", "kingdom_lantern", cx + 14f, cz + 24f, 3.0f, warm = true)

        // All 8 interactive Royal Districts — right in front of each building & unmistakable!
        val districts = listOf(
            KingdomDistrictSpot("${id}_portal", id, name, settlementId, DistrictType.WAYSTONE_PORTAL, "Waystone Aethelgard", cx, safeY(generator, cx, cz - 2.5f), cz - 2.5f, 6.2f),
            KingdomDistrictSpot("${id}_throne", id, name, settlementId, DistrictType.THRONE_HALL, "Raja Aldric", cx, safeY(generator, cx, cz - 19f), cz - 19f, 6.5f),
            KingdomDistrictSpot("${id}_vault", id, name, settlementId, DistrictType.ROYAL_VAULT, "Bendahara Istana", cx - 15f, safeY(generator, cx - 15f, cz - 20f), cz - 20f, 5.8f),
            KingdomDistrictSpot("${id}_forge", id, name, settlementId, DistrictType.BLACKSMITH_FORGE, "Pandai Besi Torin", cx - 23f, safeY(generator, cx - 23f, cz + 4f), cz + 4f, 7.2f),
            KingdomDistrictSpot("${id}_market", id, name, settlementId, DistrictType.GRAND_MARKET, "Saudagar Varen", cx - 17f, safeY(generator, cx - 17f, cz + 21f), cz + 21f, 7.0f),
            KingdomDistrictSpot("${id}_apoth", id, name, settlementId, DistrictType.APOTHECARY, "Archmage Lyra", cx + 23f, safeY(generator, cx + 23f, cz + 2f), cz + 2f, 7.0f),
            KingdomDistrictSpot("${id}_tavern", id, name, settlementId, DistrictType.TAVERN_INN, "Mira (Kedai & Guild)", cx + 18f, safeY(generator, cx + 18f, cz + 25f), cz + 25f, 7.2f),
            KingdomDistrictSpot("${id}_board", id, name, settlementId, DistrictType.QUEST_BOARD, "Kapten Gareth", cx + 11f, safeY(generator, cx + 11f, cz + 11f), cz + 11f, 6.0f)
        )

        return KingdomSite(
            id = id,
            settlementId = settlementId,
            name = name,
            type = KingdomType.ROYAL_CITADEL,
            centerX = cx,
            centerZ = cz,
            radius = half,
            factionId = factionId,
            biome = BiomeType.MEADOW_SAVANNA,
            buildings = buildings,
            districts = districts,
            wallColliders = wallColliders,
            gateZSouth = cz + half
        )
    }

    private fun buildFrontierVillage(
        id: String,
        settlementId: String,
        name: String,
        cx: Float,
        cz: Float,
        factionId: String,
        generator: WorldGenerator
    ): KingdomSite {
        val buildings = listOf(
            KingdomBuildingProp("${id}_tavern", "kingdom_tavern", cx - 13f, safeY(generator, cx - 13f, cz - 7f), cz - 7f, 15.0f, emissiveWarm = true),
            KingdomBuildingProp("${id}_market", "kingdom_market_stall", cx + 12f, safeY(generator, cx + 12f, cz - 6f), cz - 6f, 12.0f),
            KingdomBuildingProp("${id}_forge", "kingdom_blacksmith", cx - 10f, safeY(generator, cx - 10f, cz + 13f), cz + 13f, 14.0f, emissiveWarm = true),
            KingdomBuildingProp("${id}_portal", "dungeon_portal", cx + 12f, safeY(generator, cx + 12f, cz + 10f), cz + 10f, 8.2f, emissiveArcane = true),
            KingdomBuildingProp("${id}_well", "kingdom_well", cx, safeY(generator, cx, cz + 2f), cz + 2f, 5.8f),
            KingdomBuildingProp("${id}_lantern", "kingdom_lantern", cx + 5f, safeY(generator, cx + 5f, cz + 5f), cz + 5f, 3.0f, emissiveWarm = true)
        )
        val districts = listOf(
            KingdomDistrictSpot("${id}_tavern", id, name, settlementId, DistrictType.TAVERN_INN, "Penginapan Desa", cx - 12f, safeY(generator, cx - 12f, cz + 3f), cz + 3f, 6.8f),
            KingdomDistrictSpot("${id}_market", id, name, settlementId, DistrictType.GRAND_MARKET, "Pedagang Desa", cx + 12f, safeY(generator, cx + 12f, cz + 2f), cz + 2f, 6.8f),
            KingdomDistrictSpot("${id}_forge", id, name, settlementId, DistrictType.BLACKSMITH_FORGE, "Tukang Besi", cx - 10f, safeY(generator, cx - 10f, cz + 21f), cz + 21f, 6.5f),
            KingdomDistrictSpot("${id}_portal", id, name, settlementId, DistrictType.WAYSTONE_PORTAL, "Waystone $name", cx + 12f, safeY(generator, cx + 12f, cz + 15f), cz + 15f, 6.5f)
        )
        return KingdomSite(id, settlementId, name, KingdomType.FRONTIER_VILLAGE, cx, cz, 28f, factionId, BiomeType.TEMPERATE_FOREST, buildings = buildings, districts = districts)
    }

    private fun buildWizardSpire(
        id: String,
        settlementId: String,
        name: String,
        cx: Float,
        cz: Float,
        factionId: String,
        generator: WorldGenerator
    ): KingdomSite {
        val buildings = listOf(
            KingdomBuildingProp("${id}_tower", "kingdom_wizard_spire", cx, safeY(generator, cx, cz - 4f), cz - 4f, 16.0f, emissiveArcane = true),
            KingdomBuildingProp("${id}_portal", "dungeon_portal", cx + 13f, safeY(generator, cx + 13f, cz + 5f), cz + 5f, 9.2f, emissiveArcane = true),
            KingdomBuildingProp("${id}_lantern1", "kingdom_lantern", cx - 8f, safeY(generator, cx - 8f, cz + 5f), cz + 5f, 3.0f, emissiveArcane = true),
            KingdomBuildingProp("${id}_banner", "kingdom_banner", cx - 11f, safeY(generator, cx - 11f, cz - 4f), cz - 4f, 4.4f, waveFlag = true)
        )
        val districts = listOf(
            KingdomDistrictSpot("${id}_apoth", id, name, settlementId, DistrictType.APOTHECARY, "Archmage Lyra", cx, safeY(generator, cx, cz + 7f), cz + 7f, 7.2f),
            KingdomDistrictSpot("${id}_portal", id, name, settlementId, DistrictType.WAYSTONE_PORTAL, "Portal Aether", cx + 13f, safeY(generator, cx + 13f, cz + 11f), cz + 11f, 6.8f)
        )
        return KingdomSite(id, settlementId, name, KingdomType.WIZARD_SPIRE, cx, cz, 25f, factionId, BiomeType.ARCANE_SANCTUARY, buildings = buildings, districts = districts)
    }

    private fun buildBanditFort(
        id: String,
        settlementId: String,
        name: String,
        cx: Float,
        cz: Float,
        generator: WorldGenerator
    ): KingdomSite {
        val buildings = listOf(
            KingdomBuildingProp("${id}_wt1", "kingdom_watchtower", cx - 15f, safeY(generator, cx - 15f, cz - 10f), cz - 10f, 11.5f),
            KingdomBuildingProp("${id}_wt2", "kingdom_watchtower", cx + 15f, safeY(generator, cx + 15f, cz - 10f), cz - 10f, 11.5f),
            KingdomBuildingProp("${id}_wall", "kingdom_wall", cx, safeY(generator, cx, cz - 12f), cz - 12f, 20f),
            KingdomBuildingProp("${id}_banner", "prop_war_banner", cx, safeY(generator, cx, cz + 2f), cz + 2f, 5.4f, waveFlag = true),
            KingdomBuildingProp("${id}_cart", "kingdom_cart", cx - 10f, safeY(generator, cx - 10f, cz + 9f), cz + 9f, 7.5f)
        )
        val wallColliders = listOf(
            BoxCollider(cx - 11.5f, cx + 11.5f, cz - 15.8f, cz - 9.4f, "fort_wall")
        )
        val districts = listOf(
            KingdomDistrictSpot("${id}_loot", id, name, settlementId, DistrictType.QUEST_BOARD, "Peti Rampasan Bandit", cx, safeY(generator, cx, cz + 8f), cz + 8f, 7.2f)
        )
        return KingdomSite(id, settlementId, name, KingdomType.BANDIT_FORT, cx, cz, 26f, "bandit_clans", BiomeType.ARID_DESERT, buildings = buildings, districts = districts, wallColliders = wallColliders)
    }

    private fun buildBossSanctum(
        id: String,
        settlementId: String,
        name: String,
        cx: Float,
        cz: Float,
        bossId: String,
        bossTitle: String,
        biome: BiomeType,
        generator: WorldGenerator
    ): KingdomSite {
        val buildings = listOf(
            KingdomBuildingProp("${id}_portal", "dungeon_portal", cx, safeY(generator, cx, cz - 10f), cz - 10f, 12.0f, emissiveArcane = true),
            KingdomBuildingProp("${id}_return_portal", "dungeon_portal", cx - 11f, safeY(generator, cx - 11f, cz + 11f), cz + 11f, 7.6f, emissiveArcane = true),
            KingdomBuildingProp("${id}_wt1", "kingdom_watchtower", cx - 19f, safeY(generator, cx - 19f, cz - 12f), cz - 12f, 11.5f, emissiveWarm = true),
            KingdomBuildingProp("${id}_wt2", "kingdom_watchtower", cx + 19f, safeY(generator, cx + 19f, cz - 12f), cz - 12f, 11.5f, emissiveWarm = true),
            KingdomBuildingProp("${id}_b1", "prop_war_banner", cx - 12f, safeY(generator, cx - 12f, cz + 10f), cz + 10f, 5.2f, waveFlag = true),
            KingdomBuildingProp("${id}_b2", "prop_war_banner", cx + 12f, safeY(generator, cx + 12f, cz + 10f), cz + 10f, 5.2f, waveFlag = true)
        )
        val districts = listOf(
            KingdomDistrictSpot("${id}_gate", id, name, settlementId, DistrictType.DUNGEON_GATE, bossTitle, cx, safeY(generator, cx, cz - 1f), cz - 1f, 8.2f),
            KingdomDistrictSpot("${id}_portal", id, name, settlementId, DistrictType.WAYSTONE_PORTAL, "Kembali ke Kota", cx - 11f, safeY(generator, cx - 11f, cz + 15f), cz + 15f, 6.2f)
        )
        return KingdomSite(id, settlementId, name, KingdomType.BOSS_SANCTUM, cx, cz, 30f, "ancient_guardians", biome, bossSpeciesId = bossId, bossTitle = bossTitle, buildings = buildings, districts = districts)
    }

    /**
     * Spawns 22+ living, named NPCs standing at every district, gatehouse, and plaza!
     */
    fun generateAmbientNpcs(sites: List<KingdomSite>, generator: WorldGenerator): List<AmbientNpc> {
        val out = mutableListOf<AmbientNpc>()
        for (site in sites) {
            fun addNpc(
                tag: String, sprite: String, name: String, role: String,
                x: Float, z: Float, phase: Float,
                friendly: Boolean = true, stationary: Boolean = false, patrol: Float = 4.5f,
                districtId: String? = null, line: String = "", hp: Float = 95f
            ) {
                out.add(
                    AmbientNpc(
                        id = "${site.id}_$tag",
                        spriteName = sprite,
                        displayName = name,
                        roleTag = role,
                        homeX = x, homeZ = z, x = x, y = safeY(generator, x, z), z = z,
                        phase = phase,
                        facingRight = (phase.toInt() and 1) == 0,
                        isFriendly = friendly,
                        isStationary = stationary,
                        patrolRadius = patrol,
                        districtId = districtId,
                        dialogueLine = line,
                        hp = hp, maxHp = hp
                    )
                )
            }

            when (site.type) {
                KingdomType.ROYAL_CITADEL -> {
                    val cx = site.centerX; val cz = site.centerZ; val h = site.radius
                    // 8 Gatehouse Royal Guards flanking the 12m open arches (cleanly outside pillars!)
                    addNpc("gs_w", "npc_royal_guard", "Pengawal Alden", "Guard", cx - 4.6f, cz + h + 5.2f, 0.2f, stationary = true, line = "Lurus ke utara ada Portal Teleport & Istana Raja!")
                    addNpc("gs_e", "npc_royal_guard", "Pengawal Rowan", "Guard", cx + 4.6f, cz + h + 5.2f, 1.1f, stationary = true, line = "Di luar gerbang ini ada ranting, batu & pohon untuk ditebang.")
                    addNpc("gn_w", "npc_royal_guard", "Pengawal Berek", "Guard", cx - 4.6f, cz - h - 6.6f, 0.4f, stationary = true, line = "Utara mengarah ke pegunungan beku Frostspire.")
                    addNpc("gn_e", "npc_royal_guard", "Pengawal Dain", "Guard", cx + 4.6f, cz - h - 6.6f, 1.6f, stationary = true, line = "Gunakan Portal di alun-alun untuk langsung ke dungeon.")
                    addNpc("gw_n", "npc_royal_guard", "Pengawal Taro", "Guard", cx - h - 7.6f, cz - 4.6f, 0.8f, stationary = true, line = "Desa Oakhollow ada di barat daya.")
                    addNpc("gw_s", "npc_royal_guard", "Pengawal Finn", "Guard", cx - h - 7.6f, cz + 4.6f, 2.0f, stationary = true, line = "Pandai Besi Torin menjual kapak & beliung di barat.")
                    addNpc("ge_n", "npc_royal_guard", "Pengawal Orin", "Guard", cx + h + 7.6f, cz - 4.6f, 0.5f, stationary = true, line = "Menara Sihir Timur dekat alun-alun.")
                    addNpc("ge_s", "npc_royal_guard", "Pengawal Kaelen", "Guard", cx + h + 7.6f, cz + 4.6f, 1.9f, stationary = true, line = "Tavern & Guild Mira tepat di balik gerbang ini.")

                    // Named Key District NPCs aligned cleanly with their building signs!
                    addNpc("king", "npc_royal_guard", "Raja Aldric", "King", cx, cz - 19f, 0f, stationary = true, districtId = "${site.id}_throne")
                    addNpc("kg1", "npc_royal_guard", "Ksatria Istana", "Guard", cx - 7f, cz - 19f, 0.3f, stationary = true, line = "Hormat kepada Yang Mulia Aldric.")
                    addNpc("kg2", "npc_royal_guard", "Ksatria Istana", "Guard", cx + 7f, cz - 19f, 1.3f, stationary = true, line = "Balairung terbuka untuk pahlawan!")
                    addNpc("vault", "npc_villager", "Bendahara Istana", "Vault", cx - 15f, cz - 20f, 0.2f, stationary = true, districtId = "${site.id}_vault")
                    addNpc("smith", "npc_villager", "Pandai Besi Torin", "Smith", cx - 23f, cz + 4f, 0.5f, stationary = true, districtId = "${site.id}_forge")
                    addNpc("market", "npc_villager", "Saudagar Varen", "Merchant", cx - 17f, cz + 21f, 0.7f, stationary = true, districtId = "${site.id}_market")
                    addNpc("board", "npc_royal_guard", "Kapten Gareth", "Quest", cx + 11f, cz + 11f, 0.9f, stationary = true, districtId = "${site.id}_board")
                    addNpc("apoth", "npc_villager", "Archmage Lyra", "Mage", cx + 23f, cz + 2f, 1.1f, stationary = true, districtId = "${site.id}_apoth")
                    addNpc("tavern", "npc_villager", "Mira (Kedai)", "Innkeeper", cx + 18f, cz + 25f, 1.4f, stationary = true, districtId = "${site.id}_tavern")
                    addNpc("aldor_prev", "npc_royal_guard", "Ksatria Aldor", "Recruit", cx + 27f, cz + 26f, 0.6f, stationary = true, districtId = "${site.id}_tavern", line = "Rekrut aku di Tavern & Guild Mira!")

                    // Lively citizens strolling the cozy central plaza
                    addNpc("cit1", "npc_villager", "Bram", "Citizen", cx - 8f, cz + 10f, 0.2f, patrol = 5.5f, line = "Ambil ranting & batu di luar gerbang untuk buat kapak!")
                    addNpc("cit2", "npc_villager", "Lina", "Citizen", cx + 8f, cz - 2f, 1.5f, patrol = 5.5f, line = "Sentuh Portal Teleport di tengah alun-alun untuk pergi ke Dungeon!")
                    addNpc("cit3", "npc_villager", "Oren", "Citizen", cx - 10f, cz - 4f, 2.3f, patrol = 5.0f, line = "Torin menjual Kapak & Beliung Batu seharga 20g.")
                    addNpc("cit4", "npc_villager", "Naya", "Citizen", cx + 6f, cz + 24f, 3.1f, patrol = 5.0f, line = "Tavern Mira bisa memulihkan HP penuh & merekrut pengawal.")
                }
                KingdomType.FRONTIER_VILLAGE -> {
                    addNpc("v1", "npc_villager", "Pak Kades", "Citizen", site.centerX + 4f, site.centerZ + 4f, 0.6f, patrol = 5f, line = "Gunakan Waystone untuk kembali ke Aethelgard kapan saja.")
                    addNpc("v2", "npc_villager", "Pedagang Desa", "Merchant", site.centerX + 12f, site.centerZ + 2f, 1.4f, stationary = true, districtId = "${site.id}_market")
                    addNpc("v3", "npc_villager", "Pandai Besi Desa", "Smith", site.centerX - 10f, site.centerZ + 21f, 0.2f, stationary = true, districtId = "${site.id}_forge")
                }
                KingdomType.WIZARD_SPIRE -> {
                    addNpc("m1", "npc_villager", "Archmage Lyra", "Mage", site.centerX, site.centerZ + 7f, 0.4f, stationary = true, districtId = "${site.id}_apoth")
                    addNpc("m2", "npc_villager", "Murid Aether", "Citizen", site.centerX - 6f, site.centerZ + 11f, 2.0f, patrol = 4f, line = "Portal ini terhubung langsung ke alun-alun Aethelgard.")
                }
                KingdomType.BANDIT_FORT -> {
                    addNpc("b1", "enemy_bandit", "Bandit Perampok", "Bandit", site.centerX - 6f, site.centerZ + 5f, 0.4f, friendly = false, patrol = 6f, hp = 78f)
                    addNpc("b2", "enemy_cultist", "Kultis Gelap", "Cultist", site.centerX + 7f, site.centerZ + 4f, 2.1f, friendly = false, patrol = 6f, hp = 85f)
                    addNpc("b3", "enemy_bandit", "Pemimpin Bandit", "Bandit", site.centerX, site.centerZ - 4f, 1.2f, friendly = false, patrol = 4f, hp = 120f)
                }
                else -> Unit
            }
        }
        return out
    }

    fun nearestDistrict(playerX: Float, playerZ: Float, sites: List<KingdomSite>): KingdomDistrictSpot? {
        var best: KingdomDistrictSpot? = null
        var bestDist = Float.MAX_VALUE
        for (site in sites) {
            if (abs(site.centerX - playerX) > site.radius + 18f || abs(site.centerZ - playerZ) > site.radius + 18f) continue
            for (d in site.districts) {
                val dx = d.x - playerX
                val dz = d.z - playerZ
                val dist = sqrt(dx * dx + dz * dz)
                if (dist <= d.interactRadius && dist < bestDist) {
                    bestDist = dist
                    best = d
                }
            }
        }
        return best
    }

    fun nearestFriendlyNpc(playerX: Float, playerZ: Float, npcs: List<AmbientNpc>): AmbientNpc? {
        var best: AmbientNpc? = null
        var bestDist = Float.MAX_VALUE
        for (npc in npcs) {
            if (!npc.alive || !npc.isFriendly) continue
            val dx = npc.x - playerX
            val dz = npc.z - playerZ
            val dist = sqrt(dx * dx + dz * dz)
            if (dist <= 6.2f && dist < bestDist) {
                bestDist = dist
                best = npc
            }
        }
        return best
    }

    fun isInsideKingdom(x: Float, z: Float, sites: List<KingdomSite>): KingdomSite? {
        return sites.firstOrNull { site ->
            if (site.type == KingdomType.ROYAL_CITADEL) {
                abs(x - site.centerX) <= site.radius + 4f && abs(z - site.centerZ) <= site.radius + 4f
            } else {
                val dx = x - site.centerX
                val dz = z - site.centerZ
                dx * dx + dz * dz <= (site.radius * site.radius)
            }
        }
    }

    /** Exact distance to Aethelgard's South Gate when outside, or nearest kingdom center. */
    fun compassTargetFor(playerX: Float, playerZ: Float, sites: List<KingdomSite>): Triple<String, Float, Int> {
        val citadel = sites.firstOrNull { it.type == KingdomType.ROYAL_CITADEL }
        val target = if (citadel != null && abs(playerX - citadel.centerX) > citadel.radius + 2f || (citadel != null && abs(playerZ - citadel.centerZ) > citadel.radius + 2f)) {
            Triple(citadel.name, citadel.centerX, citadel.gateZSouth ?: citadel.centerZ)
        } else {
            val other = sites.minByOrNull {
                val dx = it.centerX - playerX; val dz = it.centerZ - playerZ
                dx * dx + dz * dz
            }
            if (other != null) Triple(other.name, other.centerX, other.centerZ) else return Triple("", 0f, 0)
        }
        val dx = target.second - playerX
        val dz = target.third - playerZ
        val bearing = Math.toDegrees(kotlin.math.atan2(dx.toDouble(), (-dz).toDouble())).toFloat()
        val dist = sqrt(dx * dx + dz * dz).toInt()
        return Triple(target.first, bearing, dist)
    }
}
