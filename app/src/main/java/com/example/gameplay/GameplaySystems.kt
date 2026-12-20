package com.example.gameplay

import com.example.domain.catalog.GameCatalog
import com.example.domain.model.CreatureAiState
import com.example.domain.model.CreatureEntity
import com.example.domain.model.ItemInstance
import com.example.domain.model.MarketCommodity
import com.example.domain.model.MaterialProperties
import com.example.domain.model.PlayerState
import com.example.domain.model.PropType
import com.example.domain.model.QuestState
import com.example.domain.model.RecipeDefinition
import com.example.domain.model.RegionState
import com.example.domain.model.SettlementState
import com.example.domain.model.SkillType
import com.example.domain.model.SpellId
import com.example.domain.model.StatusEffect
import com.example.domain.model.StructurePiece
import com.example.domain.model.StructureType
import com.example.domain.model.SurvivalDifficulty
import com.example.domain.model.WeatherType
import com.example.localization.AppLanguage
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class HarvestToolKind {
    NONE, AXE, PICKAXE;

    fun label(lang: AppLanguage): String = when (this) {
        NONE -> if (lang == AppLanguage.ID) "Tangan" else "Hand"
        AXE -> if (lang == AppLanguage.ID) "Kapak" else "Axe"
        PICKAXE -> if (lang == AppLanguage.ID) "Beliung" else "Pickaxe"
    }
}

object HarvestingSystem {
    fun requiredToolFor(propType: PropType): HarvestToolKind = when (propType) {
        PropType.OAK_TREE, PropType.CONIFER_TREE, PropType.PALM_TREE, PropType.DEAD_TREE -> HarvestToolKind.AXE
        PropType.BOULDER, PropType.ORE_VEIN, PropType.CRYSTAL_SPIRE, PropType.LEY_MONOLITH, PropType.VOLCANIC_VENT -> HarvestToolKind.PICKAXE
        else -> HarvestToolKind.NONE
    }

    /**
     * 0 = missing required tool, 1 = Stone tool, 2 = Iron tool (faster & higher yield).
     */
    fun bestToolTier(player: PlayerState, kind: HarvestToolKind): Int = when (kind) {
        HarvestToolKind.NONE -> 1
        HarvestToolKind.AXE -> when {
            player.itemCount("iron_axe") > 0 -> 2
            player.itemCount("stone_axe") > 0 -> 1
            else -> 0
        }
        HarvestToolKind.PICKAXE -> when {
            player.itemCount("iron_pickaxe") > 0 -> 2
            player.itemCount("stone_pickaxe") > 0 -> 1
            else -> 0
        }
    }

    fun hitsRequired(propType: PropType, toolTier: Int): Int {
        val kind = requiredToolFor(propType)
        if (kind == HarvestToolKind.NONE) return 1
        return if (toolTier >= 2) 2 else 3
    }

    fun yieldFor(propType: PropType, toolTier: Int, rarityBonus: Int): Int {
        val base = when (propType) {
            PropType.OAK_TREE, PropType.CONIFER_TREE, PropType.PALM_TREE -> 2
            PropType.ORE_VEIN, PropType.CRYSTAL_SPIRE -> 2
            else -> 1
        }
        val toolBonus = if (toolTier >= 2) 1 else 0
        return (base + toolBonus + rarityBonus.coerceAtMost(1)).coerceAtLeast(1)
    }
}

object SurvivalSystem {
    fun tickSurvival(
        player: PlayerState,
        regionTempC: Float,
        weather: WeatherType,
        difficulty: SurvivalDifficulty,
        structures: List<StructurePiece>,
        dtSec: Float,
        isMoving: Boolean,
        isBlocking: Boolean
    ) {
        val dt = dtSec.coerceIn(0f, 2f)
        val dm = difficulty.drainMultiplier

        // Hunger & Hydration decay
        player.hunger = (player.hunger - (if (isMoving) 0.24f else 0.14f) * dm * dt).coerceIn(0f, 100f)
        player.hydration = (player.hydration - (if (isMoving) 0.30f else 0.18f) * dm * dt).coerceIn(0f, 100f)

        // Campfire & shelter proximity
        var nearWarmth = 0f
        var sheltered = false
        for (piece in structures) {
            val st = StructureType.entries.firstOrNull { it.id == piece.typeId } ?: continue
            val dx = piece.x - player.x
            val dz = piece.z - player.z
            val d = sqrt(dx * dx + dz * dz)
            if (st.warmthRadius > 0f && d < st.warmthRadius) {
                nearWarmth = maxOf(nearWarmth, (1f - d / st.warmthRadius) * 20f)
            }
            if (st.isShelter && d < 6.5f) {
                sheltered = true
            }
        }

        val armorProps = player.equippedArmorId?.let { GameCatalog.items[it]?.properties }
        val armorInsulation = armorProps?.computedThermalProtection() ?: 2f
        val effectiveAmbient = regionTempC + nearWarmth + (if (sheltered) 4.5f else 0f) +
            if (weather == WeatherType.RAIN && !sheltered) -4.5f else 0f
        val targetBodyTemp = (36.8f + ((effectiveAmbient - 20f) / (11f + armorInsulation * 1.4f))).coerceIn(31f, 42f)
        player.bodyTempC += (targetBodyTemp - player.bodyTempC) * (dt * 0.25f)

        // Status effects
        player.activeStatusEffects.clear()
        if ((weather == WeatherType.RAIN || weather == WeatherType.STORM) && !sheltered) {
            player.activeStatusEffects.add(StatusEffect.WET.id)
        }
        if (sheltered) player.activeStatusEffects.add(StatusEffect.SHELTERED.id)
        if (player.bodyTempC < 34.8f) player.activeStatusEffects.add(StatusEffect.COLD.id)
        if (player.bodyTempC > 39.2f) player.activeStatusEffects.add(StatusEffect.OVERHEATED.id)
        if (player.hunger > 75f && player.hydration > 75f) player.activeStatusEffects.add(StatusEffect.WELL_FED.id)

        // Stamina & essence regen
        val staminaRegen = if (isBlocking) 4f else if (isMoving) 10f else 22f
        player.stamina = (player.stamina + staminaRegen * dt).coerceIn(0f, player.maxStamina)
        player.essence = (player.essence + 2.8f * dt).coerceIn(0f, player.maxEssence)

        // Health changes from survival state
        var hpDelta = 0f
        if (player.hunger <= 0f) hpDelta -= 2.2f * dm
        if (player.hydration <= 0f) hpDelta -= 2.8f * dm
        if (player.bodyTempC < 34.0f || player.bodyTempC > 40.0f) hpDelta -= 1.8f * dm
        if (player.hunger > 65f && player.hydration > 65f && player.bodyTempC in 35.5f..38.5f) {
            hpDelta += 1.4f
        }
        player.health = (player.health + hpDelta * dt).coerceIn(0f, player.maxHealth)
    }
}

object CraftingSystem {
    data class CraftResult(val success: Boolean, val item: ItemInstance?, val blendedProps: MaterialProperties?, val messageKey: String)

    fun canCraft(player: PlayerState, recipe: RecipeDefinition, nearWorkbench: Boolean, nearAltar: Boolean): Boolean {
        if (recipe.requiresWorkbench && !nearWorkbench) return false
        if (recipe.requiresAltar && !nearAltar) return false
        return recipe.ingredients.all { player.itemCount(it.templateId) >= it.count }
    }

    fun craftRecipe(player: PlayerState, recipe: RecipeDefinition, nearWorkbench: Boolean, nearAltar: Boolean): CraftResult {
        if (!canCraft(player, recipe, nearWorkbench, nearAltar)) {
            return CraftResult(false, null, null, "missing_ingredients_or_station")
        }
        recipe.ingredients.forEach { player.consumeItem(it.templateId, it.count) }
        val template = GameCatalog.items[recipe.resultTemplateId]
        val craftBonus = player.skillLevel(SkillType.CRAFTING) * 0.6f
        val created = ItemInstance(
            templateId = recipe.resultTemplateId,
            quantity = recipe.resultCount,
            bonusDamage = if (template?.category?.name == "WEAPON") craftBonus else 0f,
            bonusEssence = if (template?.properties?.essenceCapacity ?: 0f > 0.6f) craftBonus * 2f else 0f
        )
        player.addItem(created.templateId, created.quantity, created.bonusDamage, created.bonusInsulation, created.bonusEssence)
        player.discoveredRecipes.add(recipe.id)
        player.skillXp[SkillType.CRAFTING.id] = (player.skillXp[SkillType.CRAFTING.id] ?: 0) + recipe.skillXpReward
        return CraftResult(true, created, template?.properties, "crafted")
    }

    /**
     * Real property-vector experimental crafting: blends any two materials into a
     * computed relic/tonic/gear variant with authentic stat bonuses!
     */
    fun experimentBlend(player: PlayerState, matA: String, matB: String): CraftResult {
        val tmplA = GameCatalog.items[matA] ?: return CraftResult(false, null, null, "invalid")
        val tmplB = GameCatalog.items[matB] ?: return CraftResult(false, null, null, "invalid")
        if (matA == matB && player.itemCount(matA) < 2) return CraftResult(false, null, null, "low_qty")
        if (matA != matB && (player.itemCount(matA) < 1 || player.itemCount(matB) < 1)) return CraftResult(false, null, null, "low_qty")

        player.consumeItem(matA, 1)
        player.consumeItem(matB, 1)
        val blended = tmplA.properties.blend(tmplB.properties, 0.5f)
        val outputId = when {
            blended.essenceCapacity > 0.68f -> "essence_elixir"
            blended.hardness > 0.72f && blended.stability > 0.65f -> "obsidian_edge"
            blended.flexibility > 0.68f && blended.organic > 0.5f -> "frost_mantle"
            blended.organic > 0.65f && blended.reactivity > 0.35f -> "healing_tonic"
            else -> "cooked_ration"
        }
        val item = ItemInstance(
            templateId = outputId,
            quantity = 1,
            bonusDamage = (blended.computedWeaponDamage() - 18f).coerceAtLeast(0f) * 0.25f,
            bonusInsulation = blended.computedThermalProtection() * 0.3f,
            bonusEssence = blended.computedEssenceBonus() * 0.2f
        )
        player.addItem(item.templateId, item.quantity, item.bonusDamage, item.bonusInsulation, item.bonusEssence)
        player.skillXp[SkillType.CRAFTING.id] = (player.skillXp[SkillType.CRAFTING.id] ?: 0) + 28
        return CraftResult(true, item, blended, "experiment_ok")
    }
}

object MagicSystem {
    data class CastOutcome(val success: Boolean, val anomalyAdded: Float = 0f, val overload: Boolean = false, val damage: Float = 0f)

    fun castSpell(
        player: PlayerState,
        spell: SpellId,
        region: RegionState?,
        onRegionMutated: (RegionState) -> Unit
    ): CastOutcome {
        if (player.essence < spell.essenceCost) return CastOutcome(false)
        player.essence = (player.essence - spell.essenceCost).coerceAtLeast(0f)

        val currentAnomaly = region?.anomalyIntensity ?: 0.2f
        val newAnomaly = (currentAnomaly + spell.anomalyDelta).coerceIn(0f, 1f)
        val overload = newAnomaly > 0.85f
        if (overload) {
            player.activeStatusEffects.add(StatusEffect.ARCANE_OVERLOAD.id)
            player.health = (player.health - 6f).coerceAtLeast(1f)
        }
        if (region != null) {
            val boostedFlora = if (spell == SpellId.HARVEST_PULSE) (region.floraBiomass + 12f).coerceAtMost(100f) else region.floraBiomass
            onRegionMutated(
                region.copy(
                    anomalyIntensity = newAnomaly,
                    essenceLevel = (region.essenceLevel - 8f).coerceAtLeast(5f),
                    floraBiomass = boostedFlora
                )
            )
        }
        when (spell) {
            SpellId.HEARTH_FLAME -> player.bodyTempC = (player.bodyTempC + 2.2f).coerceAtMost(38.5f)
            SpellId.FROST_WARD -> {
                player.activeStatusEffects.add(StatusEffect.FROST_WARDED.id)
                player.health = (player.health + 12f).coerceAtMost(player.maxHealth)
            }
            SpellId.HARVEST_PULSE -> player.addItem("wild_berry", 1)
            else -> Unit
        }
        player.skillXp[SkillType.ARCANA.id] = (player.skillXp[SkillType.ARCANA.id] ?: 0) + 20
        val bonus = player.skillLevel(SkillType.ARCANA) * 3f
        return CastOutcome(true, spell.anomalyDelta, overload, spell.power + bonus)
    }
}

object CombatAndAiSystem {
    fun playerAttackDamage(player: PlayerState): Float {
        val weapon = player.equippedWeaponId?.let { GameCatalog.items[it] }
        val base = weapon?.properties?.computedWeaponDamage() ?: 10f
        val skillBonus = player.skillLevel(SkillType.COMBAT) * 2.4f
        val itemBonus = player.inventory.firstOrNull { it.templateId == player.equippedWeaponId }?.bonusDamage ?: 0f
        return base + skillBonus + itemBonus
    }

    fun tryHitCreatures(
        player: PlayerState,
        creatures: MutableList<CreatureEntity>,
        range: Float,
        damage: Float,
        quests: MutableList<QuestState>
    ): List<CreatureEntity> {
        val rad = Math.toRadians(player.yawDeg.toDouble())
        val fx = -sin(rad).toFloat()
        val fz = -cos(rad).toFloat()
        val hitList = mutableListOf<CreatureEntity>()

        for (c in creatures) {
            if (c.aiState == CreatureAiState.DEAD) continue
            val dx = c.x - player.x
            val dz = c.z - player.z
            val dist = sqrt(dx * dx + dz * dz)
            if (dist > range || dist < 0.001f) continue
            val dot = (dx * fx + dz * fz) / dist
            if (dot < 0.25f && dist > 1.8f) continue

            c.hp = (c.hp - damage).coerceAtLeast(0f)
            c.hitFlash = 0.28f
            hitList.add(c)
            if (c.hp <= 0f) {
                c.aiState = CreatureAiState.DEAD
                val sp = GameCatalog.species[c.speciesId]
                if (sp != null) {
                    player.addItem(sp.dropTemplateId, 1)
                    player.discoveredSpecies.add(sp.id)
                    player.coins += if (sp.hostile) 18 else 8
                    if (sp.id == "ruin_guardian") {
                        QuestSystem.advanceQuest(quests, "q_guardian", 1, player)
                    }
                }
                player.skillXp[SkillType.COMBAT.id] = (player.skillXp[SkillType.COMBAT.id] ?: 0) + 35
            } else {
                val sp = GameCatalog.species[c.speciesId]
                c.aiState = if (sp?.hostile == true) CreatureAiState.ALERT else CreatureAiState.FLEE
                c.stateTimer = 0.5f
            }
        }
        return hitList
    }

    fun tickCreatures(
        creatures: MutableList<CreatureEntity>,
        player: PlayerState,
        difficulty: SurvivalDifficulty,
        isBlocking: Boolean,
        isDodging: Boolean,
        heightSampler: (Float, Float) -> Float,
        dtSec: Float
    ): Boolean {
        var playerWasHit = false
        val dt = dtSec.coerceIn(0f, 0.12f)
        for (c in creatures) {
            if (c.aiState == CreatureAiState.DEAD) continue
            val sp = GameCatalog.species[c.speciesId] ?: continue
            if (c.hitFlash > 0f) c.hitFlash = (c.hitFlash - dt).coerceAtLeast(0f)
            c.stateTimer -= dt

            val dx = player.x - c.x
            val dz = player.z - c.z
            val dist = sqrt(dx * dx + dz * dz).coerceAtLeast(0.001f)

            when (c.aiState) {
                CreatureAiState.PATROL, CreatureAiState.GRAZE, CreatureAiState.IDLE -> {
                    if (sp.hostile && dist < 16f) {
                        c.aiState = CreatureAiState.ALERT
                        c.stateTimer = 0.6f
                    } else if (!sp.hostile && dist < 7f) {
                        c.aiState = CreatureAiState.FLEE
                        c.stateTimer = 3.2f
                    } else if (c.stateTimer <= 0f) {
                        c.aiState = CreatureAiState.PATROL
                        c.stateTimer = 4f
                        c.targetX = c.x + (sin((c.id.hashCode() + player.x).toDouble()) * 8.0).toFloat()
                        c.targetZ = c.z + (cos((c.id.hashCode() + player.z).toDouble()) * 8.0).toFloat()
                    }
                    val tdx = c.targetX - c.x
                    val tdz = c.targetZ - c.z
                    val td = sqrt(tdx * tdx + tdz * tdz)
                    if (td > 0.8f) {
                        c.x += (tdx / td) * sp.speed * 0.35f * dt
                        c.z += (tdz / td) * sp.speed * 0.35f * dt
                        c.rotationY = Math.toDegrees(kotlin.math.atan2(tdx.toDouble(), tdz.toDouble())).toFloat()
                    }
                }
                CreatureAiState.FLEE -> {
                    c.x -= (dx / dist) * sp.speed * dt
                    c.z -= (dz / dist) * sp.speed * dt
                    c.rotationY = Math.toDegrees(kotlin.math.atan2((-dx).toDouble(), (-dz).toDouble())).toFloat()
                    if (c.stateTimer <= 0f || dist > 20f) {
                        c.aiState = CreatureAiState.GRAZE
                        c.stateTimer = 3f
                    }
                }
                CreatureAiState.ALERT -> {
                    if (dist < 2.9f) {
                        c.aiState = CreatureAiState.TELEGRAPH
                        c.stateTimer = 0.72f
                    } else if (dist > 26f) {
                        c.aiState = CreatureAiState.PATROL
                        c.stateTimer = 3f
                    } else {
                        c.x += (dx / dist) * sp.speed * 0.85f * dt
                        c.z += (dz / dist) * sp.speed * 0.85f * dt
                        c.rotationY = Math.toDegrees(kotlin.math.atan2(dx.toDouble(), dz.toDouble())).toFloat()
                    }
                }
                CreatureAiState.TELEGRAPH -> {
                    c.rotationY = Math.toDegrees(kotlin.math.atan2(dx.toDouble(), dz.toDouble())).toFloat()
                    if (c.stateTimer <= 0f) {
                        c.aiState = CreatureAiState.STRIKE
                        c.stateTimer = 0.15f
                        if (dist < 3.6f && !isDodging) {
                            val dmg = sp.damage * difficulty.enemyDamageMult * (if (isBlocking) 0.35f else 1f)
                            player.health = (player.health - dmg).coerceAtLeast(0f)
                            if (isBlocking) player.stamina = (player.stamina - 14f).coerceAtLeast(0f)
                            playerWasHit = true
                        }
                    }
                }
                CreatureAiState.STRIKE -> {
                    if (c.stateTimer <= 0f) {
                        c.aiState = CreatureAiState.RECOVER
                        c.stateTimer = 0.9f
                    }
                }
                CreatureAiState.RECOVER -> {
                    if (c.stateTimer <= 0f) {
                        c.aiState = CreatureAiState.ALERT
                        c.stateTimer = 0.35f
                    }
                }
                CreatureAiState.DEAD -> Unit
            }
            c.y = heightSampler(c.x, c.z)
        }
        return playerWasHit
    }
}

object BuildingSystem {
    fun canPlace(
        type: StructureType,
        player: PlayerState,
        x: Float,
        z: Float,
        slope: Float,
        existing: List<StructurePiece>
    ): Boolean {
        val hasMats = type.costMaterials.all { (id, qty) -> player.itemCount(id) >= qty }
        if (!hasMats) return false
        if (slope > 0.38f && type != StructureType.FOUNDATION) return false
        val tooClose = existing.any {
            val d = sqrt((it.x - x) * (it.x - x) + (it.z - z) * (it.z - z))
            d < 1.8f && it.typeId == type.id
        }
        return !tooClose
    }

    fun placePiece(
        type: StructureType,
        player: PlayerState,
        x: Float,
        y: Float,
        z: Float,
        rotationY: Float,
        existing: MutableList<StructurePiece>,
        quests: MutableList<QuestState>
    ): StructurePiece? {
        if (!canPlace(type, player, x, z, 0.1f, existing)) return null
        type.costMaterials.forEach { (id, qty) -> player.consumeItem(id, qty) }
        val support = existing.firstOrNull {
            sqrt((it.x - x) * (it.x - x) + (it.z - z) * (it.z - z)) < 4.5f && it.typeId == StructureType.FOUNDATION.id
        }
        val piece = StructurePiece(
            id = "struct_${System.currentTimeMillis()}_${existing.size}",
            typeId = type.id,
            x = x, y = y, z = z, rotationY = rotationY,
            supportedById = support?.id
        )
        existing.add(piece)
        player.skillXp[SkillType.CRAFTING.id] = (player.skillXp[SkillType.CRAFTING.id] ?: 0) + 16
        if (type == StructureType.CAMPFIRE) {
            QuestSystem.advanceQuest(quests, "q_hearth", 1, player)
        }
        return piece
    }
}

object EconomySystem {
    fun buyFromSettlement(player: PlayerState, settlement: SettlementState, templateId: String, qty: Int = 1): Boolean {
        val idx = settlement.commodities.indexOfFirst { it.templateId == templateId }
        if (idx < 0) return false
        val comm = settlement.commodities[idx]
        val cost = comm.currentBuyPrice * qty
        if (comm.stock < qty || player.coins < cost) return false
        player.coins -= cost
        player.addItem(templateId, qty)
        settlement.commodities[idx] = comm.copy(stock = comm.stock - qty)
        val repDelta = 1.8f * qty
        return updateRep(settlement, repDelta)
    }

    fun sellToSettlement(player: PlayerState, settlement: SettlementState, templateId: String, qty: Int = 1): Boolean {
        val idx = settlement.commodities.indexOfFirst { it.templateId == templateId }
        if (idx < 0 || player.itemCount(templateId) < qty) return false
        val comm = settlement.commodities[idx]
        player.consumeItem(templateId, qty)
        player.coins += comm.currentSellPrice * qty
        settlement.commodities[idx] = comm.copy(stock = comm.stock + qty)
        return updateRep(settlement, 1.5f * qty)
    }

    private fun updateRep(settlement: SettlementState, delta: Float): Boolean {
        settlement.reputation = (settlement.reputation + delta).coerceIn(-100f, 100f)
        return true
    }
}

object QuestSystem {
    fun advanceQuest(quests: MutableList<QuestState>, questId: String, amount: Int, player: PlayerState) {
        val idx = quests.indexOfFirst { it.id == questId }
        if (idx < 0) return
        val q = quests[idx]
        if (q.completed) return
        val nextProg = (q.progress + amount).coerceAtMost(q.target)
        val done = nextProg >= q.target
        quests[idx] = q.copy(progress = nextProg, completed = done)
        if (done) {
            player.coins += q.rewardCoins
            player.skillXp[SkillType.SURVIVAL.id] = (player.skillXp[SkillType.SURVIVAL.id] ?: 0) + q.rewardXp
            player.journalEntries.add(0, "Completed: ${q.titleEn} (+${q.rewardCoins}g)")
        }
    }
}
