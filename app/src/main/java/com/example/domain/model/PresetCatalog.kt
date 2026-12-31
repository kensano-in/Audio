package com.example.domain.model

import kotlin.math.roundToInt

object PresetCatalog {
    val TEN_BAND_FREQUENCIES = listOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
    val FIVE_BAND_FREQUENCIES = listOf(60, 230, 910, 3600, 14000)

    val builtInPresets: List<EqPreset> = listOf(
        EqPreset("flat", "Flat", 10, listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f), 0f, 0f, 0f, 0f, true),
        EqPreset("balanced", "Balanced", 10, listOf(1.5f, 1.0f, 0.5f, 0f, 0f, 0.5f, 1.0f, 1.5f, 1.0f, 0.5f), 0f, 0.12f, 0f, 0f, true),
        EqPreset("bass_boost", "Bass Boost", 10, listOf(5.0f, 4.5f, 3.0f, 1.5f, 0f, 0f, 0f, 0.5f, 0.5f, 0f), -2.0f, 0.35f, 0f, 0f, true),
        EqPreset("deep_bass", "Deep Bass", 10, listOf(7.0f, 6.0f, 3.5f, 1.0f, -0.5f, -0.5f, 0f, 0.5f, 1.0f, 0.5f), -3.0f, 0.5f, 0.5f, 0f, true),
        EqPreset("vocal", "Vocal", 10, listOf(-1.5f, -1.0f, 0f, 1.5f, 3.0f, 3.5f, 2.5f, 1.5f, 0.5f, 0f), -1.0f, 0f, 0.5f, 0f, true),
        EqPreset("podcast", "Podcast", 10, listOf(-3.0f, -2.5f, -1.0f, 1.0f, 3.0f, 3.5f, 2.5f, 1.0f, -1.0f, -2.0f), -0.5f, 0f, 1.5f, 0f, true),
        EqPreset("classical", "Classical", 10, listOf(2.0f, 1.5f, 1.0f, 0f, 0f, 0.5f, 1.5f, 2.5f, 3.0f, 2.5f), -1.0f, 0.05f, 0f, 0.2f, true),
        EqPreset("jazz", "Jazz", 10, listOf(2.5f, 2.0f, 1.0f, 0.5f, -0.5f, 0f, 1.0f, 2.0f, 2.5f, 2.0f), -1.0f, 0.1f, 0f, 0.15f, true),
        EqPreset("rock", "Rock", 10, listOf(4.0f, 3.0f, 1.5f, -1.0f, -1.5f, 0f, 2.0f, 3.0f, 3.5f, 3.0f), -2.0f, 0.2f, 0f, 0.1f, true),
        EqPreset("electronic", "Electronic", 10, listOf(5.5f, 4.5f, 2.0f, 0f, -1.0f, 0.5f, 1.5f, 3.0f, 4.0f, 3.5f), -2.5f, 0.35f, 0.5f, 0.2f, true),
        EqPreset("hip_hop", "Hip-Hop", 10, listOf(6.0f, 5.0f, 2.5f, 0.5f, -0.5f, 0f, 1.0f, 2.0f, 2.5f, 2.0f), -2.5f, 0.45f, 0.5f, 0f, true),
        EqPreset("acoustic", "Acoustic", 10, listOf(2.0f, 1.5f, 0.5f, 0.5f, 1.0f, 1.5f, 2.0f, 2.5f, 2.0f, 1.5f), -1.0f, 0.1f, 0f, 0.1f, true),
        EqPreset("gaming", "Gaming", 10, listOf(3.0f, 2.0f, 0.5f, -1.0f, 0f, 1.5f, 3.5f, 4.0f, 3.0f, 2.0f), -1.5f, 0.2f, 1.0f, 0.35f, true),
        EqPreset("cinema", "Cinema", 10, listOf(4.5f, 3.5f, 1.5f, 0.5f, 1.5f, 2.5f, 2.0f, 1.5f, 2.0f, 1.5f), -2.0f, 0.3f, 1.5f, 0.4f, true),
        EqPreset("custom", "Custom", 10, listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f), 0f, 0f, 0f, 0f, true),
    )

    val builtInProfiles: List<AudioProfile> = listOf(
        AudioProfile(
            id = "music",
            name = "Music Mode",
            description = "Balanced curve with gentle low-end warmth for everyday listening.",
            iconKey = "music",
            presetId = "balanced",
            bassStrength = 0.18f,
            loudnessGainDb = 0f,
            limiterEnabled = true,
        ),
        AudioProfile(
            id = "gaming",
            name = "Gaming Mode",
            description = "Boosted upper-mids for spatial cues plus low-latency pairing tips.",
            iconKey = "sports_esports",
            presetId = "gaming",
            bassStrength = 0.2f,
            loudnessGainDb = 1.0f,
            limiterEnabled = true,
        ),
        AudioProfile(
            id = "movie",
            name = "Movie Mode",
            description = "Cinema EQ with enhanced dialogue clarity and wide soundstage.",
            iconKey = "movie",
            presetId = "cinema",
            bassStrength = 0.3f,
            loudnessGainDb = 1.5f,
            limiterEnabled = true,
        ),
        AudioProfile(
            id = "focus",
            name = "Focus Mode",
            description = "Reduced sub-bass rumble with clear vocal presence for study or calls.",
            iconKey = "center_focus_strong",
            presetId = "podcast",
            bassStrength = 0f,
            loudnessGainDb = 0.5f,
            limiterEnabled = true,
        ),
        AudioProfile(
            id = "night",
            name = "Night Mode",
            description = "Lower preamp and soft dynamics limiting for late-night fatigue-free listening.",
            iconKey = "bedtime",
            presetId = "vocal",
            bassStrength = 0f,
            loudnessGainDb = -1.5f,
            limiterEnabled = true,
        ),
    )

    fun resampleGains(sourceGains: List<Float>, targetCount: Int): List<Float> {
        if (sourceGains.isEmpty()) return List(targetCount) { 0f }
        if (sourceGains.size == targetCount) return sourceGains
        if (targetCount == 1) return listOf(sourceGains.average().toFloat())
        return List(targetCount) { idx ->
            val pos = idx.toFloat() / (targetCount - 1) * (sourceGains.size - 1)
            val low = pos.toInt().coerceIn(0, sourceGains.lastIndex)
            val high = (low + 1).coerceIn(0, sourceGains.lastIndex)
            val frac = pos - low
            val value = sourceGains[low] * (1f - frac) + sourceGains[high] * frac
            (value * 10f).roundToInt() / 10f
        }
    }

    fun applyTiltAndClarity(
        gains: List<Float>,
        trebleTilt: Float,
        vocalClarity: Float,
        minDb: Float,
        maxDb: Float,
    ): List<Float> {
        if (gains.isEmpty()) return gains
        val last = (gains.size - 1).coerceAtLeast(1)
        return gains.mapIndexed { i, base ->
            val norm = i.toFloat() / last // 0..1 low to high
            val tiltOffset = (norm - 0.5f) * 2f * trebleTilt * 4f
            val bellCenter = 0.58f
            val dist = (norm - bellCenter)
            val vocalOffset = kotlin.math.exp(-(dist * dist) / 0.06f) * vocalClarity * 3.5f
            (base + tiltOffset + vocalOffset).coerceIn(minDb, maxDb)
        }
    }
}
