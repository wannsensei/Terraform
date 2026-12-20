package com.example.world

import kotlin.math.abs
import kotlin.math.floor

/**
 * Fast, pure-Kotlin deterministic noise engine for seamless multi-biome terrain.
 * Zero allocations on hot sampling paths.
 */
class DeterministicNoise(private val seed: Long) {

    private fun hash2(ix: Int, iz: Int, salt: Long): Double {
        var h = seed xor salt
        h = h xor (ix.toLong() * 0x9E3779B97F4A7C15UL.toLong())
        h = h xor (iz.toLong() * 0xBF58476D1CE4E5B9UL.toLong())
        h = (h xor (h ushr 30)) * 0xBF58476D1CE4E5B9UL.toLong()
        h = (h xor (h ushr 27)) * 0x94D049BB133111EBUL.toLong()
        h = h xor (h ushr 31)
        return (h and 0x7FFFFFFFFFFFFFFFL).toDouble() / Long.MAX_VALUE.toDouble()
    }

    private fun fade(t: Double): Double = t * t * t * (t * (t * 6.0 - 15.0) + 10.0)

    private fun lerp(a: Double, b: Double, t: Double): Double = a + (b - a) * t

    fun valueNoise(x: Double, z: Double, salt: Long = 0L): Double {
        val fx = floor(x)
        val fz = floor(z)
        val ix = fx.toInt()
        val iz = fz.toInt()
        val u = fade(x - fx)
        val v = fade(z - fz)

        val n00 = hash2(ix, iz, salt)
        val n10 = hash2(ix + 1, iz, salt)
        val n01 = hash2(ix, iz + 1, salt)
        val n11 = hash2(ix + 1, iz + 1, salt)
        return lerp(lerp(n00, n10, u), lerp(n01, n11, u), v) * 2.0 - 1.0
    }

    fun fbm(x: Double, z: Double, octaves: Int, lacunarity: Double = 2.03, gain: Double = 0.5, salt: Long = 0L): Double {
        var sum = 0.0
        var amp = 0.5
        var freq = 1.0
        var norm = 0.0
        for (i in 0 until octaves) {
            sum += valueNoise(x * freq, z * freq, salt + i * 7919L) * amp
            norm += amp
            freq *= lacunarity
            amp *= gain
        }
        return if (norm > 0.0) sum / norm else 0.0
    }

    fun ridged(x: Double, z: Double, octaves: Int, salt: Long = 0L): Double {
        var sum = 0.0
        var amp = 0.55
        var freq = 1.0
        var norm = 0.0
        for (i in 0 until octaves) {
            val n = 1.0 - abs(valueNoise(x * freq, z * freq, salt + i * 4871L))
            sum += n * n * amp
            norm += amp
            freq *= 2.07
            amp *= 0.5
        }
        return if (norm > 0.0) sum / norm else 0.0
    }

    fun deterministicUnit(cx: Int, cz: Int, index: Int, salt: Long): Float {
        var h = seed xor salt
        h = h xor (cx.toLong() * 0x517CC1B727220A95UL.toLong())
        h = h xor (cz.toLong() * 0x9E3779B97F4A7C15UL.toLong())
        h = h xor (index.toLong() * 0xD6E8FEB86659FD93UL.toLong())
        h = (h xor (h ushr 30)) * 0xBF58476D1CE4E5B9UL.toLong()
        h = (h xor (h ushr 27)) * 0x94D049BB133111EBUL.toLong()
        h = h xor (h ushr 31)
        return ((h and 0xFFFFFFL).toFloat() / 0xFFFFFFL.toFloat())
    }
}
