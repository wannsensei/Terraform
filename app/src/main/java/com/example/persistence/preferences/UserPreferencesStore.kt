package com.example.persistence.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.CameraMode
import com.example.domain.model.GraphicsTier
import com.example.localization.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "terrafold_settings")

data class UserSettings(
    val languageSelected: Boolean = false,
    val language: AppLanguage = AppLanguage.ID,
    val graphicsTier: GraphicsTier = GraphicsTier.HIGH,
    val defaultCamera: CameraMode = CameraMode.THIRD_PERSON,
    val cameraSensitivity: Float = 1.0f,
    val invertY: Boolean = false,
    val masterVolume: Float = 0.85f,
    val musicVolume: Float = 0.55f,
    val sfxVolume: Float = 0.85f,
    val ambienceVolume: Float = 0.72f,
    val controlScale: Float = 1.0f,
    val controlOpacity: Float = 0.86f,
    val textScale: Float = 1.0f,
    val highContrast: Boolean = false,
    val reducedMotion: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val showDiagnostics: Boolean = false
)

class UserPreferencesStore(private val context: Context) {
    private object Keys {
        val LANG_SELECTED = booleanPreferencesKey("lang_selected")
        val LANG_CODE = stringPreferencesKey("lang_code")
        val GRAPHICS = stringPreferencesKey("graphics_tier")
        val CAMERA = stringPreferencesKey("camera_mode")
        val CAM_SENS = floatPreferencesKey("camera_sens")
        val INVERT_Y = booleanPreferencesKey("invert_y")
        val VOL_MASTER = floatPreferencesKey("vol_master")
        val VOL_MUSIC = floatPreferencesKey("vol_music")
        val VOL_SFX = floatPreferencesKey("vol_sfx")
        val VOL_AMB = floatPreferencesKey("vol_amb")
        val CTRL_SCALE = floatPreferencesKey("ctrl_scale")
        val CTRL_OPACITY = floatPreferencesKey("ctrl_opacity")
        val TEXT_SCALE = floatPreferencesKey("text_scale")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val HAPTICS = booleanPreferencesKey("haptics")
        val DIAGNOSTICS = booleanPreferencesKey("diagnostics")
    }

    val settingsFlow: Flow<UserSettings> = context.settingsDataStore.data.map { p ->
        UserSettings(
            languageSelected = p[Keys.LANG_SELECTED] ?: false,
            language = AppLanguage.fromCode(p[Keys.LANG_CODE]),
            graphicsTier = GraphicsTier.fromId(p[Keys.GRAPHICS] ?: GraphicsTier.HIGH.id),
            defaultCamera = if (p[Keys.CAMERA] == CameraMode.FIRST_PERSON.name) CameraMode.FIRST_PERSON else CameraMode.THIRD_PERSON,
            cameraSensitivity = p[Keys.CAM_SENS] ?: 1.0f,
            invertY = p[Keys.INVERT_Y] ?: false,
            masterVolume = p[Keys.VOL_MASTER] ?: 0.85f,
            musicVolume = p[Keys.VOL_MUSIC] ?: 0.55f,
            sfxVolume = p[Keys.VOL_SFX] ?: 0.85f,
            ambienceVolume = p[Keys.VOL_AMB] ?: 0.72f,
            controlScale = p[Keys.CTRL_SCALE] ?: 1.0f,
            controlOpacity = p[Keys.CTRL_OPACITY] ?: 0.86f,
            textScale = p[Keys.TEXT_SCALE] ?: 1.0f,
            highContrast = p[Keys.HIGH_CONTRAST] ?: false,
            reducedMotion = p[Keys.REDUCED_MOTION] ?: false,
            hapticsEnabled = p[Keys.HAPTICS] ?: true,
            showDiagnostics = p[Keys.DIAGNOSTICS] ?: false
        )
    }

    suspend fun selectLanguage(language: AppLanguage) {
        context.settingsDataStore.edit { p ->
            p[Keys.LANG_SELECTED] = true
            p[Keys.LANG_CODE] = language.code
        }
    }

    suspend fun update(transform: (UserSettings) -> UserSettings) {
        context.settingsDataStore.edit { p ->
            val current = UserSettings(
                languageSelected = p[Keys.LANG_SELECTED] ?: false,
                language = AppLanguage.fromCode(p[Keys.LANG_CODE]),
                graphicsTier = GraphicsTier.fromId(p[Keys.GRAPHICS] ?: GraphicsTier.HIGH.id),
                defaultCamera = if (p[Keys.CAMERA] == CameraMode.FIRST_PERSON.name) CameraMode.FIRST_PERSON else CameraMode.THIRD_PERSON,
                cameraSensitivity = p[Keys.CAM_SENS] ?: 1.0f,
                invertY = p[Keys.INVERT_Y] ?: false,
                masterVolume = p[Keys.VOL_MASTER] ?: 0.85f,
                musicVolume = p[Keys.VOL_MUSIC] ?: 0.55f,
                sfxVolume = p[Keys.VOL_SFX] ?: 0.85f,
                ambienceVolume = p[Keys.VOL_AMB] ?: 0.72f,
                controlScale = p[Keys.CTRL_SCALE] ?: 1.0f,
                controlOpacity = p[Keys.CTRL_OPACITY] ?: 0.86f,
                textScale = p[Keys.TEXT_SCALE] ?: 1.0f,
                highContrast = p[Keys.HIGH_CONTRAST] ?: false,
                reducedMotion = p[Keys.REDUCED_MOTION] ?: false,
                hapticsEnabled = p[Keys.HAPTICS] ?: true,
                showDiagnostics = p[Keys.DIAGNOSTICS] ?: false
            )
            val next = transform(current)
            p[Keys.LANG_SELECTED] = next.languageSelected
            p[Keys.LANG_CODE] = next.language.code
            p[Keys.GRAPHICS] = next.graphicsTier.id
            p[Keys.CAMERA] = next.defaultCamera.name
            p[Keys.CAM_SENS] = next.cameraSensitivity
            p[Keys.INVERT_Y] = next.invertY
            p[Keys.VOL_MASTER] = next.masterVolume
            p[Keys.VOL_MUSIC] = next.musicVolume
            p[Keys.VOL_SFX] = next.sfxVolume
            p[Keys.VOL_AMB] = next.ambienceVolume
            p[Keys.CTRL_SCALE] = next.controlScale
            p[Keys.CTRL_OPACITY] = next.controlOpacity
            p[Keys.TEXT_SCALE] = next.textScale
            p[Keys.HIGH_CONTRAST] = next.highContrast
            p[Keys.REDUCED_MOTION] = next.reducedMotion
            p[Keys.HAPTICS] = next.hapticsEnabled
            p[Keys.DIAGNOSTICS] = next.showDiagnostics
        }
    }
}
