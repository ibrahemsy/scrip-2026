package com.example.drawing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SketchLibraryTest {
    @Test
    fun libraryContainsSixtyEightUniqueEditableSketches() {
        val assets = SketchLibrary.assets
        assertEquals(100, assets.size)
        assertEquals(assets.size, assets.map { it.id }.toSet().size)
        assertTrue(assets.all { it.id.isNotBlank() && it.labelAr.isNotBlank() && it.keywords.isNotEmpty() })
        assertTrue(assets.count { it.categoryAr == "الرياضيات" } >= 10)
        assertTrue(assets.count { it.categoryAr == "الفيزياء" } >= 10)
        assertTrue(assets.count { it.categoryAr == "الكيمياء" } >= 12)
        assertTrue(assets.count { it.categoryAr == "الأحياء" } >= 6)
        assertTrue(assets.count { it.categoryAr == "الهندسة" } >= 5)
        assertTrue(assets.count { it.categoryAr == "العلوم الطبية" } >= 3)
        assertTrue(assets.count { it.categoryAr == "الحوسبة" } >= 3)
        assertTrue(assets.count { it.categoryAr == "الجغرافيا" } >= 2)
        assertTrue(assets.count { it.categoryAr == "العمارة" } >= 1)
    }

    @Test
    fun newAcademicSketchesAreSearchableAndSelectable() {
        val ids = SketchLibrary.allSketchIds()
        listOf(
            "math_coordinate_plane", "math_sine_wave", "physics_projectile",
            "physics_circuit", "chem_periodic_table", "chem_distillation",
            "bio_plant_cell", "bio_lungs", "engineering_bridge", "engineering_turbine",
        ).forEach { id ->
            assertTrue("Missing sketch $id", SketchLibrary.contains(id))
            assertTrue(ids.contains(id))
        }
        assertEquals("physics_projectile", SketchLibrary.suggestSketchForText("trajectory", 0))
        assertEquals("chem_periodic_table", SketchLibrary.suggestSketchForText("periodic table", 0))
        assertEquals("math_derivative_tangent", SketchLibrary.suggestSketchForText("tangent", 0))
        assertEquals("bio_neuron", SketchLibrary.suggestSketchForText("neuron", 0))
        assertEquals("computer_database_schema", SketchLibrary.suggestSketchForText("database schema", 0))
    }

    @Test
    fun sketchSearchDoesNotReturnBlankIds() {
        assertFalse(SketchLibrary.allSketchIds().any { it.isBlank() })
    }
}
