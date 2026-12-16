package com.cuktech.ultra.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import com.cuktech.ultra.R
import com.cuktech.ultra.ble.BleConnectionStatus
import com.cuktech.ultra.ble.ChargerSnapshot
import com.cuktech.ultra.data.DevicePrefs
import com.cuktech.ultra.protocol.CuktechProtocol.PortId
import com.cuktech.ultra.protocol.CuktechProtocol.PortTelemetry
import com.cuktech.ultra.protocol.CuktechProtocol.SceneMode
import java.util.Locale

/**
 * Honor MagicOS 11 native Liquid Glass 4x2 Widget:
 * - Uses pure transparent XML (`feature_support_transparent_card=true` + `card_background_layer=1/0`)
 *   with zero dark/black backdrop so Honor Launcher renders native real-time frosted Liquid Glass blur.
 */
class CuktechLiquidGlassWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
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
                ComponentName(context, CuktechLiquidGlassWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return

            val cfg = DevicePrefs(context).load()
            val title = cfg.deviceName.ifBlank { "CUKTECH 10 ULTRA" }.uppercase(Locale.getDefault())
            val dotRes = CuktechWidgetHub.resolveStatusDotRes(context, snapshot)
            val totalText = CuktechWidgetHub.formatTotalWatts(snapshot.totalWatts)
            val subText = when (snapshot.status) {
                BleConnectionStatus.CONNECTED -> {
                    val activeCount = snapshot.ports.values.count { it.power > 0.05 }
                    "${shortModeLabel(snapshot.sceneMode)} · $activeCount/4 cổng"
                }
                BleConnectionStatus.DISCONNECTED -> "Chờ kết nối BLE"
                else -> "Đang kết nối…"
            }

            val a1 = snapshot.ports[PortId.A1] ?: PortTelemetry(PortId.A1)
            val c1 = snapshot.ports[PortId.C1] ?: PortTelemetry(PortId.C1)
            val c2 = snapshot.ports[PortId.C2] ?: PortTelemetry(PortId.C2)
            val c3 = snapshot.ports[PortId.C3] ?: PortTelemetry(PortId.C3)

            val pendingIntent = CuktechWidgetHub.launchPendingIntent(context, 1001)

            for (id in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_cuktech_tft_4x2)
                views.setImageViewResource(R.id.widget_status_dot, dotRes)
                views.setTextViewText(R.id.widget_title, title)
                views.setTextViewText(R.id.txt_total_watts, totalText)
                views.setTextViewText(R.id.txt_status_sub, subText)

                views.setTextViewText(R.id.txt_a_watts, CuktechWidgetHub.formatPortWatts(a1.power))
                views.setTextViewText(R.id.txt_a_va, formatVa(a1))

                views.setTextViewText(R.id.txt_c1_watts, CuktechWidgetHub.formatPortWatts(c1.power))
                views.setTextViewText(R.id.txt_c1_va, formatVa(c1))

                views.setTextViewText(R.id.txt_c2_watts, CuktechWidgetHub.formatPortWatts(c2.power))
                views.setTextViewText(R.id.txt_c2_va, formatVa(c2))

                views.setTextViewText(R.id.txt_c3_watts, CuktechWidgetHub.formatPortWatts(c3.power))
                views.setTextViewText(R.id.txt_c3_va, formatVa(c3))

                views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
                manager.updateAppWidget(id, views)
            }
        }

        private fun formatVa(t: PortTelemetry): String =
            if (t.active || t.power > 0.05) {
                String.format(Locale.US, "%.1fV · %.1fA", t.voltage, t.current)
            } else {
                "0.0V · 0.0A"
            }

        private fun shortModeLabel(mode: SceneMode): String = when (mode) {
            SceneMode.AI -> "Chế độ AI"
            SceneMode.DIGITAL_ECO -> "Kết hợp"
            SceneMode.SINGLE_PORT -> "Một Laptop"
            SceneMode.BALANCED -> "Hai Laptop"
        }
    }
}
