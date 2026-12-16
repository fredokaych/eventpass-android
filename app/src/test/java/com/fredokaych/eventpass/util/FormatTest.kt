package com.fredokaych.eventpass.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.OffsetDateTime

class FormatTest {

    @Test
    fun `empty and unreadable timestamps give null`() {
        assertNull(formatTimestamp(null))
        assertNull(formatTimestamp(""))
        assertNull(formatTimestamp("   "))
        assertNull(formatTimestamp("not a date"))
    }

    @Test
    fun `a Postgres timestamp is formatted in the device time zone`() {
        val text = formatTimestamp("2027-03-14T09:00:00+00:00")
        assertNotNull(text)
        assertTrue(text!!.contains("2027"))
        assertTrue(text.contains("Mar"))
    }

    @Test
    fun `a custom pattern can be used`() {
        val year = formatTimestamp("2027-03-14T09:00:00+00:00", "yyyy")
        assertEquals("2027", year)
    }

    @Test
    fun `isPast compares against the given moment`() {
        val start = "2027-03-14T09:00:00+00:00"
        val before = OffsetDateTime.parse("2027-03-14T08:59:00+00:00")
        val after = OffsetDateTime.parse("2027-03-14T09:01:00+00:00")
        assertFalse(isPast(start, before))
        assertTrue(isPast(start, after))
    }

    @Test
    fun `an event is not past at the instant it starts and past a minute later`() {
        val start = OffsetDateTime.parse("2027-03-14T09:00:00+00:00")
        assertFalse(isPast(start.toString(), start))
        assertTrue(isPast(start.toString(), start.plusMinutes(1)))
    }

    @Test
    fun `an unreadable event date is never treated as past`() {
        assertFalse(isPast("garbage"))
    }

    @Test
    fun `server messages become short sentences`() {
        assertEquals("Wrong email or password.", userMessage("Invalid login credentials", writtenForUser = true))
        assertEquals(
            "Please confirm your email address first. Check your inbox.",
            userMessage("Email not confirmed", writtenForUser = true),
        )
        assertEquals(
            "An account with this email already exists. Log in instead.",
            userMessage("User already registered", writtenForUser = true),
        )
        assertEquals("Password must be at least 6 characters.", userMessage("Password should be at least 6 characters", writtenForUser = true))
        assertEquals(NO_CONNECTION, userMessage("Unable to resolve host: network error", writtenForUser = true))
    }

    @Test
    fun `a database message from an event function is shown as it is`() {
        val text = "You are not an administrator of this event."
        assertEquals(text, userMessage(text, writtenForUser = true))
        assertFalse(isSoleOwnerText(text))
    }

    @Test
    fun `the sole-owner refusal is recognised`() {
        assertTrue(isSoleOwnerText("You are the only owner of an organisation. Transfer ownership or delete it first."))
    }

    @Test
    fun `internal library errors get a generic sentence`() {
        assertEquals("Something went wrong. Please try again.", userMessage("Unexpected JSON token at offset 12", writtenForUser = false))
        assertEquals("Something went wrong. Please try again.", userMessage("", writtenForUser = true))
        assertEquals("Something went wrong. Please try again.", IllegalStateException().toUserMessage())
    }
}
