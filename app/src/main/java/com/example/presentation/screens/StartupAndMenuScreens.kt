package com.example.presentation.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.localization.AppLanguage
import com.example.localization.Localization
import com.example.localization.LocalizedStrings
import com.example.runtime.LoadingState
import com.example.ui.theme.ArcaneTeal
import com.example.ui.theme.BasaltBorder
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CharcoalMoss
import com.example.ui.theme.ElevatedBasalt
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.SageMuted

@Composable
fun LanguageGateScreen(
    initialLanguage: AppLanguage,
    onConfirmLanguage: (AppLanguage) -> Unit
) {
    var selected by remember { mutableStateOf(initialLanguage) }
    val strings = Localization.get(selected)

    Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid)) {
        Image(
            painter = painterResource(id = R.drawable.img_menu_backdrop),
            contentDescription = stringResource(id = R.string.cd_menu_backdrop),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().alpha(0.38f)
        )
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    colors = listOf(Color(0x990B1211), Color(0xEC070C0B)),
                    radius = 1200f
                )
            )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 32.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.Language, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(26.dp))
                    Text(
                        text = strings.chooseLanguageTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = ParchmentCream
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.chooseLanguageSubtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = SageMuted
                )
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth().weight(1f, fill = false).padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(AppLanguage.entries) { lang ->
                    val isSel = lang == selected
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .testTag("lang_card_${lang.code}")
                            .clickable { selected = lang },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSel) ElevatedBasalt else CharcoalMoss.copy(alpha = 0.86f),
                        border = BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) BurnishedGold else BasaltBorder)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(
                                    modifier = Modifier.size(36.dp).clip(CircleShape).background(if (isSel) BurnishedGold else BasaltBorder),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = lang.badge,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSel) ObsidianVoid else ParchmentCream
                                    )
                                }
                                Column {
                                    Text(lang.nativeName, style = MaterialTheme.typography.titleMedium, color = ParchmentCream, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(lang.englishName, style = MaterialTheme.typography.bodySmall, color = SageMuted, maxLines = 1)
                                }
                            }
                            if (isSel) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = { onConfirmLanguage(selected) },
                    modifier = Modifier.widthIn(min = 260.dp).height(50.dp).testTag("lang_confirm_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianVoid)
                ) {
                    Text(strings.confirmAndEnter, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
                Text(strings.canChangeInSettings, style = MaterialTheme.typography.bodySmall, color = SageMuted)
            }
        }
    }
}

@Composable
fun SplashScreen(strings: LocalizedStrings) {
    val inf = rememberInfiniteTransition(label = "splash")
    val pulse by inf.animateFloat(
        initialValue = 0.94f, targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    Box(
        modifier = Modifier.fillMaxSize().background(ObsidianVoid),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(id = R.drawable.ic_terrafold_fg),
                contentDescription = stringResource(id = R.string.cd_emblem),
                modifier = Modifier.size(116.dp).scale(pulse).clip(CircleShape)
            )
            Spacer(Modifier.height(14.dp))
            Text(strings.appTitle, style = MaterialTheme.typography.displayLarge, color = BurnishedGold)
            Spacer(Modifier.height(6.dp))
            Text(strings.tagline, style = MaterialTheme.typography.bodyLarge, color = SageMuted)
        }
    }
}

@Composable
fun LoadingScreen(loading: LoadingState, strings: LocalizedStrings) {
    val tip = strings.loadingTips.getOrNull(loading.tipIndex % strings.loadingTips.size.coerceAtLeast(1)).orEmpty()
    Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid)) {
        Image(
            painter = painterResource(id = R.drawable.img_loading_vista),
            contentDescription = stringResource(id = R.string.cd_loading_vista),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().alpha(0.62f)
        )
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0x55070C0B), Color(0xBB070C0B), Color(0xEE070C0B)))
            )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 44.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.appTitle, style = MaterialTheme.typography.headlineMedium, color = BurnishedGold)
                    Text(loading.statusText, style = MaterialTheme.typography.bodyLarge, color = ParchmentCream)
                }
                Text(
                    text = "${(loading.progress * 100f).toInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = ArcaneTeal
                )
            }
            LinearProgressIndicator(
                progress = { loading.progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp)),
                color = BurnishedGold,
                trackColor = CharcoalMoss
            )
            Text(
                text = "${strings.loadingTipPrefix}: $tip",
                style = MaterialTheme.typography.bodySmall,
                color = SageMuted,
                maxLines = 2
            )
        }
    }
}

@Composable
fun MainMenuScreen(
    strings: LocalizedStrings,
    hasSavedWorld: Boolean,
    manifestHash: String,
    onContinue: () -> Unit,
    onNewWorld: () -> Unit,
    onLoadWorld: () -> Unit,
    onSettings: () -> Unit,
    onCredits: () -> Unit,
    onExit: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid)) {
        Image(
            painter = painterResource(id = R.drawable.img_menu_backdrop),
            contentDescription = stringResource(id = R.string.cd_menu_backdrop),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Left vignette gradient for high-contrast asymmetric menu column
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.horizontalGradient(
                    0.0f to Color(0xF0070C0B),
                    0.46f to Color(0xCC0B1211),
                    0.82f to Color(0x330B1211),
                    1.0f to Color(0x55070C0B)
                )
            )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 32.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.widthIn(min = 250.dp, max = 330.dp).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_terrafold_fg),
                            contentDescription = stringResource(id = R.string.cd_emblem),
                            modifier = Modifier.size(38.dp).clip(CircleShape)
                        )
                        Text(strings.appTitle, style = MaterialTheme.typography.displayMedium, color = BurnishedGold)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(strings.tagline, style = MaterialTheme.typography.bodySmall, color = SageMuted)
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (hasSavedWorld) {
                        Button(
                            onClick = onContinue,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("menu_continue_button"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianVoid)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.menuContinue, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                    MenuActionRow(strings.menuNewWorld, Icons.Default.AddCircleOutline, "menu_new_world_button", primary = !hasSavedWorld, onClick = onNewWorld)
                    MenuActionRow(strings.menuLoadWorld, Icons.Default.FolderOpen, "menu_load_world_button", onClick = onLoadWorld)
                    MenuActionRow(strings.menuSettings, Icons.Default.Settings, "menu_settings_button", onClick = onSettings)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onCredits,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("menu_credits_button"),
                            border = BorderStroke(1.dp, BasaltBorder),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = SageMuted, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.menuCredits, color = ParchmentCream, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onExit,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("menu_exit_button"),
                            border = BorderStroke(1.dp, BasaltBorder),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = SageMuted, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.menuExit, color = ParchmentCream, maxLines = 1)
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ArcaneTeal, modifier = Modifier.size(14.dp))
                    Text(
                        text = "${strings.versionPrefix} · SHA-256 ${manifestHash.take(10)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SageMuted
                    )
                }
            }

            // Right subtle realm telemetry card
            Surface(
                modifier = Modifier.align(Alignment.Bottom).widthIn(max = 260.dp),
                shape = RoundedCornerShape(14.dp),
                color = CharcoalMoss.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, BasaltBorder.copy(alpha = 0.8f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (hasSavedWorld) "2D 3/4 Engine · AES-256-GCM" else strings.noSavedWorldHint,
                        style = MaterialTheme.typography.labelMedium,
                        color = ArcaneTeal
                    )
                    Text(
                        text = "8 Biomes · 75 Painted Assets · 23 WAV Tracks",
                        style = MaterialTheme.typography.bodySmall,
                        color = ParchmentCream
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuActionRow(
    label: String,
    icon: ImageVector,
    tag: String,
    primary: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag(tag).clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = if (primary) BurnishedGold else CharcoalMoss.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, if (primary) BurnishedGold else BasaltBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = if (primary) ObsidianVoid else BurnishedGold, modifier = Modifier.size(19.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (primary) FontWeight.Bold else FontWeight.SemiBold,
                color = if (primary) ObsidianVoid else ParchmentCream
            )
        }
    }
}
