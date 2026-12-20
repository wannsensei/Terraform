package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import com.example.domain.model.BiomeType
import com.example.domain.model.KingdomSite
import com.example.domain.model.WeatherType
import java.io.IOException

enum class RealSfx(val fileName: String) {
    SWORD_SLASH("sfx_sword_slash.wav"),
    SHIELD_BLOCK("sfx_shield_block.wav"),
    SPELL_CAST("sfx_spell_cast.wav"),
    COIN_TRADE("sfx_coin_trade.wav"),
    FORGE_HAMMER("sfx_forge_hammer.wav"),
    HARVEST("sfx_harvest.wav"),
    BUILD_WOOD("sfx_build_wood.wav"),
    BOSS_ROAR("sfx_boss_roar.wav"),
    QUEST_COMPLETE("sfx_quest_complete.wav"),
    FOOTSTEP_STONE("sfx_footstep_stone.wav"),
    PARCHMENT_OPEN("sfx_parchment_open.wav"),
    LEVEL_UP("sfx_level_up.wav")
}

/**
 * Streams genuine 44.1 kHz stereo WAV music & ambient beds straight from APK assets via MediaPlayer
 * (zero RAM decompression bloat!) and triggers crisp stereo foley SFX via SoundPool.
 * Falls back silently on headless JVM / Robolectric.
 */
class StreamingAudioManager(private val context: Context) {

    private var musicPlayer: MediaPlayer? = null
    private var ambiencePlayer: MediaPlayer? = null
    private var soundPool: SoundPool? = null
    private val sfxIds = HashMap<RealSfx, Int>()

    private var currentMusicFile: String? = null
    private var currentAmbienceFile: String? = null

    @Volatile var masterVol = 0.85f
    @Volatile var musicVol = 0.65f
    @Volatile var sfxVol = 0.90f
    @Volatile var ambienceVol = 0.65f
    @Volatile private var paused = false

    fun init() {
        if (soundPool != null) return
        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            soundPool = SoundPool.Builder()
                .setMaxStreams(8)
                .setAudioAttributes(attrs)
                .build()
                .also { pool ->
                    for (sfx in RealSfx.entries) {
                        try {
                            context.assets.openFd("audio/sfx/${sfx.fileName}").use { afd ->
                                sfxIds[sfx] = pool.load(afd, 1)
                            }
                        } catch (_: IOException) {
                            // Ignore missing SFX gracefully
                        }
                    }
                }
        }
    }

    fun updateSceneContext(
        inGame: Boolean,
        biome: BiomeType,
        weather: WeatherType,
        insideKingdom: KingdomSite?,
        bossActive: Boolean
    ) {
        val targetMusic = when {
            !inGame -> "music_kingdom_citadel.wav"
            bossActive -> "music_boss_battle.wav"
            insideKingdom != null -> "music_kingdom_citadel.wav"
            biome == BiomeType.SNOWY_TUNDRA -> "music_snowy_tundra.wav"
            biome == BiomeType.ALPINE_PEAKS -> "music_alpine_peaks.wav"
            biome == BiomeType.ARID_DESERT -> "music_arid_desert.wav"
            biome == BiomeType.VOLCANIC_CALDERA -> "music_volcanic_caldera.wav"
            biome == BiomeType.ARCANE_SANCTUARY -> "music_arcane_sanctuary.wav"
            else -> "music_temperate_forest.wav"
        }

        val targetAmb = when {
            weather == WeatherType.RAIN || weather == WeatherType.STORM || weather == WeatherType.ARCANE_STORM -> "amb_rain_storm.wav"
            insideKingdom != null -> "amb_hearth_tavern.wav"
            else -> "amb_forest_breeze.wav"
        }

        if (targetMusic != currentMusicFile) {
            currentMusicFile = targetMusic
            switchLoopingTrack(isMusic = true, path = "audio/music/$targetMusic")
        }
        if (targetAmb != currentAmbienceFile) {
            currentAmbienceFile = targetAmb
            switchLoopingTrack(isMusic = false, path = "audio/ambience/$targetAmb")
        }
        applyVolumes()
    }

    fun playSfx(sfx: RealSfx, pitch: Float = 1.0f) {
        if (paused) return
        val id = sfxIds[sfx] ?: return
        val vol = (masterVol * sfxVol).coerceIn(0f, 1f)
        if (vol <= 0.01f) return
        runCatching { soundPool?.play(id, vol, vol, 1, 0, pitch.coerceIn(0.75f, 1.3f)) }
    }

    fun applyVolumes() {
        val mv = (masterVol * musicVol).coerceIn(0f, 1f)
        val av = (masterVol * ambienceVol).coerceIn(0f, 1f)
        runCatching { musicPlayer?.setVolume(mv, mv) }
        runCatching { ambiencePlayer?.setVolume(av, av) }
    }

    private fun switchLoopingTrack(isMusic: Boolean, path: String) {
        if (isMusic) {
            runCatching { musicPlayer?.stop(); musicPlayer?.release() }
            musicPlayer = null
        } else {
            runCatching { ambiencePlayer?.stop(); ambiencePlayer?.release() }
            ambiencePlayer = null
        }
        runCatching {
            val afd = context.assets.openFd(path)
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(if (isMusic) AudioAttributes.CONTENT_TYPE_MUSIC else AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            mp.isLooping = true
            val vol = (masterVol * if (isMusic) musicVol else ambienceVol).coerceIn(0f, 1f)
            mp.setVolume(vol, vol)
            mp.prepare()
            if (!paused) mp.start()
            if (isMusic) musicPlayer = mp else ambiencePlayer = mp
        }
    }

    fun pause() {
        paused = true
        runCatching { if (musicPlayer?.isPlaying == true) musicPlayer?.pause() }
        runCatching { if (ambiencePlayer?.isPlaying == true) ambiencePlayer?.pause() }
    }

    fun resume() {
        paused = false
        applyVolumes()
        runCatching { if (musicPlayer != null && musicPlayer?.isPlaying == false) musicPlayer?.start() }
        runCatching { if (ambiencePlayer != null && ambiencePlayer?.isPlaying == false) ambiencePlayer?.start() }
    }

    fun release() {
        runCatching { musicPlayer?.stop(); musicPlayer?.release() }
        runCatching { ambiencePlayer?.stop(); ambiencePlayer?.release() }
        runCatching { soundPool?.release() }
        musicPlayer = null
        ambiencePlayer = null
        soundPool = null
        sfxIds.clear()
        currentMusicFile = null
        currentAmbienceFile = null
    }
}
