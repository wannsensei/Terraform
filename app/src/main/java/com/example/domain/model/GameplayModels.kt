package com.example.domain.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class MaterialProperties(
    val density: Float,         // 0..1
    val hardness: Float,        // 0..1
    val flexibility: Float,     // 0..1
    val conductivity: Float,    // 0..1
    val stability: Float,       // 0..1
    val reactivity: Float,      // 0..1
    val organic: Float,         // 0..1
    val essenceCapacity: Float  // 0..1
) {
    fun blend(other: MaterialProperties, ratio: Float = 0.5f): MaterialProperties {
        val t = ratio.coerceIn(0f, 1f)
        val u = 1f - t
        return MaterialProperties(
            density = density * u + other.density * t,
            hardness = hardness * u + other.hardness * t,
            flexibility = flexibility * u + other.flexibility * t,
            conductivity = conductivity * u + other.conductivity * t,
            stability = stability * u + other.stability * t,
            reactivity = reactivity * u + other.reactivity * t,
            organic = organic * u + other.organic * t,
            essenceCapacity = essenceCapacity * u + other.essenceCapacity * t
        )
    }

    fun computedWeaponDamage(): Float = 8f + hardness * 20f + density * 9f + essenceCapacity * 12f
    fun computedDurability(): Float = 30f + stability * 95f + hardness * 45f
    fun computedThermalProtection(): Float = 1f + flexibility * 6f + organic * 4f + (1f - conductivity) * 5f
    fun computedEssenceBonus(): Float = essenceCapacity * 28f + reactivity * 10f
}

enum class ItemCategory { MATERIAL, FOOD, DRINK, TOOL, WEAPON, ARMOR, POTION, ARTIFACT }

data class ItemTemplate(
    val id: String,
    val category: ItemCategory,
    val baseValue: Int,
    val nutrition: Float = 0f,
    val hydration: Float = 0f,
    val heal: Float = 0f,
    val essenceRestore: Float = 0f,
    val properties: MaterialProperties,
    val nameId: String,
    val nameEn: String
)

@JsonClass(generateAdapter = true)
data class ItemInstance(
    val templateId: String,
    val quantity: Int,
    val durability: Float = 100f,
    val maxDurability: Float = 100f,
    val customName: String? = null,
    val bonusDamage: Float = 0f,
    val bonusInsulation: Float = 0f,
    val bonusEssence: Float = 0f
)

data class RecipeIngredient(val templateId: String, val count: Int)

data class RecipeDefinition(
    val id: String,
    val resultTemplateId: String,
    val resultCount: Int,
    val ingredients: List<RecipeIngredient>,
    val requiresWorkbench: Boolean = false,
    val requiresAltar: Boolean = false,
    val skillXpReward: Int = 18
)

enum class SpellId(
    val id: String,
    val essenceCost: Float,
    val anomalyDelta: Float,
    val cooldownSec: Float,
    val power: Float
) {
    ARCANE_BOLT("arcane_bolt", 16f, 0.025f, 1.2f, 28f),
    HEARTH_FLAME("hearth_flame", 20f, 0.03f, 2.5f, 14f),
    FROST_WARD("frost_ward", 18f, 0.02f, 3.0f, 16f),
    HARVEST_PULSE("harvest_pulse", 22f, 0.045f, 5.0f, 25f),
    LEY_SURGE("ley_surge", 28f, 0.06f, 6.0f, 40f)
}

enum class StructureType(
    val id: String,
    val costMaterials: Map<String, Int>,
    val warmthRadius: Float = 0f,
    val isShelter: Boolean = false,
    val isFunctional: Boolean = false
) {
    FOUNDATION("foundation", mapOf("timber" to 3, "iron_stone" to 2)),
    ARCH_WALL("arch_wall", mapOf("timber" to 2, "iron_stone" to 2), isShelter = true),
    DOORWAY("doorway", mapOf("timber" to 3, "fiber_reed" to 1), isShelter = true),
    PITCHED_ROOF("pitched_roof", mapOf("timber" to 3, "fiber_reed" to 2), isShelter = true),
    CAMPFIRE("campfire", mapOf("dry_wood" to 2, "iron_stone" to 2), warmthRadius = 11f, isFunctional = true),
    STORAGE_CHEST("storage_chest", mapOf("timber" to 4, "iron_ore" to 1), isFunctional = true),
    WORKBENCH("workbench", mapOf("timber" to 4, "iron_stone" to 2), isFunctional = true),
    ALCHEMY_ALTAR("alchemy_altar", mapOf("iron_stone" to 3, "essence_shard" to 2), isFunctional = true)
}

@JsonClass(generateAdapter = true)
data class StructurePiece(
    val id: String,
    val typeId: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val rotationY: Float,
    val durability: Float = 100f,
    val maxDurability: Float = 100f,
    val supportedById: String? = null
)

@JsonClass(generateAdapter = true)
data class MarketCommodity(
    val templateId: String,
    val stock: Int,
    val targetStock: Int,
    val productionPerDay: Float,
    val consumptionPerDay: Float,
    val currentBuyPrice: Int,
    val currentSellPrice: Int
)

@JsonClass(generateAdapter = true)
data class SettlementState(
    val id: String,
    val name: String,
    val factionId: String,
    val regionCx: Int,
    val regionCz: Int,
    val population: Int,
    var reputation: Float, // -100..100
    var marketEventTag: String = "stable", // stable, drought, boom, arcane_surge
    val commodities: MutableList<MarketCommodity> = mutableListOf()
)

enum class StatusEffect(val id: String) {
    WET("wet"),
    COLD("cold"),
    OVERHEATED("overheated"),
    WELL_FED("well_fed"),
    SHELTERED("sheltered"),
    ARCANE_OVERLOAD("arcane_overload"),
    FROST_WARDED("frost_warded")
}

enum class SkillType(val id: String) {
    SURVIVAL("survival"),
    CRAFTING("crafting"),
    COMBAT("combat"),
    ARCANA("arcana"),
    ECOLOGY("ecology")
}

@JsonClass(generateAdapter = true)
data class QuestState(
    val id: String,
    val titleEn: String,
    val titleId: String,
    val progress: Int,
    val target: Int,
    val completed: Boolean = false,
    val rewardCoins: Int = 40,
    val rewardXp: Int = 50
)

enum class CreatureAiState { IDLE, GRAZE, PATROL, FLEE, ALERT, TELEGRAPH, STRIKE, RECOVER, DEAD }

data class CreatureSpecies(
    val id: String,
    val nameEn: String,
    val nameId: String,
    val hostile: Boolean,
    val maxHp: Float,
    val speed: Float,
    val damage: Float,
    val dropTemplateId: String,
    val scale: Float,
    val rgbBody: FloatArray,
    val rgbAccent: FloatArray,
    val preferredBiomes: Set<BiomeType>
)

@JsonClass(generateAdapter = true)
data class CreatureEntity(
    val id: String,
    val speciesId: String,
    var x: Float,
    var y: Float,
    var z: Float,
    var rotationY: Float = 0f,
    var hp: Float,
    val maxHp: Float,
    var aiState: CreatureAiState = CreatureAiState.PATROL,
    var stateTimer: Float = 2f,
    var targetX: Float = x,
    var targetZ: Float = z,
    var hitFlash: Float = 0f
)

@JsonClass(generateAdapter = true)
data class ClimateState(
    val dayNumber: Int = 1,
    val timeOfDay: Float = 0.34f, // 0..1 (0.25 sunrise, 0.5 noon, 0.75 sunset, 0.0 midnight)
    val seasonIndex: Int = 0,     // 0 Spring, 1 Summer, 2 Autumn, 3 Winter
    val weatherId: String = WeatherType.CLEAR.id,
    val weatherTimerSec: Float = 55f,
    val globalTempOffsetC: Float = 0f,
    val globalHumidity: Float = 0.55f,
    val windX: Float = 0.7f,
    val windZ: Float = 0.35f
) {
    fun weather(): WeatherType = WeatherType.entries.firstOrNull { it.id == weatherId } ?: WeatherType.CLEAR
    fun totalDayProgress(): Float = dayNumber + timeOfDay
}

@JsonClass(generateAdapter = true)
data class PlayerState(
    var x: Float = 0f,
    var y: Float = 3f,
    var z: Float = 0f,
    var yawDeg: Float = 0f,
    var pitchDeg: Float = -10f,
    var cameraMode: String = CameraMode.THIRD_PERSON.name,
    var health: Float = 100f,
    var maxHealth: Float = 100f,
    var stamina: Float = 100f,
    var maxStamina: Float = 100f,
    var hunger: Float = 92f,
    var hydration: Float = 90f,
    var bodyTempC: Float = 36.8f,
    var fatigue: Float = 8f,
    var essence: Float = 80f,
    var maxEssence: Float = 100f,
    var coins: Int = 25,
    var equippedWeaponId: String? = null,
    var equippedArmorId: String? = null,
    var heroName: String = "Pengembara",
    var heroClassId: String = "ranger",
    var cloakColorId: String = "emerald",
    var activeSpellId: String = SpellId.ARCANE_BOLT.id,
    var activeStatusEffects: MutableSet<String> = mutableSetOf(),
    val inventory: MutableList<ItemInstance> = mutableListOf(),
    val skillXp: MutableMap<String, Int> = mutableMapOf(),
    val discoveredBiomes: MutableSet<String> = mutableSetOf(BiomeType.TEMPERATE_FOREST.id),
    val discoveredSpecies: MutableSet<String> = mutableSetOf(),
    val discoveredRecipes: MutableSet<String> = mutableSetOf(),
    val journalEntries: MutableList<String> = mutableListOf()
) {
    fun cameraModeEnum(): CameraMode =
        if (cameraMode == CameraMode.FIRST_PERSON.name) CameraMode.FIRST_PERSON else CameraMode.THIRD_PERSON

    fun skillLevel(skill: SkillType): Int {
        val xp = skillXp[skill.id] ?: 0
        return 1 + (xp / 100)
    }

    fun itemCount(templateId: String): Int =
        inventory.filter { it.templateId == templateId }.sumOf { it.quantity }

    fun addItem(templateId: String, amount: Int, bonusDamage: Float = 0f, bonusInsulation: Float = 0f, bonusEssence: Float = 0f) {
        if (amount <= 0) return
        val existing = inventory.firstOrNull {
            it.templateId == templateId && it.bonusDamage == bonusDamage && it.bonusInsulation == bonusInsulation && it.bonusEssence == bonusEssence
        }
        if (existing != null) {
            val idx = inventory.indexOf(existing)
            inventory[idx] = existing.copy(quantity = existing.quantity + amount)
        } else {
            inventory.add(
                ItemInstance(
                    templateId = templateId,
                    quantity = amount,
                    bonusDamage = bonusDamage,
                    bonusInsulation = bonusInsulation,
                    bonusEssence = bonusEssence
                )
            )
        }
    }

    fun consumeItem(templateId: String, amount: Int): Boolean {
        if (itemCount(templateId) < amount) return false
        var remaining = amount
        val iter = inventory.listIterator()
        while (iter.hasNext() && remaining > 0) {
            val item = iter.next()
            if (item.templateId == templateId) {
                if (item.quantity <= remaining) {
                    remaining -= item.quantity
                    iter.remove()
                } else {
                    iter.set(item.copy(quantity = item.quantity - remaining))
                    remaining = 0
                }
            }
        }
        return true
    }
}

@JsonClass(generateAdapter = true)
data class WorldSavePayload(
    val metadata: WorldMetadata,
    val climate: ClimateState,
    val player: PlayerState,
    val regions: List<RegionState>,
    val settlements: List<SettlementState>,
    val structures: List<StructurePiece>,
    val quests: List<QuestState>,
    val creatures: List<CreatureEntity>,
    val storageChestItems: Map<String, List<ItemInstance>> = emptyMap(),
    val lastEventLog: List<String> = emptyList(),
    val companions: List<CompanionState> = emptyList(),
    val defeatedBossIds: List<String> = emptyList(),
    val hasRoyalCharter: Boolean = false,
    val playerKingdomName: String = "",
    val tutorialStep: Int = 0,
    val tutorialCompleted: Boolean = false
)
