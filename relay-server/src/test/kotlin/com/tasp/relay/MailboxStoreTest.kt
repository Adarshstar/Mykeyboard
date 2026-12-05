package com.tasp.relay

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MailboxStoreTest {

    @Test
    fun `message is delivered to recipient inbox`() {
        val store = MailboxStore()
        val msg = RelayMessage(
            id = "m1",
            fromDeviceId = "device-a",
            toDeviceId = "device-b",
            contentType = "clipboard",
            ciphertextB64 = "abcedfg123",
            createdAtEpochMs = System.currentTimeMillis()
        )
        store.add(msg)
        val taken = store.take("device-b")
        assertEquals(1, taken.size)
        assertEquals("device-a", taken[0].fromDeviceId)
        // Second read is empty (destructive take).
        assertEquals(0, store.take("device-b").size)
    }

    @Test
    fun `stale messages are dropped after TTL`() {
        val store = MailboxStore(ttlMillis = -1) // everything is already stale
        val msg = RelayMessage(
            id = "m2",
            fromDeviceId = "a",
            toDeviceId = "b",
            contentType = "x",
            ciphertextB64 = "y",
            createdAtEpochMs = 1
        )
        store.add(msg)
        assertTrue(store.take("b").isEmpty())
    }

    @Test
    fun `inbox capacity is capped`() {
        val store = MailboxStore(ttlMillis = 100_000, maxPerInbox = 5)
        repeat(10) { i ->
            store.add(
                RelayMessage(
                    id = "m$i",
                    fromDeviceId = "a",
                    toDeviceId = "b",
                    contentType = "clipboard",
                    ciphertextB64 = "x$i",
                    createdAtEpochMs = System.currentTimeMillis()
                )
            )
        }
        assertEquals(5, store.take("b").size)
    }
}
