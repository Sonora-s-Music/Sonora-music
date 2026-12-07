package moe.susil.sonora.ui.onboarding

import moe.susil.sonora.R
import org.junit.Assert.assertEquals
import org.junit.Test

class OnboardingGreetingTest {

    @Test
    fun `uses first-launch greeting on initial session and welcome-back greeting for returning users`() {
        assertEquals(
            R.string.onboarding_welcome_greeting,
            resolveWelcomeGreetingRes(hasName = true, isReturningUser = false),
        )
        assertEquals(
            R.string.onboarding_welcome_greeting_fallback,
            resolveWelcomeGreetingRes(hasName = false, isReturningUser = false),
        )
        assertEquals(
            R.string.onboarding_welcome_back_greeting,
            resolveWelcomeGreetingRes(hasName = true, isReturningUser = true),
        )
        assertEquals(
            R.string.onboarding_welcome_back_greeting_fallback,
            resolveWelcomeGreetingRes(hasName = false, isReturningUser = true),
        )
    }
}
