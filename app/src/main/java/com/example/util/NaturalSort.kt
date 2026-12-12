package com.example.util

/**
 * Natural alphanumeric comparator so "2.jpg" comes before "10.jpg" and "ch1_p02.png" before "ch1_p10.png".
 */
object NaturalSort {
    private val chunkRegex = Regex("(\\d+|\\D+)")

    val comparator: Comparator<String> = Comparator { a, b ->
        compareStrings(a, b)
    }

    fun compareStrings(a: String, b: String): Int {
        val partsA = chunkRegex.findAll(a.lowercase()).map { it.value }.toList()
        val partsB = chunkRegex.findAll(b.lowercase()).map { it.value }.toList()
        val max = minOf(partsA.size, partsB.size)

        for (i in 0 until max) {
            val chunkA = partsA[i]
            val chunkB = partsB[i]

            val numA = chunkA.toBigIntegerOrNull()
            val numB = chunkB.toBigIntegerOrNull()

            val result = if (numA != null && numB != null) {
                val cmp = numA.compareTo(numB)
                if (cmp != 0) cmp else chunkA.length.compareTo(chunkB.length)
            } else {
                chunkA.compareTo(chunkB)
            }

            if (result != 0) return result
        }
        return partsA.size.compareTo(partsB.size)
    }
}
