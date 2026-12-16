package com.fredokaych.eventpass.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrPayloadTest {

    private val ticket = "6f1c2a3e-8b4d-4c5e-9f0a-1b2c3d4e5f60"
    private val event = "0a1b2c3d-4e5f-4061-8273-8495a6b7c8d9"

    @Test
    fun `encode produces JSON with the ticket and the event`() {
        val encoded = QrPayload.encode(ticket, event)
        assertTrue(encoded.contains("\"ticket\""))
        assertTrue(encoded.contains("\"event\""))
        assertTrue(encoded.contains(ticket))
        assertTrue(encoded.contains(event))
    }

    @Test
    fun `decode reads back what encode wrote`() {
        val parsed = QrPayload.decode(QrPayload.encode(ticket, event))
        assertNotNull(parsed)
        assertEquals(ticket, parsed!!.ticketCode)
        assertEquals(event, parsed.eventId)
    }

    @Test
    fun `decode accepts a bare UUID as the ticket code`() {
        val parsed = QrPayload.decode("  $ticket  ")
        assertNotNull(parsed)
        assertEquals(ticket, parsed!!.ticketCode)
        assertNull(parsed.eventId)
    }

    @Test
    fun `decode ignores extra keys and surrounding whitespace`() {
        val parsed = QrPayload.decode("""{"ticket":"$ticket","event":"$event","source":"print"}""")
        assertNotNull(parsed)
        assertEquals(event, parsed!!.eventId)
    }

    @Test
    fun `decode accepts upper-case UUIDs`() {
        val parsed = QrPayload.decode(ticket.uppercase())
        assertNotNull(parsed)
    }

    @Test
    fun `decode rejects text that is not a ticket`() {
        assertNull(QrPayload.decode(""))
        assertNull(QrPayload.decode("   "))
        assertNull(QrPayload.decode("hello"))
        assertNull(QrPayload.decode("https://example.com"))
        assertNull(QrPayload.decode("""{"name":"Alice"}"""))
        assertNull(QrPayload.decode("""{"ticket":"not-a-uuid"}"""))
        assertNull(QrPayload.decode("[1,2,3]"))
    }

    @Test
    fun `a ticket UUID that is one character short is rejected`() {
        assertFalse(QrPayload.isUuid(ticket.dropLast(1)))
        assertTrue(QrPayload.isUuid(ticket))
    }
}
