package com.example.simulation

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

enum class CircuitTopology(val labelAr: String) {
    SERIES("توصيل توالٍ (Series)"),
    PARALLEL("توصيل توازي (Parallel)"),
    RC_CHARGING("دارة شحن مكثف RC"),
}

enum class ScopeWaveform(val labelAr: String) {
    SINE("موجة جيبية AC"),
    SQUARE("موجة مربعة PWM"),
    RC_STEP("استجابة شحن RC"),
}

data class CircuitParams(
    val sourceVoltageV: Float = 9f,
    val resistor1Ohm: Float = 330f,
    val resistor2Ohm: Float = 470f,
    val capacitanceUf: Float = 100f,
    val ledEnabled: Boolean = true,
    val ledForwardV: Float = 2.0f,
    val switchClosed: Boolean = true,
    val topology: CircuitTopology = CircuitTopology.SERIES,
)

data class CircuitResult(
    val equivalentResistanceOhm: Float,
    val totalCurrentMa: Float,
    val branch1CurrentMa: Float,
    val branch2CurrentMa: Float,
    val totalPowerMw: Float,
    val voltageDropR1V: Float,
    val voltageDropR2V: Float,
    val rcTimeConstantMs: Float,
    val ledStatusAr: String,
    val warningAr: String?,
)

data class OscilloscopeSample(val tMs: Float, val voltageV: Float)

data class OscilloscopeSummary(
    val peakV: Float,
    val rmsV: Float,
    val periodMs: Float,
    val samples: List<OscilloscopeSample>,
)

/**
 * DC / RC transient circuit solver and virtual Oscilloscope waveform generator.
 */
object CircuitSimulationEngine {

    fun solve(params: CircuitParams): CircuitResult {
        val vSrc = params.sourceVoltageV.coerceIn(0f, 48f)
        val r1 = params.resistor1Ohm.coerceIn(10f, 100_000f)
        val r2 = params.resistor2Ohm.coerceIn(10f, 100_000f)
        val cFarads = params.capacitanceUf.coerceIn(1f, 10_000f) * 1e-6f
        val ledDrop = if (params.ledEnabled) params.ledForwardV.coerceIn(1.2f, 3.8f) else 0f

        if (!params.switchClosed) {
            return CircuitResult(
                equivalentResistanceOhm = Float.POSITIVE_INFINITY,
                totalCurrentMa = 0f,
                branch1CurrentMa = 0f,
                branch2CurrentMa = 0f,
                totalPowerMw = 0f,
                voltageDropR1V = 0f,
                voltageDropR2V = 0f,
                rcTimeConstantMs = r1 * cFarads * 1000f,
                ledStatusAr = if (params.ledEnabled) "منطفئ (المفتاح مفتوح)" else "بدون LED",
                warningAr = null,
            )
        }

        val effectiveV = (vSrc - ledDrop).coerceAtLeast(0f)
        val ledBlocked = params.ledEnabled && vSrc < ledDrop

        val req = when (params.topology) {
            CircuitTopology.SERIES -> r1 + r2
            CircuitTopology.PARALLEL -> (r1 * r2) / (r1 + r2)
            CircuitTopology.RC_CHARGING -> r1
        }

        val totalCurrentA = if (ledBlocked) 0f else effectiveV / req
        val i1A = when {
            ledBlocked -> 0f
            params.topology == CircuitTopology.PARALLEL -> effectiveV / r1
            else -> totalCurrentA
        }
        val i2A = when {
            ledBlocked -> 0f
            params.topology == CircuitTopology.PARALLEL -> effectiveV / r2
            params.topology == CircuitTopology.RC_CHARGING -> 0f
            else -> totalCurrentA
        }

        val totalMa = totalCurrentA * 1000f
        val vR1 = i1A * r1
        val vR2 = if (params.topology == CircuitTopology.RC_CHARGING) 0f else i2A * r2
        val powerMw = vSrc * totalMa
        val tauMs = r1 * cFarads * 1000f

        val (ledStatus, warning) = when {
            !params.ledEnabled -> "بدون LED" to null
            ledBlocked -> "منطفئ (الجهد أقل من جهد التشغيل ${params.ledForwardV}V)" to null
            totalMa > 30f -> "خطر احتراق LED! (التيار مرتفع جداً)" to
                "التيار (${"%.1f".format(totalMa)} mA) يتجاوز حد LED القياسي (20–30 mA). زِد قيمة المقاومة لحمايته!"
            totalMa > 20f -> "إضاءة قوية جداً" to "التيار مرتفع قليلاً — يُفضّل إبقاء تيار LED حول 10–20 mA."
            totalMa >= 2f -> "مضيء بأمان" to null
            else -> "إضاءة خافتة جداً" to null
        }

        return CircuitResult(
            equivalentResistanceOhm = req,
            totalCurrentMa = totalMa,
            branch1CurrentMa = i1A * 1000f,
            branch2CurrentMa = i2A * 1000f,
            totalPowerMw = powerMw,
            voltageDropR1V = vR1,
            voltageDropR2V = vR2,
            rcTimeConstantMs = tauMs,
            ledStatusAr = ledStatus,
            warningAr = warning,
        )
    }

    fun generateWaveform(
        waveform: ScopeWaveform,
        amplitudeV: Float,
        frequencyHz: Float,
        rcTauMs: Float = 20f,
        dutyCycle: Float = 0.5f,
        numSamples: Int = 120,
    ): OscilloscopeSummary {
        val amp = amplitudeV.coerceIn(0.5f, 48f)
        val freq = frequencyHz.coerceIn(1f, 5000f)
        val periodMs = 1000f / freq
        val totalWindowMs = if (waveform == ScopeWaveform.RC_STEP) (rcTauMs * 5f).coerceAtLeast(10f) else periodMs * 2f
        val count = numSamples.coerceAtLeast(32)

        var sumSq = 0.0
        val samples = (0..count).map { i ->
            val tMs = totalWindowMs * i / count
            val v = when (waveform) {
                ScopeWaveform.SINE -> (amp * sin(2.0 * PI * (tMs / periodMs))).toFloat()
                ScopeWaveform.SQUARE -> {
                    val phase = (tMs / periodMs) % 1f
                    if (phase < dutyCycle.coerceIn(0.1f, 0.9f)) amp else 0f
                }
                ScopeWaveform.RC_STEP -> {
                    val tau = rcTauMs.coerceAtLeast(1f)
                    (amp * (1.0 - exp((-tMs / tau).toDouble()))).toFloat()
                }
            }
            sumSq += (v * v).toDouble()
            OscilloscopeSample(tMs = tMs, voltageV = v)
        }
        val rms = sqrt(sumSq / samples.size).toFloat()
        return OscilloscopeSummary(peakV = amp, rmsV = rms, periodMs = periodMs, samples = samples)
    }
}
