package com.example.localization

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val badge: String
) {
    ID("id", "Bahasa Indonesia", "Indonesian", "ID"),
    EN("en", "English", "English", "EN"),
    JA("ja", "日本語", "Japanese", "JP"),
    ES("es", "Español", "Spanish", "ES"),
    ZH("zh", "中文 (简体)", "Simplified Chinese", "ZH"),
    FR("fr", "Français", "French", "FR");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ID
    }
}

data class LocalizedStrings(
    val appTitle: String,
    val tagline: String,
    val chooseLanguageTitle: String,
    val chooseLanguageSubtitle: String,
    val confirmAndEnter: String,
    val canChangeInSettings: String,
    // Loading stages
    val loadingManifest: String,
    val loadingAudio: String,
    val loadingDatabase: String,
    val loadingBiomes: String,
    val loadingChunks: String,
    val loadingTipPrefix: String,
    val loadingTips: List<String>,
    // Main menu
    val menuContinue: String,
    val menuNewWorld: String,
    val menuLoadWorld: String,
    val menuSettings: String,
    val menuCredits: String,
    val menuExit: String,
    val noSavedWorldHint: String,
    val versionPrefix: String,
    // World create & browser
    val newWorldTitle: String,
    val worldNameLabel: String,
    val worldNameDefault: String,
    val worldSeedLabel: String,
    val randomizeSeed: String,
    val difficultyLabel: String,
    val diffExplorer: String,
    val diffBalanced: String,
    val diffHarsh: String,
    val biomePreviewTitle: String,
    val createAndEnter: String,
    val backLabel: String,
    val loadWorldTitle: String,
    val emptyWorldsTitle: String,
    val emptyWorldsHint: String,
    val exportWorld: String,
    val importWorld: String,
    val deleteWorld: String,
    val deleteConfirmTitle: String,
    val deleteConfirmBody: String,
    val cancel: String,
    val confirm: String,
    val integrityOk: String,
    val integrityBackup: String,
    val integrityError: String,
    val recoverBackup: String,
    // Settings & Credits
    val settingsTitle: String,
    val tabGeneral: String,
    val tabGraphics: String,
    val tabAudio: String,
    val tabControls: String,
    val tabAccessibility: String,
    val languageLabel: String,
    val graphicsTierLabel: String,
    val tierLow: String,
    val tierMedium: String,
    val tierHigh: String,
    val tierUltra: String,
    val cameraModeLabel: String,
    val firstPerson: String,
    val thirdPerson: String,
    val cameraSensitivity: String,
    val invertYAxis: String,
    val masterVolume: String,
    val musicVolume: String,
    val sfxVolume: String,
    val ambienceVolume: String,
    val controlScale: String,
    val controlOpacity: String,
    val textScaleLabel: String,
    val highContrastLabel: String,
    val reducedMotionLabel: String,
    val hapticsLabel: String,
    val diagnosticsLabel: String,
    val creditsTitle: String,
    val creditsBody: String,
    val creditsTechTitle: String,
    val creditsTechBody: String,
    // HUD & Actions
    val hudHealth: String,
    val hudStamina: String,
    val hudHunger: String,
    val hudHydration: String,
    val hudTemp: String,
    val hudEssence: String,
    val hudAnomaly: String,
    val hudDay: String,
    val btnInteract: String,
    val btnAttack: String,
    val btnCast: String,
    val btnBlock: String,
    val btnDodge: String,
    val btnJump: String,
    val btnBuild: String,
    val btnCamera: String,
    val btnSave: String,
    val btnResume: String,
    val btnQuitMenu: String,
    val pauseTitle: String,
    val savedToast: String,
    val saveErrorToast: String,
    // In-game menu tabs
    val tabInventory: String,
    val tabCraft: String,
    val tabBuild: String,
    val tabAtlas: String,
    val tabEcology: String,
    val tabMarket: String,
    val tabChronicle: String,
    val tabSkills: String,
    // Gameplay feedback
    val useItem: String,
    val equipItem: String,
    val craftAction: String,
    val experimentalCraft: String,
    val materialProperties: String,
    val placeAction: String,
    val exitBuild: String,
    val buildValid: String,
    val buildInvalid: String,
    val buyAction: String,
    val sellAction: String,
    val reputationLabel: String,
    val coinsLabel: String,
    val stockLabel: String,
    val demandLabel: String,
    val spellLabel: String,
    val questCompleted: String,
    val biomeDiscovered: String,
    val playerDefeatedTitle: String,
    val respawnAction: String,
    // Diagnostic labels
    val diagTitle: String,
    val diagActiveChunks: String,
    val diagSimBudget: String,
    val diagSha: String,
    val diagCrypto: String
)

object Localization {
    fun get(language: AppLanguage): LocalizedStrings = when (language) {
        AppLanguage.ID -> StringsCatalogA.ID
        AppLanguage.EN -> StringsCatalogA.EN
        AppLanguage.JA -> StringsCatalogA.JA
        AppLanguage.ES -> StringsCatalogB.ES
        AppLanguage.ZH -> StringsCatalogB.ZH
        AppLanguage.FR -> StringsCatalogB.FR
    }
}
