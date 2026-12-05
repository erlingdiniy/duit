package com.diniy.duit.feature.onboarding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingGateTest {

    @Test
    fun freshInstall_noFlagNoDataNoSettingsNoLock_isNewUser() {
        assertTrue(OnboardingGate.isNewUser(null, 0, hasStoredPreferences = false, isAppLockEnabled = false))
    }

    @Test
    fun completedFlag_neverOnboardsAgain() {
        assertFalse(OnboardingGate.isNewUser(true, 0, hasStoredPreferences = false, isAppLockEnabled = false))
    }

    @Test
    fun missingFlagOnUpgradedInstall_isNotTreatedAsNewUser() {
        // Existing install updating to this version: no flag, but it has wallets/records.
        assertFalse(OnboardingGate.isNewUser(null, 12, hasStoredPreferences = false, isAppLockEnabled = false))
        // Existing install with only customised settings.
        assertFalse(OnboardingGate.isNewUser(null, 0, hasStoredPreferences = true, isAppLockEnabled = false))
        // Existing install protected by App Lock.
        assertFalse(OnboardingGate.isNewUser(null, 0, hasStoredPreferences = false, isAppLockEnabled = true))
    }

    @Test
    fun interruptedOnboarding_afterWalletCreated_resumesAsExistingUser() {
        // Process died after the wallet was saved but before the flag was written.
        assertFalse(OnboardingGate.isNewUser(null, 1, hasStoredPreferences = false, isAppLockEnabled = false))
    }

    @Test
    fun interruptedOnboarding_beforeWallet_showsOnboardingAgain() {
        assertTrue(OnboardingGate.isNewUser(false, 0, hasStoredPreferences = false, isAppLockEnabled = false))
    }

    @Test
    fun interruptedOnboarding_afterThemeChosen_resumes_butNeverWithData() {
        // v11.1.0: a theme picked in onboarding is a stored preference; the "in progress" flag keeps the run resumable.
        assertTrue(OnboardingGate.isNewUser(false, 0, hasStoredPreferences = true, isAppLockEnabled = false))
        // Data or App Lock still always win: never re-onboard a user who has records or a PIN.
        assertFalse(OnboardingGate.isNewUser(false, 3, hasStoredPreferences = true, isAppLockEnabled = false))
        assertFalse(OnboardingGate.isNewUser(false, 0, hasStoredPreferences = true, isAppLockEnabled = true))
    }

    @Test
    fun v12StagesIncludeFeatureIntroGoalsAndPermissionsInOrder() {
        assertEquals(
            listOf(
                OnboardingStage.UNKNOWN,
                OnboardingStage.TOUR,
                OnboardingStage.FEATURE_INTRO,
                OnboardingStage.GOALS,
                OnboardingStage.PERMISSIONS,
                OnboardingStage.SETUP,
                OnboardingStage.READY,
                OnboardingStage.DONE
            ),
            OnboardingStage.entries
        )
    }
}
