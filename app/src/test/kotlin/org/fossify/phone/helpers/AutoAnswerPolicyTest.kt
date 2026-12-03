package org.fossify.phone.helpers

import org.junit.Assert.*
import org.junit.Test

class AutoAnswerPolicyTest {
    private val saved = "+819012345678"
    private fun answer(number: String? = "090-1234-5678", enabled: Boolean = true,
        incoming: Boolean = true, ringing: Boolean = true, presented: Boolean = true,
        other: Boolean = false, attempted: Boolean = false, allowed: String = saved
    ) = AutoAnswerPolicy.shouldAnswer(enabled, allowed, number, incoming, ringing, presented, other, attempted)

    @Test fun domesticAndInternationalRepresentationsMatch() {
        assertTrue(answer())
        assertTrue(answer("+81 90 1234 5678"))
        assertEquals(saved, AutoAnswerPolicy.normalize("09012345678"))
    }

    @Test fun differentAndMissingNumbersNeverMatch() {
        listOf(null, "", "anonymous", "09012345679", "12345678", "+19012345678").forEach {
            assertFalse("Unexpected match for test input", answer(it))
        }
        assertFalse(answer(allowed = ""))
    }

    @Test fun dialSequencesAndAmbiguousFormatsAreRejected() {
        listOf("09012345678,123", "09012345678;123", "09012345678x12", "tel:09012345678",
            "*3109012345678", "09012345678#", "819012345678", "++819012345678", "110", "119").forEach {
            assertNull(AutoAnswerPolicy.normalize(it))
        }
    }

    @Test fun disabledOutgoingHiddenAndExistingCallsAreNeverAnswered() {
        assertFalse(answer(enabled = false))
        assertFalse(answer(incoming = false))
        assertFalse(answer(ringing = false))
        assertFalse(answer(presented = false))
        assertFalse(answer(other = true))
        assertFalse(answer(attempted = true))
    }
}
