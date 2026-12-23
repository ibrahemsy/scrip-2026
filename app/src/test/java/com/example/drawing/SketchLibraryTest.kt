package com.example.drawing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SketchLibraryTest {
    @Test
    fun libraryContainsOneHundredUniqueEditableSketches() {
        val assets = SketchLibrary.assets
        assertEquals(100, assets.size)
        assertEquals(assets.size, assets.map { it.id }.toSet().size)
        assertTrue(assets.all { it.id.isNotBlank() && it.labelAr.isNotBlank() && it.keywords.isNotEmpty() })
        assertEquals(15, assets.count { it.categoryAr == "الرياضيات" })
        assertEquals(15, assets.count { it.categoryAr == "الفيزياء" })
        assertEquals(16, assets.count { it.categoryAr == "الكيمياء" })
        assertEquals(12, assets.count { it.categoryAr == "الأحياء" })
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
            "math_derivative_tangent", "math_complex_plane", "math_histogram", "math_logarithm_curve", "math_box_plot",
            "physics_magnetic_field", "physics_mirror_ray", "physics_pressure", "physics_transformer", "physics_thermometer",
            "chem_bohr_model", "chem_electrolysis", "chem_ph_scale", "chem_gas_syringe",
            "bio_heart", "bio_neuron", "bio_eye", "bio_ear", "bio_blood_cells", "bio_dna_replication",
            "medical_skeleton", "medical_kidney", "medical_pulse",
            "computer_network_topology", "computer_binary_tree", "computer_database_schema",
            "geography_contour_map", "geography_volcano",
            "engineering_gearbox", "engineering_robot_arm", "engineering_beam_loads",
            "architecture_floor_plan",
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
