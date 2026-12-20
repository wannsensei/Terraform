package com.example.presentation.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.BiomeType
import com.example.domain.model.CameraMode
import com.example.domain.model.GraphicsTier
import com.example.domain.model.SurvivalDifficulty
import com.example.localization.AppLanguage
import com.example.localization.LocalizedStrings
import com.example.persistence.database.WorldSlotEntity
import com.example.persistence.preferences.UserSettings
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.ArcaneTeal
import com.example.ui.theme.BasaltBorder
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CharcoalMoss
import com.example.ui.theme.ElevatedBasalt
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.SageMuted
import com.example.ui.theme.VitalGreen
import com.example.world.WorldGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random

@Composable
fun NewWorldScreen(
    strings: LocalizedStrings,
    language: AppLanguage,
    onCreate: (String, String, SurvivalDifficulty) -> Unit,
    onBack: () -> Unit
) {
    var worldName by remember { mutableStateOf(strings.worldNameDefault) }
    var seedText by remember { mutableStateOf(Random.nextLong(10000L, 9999999L).toString()) }
    var difficulty by remember { mutableStateOf(SurvivalDifficulty.BALANCED) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(seedText) {
        val seed = seedText.trim().toLongOrNull() ?: seedText.hashCode().toLong() * 31L
        val bmp = withContext(Dispatchers.Default) {
            val gen = WorldGenerator(seed)
            val w = 96; val h = 96
            val pixels = gen.generatePreviewPixels(w, h, 0f, 0f, 720f)
            Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
        }
        previewBitmap = bmp
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            ScreenHeader(strings.newWorldTitle, strings.backLabel, onBack)
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                // Left form
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = worldName,
                        onValueChange = { worldName = it },
                        label = { Text(strings.worldNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_world_name_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BurnishedGold,
                            unfocusedBorderColor = BasaltBorder,
                            focusedTextColor = ParchmentCream,
                            unfocusedTextColor = ParchmentCream
                        )
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = seedText,
                            onValueChange = { seedText = it },
                            label = { Text(strings.worldSeedLabel) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("new_world_seed_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ArcaneTeal,
                                unfocusedBorderColor = BasaltBorder,
                                focusedTextColor = ParchmentCream,
                                unfocusedTextColor = ParchmentCream
                            )
                        )
                        OutlinedButton(
                            onClick = { seedText = Random.nextLong(10000L, 999999999L).toString() },
                            modifier = Modifier.height(52.dp).testTag("seed_random_button"),
                            border = BorderStroke(1.dp, BasaltBorder)
                        ) {
                            Icon(Icons.Default.Casino, contentDescription = strings.randomizeSeed, tint = BurnishedGold)
                        }
                    }

                    Text(strings.difficultyLabel, style = MaterialTheme.typography.titleSmall, color = SageMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            SurvivalDifficulty.EXPLORER to strings.diffExplorer,
                            SurvivalDifficulty.BALANCED to strings.diffBalanced,
                            SurvivalDifficulty.HARSH to strings.diffHarsh
                        ).forEach { (diff, label) ->
                            FilterChip(
                                selected = difficulty == diff,
                                onClick = { difficulty = diff },
                                label = { Text(label) },
                                modifier = Modifier.height(48.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BurnishedGold,
                                    selectedLabelColor = ObsidianVoid
                                )
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = { onCreate(worldName, seedText, difficulty) },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("create_world_confirm_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianVoid)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.createAndEnter, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }

                // Right live biome preview
                Surface(
                    modifier = Modifier.weight(0.95f).fillMaxHeight(),
                    shape = RoundedCornerShape(16.dp),
                    color = CharcoalMoss,
                    border = BorderStroke(1.dp, BasaltBorder)
                ) {
                    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.biomePreviewTitle, style = MaterialTheme.typography.titleSmall, color = BurnishedGold)
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(ObsidianVoid),
                            contentAlignment = Alignment.Center
                        ) {
                            previewBitmap?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = strings.biomePreviewTitle,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BiomeType.entries.take(4).forEach { b ->
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(Modifier.size(8.dp).background(Color(b.mapColorArgb), RoundedCornerShape(2.dp)))
                                    Spacer(Modifier.width(4.dp))
                                    Text(b.displayName(language), style = MaterialTheme.typography.bodySmall, color = SageMuted, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LoadWorldScreen(
    strings: LocalizedStrings,
    worlds: List<WorldSlotEntity>,
    onLoad: (String) -> Unit,
    onDelete: (String) -> Unit,
    onExportClick: (String) -> Unit,
    onImportClick: () -> Unit,
    onBack: () -> Unit
) {
    var pendingDelete by remember { mutableStateOf<WorldSlotEntity?>(null) }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                ScreenHeader(strings.loadWorldTitle, strings.backLabel, onBack)
                OutlinedButton(
                    onClick = onImportClick,
                    modifier = Modifier.height(48.dp).testTag("import_world_button"),
                    border = BorderStroke(1.dp, ArcaneTeal)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, tint = ArcaneTeal, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.importWorld, color = ParchmentCream)
                }
            }
            Spacer(Modifier.height(10.dp))

            if (worlds.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.emptyWorldsTitle, style = MaterialTheme.typography.headlineSmall, color = ParchmentCream)
                        Text(strings.emptyWorldsHint, style = MaterialTheme.typography.bodyMedium, color = SageMuted)
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(worlds, key = { it.worldId }) { w ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable { onLoad(w.worldId) },
                            shape = RoundedCornerShape(14.dp),
                            color = CharcoalMoss,
                            border = BorderStroke(1.dp, BasaltBorder)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(w.name, style = MaterialTheme.typography.titleMedium, color = BurnishedGold)
                                    Text(
                                        text = "${strings.hudDay} ${w.dayNumber} · Seed ${w.seed} · ${w.discoveredBiomesCount}/8 Biomes · ${(w.sizeBytes / 1024f).toInt().coerceAtLeast(1)} KB",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SageMuted
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = VitalGreen, modifier = Modifier.size(13.dp))
                                        Text("SHA-256 ${w.payloadSha256.take(12)}", style = MaterialTheme.typography.labelSmall, color = VitalGreen)
                                        if (w.encrypted) {
                                            Icon(Icons.Default.Lock, contentDescription = null, tint = ArcaneTeal, modifier = Modifier.size(13.dp))
                                            Text("AES-256-GCM", style = MaterialTheme.typography.labelSmall, color = ArcaneTeal)
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onExportClick(w.worldId) }, modifier = Modifier.testTag("export_${w.worldId}")) {
                                        Icon(Icons.Default.Upload, contentDescription = strings.exportWorld, tint = ArcaneTeal)
                                    }
                                    IconButton(onClick = { pendingDelete = w }, modifier = Modifier.testTag("delete_${w.worldId}")) {
                                        Icon(Icons.Default.Delete, contentDescription = strings.deleteWorld, tint = AlertCrimson)
                                    }
                                    Button(
                                        onClick = { onLoad(w.worldId) },
                                        modifier = Modifier.height(48.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianVoid)
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        pendingDelete?.let { target ->
            AlertDialog(
                onDismissRequest = { pendingDelete = null },
                containerColor = ElevatedBasalt,
                title = { Text(strings.deleteConfirmTitle, color = ParchmentCream) },
                text = { Text("${target.name} — ${strings.deleteConfirmBody}", color = SageMuted) },
                confirmButton = {
                    TextButton(onClick = { onDelete(target.worldId); pendingDelete = null }) {
                        Text(strings.confirm, color = AlertCrimson)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDelete = null }) {
                        Text(strings.cancel, color = ParchmentCream)
                    }
                }
            )
        }
    }
}

@Composable
fun SettingsScreen(
    strings: LocalizedStrings,
    settings: UserSettings,
    onLanguageChange: (AppLanguage) -> Unit,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onBack: () -> Unit
) {
    var tab by remember { mutableStateOf(0) }
    val tabs = listOf(strings.tabGeneral, strings.tabGraphics, strings.tabAudio, strings.tabControls, strings.tabAccessibility)

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            ScreenHeader(strings.settingsTitle, strings.backLabel, onBack)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = tab == idx,
                        onClick = { tab = idx },
                        label = { Text(label) },
                        modifier = Modifier.height(48.dp),
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BurnishedGold, selectedLabelColor = ObsidianVoid)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(14.dp),
                color = CharcoalMoss,
                border = BorderStroke(1.dp, BasaltBorder)
            ) {
                Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (tab) {
                        0 -> {
                            Text(strings.languageLabel, style = MaterialTheme.typography.titleSmall, color = BurnishedGold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                AppLanguage.entries.forEach { lang ->
                                    FilterChip(
                                        selected = settings.language == lang,
                                        onClick = { onLanguageChange(lang) },
                                        label = { Text(lang.badge) },
                                        modifier = Modifier.height(48.dp).testTag("settings_lang_${lang.code}"),
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ArcaneTeal, selectedLabelColor = ObsidianVoid)
                                    )
                                }
                            }
                            Text(settings.language.nativeName, style = MaterialTheme.typography.bodyMedium, color = SageMuted)
                        }
                        1 -> {
                            Text(strings.graphicsTierLabel, style = MaterialTheme.typography.titleSmall, color = BurnishedGold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    GraphicsTier.LOW to strings.tierLow,
                                    GraphicsTier.MEDIUM to strings.tierMedium,
                                    GraphicsTier.HIGH to strings.tierHigh,
                                    GraphicsTier.ULTRA to strings.tierUltra
                                ).forEach { (tier, label) ->
                                    FilterChip(
                                        selected = settings.graphicsTier == tier,
                                        onClick = { onUpdateSettings { it.copy(graphicsTier = tier) } },
                                        label = { Text(label) },
                                        modifier = Modifier.height(48.dp),
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BurnishedGold, selectedLabelColor = ObsidianVoid)
                                    )
                                }
                            }
                            SettingToggleRow(strings.diagnosticsLabel, settings.showDiagnostics) { v -> onUpdateSettings { it.copy(showDiagnostics = v) } }
                        }
                        2 -> {
                            SettingSliderRow(strings.masterVolume, settings.masterVolume) { v -> onUpdateSettings { it.copy(masterVolume = v) } }
                            SettingSliderRow(strings.musicVolume, settings.musicVolume) { v -> onUpdateSettings { it.copy(musicVolume = v) } }
                            SettingSliderRow(strings.sfxVolume, settings.sfxVolume) { v -> onUpdateSettings { it.copy(sfxVolume = v) } }
                            SettingSliderRow(strings.ambienceVolume, settings.ambienceVolume) { v -> onUpdateSettings { it.copy(ambienceVolume = v) } }
                        }
                        3 -> {
                            Text(strings.cameraModeLabel, style = MaterialTheme.typography.titleSmall, color = BurnishedGold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(CameraMode.FIRST_PERSON to strings.firstPerson, CameraMode.THIRD_PERSON to strings.thirdPerson).forEach { (mode, label) ->
                                    FilterChip(
                                        selected = settings.defaultCamera == mode,
                                        onClick = { onUpdateSettings { it.copy(defaultCamera = mode) } },
                                        label = { Text(label) },
                                        modifier = Modifier.height(48.dp),
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BurnishedGold, selectedLabelColor = ObsidianVoid)
                                    )
                                }
                            }
                            SettingSliderRow(strings.cameraSensitivity, settings.cameraSensitivity, 0.4f..2.2f) { v -> onUpdateSettings { it.copy(cameraSensitivity = v) } }
                            SettingSliderRow(strings.controlScale, settings.controlScale, 0.75f..1.35f) { v -> onUpdateSettings { it.copy(controlScale = v) } }
                            SettingSliderRow(strings.controlOpacity, settings.controlOpacity, 0.35f..1.0f) { v -> onUpdateSettings { it.copy(controlOpacity = v) } }
                            SettingToggleRow(strings.invertYAxis, settings.invertY) { v -> onUpdateSettings { it.copy(invertY = v) } }
                        }
                        4 -> {
                            SettingSliderRow(strings.textScaleLabel, settings.textScale, 0.85f..1.25f) { v -> onUpdateSettings { it.copy(textScale = v) } }
                            SettingToggleRow(strings.highContrastLabel, settings.highContrast) { v -> onUpdateSettings { it.copy(highContrast = v) } }
                            SettingToggleRow(strings.reducedMotionLabel, settings.reducedMotion) { v -> onUpdateSettings { it.copy(reducedMotion = v) } }
                            SettingToggleRow(strings.hapticsLabel, settings.hapticsEnabled) { v -> onUpdateSettings { it.copy(hapticsEnabled = v) } }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreditsScreen(
    strings: LocalizedStrings,
    manifestHash: String,
    assetManifest: com.example.assets.AssetManifestReport? = null,
    onBack: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        Image(
            painter = painterResource(id = R.drawable.img_biome_showcase),
            contentDescription = stringResource(id = R.string.cd_biome_showcase),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().alpha(0.28f)
        )
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ScreenHeader(strings.creditsTitle, strings.backLabel, onBack)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CharcoalMoss.copy(alpha = 0.92f),
                border = BorderStroke(1.5.dp, BurnishedGold.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(strings.appTitle, style = MaterialTheme.typography.headlineMedium, color = BurnishedGold)
                    Text(strings.creditsBody, style = MaterialTheme.typography.bodyLarge, color = ParchmentCream)
                    Spacer(Modifier.height(4.dp))
                    Text(strings.creditsTechTitle, style = MaterialTheme.typography.titleSmall, color = ArcaneTeal)
                    Text(strings.creditsTechBody, style = MaterialTheme.typography.bodyMedium, color = SageMuted)
                    if (assetManifest != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Bundled Real Assets: ${assetManifest.totalFiles} files · ${"%.2f".format(assetManifest.totalAssetMb)} MB (PAD Ceiling: 4.0 GB)",
                            style = MaterialTheme.typography.titleSmall,
                            color = BurnishedGold
                        )
                        assetManifest.categories.forEach { cat ->
                            val mb = cat.totalBytes / (1024f * 1024f)
                            Text(
                                text = "• ${cat.category}: ${cat.fileCount} files (${"%.2f".format(mb)} MB)",
                                style = MaterialTheme.typography.bodySmall,
                                color = ParchmentCream
                            )
                        }
                    }
                    Text("Manifest SHA-256: $manifestHash", style = MaterialTheme.typography.labelSmall, color = BurnishedGold)
                }
            }
        }
    }
}

@Composable
private fun ScreenHeader(title: String, backLabel: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("screen_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = backLabel, tint = BurnishedGold)
        }
        Text(title, style = MaterialTheme.typography.headlineSmall, color = ParchmentCream)
    }
}

@Composable
private fun SettingSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float> = 0f..1f,
    onChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = ParchmentCream)
            Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = ArcaneTeal)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = BurnishedGold, activeTrackColor = BurnishedGold)
        )
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().height(48.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = ParchmentCream)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
