package com.ababilx.guard.profile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProfileRulesTest {

    @Test
    fun ageMustBeAWholeNumberInRange() {
        assertEquals(27, ProfileRules.age("27"))
        assertEquals(27, ProfileRules.age(" 27 "))
        assertEquals(5, ProfileRules.age("5"))
        assertEquals(120, ProfileRules.age("120"))
        assertNull(ProfileRules.age(""))
        assertNull(ProfileRules.age("4"))
        assertNull(ProfileRules.age("121"))
        assertNull(ProfileRules.age("2x"))
        assertNull(ProfileRules.age("-3"))
        assertNull(ProfileRules.age("27.5"))
        assertNull(ProfileRules.age("99999999999"))
        assertNull(ProfileRules.age("২৭")) // Bangla digits are not accepted as a number here
    }

    @Test
    fun nameIsTrimmedSquashedAndCapped() {
        assertEquals("Murad Hossain", ProfileRules.name("  Murad   Hossain "))
        assertEquals("", ProfileRules.name("   "))
        assertEquals(40, ProfileRules.name("a".repeat(100)).length)
        assertEquals("Ali", ProfileRules.name("Ali\u202E\u200B"))
    }

    @Test
    fun greetingUsesTheFirstName() {
        assertEquals("Good evening, Murad", ProfileRules.greeting("Good evening", "Murad Hossain"))
        assertEquals("Good evening", ProfileRules.greeting("Good evening", ""))
    }
}
