package com.cuktech.ultra.crypto

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MiotCryptoTest {

    @Test
    fun aesCcmEncryptDecryptRoundTrip() {
        val key = MiotCrypto.hexToBytes("00112233445566778899AABBCCDDEEFF")
        val nonce = MiotCrypto.hexToBytes("A1B2C3D40000000001000000")
        val plaintext = MiotCrypto.hexToBytes("0C2001000201020500011000")

        val ct = MiotCrypto.aesCcmEncrypt(key, nonce, plaintext, tagLen = 4)
        assertEquals(plaintext.size + 4, ct.size)

        val pt = MiotCrypto.aesCcmDecrypt(key, nonce, ct, tagLen = 4)
        assertArrayEquals(plaintext, pt)
    }

    @Test
    fun aesCcmRejectsTamperedCiphertext() {
        val key = MiotCrypto.hexToBytes("00112233445566778899AABBCCDDEEFF")
        val nonce = MiotCrypto.hexToBytes("A1B2C3D40000000002000000")
        val plaintext = "Cuktech10Ultra".toByteArray()

        val ct = MiotCrypto.aesCcmEncrypt(key, nonce, plaintext, tagLen = 4)
        ct[0] = (ct[0].toInt() xor 0x01).toByte()

        assertThrows(SecurityException::class.java) {
            MiotCrypto.aesCcmDecrypt(key, nonce, ct, tagLen = 4)
        }
    }

    @Test
    fun hkdfSha256MatchesRfc5869Vector1() {
        val ikm = MiotCrypto.hexToBytes("0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b")
        val salt = MiotCrypto.hexToBytes("000102030405060708090a0b0c")
        val info = MiotCrypto.hexToBytes("f0f1f2f3f4f5f6f7f8f9")
        val expected = MiotCrypto.hexToBytes(
            "3cb25f25faacd57a90434f64d0362f2a" +
                "2d2d0a90cf1a5a4c5db02d56ecc4c5bf" +
                "34007208d5b887185865"
        )

        val okm = MiotCrypto.hkdfSha256(ikm, salt, info, 42)
        assertArrayEquals(expected, okm)
    }

    @Test
    fun rc4Drop1024IsSymmetric() {
        val key = MiotCrypto.hexToBytes("0123456789ABCDEF0123456789ABCDEF")
        val msg = "{\"code\":0,\"result\":\"ok\"}".toByteArray()
        val enc = MiotCrypto.rc4Drop1024(key, msg)
        val dec = MiotCrypto.rc4Drop1024(key, enc)
        assertArrayEquals(msg, dec)
    }
}
