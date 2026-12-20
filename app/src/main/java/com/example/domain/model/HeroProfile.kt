package com.example.domain.model

import com.example.localization.AppLanguage

enum class ItemRarity(val id: String, val borderColorArgb: Int, val spawnWeight: Float, val bonusYield: Int) {
    COMMON("common", 0xFFA8A095.toInt(), 0.62f, 0),
    UNCOMMON("uncommon", 0xFF42C77A.toInt(), 0.25f, 1),
    RARE("rare", 0xFF45C6D6.toInt(), 0.10f, 2),
    EPIC("epic", 0xFFC582F2.toInt(), 0.03f, 3);

    fun label(lang: AppLanguage): String = when (this) {
        COMMON -> if (lang == AppLanguage.ID) "Biasa" else "Common"
        UNCOMMON -> if (lang == AppLanguage.ID) "Langka" else "Uncommon"
        RARE -> if (lang == AppLanguage.ID) "Sangat Langka" else "Rare"
        EPIC -> if (lang == AppLanguage.ID) "Epik" else "Epic"
    }

    companion object {
        fun fromTemplateId(id: String): ItemRarity = when (id) {
            "golem_core", "royal_charter", "obsidian_edge", "arcane_staff" -> EPIC
            "essence_shard", "frost_crystal", "obsidian", "aether_wood", "lumin_herb", "frost_mantle", "essence_elixir" -> RARE
            "iron_ore", "copper_ore", "iron_spear", "healing_tonic", "cooked_ration", "medicinal_herb" -> UNCOMMON
            else -> COMMON
        }

        fun rollFromUnit(unit: Float): ItemRarity = when {
            unit < 0.03f -> EPIC
            unit < 0.13f -> RARE
            unit < 0.38f -> UNCOMMON
            else -> COMMON
        }
    }
}

enum class HeroClass(
    val id: String,
    val nameId: String,
    val nameEn: String,
    val descId: String,
    val descEn: String,
    val baseHp: Float,
    val baseStamina: Float,
    val baseEssence: Float,
    val starterSpell: SpellId,
    val starterWeaponId: String,
    val starterCoins: Int
) {
    WARRIOR(
        id = "warrior",
        nameId = "Ksatria",
        nameEn = "Warrior",
        descId = "HP tinggi & kuat jarak dekat",
        descEn = "High HP & melee strength",
        baseHp = 125f,
        baseStamina = 110f,
        baseEssence = 65f,
        starterSpell = SpellId.FROST_WARD,
        starterWeaponId = "stone_blade",
        starterCoins = 30
    ),
    RANGER(
        id = "ranger",
        nameId = "Penjelajah",
        nameEn = "Ranger",
        descId = "Stamina lincah & seimbang",
        descEn = "Agile stamina & balanced",
        baseHp = 100f,
        baseStamina = 125f,
        baseEssence = 85f,
        starterSpell = SpellId.HARVEST_PULSE,
        starterWeaponId = "stone_blade",
        starterCoins = 25
    ),
    MAGE(
        id = "mage",
        nameId = "Alkimia",
        nameEn = "Mage",
        descId = "Essence besar & ahli sihir",
        descEn = "High Essence & spellcraft",
        baseHp = 90f,
        baseStamina = 95f,
        baseEssence = 130f,
        starterSpell = SpellId.ARCANE_BOLT,
        starterWeaponId = "stone_blade",
        starterCoins = 25
    );

    fun title(lang: AppLanguage): String = if (lang == AppLanguage.ID) nameId else nameEn
    fun desc(lang: AppLanguage): String = if (lang == AppLanguage.ID) descId else descEn

    companion object {
        fun fromId(id: String): HeroClass = entries.firstOrNull { it.id == id } ?: RANGER
    }
}

enum class CloakColor(val id: String, val nameId: String, val nameEn: String, val colorArgb: Int) {
    CRIMSON("crimson", "Merah Lilin", "Wax Crimson", 0xFFC23A49.toInt()),
    EMERALD("emerald", "Zamrud Hutan", "Forest Emerald", 0xFF3E9E56.toInt()),
    ARCANE("arcane", "Biru Arcane", "Arcane Teal", 0xFF3EB9C7.toInt()),
    GOLD("gold", "Emas Raja", "Royal Gold", 0xFFE6B64E.toInt());

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ID) nameId else nameEn

    companion object {
        fun fromId(id: String): CloakColor = entries.firstOrNull { it.id == id } ?: EMERALD
    }
}

enum class TutorialStep(val index: Int) {
    MOVE(0),
    HARVEST(1),
    EQUIP_GEAR(2),
    CRAFT_ITEM(3),
    ENTER_KINGDOM(4),
    DONE(5);

    fun prompt(lang: AppLanguage): String = when (this) {
        MOVE -> if (lang == AppLanguage.ID) "1/5 · Gerakkan hero dengan joystick kiri" else "1/5 · Move with the left joystick"
        HARVEST -> if (lang == AppLanguage.ID) "2/5 · Dekati item & tekan ikon Tangan" else "2/5 · Approach a node & tap Hand"
        EQUIP_GEAR -> if (lang == AppLanguage.ID) "3/5 · Buka Hero & pasang senjata awal" else "3/5 · Open Hero & equip starter weapon"
        CRAFT_ITEM -> if (lang == AppLanguage.ID) "4/5 · Buka tab Racik & buat 1 item" else "4/5 · Open Craft tab & make 1 item"
        ENTER_KINGDOM -> if (lang == AppLanguage.ID) "5/5 · Ikuti jalan batu ke gerbang Aethelgard" else "5/5 · Follow the road to Aethelgard gate"
        DONE -> ""
    }

    companion object {
        fun fromIndex(i: Int): TutorialStep = entries.firstOrNull { it.index == i } ?: DONE
    }
}
