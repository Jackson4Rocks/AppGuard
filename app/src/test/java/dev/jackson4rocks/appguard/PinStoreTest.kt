package dev.jackson4rocks.appguard

import dev.jackson4rocks.appguard.data.PinStore
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinStoreTest {

    @Test
    fun correctPinVerifies() {
        val salt = PinStore.generateSalt()
        val hash = PinStore.hash("1234", salt)
        assertTrue(PinStore.verify("1234", hash, salt))
    }

    @Test
    fun wrongPinFails() {
        val salt = PinStore.generateSalt()
        val hash = PinStore.hash("1234", salt)
        assertFalse(PinStore.verify("9999", hash, salt))
    }

    @Test
    fun differentSaltsGiveDifferentHashes() {
        assertNotEquals(
            PinStore.hash("1234", PinStore.generateSalt()),
            PinStore.hash("1234", PinStore.generateSalt())
        )
    }

    @Test
    fun plainPinIsNeverTheStoredValue() {
        val salt = PinStore.generateSalt()
        assertNotEquals("1234", PinStore.hash("1234", salt))
    }

    @Test
    fun shortPinIsRejected() {
        assertFalse(PinStore.isValidFormat("123"))
        assertFalse(PinStore.isValidFormat("12a4"))
        assertTrue(PinStore.isValidFormat("1234"))
    }

    @Test
    fun missingHashFailsClosed() {
        assertFalse(PinStore.verify("1234", null, null))
        assertFalse(PinStore.verify("1234", "", ""))
    }
}
