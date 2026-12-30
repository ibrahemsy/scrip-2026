package com.example.simulation

data class AtomSpec(
    val symbol: String,
    val nameAr: String,
    val atomicMass: Float,
    val x: Float,
    val y: Float,
    val z: Float,
    val radius: Float,
    val colorArgb: Int,
)

data class BondSpec(val fromIndex: Int, val toIndex: Int, val order: Int = 1)

data class MoleculeModel(
    val id: String,
    val formula: String,
    val nameAr: String,
    val geometryAr: String,
    val polarityAr: String,
    val bondAngleDeg: String,
    val atoms: List<AtomSpec>,
    val bonds: List<BondSpec>,
) {
    val molarMassGPerMol: Float
        get() = atoms.sumOf { it.atomicMass.toDouble() }.toFloat()
}

data class BalancedReaction(
    val id: String,
    val titleAr: String,
    val equation: String,
    val typeAr: String,
    val explanationAr: String,
    val atomCountsCheck: Map<String, Pair<Int, Int>>, // symbol -> (reactants, products)
    val reactants: List<String> = emptyList(),
    val products: List<String> = emptyList(),
    val balancedCoefficients: List<Int> = emptyList(),
) {
    val isBalanced: Boolean get() = atomCountsCheck.values.all { it.first == it.second }
}

data class ReactionBalanceResult(
    val isBalanced: Boolean,
    val atomCounts: Map<String, Pair<Int, Int>>,
    val errorMessage: String? = null,
)

private const val COL_H = 0xFFF8FAFC.toInt()
private const val COL_C = 0xFF334155.toInt()
private const val COL_O = 0xFFEF4444.toInt()
private const val COL_N = 0xFF3B82F6.toInt()
private const val COL_S = 0xFFEAB308.toInt()
private const val COL_NA = 0xFF8B5CF6.toInt()
private const val COL_CL = 0xFF22C55E.toInt()

/**
 * 3D CPK molecular library & verified balanced chemical reactions.
 */
object ChemistrySimulationEngine {

    val molecules: List<MoleculeModel> = listOf(
        MoleculeModel(
            id = "h2o",
            formula = "H₂O",
            nameAr = "الماء",
            geometryAr = "منحنية (Bent)",
            polarityAr = "جزيء قطبي",
            bondAngleDeg = "104.5°",
            atoms = listOf(
                AtomSpec("O", "أكسجين", 15.999f, 0f, 0.2f, 0f, 0.56f, COL_O),
                AtomSpec("H", "هيدروجين", 1.008f, -0.76f, -0.39f, 0f, 0.36f, COL_H),
                AtomSpec("H", "هيدروجين", 1.008f, 0.76f, -0.39f, 0f, 0.36f, COL_H),
            ),
            bonds = listOf(BondSpec(0, 1, 1), BondSpec(0, 2, 1)),
        ),
        MoleculeModel(
            id = "co2",
            formula = "CO₂",
            nameAr = "ثاني أكسيد الكربون",
            geometryAr = "خطية (Linear)",
            polarityAr = "غير قطبي",
            bondAngleDeg = "180°",
            atoms = listOf(
                AtomSpec("C", "كربون", 12.011f, 0f, 0f, 0f, 0.54f, COL_C),
                AtomSpec("O", "أكسجين", 15.999f, -1.16f, 0f, 0f, 0.50f, COL_O),
                AtomSpec("O", "أكسجين", 15.999f, 1.16f, 0f, 0f, 0.50f, COL_O),
            ),
            bonds = listOf(BondSpec(0, 1, 2), BondSpec(0, 2, 2)),
        ),
        MoleculeModel(
            id = "ch4",
            formula = "CH₄",
            nameAr = "الميثان",
            geometryAr = "رباعية السطوح (Tetrahedral)",
            polarityAr = "غير قطبي",
            bondAngleDeg = "109.5°",
            atoms = listOf(
                AtomSpec("C", "كربون", 12.011f, 0f, 0f, 0f, 0.54f, COL_C),
                AtomSpec("H", "هيدروجين", 1.008f, 0.63f, 0.63f, 0.63f, 0.34f, COL_H),
                AtomSpec("H", "هيدروجين", 1.008f, -0.63f, -0.63f, 0.63f, 0.34f, COL_H),
                AtomSpec("H", "هيدروجين", 1.008f, -0.63f, 0.63f, -0.63f, 0.34f, COL_H),
                AtomSpec("H", "هيدروجين", 1.008f, 0.63f, -0.63f, -0.63f, 0.34f, COL_H),
            ),
            bonds = listOf(BondSpec(0, 1), BondSpec(0, 2), BondSpec(0, 3), BondSpec(0, 4)),
        ),
        MoleculeModel(
            id = "nh3",
            formula = "NH₃",
            nameAr = "الأمونيا",
            geometryAr = "هرمية مثلثية",
            polarityAr = "جزيء قطبي",
            bondAngleDeg = "107°",
            atoms = listOf(
                AtomSpec("N", "نيتروجين", 14.007f, 0f, 0.32f, 0f, 0.52f, COL_N),
                AtomSpec("H", "هيدروجين", 1.008f, 0.85f, -0.3f, 0f, 0.34f, COL_H),
                AtomSpec("H", "هيدروجين", 1.008f, -0.43f, -0.3f, 0.74f, 0.34f, COL_H),
                AtomSpec("H", "هيدروجين", 1.008f, -0.43f, -0.3f, -0.74f, 0.34f, COL_H),
            ),
            bonds = listOf(BondSpec(0, 1), BondSpec(0, 2), BondSpec(0, 3)),
        ),
        MoleculeModel(
            id = "nacl",
            formula = "NaCl",
            nameAr = "كلوريد الصوديوم (ملح الطعام)",
            geometryAr = "رابطة أيونية ثنائية",
            polarityAr = "أيوني قطبي",
            bondAngleDeg = "180°",
            atoms = listOf(
                AtomSpec("Na", "صوديوم", 22.990f, -0.82f, 0f, 0f, 0.60f, COL_NA),
                AtomSpec("Cl", "كلور", 35.45f, 0.82f, 0f, 0f, 0.64f, COL_CL),
            ),
            bonds = listOf(BondSpec(0, 1, 1)),
        ),
        MoleculeModel(
            id = "h2so4",
            formula = "H₂SO₄",
            nameAr = "حمض الكبريتيك",
            geometryAr = "رباعي السطوح حول الكبريت",
            polarityAr = "حمض قوي قطبي",
            bondAngleDeg = "109.5°",
            atoms = listOf(
                AtomSpec("S", "كبريت", 32.06f, 0f, 0f, 0f, 0.58f, COL_S),
                AtomSpec("O", "أكسجين", 15.999f, 0.9f, 0.8f, 0f, 0.44f, COL_O),
                AtomSpec("O", "أكسجين", 15.999f, -0.9f, 0.8f, 0f, 0.44f, COL_O),
                AtomSpec("O", "أكسجين", 15.999f, 0.0f, -0.8f, 0.95f, 0.44f, COL_O),
                AtomSpec("O", "أكسجين", 15.999f, 0.0f, -0.8f, -0.95f, 0.44f, COL_O),
                AtomSpec("H", "هيدروجين", 1.008f, 0.5f, -1.2f, 1.45f, 0.28f, COL_H),
                AtomSpec("H", "هيدروجين", 1.008f, -0.5f, -1.2f, -1.45f, 0.28f, COL_H),
            ),
            bonds = listOf(
                BondSpec(0, 1, 2), BondSpec(0, 2, 2),
                BondSpec(0, 3, 1), BondSpec(0, 4, 1),
                BondSpec(3, 5, 1), BondSpec(4, 6, 1),
            ),
        ),
    )

    val reactions: List<BalancedReaction> = listOf(
        BalancedReaction(
            id = "photosynthesis",
            titleAr = "البناء الضوئي",
            equation = "6CO₂ + 6H₂O → C₆H₁₂O₆ + 6O₂",
            typeAr = "تفاعل حيوي ماص للطاقة",
            explanationAr = "تحوّل النباتات ثاني أكسيد الكربون والماء بمساعدة الضوء إلى جلوكوز وأكسجين.",
            atomCountsCheck = mapOf("C" to (6 to 6), "H" to (12 to 12), "O" to (18 to 18)),
            reactants = listOf("CO2", "H2O"),
            products = listOf("C6H12O6", "O2"),
            balancedCoefficients = listOf(6, 6, 1, 6),
        ),
        BalancedReaction(
            id = "methane_combustion",
            titleAr = "احتراق الميثان",
            equation = "CH₄ + 2O₂ → CO₂ + 2H₂O",
            typeAr = "احتراق طارد للحرارة",
            explanationAr = "يتفاعل الميثان مع الأكسجين منتجاً ثاني أكسيد الكربون وبخار الماء وطاقة حرارية.",
            atomCountsCheck = mapOf("C" to (1 to 1), "H" to (4 to 4), "O" to (4 to 4)),
            reactants = listOf("CH4", "O2"),
            products = listOf("CO2", "H2O"),
            balancedCoefficients = listOf(1, 2, 1, 2),
        ),
        BalancedReaction(
            id = "neutralization",
            titleAr = "تعادل حمض وقاعدة",
            equation = "HCl + NaOH → NaCl + H₂O",
            typeAr = "تفاعل تعادل",
            explanationAr = "ينتج عن تفاعل حمض قوي مع قاعدة قوية ملح الطعام والماء.",
            atomCountsCheck = mapOf("H" to (2 to 2), "Cl" to (1 to 1), "Na" to (1 to 1), "O" to (1 to 1)),
            reactants = listOf("HCl", "NaOH"),
            products = listOf("NaCl", "H2O"),
            balancedCoefficients = listOf(1, 1, 1, 1),
        ),
        BalancedReaction(
            id = "electrolysis",
            titleAr = "التحليل الكهربائي للماء",
            equation = "2H₂O → 2H₂ + O₂",
            typeAr = "تفكك كهربائي",
            explanationAr = "يفصل التيار الكهربائي الماء إلى غازي الهيدروجين والأكسجين بنسبة حجمية 2:1.",
            atomCountsCheck = mapOf("H" to (4 to 4), "O" to (2 to 2)),
            reactants = listOf("H2O"),
            products = listOf("H2", "O2"),
            balancedCoefficients = listOf(2, 2, 1),
        ),
    )

    /**
     * Parses a simple molecular formula containing element symbols and integer subscripts.
     * Parenthesized polyatomic groups are intentionally rejected until group parsing is added.
     */
    fun countAtomsInFormula(formula: String): Map<String, Int> {
        val source = formula.trim()
        require(source.isNotEmpty()) { "الصيغة الكيميائية فارغة." }
        val counts = linkedMapOf<String, Int>()
        var index = 0
        while (index < source.length) {
            val first = source[index]
            require(first in 'A'..'Z') { "صيغة كيميائية غير مدعومة قرب الموضع ${index + 1}." }
            val symbol = buildString {
                append(first)
                index++
                if (index < source.length && source[index] in 'a'..'z') {
                    append(source[index])
                    index++
                }
            }
            val digitsStart = index
            while (index < source.length && source[index].isDigit()) index++
            val multiplier = if (digitsStart == index) 1 else source.substring(digitsStart, index).toIntOrNull()
                ?: throw IllegalArgumentException("عدد الذرات في الصيغة غير صالح.")
            require(multiplier in 1..10_000) { "عدد الذرات يتجاوز الحد المسموح." }
            counts[symbol] = (counts[symbol] ?: 0) + multiplier
        }
        return counts.toSortedMap()
    }

    /**
     * Validates user-entered integer coefficients using atom conservation on both sides.
     * Coefficient order is reactants first, then products.
     */
    fun validateReactionCoefficients(reactionId: String, coefficients: List<Int>): ReactionBalanceResult {
        val reaction = reactions.firstOrNull { it.id == reactionId }
            ?: return ReactionBalanceResult(false, emptyMap(), "التفاعل المحدد غير موجود.")
        val species = reaction.reactants + reaction.products
        if (species.isEmpty() || reaction.reactants.isEmpty() || reaction.products.isEmpty()) {
            return ReactionBalanceResult(false, emptyMap(), "لا تتوفر بيانات المواد اللازمة لهذا التمرين.")
        }
        if (coefficients.size != species.size) {
            return ReactionBalanceResult(false, emptyMap(), "عدد المعاملات لا يطابق عدد المواد.")
        }
        if (coefficients.any { it !in 1..20 }) {
            return ReactionBalanceResult(false, emptyMap(), "يجب أن يكون كل معامل عدداً صحيحاً من 1 إلى 20.")
        }

        val left = linkedMapOf<String, Int>()
        val right = linkedMapOf<String, Int>()
        try {
            species.forEachIndexed { index, formula ->
                val destination = if (index < reaction.reactants.size) left else right
                val coefficient = coefficients[index]
                countAtomsInFormula(formula).forEach { (symbol, atoms) ->
                    destination[symbol] = (destination[symbol] ?: 0) + atoms * coefficient
                }
            }
        } catch (failure: IllegalArgumentException) {
            return ReactionBalanceResult(false, emptyMap(), failure.localizedMessage ?: "صيغة كيميائية غير صالحة.")
        }

        val elements = (left.keys + right.keys).toSortedSet()
        val atomCounts = elements.associateWith { symbol ->
            (left[symbol] ?: 0) to (right[symbol] ?: 0)
        }
        return ReactionBalanceResult(
            isBalanced = atomCounts.values.all { (reactants, products) -> reactants == products },
            atomCounts = atomCounts,
        )
    }

    fun formatReactionWithCoefficients(reactionId: String, coefficients: List<Int>): String? {
        val reaction = reactions.firstOrNull { it.id == reactionId } ?: return null
        val species = reaction.reactants + reaction.products
        if (species.size != coefficients.size || coefficients.any { it !in 1..20 }) return null
        fun component(index: Int): String {
            val coefficient = coefficients[index]
            val formula = species[index]
            return (if (coefficient == 1) "" else coefficient.toString()) + formula
        }
        val left = reaction.reactants.indices.joinToString(" + ") { component(it) }
        val right = reaction.products.indices.joinToString(" + ") { component(reaction.reactants.size + it) }
        return "$left → $right"
    }

    fun moleculeById(id: String): MoleculeModel = molecules.firstOrNull { it.id == id } ?: molecules.first()
}
