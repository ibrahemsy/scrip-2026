package com.example

import com.example.model.StudioEngineRegistry
import com.example.study.CoreScienceLabCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreScienceLabCatalogTest {
    @Test
    fun scienceCatalogHasUniqueIdsAndEveryLabIsRegistered() {
        val ids = CoreScienceLabCatalog.definitions.map { it.id }
        assertEquals(53, ids.size)
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(StudioEngineRegistry.modules.map { it.id }.containsAll(ids))
        val advancedIds = com.example.study.AdvancedScienceLabCatalog.definitions.map { it.id }
        assertEquals(36, advancedIds.size)
        assertEquals(advancedIds.size, advancedIds.toSet().size)
        assertTrue(StudioEngineRegistry.modules.map { it.id }.containsAll(advancedIds))
        assertEquals(126, StudioEngineRegistry.modules.size)
    }

    @Test
    fun algebraLinearEquationSolvesAndChecks() {
        val result = CoreScienceLabCatalog.calculate("math-algebra", mapOf("a" to "3", "b" to "-12"))
        assertTrue(result.details.any { it.contains("x = 4.000") })
        assertTrue(result.details.any { it.contains("تحقق") && it.endsWith("0.000") })
    }

    @Test
    fun linearSystemUsesDeterminantAndCramersRule() {
        val result = CoreScienceLabCatalog.calculate(
            "math-systems",
            mapOf("a1" to "2", "b1" to "1", "c1" to "5", "a2" to "1", "b2" to "-1", "c2" to "1"),
        )
        assertTrue(result.details.any { it == "x = 2.000" })
        assertTrue(result.details.any { it == "y = 1.000" })
    }

    @Test
    fun trigonometryComputesRightTriangleSides() {
        val result = CoreScienceLabCatalog.calculate("math-trigonometry", mapOf("angle" to "30", "hypotenuse" to "10"))
        assertTrue(result.details.any { it.contains("الضلع المقابل = 5.000") })
        assertTrue(result.details.any { it.contains("الضلع المجاور = 8.660") })
    }

    @Test
    fun physicsKinematicsComputesVelocityAndDisplacement() {
        val result = CoreScienceLabCatalog.calculate("physics-kinematics", mapOf("u" to "5", "a" to "2", "t" to "4"))
        assertTrue(result.details.any { it.contains("13.000 m/s") })
        assertTrue(result.details.any { it.contains("36.000 m") })
    }

    @Test
    fun physicsWorkEnergyCalculatesThreeEnergyMeasures() {
        val result = CoreScienceLabCatalog.calculate(
            "physics-work-energy",
            mapOf("force" to "20", "distance" to "3", "mass" to "2", "speed" to "4", "height" to "5"),
        )
        assertTrue(result.details.any { it.contains("60.000 J") })
        assertTrue(result.details.any { it.contains("16.000 J") })
        assertTrue(result.details.any { it.contains("98.100 J") })
    }

    @Test
    fun molarMassParserSupportsNestedParentheses() {
        val result = CoreScienceLabCatalog.calculate("chem-molar-mass", mapOf("formula" to "Ca(OH)2"))
        assertTrue(result.details.any { it.contains("74.092 g/mol") })
    }

    @Test
    fun pHCalculatorUsesBaseTenLogarithm() {
        val result = CoreScienceLabCatalog.calculate("chem-ph", mapOf("concentration" to "0.001"))
        assertTrue(result.details.any { it.contains("3.000") })
    }

    @Test
    fun idealGasCalculatorUsesKelvinAndPascals() {
        val result = CoreScienceLabCatalog.calculate(
            "chem-gases",
            mapOf("pressure" to "101325", "moles" to "1", "temperature" to "273.15"),
        )
        assertTrue(result.details.any { it.contains("0.022 m³") })
    }

    @Test
    fun modernPhysicsComputesPhotonAndRestEnergy() {
        val result = CoreScienceLabCatalog.calculate(
            "physics-modern",
            mapOf("frequency" to "500000000000000", "mass" to "0.001"),
        )
        assertTrue(result.details.any { it.contains("3.313035e-19") })
        assertTrue(result.details.any { it.contains("89875517873681") })
    }
    @Test
    fun advancedScienceLabsAllHaveUniqueFormativeQuestions() {
        val ids = com.example.study.AdvancedScienceLabCatalog.definitions.map { it.id }
        assertEquals(ids.size, com.example.study.AdvancedScienceQuizCatalog.size)
        assertTrue(ids.all { com.example.study.AdvancedScienceQuizCatalog.hasQuiz(it) })
    }

    @Test
    fun advancedMathPhysicsChemistryCalculatorsReturnResults() {
        assertTrue(com.example.study.AdvancedScienceLabCatalog.calculate("math-complex", mapOf("re" to "3", "im" to "4")).details.any { it.contains("5.000") })
        assertTrue(com.example.study.AdvancedScienceLabCatalog.calculate("physics-projectile", mapOf("speed" to "20", "angle" to "45")).details.any { it.contains("40.789") })
        assertTrue(com.example.study.AdvancedScienceLabCatalog.calculate("chem-buffer", mapOf("pka" to "4.76", "ratio" to "1")).details.any { it.contains("4.760") })
        assertTrue(com.example.study.AdvancedScienceLabCatalog.calculate("chem-spectroscopy", mapOf("epsilon" to "100", "concentration" to "0.01", "path" to "1")).details.any { it.contains("1.000") })
    }
}
