package com.github.nrfr

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4

import com.github.nrfr.data.Profile
import com.github.nrfr.data.Profiles
import org.junit.Test
import org.junit.runner.RunWith

import org.junit.Assert.*

/**
 * Instrumented test, which will execute on an Android device.
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @Test
    fun useAppContext() {
        // Context of the app under test.
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertTrue(appContext.packageName in setOf("io.github.feidiechifan.nrfrnext.debug", "com.github.nrfr.root"))
    }

    @Test
    fun profilesRemainSeparateAcrossSlots() {
        // Only the test APK owns these preferences.
        val context = InstrumentationRegistry.getInstrumentation().context
        val one = Profile("JP", "Test", pinned = true)
        val two = Profile("US", "")
        Profiles(context).apply {
            save(1, listOf(one, two))
            save(2, listOf(two))
            record(1, one)
            record(2, two)
            save(1, listOf(two, one))
        }
        Profiles(context).apply {
            assertEquals(listOf(two, one), list(1))
            assertEquals(listOf(two), list(2))
            assertEquals(one, recent(1))
            assertEquals(two, recent(2))
            save(1, emptyList())
            assertEquals(listOf(two), list(2))
        }
    }
}
