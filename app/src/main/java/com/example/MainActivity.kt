package com.example

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.localization.Localization
import com.example.presentation.hud.TerrafoldGameScreen
import com.example.presentation.screens.CharacterCreatorScreen
import com.example.presentation.screens.CreditsScreen
import com.example.presentation.screens.LanguageGateScreen
import com.example.presentation.screens.LoadWorldScreen
import com.example.presentation.screens.LoadingScreen
import com.example.presentation.screens.MainMenuScreen
import com.example.presentation.screens.NewWorldScreen
import com.example.presentation.screens.SettingsScreen
import com.example.presentation.screens.SplashScreen
import com.example.runtime.AppScreen
import com.example.runtime.TerrafoldViewModel
import com.example.ui.theme.TerrafoldTheme

import androidx.fragment.app.FragmentActivity
import com.badlogic.gdx.backends.android.AndroidFragmentApplication

class MainActivity : FragmentActivity(), AndroidFragmentApplication.Callbacks {
    private val vm: TerrafoldViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBarsForImmersiveGame()

        setContent {
            val settings by vm.settings.collectAsStateWithLifecycle()
            TerrafoldTheme(textScale = settings.textScale, highContrast = settings.highContrast) {
                TerrafoldRoot(
                    vm = vm,
                    onExitApp = { finish() }
                )
            }
        }
    }

    private fun hideSystemBarsForImmersiveGame() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun exit() {
        finish()
    }

    override fun onPause() {
        vm.onHostPause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        hideSystemBarsForImmersiveGame()
        vm.onHostResume()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        vm.onTrimMemory(level)
    }
}

@Composable
private fun TerrafoldRoot(
    vm: TerrafoldViewModel,
    onExitApp: () -> Unit
) {
    val screen by vm.screen.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val worlds by vm.worldSlots.collectAsStateWithLifecycle()
    val hud by vm.hud.collectAsStateWithLifecycle()
    val manifestHash by vm.manifestHash.collectAsStateWithLifecycle()
    val strings = Localization.get(settings.language)

    var pendingExportWorldId by remember { mutableStateOf<String?>(null) }

    val context = androidx.compose.ui.platform.LocalContext.current
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val id = pendingExportWorldId
        if (uri != null && id != null) {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                vm.exportWorldToStream(id, out)
            }
        }
        pendingExportWorldId = null
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            context.contentResolver.openInputStream(uri)?.use { input ->
                vm.importWorldFromStream(input)
            }
        }
    }

    // Consistent Android Back navigation across all secondary screens & overlays
    BackHandler(enabled = screen != AppScreen.MAIN_MENU && screen != AppScreen.LANGUAGE_GATE && screen != AppScreen.SPLASH) {
        vm.navigateBack()
    }

    AnimatedContent(
        targetState = screen,
        transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
        label = "screen_transition"
    ) { current ->
        when (current) {
            AppScreen.LANGUAGE_GATE -> LanguageGateScreen(
                initialLanguage = settings.language,
                onConfirmLanguage = { vm.confirmFirstLaunchLanguage(it) }
            )
            AppScreen.SPLASH -> SplashScreen(strings = strings)
            AppScreen.LOADING -> LoadingScreen(loading = loading, strings = strings)
            AppScreen.MAIN_MENU -> MainMenuScreen(
                strings = strings,
                hasSavedWorld = worlds.isNotEmpty(),
                manifestHash = manifestHash,
                onContinue = { vm.continueLatestWorld() },
                onNewWorld = { vm.navigateTo(AppScreen.NEW_WORLD) },
                onLoadWorld = { vm.navigateTo(AppScreen.LOAD_WORLD) },
                onSettings = { vm.navigateTo(AppScreen.SETTINGS) },
                onCredits = { vm.navigateTo(AppScreen.CREDITS) },
                onExit = onExitApp
            )
            AppScreen.NEW_WORLD -> NewWorldScreen(
                strings = strings,
                language = settings.language,
                onCreate = { name, seed, diff -> vm.prepareNewWorldDraft(name, seed, diff) },
                onBack = { vm.navigateBack() }
            )
            AppScreen.CHARACTER_CREATOR -> CharacterCreatorScreen(
                language = settings.language,
                onStartAdventure = { heroName, heroClass, cloakColor ->
                    vm.confirmCreateWorldWithHero(heroName, heroClass, cloakColor)
                },
                onBack = { vm.navigateBack() }
            )
            AppScreen.LOAD_WORLD -> LoadWorldScreen(
                strings = strings,
                worlds = worlds,
                onLoad = { vm.loadWorldById(it) },
                onDelete = { vm.deleteWorld(it) },
                onExportClick = { id ->
                    pendingExportWorldId = id
                    exportLauncher.launch("terrafold_${id}.json")
                },
                onImportClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                onBack = { vm.navigateBack() }
            )
            AppScreen.SETTINGS -> SettingsScreen(
                strings = strings,
                settings = settings,
                onLanguageChange = { vm.changeLanguage(it) },
                onUpdateSettings = { vm.updateSettings(it) },
                onBack = { vm.navigateBack() }
            )
            AppScreen.CREDITS -> CreditsScreen(
                strings = strings,
                manifestHash = manifestHash,
                assetManifest = hud.assetManifest,
                onBack = { vm.navigateBack() }
            )
            AppScreen.PLAYING -> TerrafoldGameScreen(
                vm = vm,
                hud = hud,
                settings = settings,
                strings = strings
            )
        }
    }
}
