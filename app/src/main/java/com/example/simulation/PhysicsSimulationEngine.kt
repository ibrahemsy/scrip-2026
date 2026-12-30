package com.example.simulation

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

data class ProjectileParams(
    val initialSpeedMs: Float = 24f,
    val launchAngleDeg: Float = 45f,
    val gravityMs2: Float = 9.81f,
    val initialHeightM: Float = 0f,
)

data class ProjectileSample(
    val tSec: Float,
    val xM: Float,
    val yM: Float,
    val vxMs: Float,
    val vyMs: Float,
    val speedMs: Float,
)

data class ProjectileSummary(
    val flightTimeSec: Float,
    val maxHeightM: Float,
    val rangeM: Float,
    val impactSpeedMs: Float,
    val samples: List<ProjectileSample>,
)

data class FreeFallParams(
    val initialHeightM: Float = 20f,
    /** Positive values mean an upward initial velocity; negative values mean downward. */
    val initialVelocityMs: Float = 0f,
    val gravityMs2: Float = 9.81f,
)

data class FreeFallSample(
    val tSec: Float,
    val heightM: Float,
    val velocityMs: Float,
    val speedMs: Float,
)

data class FreeFallSummary(
    val flightTimeSec: Float,
    val maxHeightM: Float,
    val impactSpeedMs: Float,
    val samples: List<FreeFallSample>,
)

data class CircularMotionParams(
    val radiusM: Float = 2f,
    val periodSec: Float = 4f,
    val massKg: Float = 1f,
)

data class CircularMotionSample(
    val tSec: Float,
    val angleRad: Float,
    val xM: Float,
    val yM: Float,
    val vxMs: Float,
    val vyMs: Float,
    val speedMs: Float,
    val centripetalAccelerationMs2: Float,
    val centripetalForceN: Float,
)

data class PendulumParams(
    val lengthM: Float = 1.5f,
    val gravityMs2: Float = 9.81f,
    val initialAngleDeg: Float = 35f,
    val damping: Float = 0.02f,
    val massKg: Float = 1.0f,
)

data class PendulumState(
    val tSec: Float,
    val angleRad: Float,
    val angularVelRadS: Float,
    val kineticEnergyJ: Float,
    val potentialEnergyJ: Float,
) {
    val totalEnergyJ: Float get() = kineticEnergyJ + potentialEnergyJ
    val angleDeg: Float get() = (angleRad * 180.0 / PI).toFloat()
}

/**
 * Analytical & RK4 numerical physics simulation engine (pure Kotlin, JVM-testable).
 * Ignores air drag for projectile kinematics (explicitly labeled in UI).
 */
object PhysicsSimulationEngine {

    fun computeProjectile(params: ProjectileParams, numSamples: Int = 80): ProjectileSummary {
        val v0 = params.initialSpeedMs.coerceIn(1f, 120f).toDouble()
        val g = params.gravityMs2.coerceIn(1.0f, 30f).toDouble()
        val h0 = params.initialHeightM.coerceIn(0f, 80f).toDouble()
        val rad = params.launchAngleDeg.coerceIn(5f, 85f) * PI / 180.0

        val vx0 = v0 * cos(rad)
        val vy0 = v0 * sin(rad)
        val disc = vy0 * vy0 + 2.0 * g * h0
        val flightTime = (vy0 + sqrt(disc)) / g
        val tApex = (vy0 / g).coerceAtLeast(0.0)
        val maxHeight = h0 + vy0 * tApex - 0.5 * g * tApex * tApex
        val range = vx0 * flightTime
        val vyImpact = vy0 - g * flightTime
        val impactSpeed = hypot(vx0, vyImpact)

        val steps = numSamples.coerceAtLeast(16)
        val samples = (0..steps).map { i ->
            val t = flightTime * i / steps
            val x = vx0 * t
            val y = (h0 + vy0 * t - 0.5 * g * t * t).coerceAtLeast(0.0)
            val vy = vy0 - g * t
            ProjectileSample(
                tSec = t.toFloat(),
                xM = x.toFloat(),
                yM = y.toFloat(),
                vxMs = vx0.toFloat(),
                vyMs = vy.toFloat(),
                speedMs = hypot(vx0, vy).toFloat(),
            )
        }

        return ProjectileSummary(
            flightTimeSec = flightTime.toFloat(),
            maxHeightM = maxHeight.toFloat(),
            rangeM = range.toFloat(),
            impactSpeedMs = impactSpeed.toFloat(),
            samples = samples,
        )
    }

    fun sampleProjectileAt(params: ProjectileParams, tSec: Float): ProjectileSample {
        val v0 = params.initialSpeedMs.coerceIn(1f, 120f).toDouble()
        val g = params.gravityMs2.coerceIn(1.0f, 30f).toDouble()
        val h0 = params.initialHeightM.coerceIn(0f, 80f).toDouble()
        val rad = params.launchAngleDeg.coerceIn(5f, 85f) * PI / 180.0
        val vx = v0 * cos(rad)
        val vy0 = v0 * sin(rad)
        val t = tSec.toDouble().coerceAtLeast(0.0)
        val x = vx * t
        val y = (h0 + vy0 * t - 0.5 * g * t * t).coerceAtLeast(0.0)
        val vy = vy0 - g * t
        return ProjectileSample(
            tSec = t.toFloat(),
            xM = x.toFloat(),
            yM = y.toFloat(),
            vxMs = vx.toFloat(),
            vyMs = vy.toFloat(),
            speedMs = hypot(vx, vy).toFloat(),
        )
    }

    /**
     * Analytical vertical motion with constant gravity and a ground at y = 0.
     * Positive initial velocity is upward; negative is downward.
     */
    fun computeFreeFall(params: FreeFallParams, numSamples: Int = 80): FreeFallSummary {
        val height = params.initialHeightM.coerceIn(0.1f, 500f).toDouble()
        val initialVelocity = params.initialVelocityMs.coerceIn(-80f, 80f).toDouble()
        val gravity = params.gravityMs2.coerceIn(1f, 30f).toDouble()
        val flightTime = (initialVelocity + sqrt(initialVelocity * initialVelocity + 2.0 * gravity * height)) / gravity
        val maxHeight = height + if (initialVelocity > 0.0) initialVelocity * initialVelocity / (2.0 * gravity) else 0.0
        val impactVelocity = initialVelocity - gravity * flightTime
        val steps = numSamples.coerceIn(16, 400)
        val samples = (0..steps).map { index ->
            sampleFreeFallAt(params, (flightTime * index / steps).toFloat())
        }
        return FreeFallSummary(
            flightTimeSec = flightTime.toFloat(),
            maxHeightM = maxHeight.toFloat(),
            impactSpeedMs = kotlin.math.abs(impactVelocity).toFloat(),
            samples = samples,
        )
    }

    fun sampleFreeFallAt(params: FreeFallParams, timeSec: Float): FreeFallSample {
        val height = params.initialHeightM.coerceIn(0.1f, 500f).toDouble()
        val initialVelocity = params.initialVelocityMs.coerceIn(-80f, 80f).toDouble()
        val gravity = params.gravityMs2.coerceIn(1f, 30f).toDouble()
        val t = timeSec.coerceAtLeast(0f).toDouble()
        val rawHeight = height + initialVelocity * t - 0.5 * gravity * t * t
        val velocity = initialVelocity - gravity * t
        return FreeFallSample(
            tSec = t.toFloat(),
            heightM = rawHeight.coerceAtLeast(0.0).toFloat(),
            velocityMs = velocity.toFloat(),
            speedMs = kotlin.math.abs(velocity).toFloat(),
        )
    }

    /**
     * Uniform circular motion with constant angular speed.
     * Angle is measured counter-clockwise from the positive x axis.
     */
    fun sampleCircularMotionAt(params: CircularMotionParams, timeSec: Float): CircularMotionSample {
        val radius = params.radiusM.coerceIn(0.1f, 100f).toDouble()
        val period = params.periodSec.coerceIn(0.2f, 120f).toDouble()
        val mass = params.massKg.coerceIn(0.01f, 500f).toDouble()
        val angularSpeed = 2.0 * PI / period
        val t = timeSec.coerceAtLeast(0f).toDouble()
        val angle = angularSpeed * t
        val x = radius * cos(angle)
        val y = radius * sin(angle)
        val vx = -radius * angularSpeed * sin(angle)
        val vy = radius * angularSpeed * cos(angle)
        val speed = radius * angularSpeed
        val centripetalAcceleration = radius * angularSpeed * angularSpeed
        return CircularMotionSample(
            tSec = t.toFloat(),
            angleRad = angle.toFloat(),
            xM = x.toFloat(),
            yM = y.toFloat(),
            vxMs = vx.toFloat(),
            vyMs = vy.toFloat(),
            speedMs = speed.toFloat(),
            centripetalAccelerationMs2 = centripetalAcceleration.toFloat(),
            centripetalForceN = (mass * centripetalAcceleration).toFloat(),
        )
    }

    /** Small-angle reference period T = 2π√(L/g). */
    fun pendulumSmallAnglePeriod(lengthM: Float, gravityMs2: Float = 9.81f): Float {
        val l = lengthM.coerceIn(0.1f, 20f).toDouble()
        val g = gravityMs2.coerceIn(1f, 30f).toDouble()
        return (2.0 * PI * sqrt(l / g)).toFloat()
    }

    /** Exact nonlinear simple pendulum step using 4th-order Runge-Kutta (RK4). */
    fun stepPendulumRk4(state: PendulumState, params: PendulumParams, dtSec: Float): PendulumState {
        val l = params.lengthM.coerceIn(0.1f, 20f).toDouble()
        val g = params.gravityMs2.coerceIn(1f, 30f).toDouble()
        val b = params.damping.coerceIn(0f, 0.5f).toDouble()
        val m = params.massKg.coerceIn(0.1f, 20f).toDouble()
        val dt = dtSec.coerceIn(0.001f, 0.05f).toDouble()

        val theta = state.angleRad.toDouble()
        val omega = state.angularVelRadS.toDouble()

        fun accel(th: Double, om: Double): Double = -(g / l) * sin(th) - b * om

        val k1Th = omega
        val k1Om = accel(theta, omega)

        val k2Th = omega + 0.5 * dt * k1Om
        val k2Om = accel(theta + 0.5 * dt * k1Th, k2Th)

        val k3Th = omega + 0.5 * dt * k2Om
        val k3Om = accel(theta + 0.5 * dt * k2Th, k3Th)

        val k4Th = omega + dt * k3Om
        val k4Om = accel(theta + dt * k3Th, k4Th)

        val nextTh = theta + (dt / 6.0) * (k1Th + 2.0 * k2Th + 2.0 * k3Th + k4Th)
        val nextOm = omega + (dt / 6.0) * (k1Om + 2.0 * k2Om + 2.0 * k3Om + k4Om)

        val ke = 0.5 * m * l * l * nextOm * nextOm
        val pe = m * g * l * (1.0 - cos(nextTh))

        return PendulumState(
            tSec = state.tSec + dt.toFloat(),
            angleRad = nextTh.toFloat(),
            angularVelRadS = nextOm.toFloat(),
            kineticEnergyJ = ke.toFloat().coerceAtLeast(0f),
            potentialEnergyJ = pe.toFloat().coerceAtLeast(0f),
        )
    }

    fun initialPendulumState(params: PendulumParams): PendulumState {
        val th = (params.initialAngleDeg.coerceIn(-120f, 120f) * PI / 180.0)
        val pe = params.massKg * params.gravityMs2 * params.lengthM * (1.0 - cos(th))
        return PendulumState(
            tSec = 0f,
            angleRad = th.toFloat(),
            angularVelRadS = 0f,
            kineticEnergyJ = 0f,
            potentialEnergyJ = pe.toFloat().coerceAtLeast(0f),
        )
    }
}
