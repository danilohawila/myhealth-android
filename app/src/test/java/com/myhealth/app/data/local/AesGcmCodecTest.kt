package com.myhealth.app.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.KeyGenerator

class AesGcmCodecTest {

    private fun testKey() = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

    @Test
    fun `encrypt and decrypt roundtrip restores original plaintext`() {
        val key = testKey()
        val encrypted = AesGcmCodec.encrypt("sk-test-123456", key)
        assertTrue(encrypted.startsWith(AesGcmCodec.PREFIX))
        assertEquals("sk-test-123456", AesGcmCodec.decrypt(encrypted, key))
    }

    @Test
    fun `encrypt generates unique IV per call`() {
        val key = testKey()
        val e1 = AesGcmCodec.encrypt("same-secret", key)
        val e2 = AesGcmCodec.encrypt("same-secret", key)
        assertNotEquals(e1, e2)
    }

    @Test
    fun `decrypt passes through plaintext without prefix for migration`() {
        val key = testKey()
        assertFalse(AesGcmCodec.isEncrypted("legacy-plain-key"))
        assertEquals("legacy-plain-key", AesGcmCodec.decrypt("legacy-plain-key", key))
    }

    @Test
    fun `blank input returns empty string`() {
        val key = testKey()
        assertEquals("", AesGcmCodec.encrypt("   ", key))
        assertEquals("", AesGcmCodec.decrypt("", key))
    }
}
