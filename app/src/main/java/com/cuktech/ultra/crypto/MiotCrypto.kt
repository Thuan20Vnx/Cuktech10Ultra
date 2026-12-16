package com.cuktech.ultra.crypto

import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.experimental.xor
import kotlin.math.ceil

/**
 * Zero-dependency cryptographic primitives for Xiaomi MIoT BLE and Xiaomi Cloud API:
 * - HKDF-SHA256 (RFC 5869)
 * - HMAC-SHA256
 * - AES-128-CCM with 4-byte MIC tag (RFC 3610) over JCE AES/ECB/NoPadding
 * - RC4-drop[1024] for Xiaomi Cloud API encryption
 */
object MiotCrypto {

    fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data)
    }

    fun hkdfSha256(
        ikm: ByteArray,
        salt: ByteArray,
        info: ByteArray,
        length: Int
    ): ByteArray {
        val hashLen = 32
        val actualSalt = if (salt.isEmpty()) ByteArray(hashLen) else salt
        val prk = hmacSha256(actualSalt, ikm)

        val n = ceil(length.toDouble() / hashLen).toInt()
        val okm = ByteArray(n * hashLen)
        var t = ByteArray(0)
        for (i in 1..n) {
            val input = ByteArray(t.size + info.size + 1)
            t.copyInto(input, 0)
            info.copyInto(input, t.size)
            input[t.size + info.size] = i.toByte()
            t = hmacSha256(prk, input)
            t.copyInto(okm, (i - 1) * hashLen)
        }
        return okm.copyOfRange(0, length)
    }

    /**
     * RFC 3610 AES-CCM encryption (no AAD).
     * For MIoT BLE: key = 16 bytes, nonce = 12 bytes (L = 15 - 12 = 3), tagLen = 4.
     */
    fun aesCcmEncrypt(
        key: ByteArray,
        nonce: ByteArray,
        plaintext: ByteArray,
        tagLen: Int = 4
    ): ByteArray {
        require(key.size == 16) { "AES-128 key must be 16 bytes" }
        require(nonce.size in 7..13) { "CCM nonce must be 7..13 bytes" }
        require(tagLen in setOf(4, 6, 8, 10, 12, 14, 16)) { "Invalid CCM tagLen=$tagLen" }

        val l = 15 - nonce.size
        val cipher = Cipher.getInstance("AES/ECB/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"))

        val tag = computeCcmTag(cipher, nonce, plaintext, tagLen, l)
        val s0 = keystreamBlock(cipher, nonce, 0, l)
        val encryptedTag = ByteArray(tagLen) { i -> tag[i] xor s0[i] }

        val ciphertext = ByteArray(plaintext.size)
        var offset = 0
        var counter = 1
        while (offset < plaintext.size) {
            val s = keystreamBlock(cipher, nonce, counter++, l)
            val chunk = minOf(16, plaintext.size - offset)
            for (i in 0 until chunk) {
                ciphertext[offset + i] = plaintext[offset + i] xor s[i]
            }
            offset += chunk
        }

        return ciphertext + encryptedTag
    }

    /**
     * RFC 3610 AES-CCM decryption (no AAD). Throws [SecurityException] if tag fails.
     */
    fun aesCcmDecrypt(
        key: ByteArray,
        nonce: ByteArray,
        ciphertextAndTag: ByteArray,
        tagLen: Int = 4
    ): ByteArray {
        require(key.size == 16) { "AES-128 key must be 16 bytes" }
        require(nonce.size in 7..13) { "CCM nonce must be 7..13 bytes" }
        require(ciphertextAndTag.size >= tagLen) { "Ciphertext shorter than tag" }

        val l = 15 - nonce.size
        val cipher = Cipher.getInstance("AES/ECB/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"))

        val ctLen = ciphertextAndTag.size - tagLen
        val plaintext = ByteArray(ctLen)
        var offset = 0
        var counter = 1
        while (offset < ctLen) {
            val s = keystreamBlock(cipher, nonce, counter++, l)
            val chunk = minOf(16, ctLen - offset)
            for (i in 0 until chunk) {
                plaintext[offset + i] = ciphertextAndTag[offset + i] xor s[i]
            }
            offset += chunk
        }

        val s0 = keystreamBlock(cipher, nonce, 0, l)
        val expectedTag = computeCcmTag(cipher, nonce, plaintext, tagLen, l)
        var diff = 0
        for (i in 0 until tagLen) {
            val actualByte = (ciphertextAndTag[ctLen + i] xor s0[i]).toInt() and 0xFF
            val expectedByte = expectedTag[i].toInt() and 0xFF
            diff = diff or (actualByte xor expectedByte)
        }
        if (diff != 0) {
            throw SecurityException("AES-CCM authentication tag mismatch")
        }
        return plaintext
    }

    private fun computeCcmTag(
        ecbCipher: Cipher,
        nonce: ByteArray,
        plaintext: ByteArray,
        tagLen: Int,
        l: Int
    ): ByteArray {
        // B_0: Flags | N | Q (big-endian l bytes)
        val b0 = ByteArray(16)
        val mPrime = (tagLen - 2) / 2
        val lPrime = l - 1
        b0[0] = ((mPrime shl 3) or lPrime).toByte() // Adata=0
        nonce.copyInto(b0, 1)
        var len = plaintext.size
        for (i in 0 until l) {
            b0[15 - i] = (len and 0xFF).toByte()
            len = len ushr 8
        }

        var x = ecbCipher.doFinal(b0)
        var offset = 0
        while (offset < plaintext.size) {
            val block = ByteArray(16)
            val chunk = minOf(16, plaintext.size - offset)
            for (i in 0 until chunk) {
                block[i] = plaintext[offset + i] xor x[i]
            }
            for (i in chunk until 16) {
                block[i] = x[i]
            }
            x = ecbCipher.doFinal(block)
            offset += chunk
        }
        return x.copyOfRange(0, tagLen)
    }

    private fun keystreamBlock(
        ecbCipher: Cipher,
        nonce: ByteArray,
        counter: Int,
        l: Int
    ): ByteArray {
        val a = ByteArray(16)
        a[0] = (l - 1).toByte()
        nonce.copyInto(a, 1)
        var c = counter
        for (i in 0 until l) {
            a[15 - i] = (c and 0xFF).toByte()
            c = c ushr 8
        }
        return ecbCipher.doFinal(a)
    }

    /**
     * RC4-drop[1024] stream cipher matching Xiaomi Cloud token_extractor.
     */
    fun rc4Drop1024(key: ByteArray, data: ByteArray): ByteArray {
        val s = IntArray(256) { it }
        var j = 0
        for (i in 0 until 256) {
            j = (j + s[i] + (key[i % key.size].toInt() and 0xFF)) and 0xFF
            val tmp = s[i]
            s[i] = s[j]
            s[j] = tmp
        }
        var x = 0
        var y = 0
        repeat(1024) {
            x = (x + 1) and 0xFF
            y = (y + s[x]) and 0xFF
            val tmp = s[x]
            s[x] = s[y]
            s[y] = tmp
        }
        val out = ByteArray(data.size)
        for (k in data.indices) {
            x = (x + 1) and 0xFF
            y = (y + s[x]) and 0xFF
            val tmp = s[x]
            s[x] = s[y]
            s[y] = tmp
            val keystreamByte = s[(s[x] + s[y]) and 0xFF]
            out[k] = ((data[k].toInt() and 0xFF) xor keystreamByte).toByte()
        }
        return out
    }

    fun hexToBytes(hex: String): ByteArray {
        val clean = hex.trim().replace(":", "").replace("-", "").replace(" ", "")
        require(clean.length % 2 == 0) { "Hex string must have even length" }
        return ByteArray(clean.length / 2) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }

    fun bytesToHex(bytes: ByteArray, spaced: Boolean = false): String {
        val sep = if (spaced) " " else ""
        return bytes.joinToString(sep) { "%02X".format(it.toInt() and 0xFF) }
    }
}
