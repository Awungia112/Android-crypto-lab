package io.github.awungia112.cryptolab.core

import kotlin.test.Test
import kotlin.test.assertEquals

class StatsTest {
    @Test
    fun oddAndEvenCounts() {
        assertEquals(Stats(3, 1.0, 2.0, 90.0), Stats.of(listOf(90.0, 1.0, 2.0)))
        assertEquals(Stats(4, 1.0, 2.5, 4.0), Stats.of(listOf(4.0, 1.0, 3.0, 2.0)))
    }
}
