package com.cuktech.ultra.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChargerProfileTest {

    @Test
    fun normalizedUppercasesMacAndCleansHex() {
        val raw = ChargerProfile(
            mac = "  a4:c1:38:11:22:33 ",
            did = " 123456 ",
            tokenHex = " AA BB CC DD EE FF 00 11 22 33 44 55 ",
            bleKeyHex = " 01 02 03 04 05 06 07 08 09 0a 0b 0c 0d 0e 0f 10 ",
            deviceName = "  ",
            server = " SG "
        ).normalized()

        assertEquals("A4:C1:38:11:22:33", raw.mac)
        assertEquals("123456", raw.did)
        assertEquals("aabbccddeeff001122334455", raw.tokenHex)
        assertEquals("0102030405060708090a0b0c0d0e0f10", raw.bleKeyHex)
        assertEquals(ChargerProfile.DEFAULT_DEVICE_NAME, raw.deviceName)
        assertEquals("sg", raw.server)
        assertTrue(raw.hasBleAuth)
    }

    @Test
    fun jsonRoundTripPreservesFields() {
        val original = ChargerProfile(
            mac = "AA:BB:CC:DD:EE:FF",
            did = "987654321",
            tokenHex = "00112233445566778899aabb",
            bleKeyHex = "ffeeddccbbaa99887766554433221100",
            deviceName = "Củ sạc bàn làm việc",
            model = "njcuk.plug.ad1204",
            server = "cn"
        )
        val decoded = ChargerProfile.fromJson(original.toJson())
        assertNotNull(decoded)
        assertEquals(original, decoded)
    }

    @Test
    fun fromJsonRejectsBlankMacAndChecksAuthLength() {
        val emptyMac = ChargerProfile(mac = "   ").toJson()
        assertNull(ChargerProfile.fromJson(emptyMac))

        val shortToken = ChargerProfile(mac = "AA:BB:CC:DD:EE:FF", tokenHex = "1234").normalized()
        assertFalse(shortToken.hasBleAuth)
    }
}
