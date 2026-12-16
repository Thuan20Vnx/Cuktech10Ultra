package com.cuktech.ultra

import android.app.Application
import com.cuktech.ultra.ble.CuktechBleManager
import com.cuktech.ultra.data.DevicePrefs

/**
 * Process-wide singleton container so UI (ChargerViewModel) and background
 * (CuktechBleForegroundService + Liquid Glass Widgets) share one BLE GATT connection.
 */
class CuktechApplication : Application() {
    lateinit var prefs: DevicePrefs
        private set
    lateinit var bleManager: CuktechBleManager
        private set

    override fun onCreate() {
        super.onCreate()
        prefs = DevicePrefs(this)
        bleManager = CuktechBleManager(this).apply {
            setRefreshIntervalSec(prefs.load().refreshIntervalSec)
        }
    }
}
