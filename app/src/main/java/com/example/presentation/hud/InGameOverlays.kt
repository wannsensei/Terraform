package com.example.presentation.hud

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.domain.catalog.GameCatalog
import com.example.domain.model.CloakColor
import com.example.domain.model.HeroClass
import com.example.domain.model.ItemCategory
import com.example.domain.model.ItemRarity
import com.example.domain.model.KingdomSite
import com.example.domain.model.KingdomType
import com.example.domain.model.SkillType
import com.example.domain.model.StructureType
import com.example.localization.AppLanguage
import com.example.localization.LocalizedStrings
import com.example.runtime.GameHudState
import com.example.runtime.InGameTab
import com.example.runtime.TerrafoldViewModel
import com.example.ui.theme.ArcaneTeal
import com.example.ui.theme.ArcaneTealBright
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.BurnishedGoldBright
import com.example.ui.theme.HearthEmber
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ParchmentBorder
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.VitalGreen
import com.example.ui.theme.WaxCrimson
import com.example.ui.theme.WaxCrimsonBright
import com.example.ui.theme.WoodDeep
import com.example.ui.theme.WoodOak
import com.example.ui.theme.WoodWalnut
import com.example.world.WorldGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

/**
 * Clear 2-Column Hero, Equipment, Crafting & Interactive Atlas Panel:
 * - Left column: Live animated class silhouette, labeled Weapon & Cloak equip slots (tap to remove), icon-labeled stats.
 * - Right column: Clear labeled tabs + spacious cards with plain-language effect hints and big unmistakable action buttons.
 */
@Composable
fun InGameOverlaySheet(
    vm: TerrafoldViewModel,
    hud: GameHudState,
    language: AppLanguage,
    strings: LocalizedStrings,
    initialTab: InGameTab,
    onClose: () -> Unit
) {
    val isId = language == AppLanguage.ID
    var tab by remember(initialTab) { mutableStateOf(initialTab) }
    val heroClass = remember(hud.heroClassId) { HeroClass.fromId(hud.heroClassId) }
    val cloakTint = remember(hud.cloakColorId) { Color(CloakColor.fromId(hud.cloakColorId).colorArgb) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xA6090503))
            .clickable(enabled = true) { onClose() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        WoodGoldFrame(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .heightIn(max = 355.dp)
                .fillMaxHeight()
                .clickable(enabled = true) {},
            cornerRadius = 16.dp,
            borderWidth = 2.2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // ── LEFT COLUMN: Animated Hero Silhouette + Labeled Equip Slots + Clear Stats ──
                if (tab != InGameTab.ATLAS) {
                    Column(
                        modifier = Modifier
                            .width(196.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(12.dp))
                            .background(WoodDeep.copy(alpha = 0.92f))
                            .border(1.2.dp, BurnishedGold.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(CircleShape)
                                    .background(WoodOak.copy(alpha = 0.72f))
                                    .border(2.2.dp, cloakTint, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                AnimatedHeroSprite(heroClassId = hud.heroClassId, animateWalk = true, size = 68.dp)
                            }
                            Text(
                                text = hud.heroName,
                                style = MaterialTheme.typography.titleSmall,
                                color = ParchmentLight,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = WoodOak,
                                border = BorderStroke(1.dp, cloakTint)
                            ) {
                                Text(
                                    text = heroClass.title(language),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BurnishedGoldBright,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Labeled Weapon & Cloak Equip Slots (tap filled slot to unequip!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LabeledEquipSlot(
                                templateId = hud.equippedWeaponId,
                                label = if (isId) "Senjata" else "Weapon",
                                tag = "equip_slot_weapon",
                                modifier = Modifier.weight(1f),
                                isId = isId,
                                onClick = { vm.unequipWeapon() }
                            )
                            LabeledEquipSlot(
                                templateId = hud.equippedArmorId,
                                label = if (isId) "Jubah" else "Cloak",
                                tag = "equip_slot_armor",
                                modifier = Modifier.weight(1f),
                                isId = isId,
                                onClick = { vm.unequipArmor() }
                            )
                        }

                        // Clear Icon-Labeled Stat Block
                        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            HeroStatRow(Icons.Default.Favorite, "HP", "${hud.health.toInt()}/${hud.maxHealth.toInt()}", WaxCrimsonBright)
                            HeroStatRow(Icons.Default.Bolt, if (isId) "Serang" else "ATK", "${hud.heroDamage}", HearthEmber)
                            HeroStatRow(Icons.Default.Shield, if (isId) "Tahan" else "DEF", "${hud.heroDefense}", VitalGreen)
                            HeroStatRow(Icons.Default.Star, if (isId) "Emas" else "Gold", "${hud.coins}g", BurnishedGoldBright)
                        }
                    }
                }

                // ── RIGHT COLUMN: Clear Tabs + Big Action Cards ──
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f)) {
                            OverlayTabBtn(Icons.Default.Backpack, if (isId) "Tas & Gear" else "Bag", tab == InGameTab.INVENTORY, "tab_bag") { tab = InGameTab.INVENTORY }
                            OverlayTabBtn(Icons.Default.Handyman, if (isId) "Racik" else "Craft", tab == InGameTab.CRAFT, "tab_craft") { tab = InGameTab.CRAFT }
                            OverlayTabBtn(Icons.Default.Construction, if (isId) "Bangun" else "Build", tab == InGameTab.BUILD, "tab_build") { tab = InGameTab.BUILD }
                            OverlayTabBtn(Icons.Default.Explore, if (isId) "Atlas" else "Atlas", tab == InGameTab.ATLAS, "tab_atlas") { tab = InGameTab.ATLAS }
                            OverlayTabBtn(Icons.Default.MenuBook, if (isId) "Misi" else "Quest", tab == InGameTab.CHRONICLE, "tab_quest") { tab = InGameTab.CHRONICLE }
                            OverlayTabBtn(Icons.Default.Star, "Skill", tab == InGameTab.SKILLS, "tab_skill") { tab = InGameTab.SKILLS }
                        }
                        IconButton(onClick = onClose, modifier = Modifier.size(48.dp).testTag("pocket_close_btn")) {
                            Icon(Icons.Default.Close, contentDescription = strings.cancel, tint = BurnishedGoldBright, modifier = Modifier.size(22.dp))
                        }
                    }

                    ParchmentPanel(modifier = Modifier.weight(1f).fillMaxWidth(), cornerRadius = 12.dp) {
                        Box(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                            when (tab) {
                                InGameTab.INVENTORY -> ClearInventoryPane(vm, hud, language, isId)
                                InGameTab.CRAFT -> ClearCraftPane(vm, hud, language, isId)
                                InGameTab.BUILD -> ClearBuildPane(vm, hud, isId)
                                InGameTab.ATLAS -> InteractiveAtlasPane(vm, hud, isId, onClose = onClose)
                                InGameTab.CHRONICLE -> ClearQuestsPane(vm, hud, isId, onClose = onClose)
                                InGameTab.SKILLS -> ClearSkillsPane(hud, isId)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LabeledEquipSlot(
    templateId: String?,
    label: String,
    tag: String,
    modifier: Modifier,
    isId: Boolean,
    onClick: () -> Unit
) {
    val rarityColor = templateId?.let { Color(ItemRarity.fromTemplateId(it).borderColorArgb) } ?: ParchmentBorder.copy(alpha = 0.4f)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(WoodOak.copy(alpha = 0.72f))
            .border(1.4.dp, rarityColor, RoundedCornerShape(8.dp))
            .testTag(tag)
            .clickable(enabled = templateId != null) { onClick() }
            .padding(vertical = 5.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = ParchmentCream, fontWeight = FontWeight.Bold, maxLines = 1)
        if (templateId != null) {
            PaintedItemIcon(templateId, size = 28.dp)
            Text(if (isId) "Lepas" else "Remove", style = MaterialTheme.typography.labelSmall, color = WaxCrimsonBright, maxLines = 1)
        } else {
            Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                Text("—", color = ParchmentCream.copy(alpha = 0.45f))
            }
            Text(if (isId) "Kosong" else "Empty", style = MaterialTheme.typography.labelSmall, color = ParchmentCream.copy(alpha = 0.55f), maxLines = 1)
        }
    }
}

@Composable
private fun HeroStatRow(icon: ImageVector, label: String, value: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(WoodOak.copy(alpha = 0.55f))
            .padding(horizontal = 8.dp, vertical = 2.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(13.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = ParchmentCream)
        }
        Text(value, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun OverlayTabBtn(icon: ImageVector, label: String, selected: Boolean, tag: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .height(48.dp)
            .widthIn(min = 58.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) BurnishedGoldBright else WoodOak.copy(alpha = 0.88f))
            .border(1.2.dp, if (selected) WoodDeep else BurnishedGold.copy(alpha = 0.6f), RoundedCornerShape(9.dp))
            .testTag(tag)
            .clickable { onClick() }
            .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = if (selected) InkDark else ParchmentLight, modifier = Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) InkDark else ParchmentCream, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
    }
}

private fun plainEffectHint(templateId: String, isId: Boolean): String {
    val tmpl = GameCatalog.items[templateId] ?: return ""
    return when (tmpl.category) {
        ItemCategory.WEAPON -> {
            val atk = (10f + tmpl.properties.hardness * 14f + tmpl.properties.conductivity * 8f).toInt()
            if (isId) "+$atk Serangan" else "+$atk Attack"
        }
        ItemCategory.ARMOR -> if (isId) "Lindungi tubuh & suhu" else "Defense & warmth"
        ItemCategory.FOOD, ItemCategory.DRINK, ItemCategory.POTION -> {
            val parts = mutableListOf<String>()
            if (tmpl.heal > 0f) parts.add("+${tmpl.heal.toInt()} HP")
            if (tmpl.essenceRestore > 0f) parts.add("+${tmpl.essenceRestore.toInt()} ESS")
            if (tmpl.nutrition > 0f) parts.add("+${tmpl.nutrition.toInt()} ${if (isId) "Kenyang" else "Food"}")
            if (tmpl.hydration > 0f) parts.add("+${tmpl.hydration.toInt()} ${if (isId) "Air" else "Water"}")
            parts.joinToString(" · ").ifEmpty { if (isId) "Habis pakai" else "Consumable" }
        }
        ItemCategory.MATERIAL -> if (isId) "Bahan racik & bangun" else "Crafting material"
        else -> ""
    }
}

@Composable
private fun ClearInventoryPane(vm: TerrafoldViewModel, hud: GameHudState, lang: AppLanguage, isId: Boolean) {
    if (hud.inventory.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = if (isId) "Tas masih kosong — dekati pohon/beri di luar & tekan ikon Tangan." else "Bag empty — gather berries or timber outside.",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
        }
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
        items(hud.inventory, key = { it.templateId + "_" + it.bonusDamage }) { inst ->
            val tmpl = GameCatalog.items[inst.templateId] ?: return@items
            val rarity = ItemRarity.fromTemplateId(inst.templateId)
            val isEq = inst.templateId == hud.equippedWeaponId || inst.templateId == hud.equippedArmorId
            val actionLabel = when (tmpl.category) {
                ItemCategory.WEAPON, ItemCategory.ARMOR -> if (isEq) (if (isId) "LEPAS" else "REMOVE") else (if (isId) "PASANG" else "EQUIP")
                ItemCategory.FOOD, ItemCategory.DRINK, ItemCategory.POTION -> if (isId) "PAKAI" else "USE"
                else -> null
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isEq) Color(0xFFE7F2E2) else ParchmentLight)
                    .border(if (isEq) 1.8.dp else 1.2.dp, if (isEq) VitalGreen else Color(rarity.borderColorArgb), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(WoodWalnut.copy(alpha = 0.14f))
                        .border(1.dp, Color(rarity.borderColorArgb), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    PaintedItemIcon(inst.templateId, size = 32.dp)
                    Text(
                        text = "×${inst.quantity}",
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .background(WoodDeep.copy(alpha = 0.85f), RoundedCornerShape(topStart = 4.dp))
                            .padding(horizontal = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = BurnishedGoldBright
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(GameCatalog.itemName(inst.templateId, lang), style = MaterialTheme.typography.labelMedium, color = InkDark, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (isEq) {
                            Text(if (isId) "DIPAKAI" else "ON", style = MaterialTheme.typography.labelSmall, color = VitalGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(plainEffectHint(inst.templateId, isId), style = MaterialTheme.typography.labelSmall, color = InkMuted, maxLines = 1)
                }
                if (actionLabel != null) {
                    RoyalGoldButton(
                        text = actionLabel,
                        crimson = isEq,
                        modifier = Modifier.testTag("bag_action_${inst.templateId}"),
                        onClick = {
                            if (isEq) {
                                if (tmpl.category == ItemCategory.WEAPON) vm.unequipWeapon() else vm.unequipArmor()
                            } else {
                                vm.useOrEquipItem(inst.templateId)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ClearCraftPane(vm: TerrafoldViewModel, hud: GameHudState, lang: AppLanguage, isId: Boolean) {
    var blendMode by remember { mutableStateOf(false) }
    var matA by remember { mutableStateOf("timber") }
    var matB by remember { mutableStateOf("iron_stone") }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (blendMode) (if (isId) "Campur 2 Bahan Bebas" else "Free 2-Material Blend") else (if (isId) "Pilih Item untuk Diracik" else "Pick an Item to Craft"),
                style = MaterialTheme.typography.labelMedium,
                color = InkDark,
                fontWeight = FontWeight.Bold
            )
            Surface(
                modifier = Modifier.height(48.dp).clickable { blendMode = !blendMode }.padding(vertical = 6.dp),
                shape = RoundedCornerShape(8.dp),
                color = if (blendMode) ArcaneTeal else WoodOak,
                border = BorderStroke(1.2.dp, BurnishedGold)
            ) {
                Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Science, contentDescription = null, tint = ParchmentLight, modifier = Modifier.size(15.dp))
                    Text(if (blendMode) (if (isId) "Daftar Resep" else "Recipes") else (if (isId) "Campur" else "Blend"), style = MaterialTheme.typography.labelSmall, color = ParchmentLight, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (!blendMode) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                items(GameCatalog.recipes, key = { it.id }) { rec ->
                    val canCraft = (!rec.requiresWorkbench || hud.nearWorkbench) &&
                        (!rec.requiresAltar || hud.nearAltar) &&
                        rec.ingredients.all { ing ->
                            hud.inventory.filter { it.templateId == ing.templateId }.sumOf { it.quantity } >= ing.count
                        }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (canCraft) Color(0xFFEAF3E4) else ParchmentLight)
                            .border(1.3.dp, if (canCraft) VitalGreen else ParchmentBorder, RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PaintedItemIcon(rec.resultTemplateId, size = 34.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${GameCatalog.itemName(rec.resultTemplateId, lang)} ×${rec.resultCount}",
                                style = MaterialTheme.typography.labelMedium,
                                color = InkDark,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(plainEffectHint(rec.resultTemplateId, isId), style = MaterialTheme.typography.labelSmall, color = InkMuted, maxLines = 1)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                rec.ingredients.forEach { ing ->
                                    val have = hud.inventory.filter { it.templateId == ing.templateId }.sumOf { it.quantity }
                                    val ok = have >= ing.count
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(if (ok) "✓" else "✗", style = MaterialTheme.typography.labelSmall, color = if (ok) VitalGreen else WaxCrimson, fontWeight = FontWeight.Bold)
                                        Text("${GameCatalog.itemName(ing.templateId, lang).take(8)} $have/${ing.count}", style = MaterialTheme.typography.labelSmall, color = if (ok) VitalGreen else WaxCrimson)
                                    }
                                }
                            }
                        }
                        RoyalGoldButton(
                            text = if (isId) "RACIK" else "CRAFT",
                            enabled = canCraft,
                            modifier = Modifier.testTag("craft_btn_${rec.id}"),
                            onClick = { vm.craftRecipe(rec.id) }
                        )
                    }
                }
            }
        } else {
            val mats = hud.inventory.filter { GameCatalog.items[it.templateId]?.category == ItemCategory.MATERIAL }
            Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MaterialPickerColumn(if (isId) "Bahan Pertama" else "Material A", mats, matA, { matA = it }, lang, Modifier.weight(1f))
                MaterialPickerColumn(if (isId) "Bahan Kedua" else "Material B", mats, matB, { matB = it }, lang, Modifier.weight(1f))
            }
            RoyalGoldButton(
                text = if (isId) "SINTESIS CAMPURAN" else "SYNTHESIZE BLEND",
                onClick = { vm.craftExperiment(matA, matB) },
                modifier = Modifier.fillMaxWidth().testTag("craft_blend_btn")
            )
        }
    }
}

@Composable
private fun MaterialPickerColumn(
    title: String,
    mats: List<com.example.domain.model.ItemInstance>,
    selectedId: String,
    onSelect: (String) -> Unit,
    lang: AppLanguage,
    modifier: Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = InkDark, fontWeight = FontWeight.Bold)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(mats, key = { it.templateId }) { m ->
                val sel = selectedId == m.templateId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (sel) BurnishedGoldBright.copy(alpha = 0.45f) else ParchmentLight)
                        .border(if (sel) 2.dp else 1.dp, if (sel) InkDark else ParchmentBorder, RoundedCornerShape(8.dp))
                        .clickable { onSelect(m.templateId) }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaintedItemIcon(m.templateId, size = 26.dp)
                    Text("${GameCatalog.itemName(m.templateId, lang)} (×${m.quantity})", style = MaterialTheme.typography.labelSmall, color = InkDark, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ClearBuildPane(vm: TerrafoldViewModel, hud: GameHudState, isId: Boolean) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
        items(StructureType.entries, key = { it.id }) { st ->
            val canAfford = st.costMaterials.all { (id, qty) ->
                hud.inventory.filter { it.templateId == id }.sumOf { it.quantity } >= qty
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (canAfford) Color(0xFFEAF3E4) else ParchmentLight)
                    .border(1.2.dp, if (canAfford) VitalGreen else ParchmentBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(st.id.replace('_', ' ').replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelMedium, color = InkDark, fontWeight = FontWeight.Bold)
                    Text(st.costMaterials.entries.joinToString(" · ") { "${it.key.replace('_', ' ')} ×${it.value}" }, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                }
                RoyalGoldButton(
                    text = if (isId) "BANGUN" else "PLACE",
                    enabled = canAfford,
                    onClick = { vm.selectStructure(st) },
                    modifier = Modifier.testTag("build_select_${st.id}")
                )
            }
        }
    }
}

/**
 * Interactive World Atlas:
 * - Tap any glowing Kingdom / Village / Spire / Bandit Fort / Boss Sanctum directly on the map!
 * - Side info card displays type, safety, distance, services, and 2 big buttons:
 *   1) "Tandai Tujuan" (world arrow + minimap beacon)
 *   2) "Fast Travel Aman" (enabled only for discovered friendly hubs!)
 */
@Composable
private fun InteractiveAtlasPane(
    vm: TerrafoldViewModel,
    hud: GameHudState,
    isId: Boolean,
    onClose: () -> Unit
) {
    var mapBmp by remember { mutableStateOf<Bitmap?>(null) }
    var mapSize by remember { mutableStateOf(IntSize.Zero) }
    var selectedSite by remember(hud.kingdomSites) {
        mutableStateOf(
            hud.kingdomSites.firstOrNull { it.type == KingdomType.ROYAL_CITADEL } ?: hud.kingdomSites.firstOrNull()
        )
    }
    val span = 820f
    LaunchedEffect(hud.activeSeed) {
        mapBmp = withContext(Dispatchers.Default) {
            val gen = WorldGenerator(hud.activeSeed)
            val w = 180; val h = 128
            Bitmap.createBitmap(gen.generatePreviewPixels(w, h, 0f, -90f, span), w, h, Bitmap.Config.ARGB_8888)
        }
    }

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        // Left: Tappable Painted Map
        Box(
            modifier = Modifier
                .weight(1.35f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(10.dp))
                .background(ObsidianVoid)
                .border(1.4.dp, BurnishedGold, RoundedCornerShape(10.dp))
                .onSizeChanged { mapSize = it }
                .pointerInput(hud.kingdomSites, mapSize) {
                    detectTapGestures { pos ->
                        if (mapSize.width == 0 || mapSize.height == 0) return@detectTapGestures
                        val nearest = hud.kingdomSites.minByOrNull { site ->
                            val sx = ((site.centerX + span * 0.5f) / span) * mapSize.width
                            val sy = (((site.centerZ + 90f) + span * 0.5f) / span) * mapSize.height
                            val dx = sx - pos.x
                            val dy = sy - pos.y
                            dx * dx + dy * dy
                        }
                        if (nearest != null) {
                            selectedSite = nearest
                        }
                    }
                }
        ) {
            mapBmp?.let { bmp ->
                Image(bitmap = bmp.asImageBitmap(), contentDescription = "Interactive World Atlas", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                fun sx(wx: Float) = ((wx + span * 0.5f) / span) * size.width
                fun sy(wz: Float) = (((wz + 90f) + span * 0.5f) / span) * size.height

                // Dashed route line to active waypoint or selected site
                selectedSite?.let { st ->
                    drawLine(
                        color = Color(0xCC45C6D6),
                        start = Offset(sx(hud.playerX), sy(hud.playerZ)),
                        end = Offset(sx(st.centerX), sy(st.centerZ)),
                        strokeWidth = 3f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                }

                // Site markers
                hud.kingdomSites.forEach { site ->
                    val cx = sx(site.centerX)
                    val cy = sy(site.centerZ)
                    val isSel = selectedSite?.id == site.id
                    val c = when (site.type) {
                        KingdomType.ROYAL_CITADEL -> BurnishedGoldBright
                        KingdomType.WIZARD_SPIRE -> ArcaneTealBright
                        KingdomType.BANDIT_FORT, KingdomType.BOSS_SANCTUM -> WaxCrimsonBright
                        else -> VitalGreen
                    }
                    val rad = if (site.type == KingdomType.ROYAL_CITADEL) 12f else 8f
                    if (isSel) {
                        drawCircle(color = Color.White, radius = rad + 6f, center = Offset(cx, cy))
                    }
                    drawCircle(color = InkDark, radius = rad + 2.5f, center = Offset(cx, cy))
                    drawCircle(color = c, radius = rad, center = Offset(cx, cy))
                }

                // Player arrow dot
                drawCircle(color = Color.White, radius = 7.5f, center = Offset(sx(hud.playerX), sy(hud.playerZ)))
                drawCircle(color = Color(CloakColor.fromId(hud.cloakColorId).colorArgb), radius = 5f, center = Offset(sx(hud.playerX), sy(hud.playerZ)))
            }

            Surface(
                modifier = Modifier.align(Alignment.BottomStart).padding(6.dp),
                shape = RoundedCornerShape(6.dp),
                color = WoodDeep.copy(alpha = 0.88f)
            ) {
                Text(
                    text = if (isId) "Ketuk titik lokasi untuk info & navigasi" else "Tap any marker for info & travel",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = BurnishedGoldBright
                )
            }
        }

        // Right: Interactive Site Detail Card with Track + Safe Fast Travel buttons
        val site = selectedSite
        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(10.dp))
                .background(ParchmentLight)
                .border(1.4.dp, ParchmentBorder, RoundedCornerShape(10.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (site == null) {
                Text(if (isId) "Pilih lokasi pada peta" else "Select a site on the map", color = InkMuted)
            } else {
                val distM = sqrt((site.centerX - hud.playerX) * (site.centerX - hud.playerX) + (site.centerZ - hud.playerZ) * (site.centerZ - hud.playerZ)).toInt()
                val isSafe = site.type == KingdomType.ROYAL_CITADEL || site.type == KingdomType.FRONTIER_VILLAGE || site.type == KingdomType.WIZARD_SPIRE
                val isDiscovered = site.type == KingdomType.ROYAL_CITADEL || site.id in hud.discoveredSiteIds
                val badgeCol = when {
                    site.type == KingdomType.ROYAL_CITADEL -> BurnishedGold
                    isSafe -> VitalGreen
                    else -> WaxCrimson
                }
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(badgeCol))
                        Text(site.name, style = MaterialTheme.typography.titleSmall, color = InkDark, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(6.dp), color = badgeCol.copy(alpha = 0.22f)) {
                            Text(
                                text = when (site.type) {
                                    KingdomType.ROYAL_CITADEL -> if (isId) "Ibu Kota Aman" else "Safe Capital"
                                    KingdomType.PLAYER_KINGDOM -> if (isId) "Kerajaan Pemain" else "Player Kingdom"
                                    KingdomType.FRONTIER_VILLAGE -> if (isId) "Desa Aman" else "Safe Village"
                                    KingdomType.WIZARD_SPIRE -> if (isId) "Menara Aman" else "Safe Spire"
                                    KingdomType.BANDIT_FORT -> if (isId) "Wilayah Bandit" else "Bandit Fort"
                                    KingdomType.BOSS_SANCTUM -> if (isId) "Sarang Bos" else "Boss Sanctum"
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = InkDark,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text("${distM}m", style = MaterialTheme.typography.labelSmall, color = InkMuted, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (isId) "Layanan & Fasilitas:" else "Services:",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkDark,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when (site.type) {
                            KingdomType.ROYAL_CITADEL -> if (isId) "• Tahta Raja & Brankas\n• Pasar & Papan Misi\n• Pandai Besi & Alkimia\n• Kedai (Rekrut Hero)" else "• Throne & Vault\n• Market & Quest Board\n• Forge & Apothecary\n• Tavern (Recruit)"
                            KingdomType.PLAYER_KINGDOM -> if (isId) "• Kerajaan Pribadimu\n• Brankas & Pengawal" else "• Your Founded Realm\n• Vault & Guards"
                            KingdomType.FRONTIER_VILLAGE -> if (isId) "• Penginapan Desa\n• Pedagang Lokal\n• Tukang Besi" else "• Village Inn\n• Local Trader\n• Blacksmith"
                            KingdomType.WIZARD_SPIRE -> if (isId) "• Menara Alkimia\n• Portal Aether" else "• Alchemist Spire\n• Aether Portal"
                            KingdomType.BANDIT_FORT -> if (isId) "• Markas Musuh\n• Peti Rampasan Langka" else "• Hostile Camp\n• Rare Bandit Loot"
                            KingdomType.BOSS_SANCTUM -> if (isId) "• Arena Bos Regional\n• Hadiah Epik" else "• Regional Boss Arena\n• Epic Rewards"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    RoyalGoldButton(
                        text = if (isId) "TANDAI TUJUAN" else "TRACK WAYPOINT",
                        modifier = Modifier.fillMaxWidth().testTag("atlas_track_btn"),
                        onClick = {
                            val tx = site.centerX
                            val tz = if (site.type == KingdomType.ROYAL_CITADEL) site.centerZ + site.radius + 4f else site.centerZ + 6f
                            vm.trackWaypoint(site.name, tx, tz, if (isSafe) 0xFF45C6D6.toInt() else 0xFFE34F4F.toInt())
                            onClose()
                        }
                    )
                    RoyalGoldButton(
                        text = if (!isSafe) (if (isId) "WILAYAH BAHAYA" else "HOSTILE ZONE")
                            else if (!isDiscovered) (if (isId) "BELUM DITEMUKAN" else "UNDISCOVERED")
                            else (if (isId) "FAST TRAVEL" else "FAST TRAVEL"),
                        enabled = isSafe && isDiscovered,
                        crimson = !isSafe,
                        modifier = Modifier.fillMaxWidth().testTag("atlas_travel_btn"),
                        onClick = { vm.fastTravelToSite(site.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ClearQuestsPane(vm: TerrafoldViewModel, hud: GameHudState, isId: Boolean, onClose: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
            items(hud.quests, key = { it.id }) { q ->
                val title = if (isId) q.titleId else q.titleEn
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (q.completed) Color(0xFFE7F2E2) else ParchmentLight)
                        .border(1.2.dp, if (q.completed) VitalGreen else ParchmentBorder, RoundedCornerShape(9.dp))
                        .padding(horizontal = 9.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (q.completed) Icons.Default.Check else Icons.Default.Flag,
                        contentDescription = null,
                        tint = if (q.completed) VitalGreen else BurnishedGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(title, style = MaterialTheme.typography.labelMedium, color = InkDark, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        LinearProgressIndicator(
                            progress = { (q.progress.toFloat() / q.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                            color = if (q.completed) VitalGreen else BurnishedGold,
                            trackColor = WoodWalnut.copy(alpha = 0.22f)
                        )
                    }
                    Text(if (q.completed) "✓" else "${q.progress}/${q.target}", style = MaterialTheme.typography.labelMedium, color = if (q.completed) VitalGreen else WaxCrimson, fontWeight = FontWeight.Bold)
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RoyalGoldButton(
                text = if (isId) "Ulangi Panduan" else "Replay Guide",
                modifier = Modifier.weight(1f),
                onClick = {
                    vm.replayTutorial()
                    onClose()
                }
            )
            if (hud.isCustomWaypoint) {
                RoyalGoldButton(
                    text = if (isId) "Hapus Pin" else "Clear Pin",
                    crimson = true,
                    modifier = Modifier.weight(1f),
                    onClick = { vm.clearCustomWaypoint() }
                )
            }
        }
    }
}

@Composable
private fun ClearSkillsPane(hud: GameHudState, isId: Boolean) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SkillType.entries.forEach { sk ->
            val xp = hud.skillXp[sk.id] ?: 0
            val lvl = 1 + (xp / 100)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(ParchmentLight)
                    .border(1.dp, ParchmentBorder, RoundedCornerShape(9.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(sk.name, modifier = Modifier.width(96.dp), style = MaterialTheme.typography.labelMedium, color = InkDark, fontWeight = FontWeight.Bold, maxLines = 1)
                LinearProgressIndicator(
                    progress = { (xp % 100) / 100f },
                    modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = ArcaneTeal,
                    trackColor = WoodWalnut.copy(alpha = 0.22f)
                )
                Text("Lv.$lvl", style = MaterialTheme.typography.labelMedium, color = WaxCrimson, fontWeight = FontWeight.Bold)
            }
        }
        hud.currentRegion?.let { reg ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(WoodWalnut.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("${if (isId) "Suhu" else "Temp"} ${"%.0f".format(reg.temperatureC)}°C", style = MaterialTheme.typography.labelSmall, color = InkDark)
                Text("Flora ${(reg.floraBiomass).toInt()}%", style = MaterialTheme.typography.labelSmall, color = VitalGreen)
                Text("Anom ${(reg.anomalyIntensity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = ArcaneTeal)
            }
        }
    }
}
