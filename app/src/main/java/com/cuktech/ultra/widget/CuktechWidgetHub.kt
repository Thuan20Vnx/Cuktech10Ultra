package com.cuktech.ultra.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.cuktech.ultra.MainActivity
import com.cuktech.ultra.R
import com.cuktech.ultra.ble.BleConnectionStatus
import com.cuktech.ultra.ble.ChargerSnapshot
import com.cuktech.ultra.data.DevicePrefs
import com.cuktech.ultra.protocol.CuktechProtocol.PortId
import java.util.Locale

/**
 * Central hub that updates all 3 Honor MagicOS 11 native Liquid Glass widgets
 * (TFT 4x2, Thanh 4x1, Gọn 2x2) using pure transparent XML RemoteViews.
 */
object CuktechWidgetHub {
    @Volatile
    var lastSnapshot: ChargerSnapshot = ChargerSnapshot()
        private set

    @Volatile
    private var lastUpdateMs: Long = 0L

    fun updateAll(context: Context, snapshot: ChargerSnapshot = lastSnapshot, force: Boolean = false) {
        lastSnapshot = snapshot
        val now = System.currentTimeMillis()
        if (!force && now - lastUpdateMs < 900L) return
        lastUpdateMs = now

        CuktechLiquidGlassWidgetProvider.pushUpdate(context, snapshot)
        CuktechBarWidgetProvider.pushUpdate(context, snapshot)
        CuktechCompactWidgetProvider.pushUpdate(context, snapshot)
    }

    fun requestPin(context: Context, providerClass: Class<out AppWidgetProvider>): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
            return manager.requestPinAppWidget(ComponentName(context, providerClass), null, null)
        }
        return false
    }

    internal fun launchPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    internal fun resolveStatusDotRes(context: Context, state: ChargerSnapshot): Int {
        val configured = DevicePrefs(context).load().isConfigured
        return when {
            !configured -> R.drawable.widget_dot_red
            state.status == BleConnectionStatus.CONNECTED -> R.drawable.widget_dot_green
            else -> R.drawable.widget_dot_amber
        }
    }

    internal fun formatTotalWatts(watts: Double): String = when {
        watts <= 0.05 -> "0 W"
        watts >= 100.0 -> String.format(Locale.US, "%.0f W", watts)
        else -> String.format(Locale.US, "%.1f W", watts)
    }

    internal fun formatPortWatts(watts: Double): String = when {
        watts <= 0.05 -> "0W"
        watts >= 100.0 -> String.format(Locale.US, "%.0fW", watts)
        else -> String.format(Locale.US, "%.1fW", watts)
    }
}

/**
 * 4x1 Native Liquid Glass Quick Power Bar Widget for Honor MagicOS 11.
 */
class CuktechBarWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        pushUpdate(context, CuktechWidgetHub.lastSnapshot, appWidgetIds)
    }

    companion object {
        fun pushUpdate(
            context: Context,
            snapshot: ChargerSnapshot,
            idsOverride: IntArray? = null
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = idsOverride ?: manager.getAppWidgetIds(
                ComponentName(context, CuktechBarWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return

            val cfg = DevicePrefs(context).load()
            val dotRes = CuktechWidgetHub.resolveStatusDotRes(context, snapshot)
            val title = cfg.deviceName.ifBlank { "10 Ultra" }
            val totalText = CuktechWidgetHub.formatTotalWatts(snapshot.totalWatts)
            val c1W = CuktechWidgetHub.formatPortWatts(snapshot.ports[PortId.C1]?.power ?: 0.0)
            val c2W = CuktechWidgetHub.formatPortWatts(snapshot.ports[PortId.C2]?.power ?: 0.0)
            val c3W = CuktechWidgetHub.formatPortWatts(snapshot.ports[PortId.C3]?.power ?: 0.0)
            val a1W = CuktechWidgetHub.formatPortWatts(snapshot.ports[PortId.A1]?.power ?: 0.0)

            val pi = CuktechWidgetHub.launchPendingIntent(context, 1002)
            for (id in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_cuktech_bar_4x1)
                views.setImageViewResource(R.id.widget_status_dot, dotRes)
                views.setTextViewText(R.id.widget_title, title)
                views.setTextViewText(R.id.txt_total_watts, totalText)
                views.setTextViewText(R.id.txt_c1_watts, c1W)
                views.setTextViewText(R.id.txt_c2_watts, c2W)
                views.setTextViewText(R.id.txt_c3_watts, c3W)
                views.setTextViewText(R.id.txt_a_watts, a1W)
                views.setOnClickPendingIntent(R.id.widget_root, pi)
                manager.updateAppWidget(id, views)
            }
        }
    }
}

/**
 * 2x2 Native Liquid Glass Compact Total Power Widget for Honor MagicOS 11.
 */
class CuktechCompactWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        pushUpdate(context, CuktechWidgetHub.lastSnapshot, appWidgetIds)
    }

    companion object {
        fun pushUpdate(
            context: Context,
            snapshot: ChargerSnapshot,
            idsOverride: IntArray? = null
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = idsOverride ?: manager.getAppWidgetIds(
                ComponentName(context, CuktechCompactWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return

            val cfg = DevicePrefs(context).load()
            val dotRes = CuktechWidgetHub.resolveStatusDotRes(context, snapshot)
            val title = cfg.deviceName.ifBlank { "CUKTECH 10U" }
            val totalText = CuktechWidgetHub.formatTotalWatts(snapshot.totalWatts)
            val activeCount = snapshot.ports.values.count { it.power > 0.05 }
            val subText = if (snapshot.status == BleConnectionStatus.CONNECTED) {
                "$activeCount/4 cổng đang sạc"
            } else {
                "Chờ kết nối BLE"
            }

            fun chipLabel(port: PortId, fallback: String): String {
                val w = snapshot.ports[port]?.power ?: 0.0
                return if (w > 0.05) String.format(Locale.US, "%.0fW", w) else fallback
            }

            val pi = CuktechWidgetHub.launchPendingIntent(context, 1003)
            for (id in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_cuktech_compact_2x2)
                views.setImageViewResource(R.id.widget_status_dot, dotRes)
                views.setTextViewText(R.id.widget_title, title)
                views.setTextViewText(R.id.txt_total_watts, totalText)
                views.setTextViewText(R.id.txt_status_sub, subText)
                views.setTextViewText(R.id.txt_c1_chip, chipLabel(PortId.C1, "C1"))
                views.setTextViewText(R.id.txt_c2_chip, chipLabel(PortId.C2, "C2"))
                views.setTextViewText(R.id.txt_c3_chip, chipLabel(PortId.C3, "C3"))
                views.setTextViewText(R.id.txt_a_chip, chipLabel(PortId.A1, "A"))
                views.setOnClickPendingIntent(R.id.widget_root, pi)
                manager.updateAppWidget(id, views)
            }
        }
    }
}
