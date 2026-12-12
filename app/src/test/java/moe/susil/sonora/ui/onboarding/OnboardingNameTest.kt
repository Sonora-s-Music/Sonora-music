package moe.susil.sonora.ui.onboarding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OnboardingNameTest {
    @Test
    fun rejectsBlankNames() {
        assertNull(normalizeOnboardingName(""))
        assertNull(normalizeOnboardingName(" \t\n "))
    }

    @Test
    fun trimsOuterSpaceAndPreservesUnicodeNames() {
        assertEquals("சுசில் குமார்", normalizeOnboardingName("  சுசில் குமார்  "))
        assertEquals("Zoë 奈緒", normalizeOnboardingName(" Zoë 奈緒 "))
    }
}
