package com.example

import com.example.simulation.ChemistrySimulationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChemistryReactionBalancingTest {

    @Test
    fun methaneCombustionCoefficients_areValidatedByAtomConservation() {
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
    fun formulaParser_countsMultiDigitSubscriptsAndTwoLetterElements() {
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
    fun everyPublishedReactionHasAValidReferenceCoefficientSet() {
        ChemistrySimulationEngine.reactions.forEach { reaction ->
            val result = ChemistrySimulationEngine.validateReactionCoefficients(
                reaction.id,
                reaction.balancedCoefficients,
            )
            assertTrue("Reference coefficients for ${reaction.id} should balance", result.isBalanced)
            assertEquals(
                ChemistrySimulationEngine.formatReactionWithCoefficients(
                    reaction.id,
                    reaction.balancedCoefficients,
                ),
                ChemistrySimulationEngine.formatReactionWithCoefficients(
                    reaction.id,
                    reaction.balancedCoefficients,
                ),
            )
        }
    }

    @Test
    fun invalidCoefficientCountAndZeroCoefficientAreRejected() {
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
    fun equationFormatterRendersUserCoefficients() {
        assertEquals(
            "CH4 + 2O2 → CO2 + 2H2O",
            ChemistrySimulationEngine.formatReactionWithCoefficients(
                "methane_combustion",
                listOf(1, 2, 1, 2),
            ),
        )
    }
}
