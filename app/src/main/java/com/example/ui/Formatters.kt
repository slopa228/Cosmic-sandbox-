package com.example.ui

import kotlin.math.abs

object Formatters {

    fun formatPopulation(value: Long): String {
        val v = value.coerceAtLeast(0L)
        return when {
            v >= 1_000_000_000L -> String.format("%.2f млрд", v / 1_000_000_000.0)
            v >= 1_000_000L -> String.format("%.2f млн", v / 1_000_000.0)
            v >= 1_000L -> String.format("%.1f тыс", v / 1_000.0)
            else -> v.toString()
        }
    }

    fun formatTemperature(tempC: Float): String {
        val t = tempC.toInt()
        return if (t > 0) "+$t°C" else "$t°C"
    }

    fun formatDiameter(km: Int): String {
        val s = km.toString()
        val sb = StringBuilder()
        for (i in s.indices) {
            if (i > 0 && (s.length - i) % 3 == 0) sb.append(' ')
            sb.append(s[i])
        }
        return "$sb км"
    }

    fun formatPercent(value: Float): String = "${value.coerceIn(0f, 100f).toInt()}%"

    fun formatTimeScale(scale: Float): String =
        if (abs(scale - scale.toInt()) < 0.05f) "×${scale.toInt()}" else "×${String.format("%.1f", scale)}"
}
