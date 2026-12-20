package com.example.presentation.hud

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.CloakColor
import com.example.domain.model.DistrictType
import com.example.domain.model.KingdomType
import com.example.runtime.GameHudState
import com.example.ui.theme.ArcaneTealBright
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.BurnishedGoldBright
import com.example.ui.theme.InkDark
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.VitalGreen
import com.example.ui.theme.WaxCrimsonBright
import com.example.ui.theme.WoodDeep
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Top-Right Live Tactical Minimap: shows Aethelgard walls/4 gates, district icons,
 * nearby friendly NPCs, hostile creatures, active waypoint marker (edge-clamped),
 * and hero heading arrow. Tapping opens the Interactive Atlas!
 */
@Composable
fun LiveMinimapWidget(
    hud: GameHudState,
    onOpenAtlas: () -> Unit,
    modifier: Modifier = Modifier
) {
    val radarRadiusM = 115f
    val cloakCol = Color(CloakColor.fromId(hud.cloakColorId).colorArgb)

    Box(
        modifier = modifier
            .size(92.dp)
            .shadow(6.dp, CircleShape)
            .clip(CircleShape)
            .background(Color(0xE81C261A))
            .border(2.2.dp, BurnishedGoldBright, CircleShape)
            .testTag("hud_minimap_btn")
            .clickable { onOpenAtlas() }
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension / 2f
            val scale = r / radarRadiusM

            fun mx(wx: Float) = cx + (wx - hud.playerX) * scale
            fun mz(wz: Float) = cy + (wz - hud.playerZ) * scale

            // Soft concentric radar grid rings
            drawCircle(color = Color(0x28F3CE74), radius = r * 0.5f, center = Offset(cx, cy), style = Stroke(1f))
            drawCircle(color = Color(0x3542C77A), radius = r * 0.92f, center = Offset(cx, cy), style = Stroke(1.2f))

            // Draw Kingdom walls, roads & districts
            hud.kingdomSites.forEach { site ->
                val sx = mx(site.centerX)
                val sz = mz(site.centerZ)
                if (site.type == KingdomType.ROYAL_CITADEL) {
                    val hw = site.radius * scale
                    // Stone cobblestone cross avenues
                    drawLine(Color(0x66C7B38C), Offset(sx, sz - hw), Offset(sx, sz + hw), strokeWidth = 3f)
                    drawLine(Color(0x66C7B38C), Offset(sx - hw, sz), Offset(sx + hw, sz), strokeWidth = 3f)
                    // Wall outline boxes (leaving subtle gate gaps!)
                    site.wallColliders.forEach { b ->
                        val left = mx(b.minX)
                        val top = mz(b.minZ)
                        val w = (b.maxX - b.minX) * scale
                        val h = (b.maxZ - b.minZ) * scale
                        drawRect(Color(0xFFD5C4A1), topLeft = Offset(left, top), size = Size(w.coerceAtLeast(1.8f), h.coerceAtLeast(1.8f)))
                    }
                    // District service dots
                    site.districts.forEach { d ->
                        val dx = mx(d.x)
                        val dz = mz(d.z)
                        if (sqrt((dx - cx) * (dx - cx) + (dz - cy) * (dz - cy)) < r - 3f) {
                            val dc = when (d.district) {
                                DistrictType.WAYSTONE_PORTAL, DistrictType.APOTHECARY, DistrictType.DUNGEON_GATE -> ArcaneTealBright
                                DistrictType.THRONE_HALL, DistrictType.ROYAL_VAULT -> BurnishedGoldBright
                                else -> Color(0xFFF0C76B)
                            }
                            drawCircle(Color.Black, radius = 3.6f, center = Offset(dx, dz))
                            drawCircle(dc, radius = 2.5f, center = Offset(dx, dz))
                        }
                    }
                } else {
                    val distPx = sqrt((sx - cx) * (sx - cx) + (sz - cy) * (sz - cy))
                    if (distPx < r - 3f) {
                        val sc = when (site.type) {
                            KingdomType.WIZARD_SPIRE -> ArcaneTealBright
                            KingdomType.BANDIT_FORT, KingdomType.BOSS_SANCTUM -> WaxCrimsonBright
                            else -> VitalGreen
                        }
                        drawCircle(Color.Black, radius = 4.6f, center = Offset(sx, sz))
                        drawCircle(sc, radius = 3.3f, center = Offset(sx, sz))
                    }
                }
            }

            // Friendly NPC dots (subtle emerald) & hostile bandit dots (crimson)
            hud.ambientNpcs.forEach { npc ->
                val nx = mx(npc.x)
                val nz = mz(npc.z)
                if (sqrt((nx - cx) * (nx - cx) + (nz - cy) * (nz - cy)) < r - 4f) {
                    drawCircle(if (npc.isFriendly) Color(0xAA42C77A) else WaxCrimsonBright, radius = 2.0f, center = Offset(nx, nz))
                }
            }
            hud.nearbyHostiles.forEach { c ->
                val ex = mx(c.x)
                val ez = mz(c.z)
                if (sqrt((ex - cx) * (ex - cx) + (ez - cy) * (ez - cy)) < r - 4f) {
                    drawCircle(WaxCrimsonBright, radius = if (c.speciesId.startsWith("boss_")) 4.0f else 2.2f, center = Offset(ex, ez))
                }
            }

            // Active Waypoint Marker (edge-clamped if outside radar range!)
            val wx = hud.waypointX
            val wz = hud.waypointZ
            if (wx != null && wz != null) {
                val dx = mx(wx) - cx
                val dz = mz(wz) - cy
                val d = sqrt(dx * dx + dz * dz)
                val clamped = if (d > r - 6f && d > 0.001f) {
                    Offset(cx + dx / d * (r - 6f), cy + dz / d * (r - 6f))
                } else {
                    Offset(cx + dx, cy + dz)
                }
                val wc = Color(hud.waypointColorArgb)
                drawCircle(InkDark, radius = 5.4f, center = clamped)
                drawCircle(wc, radius = 3.8f, center = clamped)
            }

            // Hero directional chevron in center
            val yawRad = Math.toRadians(hud.heroYawDeg.toDouble())
            val fx = -sin(yawRad).toFloat()
            val fz = -cos(yawRad).toFloat()
            val ang = atan2(fz.toDouble(), fx.toDouble()).toFloat()
            val tip = Offset(cx + cos(ang) * 7f, cy + sin(ang) * 7f)
            val left = Offset(cx + cos(ang + 2.4f) * 5.2f, cy + sin(ang + 2.4f) * 5.2f)
            val right = Offset(cx + cos(ang - 2.4f) * 5.2f, cy + sin(ang - 2.4f) * 5.2f)
            val arrow = Path().apply {
                moveTo(tip.x, tip.y); lineTo(left.x, left.y); lineTo(right.x, right.y); close()
            }
            drawPath(arrow, color = Color.White)
            drawPath(arrow, color = cloakCol, style = Stroke(width = 1.6f))
        }

        // Tiny cardinal "U/N" top badge
        Text(
            text = "U",
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 1.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(WoodDeep.copy(alpha = 0.85f))
                .padding(horizontal = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = BurnishedGoldBright,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Compact Quest Tracker board placed directly below the top-left Hero status plaque.
 * Shows the active objective (tutorial step, custom waypoint, or next quest) + meter distance.
 * Tapping opens Quests or focuses the active waypoint!
 */
@Composable
fun QuestTrackerCard(
    hud: GameHudState,
    isId: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeQuest = hud.quests.firstOrNull { !it.completed }
    val title = when {
        hud.isCustomWaypoint && hud.waypointLabel.isNotEmpty() -> hud.waypointLabel
        !hud.tutorialCompleted && hud.waypointLabel.isNotEmpty() -> hud.waypointLabel
        activeQuest != null -> if (isId) activeQuest.titleId else activeQuest.titleEn
        hud.waypointLabel.isNotEmpty() -> hud.waypointLabel
        else -> if (isId) "Jelajahi Aethelgard" else "Explore Aethelgard"
    }
    val sub = when {
        hud.isCustomWaypoint || (!hud.tutorialCompleted && hud.waypointDistM > 0) -> "${hud.waypointDistM}m"
        activeQuest != null -> "${activeQuest.progress}/${activeQuest.target}"
        hud.waypointDistM > 0 -> "${hud.waypointDistM}m"
        else -> ""
    }
    val accentColor = Color(hud.waypointColorArgb)

    WoodGoldFrame(
        modifier = modifier
            .widthIn(min = 148.dp, max = 196.dp)
            .testTag("hud_quest_tracker")
            .clickable { onTap() },
        cornerRadius = 10.dp,
        borderWidth = 1.3.dp,
        showRivets = false
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (hud.isCustomWaypoint) Icons.Default.MyLocation else Icons.Default.Flag,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(15.dp)
            )
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = if (hud.isCustomWaypoint) (if (isId) "TUJUAN" else "WAYPOINT")
                        else if (!hud.tutorialCompleted) (if (isId) "PANDUAN" else "TUTORIAL")
                        else (if (isId) "MISI AKTIF" else "QUEST"),
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentLight,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (sub.isNotEmpty()) {
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentCream,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}
