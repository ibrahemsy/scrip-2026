package com.example

import com.example.engine3d.BuiltIn3DModels
import com.example.engine3d.ObjImporter
import com.example.simulation.AlgorithmKind
import com.example.simulation.AlgorithmVisualizerEngine
import com.example.simulation.ChemistrySimulationEngine
import com.example.simulation.CircuitParams
import com.example.simulation.CircuitSimulationEngine
import com.example.simulation.CircuitTopology
import com.example.simulation.PhysicsSimulationEngine
import com.example.simulation.PendulumParams
import com.example.simulation.ProjectileParams
import com.example.simulation.ScopeWaveform
import com.example.simulation.WeatherSimulationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SimulationEnginesTest {

    @Test
    fun projectile_45deg_maxRange_matchesAnalyticalFormula() {
        val summary = PhysicsSimulationEngine.computeProjectile(
            ProjectileParams(initialSpeedMs = 20f, launchAngleDeg = 45f, gravityMs2 = 10f, initialHeightM = 0f)
        )
        // R = v^2 * sin(2*45)/g = 400/10 = 40 m; H = v^2 * sin^2(45)/(2g) = 200/20 = 10 m
        assertEquals(40f, summary.rangeM, 0.2f)
        assertEquals(10f, summary.maxHeightM, 0.1f)
        assertEquals(2.828f, summary.flightTimeSec, 0.05f)
    }

    @Test
    fun chemistryReactionBalancing_checksEveryElementWithEnteredCoefficients() {
        val balanced = ChemistrySimulationEngine.validateReactionCoefficients(
            "methane_combustion",
            listOf(1, 2, 1, 2),
        )
        assertTrue(balanced.isBalanced)
        assertEquals(1 to 1, balanced.atomCounts["C"])
        assertEquals(4 to 4, balanced.atomCounts["H"])
        assertEquals(4 to 4, balanced.atomCounts["O"])

        val unbalanced = ChemistrySimulationEngine.validateReactionCoefficients(
            "methane_combustion",
            listOf(1, 1, 1, 1),
        )
        assertTrue(!unbalanced.isBalanced)
        assertEquals(4 to 2, unbalanced.atomCounts["H"])
        assertEquals(2 to 3, unbalanced.atomCounts["O"])
    }

    @Test
    fun chemistryFormulaParser_countsMultiDigitSubscriptsAndTwoLetterElements() {
        assertEquals(
            mapOf("C" to 6, "H" to 12, "O" to 6),
            ChemistrySimulationEngine.countAtomsInFormula("C6H12O6"),
        )
        assertEquals(
            mapOf("Cl" to 1, "H" to 1, "Na" to 1, "O" to 1),
            ChemistrySimulationEngine.countAtomsInFormula("NaOHCl"),
        )
    }

    @Test
    fun chemistryReactionBalancing_rejectsInvalidCoefficientCountAndValue() {
        val wrongCount = ChemistrySimulationEngine.validateReactionCoefficients(
            "methane_combustion",
            listOf(1, 2, 1),
        )
        assertTrue(!wrongCount.isBalanced)
        assertNotNull(wrongCount.errorMessage)

        val zeroCoefficient = ChemistrySimulationEngine.validateReactionCoefficients(
            "methane_combustion",
            listOf(1, 0, 1, 2),
        )
        assertTrue(!zeroCoefficient.isBalanced)
        assertNotNull(zeroCoefficient.errorMessage)
    }

    @Test
    fun chemistryReactionBalancing_checksEveryElementWithEnteredCoefficients() {
        val balanced = ChemistrySimulationEngine.validateReactionCoefficients(
            "methane_combustion",
            listOf(1, 2, 1, 2),
        )
        assertTrue(balanced.isBalanced)
        assertEquals(1 to 1, balanced.atomCounts["C"])
        assertEquals(4 to 4, balanced.atomCounts["H"])
        assertEquals(4 to 4, balanced.atomCounts["O"])

        val unbalanced = ChemistrySimulationEngine.validateReactionCoefficients(
            "methane_combustion",
            listOf(1, 1, 1, 1),
        )
        assertTrue(!unbalanced.isBalanced)
        assertEquals(4 to 2, unbalanced.atomCounts["H"])
        assertEquals(2 to 3, unbalanced.atomCounts["O"])
    }

    @Test
    fun chemistryFormulaParser_countsMultiDigitSubscriptsAndTwoLetterElements() {
        assertEquals(
            mapOf("C" to 6, "H" to 12, "O" to 6),
            ChemistrySimulationEngine.countAtomsInFormula("C6H12O6"),
        )
        assertEquals(
            mapOf("Cl" to 1, "H" to 1, "Na" to 1, "O" to 1),
            ChemistrySimulationEngine.countAtomsInFormula("NaOHCl"),
        )
    }

    @Test
    fun chemistryReactionBalancing_rejectsInvalidCoefficientCountAndValue() {
        val wrongCount = ChemistrySimulationEngine.validateReactionCoefficients(
            "methane_combustion",
            listOf(1, 2, 1),
        )
        assertTrue(!wrongCount.isBalanced)
        assertNotNull(wrongCount.errorMessage)

        val zeroCoefficient = ChemistrySimulationEngine.validateReactionCoefficients(
            "methane_combustion",
            listOf(1, 0, 1, 2),
        )
        assertTrue(!zeroCoefficient.isBalanced)
        assertNotNull(zeroCoefficient.errorMessage)
    }

    @Test
    fun pendulum_smallAnglePeriod_andEnergyConservation_noDamping() {
        val t = PhysicsSimulationEngine.pendulumSmallAnglePeriod(lengthM = 1.0f, gravityMs2 = 9.81f)
        assertEquals(2.006f, t, 0.02f)

        val params = PendulumParams(lengthM = 1.0f, gravityMs2 = 9.81f, initialAngleDeg = 30f, damping = 0f, massKg = 1f)
        val initial = PhysicsSimulationEngine.initialPendulumState(params)
        var s = initial
        repeat(100) {
            s = PhysicsSimulationEngine.stepPendulumRk4(s, params, 0.01f)
        }
        assertEquals(initial.totalEnergyJ, s.totalEnergyJ, 0.02f)
    }

    @Test
    fun circuitSolver_seriesLedSafe_andOvercurrentWarning() {
        val safe = CircuitSimulationEngine.solve(
            CircuitParams(sourceVoltageV = 9f, resistor1Ohm = 330f, resistor2Ohm = 470f, ledEnabled = true, topology = CircuitTopology.SERIES)
        )
        assertEquals(800f, safe.equivalentResistanceOhm, 0.1f)
        assertEquals(8.75f, safe.totalCurrentMa, 0.1f)
        assertNull(safe.warningAr)

        val hot = CircuitSimulationEngine.solve(
            CircuitParams(sourceVoltageV = 12f, resistor1Ohm = 50f, resistor2Ohm = 50f, ledEnabled = true, topology = CircuitTopology.SERIES)
        )
        assertTrue(hot.totalCurrentMa > 30f)
        assertNotNull(hot.warningAr)

        val scope = CircuitSimulationEngine.generateWaveform(ScopeWaveform.SINE, amplitudeV = 10f, frequencyHz = 50f)
        assertEquals(7.07f, scope.rmsV, 0.2f)
    }

    @Test
    fun chemistry_waterMolarMass_andAllReactionsBalanced() {
        val water = ChemistrySimulationEngine.moleculeById("h2o")
        assertEquals(18.015f, water.molarMassGPerMol, 0.02f)
        assertTrue(ChemistrySimulationEngine.reactions.all { it.isBalanced })
    }

    @Test
    fun weather_isaSeaLevel_andDewPoint_andCloudBase() {
        val sea = WeatherSimulationEngine.computeAtmosphere(altitudeKm = 0f, surfaceTempC = 15f, relativeHumidityPct = 100f)
        assertEquals(1013.25f, sea.pressureHpa, 1.0f)
        assertEquals(15f, sea.dewPointC, 0.2f)
        assertEquals(0f, sea.cloudBaseM, 5f)

        val aloft = WeatherSimulationEngine.computeAtmosphere(altitudeKm = 5f, surfaceTempC = 25f, relativeHumidityPct = 50f)
        assertTrue(aloft.pressureHpa < sea.pressureHpa)
        assertTrue(aloft.cloudBaseM > 1000f)
    }

    @Test
    fun algorithms_bubbleSort_insertionSort_binarySearch() {
        val data = listOf(42, 15, 27, 8, 35)
        val bubble = AlgorithmVisualizerEngine.trace(AlgorithmKind.BUBBLE_SORT, data)
        assertEquals(listOf(8, 15, 27, 35, 42), bubble.last().array)

        val insertion = AlgorithmVisualizerEngine.trace(AlgorithmKind.INSERTION_SORT, data)
        assertEquals(listOf(8, 15, 27, 35, 42), insertion.last().array)

        val search = AlgorithmVisualizerEngine.trace(AlgorithmKind.BINARY_SEARCH, data, target = 27)
        assertEquals("2", search.last().variables["foundAt"])
    }

    @Test
    fun objImporter_parsesQuadFaceIntoTwoTriangles() {
        val obj = """
            v 0 0 0
            v 1 0 0
            v 1 1 0
            v 0 1 0
            f 1 2 3 4
        """.trimIndent()
        val parsed = ObjImporter.parseObj(obj, "Square")
        assertEquals(2, parsed.triangleCount)
        assertTrue(BuiltIn3DModels.buildHeart().triangleCount > 50)
        assertTrue(BuiltIn3DModels.buildSmartphone().parts.size >= 6)
    }
}
