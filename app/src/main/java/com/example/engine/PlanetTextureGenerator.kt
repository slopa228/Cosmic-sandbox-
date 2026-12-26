package com.example.engine

import android.graphics.Bitmap
import android.graphics.Color
import com.example.data.PlanetArchetype
import com.example.data.PlanetDefinition
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Generates crisp, seamless equirectangular textures for all 18 planet archetypes,
 * plus cloud layers and planetary rings, directly on-device with zero external downloads.
 */
object PlanetTextureGenerator {

    fun generatePlanetBitmap(planet: PlanetDefinition, width: Int): Bitmap {
        val w = width.coerceIn(192, 768)
        val h = w / 2
        val pixels = IntArray(w * h)
        val seed = planet.seed

        val baseR = ((planet.baseColorArgb shr 16) and 0xFF).toInt()
        val baseG = ((planet.baseColorArgb shr 8) and 0xFF).toInt()
        val baseB = (planet.baseColorArgb and 0xFF).toInt()

        val secR = ((planet.secondaryColorArgb shr 16) and 0xFF).toInt()
        val secG = ((planet.secondaryColorArgb shr 8) and 0xFF).toInt()
        val secB = (planet.secondaryColorArgb and 0xFF).toInt()

        for (y in 0 until h) {
            val v = y.toFloat() / (h - 1).coerceAtLeast(1)
            val lat = (v - 0.5f) * PI.toFloat() // -pi/2 .. pi/2
            val cosLat = cos(lat)
            val sinLat = sin(lat)
            val polar = abs(sinLat)

            for (x in 0 until w) {
                val u = x.toFloat() / w
                val lon = u * 2f * PI.toFloat()
                // Seamless 3D unit sphere sample coordinates!
                val sx = cosLat * cos(lon)
                val sy = sinLat
                val sz = cosLat * sin(lon)

                val n1 = fbm3(sx * 2.2f, sy * 2.2f, sz * 2.2f, seed, 4)
                val n2 = fbm3(sx * 5.1f + 3.7f, sy * 5.1f, sz * 5.1f - 2.1f, seed + 17, 3)

                val color = when (planet.archetype) {
                    PlanetArchetype.EARTH -> {
                        val height = n1 * 0.78f + n2 * 0.22f
                        val seaLevel = 0.49f - (planet.waterLevel - 0.71f) * 0.35f
                        when {
                            polar > 0.87f + (n2 - 0.5f) * 0.14f -> rgb(232, 244, 252)
                            height < seaLevel -> {
                                val depth = ((seaLevel - height) / seaLevel).coerceIn(0f, 1f)
                                lerpRgb(18, 92, 196, 8, 34, 96, depth)
                            }
                            height < seaLevel + 0.035f -> rgb(212, 196, 134) // shoreline sand
                            height > 0.72f -> lerpRgb(138, 128, 118, 245, 248, 252, ((height - 0.72f) / 0.22f).coerceIn(0f, 1f))
                            polar > 0.58f -> lerpRgb(52, 136, 72, 115, 138, 96, ((polar - 0.58f) / 0.28f).coerceIn(0f, 1f))
                            n2 > 0.62f && abs(sinLat) < 0.42f -> lerpRgb(198, 174, 118, 166, 132, 78, ((n2 - 0.62f) * 2.5f).coerceIn(0f, 1f))
                            else -> lerpRgb(36, 118, 62, 78, 148, 72, ((height - seaLevel) * 2.6f).coerceIn(0f, 1f))
                        }
                    }

                    PlanetArchetype.MARS -> {
                        if (polar > 0.89f + (n2 - 0.5f) * 0.1f) {
                            rgb(238, 232, 224)
                        } else {
                            val crater = craterNoise(sx, sy, sz, seed, 6.0f)
                            val dust = (n1 * 0.7f + n2 * 0.3f - crater * 0.25f).coerceIn(0f, 1f)
                            lerpRgb(108, 42, 24, 212, 108, 64, dust)
                        }
                    }

                    PlanetArchetype.VENUS -> {
                        val band = sin(sy * 8f + n1 * 4.5f) * 0.5f + 0.5f
                        val mix = (band * 0.6f + n2 * 0.4f).coerceIn(0f, 1f)
                        lerpRgb(166, 114, 48, 238, 206, 132, mix)
                    }

                    PlanetArchetype.MERCURY -> {
                        val crater = craterNoise(sx, sy, sz, seed, 7.5f)
                        val t = (n1 * 0.55f + n2 * 0.35f - crater * 0.35f).coerceIn(0f, 1f)
                        lerpRgb(74, 70, 68, 172, 166, 158, t)
                    }

                    PlanetArchetype.JUPITER -> {
                        val warp = n1 * 0.22f + n2 * 0.08f
                        val yBand = sy + warp
                        val b1 = sin(yBand * 16f) * 0.5f + 0.5f
                        val b2 = cos(yBand * 27f + n2 * 1.4f) * 0.5f + 0.5f
                        var c = lerpRgb(142, 82, 52, 230, 206, 168, b1)
                        c = lerpRgb(
                            Color.red(c), Color.green(c), Color.blue(c),
                            186, 118, 72, b2 * 0.45f
                        )
                        // Great Red Spot
                        val dx = (u - 0.36f) * 2.2f
                        val dy = (v - 0.62f) * 4.6f
                        val spotDist = sqrt(dx * dx + dy * dy)
                        if (spotDist < 0.22f) {
                            val st = (1f - spotDist / 0.22f).pow(0.75f)
                            val swirl = 0.7f + 0.3f * sin(spotDist * 38f)
                            c = lerpRgb(
                                Color.red(c), Color.green(c), Color.blue(c),
                                (212 * swirl).toInt(), (74 * swirl).toInt(), (48 * swirl).toInt(),
                                st * 0.9f
                            )
                        }
                        c
                    }

                    PlanetArchetype.SATURN -> {
                        val yBand = sy + n1 * 0.1f
                        val b1 = sin(yBand * 18f) * 0.5f + 0.5f
                        val b2 = sin(yBand * 34f) * 0.5f + 0.5f
                        val mix = (b1 * 0.65f + b2 * 0.25f + n2 * 0.1f).coerceIn(0f, 1f)
                        lerpRgb(166, 142, 98, 238, 222, 178, mix)
                    }

                    PlanetArchetype.URANUS -> {
                        val band = sin(sy * 8f + n1 * 0.8f) * 0.5f + 0.5f
                        lerpRgb(72, 178, 198, 168, 236, 245, (band * 0.6f + n2 * 0.4f).coerceIn(0f, 1f))
                    }

                    PlanetArchetype.NEPTUNE -> {
                        val band = sin(sy * 12f + n1 * 1.8f) * 0.5f + 0.5f
                        val streak = if (n2 > 0.74f && abs(sy) < 0.5f) 0.55f else 0f
                        val base = lerpRgb(24, 58, 164, 72, 132, 246, (band * 0.7f + n1 * 0.3f).coerceIn(0f, 1f))
                        lerpRgb(Color.red(base), Color.green(base), Color.blue(base), 205, 230, 255, streak)
                    }

                    PlanetArchetype.MOON -> {
                        val maria = if (n1 < 0.44f) 0.4f else 1.0f
                        val crater = craterNoise(sx, sy, sz, seed, 8.2f)
                        val t = ((n2 * 0.5f + 0.35f) * maria - crater * 0.28f).coerceIn(0f, 1f)
                        lerpRgb(68, 70, 76, 198, 200, 206, t)
                    }

                    PlanetArchetype.PLUTO -> {
                        val dx = (u - 0.52f) * 2.5f
                        val dy = (v - 0.52f) * 3.0f
                        val heart = sqrt(dx * dx + dy * dy)
                        val base = lerpRgb(124, 92, 82, 212, 192, 172, (n1 * 0.65f + n2 * 0.35f).coerceIn(0f, 1f))
                        if (heart < 0.28f) {
                            lerpRgb(Color.red(base), Color.green(base), Color.blue(base), 238, 230, 218, (1f - heart / 0.28f).pow(0.6f))
                        } else base
                    }

                    PlanetArchetype.SUN -> {
                        val gran = (n1 * 0.5f + n2 * 0.5f).coerceIn(0f, 1f)
                        val flare = gran.pow(0.75f)
                        when {
                            flare > 0.72f -> lerpRgb(255, 198, 42, 255, 250, 205, ((flare - 0.72f) / 0.28f).coerceIn(0f, 1f))
                            flare > 0.35f -> lerpRgb(234, 88, 12, 255, 198, 42, ((flare - 0.35f) / 0.37f).coerceIn(0f, 1f))
                            else -> lerpRgb(168, 36, 6, 234, 88, 12, (flare / 0.35f).coerceIn(0f, 1f))
                        }
                    }

                    PlanetArchetype.VOLCANIC -> {
                        val ridge = abs(n2 - 0.5f) * 2f
                        if (ridge < 0.14f) {
                            lerpRgb(255, 224, 84, 255, 68, 18, (ridge / 0.14f).coerceIn(0f, 1f))
                        } else {
                            lerpRgb(32, 24, 24, 84, 42, 34, (n1 * 0.85f).coerceIn(0f, 1f))
                        }
                    }

                    PlanetArchetype.ICE -> {
                        val crack = abs(n2 - 0.5f) * 2f
                        if (crack < 0.11f) {
                            lerpRgb(18, 118, 182, 115, 212, 246, (crack / 0.11f).coerceIn(0f, 1f))
                        } else {
                            lerpRgb(162, 214, 242, 244, 250, 255, (n1 * 0.8f + 0.15f).coerceIn(0f, 1f))
                        }
                    }

                    PlanetArchetype.OCEAN -> {
                        val t = (n1 * 0.7f + n2 * 0.3f).coerceIn(0f, 1f)
                        when {
                            polar > 0.90f -> rgb(224, 244, 255)
                            t > 0.79f -> lerpRgb(38, 148, 112, 184, 206, 152, ((t - 0.79f) / 0.21f).coerceIn(0f, 1f))
                            else -> lerpRgb(6, 56, 134, 14, 158, 212, (t / 0.79f).coerceIn(0f, 1f))
                        }
                    }

                    PlanetArchetype.DESERT -> {
                        val dune = sin(u * 26f + n1 * 5f + sy * 6f) * 0.5f + 0.5f
                        val mix = (n1 * 0.55f + dune * 0.3f + n2 * 0.15f).coerceIn(0f, 1f)
                        lerpRgb(142, 74, 24, 232, 184, 112, mix)
                    }

                    PlanetArchetype.FANTASY -> {
                        val crystal = (n1 * 0.6f + n2 * 0.4f).coerceIn(0f, 1f)
                        val vein = if (abs(n2 - 0.5f) < 0.045f) 1f else 0f
                        val c = lerpRgb(baseR, baseG, baseB, secR, secG, secB, crystal)
                        if (vein > 0f) lerpRgb(Color.red(c), Color.green(c), Color.blue(c), 240, 252, 255, 0.7f) else c
                    }

                    PlanetArchetype.GAS_CUSTOM -> {
                        val band = sin(sy * 14f + n1 * 2.5f) * 0.5f + 0.5f
                        lerpRgb(baseR, baseG, baseB, secR, secG, secB, (band * 0.75f + n2 * 0.25f).coerceIn(0f, 1f))
                    }

                    PlanetArchetype.ROCKY_EXO -> {
                        val crater = craterNoise(sx, sy, sz, seed, 5.2f)
                        val t = (n1 * 0.65f + n2 * 0.35f - crater * 0.22f).coerceIn(0f, 1f)
                        lerpRgb(secR, secG, secB, baseR, baseG, baseB, t)
                    }
                }
                pixels[y * w + x] = color
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    fun generateCloudsBitmap(planet: PlanetDefinition, width: Int): Bitmap {
        val w = width.coerceIn(192, 512)
        val h = w / 2
        val pixels = IntArray(w * h)
        val seed = planet.seed + 777
        val density = planet.cloudDensity.coerceIn(0f, 1f)

        val r = when (planet.archetype) {
            PlanetArchetype.VENUS -> 248
            PlanetArchetype.VOLCANIC -> 120
            PlanetArchetype.FANTASY -> 236
            else -> 245
        }
        val g = when (planet.archetype) {
            PlanetArchetype.VENUS -> 222
            PlanetArchetype.VOLCANIC -> 92
            PlanetArchetype.FANTASY -> 196
            else -> 249
        }
        val b = when (planet.archetype) {
            PlanetArchetype.VENUS -> 158
            PlanetArchetype.VOLCANIC -> 82
            PlanetArchetype.FANTASY -> 255
            else -> 255
        }

        for (y in 0 until h) {
            val v = y.toFloat() / (h - 1).coerceAtLeast(1)
            val lat = (v - 0.5f) * PI.toFloat()
            val cosLat = cos(lat)
            val sinLat = sin(lat)
            for (x in 0 until w) {
                val u = x.toFloat() / w
                val lon = u * 2f * PI.toFloat()
                val sx = cosLat * cos(lon)
                val sy = sinLat
                val sz = cosLat * sin(lon)
                val n = fbm3(sx * 3.1f + sy * 0.8f, sy * 3.6f, sz * 3.1f, seed, 3)
                val threshold = (0.72f - density * 0.42f).coerceIn(0.18f, 0.78f)
                val alpha = (((n - threshold) / (1f - threshold).coerceAtLeast(0.1f)) * 220f * density)
                    .toInt().coerceIn(0, 235)
                pixels[y * w + x] = Color.argb(alpha, r, g, b)
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    fun generateRingBitmap(planet: PlanetDefinition): Bitmap {
        val w = 256
        val h = 16
        val pixels = IntArray(w * h)
        val br = ((planet.ringColorArgb shr 16) and 0xFF).toInt()
        val bg = ((planet.ringColorArgb shr 8) and 0xFF).toInt()
        val bb = (planet.ringColorArgb and 0xFF).toInt()

        for (x in 0 until w) {
            val u = x.toFloat() / (w - 1)
            val edgeFade = when {
                u < 0.08f -> u / 0.08f
                u > 0.94f -> (1f - u) / 0.06f
                else -> 1f
            }
            // Cassini-style division & layered concentric rings
            val cassini = if (u in 0.56f..0.64f) 0.14f else 1f
            val bands = 0.55f + 0.45f * sin(u * 48f) * cos(u * 19f)
            val fine = 0.85f + 0.15f * sin(u * 130f)
            val a = (edgeFade * cassini * bands * fine * 215f).toInt().coerceIn(0, 235)
            val tint = 0.78f + 0.25f * sin(u * 23f)
            val cr = (br * tint).toInt().coerceIn(0, 255)
            val cg = (bg * tint).toInt().coerceIn(0, 255)
            val cb = (bb * tint).toInt().coerceIn(0, 255)
            val col = Color.argb(a, cr, cg, cb)
            for (y in 0 until h) {
                pixels[y * w + x] = col
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun rgb(r: Int, g: Int, b: Int): Int =
        Color.argb(255, r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))

    private fun lerpRgb(r1: Int, g1: Int, b1: Int, r2: Int, g2: Int, b2: Int, t: Float): Int {
        val k = t.coerceIn(0f, 1f)
        return rgb(
            (r1 + (r2 - r1) * k).toInt(),
            (g1 + (g2 - g1) * k).toInt(),
            (b1 + (b2 - b1) * k).toInt()
        )
    }

    private fun fbm3(x: Float, y: Float, z: Float, seed: Int, octaves: Int): Float {
        var value = 0f
        var amp = 0.52f
        var freq = 1f
        var norm = 0f
        for (i in 0 until octaves) {
            value += amp * noise3(x * freq, y * freq, z * freq, seed + i * 31)
            norm += amp
            freq *= 2.04f
            amp *= 0.5f
        }
        return (value / norm.coerceAtLeast(0.001f)).coerceIn(0f, 1f)
    }

    private fun craterNoise(x: Float, y: Float, z: Float, seed: Int, scale: Float): Float {
        val n = noise3(x * scale, y * scale, z * scale, seed + 503)
        return if (n > 0.72f) (n - 0.72f) * 3.2f else 0f
    }

    private fun noise3(x: Float, y: Float, z: Float, seed: Int): Float {
        val xi = floor(x).toInt()
        val yi = floor(y).toInt()
        val zi = floor(z).toInt()
        val xf = x - xi
        val yf = y - yi
        val zf = z - zi
        val u = xf * xf * (3f - 2f * xf)
        val v = yf * yf * (3f - 2f * yf)
        val w = zf * zf * (3f - 2f * zf)

        val n000 = hash3(xi, yi, zi, seed)
        val n100 = hash3(xi + 1, yi, zi, seed)
        val n010 = hash3(xi, yi + 1, zi, seed)
        val n110 = hash3(xi + 1, yi + 1, zi, seed)
        val n001 = hash3(xi, yi, zi + 1, seed)
        val n101 = hash3(xi + 1, yi, zi + 1, seed)
        val n011 = hash3(xi, yi + 1, zi + 1, seed)
        val n111 = hash3(xi + 1, yi + 1, zi + 1, seed)

        val x00 = n000 + (n100 - n000) * u
        val x10 = n010 + (n110 - n010) * u
        val x01 = n001 + (n101 - n001) * u
        val x11 = n011 + (n111 - n011) * u
        val y0 = x00 + (x10 - x00) * v
        val y1 = x01 + (x11 - x01) * v
        return y0 + (y1 - y0) * w
    }

    private fun hash3(x: Int, y: Int, z: Int, seed: Int): Float {
        var h = x * 374761393 + y * 668265263 + z * 2147483647 + seed * 1274126177
        h = (h xor (h shr 13)) * 1274126177
        h = h xor (h shr 16)
        return ((h and 0x7FFFFFFF).toFloat() / 2147483647f)
    }
}
