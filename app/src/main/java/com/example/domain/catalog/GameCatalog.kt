package com.example.domain.catalog

import com.example.domain.model.BiomeType
import com.example.domain.model.CreatureSpecies
import com.example.domain.model.ItemCategory
import com.example.domain.model.ItemInstance
import com.example.domain.model.ItemTemplate
import com.example.domain.model.MarketCommodity
import com.example.domain.model.MaterialProperties
import com.example.domain.model.PlayerState
import com.example.domain.model.QuestState
import com.example.domain.model.RecipeDefinition
import com.example.domain.model.RecipeIngredient
import com.example.domain.model.SettlementState
import com.example.localization.AppLanguage

object GameCatalog {

    val items: Map<String, ItemTemplate> = listOf(
        ItemTemplate("timber", ItemCategory.MATERIAL, 4,
            properties = MaterialProperties(0.45f, 0.42f, 0.65f, 0.12f, 0.58f, 0.35f, 0.95f, 0.22f),
            nameId = "Kayu Purba", nameEn = "Ancient Timber"),
        ItemTemplate("dry_wood", ItemCategory.MATERIAL, 3,
            properties = MaterialProperties(0.35f, 0.38f, 0.40f, 0.10f, 0.42f, 0.62f, 0.85f, 0.18f),
            nameId = "Kayu Kering", nameEn = "Drywood"),
        ItemTemplate("aether_wood", ItemCategory.MATERIAL, 16,
            properties = MaterialProperties(0.48f, 0.60f, 0.72f, 0.48f, 0.82f, 0.55f, 0.90f, 0.88f),
            nameId = "Kayu Aether", nameEn = "Aetherwood"),
        ItemTemplate("fiber_reed", ItemCategory.MATERIAL, 3,
            properties = MaterialProperties(0.18f, 0.20f, 0.94f, 0.08f, 0.45f, 0.25f, 0.98f, 0.15f),
            nameId = "Serat Alang", nameEn = "Reed Fiber"),
        ItemTemplate("iron_stone", ItemCategory.MATERIAL, 5,
            properties = MaterialProperties(0.75f, 0.72f, 0.10f, 0.18f, 0.82f, 0.12f, 0.05f, 0.14f),
            nameId = "Batu Besi", nameEn = "Ironstone"),
        ItemTemplate("sandstone", ItemCategory.MATERIAL, 4,
            properties = MaterialProperties(0.62f, 0.50f, 0.08f, 0.15f, 0.62f, 0.16f, 0.02f, 0.12f),
            nameId = "Batu Pasir", nameEn = "Sandstone"),
        ItemTemplate("iron_ore", ItemCategory.MATERIAL, 11,
            properties = MaterialProperties(0.88f, 0.84f, 0.18f, 0.72f, 0.86f, 0.28f, 0.0f, 0.25f),
            nameId = "Bijih Besi", nameEn = "Iron Ore"),
        ItemTemplate("copper_ore", ItemCategory.MATERIAL, 10,
            properties = MaterialProperties(0.82f, 0.68f, 0.34f, 0.94f, 0.78f, 0.36f, 0.0f, 0.48f),
            nameId = "Bijih Tembaga", nameEn = "Copper Ore"),
        ItemTemplate("obsidian", ItemCategory.MATERIAL, 20,
            properties = MaterialProperties(0.78f, 0.96f, 0.06f, 0.30f, 0.74f, 0.68f, 0.0f, 0.65f),
            nameId = "Obsidian Vulkanik", nameEn = "Volcanic Obsidian"),
        ItemTemplate("essence_shard", ItemCategory.MATERIAL, 24,
            properties = MaterialProperties(0.55f, 0.76f, 0.28f, 0.88f, 0.68f, 0.84f, 0.10f, 0.98f),
            nameId = "Pecahan Essence", nameEn = "Essence Shard"),
        ItemTemplate("frost_crystal", ItemCategory.MATERIAL, 22,
            properties = MaterialProperties(0.52f, 0.80f, 0.15f, 0.65f, 0.72f, 0.70f, 0.0f, 0.90f),
            nameId = "Kristal Beku", nameEn = "Frost Crystal"),
        ItemTemplate("wild_berry", ItemCategory.FOOD, 5, nutrition = 16f, hydration = 8f, heal = 6f,
            properties = MaterialProperties(0.22f, 0.12f, 0.70f, 0.10f, 0.28f, 0.30f, 1.0f, 0.12f),
            nameId = "Beri Liar", nameEn = "Wild Berry"),
        ItemTemplate("raw_meat", ItemCategory.FOOD, 9, nutrition = 24f, heal = 4f,
            properties = MaterialProperties(0.42f, 0.20f, 0.62f, 0.12f, 0.30f, 0.40f, 1.0f, 0.08f),
            nameId = "Daging Buruan", nameEn = "Game Meat"),
        ItemTemplate("cooked_ration", ItemCategory.FOOD, 15, nutrition = 38f, hydration = 4f, heal = 16f,
            properties = MaterialProperties(0.40f, 0.22f, 0.55f, 0.10f, 0.55f, 0.22f, 1.0f, 0.14f),
            nameId = "Ransum Panggang", nameEn = "Hearth Ration"),
        ItemTemplate("spring_water", ItemCategory.DRINK, 4, hydration = 34f, heal = 4f,
            properties = MaterialProperties(0.35f, 0.0f, 1.0f, 0.45f, 0.60f, 0.20f, 0.30f, 0.30f),
            nameId = "Air Mata Air", nameEn = "Spring Water"),
        ItemTemplate("medicinal_herb", ItemCategory.MATERIAL, 8, heal = 12f,
            properties = MaterialProperties(0.16f, 0.14f, 0.86f, 0.16f, 0.36f, 0.58f, 1.0f, 0.36f),
            nameId = "Herba Penyembuh", nameEn = "Medicinal Herb"),
        ItemTemplate("lumin_herb", ItemCategory.MATERIAL, 18, heal = 14f, essenceRestore = 22f,
            properties = MaterialProperties(0.18f, 0.16f, 0.84f, 0.42f, 0.48f, 0.72f, 1.0f, 0.84f),
            nameId = "Herba Cahaya", nameEn = "Lumin Herb"),
        ItemTemplate("healing_tonic", ItemCategory.POTION, 22, heal = 42f, hydration = 16f,
            properties = MaterialProperties(0.30f, 0.05f, 1.0f, 0.30f, 0.72f, 0.62f, 0.80f, 0.48f),
            nameId = "Tonik Penyembuh", nameEn = "Healing Tonic"),
        ItemTemplate("essence_elixir", ItemCategory.POTION, 30, essenceRestore = 52f, hydration = 12f,
            properties = MaterialProperties(0.32f, 0.05f, 1.0f, 0.70f, 0.70f, 0.78f, 0.65f, 0.96f),
            nameId = "Eliksir Essence", nameEn = "Essence Elixir"),
        ItemTemplate("stone_blade", ItemCategory.WEAPON, 18,
            properties = MaterialProperties(0.68f, 0.72f, 0.25f, 0.18f, 0.72f, 0.18f, 0.25f, 0.15f),
            nameId = "Bilahi Batu", nameEn = "Stone Blade"),
        ItemTemplate("iron_spear", ItemCategory.WEAPON, 42,
            properties = MaterialProperties(0.80f, 0.86f, 0.32f, 0.62f, 0.86f, 0.24f, 0.20f, 0.30f),
            nameId = "Tombak Besi", nameEn = "Iron Spear"),
        ItemTemplate("obsidian_edge", ItemCategory.WEAPON, 68,
            properties = MaterialProperties(0.76f, 0.97f, 0.16f, 0.48f, 0.80f, 0.62f, 0.05f, 0.72f),
            nameId = "Pedang Obsidian", nameEn = "Obsidian Edge"),
        ItemTemplate("arcane_staff", ItemCategory.WEAPON, 74,
            properties = MaterialProperties(0.50f, 0.66f, 0.56f, 0.88f, 0.82f, 0.74f, 0.45f, 0.96f),
            nameId = "Tongkat Arcane", nameEn = "Arcane Staff"),
        ItemTemplate("traveler_cloak", ItemCategory.ARMOR, 20,
            properties = MaterialProperties(0.26f, 0.24f, 0.90f, 0.08f, 0.62f, 0.14f, 0.92f, 0.20f),
            nameId = "Jubah Pengembara", nameEn = "Traveler Cloak"),
        ItemTemplate("frost_mantle", ItemCategory.ARMOR, 55,
            properties = MaterialProperties(0.42f, 0.58f, 0.74f, 0.34f, 0.84f, 0.40f, 0.68f, 0.78f),
            nameId = "Mantel Embun Beku", nameEn = "Frost Mantle"),
        ItemTemplate("golem_core", ItemCategory.ARTIFACT, 85,
            properties = MaterialProperties(0.92f, 0.90f, 0.12f, 0.86f, 0.95f, 0.76f, 0.0f, 1.0f),
            nameId = "Inti Penjaga", nameEn = "Guardian Core"),
        ItemTemplate("stone_axe", ItemCategory.TOOL, 20,
            properties = MaterialProperties(0.66f, 0.72f, 0.22f, 0.14f, 0.74f, 0.15f, 0.25f, 0.10f),
            nameId = "Kapak Batu", nameEn = "Stone Axe"),
        ItemTemplate("iron_axe", ItemCategory.TOOL, 52,
            properties = MaterialProperties(0.82f, 0.88f, 0.20f, 0.45f, 0.88f, 0.18f, 0.18f, 0.20f),
            nameId = "Kapak Besi", nameEn = "Iron Axe"),
        ItemTemplate("stone_pickaxe", ItemCategory.TOOL, 20,
            properties = MaterialProperties(0.72f, 0.76f, 0.16f, 0.16f, 0.78f, 0.12f, 0.20f, 0.10f),
            nameId = "Beliung Batu", nameEn = "Stone Pickaxe"),
        ItemTemplate("iron_pickaxe", ItemCategory.TOOL, 54,
            properties = MaterialProperties(0.88f, 0.92f, 0.14f, 0.55f, 0.90f, 0.16f, 0.12f, 0.22f),
            nameId = "Beliung Besi", nameEn = "Iron Pickaxe"),
        ItemTemplate("royal_charter", ItemCategory.ARTIFACT, 220,
            properties = MaterialProperties(0.60f, 0.70f, 0.30f, 0.50f, 0.95f, 0.40f, 0.30f, 0.85f),
            nameId = "Piagam Kerajaan", nameEn = "Royal Charter")
    ).associateBy { it.id }

    fun itemName(id: String, language: AppLanguage): String {
        val t = items[id] ?: return id
        return if (language == AppLanguage.ID) t.nameId else t.nameEn
    }

    val recipes: List<RecipeDefinition> = listOf(
        RecipeDefinition("r_stone_axe", "stone_axe", 1, listOf(RecipeIngredient("dry_wood", 2), RecipeIngredient("iron_stone", 2)), skillXpReward = 20),
        RecipeDefinition("r_stone_pickaxe", "stone_pickaxe", 1, listOf(RecipeIngredient("dry_wood", 2), RecipeIngredient("iron_stone", 2)), skillXpReward = 20),
        RecipeDefinition("r_iron_axe", "iron_axe", 1, listOf(RecipeIngredient("timber", 2), RecipeIngredient("iron_ore", 2)), requiresWorkbench = true, skillXpReward = 35),
        RecipeDefinition("r_iron_pickaxe", "iron_pickaxe", 1, listOf(RecipeIngredient("timber", 2), RecipeIngredient("iron_ore", 2)), requiresWorkbench = true, skillXpReward = 35),
        RecipeDefinition("r_ration", "cooked_ration", 1, listOf(RecipeIngredient("raw_meat", 1), RecipeIngredient("wild_berry", 1))),
        RecipeDefinition("r_tonic", "healing_tonic", 1, listOf(RecipeIngredient("medicinal_herb", 2), RecipeIngredient("spring_water", 1))),
        RecipeDefinition("r_elixir", "essence_elixir", 1, listOf(RecipeIngredient("lumin_herb", 1), RecipeIngredient("essence_shard", 1)), requiresAltar = true),
        RecipeDefinition("r_spear", "iron_spear", 1, listOf(RecipeIngredient("timber", 2), RecipeIngredient("iron_ore", 2)), requiresWorkbench = true, skillXpReward = 30),
        RecipeDefinition("r_obsidian", "obsidian_edge", 1, listOf(RecipeIngredient("obsidian", 2), RecipeIngredient("iron_ore", 1), RecipeIngredient("essence_shard", 1)), requiresWorkbench = true, skillXpReward = 45),
        RecipeDefinition("r_staff", "arcane_staff", 1, listOf(RecipeIngredient("aether_wood", 2), RecipeIngredient("essence_shard", 2), RecipeIngredient("copper_ore", 1)), requiresAltar = true, skillXpReward = 50),
        RecipeDefinition("r_mantle", "frost_mantle", 1, listOf(RecipeIngredient("fiber_reed", 3), RecipeIngredient("frost_crystal", 2)), requiresWorkbench = true, skillXpReward = 40)
    )

    val species: Map<String, CreatureSpecies> = listOf(
        CreatureSpecies(
            id = "vale_stag", nameEn = "Vale Stag", nameId = "Rusa Lembah",
            hostile = false, maxHp = 48f, speed = 4.6f, damage = 0f,
            dropTemplateId = "raw_meat", scale = 1.05f,
            rgbBody = floatArrayOf(0.56f, 0.42f, 0.28f),
            rgbAccent = floatArrayOf(0.84f, 0.78f, 0.66f),
            preferredBiomes = setOf(BiomeType.TEMPERATE_FOREST, BiomeType.MEADOW_SAVANNA, BiomeType.WETLAND_RIVER)
        ),
        CreatureSpecies(
            id = "moss_wolf", nameEn = "Briar Wolf", nameId = "Serigala Belukar",
            hostile = true, maxHp = 65f, speed = 5.4f, damage = 12f,
            dropTemplateId = "raw_meat", scale = 0.92f,
            rgbBody = floatArrayOf(0.32f, 0.35f, 0.31f),
            rgbAccent = floatArrayOf(0.75f, 0.60f, 0.32f),
            preferredBiomes = setOf(BiomeType.TEMPERATE_FOREST, BiomeType.SNOWY_TUNDRA, BiomeType.ALPINE_PEAKS)
        ),
        CreatureSpecies(
            id = "ruin_guardian", nameEn = "Basalt Guardian", nameId = "Penjaga Basalt",
            hostile = true, maxHp = 135f, speed = 3.2f, damage = 20f,
            dropTemplateId = "golem_core", scale = 1.65f,
            rgbBody = floatArrayOf(0.24f, 0.28f, 0.29f),
            rgbAccent = floatArrayOf(0.25f, 0.82f, 0.78f),
            preferredBiomes = setOf(BiomeType.ARCANE_SANCTUARY, BiomeType.VOLCANIC_CALDERA, BiomeType.ALPINE_PEAKS)
        ),
        CreatureSpecies(
            id = "ember_stalker", nameEn = "Ember Stalker", nameId = "Pengintai Bara",
            hostile = true, maxHp = 82f, speed = 5.0f, damage = 16f,
            dropTemplateId = "obsidian", scale = 1.1f,
            rgbBody = floatArrayOf(0.22f, 0.14f, 0.12f),
            rgbAccent = floatArrayOf(0.95f, 0.42f, 0.18f),
            preferredBiomes = setOf(BiomeType.VOLCANIC_CALDERA, BiomeType.ARID_DESERT)
        ),
        CreatureSpecies(
            id = "boss_frost_wyrm", nameEn = "Frost Wyrm Sovereign", nameId = "Naga Es Sovereign",
            hostile = true, maxHp = 320f, speed = 3.8f, damage = 26f,
            dropTemplateId = "frost_crystal", scale = 2.65f,
            rgbBody = floatArrayOf(0.45f, 0.78f, 0.92f),
            rgbAccent = floatArrayOf(0.85f, 0.98f, 1.0f),
            preferredBiomes = setOf(BiomeType.SNOWY_TUNDRA)
        ),
        CreatureSpecies(
            id = "boss_obsidian_titan", nameEn = "Obsidian Titan", nameId = "Titan Obsidian",
            hostile = true, maxHp = 360f, speed = 3.1f, damage = 30f,
            dropTemplateId = "obsidian", scale = 2.5f,
            rgbBody = floatArrayOf(0.18f, 0.14f, 0.14f),
            rgbAccent = floatArrayOf(1.0f, 0.45f, 0.14f),
            preferredBiomes = setOf(BiomeType.VOLCANIC_CALDERA)
        ),
        CreatureSpecies(
            id = "boss_archmage_specter", nameEn = "Archmage Specter", nameId = "Momok Archmage",
            hostile = true, maxHp = 290f, speed = 4.2f, damage = 28f,
            dropTemplateId = "golem_core", scale = 2.2f,
            rgbBody = floatArrayOf(0.36f, 0.22f, 0.56f),
            rgbAccent = floatArrayOf(0.82f, 0.54f, 1.0f),
            preferredBiomes = setOf(BiomeType.ARCANE_SANCTUARY)
        )
    ).associateBy { it.id }

    fun createStarterPlayer(
        spawnX: Float,
        spawnY: Float,
        spawnZ: Float,
        heroName: String = "Pengembara",
        heroClass: com.example.domain.model.HeroClass = com.example.domain.model.HeroClass.RANGER,
        cloakColor: com.example.domain.model.CloakColor = com.example.domain.model.CloakColor.EMERALD
    ): PlayerState {
        return PlayerState(
            x = spawnX, y = spawnY, z = spawnZ,
            maxHealth = heroClass.baseHp,
            health = heroClass.baseHp,
            maxStamina = heroClass.baseStamina,
            stamina = heroClass.baseStamina,
            maxEssence = heroClass.baseEssence,
            essence = heroClass.baseEssence,
            coins = heroClass.starterCoins,
            equippedWeaponId = null,
            equippedArmorId = null,
            heroName = heroName.trim().ifEmpty { "Pengembara" },
            heroClassId = heroClass.id,
            cloakColorId = cloakColor.id,
            activeSpellId = heroClass.starterSpell.id,
            inventory = mutableListOf(
                ItemInstance(heroClass.starterWeaponId, 1),
                ItemInstance("traveler_cloak", 1),
                ItemInstance("wild_berry", 3),
                ItemInstance("spring_water", 2),
                ItemInstance("dry_wood", 3),
                ItemInstance("iron_stone", 3),
                ItemInstance("fiber_reed", 2),
                ItemInstance("medicinal_herb", 1)
            ),
            discoveredRecipes = mutableSetOf("r_stone_axe", "r_stone_pickaxe", "r_ration", "r_tonic", "r_spear")
        )
    }

    private fun baseMarketStock(): MutableList<MarketCommodity> = mutableListOf(
        MarketCommodity("wild_berry", 18, 20, 6f, 5f, 6, 4),
        MarketCommodity("cooked_ration", 10, 12, 3f, 3.5f, 18, 12),
        MarketCommodity("spring_water", 22, 24, 9f, 7f, 5, 3),
        MarketCommodity("timber", 28, 30, 8f, 6f, 5, 3),
        MarketCommodity("iron_ore", 8, 12, 2f, 2.6f, 16, 11),
        MarketCommodity("medicinal_herb", 9, 12, 3f, 2.8f, 12, 8),
        MarketCommodity("essence_shard", 5, 8, 0.8f, 1.2f, 34, 24),
        MarketCommodity("healing_tonic", 6, 8, 1.5f, 1.6f, 28, 20)
    )

    fun createInitialSettlements(): List<SettlementState> = listOf(
        SettlementState(
            id = "outpost_1_0",
            name = "Aethelwatch Outpost",
            factionId = "wardens",
            regionCx = 1, regionCz = 0,
            population = 48,
            reputation = 12f,
            commodities = baseMarketStock()
        ),
        SettlementState(
            id = "aethel_citadel",
            name = "Kerajaan Aethelgard",
            factionId = "crown_of_aethel",
            regionCx = 1, regionCz = -1,
            population = 420,
            reputation = 18f,
            commodities = baseMarketStock().apply {
                add(MarketCommodity("obsidian", 4, 6, 0.5f, 0.9f, 44, 28))
                add(MarketCommodity("essence_elixir", 4, 6, 1.0f, 1.2f, 48, 32))
            }
        ),
        SettlementState(
            id = "oakhollow_village",
            name = "Desa Oakhollow",
            factionId = "hearth_guild",
            regionCx = -2, regionCz = 1,
            population = 96,
            reputation = 10f,
            commodities = baseMarketStock()
        ),
        SettlementState(
            id = "aether_spire",
            name = "Menara Aether",
            factionId = "arcane_conclave",
            regionCx = -1, regionCz = -2,
            population = 64,
            reputation = 8f,
            commodities = mutableListOf(
                MarketCommodity("essence_shard", 10, 12, 2.2f, 2.0f, 30, 22),
                MarketCommodity("frost_crystal", 6, 8, 1.2f, 1.5f, 38, 26),
                MarketCommodity("lumin_herb", 8, 10, 2.0f, 2.2f, 24, 16),
                MarketCommodity("essence_elixir", 8, 10, 1.8f, 1.8f, 42, 30)
            )
        )
    )

    fun createInitialQuests(): List<QuestState> = listOf(
        QuestState("q_harvest", "Gather Wild Resources", "Kumpulkan Sumber Daya", 0, 3, rewardCoins = 35, rewardXp = 45),
        QuestState("q_hearth", "Build a Campfire Shelter", "Bangun Api Unggun", 0, 1, rewardCoins = 50, rewardXp = 60),
        QuestState("q_biomes", "Discover 3 Biomes", "Jelajahi 3 Bioma", 1, 3, rewardCoins = 80, rewardXp = 90),
        QuestState("q_trade", "Trade at a Kingdom Market", "Berdagang di Pasar Kerajaan", 0, 1, rewardCoins = 45, rewardXp = 50),
        QuestState("q_magic", "Attune & Cast Arcane Spell", "Gunakan Mantra Essence", 0, 2, rewardCoins = 55, rewardXp = 65),
        QuestState("q_guardian", "Defeat the Basalt Guardian", "Kalahkan Penjaga Basalt", 0, 1, rewardCoins = 140, rewardXp = 160),
        QuestState("q_boss", "Slay a Regional Sovereign Boss", "Taklukkan Bos Wilayah", 0, 1, rewardCoins = 300, rewardXp = 320)
    )
}
