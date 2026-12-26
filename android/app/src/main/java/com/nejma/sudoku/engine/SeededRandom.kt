package com.nejma.sudoku.engine

/**
 * Pure deterministic PRNG (Mulberry32-style over 64-bit state) with no platform dependencies.
 * Guarantees the same seed produces the exact same sequence across devices and languages.
 */
class SeededRandom(seed: Long) {
    private var state: Long = seed xor 0x9E3779B97F4A7C15UL.toLong()

    /** Returns a pseudo-random unsigned 32-bit value inside [0, Int.MAX_VALUE]. */
    fun nextInt(): Int {
        state += 0x9E3779B97F4A7C15UL.toLong()
        var z = state
        z = (z xor (z ushr 30)) * 0xBF58476D1CE4E5B9UL.toLong()
        z = (z xor (z ushr 27)) * 0x94D049BB133111EBUL.toLong()
        z = z xor (z ushr 31)
        return (z and 0x7FFFFFFFL).toInt()
    }

    /** Returns an integer uniformly in [0, bound). */
    fun nextInt(bound: Int): Int {
        require(bound > 0) { "bound must be positive" }
        return nextInt() % bound
    }

    /** Shuffles a mutable list in-place using Fisher–Yates. */
    fun <T> shuffle(list: MutableList<T>) {
        for (i in list.lastIndex downTo 1) {
            val j = nextInt(i + 1)
            val tmp = list[i]
            list[i] = list[j]
            list[j] = tmp
        }
    }

    /** Shuffles an IntArray in-place using Fisher–Yates. */
    fun shuffle(array: IntArray) {
        for (i in array.lastIndex downTo 1) {
            val j = nextInt(i + 1)
            val tmp = array[i]
            array[i] = array[j]
            array[j] = tmp
        }
    }

    companion object {
        /** Computes a stable daily seed from a local calendar date (YYYY-MM-DD). */
        fun seedFromDate(year: Int, month: Int, day: Int): Long {
            val key = year * 10000L + month * 100L + day
            return key * 2654435761L xor 0x5A17E11EL
        }

        /** Formats YYYY-MM-DD key used across storage and Wall tiles. */
        fun dateKey(year: Int, month: Int, day: Int): String =
            // Locale.US: keys must use the same digits whatever language the phone is in.
            String.format(java.util.Locale.US, "%04d-%02d-%02d", year, month, day)
    }
}
