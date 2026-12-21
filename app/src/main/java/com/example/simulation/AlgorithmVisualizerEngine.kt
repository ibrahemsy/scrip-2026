package com.example.simulation

enum class AlgorithmKind(val id: String, val labelAr: String, val pseudocode: List<String>) {
    BUBBLE_SORT(
        id = "bubble",
        labelAr = "الفرز الفقاعي Bubble Sort",
        pseudocode = listOf(
            "for i = 0 .. n - 1:",
            "  for j = 0 .. n - i - 2:",
            "    if arr[j] > arr[j + 1]:",
            "      swap(arr[j], arr[j + 1])",
            "return arr (sorted)",
        ),
    ),
    INSERTION_SORT(
        id = "insertion",
        labelAr = "الفرز بالإدراج Insertion Sort",
        pseudocode = listOf(
            "for i = 1 .. n - 1:",
            "  key = arr[i]; j = i - 1",
            "  while j >= 0 and arr[j] > key:",
            "    arr[j + 1] = arr[j]; j--",
            "  arr[j + 1] = key",
        ),
    ),
    BINARY_SEARCH(
        id = "binary",
        labelAr = "البحث الثنائي Binary Search",
        pseudocode = listOf(
            "low = 0; high = n - 1",
            "while low <= high:",
            "  mid = (low + high) / 2",
            "  if arr[mid] == target: return mid",
            "  if arr[mid] < target: low = mid + 1 else high = mid - 1",
        ),
    ),
}

data class AlgorithmStep(
    val stepIndex: Int,
    val array: List<Int>,
    val activeIndices: Set<Int> = emptySet(),
    val swappedIndices: Set<Int> = emptySet(),
    val sortedIndices: Set<Int> = emptySet(),
    val activeLine: Int,
    val variables: Map<String, String>,
    val explanationAr: String,
)

/**
 * Step-trace generator supporting Time Machine scrubbing (forward/backward)
 * with live variable inspection and pseudocode line highlighting.
 */
object AlgorithmVisualizerEngine {

    fun trace(kind: AlgorithmKind, input: List<Int>, target: Int = 27): List<AlgorithmStep> {
        return when (kind) {
            AlgorithmKind.BUBBLE_SORT -> traceBubbleSort(input)
            AlgorithmKind.INSERTION_SORT -> traceInsertionSort(input)
            AlgorithmKind.BINARY_SEARCH -> traceBinarySearch(input.sorted(), target)
        }
    }

    private fun traceBubbleSort(input: List<Int>): List<AlgorithmStep> {
        val arr = input.toMutableList()
        val n = arr.size
        val steps = mutableListOf<AlgorithmStep>()
        val sorted = mutableSetOf<Int>()
        steps += AlgorithmStep(0, arr.toList(), activeLine = 0, variables = mapOf("n" to "$n"), explanationAr = "بداية الخوارزمية مع مصفوفة من $n عناصر.")

        for (i in 0 until n) {
            for (j in 0 until n - i - 1) {
                steps += AlgorithmStep(
                    stepIndex = steps.size,
                    array = arr.toList(),
                    activeIndices = setOf(j, j + 1),
                    sortedIndices = sorted.toSet(),
                    activeLine = 2,
                    variables = mapOf("i" to "$i", "j" to "$j", "arr[j]" to "${arr[j]}", "arr[j+1]" to "${arr[j + 1]}"),
                    explanationAr = "مقارنة العنصر ${arr[j]} مع جاره ${arr[j + 1]}.",
                )
                if (arr[j] > arr[j + 1]) {
                    val tmp = arr[j]; arr[j] = arr[j + 1]; arr[j + 1] = tmp
                    steps += AlgorithmStep(
                        stepIndex = steps.size,
                        array = arr.toList(),
                        swappedIndices = setOf(j, j + 1),
                        sortedIndices = sorted.toSet(),
                        activeLine = 3,
                        variables = mapOf("i" to "$i", "j" to "$j", "swapped" to "${arr[j + 1]} ↔ ${arr[j]}"),
                        explanationAr = "لأن ${arr[j + 1]} أكبر من ${arr[j]}، تم التبديل بينهما.",
                    )
                }
            }
            sorted += (n - 1 - i)
        }
        steps += AlgorithmStep(
            stepIndex = steps.size,
            array = arr.toList(),
            sortedIndices = arr.indices.toSet(),
            activeLine = 4,
            variables = mapOf("status" to "sorted"),
            explanationAr = "اكتمل الفرز! جميع العناصر مرتبة تصاعدياً.",
        )
        return steps
    }

    private fun traceInsertionSort(input: List<Int>): List<AlgorithmStep> {
        val arr = input.toMutableList()
        val n = arr.size
        val steps = mutableListOf<AlgorithmStep>()
        steps += AlgorithmStep(0, arr.toList(), sortedIndices = setOf(0), activeLine = 0, variables = mapOf("n" to "$n"), explanationAr = "العنصر الأول يُعد مرتباً مبدئياً.")

        for (i in 1 until n) {
            val key = arr[i]
            var j = i - 1
            steps += AlgorithmStep(
                stepIndex = steps.size,
                array = arr.toList(),
                activeIndices = setOf(i),
                sortedIndices = (0 until i).toSet(),
                activeLine = 1,
                variables = mapOf("i" to "$i", "key" to "$key", "j" to "$j"),
                explanationAr = "اختيار key = $key لإدراجه في مكانه الصحيح.",
            )
            while (j >= 0 && arr[j] > key) {
                arr[j + 1] = arr[j]
                steps += AlgorithmStep(
                    stepIndex = steps.size,
                    array = arr.toList(),
                    swappedIndices = setOf(j, j + 1),
                    sortedIndices = (0 until i).toSet(),
                    activeLine = 3,
                    variables = mapOf("key" to "$key", "j" to "$j", "moved" to "${arr[j]}"),
                    explanationAr = "إزاحة العنصر ${arr[j]} خطوة لليمين لفتح مكان للقيمة $key.",
                )
                j--
            }
            arr[j + 1] = key
            steps += AlgorithmStep(
                stepIndex = steps.size,
                array = arr.toList(),
                activeIndices = setOf(j + 1),
                sortedIndices = (0..i).toSet(),
                activeLine = 4,
                variables = mapOf("insertedAt" to "${j + 1}", "key" to "$key"),
                explanationAr = "إدراج $key في الموضع ${j + 1}.",
            )
        }
        return steps
    }

    private fun traceBinarySearch(sortedArr: List<Int>, target: Int): List<AlgorithmStep> {
        val steps = mutableListOf<AlgorithmStep>()
        var low = 0
        var high = sortedArr.lastIndex
        steps += AlgorithmStep(
            0, sortedArr, activeLine = 0,
            variables = mapOf("low" to "$low", "high" to "$high", "target" to "$target"),
            explanationAr = "البحث عن القيمة $target في مصفوفة مرتبة باستخدام البحث الثنائي O(log n).",
        )
        while (low <= high) {
            val mid = (low + high) / 2
            val v = sortedArr[mid]
            steps += AlgorithmStep(
                stepIndex = steps.size,
                array = sortedArr,
                activeIndices = setOf(mid),
                sortedIndices = (low..high).toSet(),
                activeLine = 2,
                variables = mapOf("low" to "$low", "mid" to "$mid", "high" to "$high", "arr[mid]" to "$v"),
                explanationAr = "فحص العنصر الأوسط arr[$mid] = $v مقارنة بالهدف $target.",
            )
            if (v == target) {
                steps += AlgorithmStep(
                    stepIndex = steps.size,
                    array = sortedArr,
                    swappedIndices = setOf(mid),
                    activeLine = 3,
                    variables = mapOf("foundAt" to "$mid", "target" to "$target"),
                    explanationAr = "تم العثور على $target عند الفهرس $mid!",
                )
                return steps
            }
            if (v < target) low = mid + 1 else high = mid - 1
        }
        steps += AlgorithmStep(
            stepIndex = steps.size,
            array = sortedArr,
            activeLine = 4,
            variables = mapOf("found" to "false", "target" to "$target"),
            explanationAr = "القيمة $target غير موجودة في المصفوفة.",
        )
        return steps
    }
}
