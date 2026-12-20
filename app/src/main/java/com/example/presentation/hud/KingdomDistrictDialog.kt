package com.example.presentation.hud

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.catalog.GameCatalog
import com.example.domain.model.DistrictType
import com.example.domain.model.ItemCategory
import com.example.domain.model.KingdomDistrictSpot
import com.example.domain.model.KingdomType
import com.example.localization.AppLanguage
import com.example.localization.LocalizedStrings
import com.example.runtime.GameHudState
import com.example.runtime.InGameTab
import com.example.runtime.TerrafoldViewModel
import com.example.ui.theme.ArcaneTeal
import com.example.ui.theme.ArcaneTealBright
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.BurnishedGoldBright
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.ParchmentAged
import com.example.ui.theme.ParchmentBorder
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.VitalGreen
import com.example.ui.theme.WaxCrimson
import com.example.ui.theme.WoodDeep
import com.example.ui.theme.WoodOak
import com.example.ui.theme.WoodWalnut

@Composable
fun KingdomDistrictDialog(
    vm: TerrafoldViewModel,
    hud: GameHudState,
    spot: KingdomDistrictSpot,
    language: AppLanguage,
    strings: LocalizedStrings,
    onClose: () -> Unit
) {
    val isId = language == AppLanguage.ID
    val site = remember(spot.siteId, hud.kingdomSites) {
        hud.kingdomSites.firstOrNull { it.id == spot.siteId }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA0D0805))
            .clickable(enabled = true) {}
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        WoodGoldFrame(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .heightIn(max = 312.dp)
                .fillMaxHeight(),
            cornerRadius = 15.dp,
            borderWidth = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Left NPC Portrait & Royal Plaque Column
                Column(
                    modifier = Modifier
                        .width(152.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(WoodDeep.copy(alpha = 0.88f))
                        .border(1.dp, BurnishedGold.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        PortraitMedallion(
                            portraitId = spot.district.portraitId,
                            contentDescription = spot.npcName,
                            size = 62.dp,
                            borderColor = when (spot.district) {
                                DistrictType.DUNGEON_GATE -> WaxCrimson
                                DistrictType.WAYSTONE_PORTAL -> ArcaneTealBright
                                else -> BurnishedGoldBright
                            }
                        )
                        Text(
                            text = spot.district.label(language),
                            style = MaterialTheme.typography.titleSmall,
                            color = BurnishedGoldBright,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = spot.npcName,
                            style = MaterialTheme.typography.bodySmall,
                            color = ParchmentCream
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = WoodOak,
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = spot.siteName,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = ParchmentLight,
                                maxLines = 1
                            )
                        }
                        WaxSealBadge(
                            label = when (spot.district) {
                                DistrictType.DUNGEON_GATE -> "BOSS"
                                DistrictType.WAYSTONE_PORTAL -> "PORTAL"
                                DistrictType.THRONE_HALL -> "ROYAL"
                                else -> "GUILD"
                            },
                            size = 42.dp
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = WoodWalnut,
                            border = BorderStroke(1.dp, BurnishedGold)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(if (isId) "Emas" else "Gold", style = MaterialTheme.typography.labelSmall, color = ParchmentAged)
                                Text("${hud.coins}g", style = MaterialTheme.typography.titleSmall, color = BurnishedGoldBright, fontWeight = FontWeight.Bold)
                            }
                        }
                        RoyalGoldButton(
                            text = if (isId) "Tutup" else "Close",
                            onClick = onClose,
                            modifier = Modifier.fillMaxWidth().testTag("district_close_btn")
                        )
                    }
                }

                // Right Interactive Parchment Ledger
                ParchmentPanel(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    cornerRadius = 12.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                ParchmentSectionHeader(
                                    title = spot.district.label(language),
                                    subtitle = "${spot.siteName} · ${spot.npcName}"
                                )
                            }
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = strings.cancel, tint = InkDark)
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            when (spot.district) {
                                DistrictType.WAYSTONE_PORTAL -> WaystonePortalContent(vm, hud, spot, isId)
                                DistrictType.THRONE_HALL -> ThroneHallContent(vm, hud, isId)
                                DistrictType.GRAND_MARKET -> GrandMarketContent(vm, hud, spot, language, strings, isId)
                                DistrictType.BLACKSMITH_FORGE -> BlacksmithContent(vm, hud, language, isId)
                                DistrictType.APOTHECARY -> ApothecaryContent(vm, hud, isId, onClose)
                                DistrictType.TAVERN_INN -> TavernContent(vm, hud, isId)
                                DistrictType.QUEST_BOARD -> QuestBoardContent(hud, language, strings, isId)
                                DistrictType.ROYAL_VAULT -> RoyalVaultContent(vm, hud, language, isId)
                                DistrictType.DUNGEON_GATE -> DungeonGateContent(vm, hud, spot, site?.bossSpeciesId, site?.bossTitle, isId)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThroneHallContent(vm: TerrafoldViewModel, hud: GameHudState, isId: Boolean) {
    var charterName by remember(hud.activeWorldName) {
        mutableStateOf(hud.playerKingdomName.ifEmpty { if (isId) "Kerajaan Baru" else "New Realm" })
    }
    val settlement = hud.settlements.firstOrNull { it.id == "aethel_citadel" } ?: hud.settlements.firstOrNull()

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ParchmentCard {
            Text(
                text = if (isId)
                    "\"Pengembara, bukti keberanian dan emas membuka gerbang kebangsawanan. Raih Piagam Kerajaan atau taklukkan ketiga Penguasa Dungeon!\""
                else
                    "\"Traveler, courage and gold open the gates of nobility. Claim a Royal Charter or vanquish all three Sanctum Sovereigns!\"",
                style = MaterialTheme.typography.bodyMedium,
                color = InkDark
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("${if (isId) "Reputasi" else "Reputation"}: ${settlement?.reputation?.toInt() ?: 0}", style = MaterialTheme.typography.labelMedium, color = WaxCrimson, fontWeight = FontWeight.Bold)
                Text("${if (isId) "Bos Takluk" else "Bosses Slain"}: ${hud.defeatedBossIds.size}/3", style = MaterialTheme.typography.labelMedium, color = ArcaneTeal, fontWeight = FontWeight.Bold)
            }
        }

        if (hud.hasRoyalCharter) {
            ParchmentCard(borderColor = BurnishedGold) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PaintedItemIcon("royal_charter", size = 44.dp)
                    Column {
                        Text(
                            text = if (isId) "Piagam Kerajaan Aktif" else "Royal Charter Granted",
                            style = MaterialTheme.typography.titleSmall,
                            color = WaxCrimson,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = hud.playerKingdomName.ifEmpty { "Aethelgard Vassal" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkDark
                        )
                    }
                }
            }
        } else {
            ParchmentCard {
                Text(
                    text = if (isId) "Klaim Piagam Kerajaan (180g)" else "Claim Royal Charter (180g)",
                    style = MaterialTheme.typography.titleSmall,
                    color = InkDark,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = charterName,
                    onValueChange = { charterName = it.take(28) },
                    label = { Text(if (isId) "Nama Kerajaan Anda" else "Your Kingdom Name", color = InkMuted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = InkDark,
                        unfocusedTextColor = InkDark,
                        focusedBorderColor = WaxCrimson,
                        unfocusedBorderColor = ParchmentBorder
                    )
                )
                RoyalGoldButton(
                    text = if (isId) "Beli Piagam — 180g" else "Seal Royal Charter — 180g",
                    enabled = hud.coins >= 180,
                    onClick = { vm.claimRoyalCharter(180, charterName) },
                    modifier = Modifier.fillMaxWidth().testTag("throne_charter_btn")
                )
            }
        }
    }
}

@Composable
private fun GrandMarketContent(
    vm: TerrafoldViewModel,
    hud: GameHudState,
    spot: KingdomDistrictSpot,
    lang: AppLanguage,
    strings: LocalizedStrings,
    isId: Boolean
) {
    val s = hud.settlements.firstOrNull { it.id == spot.settlementId } ?: hud.settlements.firstOrNull()
    if (s == null) {
        Text(if (isId) "Belum ada barang dagangan." else "No goods available.", color = InkMuted)
        return
    }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${s.name} · [${s.marketEventTag.uppercase()}]", style = MaterialTheme.typography.labelMedium, color = WaxCrimson, fontWeight = FontWeight.Bold)
            Text("${strings.reputationLabel}: ${s.reputation.toInt()}", style = MaterialTheme.typography.labelMedium, color = InkMuted)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            items(s.commodities) { c ->
                val owned = hud.inventory.filter { it.templateId == c.templateId }.sumOf { it.quantity }
                ParchmentCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PaintedItemIcon(c.templateId, size = 40.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(GameCatalog.itemName(c.templateId, lang), style = MaterialTheme.typography.titleSmall, color = InkDark, fontWeight = FontWeight.Bold)
                            Text("${strings.stockLabel}: ${c.stock} · ${if (isId) "Milik" else "Owned"}: $owned", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                        }
                        RoyalGoldButton(
                            text = "${strings.sellAction} +${c.currentSellPrice}g",
                            enabled = owned > 0,
                            onClick = { vm.sellCommodity(s.id, c.templateId) },
                            crimson = true
                        )
                        RoyalGoldButton(
                            text = "${strings.buyAction} ${c.currentBuyPrice}g",
                            enabled = c.stock > 0 && hud.coins >= c.currentBuyPrice,
                            onClick = { vm.buyCommodity(s.id, c.templateId) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BlacksmithContent(vm: TerrafoldViewModel, hud: GameHudState, lang: AppLanguage, isId: Boolean) {
    val weaponItem = hud.inventory.firstOrNull { it.templateId == hud.equippedWeaponId }
        ?: hud.inventory.firstOrNull { GameCatalog.items[it.templateId]?.category == ItemCategory.WEAPON }
    val oreCount = hud.inventory.filter { it.templateId == "iron_ore" }.sumOf { it.quantity }
    val hasStoneAxe = hud.inventory.any { it.templateId == "stone_axe" }
    val hasStonePick = hud.inventory.any { it.templateId == "stone_pickaxe" }
    val hasIronAxe = hud.inventory.any { it.templateId == "iron_axe" }
    val hasIronPick = hud.inventory.any { it.templateId == "iron_pickaxe" }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ParchmentCard(borderColor = BurnishedGold) {
            Text(
                text = if (isId) "Beli Perkakas Kerja (Wajib untuk Pohon & Batu)" else "Buy Gathering Tools (Required for Trees & Ore)",
                style = MaterialTheme.typography.titleSmall,
                color = InkDark,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (isId) "Pohon butuh Kapak · Batu/Bijih butuh Beliung." else "Trees need an Axe · Boulders/Ore need a Pickaxe.",
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted
            )
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoyalGoldButton(
                    text = if (hasStoneAxe) (if (isId) "Kapak Batu ✓" else "Stone Axe ✓") else (if (isId) "Kapak Batu · 20g" else "Stone Axe · 20g"),
                    enabled = !hasStoneAxe && hud.coins >= 20,
                    onClick = { vm.buyTool("stone_axe", 20) },
                    modifier = Modifier.weight(1f).testTag("buy_stone_axe_btn")
                )
                RoyalGoldButton(
                    text = if (hasStonePick) (if (isId) "Beliung Batu ✓" else "Stone Pick ✓") else (if (isId) "Beliung Batu · 20g" else "Stone Pick · 20g"),
                    enabled = !hasStonePick && hud.coins >= 20,
                    onClick = { vm.buyTool("stone_pickaxe", 20) },
                    modifier = Modifier.weight(1f).testTag("buy_stone_pick_btn"),
                    crimson = true
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoyalGoldButton(
                    text = if (hasIronAxe) (if (isId) "Kapak Besi ✓" else "Iron Axe ✓") else (if (isId) "Kapak Besi · 52g" else "Iron Axe · 52g"),
                    enabled = !hasIronAxe && hud.coins >= 52,
                    onClick = { vm.buyTool("iron_axe", 52) },
                    modifier = Modifier.weight(1f).testTag("buy_iron_axe_btn")
                )
                RoyalGoldButton(
                    text = if (hasIronPick) (if (isId) "Beliung Besi ✓" else "Iron Pick ✓") else (if (isId) "Beliung Besi · 54g" else "Iron Pick · 54g"),
                    enabled = !hasIronPick && hud.coins >= 54,
                    onClick = { vm.buyTool("iron_pickaxe", 54) },
                    modifier = Modifier.weight(1f).testTag("buy_iron_pick_btn"),
                    crimson = true
                )
            }
        }

        ParchmentCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PaintedItemIcon(weaponItem?.templateId ?: "stone_blade", size = 50.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = weaponItem?.let { GameCatalog.itemName(it.templateId, lang) } ?: (if (isId) "Belum ada senjata" else "No weapon equipped"),
                        style = MaterialTheme.typography.titleSmall,
                        color = InkDark,
                        fontWeight = FontWeight.Bold
                    )
                    if (weaponItem != null) {
                        Text(
                            text = "+${weaponItem.bonusDamage.toInt()} DMG · ${if (isId) "Ketahanan" else "Durability"} ${weaponItem.durability.toInt()}/${weaponItem.maxDurability.toInt()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                    Text("${if (isId) "Bijih Besi dimiliki" else "Iron Ore owned"}: $oreCount", style = MaterialTheme.typography.labelSmall, color = WaxCrimson, fontWeight = FontWeight.Bold)
                }
            }
        }
        RoyalGoldButton(
            text = if (isId) "Tempa Senjata (+6 DMG) — 45g & 1 Bijih" else "Forge Upgrade (+6 DMG) — 45g & 1 Ore",
            enabled = weaponItem != null && hud.coins >= 45 && oreCount >= 1,
            onClick = { vm.forgeUpgradeWeapon() },
            modifier = Modifier.fillMaxWidth().testTag("forge_upgrade_btn")
        )
        RoyalGoldButton(
            text = if (isId) "Perbaiki Semua Perlengkapan — 20g" else "Repair All Gear — 20g",
            enabled = hud.coins >= 20,
            onClick = { vm.forgeRepairAll() },
            modifier = Modifier.fillMaxWidth().testTag("forge_repair_btn"),
            crimson = true
        )
    }
}

@Composable
private fun ApothecaryContent(vm: TerrafoldViewModel, hud: GameHudState, isId: Boolean, onClose: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ParchmentCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PaintedItemIcon("healing_tonic", size = 48.dp)
                Column {
                    Text(
                        text = if (isId) "Pemulihan & Pemurnian" else "Healing & Purification",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkDark,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "HP ${hud.health.toInt()}/${hud.maxHealth.toInt()} · Essence ${hud.essence.toInt()}/${hud.maxEssence.toInt()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                    if (hud.statusEffects.isNotEmpty()) {
                        Text(hud.statusEffects.joinToString(", "), style = MaterialTheme.typography.labelSmall, color = WaxCrimson)
                    }
                }
            }
        }
        RoyalGoldButton(
            text = if (isId) "Pulihkan HP, Essence & Kutukan — 22g" else "Purify & Full Restore — 22g",
            enabled = hud.coins >= 22,
            onClick = { vm.apothecaryHealCure() },
            modifier = Modifier.fillMaxWidth().testTag("apoth_heal_btn")
        )
        RoyalGoldButton(
            text = if (isId) "Buka Meja Alkimia & Racik" else "Open Alchemy Workbench",
            onClick = {
                onClose()
                vm.openTab(InGameTab.CRAFT)
            },
            modifier = Modifier.fillMaxWidth(),
            crimson = true
        )
    }
}

@Composable
private fun TavernContent(vm: TerrafoldViewModel, hud: GameHudState, isId: Boolean) {
    val questBoardSpot = remember(hud.kingdomSites) {
        hud.kingdomSites.flatMap { it.districts }.firstOrNull { it.district == DistrictType.QUEST_BOARD }
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ParchmentCard(borderColor = BurnishedGold) {
            Text(
                text = if (isId) "Fungsi Tavern & Guild" else "Tavern & Guild Purpose",
                style = MaterialTheme.typography.titleSmall,
                color = WaxCrimson,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (isId) "1. Istirahat pulih 100%  ·  2. Rekrut pengawal AI  ·  3. Cek misi kerajaan" else "1. Full Hearth Rest  ·  2. Recruit AI Allies  ·  3. Open Quest Board",
                style = MaterialTheme.typography.bodySmall,
                color = InkDark
            )
            if (questBoardSpot != null) {
                Spacer(Modifier.height(6.dp))
                RoyalGoldButton(
                    text = if (isId) "Lihat Papan Misi Guild" else "Open Guild Quest Board",
                    onClick = { vm.openActiveDistrict(questBoardSpot) },
                    modifier = Modifier.fillMaxWidth().testTag("tavern_quest_board_btn"),
                    crimson = true
                )
            }
        }

        ParchmentCard {
            Text(
                text = if (isId) "Istirahat Hangat Hingga Fajar" else "Warm Hearth Rest Until Dawn",
                style = MaterialTheme.typography.titleSmall,
                color = InkDark,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (isId) "Pulihkan 100% HP, Stamina, Lapar, Haus, Essence & semua Pengawal." else "Restore 100% HP, Stamina, Hunger, Thirst, Essence & Companions.",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
            Spacer(Modifier.height(6.dp))
            RoyalGoldButton(
                text = if (isId) "Menginap di Kedai — 15g" else "Rest at Inn — 15g",
                enabled = hud.coins >= 15,
                onClick = { vm.restAtTavern() },
                modifier = Modifier.fillMaxWidth().testTag("tavern_rest_btn")
            )
        }

        ParchmentCard {
            Text(
                text = if (isId) "Rekrut Pengawal AI (${hud.companions.size}/3)" else "Recruit AI Companions (${hud.companions.size}/3)",
                style = MaterialTheme.typography.titleSmall,
                color = InkDark,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoyalGoldButton(
                    text = if (isId) "Ksatria Aldor · 75g" else "Knight Aldor · 75g",
                    enabled = hud.companions.size < 3 && hud.coins >= 75,
                    onClick = { vm.recruitCompanion("Aldor", "guard", 75) },
                    modifier = Modifier.weight(1f).testTag("recruit_guard_btn")
                )
                RoyalGoldButton(
                    text = if (isId) "Sera Ranger · 90g" else "Sera Ranger · 90g",
                    enabled = hud.companions.size < 3 && hud.coins >= 90,
                    onClick = { vm.recruitCompanion("Sera", "ranger", 90) },
                    modifier = Modifier.weight(1f).testTag("recruit_ranger_btn"),
                    crimson = true
                )
            }
            if (hud.companions.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                hud.companions.forEach { c ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = WaxCrimson, modifier = Modifier.size(16.dp))
                            Text("${c.name} (${c.role.uppercase()})", style = MaterialTheme.typography.bodySmall, color = InkDark, fontWeight = FontWeight.SemiBold)
                        }
                        Text("HP ${c.hp.toInt()}/${c.maxHp.toInt()} · DMG ${c.damage.toInt()}", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestBoardContent(hud: GameHudState, lang: AppLanguage, strings: LocalizedStrings, isId: Boolean) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
        items(hud.quests) { q ->
            val title = if (isId) q.titleId else q.titleEn
            ParchmentCard(borderColor = if (q.completed) VitalGreen else ParchmentBorder) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = InkDark, fontWeight = FontWeight.Bold)
                    Text(
                        if (q.completed) strings.questCompleted else "${q.progress}/${q.target}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (q.completed) VitalGreen else WaxCrimson,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { (q.progress.toFloat() / q.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = if (q.completed) VitalGreen else BurnishedGold,
                    trackColor = WoodWalnut.copy(alpha = 0.25f)
                )
                Spacer(Modifier.height(2.dp))
                Text("${if (isId) "Hadiah" else "Reward"}: +${q.rewardCoins}g · +${q.rewardXp} XP", style = MaterialTheme.typography.labelSmall, color = InkMuted)
            }
        }
    }
}

@Composable
private fun RoyalVaultContent(vm: TerrafoldViewModel, hud: GameHudState, lang: AppLanguage, isId: Boolean) {
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(if (isId) "Tas Anda (Simpan)" else "Your Bag (Deposit)", style = MaterialTheme.typography.labelMedium, color = WaxCrimson, fontWeight = FontWeight.Bold)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f)) {
                items(hud.inventory) { it ->
                    ParchmentCard {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                PaintedItemIcon(it.templateId, size = 32.dp)
                                Text("${GameCatalog.itemName(it.templateId, lang)} ×${it.quantity}", style = MaterialTheme.typography.bodySmall, color = InkDark, maxLines = 1)
                            }
                            RoyalGoldButton(text = "→", onClick = { vm.depositToRoyalVault(it.templateId) })
                        }
                    }
                }
            }
        }
        Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(if (isId) "Brankas AES-256 (Ambil)" else "AES-256 Vault (Withdraw)", style = MaterialTheme.typography.labelMedium, color = ArcaneTeal, fontWeight = FontWeight.Bold)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f)) {
                items(hud.storageChestItems) { it ->
                    ParchmentCard {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                PaintedItemIcon(it.templateId, size = 32.dp)
                                Text("${GameCatalog.itemName(it.templateId, lang)} ×${it.quantity}", style = MaterialTheme.typography.bodySmall, color = InkDark, maxLines = 1)
                            }
                            RoyalGoldButton(text = "←", onClick = { vm.withdrawFromRoyalVault(it.templateId) }, crimson = true)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DungeonGateContent(
    vm: TerrafoldViewModel,
    hud: GameHudState,
    spot: KingdomDistrictSpot,
    bossSpeciesId: String?,
    bossTitle: String?,
    isId: Boolean
) {
    val slain = bossSpeciesId != null && bossSpeciesId in hud.defeatedBossIds
    val title = bossTitle ?: spot.npcName

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ParchmentCard(borderColor = if (slain) VitalGreen else WaxCrimson) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = if (slain) VitalGreen else WaxCrimson,
                    modifier = Modifier.size(32.dp)
                )
                Text(title, style = MaterialTheme.typography.headlineSmall, color = InkDark, fontWeight = FontWeight.Bold)
                Text(
                    text = if (slain) {
                        if (isId) "Penguasa Suaka ini telah ditaklukkan. Tanah kembali damai." else "This Sanctum Sovereign has been vanquished."
                    } else {
                        if (isId) "Tantang Bos Legendaris untuk hadiah +220g, Relik Piagam, dan kemajuan Misi Kerajaan!" else "Challenge this Legendary Boss for +220g, Royal Charter Relic & Quest progress!"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted
                )
            }
        }

        if (!slain && bossSpeciesId != null) {
            RoyalGoldButton(
                text = if (isId) "⚔ Tantang $title" else "⚔ Challenge $title",
                onClick = { vm.challengeSanctumBoss(spot) },
                crimson = true,
                modifier = Modifier.fillMaxWidth().testTag("boss_challenge_btn")
            )
        } else if (bossSpeciesId == null) {
            Text(
                text = if (isId) "Portal ini menghubungkan arus Aether ke menara sihir." else "This rift channels Aether currents across the realm.",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
        }
    }
}

@Composable
private fun WaystonePortalContent(
    vm: TerrafoldViewModel,
    hud: GameHudState,
    spot: KingdomDistrictSpot,
    isId: Boolean
) {
    val safeHubs = remember(hud.kingdomSites) {
        hud.kingdomSites.filter {
            it.type == KingdomType.ROYAL_CITADEL ||
                it.type == KingdomType.FRONTIER_VILLAGE ||
                it.type == KingdomType.WIZARD_SPIRE
        }
    }
    val bossSanctums = remember(hud.kingdomSites) {
        hud.kingdomSites.filter { it.type == KingdomType.BOSS_SANCTUM }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            ParchmentCard(borderColor = ArcaneTeal) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ArcaneTeal, modifier = Modifier.size(22.dp))
                    Text(
                        text = if (isId)
                            "Pilih tujuan teleportasi instan ke Kota Aman atau 3 Dungeon Bos."
                        else
                            "Choose a destination to teleport instantly to Safe Hubs or 3 Boss Sanctums.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkDark
                    )
                }
            }
        }

        item {
            Text(
                text = if (isId) "KOTA & WILAYAH AMAN" else "SAFE HUBS & VILLAGES",
                style = MaterialTheme.typography.labelMedium,
                color = ArcaneTeal,
                fontWeight = FontWeight.Bold
            )
        }
        items(safeHubs, key = { it.id }) { site ->
            val here = site.id == spot.siteId
            val typeDesc = when (site.type) {
                KingdomType.ROYAL_CITADEL -> if (isId) "Ibukota · Istana, Pasar, Pandai Besi, Tavern" else "Capital · Keep, Market, Forge, Tavern"
                KingdomType.WIZARD_SPIRE -> if (isId) "Menara Sihir · Alkimia & Riset Aether" else "Wizard Spire · Alchemy & Arcane"
                else -> if (isId) "Desa · Penginapan, Pasar & Pandai Besi" else "Village · Inn, Market & Forge"
            }
            ParchmentCard(borderColor = if (here) VitalGreen else ParchmentBorder) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(site.name, style = MaterialTheme.typography.titleSmall, color = InkDark, fontWeight = FontWeight.Bold)
                        Text(typeDesc, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                    }
                    RoyalGoldButton(
                        text = if (here) (if (isId) "Di Sini" else "Here") else "TELEPORT",
                        enabled = !here,
                        onClick = { vm.teleportViaWaystone(site.id) },
                        modifier = Modifier.testTag("portal_tp_${site.id}")
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (isId) "DUNGEON & SUAKA BOS (${hud.defeatedBossIds.size}/3)" else "BOSS DUNGEON SANCTUMS (${hud.defeatedBossIds.size}/3)",
                style = MaterialTheme.typography.labelMedium,
                color = WaxCrimson,
                fontWeight = FontWeight.Bold
            )
        }
        items(bossSanctums, key = { it.id }) { site ->
            val here = site.id == spot.siteId
            val slain = site.bossSpeciesId != null && site.bossSpeciesId in hud.defeatedBossIds
            val statusText = if (slain) {
                if (isId) "TERKALAHKAN" else "DEFEATED"
            } else {
                if (isId) "SIAP DITANTANG" else "READY"
            }
            ParchmentCard(borderColor = if (slain) VitalGreen else WaxCrimson) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(site.name, style = MaterialTheme.typography.titleSmall, color = InkDark, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(site.bossTitle ?: "Boss", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (slain) VitalGreen.copy(alpha = 0.2f) else WaxCrimson.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, if (slain) VitalGreen else WaxCrimson)
                            ) {
                                Text(
                                    text = statusText,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (slain) VitalGreen else WaxCrimson,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    RoyalGoldButton(
                        text = if (here) (if (isId) "Di Sini" else "Here") else "TELEPORT",
                        enabled = !here,
                        crimson = !slain,
                        onClick = { vm.teleportViaWaystone(site.id) },
                        modifier = Modifier.testTag("portal_tp_${site.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun ParchmentCard(
    borderColor: Color = ParchmentBorder,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = ParchmentLight.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(10.dp), content = content)
    }
}
