package com.calore.tracker.domain.permission

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionOutcomeTest {

    @Test
    fun allowedIsGrantedWhateverAndroidSaysAboutExplaining() {
        for (before in listOf(false, true)) for (after in listOf(false, true)) {
            assertEquals(PermissionOutcome.GRANTED, PermissionOutcomes.of(granted = true, explainBefore = before, explainAfter = after))
        }
    }

    @Test
    fun theFirstNoCanBeAskedAgain() {
        val outcome = PermissionOutcomes.of(granted = false, explainBefore = false, explainAfter = true)
        assertEquals(PermissionOutcome.DENIED, outcome)
        assertFalse(outcome.needsSettings)
    }

    @Test
    fun theSecondNoIsForGood() {
        val outcome = PermissionOutcomes.of(granted = false, explainBefore = true, explainAfter = false)
        assertEquals(PermissionOutcome.DENIED_FOR_GOOD, outcome)
        assertTrue(outcome.needsSettings)
    }

    @Test
    fun aNoWithoutAQuestionNeedsTheSettings() {
        val outcome = PermissionOutcomes.of(granted = false, explainBefore = false, explainAfter = false)
        assertEquals(PermissionOutcome.NOT_ASKED, outcome)
        assertTrue(outcome.needsSettings)
    }

    @Test
    fun aNoWhileAndroidStillWantsAnExplanationCanBeAskedAgain() {
        assertEquals(PermissionOutcome.DENIED, PermissionOutcomes.of(granted = false, explainBefore = true, explainAfter = true))
    }

    @Test
    fun onlyGrantedAndTheFirstNoNeedNoSettings() {
        assertFalse(PermissionOutcome.GRANTED.needsSettings)
        assertFalse(PermissionOutcome.DENIED.needsSettings)
    }
}
