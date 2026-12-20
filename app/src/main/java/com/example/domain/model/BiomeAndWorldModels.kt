package com.example.domain.model

import com.example.localization.AppLanguage
import com.squareup.moshi.JsonClass

enum class BiomeType(
    val id: String,
    val baseTempC: Float,
    val baseMoisture: Float,
    val baseAnomaly: Float,
    val mapColorArgb: Int,
    val rgbGround: FloatArray,
    val rgbRock: FloatArray,
    val fogTint: FloatArray
) {
    TEMPERATE_FOREST(
        id = "temperate_forest",
        baseTempC = 17f,
        baseMoisture = 0.68f,
        baseAnomaly = 0.12f,
        mapColorArgb = 0xFF2E5C3E.toInt(),
        rgbGround = floatArrayOf(0.18f, 0.34f, 0.17f),
        rgbRock = floatArrayOf(0.32f, 0.34f, 0.31f),
        fogTint = floatArrayOf(0.46f, 0.56f, 0.52f)
    ),
    MEADOW_SAVANNA(
        id = "meadow_savanna",
        baseTempC = 23f,
        baseMoisture = 0.42f,
        baseAnomaly = 0.08f,
        mapColorArgb = 0xFF7B8E42.toInt(),
        rgbGround = floatArrayOf(0.43f, 0.48f, 0.21f),
        rgbRock = floatArrayOf(0.45f, 0.40f, 0.33f),
        fogTint = floatArrayOf(0.62f, 0.62f, 0.48f)
    ),
    ALPINE_PEAKS(
        id = "alpine_peaks",
        baseTempC = 6f,
        baseMoisture = 0.52f,
        baseAnomaly = 0.18f,
        mapColorArgb = 0xFF6B7375.toInt(),
        rgbGround = floatArrayOf(0.38f, 0.41f, 0.40f),
        rgbRock = floatArrayOf(0.48f, 0.49f, 0.51f),
        fogTint = floatArrayOf(0.55f, 0.61f, 0.67f)
    ),
    WETLAND_RIVER(
        id = "wetland_river",
        baseTempC = 19f,
        baseMoisture = 0.92f,
        baseAnomaly = 0.20f,
        mapColorArgb = 0xFF2A6F6E.toInt(),
        rgbGround = floatArrayOf(0.20f, 0.32f, 0.25f),
        rgbRock = floatArrayOf(0.28f, 0.33f, 0.32f),
        fogTint = floatArrayOf(0.38f, 0.55f, 0.54f)
    ),
    ARID_DESERT(
        id = "arid_desert",
        baseTempC = 36f,
        baseMoisture = 0.11f,
        baseAnomaly = 0.09f,
        mapColorArgb = 0xFFC28E56.toInt(),
        rgbGround = floatArrayOf(0.72f, 0.53f, 0.31f),
        rgbRock = floatArrayOf(0.58f, 0.36f, 0.24f),
        fogTint = floatArrayOf(0.76f, 0.63f, 0.45f)
    ),
    VOLCANIC_CALDERA(
        id = "volcanic_caldera",
        baseTempC = 41f,
        baseMoisture = 0.16f,
        baseAnomaly = 0.45f,
        mapColorArgb = 0xFF4A2B26.toInt(),
        rgbGround = floatArrayOf(0.18f, 0.14f, 0.13f),
        rgbRock = floatArrayOf(0.27f, 0.19f, 0.17f),
        fogTint = floatArrayOf(0.45f, 0.27f, 0.22f)
    ),
    SNOWY_TUNDRA(
        id = "snowy_tundra",
        baseTempC = -9f,
        baseMoisture = 0.58f,
        baseAnomaly = 0.15f,
        mapColorArgb = 0xFFBFD4DC.toInt(),
        rgbGround = floatArrayOf(0.80f, 0.85f, 0.88f),
        rgbRock = floatArrayOf(0.44f, 0.48f, 0.53f),
        fogTint = floatArrayOf(0.70f, 0.78f, 0.85f)
    ),
    ARCANE_SANCTUARY(
        id = "arcane_sanctuary",
        baseTempC = 14f,
        baseMoisture = 0.62f,
        baseAnomaly = 0.82f,
        mapColorArgb = 0xFF2FA39A.toInt(),
        rgbGround = floatArrayOf(0.17f, 0.42f, 0.40f),
        rgbRock = floatArrayOf(0.26f, 0.32f, 0.38f),
        fogTint = floatArrayOf(0.28f, 0.62f, 0.64f)
    );

    fun displayName(language: AppLanguage): String = when (this) {
        TEMPERATE_FOREST -> when (language) {
            AppLanguage.ID -> "Hutan Purba"
            AppLanguage.EN -> "Temperate Forest"
            AppLanguage.JA -> "温帯古森"
            AppLanguage.ES -> "Bosque Templado"
            AppLanguage.ZH -> "温带古林"
            AppLanguage.FR -> "Forêt Tempérée"
        }
        MEADOW_SAVANNA -> when (language) {
            AppLanguage.ID -> "Padang & Savana"
            AppLanguage.EN -> "Highland Savanna"
            AppLanguage.JA -> "草原・サバンナ"
            AppLanguage.ES -> "Pradera y Sabana"
            AppLanguage.ZH -> "高地草原"
            AppLanguage.FR -> "Prairie et Savane"
        }
        ALPINE_PEAKS -> when (language) {
            AppLanguage.ID -> "Puncak Alpine"
            AppLanguage.EN -> "Alpine Peaks"
            AppLanguage.JA -> "高山峰"
            AppLanguage.ES -> "Picos Alpinos"
            AppLanguage.ZH -> "高山峻岭"
            AppLanguage.FR -> "Pics Alpins"
        }
        WETLAND_RIVER -> when (language) {
            AppLanguage.ID -> "Rawa & Delta Sungai"
            AppLanguage.EN -> "Wetland & Delta"
            AppLanguage.JA -> "湿地・三角州"
            AppLanguage.ES -> "Humedal y Delta"
            AppLanguage.ZH -> "湿地河谷"
            AppLanguage.FR -> "Marais et Delta"
        }
        ARID_DESERT -> when (language) {
            AppLanguage.ID -> "Gurun & Ngarai"
            AppLanguage.EN -> "Arid Canyon"
            AppLanguage.JA -> "乾燥峡谷"
            AppLanguage.ES -> "Desierto y Cañón"
            AppLanguage.ZH -> "荒漠峡谷"
            AppLanguage.FR -> "Désert et Canyon"
        }
        VOLCANIC_CALDERA -> when (language) {
            AppLanguage.ID -> "Kaldera Vulkanik"
            AppLanguage.EN -> "Volcanic Caldera"
            AppLanguage.JA -> "火山カルデラ"
            AppLanguage.ES -> "Caldera Volcánica"
            AppLanguage.ZH -> "火山熔谷"
            AppLanguage.FR -> "Caldeira Volcanique"
        }
        SNOWY_TUNDRA -> when (language) {
            AppLanguage.ID -> "Tundra Salju"
            AppLanguage.EN -> "Frozen Tundra"
            AppLanguage.JA -> "氷雪ツンドラ"
            AppLanguage.ES -> "Tundra Helada"
            AppLanguage.ZH -> "冰封苔原"
            AppLanguage.FR -> "Toundra Gelée"
        }
        ARCANE_SANCTUARY -> when (language) {
            AppLanguage.ID -> "Suaka Anomali Magis"
            AppLanguage.EN -> "Arcane Sanctuary"
            AppLanguage.JA -> "魔導聖域"
            AppLanguage.ES -> "Santuario Arcano"
            AppLanguage.ZH -> "奥术圣域"
            AppLanguage.FR -> "Sanctuaire Arcanique"
        }
    }
}

enum class SurvivalDifficulty(val id: String, val drainMultiplier: Float, val enemyDamageMult: Float) {
    EXPLORER("explorer", 0.55f, 0.6f),
    BALANCED("balanced", 1.0f, 1.0f),
    HARSH("harsh", 1.55f, 1.45f);

    companion object {
        fun fromId(id: String): SurvivalDifficulty =
            entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

enum class WeatherType(val id: String, val tempDeltaC: Float, val moistureRate: Float, val fogDensityMult: Float) {
    CLEAR("clear", 1.5f, -0.008f, 1.0f),
    RAIN("rain", -3.0f, 0.045f, 1.45f),
    STORM("storm", -5.5f, 0.085f, 1.85f),
    SNOW("snow", -9.5f, 0.025f, 1.75f),
    ASHFALL("ashfall", 4.5f, -0.022f, 2.0f),
    ARCANE_STORM("arcane_storm", -1.5f, 0.032f, 2.15f);

    fun label(language: AppLanguage): String = when (this) {
        CLEAR -> when (language) {
            AppLanguage.ID -> "Cerah"; AppLanguage.EN -> "Clear"; AppLanguage.JA -> "晴れ"
            AppLanguage.ES -> "Despejado"; AppLanguage.ZH -> "晴朗"; AppLanguage.FR -> "Clair"
        }
        RAIN -> when (language) {
            AppLanguage.ID -> "Hujan"; AppLanguage.EN -> "Rain"; AppLanguage.JA -> "雨"
            AppLanguage.ES -> "Lluvia"; AppLanguage.ZH -> "降雨"; AppLanguage.FR -> "Pluie"
        }
        STORM -> when (language) {
            AppLanguage.ID -> "Badai"; AppLanguage.EN -> "Storm"; AppLanguage.JA -> "嵐"
            AppLanguage.ES -> "Tormenta"; AppLanguage.ZH -> "暴风雨"; AppLanguage.FR -> "Tempête"
        }
        SNOW -> when (language) {
            AppLanguage.ID -> "Salju"; AppLanguage.EN -> "Snowfall"; AppLanguage.JA -> "雪"
            AppLanguage.ES -> "Nieve"; AppLanguage.ZH -> "降雪"; AppLanguage.FR -> "Neige"
        }
        ASHFALL -> when (language) {
            AppLanguage.ID -> "Hujan Abu"; AppLanguage.EN -> "Ashfall"; AppLanguage.JA -> "降灰"
            AppLanguage.ES -> "Ceniza"; AppLanguage.ZH -> "火山灰"; AppLanguage.FR -> "Cendres"
        }
        ARCANE_STORM -> when (language) {
            AppLanguage.ID -> "Badai Arcane"; AppLanguage.EN -> "Arcane Storm"; AppLanguage.JA -> "魔力嵐"
            AppLanguage.ES -> "Tormenta Arcana"; AppLanguage.ZH -> "奥术风暴"; AppLanguage.FR -> "Tempête Arcanique"
        }
    }
}

enum class SimulationLod { NEAR, MID, FAR, SLEEPING }

enum class CameraMode { FIRST_PERSON, THIRD_PERSON }

enum class GraphicsTier(val id: String, val chunkRadius: Int, val meshSubdivisions: Int, val maxParticles: Int) {
    LOW("low", 2, 16, 120),
    MEDIUM("medium", 2, 22, 240),
    HIGH("high", 3, 28, 380),
    ULTRA("ultra", 3, 34, 520);

    companion object {
        fun fromId(id: String): GraphicsTier = entries.firstOrNull { it.id == id } ?: HIGH
    }
}

@JsonClass(generateAdapter = true)
data class ChunkCoord(val cx: Int, val cz: Int) {
    fun key(): String = "${cx}_$cz"
}

@JsonClass(generateAdapter = true)
data class RegionState(
    val cx: Int,
    val cz: Int,
    val primaryBiomeId: String,
    val soilMoisture: Float,
    val temperatureC: Float,
    val humidity: Float,
    val floraBiomass: Float,       // 0..100
    val herbivorePopulation: Float,// aggregate count
    val predatorPopulation: Float, // aggregate count
    val essenceLevel: Float,       // 0..100
    val anomalyIntensity: Float,   // 0..1
    val settlementId: String? = null,
    val harvestedNodeIds: MutableSet<String> = mutableSetOf(),
    val lastSimulatedDay: Float = 0f,
    val lodTier: SimulationLod = SimulationLod.FAR
)

@JsonClass(generateAdapter = true)
data class WorldMetadata(
    val id: String,
    val name: String,
    val seed: Long,
    val generatorVersion: Int = 1,
    val schemaVersion: Int = 1,
    val difficultyId: String = SurvivalDifficulty.BALANCED.id,
    val createdAtEpochMs: Long,
    val lastPlayedAtEpochMs: Long,
    val playTimeSeconds: Long = 0L,
    val discoveredBiomesCount: Int = 1,
    val dayNumber: Int = 1,
    val activeModIds: List<String> = emptyList()
)

enum class PropType {
    OAK_TREE, CONIFER_TREE, PALM_TREE, DEAD_TREE, REED_CLUSTER,
    CRYSTAL_SPIRE, BOULDER, HERB_PATCH, BERRY_BUSH, ORE_VEIN,
    RUIN_ARCH, CAMP_OUTPOST, LEY_MONOLITH, VOLCANIC_VENT
}

data class WorldProp(
    val id: String,
    val type: PropType,
    val x: Float,
    val y: Float,
    val z: Float,
    val scale: Float,
    val rotationY: Float,
    val harvestable: Boolean,
    val resourceTemplateId: String? = null,
    val biome: BiomeType
)

data class TerrainSample(
    val height: Float,
    val normalX: Float,
    val normalY: Float,
    val normalZ: Float,
    val slope: Float,
    val temperature: Float,
    val moisture: Float,
    val anomaly: Float,
    val riverFactor: Float,
    val primaryBiome: BiomeType,
    val secondaryBiome: BiomeType,
    val blendWeight: Float
)
