package com.example.simulation

import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow

data class AtmosphereSample(
    val altitudeKm: Float,
    val layerAr: String,
    val temperatureC: Float,
    val pressureHpa: Float,
    val densityKgM3: Float,
    val dewPointC: Float,
    val cloudBaseM: Float,
    val windScaleAr: String,
)

/**
 * Educational Meteorology Engine using International Standard Atmosphere (ISA)
 * and Magnus-Tetens dew point / LCL approximation.
 */
object WeatherSimulationEngine {

    private const val SEA_LEVEL_T_K = 288.15
    private const val SEA_LEVEL_P_HPA = 1013.25
    private const val LAPSE_RATE = 0.0065 // K/m in Troposphere
    private const val G0 = 9.80665
    private const val R_AIR = 287.05

    fun layerNameFor(altitudeKm: Float): String = when {
        altitudeKm < 11f -> "التروبوسفير (طبقة الطقس والسحب)"
        altitudeKm < 20f -> "الستراتوسفير السفلي"
        altitudeKm < 47f -> "الستراتوسفير (طبقة الأوزون)"
        altitudeKm < 80f -> "الميزوسفير"
        else -> "الثيرموسفير"
    }

    /** ISA temperature (C) and pressure (hPa) from 0 to 47 km. */
    fun computeAtmosphere(
        altitudeKm: Float,
        surfaceTempC: Float = 24f,
        relativeHumidityPct: Float = 60f,
        windSpeedMs: Float = 8f,
    ): AtmosphereSample {
        val hKm = altitudeKm.coerceIn(0f, 45f)
        val hM = hKm * 1000.0
        val baseTempK = (surfaceTempC + 273.15).coerceIn(200.0, 340.0)

        val (tempK, pressureHpa) = if (hKm <= 11f) {
            val tK = baseTempK - LAPSE_RATE * hM
            val p = SEA_LEVEL_P_HPA * (1.0 - (LAPSE_RATE * hM) / SEA_LEVEL_T_K).pow(G0 / (R_AIR * LAPSE_RATE))
            tK to p
        } else if (hKm <= 20f) {
            val t11 = baseTempK - LAPSE_RATE * 11_000.0
            val p11 = SEA_LEVEL_P_HPA * (1.0 - (LAPSE_RATE * 11_000.0) / SEA_LEVEL_T_K).pow(G0 / (R_AIR * LAPSE_RATE))
            val p = p11 * exp((-G0 * (hM - 11_000.0)) / (R_AIR * 216.65))
            t11 to p
        } else {
            val t11 = baseTempK - LAPSE_RATE * 11_000.0
            val p11 = SEA_LEVEL_P_HPA * (1.0 - (LAPSE_RATE * 11_000.0) / SEA_LEVEL_T_K).pow(G0 / (R_AIR * LAPSE_RATE))
            val p20 = p11 * exp((-G0 * 9_000.0) / (R_AIR * 216.65))
            val tK = t11 + 0.001 * (hM - 20_000.0)
            val p = p20 * ((216.65 + 0.001 * (hM - 20_000.0)) / 216.65).pow(-G0 / (R_AIR * 0.001))
            tK to p
        }

        val density = (pressureHpa * 100.0) / (R_AIR * tempK.coerceAtLeast(150.0))
        val dewPoint = computeDewPointC(surfaceTempC, relativeHumidityPct)
        val cloudBaseM = computeCloudBaseM(surfaceTempC, dewPoint)

        return AtmosphereSample(
            altitudeKm = hKm,
            layerAr = layerNameFor(hKm),
            temperatureC = (tempK - 273.15).toFloat(),
            pressureHpa = pressureHpa.toFloat(),
            densityKgM3 = density.toFloat(),
            dewPointC = dewPoint,
            cloudBaseM = cloudBaseM,
            windScaleAr = beaufortLabelAr(windSpeedMs),
        )
    }

    /** Magnus-Tetens dew point formula (°C). */
    fun computeDewPointC(tempC: Float, relativeHumidityPct: Float): Float {
        val rh = (relativeHumidityPct.coerceIn(5f, 100f) / 100.0)
        val a = 17.625
        val b = 243.04
        val gamma = ln(rh) + (a * tempC) / (b + tempC)
        return ((b * gamma) / (a - gamma)).toFloat()
    }

    /** Espy's Lifting Condensation Level (cloud base height) ≈ 125 × (T - Td) meters. */
    fun computeCloudBaseM(surfaceTempC: Float, dewPointC: Float): Float =
        (125f * (surfaceTempC - dewPointC)).coerceAtLeast(0f)

    fun beaufortLabelAr(windMs: Float): String = when {
        windMs < 1.5f -> "هادئ"
        windMs < 5.5f -> "نسيم خفيف"
        windMs < 10.8f -> "رياح معتدلة"
        windMs < 17.2f -> "رياح نشطة وقوية"
        windMs < 24.5f -> "عاصفة"
        else -> "عاصفة شديدة / إعصار"
    }
}
