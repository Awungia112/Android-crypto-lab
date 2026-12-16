package io.github.awungia112.cryptolab.core

/**
 * Summary of a set of timings. We report the median, not the average: one slow run
 * (the first call, or the phone doing something else) pulls an average up but barely
 * moves the median.
 */
data class Stats(val count: Int, val min: Double, val median: Double, val max: Double) {
    companion object {
        fun of(values: List<Double>): Stats {
            require(values.isNotEmpty()) { "no values" }
            val s = values.sorted()
            val mid = s.size / 2
            val median = if (s.size % 2 == 1) s[mid] else (s[mid - 1] + s[mid]) / 2
            return Stats(s.size, s.first(), median, s.last())
        }
    }
}
