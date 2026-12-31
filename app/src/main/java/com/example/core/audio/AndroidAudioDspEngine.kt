package com.example.core.audio

import android.media.audiofx.AudioEffect
import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.os.Build
import android.util.Log
import com.example.domain.model.AudioEngineMode
import com.example.domain.model.DspCapabilities
import com.example.domain.model.PresetCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

interface AudioDspEngine {
    val capabilities: StateFlow<DspCapabilities>
    val activeFrequencies: StateFlow<List<Int>>
    val lastError: StateFlow<String?>

    fun attachToSession(sessionId: Int, preferTenBand: Boolean, sessionLabel: String = "Global Output Mix (Session 0)")
    fun applyDsp(
        enabled: Boolean,
        gainsDb: List<Float>,
        preampDb: Float,
        bassBoost: Float,
        trebleTilt: Float,
        vocalClarity: Float,
        loudnessGainDb: Float,
        virtualizerStrength: Float,
        limiterEnabled: Boolean,
    )
    fun release()
}

/**
 * Dual-engine Android DSP processor:
 * - Primary: DynamicsProcessing (API 28+) offering real 10-band EQ + input gain + Limiter.
 * - Fallback: Native Equalizer (5-band typical) + BassBoost + LoudnessEnhancer + Virtualizer.
 */
class AndroidAudioDspEngine : AudioDspEngine {

    private val tag = "VerlynDsp"
    private val _capabilities = MutableStateFlow(DspCapabilities())
    override val capabilities: StateFlow<DspCapabilities> = _capabilities.asStateFlow()

    private val _activeFrequencies = MutableStateFlow(PresetCatalog.TEN_BAND_FREQUENCIES)
    override val activeFrequencies: StateFlow<List<Int>> = _activeFrequencies.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    override val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private var dynamicsProcessing: DynamicsProcessing? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    private var attachedSessionId: Int = -1
    private var currentMode: AudioEngineMode = AudioEngineMode.UNAVAILABLE

    @Synchronized
    override fun attachToSession(sessionId: Int, preferTenBand: Boolean, sessionLabel: String) {
        if (attachedSessionId == sessionId && currentMode != AudioEngineMode.UNAVAILABLE) {
            val wantDp = preferTenBand && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
            val isDp = currentMode == AudioEngineMode.DYNAMICS_PROCESSING_10
            if (wantDp == isDp) return
        }
        release()
        _lastError.value = null

        val descriptors = runCatching { AudioEffect.queryEffects() }.getOrNull().orEmpty()
        val hasEqDesc = descriptors.any { it.type == AudioEffect.EFFECT_TYPE_EQUALIZER }
        val hasBassDesc = descriptors.any { it.type == AudioEffect.EFFECT_TYPE_BASS_BOOST }
        val hasVirtDesc = descriptors.any { it.type == AudioEffect.EFFECT_TYPE_VIRTUALIZER }
        val hasLoudDesc = descriptors.any { it.type == AudioEffect.EFFECT_TYPE_LOUDNESS_ENHANCER }
        val hasDpDesc = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            descriptors.any { it.type == AudioEffect.EFFECT_TYPE_DYNAMICS_PROCESSING }

        var minDb = -12f
        var maxDb = 12f
        var statusNote = "Effects attached safely"
        attachedSessionId = sessionId

        if (preferTenBand && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && hasDpDesc) {
            val dpOk = runCatching {
                val config = DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                    2,
                    true,
                    10,
                    false,
                    0,
                    false,
                    0,
                    true,
                ).build()
                dynamicsProcessing = DynamicsProcessing(0, sessionId, config).apply {
                    enabled = false
                }
            }.onFailure { e ->
                Log.w(tag, "DynamicsProcessing init failed, falling back to Equalizer", e)
            }.isSuccess
            if (dpOk && dynamicsProcessing != null) {
                currentMode = AudioEngineMode.DYNAMICS_PROCESSING_10
                _activeFrequencies.value = PresetCatalog.TEN_BAND_FREQUENCIES
                minDb = -15f
                maxDb = 15f
                statusNote = "10-band DynamicsProcessing active"
            }
        }

        if (currentMode == AudioEngineMode.UNAVAILABLE && hasEqDesc) {
            val eqOk = runCatching {
                equalizer = Equalizer(0, sessionId).apply { enabled = false }
                val eq = equalizer!!
                val range = eq.bandLevelRange
                minDb = range[0] / 100f
                maxDb = range[1] / 100f
                val bands = eq.numberOfBands.toInt().coerceAtLeast(1)
                val freqs = List(bands) { i -> (eq.getCenterFreq(i.toShort()) / 1000).coerceAtLeast(20) }
                _activeFrequencies.value = freqs
            }.onFailure { e ->
                Log.w(tag, "Equalizer init failed on session $sessionId", e)
                _lastError.value = "Audio effect unavailable for session $sessionId (${e.javaClass.simpleName})"
            }.isSuccess
            if (eqOk && equalizer != null) {
                currentMode = AudioEngineMode.EQUALIZER_5
                statusNote = if (preferTenBand) {
                    "DynamicsProcessing unavailable — using native ${_activeFrequencies.value.size}-band Equalizer"
                } else {
                    "Native ${_activeFrequencies.value.size}-band Equalizer active"
                }
            }
        }

        if (hasBassDesc) {
            runCatching { bassBoost = BassBoost(0, sessionId).apply { enabled = false } }
                .onFailure { Log.w(tag, "BassBoost init failed", it) }
        }
        if (hasVirtDesc) {
            runCatching { virtualizer = Virtualizer(0, sessionId).apply { enabled = false } }
                .onFailure { Log.w(tag, "Virtualizer init failed", it) }
        }
        if (hasLoudDesc) {
            runCatching { loudnessEnhancer = LoudnessEnhancer(sessionId).apply { enabled = false } }
                .onFailure { Log.w(tag, "LoudnessEnhancer init failed", it) }
        }

        if (currentMode == AudioEngineMode.UNAVAILABLE) {
            _activeFrequencies.value = PresetCatalog.TEN_BAND_FREQUENCIES
            statusNote = "Device audio mixer did not expose an attachable EQ effect"
        }

        _capabilities.value = DspCapabilities(
            engineMode = currentMode,
            minGainDb = minDb,
            maxGainDb = maxDb,
            hasDynamicsProcessing = dynamicsProcessing != null,
            hasEqualizer = equalizer != null,
            hasBassBoost = bassBoost != null,
            hasVirtualizer = virtualizer != null,
            hasLoudnessEnhancer = loudnessEnhancer != null,
            supportsLimiter = dynamicsProcessing != null,
            supportsChannelBalance = false, // Standard Android AudioEffect does not expose system-wide L/R balance
            attachedSessionId = sessionId,
            sessionLabel = sessionLabel,
            statusNote = statusNote,
        )
    }

    @Synchronized
    override fun applyDsp(
        enabled: Boolean,
        gainsDb: List<Float>,
        preampDb: Float,
        bassBoost: Float,
        trebleTilt: Float,
        vocalClarity: Float,
        loudnessGainDb: Float,
        virtualizerStrength: Float,
        limiterEnabled: Boolean,
    ) {
        val cap = _capabilities.value
        val freqs = _activeFrequencies.value
        val resampled = PresetCatalog.resampleGains(gainsDb, freqs.size)
        val shaped = PresetCatalog.applyTiltAndClarity(
            gains = resampled,
            trebleTilt = trebleTilt,
            vocalClarity = vocalClarity,
            minDb = cap.minGainDb,
            maxDb = cap.maxGainDb,
        )

        runCatching {
            val dp = dynamicsProcessing
            if (dp != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                dp.enabled = enabled
                if (enabled) {
                    val eqConfig = DynamicsProcessing.Eq(true, true, freqs.size)
                    freqs.forEachIndexed { idx, hz ->
                        val cutoff = if (idx == freqs.lastIndex) 20000f else {
                            ((hz + freqs[idx + 1]) / 2f).coerceAtMost(20000f)
                        }
                        eqConfig.setBand(idx, DynamicsProcessing.EqBand(true, cutoff, shaped[idx]))
                    }
                    dp.setPreEqAllChannelsTo(eqConfig)
                    dp.setInputGainAllChannelsTo(preampDb.coerceIn(-12f, 12f))
                    val limiter = DynamicsProcessing.Limiter(
                        true,
                        limiterEnabled,
                        0,
                        1f,
                        60f,
                        10f,
                        -1.5f,
                        0f,
                    )
                    dp.setLimiterAllChannelsTo(limiter)
                }
            } else {
                val eq = equalizer
                if (eq != null) {
                    eq.enabled = enabled
                    if (enabled) {
                        val range = eq.bandLevelRange
                        val count = eq.numberOfBands.toInt().coerceAtMost(shaped.size)
                        for (i in 0 until count) {
                            val totalMb = ((shaped[i] + preampDb) * 100f).roundToInt()
                                .coerceIn(range[0].toInt(), range[1].toInt())
                            eq.setBandLevel(i.toShort(), totalMb.toShort())
                        }
                    }
                }
            }

            this.bassBoost?.let { effect ->
                effect.enabled = enabled && bassBoost > 0.01f
                if (effect.strengthSupported) {
                    effect.setStrength((bassBoost.coerceIn(0f, 1f) * 1000f).roundToInt().toShort())
                }
            }
            this.virtualizer?.let { effect ->
                effect.enabled = enabled && virtualizerStrength > 0.01f
                if (effect.strengthSupported) {
                    effect.setStrength((virtualizerStrength.coerceIn(0f, 1f) * 1000f).roundToInt().toShort())
                }
            }
            this.loudnessEnhancer?.let { effect ->
                effect.enabled = enabled && kotlin.math.abs(loudnessGainDb) > 0.05f
                effect.setTargetGain((loudnessGainDb.coerceIn(-6f, 6f) * 100f).roundToInt())
            }
            _lastError.value = null
        }.onFailure { e ->
            Log.w(tag, "Failed to apply DSP settings", e)
            _lastError.value = "DSP update failed: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    @Synchronized
    override fun release() {
        runCatching { dynamicsProcessing?.release() }
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        dynamicsProcessing = null
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
        currentMode = AudioEngineMode.UNAVAILABLE
        attachedSessionId = -1
    }
}
