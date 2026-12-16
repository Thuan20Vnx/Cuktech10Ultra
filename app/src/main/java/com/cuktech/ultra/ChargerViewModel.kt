package com.cuktech.ultra

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cuktech.ultra.ble.BleConnectionStatus
import com.cuktech.ultra.ble.BleLogEntry
import com.cuktech.ultra.ble.ChargerSnapshot
import com.cuktech.ultra.ble.ScannedBleDevice
import com.cuktech.ultra.cloud.XiaomiDeviceCredential
import com.cuktech.ultra.cloud.XiaomiLoginResult
import com.cuktech.ultra.cloud.XiaomiQrCloudClient
import com.cuktech.ultra.data.AppThemeMode
import com.cuktech.ultra.data.BackgroundPreset
import com.cuktech.ultra.data.ChargerProfile
import com.cuktech.ultra.data.SavedDeviceConfig
import com.cuktech.ultra.network.OtaInstallResult
import com.cuktech.ultra.network.OtaReleaseInfo
import com.cuktech.ultra.network.OtaUpdateManager
import com.cuktech.ultra.protocol.CuktechProtocol.PortId
import com.cuktech.ultra.protocol.CuktechProtocol.ProtocolSwitches
import com.cuktech.ultra.protocol.CuktechProtocol.SceneMode
import com.cuktech.ultra.protocol.CuktechProtocol.ScreenTimeout
import com.cuktech.ultra.service.CuktechBleForegroundService
import com.cuktech.ultra.widget.CuktechWidgetHub
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class PowerSample(
    val timestampMs: Long,
    val totalW: Double,
    val c1W: Double,
    val c2W: Double,
    val c3W: Double,
    val a1W: Double
)

data class QrSheetUiState(
    val visible: Boolean = false,
    val loading: Boolean = false,
    val qrBitmap: Bitmap? = null,
    val loginUrl: String? = null,
    val countdownSec: Int = 0,
    val server: String = ChargerProfile.DEFAULT_SERVER,
    val statusText: String = "",
    val errorText: String? = null,
    val loginResult: XiaomiLoginResult? = null,
    val fetchedDevices: List<XiaomiDeviceCredential> = emptyList()
)

data class OtaUiState(
    val isChecking: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadPercent: Int = 0,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = -1L,
    val release: OtaReleaseInfo? = null,
    val statusMessage: String? = null,
    val error: String? = null,
    val downloadedApkPath: String? = null
)

class ChargerViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as CuktechApplication
    private val prefs = app.prefs
    private val ble = app.bleManager

    private val _savedConfig = MutableStateFlow(prefs.load())
    val savedConfig: StateFlow<SavedDeviceConfig> = _savedConfig.asStateFlow()

    val chargerState: StateFlow<ChargerSnapshot> = ble.state
    val scannedDevices: StateFlow<List<ScannedBleDevice>> = ble.scannedDevices
    val bleLogs: StateFlow<List<BleLogEntry>> = ble.logs

    private val _powerHistory = MutableStateFlow<List<PowerSample>>(emptyList())
    val powerHistory: StateFlow<List<PowerSample>> = _powerHistory.asStateFlow()

    private val _qrState = MutableStateFlow(QrSheetUiState(server = _savedConfig.value.server))
    val qrState: StateFlow<QrSheetUiState> = _qrState.asStateFlow()

    private val _otaState = MutableStateFlow(OtaUiState())
    val otaState: StateFlow<OtaUiState> = _otaState.asStateFlow()
    private var otaAutoCheckedOnLaunch = false

    private var qrJob: Job? = null
    private var countdownJob: Job? = null

    init {
        ble.setRefreshIntervalSec(_savedConfig.value.refreshIntervalSec)
        viewModelScope.launch {
            var lastWidgetSnap: ChargerSnapshot? = null
            while (isActive) {
                val snap = ble.state.value
                if (snap != lastWidgetSnap) {
                    lastWidgetSnap = snap
                    withContext(Dispatchers.Default) {
                        CuktechWidgetHub.updateAll(application, snap)
                    }
                }
                if (snap.status == BleConnectionStatus.CONNECTED) {
                    val sample = PowerSample(
                        timestampMs = System.currentTimeMillis(),
                        totalW = snap.totalWatts,
                        c1W = snap.ports[PortId.C1]?.power ?: 0.0,
                        c2W = snap.ports[PortId.C2]?.power ?: 0.0,
                        c3W = snap.ports[PortId.C3]?.power ?: 0.0,
                        a1W = snap.ports[PortId.A1]?.power ?: 0.0
                    )
                    _powerHistory.update { list ->
                        val next = list + sample
                        if (next.size > 60) next.drop(next.size - 60) else next
                    }
                }
                delay(1000L)
            }
        }
    }

    fun tryAutoConnectIfConfigured(hasPermissions: Boolean) {
        val cfg = _savedConfig.value
        if (hasPermissions && cfg.keepBackground && cfg.mac.isNotBlank()) {
            CuktechBleForegroundService.start(app)
        }
        if (hasPermissions && cfg.autoConnect && cfg.mac.isNotBlank() && cfg.tokenHex.length == 24 &&
            chargerState.value.status == BleConnectionStatus.DISCONNECTED
        ) {
            ble.connect(cfg.mac, cfg.tokenHex, cfg.bleKeyHex)
        }
    }

    fun scanBle() {
        ble.startScan()
    }

    fun connectToSavedOrMac(macOverride: String? = null) {
        val cfg = _savedConfig.value
        val targetMac = macOverride?.trim()?.uppercase() ?: cfg.mac
        if (targetMac.isBlank()) {
            ble.startScan()
            return
        }
        if (macOverride != null) {
            val existing = cfg.chargers.firstOrNull { it.mac.equals(targetMac, ignoreCase = true) }
            if (existing != null) {
                prefs.switchActiveCharger(targetMac)
            } else {
                prefs.saveCredentials(targetMac, cfg.tokenHex, cfg.bleKeyHex, cfg.deviceName)
            }
            _savedConfig.value = prefs.load()
        }
        val active = _savedConfig.value
        ble.connect(active.mac, active.tokenHex, active.bleKeyHex)
    }

    fun disconnectBle() {
        ble.disconnect()
    }

    fun saveManualCredentials(mac: String, tokenHex: String, bleKeyHex: String) {
        addOrUpdateCharger(
            deviceName = _savedConfig.value.deviceName,
            mac = mac,
            tokenHex = tokenHex,
            bleKeyHex = bleKeyHex,
            server = _savedConfig.value.server
        )
    }

    fun addOrUpdateCharger(
        deviceName: String,
        mac: String,
        tokenHex: String,
        bleKeyHex: String,
        server: String = ChargerProfile.DEFAULT_SERVER,
        did: String = ""
    ) {
        val prevMac = _savedConfig.value.mac
        val profile = ChargerProfile(
            mac = mac,
            did = did,
            tokenHex = tokenHex,
            bleKeyHex = bleKeyHex,
            deviceName = deviceName,
            server = server
        ).normalized()
        if (profile.mac.isBlank()) return

        prefs.upsertCharger(profile, setActive = true)
        val updated = prefs.load()
        _savedConfig.value = updated

        if (prevMac.isNotBlank() && !prevMac.equals(profile.mac, ignoreCase = true)) {
            ble.disconnect()
            _powerHistory.value = emptyList()
        }
        if (updated.keepBackground) {
            CuktechBleForegroundService.start(app)
        }
        if (profile.hasBleAuth) {
            ble.connect(profile.mac, profile.tokenHex, profile.bleKeyHex)
        }
    }

    fun editCharger(
        oldMac: String,
        deviceName: String,
        mac: String,
        tokenHex: String,
        bleKeyHex: String,
        server: String
    ) {
        val current = _savedConfig.value
        val existing = current.chargers.firstOrNull { it.mac.equals(oldMac, ignoreCase = true) }
        val updatedProfile = ChargerProfile(
            mac = mac,
            did = existing?.did.orEmpty(),
            tokenHex = tokenHex,
            bleKeyHex = bleKeyHex,
            deviceName = deviceName,
            model = existing?.model ?: ChargerProfile.DEFAULT_MODEL,
            server = server
        ).normalized()
        if (updatedProfile.mac.isBlank()) return

        val wasActive = current.mac.equals(oldMac, ignoreCase = true)
        val credsChanged = wasActive && (
            !current.mac.equals(updatedProfile.mac, ignoreCase = true) ||
                current.tokenHex != updatedProfile.tokenHex ||
                current.bleKeyHex != updatedProfile.bleKeyHex
            )

        prefs.editCharger(oldMac, updatedProfile)
        _savedConfig.value = prefs.load()

        if (credsChanged) {
            ble.disconnect()
            _powerHistory.value = emptyList()
            if (updatedProfile.hasBleAuth) {
                ble.connect(updatedProfile.mac, updatedProfile.tokenHex, updatedProfile.bleKeyHex)
            }
        }
    }

    fun switchActiveCharger(mac: String) {
        val cleanMac = ChargerProfile.normalizeMac(mac)
        val prevMac = _savedConfig.value.mac
        val target = prefs.switchActiveCharger(cleanMac) ?: return
        val updated = prefs.load()
        _savedConfig.value = updated

        if (!prevMac.equals(target.mac, ignoreCase = true)) {
            ble.disconnect()
            _powerHistory.value = emptyList()
            if (target.hasBleAuth) {
                ble.connect(target.mac, target.tokenHex, target.bleKeyHex)
            }
        } else if (chargerState.value.status == BleConnectionStatus.DISCONNECTED && target.hasBleAuth) {
            ble.connect(target.mac, target.tokenHex, target.bleKeyHex)
        }
    }

    fun renameCharger(mac: String, newName: String) {
        prefs.renameCharger(mac, newName)
        _savedConfig.value = prefs.load()
    }

    fun removeCharger(mac: String) {
        val cleanMac = ChargerProfile.normalizeMac(mac)
        val wasActive = _savedConfig.value.mac.equals(cleanMac, ignoreCase = true)
        prefs.removeCharger(cleanMac)
        val updated = prefs.load()
        _savedConfig.value = updated

        if (wasActive) {
            ble.disconnect()
            _powerHistory.value = emptyList()
            if (updated.mac.isBlank()) {
                CuktechBleForegroundService.stop(app)
            } else if (updated.autoConnect && updated.hasBleAuth) {
                ble.connect(updated.mac, updated.tokenHex, updated.bleKeyHex)
            }
        }
    }

    fun clearAllChargers() {
        ble.disconnect()
        CuktechBleForegroundService.stop(app)
        _powerHistory.value = emptyList()
        prefs.clearAllChargers()
        _savedConfig.value = prefs.load()
    }

    fun logoutMiAccount() {
        prefs.clearMiSession()
        _savedConfig.value = prefs.load()
    }

    fun applyCloudCredential(cred: XiaomiDeviceCredential) {
        val prevMac = _savedConfig.value.mac
        val server = _qrState.value.loginResult?.server ?: _qrState.value.server
        val profile = ChargerProfile(
            mac = cred.mac,
            did = cred.did,
            tokenHex = cred.tokenHex,
            bleKeyHex = cred.bleKeyHex,
            deviceName = cred.name.ifBlank { ChargerProfile.DEFAULT_DEVICE_NAME },
            model = cred.model.ifBlank { ChargerProfile.DEFAULT_MODEL },
            server = server
        ).normalized()
        prefs.upsertCharger(profile, setActive = true)
        val updated = prefs.load()
        _savedConfig.value = updated
        closeQrSheet()

        if (prevMac.isNotBlank() && !prevMac.equals(profile.mac, ignoreCase = true)) {
            ble.disconnect()
            _powerHistory.value = emptyList()
        }
        if (updated.keepBackground) {
            CuktechBleForegroundService.start(app)
        }
        if (profile.hasBleAuth) {
            ble.connect(profile.mac, profile.tokenHex, profile.bleKeyHex)
        }
    }

    fun openQrSheet() {
        val defaultServer = _savedConfig.value.server.ifBlank { ChargerProfile.DEFAULT_SERVER }
        _qrState.value = QrSheetUiState(
            visible = true,
            loading = true,
            server = defaultServer,
            statusText = "Đang tạo mã QR Xiaomi (${serverDisplayLabel(defaultServer)})…"
        )
        refreshQrCode(defaultServer)
    }

    fun selectQrServer(server: String) {
        val clean = server.trim().lowercase().ifBlank { ChargerProfile.DEFAULT_SERVER }
        val current = _qrState.value
        if (current.server == clean && (current.qrBitmap != null || current.loginResult != null)) return

        val existingSession = current.loginResult
        if (existingSession != null) {
            // Re-fetch devices on the newly chosen server using the already-authenticated Mi session
            qrJob?.cancel()
            countdownJob?.cancel()
            _qrState.update {
                it.copy(
                    loading = true,
                    server = clean,
                    errorText = null,
                    statusText = "Đang tải thiết bị ở máy chủ ${clean.uppercase()}…"
                )
            }
            qrJob = viewModelScope.launch {
                try {
                    val client = XiaomiQrCloudClient()
                    client.restoreSession(
                        uid = existingSession.userId,
                        ssec = existingSession.ssecurity,
                        stoken = existingSession.serviceToken
                    )
                    val devices = client.fetchDevicesAsync(clean)
                    val nextResult = existingSession.copy(server = clean, devices = devices)
                    prefs.saveMiSession(nextResult.userId, nextResult.ssecurity, nextResult.serviceToken, clean)
                    _savedConfig.value = prefs.load()
                    _qrState.update {
                        it.copy(
                            loading = false,
                            server = clean,
                            loginResult = nextResult,
                            fetchedDevices = devices,
                            errorText = null,
                            statusText = if (devices.isEmpty()) {
                                "Không tìm thấy thiết bị nào ở máy chủ ${clean.uppercase()}."
                            } else {
                                "Tìm thấy ${devices.size} thiết bị trên máy chủ ${clean.uppercase()}"
                            }
                        )
                    }
                } catch (_: Exception) {
                    refreshQrCode(clean)
                }
            }
        } else {
            refreshQrCode(clean)
        }
    }

    fun closeQrSheet() {
        qrJob?.cancel()
        countdownJob?.cancel()
        _qrState.value = QrSheetUiState(visible = false, server = _savedConfig.value.server)
    }

    fun refreshQrCode(server: String = _qrState.value.server) {
        val cleanServer = server.trim().lowercase().ifBlank { ChargerProfile.DEFAULT_SERVER }
        qrJob?.cancel()
        countdownJob?.cancel()
        _qrState.value = QrSheetUiState(
            visible = true,
            loading = true,
            server = cleanServer,
            statusText = "Đang tạo mã QR Xiaomi (${serverDisplayLabel(cleanServer)})…"
        )
        qrJob = viewModelScope.launch {
            try {
                val client = XiaomiQrCloudClient()
                val session = client.startQrLogin()
                _qrState.update {
                    it.copy(
                        loading = false,
                        qrBitmap = session.qrBitmap,
                        loginUrl = session.loginUrl,
                        countdownSec = session.timeoutSec,
                        statusText = "Mở app Mi Home → Quét mã QR hoặc bấm mở trực tiếp trên máy này"
                    )
                }
                countdownJob = launch {
                    while (isActive && _qrState.value.countdownSec > 0) {
                        delay(1000L)
                        _qrState.update { s -> s.copy(countdownSec = (s.countdownSec - 1).coerceAtLeast(0)) }
                    }
                }
                val result = client.awaitQrAndFetchDevices(
                    longPollingUrl = session.longPollingUrl,
                    timeoutSec = session.timeoutSec,
                    server = cleanServer
                )
                countdownJob?.cancel()

                // Persist Mi account session immediately so Settings shows signed-in account + Logout
                prefs.saveMiSession(
                    userId = result.userId,
                    ssecurity = result.ssecurity,
                    serviceToken = result.serviceToken,
                    server = result.server
                )
                _savedConfig.value = prefs.load()

                _qrState.update {
                    it.copy(
                        loading = false,
                        loginResult = result,
                        fetchedDevices = result.devices,
                        errorText = null,
                        statusText = if (result.devices.isEmpty()) {
                            "Không tìm thấy thiết bị nào ở máy chủ ${result.server.uppercase()}."
                        } else {
                            "Tìm thấy ${result.devices.size} thiết bị — chọn củ sạc để thêm"
                        }
                    )
                }
            } catch (e: Exception) {
                countdownJob?.cancel()
                _qrState.update {
                    it.copy(
                        loading = false,
                        errorText = e.message ?: "Lỗi kết nối Xiaomi Cloud"
                    )
                }
            }
        }
    }

    private fun serverDisplayLabel(server: String): String =
        if (server.equals("sg", ignoreCase = true)) "Việt Nam / SG" else "Trung Quốc / CN"

    fun setPortEnabled(port: PortId, enabled: Boolean) = ble.setPortEnabled(port, enabled)
    fun turnOffAllPorts() = ble.turnOffAllPorts()
    fun setSceneMode(mode: SceneMode) = ble.setSceneMode(mode)
    fun setPortTimer(port: PortId, minutes: Int) = ble.setPortTimer(port, minutes)
    fun setScreenTimeout(timeout: ScreenTimeout) = ble.setScreenTimeout(timeout)
    fun setLanguageCn(cn: Boolean) = ble.setLanguageCn(cn)
    fun setUsbATrickle(enabled: Boolean) = ble.setUsbATrickle(enabled)
    fun setIdleScreenOff(enabled: Boolean) = ble.setIdleScreenOff(enabled)
    fun setScreenOrientLock(locked: Boolean) = ble.setScreenOrientLock(locked)
    fun setScreenRotation(deg: Int) = ble.setScreenRotation(deg)
    fun triggerScreenRotateStep() = ble.triggerScreenRotateStep()
    fun updateProtocolSwitches(switches: ProtocolSwitches) = ble.updateProtocolSwitches(switches)

    fun setAutoConnect(enabled: Boolean) {
        prefs.setAutoConnect(enabled)
        _savedConfig.value = prefs.load()
    }

    fun setKeepBackground(enabled: Boolean) {
        prefs.setKeepBackground(enabled)
        _savedConfig.value = prefs.load()
        if (enabled) {
            CuktechBleForegroundService.start(app)
        } else {
            CuktechBleForegroundService.stop(app)
        }
    }

    fun setWidgetGlassOpacity(opacity: Float) {
        prefs.setWidgetGlassOpacity(opacity)
        _savedConfig.value = prefs.load()
        viewModelScope.launch(Dispatchers.Default) {
            CuktechWidgetHub.updateAll(app, ble.state.value, force = true)
        }
    }

    fun cycleRefreshInterval() {
        val next = when (_savedConfig.value.refreshIntervalSec) {
            1 -> 2
            2 -> 5
            else -> 1
        }
        prefs.setRefreshIntervalSec(next)
        ble.setRefreshIntervalSec(next)
        _savedConfig.value = prefs.load()
    }

    fun setFullChargeCutoff(enabled: Boolean) {
        prefs.setFullChargeCutoff(enabled)
        _savedConfig.value = prefs.load()
    }

    fun setWhLimit(port: PortId, enabled: Boolean, limitWh: Float) {
        prefs.setWhLimit(port, enabled, limitWh)
        _savedConfig.value = prefs.load()
    }

    fun setDeviceName(name: String) {
        prefs.setDeviceName(name)
        _savedConfig.value = prefs.load()
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.setThemeMode(mode)
        _savedConfig.value = prefs.load()
    }

    fun setBackgroundPreset(preset: BackgroundPreset) {
        prefs.setBackgroundPreset(preset)
        _savedConfig.value = prefs.load()
    }

    fun saveOtaConfig(source: String, autoCheck: Boolean) {
        prefs.setOtaConfig(source, autoCheck)
        _savedConfig.value = prefs.load()
    }

    fun checkOtaUpdateOnLaunchIfEnabled() {
        if (otaAutoCheckedOnLaunch) return
        val cfg = _savedConfig.value
        if (!cfg.otaAutoCheck || cfg.otaUpdateSource.isBlank()) return
        otaAutoCheckedOnLaunch = true
        checkForOtaUpdate(cfg.otaUpdateSource, silentIfNoUpdate = true)
    }

    fun checkForOtaUpdate(
        sourceOverride: String? = null,
        silentIfNoUpdate: Boolean = false
    ) {
        val source = (sourceOverride ?: _savedConfig.value.otaUpdateSource)
            .trim()
            .ifBlank { SavedDeviceConfig.DEFAULT_OTA_SOURCE }
        if (_otaState.value.isChecking || _otaState.value.isDownloading) return

        viewModelScope.launch {
            _otaState.update {
                it.copy(
                    isChecking = true,
                    error = null,
                    statusMessage = if (silentIfNoUpdate) it.statusMessage else "Đang kiểm tra bản cập nhật…"
                )
            }
            try {
                val info = OtaUpdateManager.checkForUpdate(app, source)
                _otaState.update {
                    it.copy(
                        isChecking = false,
                        release = info,
                        error = null,
                        downloadedApkPath = if (it.release?.apkUrl == info.apkUrl) it.downloadedApkPath else null,
                        statusMessage = when {
                            info.isNewer -> "Đã có phiên bản mới v${info.versionName}"
                            silentIfNoUpdate -> null
                            else -> "Ứng dụng đang ở phiên bản mới nhất (v${OtaUpdateManager.getCurrentVersion(app).versionName})"
                        }
                    )
                }
            } catch (e: Exception) {
                _otaState.update {
                    it.copy(
                        isChecking = false,
                        error = if (silentIfNoUpdate) null else (e.message ?: "Không thể kiểm tra cập nhật OTA"),
                        statusMessage = if (silentIfNoUpdate) null else it.statusMessage
                    )
                }
            }
        }
    }

    fun downloadAndInstallOta() {
        val release = _otaState.value.release ?: return
        if (_otaState.value.isDownloading) return

        // If already downloaded for this release, trigger install directly
        val existingPath = _otaState.value.downloadedApkPath
        if (!existingPath.isNullOrBlank()) {
            val file = File(existingPath)
            if (file.exists() && file.length() > 0L) {
                triggerOtaInstall(file)
                return
            }
        }

        viewModelScope.launch {
            _otaState.update {
                it.copy(
                    isDownloading = true,
                    downloadPercent = 0,
                    downloadedBytes = 0L,
                    totalBytes = release.apkSizeBytes.takeIf { s -> s > 0L } ?: -1L,
                    error = null,
                    statusMessage = "Đang tải v${release.versionName}…"
                )
            }
            try {
                val apkFile = OtaUpdateManager.downloadApk(app, release.apkUrl) { dl, total, pct ->
                    _otaState.update {
                        it.copy(
                            downloadedBytes = dl,
                            totalBytes = total,
                            downloadPercent = pct.coerceIn(0, 100)
                        )
                    }
                }
                _otaState.update {
                    it.copy(
                        isDownloading = false,
                        downloadPercent = 100,
                        downloadedApkPath = apkFile.absolutePath,
                        statusMessage = "Đã tải xong v${release.versionName}, đang mở trình cài đặt…"
                    )
                }
                triggerOtaInstall(apkFile)
            } catch (e: Exception) {
                _otaState.update {
                    it.copy(
                        isDownloading = false,
                        error = e.message ?: "Tải xuống bản cập nhật thất bại"
                    )
                }
            }
        }
    }

    private fun triggerOtaInstall(apkFile: File) {
        when (OtaUpdateManager.installApk(app, apkFile)) {
            OtaInstallResult.LAUNCHED -> {
                _otaState.update { it.copy(error = null, statusMessage = "Đã mở trình cài đặt Android") }
            }
            OtaInstallResult.NEED_INSTALL_PERMISSION -> {
                _otaState.update {
                    it.copy(
                        statusMessage = "Hãy bật \"Cho phép từ nguồn này\" rồi quay lại nhấn \"Cài đặt ngay\"."
                    )
                }
            }
            OtaInstallResult.FILE_MISSING -> {
                _otaState.update {
                    it.copy(
                        downloadedApkPath = null,
                        error = "Không tìm thấy tệp APK đã tải, vui lòng tải lại."
                    )
                }
            }
        }
    }

    fun setLogPaused(paused: Boolean) = ble.setLogPaused(paused)
    fun clearLogs() = ble.clearLogs()

    override fun onCleared() {
        qrJob?.cancel()
        countdownJob?.cancel()
        if (!_savedConfig.value.keepBackground) {
            ble.disconnect()
        }
    }
}
