package com.cuktech.ultra.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import android.os.ParcelUuid
import android.util.Log
import com.cuktech.ultra.crypto.MiotCrypto
import com.cuktech.ultra.protocol.CuktechProtocol
import com.cuktech.ultra.protocol.CuktechProtocol.PortId
import com.cuktech.ultra.protocol.CuktechProtocol.PortTelemetry
import com.cuktech.ultra.protocol.CuktechProtocol.ProtocolSwitches
import com.cuktech.ultra.protocol.CuktechProtocol.SceneMode
import com.cuktech.ultra.protocol.CuktechProtocol.ScreenTimeout
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class BleConnectionStatus {
    DISCONNECTED,
    SCANNING,
    CONNECTING,
    AUTHENTICATING,
    CONNECTED
}

enum class BleLogCategory { AUTH, TX, RX }

data class BleLogEntry(
    val id: Long,
    val timestamp: String,
    val category: BleLogCategory,
    val message: String
)

data class ScannedBleDevice(
    val mac: String,
    val name: String,
    val rssi: Int,
    val isCuktechHint: Boolean
)

data class ChargerSnapshot(
    val status: BleConnectionStatus = BleConnectionStatus.DISCONNECTED,
    val statusMessage: String = "Chưa kết nối",
    val deviceName: String = "Cuktech 10 Ultra",
    val deviceModel: String = "AD1204U",
    val mac: String = "",
    val firmwareVersion: String = "—",
    val rssi: Int = 0,
    val mtu: Int = 23,
    val sessionSeconds: Long = 0L,
    val ports: Map<PortId, PortTelemetry> = PortId.entries.associateWith { PortTelemetry(it) },
    val portEnabled: Map<PortId, Boolean> = PortId.entries.associateWith { true },
    val portTimersMin: Map<PortId, Int> = PortId.entries.associateWith { 0 },
    val portEnergyWh: Map<PortId, Double> = PortId.entries.associateWith { 0.0 },
    val powerHistory: Map<PortId, List<Float>> = PortId.entries.associateWith { emptyList() },
    val sceneMode: SceneMode = SceneMode.AI,
    val screenTimeout: ScreenTimeout = ScreenTimeout.MIN_5,
    val languageCn: Boolean = false,
    val usbATrickle: Boolean = false,
    val idleScreenOff: Boolean = true,
    val screenOrientLock: Boolean = false,
    val screenRotationDeg: Int = 0,
    val protocolSwitches: ProtocolSwitches = ProtocolSwitches(),
    val packetCount: Int = 0
) {
    val totalWatts: Double
        get() = ((ports.values.sumOf { it.power }) * 10.0).toInt() / 10.0
}

private data class SessionKeys(
    val devKey: ByteArray,
    val appKey: ByteArray,
    val devIv: ByteArray,
    val appIv: ByteArray
)

/**
 * Direct Android BluetoothGatt controller implementing Xiaomi MIoT BLE Auth & AES-CCM command channel
 * for the Cuktech 10 Ultra (AD1204U).
 */
@SuppressLint("MissingPermission")
class CuktechBleManager(context: Context) {

    private val appContext = context.applicationContext
    private val btManager = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val btAdapter: BluetoothAdapter? get() = btManager.adapter
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(ChargerSnapshot())
    val state: StateFlow<ChargerSnapshot> = _state.asStateFlow()

    private val _scannedDevices = MutableStateFlow<List<ScannedBleDevice>>(emptyList())
    val scannedDevices: StateFlow<List<ScannedBleDevice>> = _scannedDevices.asStateFlow()

    private val _logs = MutableStateFlow<List<BleLogEntry>>(emptyList())
    val logs: StateFlow<List<BleLogEntry>> = _logs.asStateFlow()

    private val gattMutex = Mutex()
    private val cmdMutex = Mutex()

    private var gatt: BluetoothGatt? = null
    private val charMap = mutableMapOf<UUID, BluetoothGattCharacteristic>()

    private var pendingConnect: CompletableDeferred<Boolean>? = null
    private var pendingServices: CompletableDeferred<Boolean>? = null
    private var pendingMtu: CompletableDeferred<Int>? = null
    private var pendingWrite: CompletableDeferred<Boolean>? = null
    private var pendingRead: CompletableDeferred<ByteArray?>? = null
    private var pendingDescriptor: CompletableDeferred<Boolean>? = null

    private val notifyChannels = mapOf(
        CuktechProtocol.CHAR_AUTH_CTRL to Channel<ByteArray>(Channel.BUFFERED),
        CuktechProtocol.CHAR_AUTH_DATA to Channel<ByteArray>(Channel.BUFFERED),
        CuktechProtocol.CHAR_CMD_SEND to Channel<ByteArray>(Channel.BUFFERED),
        CuktechProtocol.CHAR_CMD_RECV to Channel<ByteArray>(Channel.BUFFERED),
        CuktechProtocol.CHAR_DEVICE_INFO to Channel<ByteArray>(Channel.BUFFERED)
    )

    private var sessionKeys: SessionKeys? = null
    private var sendIt = 0
    private var devItHi = 0
    private var lastDevItLo = 0
    private var miotSeq = 1
    private var hwProtoByPort = mutableMapOf<PortId, Int>()
    private var negotiatedWattsByPort = mutableMapOf<PortId, Int>()
    private var rawProtocolExtend: Long = 0L

    private var pushListenerJob: Job? = null
    private var tickerJob: Job? = null
    private var scanJob: Job? = null
    private var activeScanCallback: ScanCallback? = null

    private var logCounter = 0L
    private var logPaused = false
    private val timeFmt = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    private var lastSampleTimeMs = System.currentTimeMillis()
    private val lastPushMsByPort = mutableMapOf<PortId, Long>()
    private var currentTokenBytes: ByteArray = ByteArray(12)
    private var refreshIntervalSec: Int = 1

    fun setLogPaused(paused: Boolean) {
        logPaused = paused
    }

    fun clearLogs() {
        _logs.value = emptyList()
    }

    fun setRefreshIntervalSec(sec: Int) {
        refreshIntervalSec = sec.coerceIn(1, 30)
    }

    private fun logPacket(cat: BleLogCategory, msg: String) {
        Log.d("CuktechBLE", "[${cat.name}] $msg")
        _state.update { it.copy(packetCount = it.packetCount + 1) }
        if (logPaused) return
        val entry = BleLogEntry(
            id = ++logCounter,
            timestamp = timeFmt.format(Date()),
            category = cat,
            message = msg
        )
        _logs.update { current ->
            val next = current + entry
            if (next.size > 400) next.drop(next.size - 400) else next
        }
    }

    fun startScan(durationMs: Long = 10_000L) {
        val scanner = btAdapter?.bluetoothLeScanner
        if (scanner == null) {
            _state.update { it.copy(statusMessage = "Bluetooth chưa bật hoặc không hỗ trợ BLE") }
            return
        }
        stopScan()
        _scannedDevices.value = emptyList()
        if (_state.value.status == BleConnectionStatus.DISCONNECTED) {
            _state.update { it.copy(status = BleConnectionStatus.SCANNING, statusMessage = "Đang quét thiết bị BLE (0xFE95)...") }
        }

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val dev = result.device ?: return
                val mac = dev.address ?: return
                val advName = result.scanRecord?.deviceName ?: dev.name ?: ""
                val hasFe95 = result.scanRecord?.serviceData?.containsKey(ParcelUuid(CuktechProtocol.SERVICE_FE95)) == true ||
                    result.scanRecord?.serviceUuids?.any { it.uuid == CuktechProtocol.SERVICE_FE95 } == true
                val isHint = hasFe95 ||
                    advName.contains("cuktech", true) ||
                    advName.contains("ad1204", true) ||
                    advName.contains("10 ultra", true)

                if (!hasFe95 && !isHint && advName.isBlank()) return

                val item = ScannedBleDevice(
                    mac = mac,
                    name = advName.ifBlank { if (hasFe95) "Xiaomi / Cuktech BLE" else "BLE Device" },
                    rssi = result.rssi,
                    isCuktechHint = isHint
                )
                _scannedDevices.update { list ->
                    val filtered = list.filterNot { it.mac == mac } + item
                    filtered.sortedWith(compareByDescending<ScannedBleDevice> { it.isCuktechHint }.thenByDescending { it.rssi })
                }
            }
        }
        activeScanCallback = callback
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        scanner.startScan(emptyList<ScanFilter>(), settings, callback)

        scanJob = scope.launch {
            delay(durationMs)
            stopScan()
            if (_state.value.status == BleConnectionStatus.SCANNING) {
                _state.update {
                    it.copy(
                        status = BleConnectionStatus.DISCONNECTED,
                        statusMessage = if (_scannedDevices.value.isEmpty()) "Không tìm thấy thiết bị BLE" else "Chọn thiết bị để kết nối"
                    )
                }
            }
        }
    }

    fun stopScan() {
        scanJob?.cancel()
        scanJob = null
        activeScanCallback?.let { cb ->
            try {
                btAdapter?.bluetoothLeScanner?.stopScan(cb)
            } catch (_: Exception) {
            }
        }
        activeScanCallback = null
    }

    fun connect(mac: String, tokenHex: String, bleKeyHex: String) {
        stopScan()
        val adapter = btAdapter
        if (adapter == null || !adapter.isEnabled) {
            _state.update { it.copy(status = BleConnectionStatus.DISCONNECTED, statusMessage = "Vui lòng bật Bluetooth") }
            return
        }

        val tokenClean = tokenHex.trim().replace(" ", "")
        if (tokenClean.length != 24) {
            _state.update {
                it.copy(
                    status = BleConnectionStatus.DISCONNECTED,
                    statusMessage = "Thiếu Device Token 12-byte (vào Cài đặt để lấy bằng QR Xiaomi)"
                )
            }
            return
        }
        currentTokenBytes = runCatching { MiotCrypto.hexToBytes(tokenClean) }.getOrElse {
            _state.update { it.copy(statusMessage = "Token hex không hợp lệ") }
            return
        }

        disconnectInternal(keepStatus = true)
        _state.update {
            it.copy(
                status = BleConnectionStatus.CONNECTING,
                statusMessage = "Đang kết nối $mac...",
                mac = mac.uppercase()
            )
        }

        scope.launch {
            try {
                val device = adapter.getRemoteDevice(mac.uppercase())
                var authed = false
                for (attempt in 1..2) {
                    if (attempt > 1) {
                        logPacket(BleLogCategory.AUTH, "Thử kết nối lại lần $attempt...")
                        disconnectInternal(keepStatus = true)
                        delay(700)
                    }
                    val connected = connectGattAndDiscover(device)
                    if (!connected) {
                        if (attempt == 2) {
                            failAndReset("Không thể kết nối GATT tới $mac")
                            return@launch
                        }
                        continue
                    }

                    _state.update {
                        it.copy(
                            status = BleConnectionStatus.AUTHENTICATING,
                            statusMessage = "Đang xác thực MIoT BLE..."
                        )
                    }

                    // Subscribe cmd_recv, cmd_send, dev_info, auth_data before auth
                    enableNotify(CuktechProtocol.CHAR_CMD_RECV)
                    enableNotify(CuktechProtocol.CHAR_CMD_SEND)
                    enableNotify(CuktechProtocol.CHAR_DEVICE_INFO)
                    enableNotify(CuktechProtocol.CHAR_AUTH_DATA)

                    readDeviceInfo()

                    authed = authenticate()
                    if (authed) break
                }

                if (!authed) {
                    failAndReset("Xác thực MIoT thất bại — kiểm tra lại Device Token")
                    return@launch
                }

                setupCommandChannel()
                _state.update {
                    it.copy(
                        status = BleConnectionStatus.CONNECTED,
                        statusMessage = "Đã kết nối trực tiếp"
                    )
                }
                refreshAllSettings()
                pollAllPortsOnce()
                startLoops()
            } catch (e: Exception) {
                logPacket(BleLogCategory.AUTH, "Connect error: ${e.message}")
                failAndReset("Lỗi BLE: ${e.message ?: "Không xác định"}")
            }
        }
    }

    fun disconnect() {
        disconnectInternal(keepStatus = false)
    }

    private fun disconnectInternal(keepStatus: Boolean) {
        pushListenerJob?.cancel()
        pushListenerJob = null
        tickerJob?.cancel()
        tickerJob = null
        sessionKeys = null
        try {
            gatt?.disconnect()
            gatt?.close()
        } catch (_: Exception) {
        }
        gatt = null
        charMap.clear()
        clearAllNotifyChannels()
        if (!keepStatus) {
            _state.update {
                it.copy(
                    status = BleConnectionStatus.DISCONNECTED,
                    statusMessage = "Đã ngắt kết nối",
                    sessionSeconds = 0L
                )
            }
        }
    }

    private fun failAndReset(msg: String) {
        disconnectInternal(keepStatus = true)
        _state.update {
            it.copy(
                status = BleConnectionStatus.DISCONNECTED,
                statusMessage = msg,
                sessionSeconds = 0L
            )
        }
    }

    private suspend fun connectGattAndDiscover(device: BluetoothDevice): Boolean {
        val connDef = CompletableDeferred<Boolean>()
        val srvDef = CompletableDeferred<Boolean>()
        pendingConnect = connDef
        pendingServices = srvDef

        val callback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
                Log.d("CuktechBLE", "onConnectionStateChange status=$status newState=$newState")
                if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                    connDef.complete(true)
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    if (!connDef.isCompleted) connDef.complete(false)
                    if (!srvDef.isCompleted) srvDef.complete(false)
                    if (_state.value.status == BleConnectionStatus.CONNECTED) {
                        logPacket(BleLogCategory.AUTH, "BLE link lost (status=$status)")
                        failAndReset("Mất kết nối Bluetooth")
                    }
                }
            }

            override fun onMtuChanged(g: BluetoothGatt, mtu: Int, status: Int) {
                pendingMtu?.complete(mtu)
                _state.update { it.copy(mtu = mtu) }
                logPacket(BleLogCategory.AUTH, "Negotiated MTU=$mtu (status=$status)")
            }

            override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    val fe95 = g.getService(CuktechProtocol.SERVICE_FE95)
                    fe95?.characteristics?.forEach { ch -> charMap[ch.uuid] = ch }
                    srvDef.complete(fe95 != null)
                } else {
                    srvDef.complete(false)
                }
            }

            override fun onReadRemoteRssi(g: BluetoothGatt, rssi: Int, status: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    _state.update { it.copy(rssi = rssi) }
                }
            }

            override fun onCharacteristicWrite(
                g: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                status: Int
            ) {
                pendingWrite?.complete(status == BluetoothGatt.GATT_SUCCESS)
            }

            @Deprecated("Deprecated in API 33")
            override fun onCharacteristicRead(
                g: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                status: Int
            ) {
                val value = if (status == BluetoothGatt.GATT_SUCCESS) characteristic.value else null
                pendingRead?.complete(value)
            }

            override fun onCharacteristicRead(
                g: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                value: ByteArray,
                status: Int
            ) {
                pendingRead?.complete(if (status == BluetoothGatt.GATT_SUCCESS) value else null)
            }

            override fun onDescriptorWrite(
                g: BluetoothGatt,
                descriptor: BluetoothGattDescriptor,
                status: Int
            ) {
                pendingDescriptor?.complete(status == BluetoothGatt.GATT_SUCCESS)
            }

            @Deprecated("Deprecated in API 33")
            override fun onCharacteristicChanged(
                g: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic
            ) {
                characteristic.value?.let { notifyChannels[characteristic.uuid]?.trySend(it.copyOf()) }
            }

            override fun onCharacteristicChanged(
                g: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                value: ByteArray
            ) {
                notifyChannels[characteristic.uuid]?.trySend(value.copyOf())
            }
        }

        gatt = device.connectGatt(appContext, false, callback, BluetoothDevice.TRANSPORT_LE)
        val ok = withTimeoutOrNull(12_000L) { connDef.await() } ?: false
        if (!ok) return false

        // Request High Connection Priority (7.5-15ms interval) for ultra-fast live telemetry
        gatt?.requestConnectionPriority(BluetoothGatt.CONNECTION_PRIORITY_HIGH)

        // Negotiate MTU FIRST and wait for callback before discovering services (required on Android/MagicOS)
        val mtuDef = CompletableDeferred<Int>()
        pendingMtu = mtuDef
        val mtuRequested = gatt?.requestMtu(512) ?: false
        if (mtuRequested) {
            val negotiated = withTimeoutOrNull(3_000L) { mtuDef.await() }
            logPacket(BleLogCategory.AUTH, "MTU negotiation done: ${negotiated ?: "timeout(23)"}")
        }
        delay(150)

        val discStarted = gatt?.discoverServices() ?: false
        if (!discStarted) return false
        val discovered = withTimeoutOrNull(10_000L) { srvDef.await() } ?: false
        logPacket(BleLogCategory.AUTH, "Services discovered=$discovered, chars=${charMap.size}")
        return discovered
    }

    private suspend fun writeChar(uuid: UUID, data: ByteArray, withResponse: Boolean = false): Boolean =
        gattMutex.withLock {
            val g = gatt ?: return false
            val ch = charMap[uuid] ?: return false
            val def = CompletableDeferred<Boolean>()
            pendingWrite = def
            val writeType = if (withResponse) {
                BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            } else {
                BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            }
            val started = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                g.writeCharacteristic(ch, data, writeType) == BluetoothGatt.GATT_SUCCESS
            } else {
                @Suppress("DEPRECATION")
                ch.writeType = writeType
                @Suppress("DEPRECATION")
                ch.value = data
                @Suppress("DEPRECATION")
                g.writeCharacteristic(ch)
            }
            if (!started) return false
            withTimeoutOrNull(3_000L) { def.await() } ?: false
        }

    private suspend fun readChar(uuid: UUID): ByteArray? = gattMutex.withLock {
        val g = gatt ?: return null
        val ch = charMap[uuid] ?: return null
        val def = CompletableDeferred<ByteArray?>()
        pendingRead = def
        @Suppress("DEPRECATION")
        if (!g.readCharacteristic(ch)) return null
        withTimeoutOrNull(3_000L) { def.await() }
    }

    private suspend fun enableNotify(uuid: UUID): Boolean = gattMutex.withLock {
        val g = gatt ?: return false
        val ch = charMap[uuid] ?: return false
        g.setCharacteristicNotification(ch, true)
        val cccd = ch.getDescriptor(CuktechProtocol.CCCD_UUID) ?: return true
        val def = CompletableDeferred<Boolean>()
        pendingDescriptor = def
        val ok = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            g.writeDescriptor(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE) == BluetoothGatt.GATT_SUCCESS
        } else {
            @Suppress("DEPRECATION")
            cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            @Suppress("DEPRECATION")
            g.writeDescriptor(cccd)
        }
        if (!ok) return false
        withTimeoutOrNull(3_000L) { def.await() } ?: false
    }

    private suspend fun waitNotify(uuid: UUID, timeoutMs: Long = 3_000L): ByteArray? {
        val ch = notifyChannels[uuid] ?: return null
        return withTimeoutOrNull(timeoutMs) { ch.receive() }
    }

    private fun clearChannel(uuid: UUID) {
        val ch = notifyChannels[uuid] ?: return
        while (ch.tryReceive().isSuccess) {
            // drain
        }
    }

    private fun clearAllNotifyChannels() {
        notifyChannels.keys.forEach { clearChannel(it) }
    }

    private suspend fun readDeviceInfo() {
        writeChar(CuktechProtocol.CHAR_DEVICE_INFO, byteArrayOf(0x00))
        val ver = waitNotify(CuktechProtocol.CHAR_DEVICE_INFO, 2_000L)
        if (ver != null && ver.size > 2) {
            logPacket(BleLogCategory.AUTH, "MIoT Protocol v${ver[1].toInt() and 0xFF}.${ver[2].toInt() and 0xFF}")
        }
        writeChar(CuktechProtocol.CHAR_DEVICE_INFO, byteArrayOf(0x03))
        val chip = waitNotify(CuktechProtocol.CHAR_DEVICE_INFO, 2_000L)
        if (chip != null && chip.size > 2) {
            val len = (chip[1].toInt() and 0xFF).coerceAtMost(chip.size - 2)
            val chipName = String(chip, 2, len, Charsets.US_ASCII)
            _state.update { it.copy(deviceModel = "AD1204U ($chipName)") }
        }
        val fw = readChar(CuktechProtocol.CHAR_FW_VERSION)
        if (fw != null) {
            val fwStr = String(fw, Charsets.US_ASCII).trimEnd('\u0000')
            _state.update { it.copy(firmwareVersion = fwStr.ifBlank { "—" }) }
            logPacket(BleLogCategory.AUTH, "Firmware: $fwStr")
        }
    }

    private suspend fun authenticate(): Boolean {
        logPacket(BleLogCategory.AUTH, "Bắt đầu xác thực MIoT BLE (0xA4)...")
        clearChannel(CuktechProtocol.CHAR_AUTH_DATA)

        // Phase A: Device init 0xA4
        val wA4 = writeChar(CuktechProtocol.CHAR_AUTH_CTRL, byteArrayOf(0xA4.toByte()))
        logPacket(BleLogCategory.AUTH, "[1/5] Write 0xA4 -> $wA4")
        val initResp = waitNotify(CuktechProtocol.CHAR_AUTH_DATA, 4_000L)
        if (initResp == null) {
            logPacket(BleLogCategory.AUTH, "[!] Timeout waiting initResp on auth_data")
            return false
        }
        logPacket(BleLogCategory.AUTH, "[1/5] initResp(${initResp.size}B): ${MiotCrypto.bytesToHex(initResp)}")
        val ack = initResp.copyOf()
        if (ack.size >= 3) {
            ack[2] = (ack[2].toInt() + 1).toByte()
        }
        writeChar(CuktechProtocol.CHAR_AUTH_DATA, ack)

        var keyData = waitNotify(CuktechProtocol.CHAR_AUTH_DATA, 5_000L)
        logPacket(BleLogCategory.AUTH, "[1/5] keyData(${keyData?.size ?: 0}B): ${keyData?.take(12)?.toByteArray()?.let { MiotCrypto.bytesToHex(it) } ?: "null"}")
        val isDesync = keyData != null && keyData.size in 3 until 20 && keyData[2] == 0x04.toByte()
        if (isDesync) {
            val deadline = System.currentTimeMillis() + 12_000L
            while (System.currentTimeMillis() < deadline) {
                val extra = waitNotify(CuktechProtocol.CHAR_AUTH_DATA, 3_000L)
                if (extra != null && extra.size >= 20 && extra[2] == 0x04.toByte()) {
                    keyData = extra
                    break
                }
            }
        }
        val kd = keyData ?: run {
            logPacket(BleLogCategory.AUTH, "[!] Timeout waiting keyData")
            return false
        }
        val padLen = (kd.size - 4).coerceAtLeast(0)
        val placeholder = byteArrayOf(0x00, 0x00, 0x05, 0x01) + ByteArray(padLen) { 0xF2.toByte() }
        val wPad = writeChar(CuktechProtocol.CHAR_AUTH_DATA, placeholder)
        logPacket(BleLogCategory.AUTH, "[1/5] Write placeholder(${placeholder.size}B) -> $wPad")
        delay(300)
        clearChannel(CuktechProtocol.CHAR_AUTH_DATA)
        delay(300)
        clearChannel(CuktechProtocol.CHAR_AUTH_DATA)

        // Phase B: CMD_LOGIN (0x24)
        enableNotify(CuktechProtocol.CHAR_AUTH_CTRL)
        delay(50)
        writeChar(CuktechProtocol.CHAR_AUTH_CTRL, byteArrayOf(0x24, 0x00, 0x00, 0x00))

        val randKey = ByteArray(16).also { SecureRandom().nextBytes(it) }
        writeChar(CuktechProtocol.CHAR_AUTH_DATA, byteArrayOf(0x00, 0x00, 0x00, 0x0B, 0x01, 0x00))

        var rcvRdy = false
        for (attempt in 0 until 5) {
            val d = waitNotify(CuktechProtocol.CHAR_AUTH_DATA, 3_000L)
            logPacket(BleLogCategory.AUTH, "[3/5] wait RCV_RDY got: ${d?.let { MiotCrypto.bytesToHex(it) } ?: "null"}")
            if (d != null && d.contentEquals(byteArrayOf(0x00, 0x00, 0x01, 0x01))) {
                rcvRdy = true
                break
            }
        }
        if (!rcvRdy) {
            logPacket(BleLogCategory.AUTH, "[!] Did not receive RCV_RDY for randKey")
            return false
        }

        writeChar(CuktechProtocol.CHAR_AUTH_DATA, byteArrayOf(0x01, 0x00) + randKey)
        val rcvOk = waitNotify(CuktechProtocol.CHAR_AUTH_DATA, 3_000L)
        if (rcvOk == null || !rcvOk.contentEquals(byteArrayOf(0x00, 0x00, 0x01, 0x00))) {
            logPacket(BleLogCategory.AUTH, "[!] Did not receive RCV_OK, got: ${rcvOk?.let { MiotCrypto.bytesToHex(it) } ?: "null"}")
            return false
        }

        val devRandomFull = recvAuthResponse() ?: run {
            logPacket(BleLogCategory.AUTH, "[!] Timeout waiting devRandom")
            return false
        }
        if (devRandomFull.size < 16) return false
        val devRandom = devRandomFull.copyOfRange(0, 16)

        val devHmacFull = recvAuthResponse() ?: run {
            logPacket(BleLogCategory.AUTH, "[!] Timeout waiting devHmac")
            return false
        }
        if (devHmacFull.size < 32) return false
        val devHmac = devHmacFull.copyOfRange(0, 32)

        val salt = randKey + devRandom
        val saltInv = devRandom + randKey
        val derived = MiotCrypto.hkdfSha256(
            ikm = currentTokenBytes,
            salt = salt,
            info = "mible-login-info".toByteArray(Charsets.US_ASCII),
            length = 64
        )
        val keys = SessionKeys(
            devKey = derived.copyOfRange(0, 16),
            appKey = derived.copyOfRange(16, 32),
            devIv = derived.copyOfRange(32, 36),
            appIv = derived.copyOfRange(36, 40)
        )
        sessionKeys = keys

        val expectedDevHmac = MiotCrypto.hmacSha256(keys.devKey, saltInv)
        if (!expectedDevHmac.contentEquals(devHmac)) {
            logPacket(BleLogCategory.AUTH, "Device HMAC verification failed!")
            return false
        }
        logPacket(BleLogCategory.AUTH, "MIoT Standard Auth: Session Key OK (HKDF-SHA256)")

        val ourHmac = MiotCrypto.hmacSha256(keys.appKey, salt)
        writeChar(CuktechProtocol.CHAR_AUTH_DATA, byteArrayOf(0x00, 0x00, 0x00, 0x0A, 0x01, 0x00))
        val readyForHmac = waitNotify(CuktechProtocol.CHAR_AUTH_DATA, 3_000L)
        if (readyForHmac == null || !readyForHmac.contentEquals(byteArrayOf(0x00, 0x00, 0x01, 0x01))) {
            logPacket(BleLogCategory.AUTH, "[!] No RCV_RDY for ourHmac: ${readyForHmac?.let { MiotCrypto.bytesToHex(it) } ?: "null"}")
            return false
        }
        writeChar(CuktechProtocol.CHAR_AUTH_DATA, byteArrayOf(0x01, 0x00) + ourHmac)
        waitNotify(CuktechProtocol.CHAR_AUTH_DATA, 3_000L)

        // Phase 6: optional challenge/response round
        val p6Deadline = System.currentTimeMillis() + 5_000L
        var respData: ByteArray? = null
        while (System.currentTimeMillis() < p6Deadline) {
            val d = waitNotify(CuktechProtocol.CHAR_AUTH_DATA, 1_500L) ?: break
            logPacket(BleLogCategory.AUTH, "[6/6] phase6 data(${d.size}B): ${MiotCrypto.bytesToHex(d.take(8).toByteArray())}")
            if (d.size >= 3 && d[2] == 0x0D.toByte()) {
                writeChar(CuktechProtocol.CHAR_AUTH_DATA, byteArrayOf(0x00, 0x00, 0x03, 0x00))
            } else if (d.size >= 3 && d[2] == 0x0C.toByte()) {
                respData = d
                writeChar(CuktechProtocol.CHAR_AUTH_DATA, byteArrayOf(0x00, 0x00, 0x03, 0x00))
                writeChar(CuktechProtocol.CHAR_AUTH_DATA, byteArrayOf(0x00, 0x00, 0x00, 0x0A, 0x01, 0x00))
            } else if (d.contentEquals(byteArrayOf(0x00, 0x00, 0x01, 0x01)) ||
                d.contentEquals(byteArrayOf(0x00, 0x00, 0x01, 0x00))
            ) {
                break
            }
        }
        if (respData != null && respData.size > 3) {
            val secondResp = byteArrayOf(0x01, 0x00, 0x0C) + respData.copyOfRange(3, respData.size)
            writeChar(CuktechProtocol.CHAR_AUTH_DATA, secondResp)
            waitNotify(CuktechProtocol.CHAR_AUTH_DATA, 2_000L)
        }

        val authResult = waitNotify(CuktechProtocol.CHAR_AUTH_CTRL, 5_000L) ?: run {
            logPacket(BleLogCategory.AUTH, "[!] Timeout waiting auth_ctrl result")
            return false
        }
        val code = authResult.firstOrNull()?.toInt()?.and(0xFF) ?: -1
        val ok = code == 0x21 || code == 0x11
        logPacket(BleLogCategory.AUTH, if (ok) "Login OK (0x%02X)".format(code) else "Login Failed (0x%02X)".format(code))
        return ok
    }

    private suspend fun recvAuthResponse(): ByteArray? {
        val data = waitNotify(CuktechProtocol.CHAR_AUTH_DATA, 3_000L) ?: return null
        if (data.size < 4) return null
        if (data[2] == 0x02.toByte()) {
            val payload = data.copyOfRange(4, data.size)
            writeChar(CuktechProtocol.CHAR_AUTH_DATA, byteArrayOf(0x00, 0x00, 0x03, 0x00))
            return payload
        }
        if (data[2] == 0x00.toByte() && data.size >= 6) {
            val frameCount = ((data[4].toInt() and 0xFF) + 256 * (data[5].toInt() and 0xFF)).coerceAtMost(100)
            writeChar(CuktechProtocol.CHAR_AUTH_DATA, byteArrayOf(0x00, 0x00, 0x01, 0x01))
            var acc = ByteArray(0)
            repeat(frameCount) {
                val frame = waitNotify(CuktechProtocol.CHAR_AUTH_DATA, 3_000L) ?: return@repeat
                if (frame.size > 2) acc += frame.copyOfRange(2, frame.size)
            }
            writeChar(CuktechProtocol.CHAR_AUTH_DATA, byteArrayOf(0x00, 0x00, 0x01, 0x00))
            return acc
        }
        return null
    }

    private suspend fun setupCommandChannel() {
        sendIt = 0
        devItHi = 0
        lastDevItLo = 0
        miotSeq = 1
        delay(500)
        drainPendingPushes()
        logPacket(BleLogCategory.TX, "Notify Enable: UUID 0xFE95 / MIoT Telemetry")
    }

    private suspend fun drainPendingPushes() {
        val ch = notifyChannels[CuktechProtocol.CHAR_CMD_RECV] ?: return
        while (true) {
            val data = ch.tryReceive().getOrNull() ?: break
            val pt = decodeInlineOrMultiframe(data)
            if (pt != null && (pt[4].toInt() and 0xFF) == 0x04) {
                handlePushFrame(pt)
            }
        }
    }

    private fun encrypt(plaintext: ByteArray): ByteArray {
        val keys = sessionKeys ?: error("Session keys not initialized")
        val it = sendIt++
        val itBytes = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(it).array()
        val nonce = keys.appIv + ByteArray(4) + itBytes
        val ct = MiotCrypto.aesCcmEncrypt(keys.appKey, nonce, plaintext, tagLen = 4)
        return itBytes.copyOfRange(0, 2) + ct
    }

    private fun decryptCommandFrame(data: ByteArray): ByteArray? {
        val keys = sessionKeys ?: return null
        if (data.size < 6) return null
        val itLo = (data[0].toInt() and 0xFF) or ((data[1].toInt() and 0xFF) shl 8)
        if (itLo < lastDevItLo && (lastDevItLo - itLo) > 32768) {
            devItHi += 1
        }
        lastDevItLo = itLo
        val counter = (devItHi shl 16) or itLo
        val itBytes = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(counter).array()
        val nonce = keys.devIv + ByteArray(4) + itBytes
        return runCatching {
            MiotCrypto.aesCcmDecrypt(keys.devKey, nonce, data.copyOfRange(2, data.size), tagLen = 4)
        }.getOrNull()
    }

    private suspend fun sendEncrypted(plaintext: ByteArray): Boolean {
        clearChannel(CuktechProtocol.CHAR_CMD_SEND)
        val encrypted = encrypt(plaintext)

        writeChar(CuktechProtocol.CHAR_CMD_SEND, byteArrayOf(0x00, 0x00, 0x00, 0x00, 0x01, 0x00))
        val rdy = waitNotify(CuktechProtocol.CHAR_CMD_SEND, 3_000L)
        if (rdy == null || !rdy.contentEquals(byteArrayOf(0x00, 0x00, 0x01, 0x01))) {
            return false
        }

        writeChar(CuktechProtocol.CHAR_CMD_SEND, byteArrayOf(0x01, 0x00) + encrypted)
        val ok = waitNotify(CuktechProtocol.CHAR_CMD_SEND, 3_000L)
        return ok != null && ok.contentEquals(byteArrayOf(0x00, 0x00, 0x01, 0x00))
    }

    suspend fun getProperty(siid: Int, piid: Int): Long? = cmdMutex.withLock {
        getPropertyLocked(siid, piid)?.first
    }

    private suspend fun getPropertyLocked(siid: Int, piid: Int): Pair<Long?, ByteArray>? {
        if (_state.value.status != BleConnectionStatus.CONNECTED) return null
        drainPendingPushes()
        val seq = miotSeq
        miotSeq = (miotSeq + 1) and 0xFF
        val tlv = CuktechProtocol.buildMiotTlv(seq, siid, piid, null)
        if (piid !in 1..4) {
            logPacket(BleLogCategory.TX, "GET_PROP siid=$siid piid=$piid")
        }
        if (!sendEncrypted(tlv)) return null

        val deadline = System.currentTimeMillis() + 4_000L
        while (System.currentTimeMillis() < deadline) {
            val raw = waitNotify(CuktechProtocol.CHAR_CMD_RECV, 2_000L) ?: break
            val pt = decodeInlineOrMultiframe(raw) ?: continue
            val b4 = pt[4].toInt() and 0xFF
            val ptSiid = pt.getOrNull(6)?.toInt()?.and(0xFF) ?: -1
            val ptPiid = pt.getOrNull(7)?.toInt()?.and(0xFF) ?: -1
            if (b4 == 0x03 && ptSiid == siid && ptPiid == piid) {
                if (pt.size > 10 && (pt[9].toInt() != 0 || pt[10].toInt() != 0)) {
                    logPacket(BleLogCategory.RX, "GET siid=$siid piid=$piid error=0x%02X%02X".format(pt[9], pt[10]))
                    return null
                }
                val v = extractResultValue(pt)
                if (piid in 1..4) {
                    handlePushFrame(pt)
                } else {
                    logPacket(BleLogCategory.RX, "GET_RESP siid=$siid piid=$piid val=$v")
                }
                return v to pt
            } else if (b4 == 0x04) {
                handlePushFrame(pt)
            }
        }
        return null
    }

    private suspend fun pollAllPortsOnce() {
        for (piid in 1..4) {
            if (_state.value.status != BleConnectionStatus.CONNECTED) return
            cmdMutex.withLock {
                getPropertyLocked(CuktechProtocol.SIID_CHARGER, piid)
            }
        }
    }

    suspend fun setProperty(siid: Int, piid: Int, value: Long): Boolean = cmdMutex.withLock {
        if (_state.value.status != BleConnectionStatus.CONNECTED) return false
        drainPendingPushes()
        val seq = miotSeq
        miotSeq = (miotSeq + 1) and 0xFF
        val tlv = CuktechProtocol.buildMiotTlv(seq, siid, piid, value)
        logPacket(BleLogCategory.TX, "SET_PROP siid=$siid piid=$piid value=$value")
        if (!sendEncrypted(tlv)) return false

        val deadline = System.currentTimeMillis() + 5_000L
        var gotAck = false
        while (System.currentTimeMillis() < deadline) {
            val raw = waitNotify(CuktechProtocol.CHAR_CMD_RECV, 2_000L) ?: break
            val pt = decodeInlineOrMultiframe(raw) ?: continue
            val b4 = pt[4].toInt() and 0xFF
            val ptSiid = pt.getOrNull(6)?.toInt()?.and(0xFF) ?: -1
            val ptPiid = pt.getOrNull(7)?.toInt()?.and(0xFF) ?: -1
            if (b4 == 0x01 && ptSiid == siid && ptPiid == piid) {
                gotAck = true
                break
            } else if (b4 == 0x04 && ptSiid == siid && ptPiid == piid) {
                logPacket(BleLogCategory.RX, "SET Result OK siid=$siid piid=$piid")
                return true
            } else if (b4 == 0x04) {
                handlePushFrame(pt)
            }
        }
        if (gotAck) {
            logPacket(BleLogCategory.RX, "ACK OK siid=$siid piid=$piid")
        }
        return gotAck
    }

    private suspend fun decodeInlineOrMultiframe(data: ByteArray): ByteArray? {
        if (data.size < 4) return null
        if (data[2] == 0x02.toByte()) {
            writeChar(CuktechProtocol.CHAR_CMD_RECV, byteArrayOf(0x00, 0x00, 0x03, 0x00))
            val pt = decryptCommandFrame(data.copyOfRange(4, data.size))
            return if (pt != null && pt.size >= 8) pt else null
        }
        if (data[2] == 0x00.toByte() && data.size >= 6) {
            val count = ((data[4].toInt() and 0xFF) + 256 * (data[5].toInt() and 0xFF)).coerceAtMost(100)
            writeChar(CuktechProtocol.CHAR_CMD_RECV, byteArrayOf(0x00, 0x00, 0x01, 0x01))
            var payload = ByteArray(0)
            repeat(count) {
                val frame = waitNotify(CuktechProtocol.CHAR_CMD_RECV, 2_500L) ?: return@repeat
                if (frame.size > 2) payload += frame.copyOfRange(2, frame.size)
            }
            writeChar(CuktechProtocol.CHAR_CMD_RECV, byteArrayOf(0x00, 0x00, 0x01, 0x00))
            if (payload.isEmpty()) return null
            val pt = decryptCommandFrame(payload)
            return if (pt != null && pt.size >= 8) pt else null
        }
        return null
    }

    private fun extractResultValue(pt: ByteArray): Long? {
        if (pt.size < 14) return null
        val vLen = pt[11].toInt() and 0xFF
        return if (vLen >= 4 && pt.size >= 17) {
            ((pt[13].toLong() and 0xFFL)) or
                ((pt[14].toLong() and 0xFFL) shl 8) or
                ((pt[15].toLong() and 0xFFL) shl 16) or
                ((pt[16].toLong() and 0xFFL) shl 24)
        } else {
            pt[13].toLong() and 0xFFL
        }
    }

    private fun handlePushFrame(pt: ByteArray) {
        if (pt.size < 9) return
        val siid = pt[6].toInt() and 0xFF
        val piid = pt[7].toInt() and 0xFF
        if (siid != CuktechProtocol.SIID_CHARGER) return

        when (piid) {
            in 1..4 -> {
                val portId = PortId.fromPiid(piid) ?: return
                val decoded = CuktechProtocol.decodePortTelemetry(
                    piid = piid,
                    payload = pt,
                    hwProtocol = hwProtoByPort[portId],
                    negotiatedMaxWatts = negotiatedWattsByPort[portId]
                ) ?: return

                val now = System.currentTimeMillis()
                lastPushMsByPort[portId] = now
                val dtHours = ((now - lastSampleTimeMs).coerceIn(0L, 10_000L)) / 3_600_000.0
                lastSampleTimeMs = now

                _state.update { s ->
                    val newPorts = s.ports.toMutableMap().apply { put(portId, decoded) }
                    val newHistory = s.powerHistory.toMutableMap().apply {
                        val list = (get(portId).orEmpty() + decoded.power.toFloat()).takeLast(30)
                        put(portId, list)
                    }
                    val newWh = s.portEnergyWh.toMutableMap().apply {
                        put(portId, (get(portId) ?: 0.0) + decoded.power * dtHours)
                    }
                    s.copy(ports = newPorts, powerHistory = newHistory, portEnergyWh = newWh)
                }
                logPacket(
                    BleLogCategory.RX,
                    "${MiotCrypto.bytesToHex(pt.takeLast(4).toByteArray(), spaced = true)} " +
                        "${portId.label}:${decoded.voltage}V/${decoded.current}A (${decoded.power}W)"
                )
            }
            CuktechProtocol.PIID_HW_PROTO_C1_C2 -> {
                val v = extractResultValue(pt) ?: return
                val (c1Cap, c2Cap) = CuktechProtocol.decodePdoCaps(v)
                c1Cap.proto?.let { hwProtoByPort[PortId.C1] = it }
                c1Cap.powerW?.let { negotiatedWattsByPort[PortId.C1] = it }
                c2Cap.proto?.let { hwProtoByPort[PortId.C2] = it }
                c2Cap.powerW?.let { negotiatedWattsByPort[PortId.C2] = it }
            }
            CuktechProtocol.PIID_HW_PROTO_C3_A -> {
                val v = extractResultValue(pt) ?: return
                val (c3Cap, aCap) = CuktechProtocol.decodePdoCaps(v)
                c3Cap.proto?.let { hwProtoByPort[PortId.C3] = it }
                c3Cap.powerW?.let { negotiatedWattsByPort[PortId.C3] = it }
                aCap.proto?.let { hwProtoByPort[PortId.A1] = it }
                aCap.powerW?.let { negotiatedWattsByPort[PortId.A1] = it }
            }
        }
    }

    private suspend fun pollPortsSmart() {
        val now = System.currentTimeMillis()
        // C3 & A1 never push live notifications — always poll them.
        // C1 & C2 push live on load changes — only poll if silent > 2.5s (to catch unplug -> 0W).
        val targets = mutableListOf(3, 4)
        if (now - (lastPushMsByPort[PortId.C1] ?: 0L) > 2_500L) targets.add(0, 1)
        if (now - (lastPushMsByPort[PortId.C2] ?: 0L) > 2_500L) targets.add(if (1 in targets) 1 else 0, 2)
        for (piid in targets) {
            if (_state.value.status != BleConnectionStatus.CONNECTED) return
            cmdMutex.withLock {
                getPropertyLocked(CuktechProtocol.SIID_CHARGER, piid)
            }
        }
    }

    private fun startLoops() {
        pushListenerJob?.cancel()
        pushListenerJob = scope.launch {
            var lastPollMs = System.currentTimeMillis()
            while (isActive && _state.value.status == BleConnectionStatus.CONNECTED) {
                // Drain unsolicited C1/C2 pushes every 40ms for near-instant telemetry
                cmdMutex.withLock {
                    drainPendingPushes()
                }

                val now = System.currentTimeMillis()
                val intervalMs = (refreshIntervalSec.coerceAtLeast(1) * 1000L).coerceAtLeast(600L)
                if (now - lastPollMs >= intervalMs) {
                    lastPollMs = now
                    pollPortsSmart()
                } else {
                    delay(40L)
                }
            }
        }

        tickerJob?.cancel()
        tickerJob = scope.launch {
            var ticks = 0
            while (isActive && _state.value.status == BleConnectionStatus.CONNECTED) {
                delay(1000L)
                ticks++
                _state.update { it.copy(sessionSeconds = it.sessionSeconds + 1L) }
                if (ticks % 3 == 0) {
                    runCatching { gatt?.readRemoteRssi() }
                }
            }
        }
    }

    suspend fun refreshAllSettings() {
        if (_state.value.status != BleConnectionStatus.CONNECTED) return
        val values = mutableMapOf<Int, Long>()
        for (piid in CuktechProtocol.READABLE_SETTINGS_PIIDS) {
            getProperty(CuktechProtocol.SIID_CHARGER, piid)?.let { values[piid] = it }
        }
        values[CuktechProtocol.PIID_HW_PROTO_C1_C2]?.let { v ->
            val (c1, c2) = CuktechProtocol.decodePdoCaps(v)
            c1.proto?.let { hwProtoByPort[PortId.C1] = it }
            c1.powerW?.let { negotiatedWattsByPort[PortId.C1] = it }
            c2.proto?.let { hwProtoByPort[PortId.C2] = it }
            c2.powerW?.let { negotiatedWattsByPort[PortId.C2] = it }
        }
        values[CuktechProtocol.PIID_HW_PROTO_C3_A]?.let { v ->
            val (c3, a) = CuktechProtocol.decodePdoCaps(v)
            c3.proto?.let { hwProtoByPort[PortId.C3] = it }
            c3.powerW?.let { negotiatedWattsByPort[PortId.C3] = it }
            a.proto?.let { hwProtoByPort[PortId.A1] = it }
            a.powerW?.let { negotiatedWattsByPort[PortId.A1] = it }
        }
        values[CuktechProtocol.PIID_PROTOCOL_EXTEND]?.let { rawProtocolExtend = it }

        _state.update { s ->
            val mask = values[CuktechProtocol.PIID_PORT_CONTROL]?.toInt() ?: 0x0F
            val enabledMap = PortId.entries.associateWith { (mask and (1 shl it.bit)) != 0 }
            val timersMap = PortId.entries.associateWith { port ->
                values[port.timerPiid]?.toInt() ?: s.portTimersMin[port] ?: 0
            }
            s.copy(
                portEnabled = enabledMap,
                portTimersMin = timersMap,
                sceneMode = values[CuktechProtocol.PIID_SCENE_MODE]?.toInt()?.let { SceneMode.fromValue(it) } ?: s.sceneMode,
                screenTimeout = values[CuktechProtocol.PIID_SCREEN_TIMEOUT]?.toInt()?.let { ScreenTimeout.fromValue(it) } ?: s.screenTimeout,
                languageCn = (values[CuktechProtocol.PIID_LANGUAGE] ?: 0L) == 1L,
                usbATrickle = (values[CuktechProtocol.PIID_USBA_TRICKLE] ?: 0L) == 1L,
                idleScreenOff = (values[CuktechProtocol.PIID_IDLE_SCREEN_OFF] ?: 1L) == 1L,
                screenOrientLock = (values[CuktechProtocol.PIID_SCREEN_ORIENT_LOCK] ?: 0L) == 1L,
                protocolSwitches = values[CuktechProtocol.PIID_PROTOCOL_EXTEND]?.let {
                    CuktechProtocol.decodeProtocolExtend(it)
                } ?: s.protocolSwitches
            )
        }
    }

    fun setPortEnabled(port: PortId, enabled: Boolean) {
        scope.launch {
            val currentMask = _state.value.portEnabled.entries.fold(0) { acc, (p, on) ->
                if (on) acc or (1 shl p.bit) else acc
            }
            val newMask = if (enabled) currentMask or (1 shl port.bit) else currentMask and (1 shl port.bit).inv()
            _state.update { s -> s.copy(portEnabled = s.portEnabled + (port to enabled)) }
            setProperty(CuktechProtocol.SIID_CHARGER, CuktechProtocol.PIID_PORT_CONTROL, newMask.toLong())
        }
    }

    fun turnOffAllPorts() {
        scope.launch {
            _state.update { s -> s.copy(portEnabled = PortId.entries.associateWith { false }) }
            setProperty(CuktechProtocol.SIID_CHARGER, CuktechProtocol.PIID_PORT_CONTROL, 0L)
        }
    }

    fun setSceneMode(mode: SceneMode) {
        scope.launch {
            _state.update { it.copy(sceneMode = mode) }
            setProperty(CuktechProtocol.SIID_CHARGER, CuktechProtocol.PIID_SCENE_MODE, mode.value.toLong())
        }
    }

    fun setPortTimer(port: PortId, minutes: Int) {
        scope.launch {
            val clamped = minutes.coerceIn(0, 1440)
            _state.update { s -> s.copy(portTimersMin = s.portTimersMin + (port to clamped)) }
            setProperty(CuktechProtocol.SIID_CHARGER, port.timerPiid, clamped.toLong())
        }
    }

    fun setScreenTimeout(timeout: ScreenTimeout) {
        scope.launch {
            _state.update { it.copy(screenTimeout = timeout) }
            setProperty(CuktechProtocol.SIID_CHARGER, CuktechProtocol.PIID_SCREEN_TIMEOUT, timeout.value.toLong())
        }
    }

    fun setLanguageCn(cn: Boolean) {
        scope.launch {
            _state.update { it.copy(languageCn = cn) }
            setProperty(CuktechProtocol.SIID_CHARGER, CuktechProtocol.PIID_LANGUAGE, if (cn) 1L else 0L)
        }
    }

    fun setUsbATrickle(enabled: Boolean) {
        scope.launch {
            _state.update { it.copy(usbATrickle = enabled) }
            setProperty(CuktechProtocol.SIID_CHARGER, CuktechProtocol.PIID_USBA_TRICKLE, if (enabled) 1L else 0L)
        }
    }

    fun setIdleScreenOff(enabled: Boolean) {
        scope.launch {
            _state.update { it.copy(idleScreenOff = enabled) }
            setProperty(CuktechProtocol.SIID_CHARGER, CuktechProtocol.PIID_IDLE_SCREEN_OFF, if (enabled) 1L else 0L)
        }
    }

    fun setScreenOrientLock(locked: Boolean) {
        scope.launch {
            _state.update { it.copy(screenOrientLock = locked) }
            setProperty(CuktechProtocol.SIID_CHARGER, CuktechProtocol.PIID_SCREEN_ORIENT_LOCK, if (locked) 1L else 0L)
        }
    }

    fun setScreenRotation(deg: Int) {
        scope.launch {
            _state.update { it.copy(screenRotationDeg = deg) }
            val piid14Val = when (deg) {
                0 -> 1L
                90 -> 2L
                180 -> 3L
                270 -> 4L
                else -> 5L
            }
            setProperty(CuktechProtocol.SIID_CHARGER, CuktechProtocol.PIID_ENTER_SCREEN, piid14Val)
        }
    }

    fun triggerScreenRotateStep() {
        scope.launch {
            val nextDeg = (_state.value.screenRotationDeg + 90) % 360
            _state.update { it.copy(screenRotationDeg = nextDeg) }
            setProperty(CuktechProtocol.SIID_CHARGER, CuktechProtocol.PIID_ENTER_SCREEN, 5L)
        }
    }

    fun updateProtocolSwitches(updated: ProtocolSwitches) {
        scope.launch {
            _state.update { it.copy(protocolSwitches = updated) }
            val encoded = CuktechProtocol.encodeProtocolExtend(updated)
            rawProtocolExtend = encoded
            setProperty(CuktechProtocol.SIID_CHARGER, CuktechProtocol.PIID_PROTOCOL_EXTEND, encoded)
        }
    }
}
