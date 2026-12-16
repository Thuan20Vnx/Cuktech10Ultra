package com.cuktech.ultra.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.cuktech.ultra.CuktechApplication
import com.cuktech.ultra.MainActivity
import com.cuktech.ultra.R
import com.cuktech.ultra.ble.BleConnectionStatus
import com.cuktech.ultra.ble.ChargerSnapshot
import com.cuktech.ultra.protocol.CuktechProtocol.PortId
import com.cuktech.ultra.widget.CuktechWidgetHub
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Lightweight Foreground Service (connectedDevice) that keeps BLE connected in the background
 * on Honor MagicOS and streams live telemetry to all Liquid Glass home-screen widgets.
 */
class CuktechBleForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitorJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        val app = application as CuktechApplication
        val notification = buildNotification(app.bleManager.state.value)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        startMonitorLoop(app)
        return START_STICKY
    }

    private fun startMonitorLoop(app: CuktechApplication) {
        if (monitorJob?.isActive == true) return
        monitorJob = scope.launch {
            var lastText = ""
            var reconnectTick = 0
            while (isActive) {
                val cfg = app.prefs.load()
                val snap = app.bleManager.state.value

                // Auto-reconnect gently every ~10s if disconnected & configured
                if (cfg.autoConnect && cfg.mac.isNotBlank() && cfg.tokenHex.length == 24 &&
                    snap.status == BleConnectionStatus.DISCONNECTED
                ) {
                    if (reconnectTick % 10 == 0) {
                        app.bleManager.connect(cfg.mac, cfg.tokenHex, cfg.bleKeyHex)
                    }
                    reconnectTick++
                } else {
                    reconnectTick = 0
                }

                // Update all 3 Liquid Glass Widgets live
                CuktechWidgetHub.updateAll(applicationContext, snap)

                // Update silent status notification only when text changes
                val summary = formatSummary(snap)
                if (summary != lastText) {
                    lastText = summary
                    val nm = getSystemService(NotificationManager::class.java)
                    nm?.notify(NOTIFICATION_ID, buildNotification(snap))
                }
                delay(1000L)
            }
        }
    }

    private fun formatSummary(snap: ChargerSnapshot): String {
        if (snap.status != BleConnectionStatus.CONNECTED) {
            return snap.statusMessage
        }
        val activePorts = listOf(PortId.C1, PortId.C2, PortId.C3, PortId.A1)
            .mapNotNull { id ->
                val p = snap.ports[id]
                if (p != null && p.power > 0.05) {
                    val label = if (id == PortId.A1) "A" else id.label
                    "$label ${String.format(Locale.US, "%.1fW", p.power)}"
                } else null
            }
        val totalStr = String.format(Locale.US, "%.1f W", snap.totalWatts)
        return if (activePorts.isEmpty()) {
            "Đã kết nối • $totalStr (Chờ sạc)"
        } else {
            "$totalStr • ${activePorts.joinToString(" · ")}"
        }
    }

    private fun buildNotification(snap: ChargerSnapshot): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingOpen = PendingIntent.getActivity(
            this,
            2001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_fg)
            .setContentTitle("CUKTECH 10U • BLE Trực tiếp")
            .setContentText(formatSummary(snap))
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingOpen)
            .build()
    }

    private fun ensureChannel() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Kết nối BLE CUKTECH 10U",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Giữ kết nối Bluetooth trực tiếp và cập nhật Widget Liquid Glass"
                setShowBadge(false)
            }
            nm.createNotificationChannel(ch)
        }
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "cuktech_ble_keepalive"
        private const val NOTIFICATION_ID = 10042
        private const val ACTION_STOP = "com.cuktech.ultra.action.STOP_BLE_SERVICE"

        fun start(context: Context) {
            val intent = Intent(context, CuktechBleForegroundService::class.java)
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Exception) {
                // Ignore if OS restricts background start without BLE permission yet
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, CuktechBleForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.stopService(intent)
        }
    }
}
