package com.github.nrfr

import com.github.nrfr.data.Startup
import com.github.nrfr.model.SimCardInfo
import org.junit.Assert.*
import org.junit.Test

class StartupTest {
    private val first = SimCardInfo(1, 90, "")
    private val second = SimCardInfo(2, 5, "")
    private val both = listOf(second, first)

    @Test fun askAndEmpty() {
        Startup.entries.forEach { assertNull(it.resolve(emptyList(), 1)) }
        assertNull(Startup.Ask.resolve(both, 1))
        assertNull(Startup.Ask.resolve(listOf(second), 2))
        assertNull(Startup.Last.resolve(both, 0))
    }

    @Test fun selectBySlotNotSubscriptionOrListPosition() {
        assertEquals(first, Startup.First.resolve(both, 2))
        assertEquals(second, Startup.Second.resolve(both, 1))
        assertEquals(second, Startup.Last.resolve(both, 2))
        assertEquals(first, Startup.Last.resolve(both, 1))
    }

    @Test fun onlyAvailableCard() {
        assertEquals(first, Startup.Second.resolve(listOf(first), 0))
        assertEquals(second, Startup.First.resolve(listOf(second), 0))
        assertEquals(second, Startup.Last.resolve(listOf(second), 1))
        assertEquals(first, Startup.Last.resolve(listOf(first), 0))
    }
}
