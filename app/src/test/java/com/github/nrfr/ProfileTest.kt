package com.github.nrfr

import com.github.nrfr.data.Profile
import com.github.nrfr.model.SimCardInfo
import org.junit.Assert.*
import org.junit.Test

class ProfileTest {
    private val card = SimCardInfo(1, 7, "Demo", mapOf("国家码" to "jp", "运营商名称" to "Test"))

    @Test fun verifyRequestedFieldsOnly() {
        assertTrue(Profile("JP", "").matches(card))
        assertTrue(Profile("", "Test").matches(card))
        assertEquals(Profile("JP", "Test"), Profile.from(card))
        assertFalse(Profile("CN", "Test").matches(card))
        assertFalse(Profile("JP", "Other").matches(card))
        assertFalse(Profile("JP", "").matches(card.copy(currentConfig = emptyMap())))
    }

    @Test fun validatePartialProfiles() {
        assertFalse(Profile("", "").valid)
        assertFalse(Profile("J", "Test").valid)
        assertFalse(Profile("JP", "  ").valid)
        assertTrue(Profile("", "Test").valid)
        assertTrue(Profile("JP", "").valid)
    }
}
