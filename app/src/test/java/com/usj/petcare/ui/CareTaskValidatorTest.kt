package com.usj.petcare.ui

import com.usj.petcare.ui.view_model.CareTaskValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test

class CareTaskValidatorTest {
    @Test
    fun validInputHasNoErrors() = assertFalse(CareTaskValidator.validate("Feed", "1").hasErrors)

    @Test
    fun blankTitleIsRejected() =
        assertEquals("Please enter a task name", CareTaskValidator.validate("  ", "1").title)

    @Test
    fun longTitleIsRejected() = assertNotNull(CareTaskValidator.validate("a".repeat(41), "1").title)

    @Test
    fun emptyOrTextIntervalIsRejected() {
        assertEquals("Enter a whole number, for example 2", CareTaskValidator.validate("Feed", "").interval)
        assertEquals("Enter a whole number, for example 2", CareTaskValidator.validate("Feed", "two").interval)
    }

    @Test
    fun zeroAndTooLargeIntervalsAreRejected() {
        assertEquals("Choose a number from 1 to 99", CareTaskValidator.validate("Feed", "0").interval)
        assertEquals("Choose a number from 1 to 99", CareTaskValidator.validate("Feed", "100").interval)
    }
}
