package com.example.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.CloakColor
import com.example.domain.model.HeroClass
import com.example.localization.AppLanguage
import com.example.presentation.hud.AnimatedHeroSprite
import com.example.presentation.hud.PaintedItemIcon
import com.example.presentation.hud.ParchmentPanel
import com.example.presentation.hud.PortraitMedallion
import com.example.presentation.hud.RoyalGoldButton
import com.example.presentation.hud.WoodGoldFrame
import com.example.ui.theme.ArcaneTeal
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.BurnishedGoldBright
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ParchmentBorder
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.VitalGreen
import com.example.ui.theme.WaxCrimson
import com.example.ui.theme.WoodDeep
import com.example.ui.theme.WoodOak
import com.example.ui.theme.WoodWalnut

@Composable
fun CharacterCreatorScreen(
    language: AppLanguage,
    onStartAdventure: (heroName: String, heroClass: HeroClass, cloakColor: CloakColor) -> Unit,
    onBack: () -> Unit
) {
    val isId = language == AppLanguage.ID
    var heroName by remember { mutableStateOf(if (isId) "Pengembara" else "Traveler") }
    var selectedClass by remember { mutableStateOf(HeroClass.RANGER) }
    var selectedCloak by remember { mutableStateOf(CloakColor.EMERALD) }
    val cloakTint = Color(selectedCloak.colorArgb)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(WoodDeep, ObsidianVoid)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        WoodGoldFrame(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp),
            cornerRadius = 18.dp,
            borderWidth = 2.4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left Live Hero Preview Card
                Column(
                    modifier = Modifier
                        .width(198.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .background(WoodDeep.copy(alpha = 0.88f))
                        .border(1.2.dp, BurnishedGold.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isId) "Penciptaan Hero" else "Character Creator",
                            style = MaterialTheme.typography.titleSmall,
                            color = BurnishedGoldBright,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .background(WoodOak.copy(alpha = 0.72f))
                                .border(2.2.dp, cloakTint, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedHeroSprite(
                                heroClassId = selectedClass.id,
                                animateWalk = true,
                                size = 82.dp
                            )
                        }
                        Text(
                            text = heroName.ifBlank { if (isId) "Pengembara" else "Traveler" },
                            style = MaterialTheme.typography.titleMedium,
                            color = ParchmentLight,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = WoodOak,
                            border = BorderStroke(1.dp, cloakTint)
                        ) {
                            Text(
                                text = "${selectedClass.title(language)} · ${selectedCloak.label(language)}",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = ParchmentCream,
                                maxLines = 1
                            )
                        }
                    }

                    // Compact Stat Preview
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        StatPreviewLine("HP", selectedClass.baseHp.toInt().toString(), WaxCrimson)
                        StatPreviewLine("STM", selectedClass.baseStamina.toInt().toString(), VitalGreen)
                        StatPreviewLine("ESS", selectedClass.baseEssence.toInt().toString(), ArcaneTeal)
                        StatPreviewLine(if (isId) "Koin" else "Gold", "${selectedClass.starterCoins}g", BurnishedGoldBright)
                    }
                }

                // Right Parchment Form
                ParchmentPanel(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    cornerRadius = 12.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = InkDark)
                                }
                                OutlinedTextField(
                                    value = heroName,
                                    onValueChange = { heroName = it.take(18) },
                                    label = { Text(if (isId) "Nama Hero" else "Hero Name", color = InkMuted) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("char_name_input"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = InkDark,
                                        unfocusedTextColor = InkDark,
                                        focusedBorderColor = WaxCrimson,
                                        unfocusedBorderColor = ParchmentBorder
                                    )
                                )
                            }

                            // 3 Class Cards
                            Text(if (isId) "Pilih Kelas" else "Choose Class", style = MaterialTheme.typography.labelMedium, color = InkDark, fontWeight = FontWeight.Bold)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                HeroClass.entries.forEach { hc ->
                                    val selected = hc == selectedClass
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("class_${hc.id}")
                                            .clickable { selectedClass = hc },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) WoodOak else ParchmentLight,
                                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) BurnishedGoldBright else ParchmentBorder)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = hc.title(language),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) BurnishedGoldBright else InkDark,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = hc.desc(language),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) ParchmentCream else InkMuted,
                                                maxLines = 2
                                            )
                                        }
                                    }
                                }
                            }

                            // 4 Cloak Colors
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(if (isId) "Warna Jubah:" else "Cloak:", style = MaterialTheme.typography.labelMedium, color = InkDark, fontWeight = FontWeight.Bold)
                                CloakColor.entries.forEach { cc ->
                                    val sel = cc == selectedCloak
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("cloak_${cc.id}")
                                            .clickable { selectedCloak = cc },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color(cc.colorArgb))
                                                .border(if (sel) 3.dp else 1.5.dp, if (sel) InkDark else WoodWalnut.copy(alpha = 0.5f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (sel) Icon(Icons.Default.Check, contentDescription = cc.label(language), tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }

                            // Humble Starter Pack Preview (unequipped in bag!)
                            Text(
                                text = if (isId) "Starter Pack Awal (di dalam tas, belum dipakai)" else "Starter Pack (in bag, unequipped)",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                listOf(
                                    selectedClass.starterWeaponId to "×1",
                                    "traveler_cloak" to "×1",
                                    "wild_berry" to "×3",
                                    "spring_water" to "×2",
                                    "timber" to "×3",
                                    "iron_stone" to "×2"
                                ).forEach { (id, qty) ->
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(ParchmentLight)
                                            .border(1.dp, ParchmentBorder, RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        PaintedItemIcon(id, size = 28.dp)
                                        Text(
                                            text = qty,
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .background(WoodDeep.copy(alpha = 0.85f), RoundedCornerShape(topStart = 4.dp))
                                                .padding(horizontal = 3.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BurnishedGoldBright
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        RoyalGoldButton(
                            text = if (isId) "Mulai Petualangan" else "Begin Adventure",
                            onClick = { onStartAdventure(heroName, selectedClass, selectedCloak) },
                            modifier = Modifier.fillMaxWidth().testTag("char_creator_start_btn")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPreviewLine(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(WoodOak.copy(alpha = 0.6f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = ParchmentCream)
        Text(value, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
    }
}
