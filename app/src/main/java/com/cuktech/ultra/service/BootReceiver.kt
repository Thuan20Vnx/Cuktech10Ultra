package com.cuktech.ultra.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.cuktech.ultra.data.DevicePrefs

/**
 * Restarts the lightweight BLE keep-alive service after device reboot so the charger
 * stays connected and Liquid Glass widgets stay live automatically.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val cfg = DevicePrefs(context).load()
            if (cfg.keepBackground && cfg.autoConnect && cfg.mac.isNotBlank()) {
                CuktechBleForegroundService.start(context)
            }
        }
    }
}
