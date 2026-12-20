package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.domain.model.BiomeType
import com.example.domain.model.WeatherType
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class SfxType { CLICK, STEP, HARVEST, STRIKE, CAST, BUILD, TRADE, ALERT, SAVE }

private data class ActiveTone(
    val freqStart: Float,
    val freqEnd: Float,
    val durationSamples: Int,
    var cursor: Int = 0,
    val gain: Float = 0.25f,
    val noiseMix: Float = 0f
)

/**
 * Real-time procedural PCM synthesizer powered by AudioTrack.
 * Generates biome-adaptive ambience, weather noise, subtle musical chords, and SFX
 * with separate Master / Music / SFX / Ambience mixers and zero external MP3 dependencies.
 */
class ProceduralAudioEngine {
    private val sampleRate = 22050
    private var thread: Thread? = null
    @Volatile private var running = false
    @Volatile private var paused = false

    @Volatile var masterVol = 0.85f
    @Volatile var musicVol = 0.55f
    @Volatile var sfxVol = 0.85f
    @Volatile var ambienceVol = 0.72f
    @Volatile var currentBiome = BiomeType.TEMPERATE_FOREST
    @Volatile var currentWeather = WeatherType.CLEAR
    @Volatile var inGame = false

    private val pendingSfx = ConcurrentLinkedQueue<ActiveTone>()
    private val activeSfx = mutableListOf<ActiveTone>()
    private val rng = Random(77)

    fun start() {
        if (running) return
        running = true
        thread = Thread({ runAudioLoop() }, "TerrafoldAudioSynth").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY
            start()
        }
    }

    fun pause() { paused = true }
    fun resume() { paused = false }

    fun release() {
        running = false
        runCatching { thread?.join(250) }
        thread = null
    }

    fun triggerSfx(type: SfxType) {
        if (!running || paused) return
        val tone = when (type) {
            SfxType.CLICK -> ActiveTone(520f, 380f, sampleRate / 22, gain = 0.16f)
            SfxType.STEP -> {
                val base = when (currentBiome) {
                    BiomeType.SNOWY_TUNDRA -> 240f
                    BiomeType.ALPINE_PEAKS, BiomeType.VOLCANIC_CALDERA -> 160f
                    BiomeType.WETLAND_RIVER -> 300f
                    else -> 125f
                }
                ActiveTone(base, base * 0.55f, sampleRate / 18, gain = 0.14f, noiseMix = 0.65f)
            }
            SfxType.HARVEST -> ActiveTone(330f, 590f, sampleRate / 8, gain = 0.22f, noiseMix = 0.2f)
            SfxType.STRIKE -> ActiveTone(190f, 68f, sampleRate / 7, gain = 0.30f, noiseMix = 0.55f)
            SfxType.CAST -> ActiveTone(420f, 980f, sampleRate / 3, gain = 0.24f, noiseMix = 0.15f)
            SfxType.BUILD -> ActiveTone(160f, 110f, sampleRate / 6, gain = 0.26f, noiseMix = 0.35f)
            SfxType.TRADE -> ActiveTone(660f, 990f, sampleRate / 5, gain = 0.20f)
            SfxType.ALERT -> ActiveTone(220f, 180f, sampleRate / 4, gain = 0.24f)
            SfxType.SAVE -> ActiveTone(440f, 660f, sampleRate / 4, gain = 0.18f)
        }
        pendingSfx.offer(tone)
    }

    private fun runAudioLoop() {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(minBuf)
                .build()
        }.getOrNull() ?: return

        val chunkSize = 512
        val buffer = ShortArray(chunkSize)
        var phasePad = 0.0
        var phaseHarm = 0.0
        var noiseLp = 0f
        var sampleCounter = 0L

        val pentatonic = floatArrayOf(146.83f, 174.61f, 196.0f, 220.0f, 261.63f) // D minor pentatonic

        try {
            track.play()
            while (running) {
                if (paused) {
                    Thread.sleep(40)
                    continue
                }
                while (true) {
                    val next = pendingSfx.poll() ?: break
                    if (activeSfx.size < 12) activeSfx.add(next)
                }

                val master = masterVol.coerceIn(0f, 1f)
                val ambGain = ambienceVol.coerceIn(0f, 1f) * if (inGame) 0.11f else 0.05f
                val musGain = musicVol.coerceIn(0f, 1f) * 0.065f
                val sfxGain = sfxVol.coerceIn(0f, 1f)

                val chordIdx = ((sampleCounter / (sampleRate * 6L)) % pentatonic.size).toInt()
                val rootFreq = pentatonic[chordIdx] * if (currentBiome == BiomeType.ARCANE_SANCTUARY) 1.25f else 1.0f
                val weatherNoiseBoost = when (currentWeather) {
                    WeatherType.STORM, WeatherType.ARCANE_STORM -> 2.1f
                    WeatherType.RAIN -> 1.6f
                    WeatherType.SNOW, WeatherType.ASHFALL -> 1.15f
                    WeatherType.CLEAR -> 0.55f
                }

                for (i in 0 until chunkSize) {
                    // Filtered noise wind/rain ambience
                    val white = rng.nextFloat() * 2f - 1f
                    val filterCoeff = if (currentWeather == WeatherType.RAIN || currentWeather == WeatherType.STORM) 0.24f else 0.045f
                    noiseLp += (white - noiseLp) * filterCoeff
                    val ambSample = noiseLp * ambGain * weatherNoiseBoost

                    // Gentle ambient fantasy harmonic pad
                    phasePad += 2.0 * PI * rootFreq / sampleRate
                    phaseHarm += 2.0 * PI * (rootFreq * 1.5) / sampleRate
                    val breath = (0.55 + 0.45 * sin(sampleCounter * 0.00008)).toFloat()
                    val musSample = ((sin(phasePad) * 0.65 + sin(phaseHarm) * 0.35).toFloat()) * musGain * breath

                    // Mix active SFX tones
                    var sfxSample = 0f
                    val iter = activeSfx.iterator()
                    while (iter.hasNext()) {
                        val t = iter.next()
                        val progress = t.cursor.toFloat() / t.durationSamples.coerceAtLeast(1)
                        val env = (1f - progress) * (if (progress < 0.08f) progress / 0.08f else 1f)
                        val freq = t.freqStart + (t.freqEnd - t.freqStart) * progress
                        val osc = sin(2.0 * PI * freq * t.cursor / sampleRate).toFloat()
                        val n = (rng.nextFloat() * 2f - 1f)
                        sfxSample += (osc * (1f - t.noiseMix) + n * t.noiseMix) * env * t.gain * sfxGain
                        t.cursor++
                        if (t.cursor >= t.durationSamples) iter.remove()
                    }

                    val mixed = ((ambSample + musSample + sfxSample) * master).coerceIn(-0.98f, 0.98f)
                    buffer[i] = (mixed * 32767f).toInt().toShort()
                    sampleCounter++
                }
                track.write(buffer, 0, chunkSize)
            }
        } catch (_: Throwable) {
            // Audio device unavailable on headless JVM; keep app alive gracefully
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }
}
