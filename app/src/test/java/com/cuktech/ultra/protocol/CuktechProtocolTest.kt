package com.cuktech.ultra.protocol

import com.cuktech.ultra.crypto.MiotCrypto
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CuktechProtocolTest {

    @Test
    fun buildMiotTlvGetAndSetEncoding() {
        // GET siid=2 piid=5 seq=1 -> 12 bytes
        val getFrame = CuktechProtocol.buildMiotTlv(seq = 1, siid = 2, piid = 5, value = null)
        assertEquals(12, getFrame.size)
        assertArrayEquals(
            MiotCrypto.hexToBytes("0C2001000201020500011000"),
            getFrame
        )

        // SET siid=2 piid=16 value=0x0F seq=2 -> 12 bytes
        val setU8 = CuktechProtocol.buildMiotTlv(seq = 2, siid = 2, piid = 16, value = 0x0FL)
        assertArrayEquals(
            MiotCrypto.hexToBytes("0C200200000102100001100F"),
            setU8
        )

        // SET siid=2 piid=21 value=0x01010F0FL seq=3 -> 15 bytes (type_id=5 UINT32)
        val setU32 = CuktechProtocol.buildMiotTlv(seq = 3, siid = 2, piid = 21, value = 0x01010F0FL)
        assertEquals(15, setU32.size)
        assertArrayEquals(
            MiotCrypto.hexToBytes("0F200300000102150004500F0F0101"),
            setU32
        )
    }

    @Test
    fun decodePortTelemetryParsesVoltageCurrentWattsAndProtocol() {
        // 12-byte simulated decrypted frame ending with [status=1, code=0x0B, cur=32 (3.2A), volt=200 (20.0V)]
        val payload = MiotCrypto.hexToBytes("1020010004010201000410") +
            byteArrayOf(0x01, 0x0B, 32.toByte(), 200.toByte())
        val port = CuktechProtocol.decodePortTelemetry(
            piid = 1,
            payload = payload,
            hwProtocol = 8,
            negotiatedMaxWatts = 120
        )!!
        assertEquals(CuktechProtocol.PortId.C1, port.port)
        assertTrue(port.active)
        assertEquals(20.0, port.voltage, 0.01)
        assertEquals(3.2, port.current, 0.01)
        assertEquals(64.0, port.power, 0.1)
        assertEquals("Mi Turbo 120W", port.protocol)
    }

    @Test
    fun decodePdoCapsAndProtocolExtendRoundTrip() {
        val (c1Cap, c2Cap) = CuktechProtocol.decodePdoCaps(0x0878071EL)
        assertEquals(8, c1Cap.proto)
        assertEquals(120, c1Cap.powerW)
        assertEquals(7, c2Cap.proto)
        assertEquals(30, c2Cap.powerW)

        val switches = CuktechProtocol.ProtocolSwitches(
            c1Pd = true, c1Pps = true, c1Ufcs = false,
            c2Pd = true, c2Pps = false, c2Ufcs = true,
            c3Ufcs = true, c3Scp = false,
            aUfcs = false, aScp = true
        )
        val encoded = CuktechProtocol.encodeProtocolExtend(switches)
        // Reserved bit 3 on C1 (0x08) and C2 (0x0800) must be preserved
        assertTrue((encoded and 0x08L) != 0L)
        assertTrue((encoded and 0x0800L) != 0L)

        val decoded = CuktechProtocol.decodeProtocolExtend(encoded)
        assertEquals(switches, decoded)
        assertFalse(decoded.c1Ufcs)
        assertTrue(decoded.aScp)
    }
}
