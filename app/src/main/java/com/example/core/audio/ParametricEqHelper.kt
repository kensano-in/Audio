package com.example.core.audio

import com.example.domain.model.ParametricBand
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow

object ParametricEqHelper {

    fun defaultBands(): List<ParametricBand> = listOf(
        ParametricBand(1, "Low", 100f, 1.5f, 30f, 300f),
        ParametricBand(2, "L-mid", 450f, 0.5f, 200f, 1200f),
        ParametricBand(3, "H-mid", 2200f, -1.0f, 900f, 5000f),
        ParametricBand(4, "High", 8500f, 1.8f, 3500f, 16000f),
    )

    /**
     * Converts the 4 interactive parametric nodes (Low, L-mid, H-mid, High) into smooth
     * per-band gains across the target EQ frequencies using log-frequency Gaussian bells.
     */
    fun nodesToBandGains(
        nodes: List<ParametricBand>,
        targetFrequenciesHz: List<Int>,
        minGainDb: Float,
        maxGainDb: Float,
    ): List<Float> {
        if (targetFrequenciesHz.isEmpty()) return emptyList()
        if (nodes.isEmpty()) return List(targetFrequenciesHz.size) { 0f }
        return targetFrequenciesHz.map { hz ->
            val logF = ln(hz.toFloat().coerceAtLeast(20f))
            val total = nodes.sumOf { node ->
                val logC = ln(node.freqHz.coerceAtLeast(20f))
                val dist = logF - logC
                val width = 0.85f
                (node.gainDb * exp(-(dist * dist) / (2f * width * width))).toDouble()
            }.toFloat()
            total.coerceIn(minGainDb, maxGainDb)
        }
    }

    /** Normalized 0..1 log-frequency position for canvas plotting (20 Hz -> 20 kHz). */
    fun freqToNormalized(freqHz: Float): Float {
        val clamped = freqHz.coerceIn(25f, 18000f)
        val minL = ln(25f)
        val maxL = ln(18000f)
        return ((ln(clamped) - minL) / (maxL - minL)).coerceIn(0f, 1f)
    }

    /** Converts normalized 0..1 position back to Hz on a logarithmic scale. */
    fun normalizedToFreq(norm: Float): Float {
        val minL = ln(25f)
        val maxL = ln(18000f)
        val n = norm.coerceIn(0f, 1f)
        return (Math.E.toFloat().pow(minL + n * (maxL - minL))).coerceIn(25f, 18000f)
    }
}
