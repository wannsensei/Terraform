package com.example.presentation.hud

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BackHand
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.DoorSliding
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import android.view.View
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.FragmentContainerView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.catalog.GameCatalog
import com.example.domain.model.CloakColor
import com.example.domain.model.DistrictType
import com.example.domain.model.ItemRarity
import com.example.domain.model.TutorialStep
import com.example.gameplay.HarvestToolKind
import com.example.gameplay.HarvestingSystem
import com.example.localization.AppLanguage
import com.example.localization.LocalizedStrings
import com.example.persistence.preferences.UserSettings
import com.example.renderer.TerrafoldGdxBridge
import com.example.renderer.TerrafoldGdxFragment
import com.example.runtime.AppScreen
import com.example.runtime.GameHudState
import com.example.runtime.InGameTab
import com.example.runtime.TerrafoldViewModel
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.ArcaneTeal
import com.example.ui.theme.ArcaneTealBright
import com.example.ui.theme.BrassRivet
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.BurnishedGoldBright
import com.example.ui.theme.BurnishedGoldDim
import com.example.ui.theme.HearthEmber
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ParchmentAged
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.VitalBlue
import com.example.ui.theme.VitalGreen
import com.example.ui.theme.WaxCrimson
import com.example.ui.theme.WaxCrimsonBright
import com.example.ui.theme.WoodDeep
import com.example.ui.theme.WoodOak
import com.example.ui.theme.WoodWalnut
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun TerrafoldGameScreen(
    vm: TerrafoldViewModel,
    hud: GameHudState,
    settings: UserSettings,
    strings: LocalizedStrings
) {
    val language = settings.language
    val isId = language == AppLanguage.ID
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val gdxContainerId = remember { View.generateViewId() }
    val gdxFragmentTag = remember(gdxContainerId) { "terrafold_gdx_$gdxContainerId" }

    // Ensure libGDX receives this ViewModel's engine before the Fragment view inflates
    TerrafoldGdxBridge.activeEngine = vm.engine2d

    DisposableEffect(lifecycleOwner, activity, gdxFragmentTag) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                vm.setBlocking(false)
                vm.setMoveInput(0f, 0f)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            vm.setBlocking(false)
            vm.setMoveInput(0f, 0f)
            activity?.let { act ->
                runCatching {
                    val fm = act.supportFragmentManager
                    fm.findFragmentByTag(gdxFragmentTag)?.let { existing ->
                        fm.beginTransaction().remove(existing).commitAllowingStateLoss()
                    }
                }
            }
        }
    }

    LaunchedEffect(activity, gdxContainerId, gdxFragmentTag) {
        val act = activity ?: return@LaunchedEffect
        TerrafoldGdxBridge.activeEngine = vm.engine2d
        runCatching {
            val fm = act.supportFragmentManager
            if (fm.findFragmentByTag(gdxFragmentTag) == null) {
                fm.beginTransaction()
                    .replace(gdxContainerId, TerrafoldGdxFragment(), gdxFragmentTag)
                    .commitAllowingStateLoss()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid)) {
        // 1. Live libGDX OpenGL ES 2.0 2D 3/4 Oblique Fantasy World (SpriteBatch + 4-frame Animations)
        AndroidView(
            factory = { ctx ->
                FragmentContainerView(ctx).apply {
                    id = gdxContainerId
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Right-half invisible touch aim/camera pad
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxWidth(0.55f)
                .fillMaxHeight()
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        vm.rotateCamera(drag.x, drag.y)
                    }
                }
        )

        // 3. Clean, Uncluttered MOBA Landscape HUD
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .alpha(settings.controlOpacity.coerceIn(0.45f, 1.0f))
        ) {
            // ── TOP-LEFT: Compact Hero Plaque & Minimal Companion Avatars ──
            Column(
                modifier = Modifier.align(Alignment.TopStart),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                WoodGoldFrame(
                    modifier = Modifier.width(184.dp),
                    cornerRadius = 12.dp,
                    borderWidth = 1.6.dp,
                    showRivets = false
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        PortraitMedallion(
                            portraitId = "hero",
                            contentDescription = hud.heroName,
                            size = 42.dp,
                            borderColor = Color(CloakColor.fromId(hud.cloakColorId).colorArgb)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            SlimVitalTube(hud.health / hud.maxHealth.coerceAtLeast(1f), WaxCrimsonBright, "${hud.health.toInt()}")
                            SlimVitalTube(hud.stamina / hud.maxStamina.coerceAtLeast(1f), VitalGreen, "${hud.stamina.toInt()}")
                            SlimVitalTube(hud.essence / hud.maxEssence.coerceAtLeast(1f), ArcaneTealBright, "${hud.essence.toInt()}")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${hud.coins}g", style = MaterialTheme.typography.labelSmall, color = BurnishedGoldBright, fontWeight = FontWeight.Bold)
                                MiniStatIcon(Icons.Default.Restaurant, "${hud.hunger.toInt()}", ParchmentAged)
                                MiniStatIcon(Icons.Default.WaterDrop, "${hud.hydration.toInt()}", VitalBlue)
                                MiniStatIcon(Icons.Default.Thermostat, "${hud.bodyTempC.toInt()}°", HearthEmber)
                            }
                        }
                    }
                }

                // Quest Tracker board placed cleanly right below the top-left Hero status plaque!
                QuestTrackerCard(
                    hud = hud,
                    isId = isId,
                    onTap = { vm.openTab(InGameTab.CHRONICLE) }
                )

                // Minimal circular companion party chips
                if (hud.companions.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        hud.companions.forEach { comp ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                PortraitMedallion(
                                    portraitId = if (comp.role == "guard") "guard" else "merchant",
                                    contentDescription = comp.name,
                                    size = 30.dp,
                                    borderColor = BurnishedGold
                                )
                                Spacer(Modifier.height(2.dp))
                                Box(
                                    modifier = Modifier
                                        .width(28.dp)
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(WoodDeep)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth((comp.hp / comp.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f))
                                            .background(VitalGreen)
                                    )
                                }
                            }
                        }
                    }
                }

                if (settings.showDiagnostics) {
                    WoodGoldFrame(
                        modifier = Modifier.widthIn(max = 216.dp),
                        cornerRadius = 8.dp,
                        borderWidth = 1.dp,
                        showRivets = false
                    ) {
                        Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text("FPS ${hud.renderDiagnostics.fps} · ${"%.1f".format(hud.renderDiagnostics.frameTimeMs)}ms · DC ${hud.renderDiagnostics.drawCalls}", style = MaterialTheme.typography.labelSmall, color = ArcaneTealBright)
                            hud.assetManifest?.let { am ->
                                Text("${am.totalFiles} files · ${"%.1f".format(am.totalAssetMb)} MB", style = MaterialTheme.typography.labelSmall, color = BurnishedGoldBright)
                            }
                        }
                    }
                }
            }

            // ── TOP-CENTER: Slim Single-Line Location & Compass Pill ──
            Column(
                modifier = Modifier.align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                WoodGoldFrame(cornerRadius = 16.dp, borderWidth = 1.4.dp, showRivets = false) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val hh = ((hud.timeOfDay * 24f).toInt() % 24).toString().padStart(2, '0')
                        val mm = (((hud.timeOfDay * 24f) % 1f) * 60f).toInt().toString().padStart(2, '0')
                        Icon(Icons.Default.WbSunny, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(13.dp))
                        Text(
                            text = hud.insideKingdom?.name ?: hud.currentBiome.displayName(language),
                            style = MaterialTheme.typography.labelSmall,
                            color = ParchmentLight,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text("·", color = BrassRivet)
                        Text("$hh:$mm", style = MaterialTheme.typography.labelSmall, color = ParchmentAged)
                        if (hud.nearestKingdomName.isNotEmpty() && hud.insideKingdom == null) {
                            AntiqueCompassChip(
                                bearingDeg = hud.nearestKingdomBearingDeg,
                                label = "${hud.nearestKingdomDistM}m"
                            )
                        }
                    }
                }

                // Non-blocking interactive 5-step Tutorial Banner with guiding icon & 48dp Skip target
                if (!hud.tutorialCompleted && hud.tutorialStep != TutorialStep.DONE) {
                    WoodGoldFrame(
                        modifier = Modifier.widthIn(max = 390.dp),
                        cornerRadius = 10.dp,
                        borderWidth = 1.6.dp,
                        showRivets = false
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(16.dp))
                            Text(
                                text = hud.tutorialStep.prompt(language),
                                style = MaterialTheme.typography.labelSmall,
                                color = ParchmentLight,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("tutorial_skip_btn")
                                    .clickable { vm.skipTutorial() }
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = WaxCrimson,
                                    border = BorderStroke(1.dp, BurnishedGoldBright)
                                ) {
                                    Text(
                                        text = if (isId) "Lewati" else "Skip",
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ParchmentLight,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Boss HP Bar only appears during active boss encounter
                hud.activeBoss?.let { boss ->
                    val bossSp = GameCatalog.species[boss.speciesId]
                    val title = if (isId) bossSp?.nameId ?: boss.speciesId else bossSp?.nameEn ?: boss.speciesId
                    WoodGoldFrame(
                        modifier = Modifier.widthIn(min = 240.dp, max = 340.dp),
                        cornerRadius = 10.dp,
                        borderWidth = 1.6.dp,
                        showRivets = false
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            WaxSealBadge(label = "☠", size = 26.dp)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(title, style = MaterialTheme.typography.labelSmall, color = BurnishedGoldBright, fontWeight = FontWeight.Bold)
                                    Text("${boss.hp.toInt()}/${boss.maxHp.toInt()}", style = MaterialTheme.typography.labelSmall, color = ParchmentLight)
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(WoodDeep)
                                        .border(1.dp, BurnishedGold, RoundedCornerShape(4.dp))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth((boss.hp / boss.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f))
                                            .background(Brush.horizontalGradient(listOf(WaxCrimson, AlertCrimson, WaxCrimsonBright)))
                                    )
                                }
                            }
                        }
                    }
                }

                // Brief scroll toast (non-loot notices)
                AnimatedVisibility(
                    visible = hud.toastMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    ParchmentPanel(cornerRadius = 8.dp, borderColor = BurnishedGold) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(WaxCrimson))
                            Text(
                                text = hud.toastMessage.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = InkDark,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // ── TOP-RIGHT: Live Tactical Minimap (tap -> Interactive Atlas!) + Utility Buttons ──
            Row(
                modifier = Modifier.align(Alignment.TopEnd),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SlimHudIconBtn(Icons.Default.Person, if (isId) "Hero & Tas" else "Hero & Bag", "hud_bag_btn") { vm.openTab(InGameTab.INVENTORY) }
                    SlimHudIconBtn(Icons.Default.Pause, strings.pauseTitle, "hud_pause_btn") { vm.togglePause() }
                }
                LiveMinimapWidget(
                    hud = hud,
                    onOpenAtlas = { vm.openTab(InGameTab.ATLAS) }
                )
            }

            // ── MID-LEFT: Real Painted Loot Gain Popup Feed (above joystick!) ──
            AnimatedVisibility(
                visible = hud.recentLoot.isNotEmpty(),
                enter = fadeIn() + slideInHorizontally { -it / 2 },
                exit = fadeOut() + slideOutHorizontally { -it / 2 },
                modifier = Modifier.align(Alignment.CenterStart).padding(bottom = 12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    hud.recentLoot.forEach { loot ->
                        WoodGoldFrame(cornerRadius = 10.dp, borderWidth = 1.2.dp, showRivets = false) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PaintedItemIcon(loot.templateId, size = 26.dp)
                                Text(
                                    text = "+${loot.qty} ${loot.itemName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BurnishedGoldBright,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // ── BOTTOM-CENTER: Sleek Build Bar OR Nearby Pickup / District Preview Chip ──
            if (hud.buildMode) {
                WoodGoldFrame(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
                    cornerRadius = 12.dp,
                    borderWidth = 1.8.dp,
                    showRivets = false
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (hud.buildPreviewValid) strings.buildValid else strings.buildInvalid,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hud.buildPreviewValid) VitalGreen else WaxCrimsonBright,
                            fontWeight = FontWeight.Bold
                        )
                        RoyalGoldButton(strings.placeAction, onClick = { vm.placeSelectedStructure() }, modifier = Modifier.testTag("build_place_btn"))
                        RoyalGoldButton(strings.exitBuild, onClick = { vm.toggleBuildMode() }, crimson = true)
                    }
                }
            } else if (hud.nearbyDistrict != null) {
                val spot = hud.nearbyDistrict
                WoodGoldFrame(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                        .clickable { vm.openActiveDistrict(spot) },
                    cornerRadius = 12.dp,
                    borderWidth = 1.6.dp,
                    showRivets = false
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PortraitMedallion(
                            portraitId = spot.district.portraitId,
                            contentDescription = spot.npcName,
                            size = 34.dp,
                            borderColor = when (spot.district) {
                                DistrictType.DUNGEON_GATE -> WaxCrimson
                                DistrictType.WAYSTONE_PORTAL -> ArcaneTealBright
                                else -> BurnishedGoldBright
                            }
                        )
                        Column {
                            Text(spot.district.label(language), style = MaterialTheme.typography.labelMedium, color = BurnishedGoldBright, fontWeight = FontWeight.Bold)
                            Text(spot.siteName, style = MaterialTheme.typography.labelSmall, color = ParchmentCream)
                        }
                    }
                }
            } else if (hud.nearbyNpc != null) {
                val npc = hud.nearbyNpc
                WoodGoldFrame(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                        .clickable { vm.interactOrHarvest() },
                    cornerRadius = 12.dp,
                    borderWidth = 1.5.dp,
                    showRivets = false
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(18.dp))
                        Column {
                            Text(npc.displayName, style = MaterialTheme.typography.labelMedium, color = BurnishedGoldBright, fontWeight = FontWeight.Bold)
                            Text(npc.roleTag, style = MaterialTheme.typography.labelSmall, color = ParchmentCream)
                        }
                    }
                }
            } else {
                val prop = hud.nearInteractProp
                prop?.resourceTemplateId?.let { resId ->
                    val rarity = ItemRarity.fromTemplateId(resId)
                    val reqTool = HarvestingSystem.requiredToolFor(prop.type)
                    val hasTool = when (reqTool) {
                        HarvestToolKind.NONE -> true
                        HarvestToolKind.AXE -> hud.inventory.any { it.templateId == "stone_axe" || it.templateId == "iron_axe" }
                        HarvestToolKind.PICKAXE -> hud.inventory.any { it.templateId == "stone_pickaxe" || it.templateId == "iron_pickaxe" }
                    }
                    val toolBadge = when {
                        reqTool == HarvestToolKind.NONE -> if (language == AppLanguage.ID) "Ambil" else "Gather"
                        hasTool -> reqTool.label(language)
                        else -> if (language == AppLanguage.ID) "Butuh ${reqTool.label(language)}" else "Need ${reqTool.label(language)}"
                    }
                    WoodGoldFrame(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp)
                            .clickable { vm.interactOrHarvest() },
                        cornerRadius = 12.dp,
                        borderWidth = 1.5.dp,
                        showRivets = false
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            PaintedItemIcon(resId, size = 30.dp)
                            Column {
                                Text(
                                    text = GameCatalog.itemName(resId, language),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(rarity.borderColorArgb),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "[$toolBadge]",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (hasTool) VitalGreen else WaxCrimsonBright,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // ── BOTTOM-LEFT: Clean Analog Joystick ──
            VirtualJoystick(
                modifier = Modifier.align(Alignment.BottomStart).padding(4.dp),
                scale = settings.controlScale,
                onMove = { x, z -> vm.setMoveInput(x, z) }
            )

            // ── BOTTOM-RIGHT: Ergonomic MOBA Radial Control Arc ──
            val hasDistrict = hud.nearbyDistrict != null
            val hasNpc = hud.nearbyNpc != null
            val hasPickup = hud.nearInteractProp != null
            val grabActive = hasDistrict || hasNpc || hasPickup

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .width(230.dp)
                    .height(194.dp)
            ) {
                // Sleek Spell Swap Chip sitting cleanly above the top of the arc
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-8).dp, y = (-138).dp)
                        .height(48.dp)
                        .testTag("hud_spell_cycle_btn")
                        .clickable { vm.cycleSpell() },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(WoodDeep.copy(alpha = 0.85f))
                            .border(1.2.dp, ArcaneTeal.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ArcaneTealBright, modifier = Modifier.size(12.dp))
                        Text(
                            text = hud.activeSpell.id.replace('_', ' '),
                            style = MaterialTheme.typography.labelSmall,
                            color = ParchmentLight,
                            maxLines = 1
                        )
                        Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(12.dp))
                    }
                }

                // Contextual Auto-Hiding Hand / Talk / Enter button (ONLY visible when something is in range!)
                val handIcon = when {
                    hasDistrict -> Icons.Default.DoorSliding
                    hasNpc -> Icons.Default.ChatBubbleOutline
                    else -> Icons.Default.BackHand
                }
                val handBg = when {
                    hasDistrict && hud.nearbyDistrict?.district == DistrictType.DUNGEON_GATE -> Brush.radialGradient(listOf(WaxCrimsonBright, WaxCrimson, WoodDeep))
                    else -> Brush.radialGradient(listOf(BurnishedGoldBright, BurnishedGold, BurnishedGoldDim))
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = grabActive,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-142).dp, y = (-4).dp)
                ) {
                    GoldMedallionBtn(
                        icon = handIcon,
                        desc = when {
                            hasDistrict -> hud.nearbyDistrict!!.district.label(language)
                            hasNpc -> hud.nearbyNpc!!.displayName
                            else -> strings.btnInteract
                        },
                        tag = if (hasDistrict) "hud_district_btn" else "hud_interact_btn",
                        sizeDp = 54,
                        iconTint = if (hasDistrict && hud.nearbyDistrict?.district == DistrictType.DUNGEON_GATE) ParchmentLight else InkDark,
                        borderColor = BurnishedGoldBright,
                        fillBrush = handBg,
                        enabled = true
                    ) {
                        vm.interactOrHarvest()
                    }
                }

                // Jump (outer upper-left of arc)
                GoldMedallionBtn(
                    icon = Icons.Default.ArrowUpward,
                    desc = strings.btnJump,
                    tag = "hud_jump_btn",
                    sizeDp = 48,
                    modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-132).dp, y = (-74).dp)
                ) { vm.jump() }

                // Dodge / Dash (left of Attack)
                GoldMedallionBtn(
                    icon = Icons.Default.DirectionsRun,
                    desc = strings.btnDodge,
                    tag = "hud_dodge_btn",
                    sizeDp = 48,
                    modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-80).dp, y = (-4).dp)
                ) { vm.dodge() }

                // Spell / Cast (diagonal upper-left of Attack)
                GoldMedallionBtn(
                    icon = Icons.Default.AutoAwesome,
                    desc = strings.btnCast,
                    tag = "hud_cast_btn",
                    sizeDp = 52,
                    fillBrush = Brush.radialGradient(listOf(ArcaneTealBright, ArcaneTeal, WoodDeep)),
                    borderColor = ArcaneTealBright,
                    modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-68).dp, y = (-70).dp)
                ) { vm.castActiveSpell() }

                // Hold-to-Block Shield (straight above Attack)
                HoldGoldMedallionBtn(
                    icon = Icons.Default.Shield,
                    desc = strings.btnBlock,
                    tag = "hud_block_btn",
                    sizeDp = 48,
                    modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-8).dp, y = (-82).dp),
                    onPressChanged = { pressed -> vm.setBlocking(pressed) }
                )

                // Primary Attack (large MOBA anchor bottom-right with dynamic CLASS WEAPON icon!)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(70.dp)
                        .shadow(8.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(BurnishedGoldBright, BurnishedGold, BurnishedGoldDim)))
                        .border(2.2.dp, BurnishedGoldBright, CircleShape)
                        .testTag("hud_attack_btn")
                        .clickable { vm.attack() },
                    contentAlignment = Alignment.Center
                ) {
                    ClassAttackWeaponIcon(
                        heroClassId = hud.heroClassId,
                        tint = InkDark,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
        }

        // 4. Illuminated Fantasy Tome Overlay
        hud.openTab?.let { activeTab ->
            InGameOverlaySheet(vm = vm, hud = hud, language = language, strings = strings, initialTab = activeTab, onClose = { vm.openTab(null) })
        }

        // 5. Enterable Kingdom District Dialog
        hud.activeDistrict?.let { spot ->
            KingdomDistrictDialog(vm = vm, hud = hud, spot = spot, language = language, strings = strings, onClose = { vm.closeActiveDistrict() })
        }

        // 6. Pause Dialog (houses Save & Camera Zoom cleanly!)
        if (hud.isPaused) {
            Box(modifier = Modifier.fillMaxSize().background(Color(0xB30B0604)), contentAlignment = Alignment.Center) {
                WoodGoldFrame(modifier = Modifier.widthIn(min = 310.dp, max = 380.dp), cornerRadius = 18.dp, borderWidth = 2.5.dp) {
                    ParchmentPanel(modifier = Modifier.padding(12.dp), cornerRadius = 12.dp) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            WaxSealBadge(label = "II", size = 38.dp)
                            Text(strings.pauseTitle, style = MaterialTheme.typography.headlineSmall, color = InkDark, fontWeight = FontWeight.Bold)
                            Text(hud.activeWorldName, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                            RoyalGoldButton(strings.btnResume, onClick = { vm.togglePause() }, modifier = Modifier.fillMaxWidth())
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RoyalGoldButton(strings.btnSave, onClick = { vm.saveCurrentWorld(silent = false) }, modifier = Modifier.weight(1f))
                                RoyalGoldButton(strings.btnCamera, onClick = { vm.toggleCameraMode() }, modifier = Modifier.weight(1f))
                            }
                            RoyalGoldButton(strings.menuSettings, onClick = { vm.navigateTo(AppScreen.SETTINGS) }, modifier = Modifier.fillMaxWidth())
                            RoyalGoldButton(if (isId) "Ulangi Tutorial" else "Replay Tutorial", onClick = {
                                vm.togglePause()
                                vm.replayTutorial()
                            }, modifier = Modifier.fillMaxWidth().testTag("pause_replay_tutorial_btn"))
                            RoyalGoldButton(strings.btnQuitMenu, onClick = { vm.quitToMenu() }, crimson = true, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }

        // 7. Defeat Seal Dialog
        if (hud.isDefeated) {
            Box(modifier = Modifier.fillMaxSize().background(Color(0xCC1B0707)), contentAlignment = Alignment.Center) {
                WoodGoldFrame(modifier = Modifier.widthIn(min = 290.dp, max = 360.dp), cornerRadius = 18.dp, borderWidth = 2.5.dp) {
                    ParchmentPanel(modifier = Modifier.padding(12.dp), cornerRadius = 12.dp) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            WaxSealBadge(label = "☠", size = 46.dp)
                            Text(strings.playerDefeatedTitle, style = MaterialTheme.typography.headlineMedium, color = WaxCrimson, fontWeight = FontWeight.Bold)
                            RoyalGoldButton(strings.respawnAction, onClick = { vm.respawnPlayer() }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SlimVitalTube(ratio: Float, color: Color, valueText: String) {
    val clamped = ratio.coerceIn(0f, 1f)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(WoodDeep)
                .border(0.75.dp, BurnishedGoldDim, RoundedCornerShape(3.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .background(color)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(1.8.dp)
                    .background(Color.White.copy(alpha = 0.35f))
            )
        }
        Text(valueText, style = MaterialTheme.typography.labelSmall, color = ParchmentCream, maxLines = 1)
    }
}

@Composable
private fun MiniStatIcon(icon: ImageVector, value: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(1.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(10.dp))
        Text(value, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1)
    }
}

@Composable
private fun AntiqueCompassChip(bearingDeg: Float, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(WoodDeep.copy(alpha = 0.85f))
            .border(0.8.dp, BurnishedGold.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Canvas(modifier = Modifier.size(13.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension / 2f
            drawCircle(color = ParchmentAged.copy(alpha = 0.25f), radius = r, center = c)
            val rad = Math.toRadians((bearingDeg - 90f).toDouble())
            val tip = Offset(c.x + (cos(rad) * r * 0.85f).toFloat(), c.y + (sin(rad) * r * 0.85f).toFloat())
            val tail = Offset(c.x - (cos(rad) * r * 0.55f).toFloat(), c.y - (sin(rad) * r * 0.55f).toFloat())
            drawLine(color = ParchmentAged, start = tail, end = c, strokeWidth = 1.8f)
            drawLine(color = WaxCrimsonBright, start = c, end = tip, strokeWidth = 2.4f)
            drawCircle(color = BurnishedGoldBright, radius = 1.8f, center = c)
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = BurnishedGoldBright, maxLines = 1)
    }
}

@Composable
private fun SlimHudIconBtn(icon: ImageVector, desc: String, tag: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .testTag(tag)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .shadow(5.dp, CircleShape)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(WoodOak, WoodWalnut, WoodDeep)))
                .border(1.4.dp, Brush.linearGradient(listOf(BurnishedGoldBright, BurnishedGoldDim)), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = desc, tint = ParchmentLight, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun HoldGoldMedallionBtn(
    icon: ImageVector,
    desc: String,
    tag: String,
    sizeDp: Int = 48,
    iconTint: Color = ParchmentLight,
    modifier: Modifier = Modifier,
    onPressChanged: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .shadow(6.dp, CircleShape)
            .clip(CircleShape)
            .background(
                if (pressed) Brush.radialGradient(listOf(ArcaneTealBright, ArcaneTeal, WoodDeep))
                else Brush.radialGradient(listOf(WoodOak, WoodWalnut, WoodDeep))
            )
            .border(
                if (pressed) 2.4.dp else 1.6.dp,
                if (pressed) ArcaneTealBright else BurnishedGold,
                CircleShape
            )
            .testTag(tag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPressChanged(true)
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        pressed = false
                        onPressChanged(false)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = iconTint, modifier = Modifier.size((sizeDp * 0.44f).dp))
    }
}

@Composable
private fun GoldMedallionBtn(
    icon: ImageVector,
    desc: String,
    tag: String,
    sizeDp: Int = 48,
    iconTint: Color = ParchmentLight,
    borderColor: Color = BurnishedGold,
    fillBrush: Brush = Brush.radialGradient(listOf(WoodOak, WoodWalnut, WoodDeep)),
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .shadow(if (enabled) 7.dp else 2.dp, CircleShape)
            .clip(CircleShape)
            .background(fillBrush)
            .border(1.8.dp, borderColor, CircleShape)
            .testTag(tag)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = iconTint, modifier = Modifier.size((sizeDp * 0.46f).dp))
    }
}

@Composable
private fun VirtualJoystick(
    modifier: Modifier,
    scale: Float,
    onMove: (Float, Float) -> Unit
) {
    val outerDp = (114f * scale).dp
    val maxRadiusDp = (42f * scale).dp
    val density = LocalDensity.current
    val maxPx = with(density) { maxRadiusDp.toPx() }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var knobX by remember { mutableStateOf(0f) }
    var knobY by remember { mutableStateOf(0f) }

    fun updateFromPointer(pos: Offset) {
        if (boxSize.width == 0 || boxSize.height == 0 || maxPx <= 1f) return
        val cx = boxSize.width * 0.5f
        val cy = boxSize.height * 0.5f
        val dx = pos.x - cx
        val dy = pos.y - cy
        val d = sqrt(dx * dx + dy * dy)
        val clampedX: Float
        val clampedY: Float
        if (d > maxPx) {
            clampedX = dx / d * maxPx
            clampedY = dy / d * maxPx
        } else {
            clampedX = dx
            clampedY = dy
        }
        knobX = clampedX
        knobY = clampedY
        val mag = (sqrt(clampedX * clampedX + clampedY * clampedY) / maxPx).coerceIn(0f, 1f)
        if (mag < 0.08f) {
            onMove(0f, 0f)
        } else {
            val rescaled = ((mag - 0.08f) / 0.92f).coerceIn(0f, 1f)
            val ux = clampedX / (d.coerceAtLeast(0.001f))
            val uy = clampedY / (d.coerceAtLeast(0.001f))
            onMove(ux * rescaled, -uy * rescaled)
        }
    }

    Box(
        modifier = modifier
            .size(outerDp)
            .onSizeChanged { boxSize = it }
            .shadow(5.dp, CircleShape)
            .clip(CircleShape)
            .background(WoodDeep.copy(alpha = 0.44f))
            .border(1.8.dp, BurnishedGold.copy(alpha = 0.72f), CircleShape)
            .pointerInput(maxPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    updateFromPointer(down.position)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val ptr = event.changes.firstOrNull { it.id == down.id }
                            if (ptr == null || !ptr.pressed) break
                            ptr.consume()
                            updateFromPointer(ptr.position)
                        }
                    } finally {
                        knobX = 0f
                        knobY = 0f
                        onMove(0f, 0f)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Inner thumb guide ring
        Box(
            modifier = Modifier
                .size((52f * scale).dp)
                .clip(CircleShape)
                .border(1.dp, BurnishedGold.copy(alpha = 0.25f), CircleShape)
        )
        Box(
            modifier = Modifier
                .offset { IntOffset(knobX.roundToInt(), knobY.roundToInt()) }
                .size((40f * scale).dp)
                .shadow(5.dp, CircleShape)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(BurnishedGoldBright, BurnishedGold, BurnishedGoldDim)))
                .border(1.4.dp, WoodDeep, CircleShape)
        )
    }
}
