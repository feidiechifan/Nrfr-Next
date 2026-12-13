package com.github.nrfr

import com.github.nrfr.data.Profile
import com.github.nrfr.data.PresetCarriers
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

    @Test fun countryChangesRespectRegionsAndLegacyNames() {
        val jp = Profile("JP", "NTT docomo", pinned = true)
        assertEquals(jp.copy(country = "CN", carrier = ""), PresetCarriers.changeCountry(jp, "CN"))
        assertEquals("NTT docomo", PresetCarriers.changeCountry(jp, "").carrier)
        assertEquals("", PresetCarriers.changeCountry(Profile("US", "T-Mobile"), "CN").carrier)
        assertEquals("Vodafone", PresetCarriers.changeCountry(Profile("DE", "Vodafone"), "IT").carrier)
        assertEquals("Legacy", PresetCarriers.changeCountry(Profile("JP", "Legacy"), "HK").carrier)
        assertTrue(PresetCarriers.forCountry("JP").all { it.region == "JP" })
        assertTrue(PresetCarriers.forCountry("").any { it.displayName == "NTT docomo" })
    }

    @Test fun validatePartialProfiles() {
        assertFalse(Profile("", "").valid)
        assertFalse(Profile("J", "Test").valid)
        assertFalse(Profile("JP", "  ").valid)
        assertTrue(Profile("", "Test").valid)
        assertTrue(Profile("JP", "").valid)
    }
}
