package com.cuktech.ultra.protocol

import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Cuktech 10 Ultra (AD1204U) MIoT BLE Spec & frame codecs.
 */
object CuktechProtocol {
    val SERVICE_FE95: UUID = UUID.fromString("0000fe95-0000-1000-8000-00805f9b34fb")
    val CHAR_FW_VERSION: UUID = UUID.fromString("00000004-0000-1000-8000-00805f9b34fb")
    val CHAR_AUTH_CTRL: UUID = UUID.fromString("00000010-0000-1000-8000-00805f9b34fb")
    val CHAR_AUTH_DATA: UUID = UUID.fromString("00000019-0000-1000-8000-00805f9b34fb")
    val CHAR_CMD_SEND: UUID = UUID.fromString("0000001a-0000-1000-8000-00805f9b34fb")
    val CHAR_CMD_RECV: UUID = UUID.fromString("0000001b-0000-1000-8000-00805f9b34fb")
    val CHAR_DEVICE_INFO: UUID = UUID.fromString("0000001c-0000-1000-8000-00805f9b34fb")
    val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    const val PRODUCT_ID = 0x660E
    const val SIID_CHARGER = 2

    // PIID definitions for SIID=2
    const val PIID_PORT_C1 = 1
    const val PIID_PORT_C2 = 2
    const val PIID_PORT_C3 = 3
    const val PIID_PORT_A = 4
    const val PIID_SCENE_MODE = 5          // 1=AI, 2=Digital Eco, 3=Single Port, 4=Balanced
    const val PIID_SCREEN_TIMEOUT = 6      // 1=5min, 2=10min, 3=30min, 4=Always On, 5=1min
    const val PIID_PROTOCOL_CTRL = 7       // write-only legacy
    const val PIID_GLOBAL_TIMER = 8        // 0..1440 min
    const val PIID_TIMER_C1 = 9
    const val PIID_TIMER_C2 = 10
    const val PIID_TIMER_C3 = 11
    const val PIID_TIMER_A = 12
    const val PIID_LANGUAGE = 13           // 0=EN, 1=CN
    const val PIID_ENTER_SCREEN = 14       // write-only 1..5
    const val PIID_USBA_TRICKLE = 15       // 0=OFF, 1=ON
    const val PIID_PORT_CONTROL = 16       // bitmask bit0=C1, bit1=C2, bit2=C3, bit3=A
    const val PIID_HW_PROTO_C1_C2 = 17     // u32 [c1_proto][c1_w][c2_proto][c2_w]
    const val PIID_HW_PROTO_C3_A = 18      // u32 [c3_proto][c3_w][a_proto][a_w]
    const val PIID_IDLE_SCREEN_OFF = 19    // 0=OFF, 1=ON
    const val PIID_SCREEN_ORIENT_LOCK = 20 // 0=OFF, 1=ON
    const val PIID_PROTOCOL_EXTEND = 21    // 32-bit protocol switch bitmask

    val READABLE_SETTINGS_PIIDS = listOf(5, 6, 8, 9, 10, 11, 12, 13, 15, 16, 17, 18, 19, 20, 21)

    val MIJIA_PROTOCOLS = mapOf(
        0 to "Chờ kết nối",
        1 to "5V",
        2 to "5V",
        3 to "QC",
        4 to "AFC",
        5 to "FCP",
        6 to "SCP",
        7 to "PD",
        8 to "PPS",
        9 to "PPS",
        10 to "UFCS"
    )

    private val PD_FIXED_VOLTAGES = doubleArrayOf(5.0, 9.0, 12.0, 15.0, 20.0)

    enum class PortId(val piid: Int, val bit: Int, val label: String, val timerPiid: Int) {
        C1(PIID_PORT_C1, 0, "C1", PIID_TIMER_C1),
        C2(PIID_PORT_C2, 1, "C2", PIID_TIMER_C2),
        C3(PIID_PORT_C3, 2, "C3", PIID_TIMER_C3),
        A1(PIID_PORT_A, 3, "A1", PIID_TIMER_A);

        companion object {
            fun fromPiid(piid: Int): PortId? = entries.firstOrNull { it.piid == piid }
        }
    }

    enum class SceneMode(val value: Int, val title: String, val subtitle: String) {
        AI(1, "AI Mode", "Tự động tối ưu thông minh"),
        DIGITAL_ECO(2, "Digital Eco", "Ưu tiên laptop & thiết bị chính"),
        SINGLE_PORT(3, "Single Port", "Tập trung tối đa 120W 1 cổng"),
        BALANCED(4, "Balanced", "Chia đều công suất các cổng");

        companion object {
            fun fromValue(v: Int): SceneMode = entries.firstOrNull { it.value == v } ?: AI
        }
    }

    enum class ScreenTimeout(val value: Int, val label: String) {
        MIN_1(5, "1 phút"),
        MIN_5(1, "5 phút"),
        MIN_10(2, "10 phút"),
        MIN_30(3, "30 phút"),
        ALWAYS_ON(4, "Luôn bật");

        companion object {
            fun fromValue(v: Int): ScreenTimeout = entries.firstOrNull { it.value == v } ?: MIN_5
        }
    }

    data class PortTelemetry(
        val port: PortId,
        val voltage: Double = 0.0,
        val current: Double = 0.0,
        val power: Double = 0.0,
        val active: Boolean = false,
        val protocol: String = "Chờ kết nối",
        val statusRaw: Int = 0,
        val rawCode: Int = 0,
        val negotiatedMaxWatts: Int? = null
    )

    data class PdoCap(val proto: Int?, val powerW: Int?)

    data class ProtocolSwitches(
        val c1Pd: Boolean = true,
        val c1Pps: Boolean = true,
        val c1Ufcs: Boolean = true,
        val c2Pd: Boolean = true,
        val c2Pps: Boolean = true,
        val c2Ufcs: Boolean = true,
        val c3Ufcs: Boolean = true,
        val c3Scp: Boolean = true,
        val aUfcs: Boolean = true,
        val aScp: Boolean = true
    )

    /**
     * Build MiOT Spec TLV command plaintext matching SpecWriteChannelManager:
     * [total_len:1B][0x20:1B][seq:1B][0x00:1B][opcode:1B][cnt:1B]
     * [siid:1B][piid:2B LE][tl:2B LE][value:NB]
     */
    fun buildMiotTlv(seq: Int, siid: Int, piid: Int, value: Long? = null): ByteArray {
        val opcode: Int
        val typeId: Int
        val valueBytes: ByteArray
        if (value != null) {
            opcode = 0x00 // SET
            if (value in 0L..0xFFL) {
                typeId = 1 // UINT8
                valueBytes = byteArrayOf((value and 0xFFL).toByte())
            } else {
                typeId = 5 // UINT32 LE
                valueBytes = byteArrayOf(
                    (value and 0xFFL).toByte(),
                    ((value ushr 8) and 0xFFL).toByte(),
                    ((value ushr 16) and 0xFFL).toByte(),
                    ((value ushr 24) and 0xFFL).toByte()
                )
            }
        } else {
            opcode = 0x02 // GET
            typeId = 1
            valueBytes = byteArrayOf(0x00)
        }

        val byteLen = valueBytes.size
        val tl = (typeId shl 12) or byteLen
        val totalLen = 11 + byteLen

        val header = byteArrayOf(
            (totalLen and 0xFF).toByte(),
            0x20,
            (seq and 0xFF).toByte(),
            0x00,
            opcode.toByte(),
            0x01,
            (siid and 0xFF).toByte(),
            (piid and 0xFF).toByte(),
            ((piid ushr 8) and 0xFF).toByte(),
            (tl and 0xFF).toByte(),
            ((tl ushr 8) and 0xFF).toByte()
        )
        return header + valueBytes
    }

    /**
     * Decode decrypted MIoT property payload for PIID 1..4 (last 4 bytes):
     * [statusRaw, code, currentRaw (*10 mA), voltageRaw (*10 mV)]
     */
    fun decodePortTelemetry(
        piid: Int,
        payload: ByteArray,
        hwProtocol: Int? = null,
        negotiatedMaxWatts: Int? = null
    ): PortTelemetry? {
        val port = PortId.fromPiid(piid) ?: return null
        if (payload.size < 12) return null

        val offset = payload.size - 4
        val statusRaw = payload[offset].toInt() and 0xFF
        val code = payload[offset + 1].toInt() and 0xFF
        val currentRaw = payload[offset + 2].toInt() and 0xFF
        val voltageRaw = payload[offset + 3].toInt() and 0xFF

        val inUse = statusRaw != 0
        val current = ((currentRaw / 10.0) * 10.0).roundToInt() / 10.0
        val voltage = ((voltageRaw / 10.0) * 10.0).roundToInt() / 10.0
        val power = ((voltage * current) * 10.0).roundToInt() / 10.0
        val isActive = inUse || voltage > 0.0 || current > 0.0

        val protocolName = if (!isActive) {
            "Chờ kết nối"
        } else {
            val protoNum = estimateProtocolNumber(piid, voltage, hwProtocol)
            val base = MIJIA_PROTOCOLS[protoNum] ?: "0x%02X".format(protoNum)
            if (negotiatedMaxWatts != null && negotiatedMaxWatts >= 65 && (protoNum == 7 || protoNum == 8 || protoNum == 9)) {
                if (negotiatedMaxWatts >= 100) "Mi Turbo ${negotiatedMaxWatts}W" else "$base ${negotiatedMaxWatts}W"
            } else {
                base
            }
        }

        return PortTelemetry(
            port = port,
            voltage = voltage,
            current = current,
            power = power,
            active = isActive,
            protocol = protocolName,
            statusRaw = statusRaw,
            rawCode = code,
            negotiatedMaxWatts = negotiatedMaxWatts
        )
    }

    private fun estimateProtocolNumber(piid: Int, voltage: Double, hwProtocol: Int?): Int {
        if (hwProtocol != null && hwProtocol > 0) {
            if (hwProtocol <= 10) return hwProtocol
            when (hwProtocol) {
                0x70 -> return 3
                0x80 -> return 7
            }
        }
        return when (piid) {
            4 -> if (voltage > 5.5) 3 else 1
            3 -> when {
                voltage >= 15.0 -> 7
                voltage >= 8.5 -> 3
                else -> 1
            }
            else -> when {
                voltage <= 5.5 -> 1
                PD_FIXED_VOLTAGES.any { abs(voltage - it) < 0.25 } -> 7
                else -> 8
            }
        }
    }

    /**
     * Parse PIID 17/18 u32 value into high-port and low-port capabilities.
     * Layout MSB->LSB: [hi_proto][hi_power_w][lo_proto][lo_power_w]
     */
    fun decodePdoCaps(value: Long): Pair<PdoCap, PdoCap> {
        val highHalf = ((value ushr 16) and 0xFFFFL).toInt()
        val lowHalf = (value and 0xFFFFL).toInt()
        fun parseHalf(h: Int): PdoCap {
            val proto = (h ushr 8) and 0xFF
            val powerW = h and 0xFF
            return PdoCap(
                proto = if (proto == 0) null else proto,
                powerW = if (powerW == 0) null else powerW
            )
        }
        return parseHalf(highHalf) to parseHalf(lowHalf)
    }

    fun decodeProtocolExtend(value: Long): ProtocolSwitches {
        val v = value
        return ProtocolSwitches(
            c1Pd = (v and (1L shl 0)) != 0L,
            c1Pps = (v and (1L shl 1)) != 0L,
            c1Ufcs = (v and (1L shl 2)) != 0L,
            c2Pd = (v and (1L shl 8)) != 0L,
            c2Pps = (v and (1L shl 9)) != 0L,
            c2Ufcs = (v and (1L shl 10)) != 0L,
            c3Ufcs = (v and (1L shl 16)) != 0L,
            c3Scp = (v and (1L shl 17)) != 0L,
            aUfcs = (v and (1L shl 24)) != 0L,
            aScp = (v and (1L shl 25)) != 0L
        )
    }

    fun encodeProtocolExtend(s: ProtocolSwitches): Long {
        var c1 = 0x08L // reserved bit3 must remain 1
        if (s.c1Pd) c1 = c1 or 0x01L
        if (s.c1Pps) c1 = c1 or 0x02L
        if (s.c1Ufcs) c1 = c1 or 0x04L

        var c2 = 0x08L
        if (s.c2Pd) c2 = c2 or 0x01L
        if (s.c2Pps) c2 = c2 or 0x02L
        if (s.c2Ufcs) c2 = c2 or 0x04L

        var c3 = 0L
        if (s.c3Ufcs) c3 = c3 or 0x01L
        if (s.c3Scp) c3 = c3 or 0x02L

        var a = 0L
        if (s.aUfcs) a = a or 0x01L
        if (s.aScp) a = a or 0x02L

        return (a shl 24) or (c3 shl 16) or (c2 shl 8) or c1
    }

    fun macToReversedBytes(mac: String): ByteArray {
        val parts = mac.trim().replace("-", ":").split(":")
        require(parts.size == 6) { "Invalid MAC address: $mac" }
        return ByteArray(6) { idx ->
            parts[5 - idx].toInt(16).toByte()
        }
    }
}
