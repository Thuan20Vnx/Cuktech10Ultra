package com.cuktech.ultra.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cuktech.ultra.PowerSample
import com.cuktech.ultra.R
import com.cuktech.ultra.ble.BleConnectionStatus
import com.cuktech.ultra.ble.ChargerSnapshot
import com.cuktech.ultra.data.ChargerProfile
import com.cuktech.ultra.data.SavedDeviceConfig
import com.cuktech.ultra.protocol.CuktechProtocol.PortId
import com.cuktech.ultra.protocol.CuktechProtocol.PortTelemetry
import com.cuktech.ultra.protocol.CuktechProtocol.SceneMode
import com.cuktech.ultra.ui.components.AppleSwitch
import com.cuktech.ultra.ui.components.Cuktech10UltraLiveDisplay
import com.cuktech.ultra.ui.components.GlassCard
import com.cuktech.ultra.ui.components.StickyFadeHeaderScaffold
import com.cuktech.ultra.ui.theme.CuktechColors
import com.cuktech.ultra.ui.theme.LocalCuktechPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max

private val PortC1Color = Color(0xFFF97316) // Vivid Orange
private val PortC2Color = Color(0xFF0EA5E9) // Apple Sky Blue
private val PortC3Color = Color(0xFF38BDF8) // Bright Cyan
private val PortA1Color = Color(0xFFFACC15) // Warm Gold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: ChargerSnapshot,
    savedConfig: SavedDeviceConfig,
    powerHistory: List<PowerSample>,
    onSelectMode: (SceneMode) -> Unit,
    onOpenModeDetails: () -> Unit,
    onToggleUsbATrickle: (Boolean) -> Unit,
    onOpenPortsTab: () -> Unit,
    onOpenChargerScreenTab: () -> Unit,
    onToggleBleConnection: () -> Unit,
    onOpenPortDetail: (PortId) -> Unit,
    onSwitchCharger: (String) -> Unit
) {
    val p = LocalCuktechPalette.current
    var showChargerSwitcher by remember { mutableStateOf(false) }
    val isConnected = state.status == BleConnectionStatus.CONNECTED
    val isActive = state.status != BleConnectionStatus.DISCONNECTED
    val statusColor = when (state.status) {
        BleConnectionStatus.CONNECTED -> CuktechColors.EmeraldActive
        BleConnectionStatus.DISCONNECTED -> CuktechColors.CoralAlert
        else -> CuktechColors.AmberCaution
    }
    val rawStatusSubtitle = when (state.status) {
        BleConnectionStatus.CONNECTED -> "Đã kết nối trực tiếp BLE"
        BleConnectionStatus.DISCONNECTED -> "Đã ngắt kết nối BLE"
        else -> state.statusMessage
    }
    val hasCustomName = savedConfig.deviceName.isNotBlank() &&
        !savedConfig.deviceName.equals(ChargerProfile.DEFAULT_DEVICE_NAME, ignoreCase = true)
    val statusSubtitle = if (savedConfig.chargers.size > 1 || hasCustomName) {
        "${savedConfig.deviceName} · $rawStatusSubtitle"
    } else {
        rawStatusSubtitle
    }

    StickyFadeHeaderScaffold(
        header = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Image(
                        painter = painterResource(
                            id = if (p.isDark) R.drawable.ic_cuktech_10_ultra_inline_dark
                            else R.drawable.ic_cuktech_10_ultra_inline
                        ),
                        contentDescription = "CUKTECH 10 ULTRA",
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.CenterStart,
                        modifier = Modifier
                            .height(20.dp)
                            .fillMaxWidth()
                    )
                    Row(
                        modifier = if (savedConfig.chargers.size > 1) {
                            Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showChargerSwitcher = true }
                                .padding(end = 4.dp)
                        } else {
                            Modifier
                        },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = statusSubtitle,
                            color = if (isConnected) p.muted else statusColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (savedConfig.chargers.size > 1) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Đổi củ sạc",
                                tint = p.muted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // 1-tap BLE toggle button (tap to disconnect for Mi Home, tap again to reconnect)
                Surface(
                    shape = CircleShape,
                    color = if (isActive) p.cardBg else p.inactiveTileBg,
                    onClick = onToggleBleConnection
                ) {
                    Box(
                        modifier = Modifier.size(42.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isActive) Icons.Rounded.Bluetooth else Icons.Rounded.BluetoothDisabled,
                            contentDescription = if (isActive) "Tắt kết nối BLE" else "Bật kết nối BLE",
                            tint = if (isConnected) CuktechColors.AppleBlue else p.muted,
                            modifier = Modifier.size(20.dp)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(p.sheetBg)
                                .padding(1.5.dp)
                                .clip(CircleShape)
                                .background(statusColor)
                        )
                    }
                }
            }
        }
    ) {
        // 2. HERO: Authentic Live TFT 1.57" Display as primary centerpiece
        item {
            Cuktech10UltraLiveDisplay(
                state = state,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 3. Kịch bản (AI | Kết hợp | Đơn | Đôi) — Mi Home circular selector row
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Chế độ",
                                color = p.ink,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "|",
                                color = p.divider,
                                fontSize = 14.sp
                            )
                            Text(
                                text = shortSceneName(state.sceneMode),
                                color = p.muted,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.Transparent,
                            onClick = onOpenModeDetails
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "Chi tiết chế độ",
                                tint = p.muted,
                                modifier = Modifier
                                    .padding(4.dp)
                                    .size(20.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ScenarioCircleButton(
                            label = "AI",
                            textBadge = "AI",
                            icon = null,
                            selected = state.sceneMode == SceneMode.AI,
                            onClick = { onSelectMode(SceneMode.AI) }
                        )
                        ScenarioCircleButton(
                            label = "Kết hợp",
                            textBadge = null,
                            icon = Icons.Rounded.DevicesOther,
                            selected = state.sceneMode == SceneMode.DIGITAL_ECO,
                            onClick = { onSelectMode(SceneMode.DIGITAL_ECO) }
                        )
                        ScenarioCircleButton(
                            label = "Đơn",
                            textBadge = null,
                            icon = Icons.Rounded.Bolt,
                            selected = state.sceneMode == SceneMode.SINGLE_PORT,
                            onClick = { onSelectMode(SceneMode.SINGLE_PORT) }
                        )
                        ScenarioCircleButton(
                            label = "Đôi",
                            textBadge = null,
                            icon = Icons.Rounded.Balance,
                            selected = state.sceneMode == SceneMode.BALANCED,
                            onClick = { onSelectMode(SceneMode.BALANCED) }
                        )
                    }
                }
            }
        }

        // 4. Quick Action List (Cổng USB, Cài đặt màn hình, Sạc nhỏ giọt USB-A)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val activeCount = state.ports.values.count { it.power > 0.05 }
                    QuickNavRow(
                        title = "Cổng USB",
                        subtitle = "$activeCount/4 cổng đang cấp nguồn",
                        onClick = onOpenPortsTab
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        color = p.divider
                    )
                    QuickNavRow(
                        title = "Cài đặt màn hình",
                        subtitle = "${state.screenTimeout.label} • ${if (state.languageCn) "中文" else "EN"}",
                        onClick = onOpenChargerScreenTab
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        color = p.divider
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            Text(
                                text = "Sạc nhỏ giọt USB-A",
                                color = p.ink,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "USB-A bật dòng nhỏ trong 4 giờ",
                                color = p.muted,
                                fontSize = 12.sp
                            )
                        }
                        AppleSwitch(
                            checked = state.usbATrickle,
                            onCheckedChange = onToggleUsbATrickle
                        )
                    }
                }
            }
        }

        // 5. Mi Home-style Realtime Power Telemetry + Curves + Distribution Bar
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // 5A. Công suất hiện tại + Total Area Chart
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Công suất hiện tại",
                            color = p.ink,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f", state.totalWatts),
                                color = p.ink,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 34.sp
                            )
                            Text(
                                text = "W",
                                color = p.ink,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                        Text(
                            text = "Công suất tổng realtime",
                            color = p.muted,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        TotalPowerAreaChart(
                            samples = powerHistory,
                            fallbackWatts = state.totalWatts
                        )
                    }

                    // 5B. Công suất cổng (2x2 clean grid)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Công suất cổng",
                            color = p.ink,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PortSummaryItem(
                                label = "C1",
                                dotColor = PortC1Color,
                                telemetry = state.ports[PortId.C1]!!,
                                onClick = { onOpenPortDetail(PortId.C1) },
                                modifier = Modifier.weight(1f)
                            )
                            PortSummaryItem(
                                label = "C2",
                                dotColor = PortC2Color,
                                telemetry = state.ports[PortId.C2]!!,
                                onClick = { onOpenPortDetail(PortId.C2) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PortSummaryItem(
                                label = "C3",
                                dotColor = PortC3Color,
                                telemetry = state.ports[PortId.C3]!!,
                                onClick = { onOpenPortDetail(PortId.C3) },
                                modifier = Modifier.weight(1f)
                            )
                            PortSummaryItem(
                                label = "A",
                                dotColor = PortA1Color,
                                telemetry = state.ports[PortId.A1]!!,
                                onClick = { onOpenPortDetail(PortId.A1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // 5C. Đường cong công suất (Multi-Port Colored Area Chart)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Đường cong công suất",
                            color = p.ink,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        MultiPortPowerChart(
                            samples = powerHistory,
                            state = state
                        )
                    }

                    // 5D. Tỷ lệ phân phối công suất (Slanted Segmented Bar)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Tỷ lệ phân phối công suất",
                            color = p.ink,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        PowerDistributionBar(state = state)
                    }
                }
            }
        }
    }

    if (showChargerSwitcher && savedConfig.chargers.size > 1) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showChargerSwitcher = false },
            sheetState = sheetState,
            containerColor = p.sheetBg,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Chọn củ sạc đang điều khiển",
                    color = p.ink,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                savedConfig.chargers.forEach { charger ->
                    val isCurrent = charger.mac.equals(savedConfig.mac, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isCurrent) p.softBlueSurface else p.subtleSurface,
                        border = BorderStroke(
                            1.dp,
                            if (isCurrent) CuktechColors.AppleBlue.copy(alpha = 0.5f) else Color.Transparent
                        ),
                        onClick = {
                            showChargerSwitcher = false
                            onSwitchCharger(charger.mac)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isCurrent) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(CuktechColors.AppleBlue),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(13.dp))
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, p.muted.copy(alpha = 0.5f), CircleShape)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = charger.deviceName,
                                    color = p.ink,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "MAC: ${charger.mac}",
                                    color = p.muted,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun shortSceneName(mode: SceneMode): String = when (mode) {
    SceneMode.AI -> "AI"
    SceneMode.DIGITAL_ECO -> "Kết hợp"
    SceneMode.SINGLE_PORT -> "Đơn"
    SceneMode.BALANCED -> "Đôi"
}

@Composable
private fun ScenarioCircleButton(
    label: String,
    textBadge: String?,
    icon: ImageVector?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val p = LocalCuktechPalette.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(
                    if (selected) {
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF0EA5E9), CuktechColors.AppleBlue)
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(p.subtleSurface, p.inactiveTileBg)
                        )
                    }
                )
                .then(
                    if (!selected) Modifier.border(1.dp, p.cardBorder, CircleShape) else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            if (textBadge != null) {
                Text(
                    text = textBadge,
                    color = if (selected) Color.White else p.muted,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) Color.White else p.muted,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Text(
            text = label,
            color = if (selected) CuktechColors.AppleBlue else p.muted,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun QuickNavRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val p = LocalCuktechPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = p.ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = p.muted,
                fontSize = 12.sp
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = p.muted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun PortSummaryItem(
    label: String,
    dotColor: Color,
    telemetry: PortTelemetry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalCuktechPalette.current
    val active = telemetry.power > 0.05
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 5.dp)
                .size(11.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(dotColor)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = label,
                    color = p.ink,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (active) String.format(Locale.US, "%.1f W", telemetry.power) else "-- W",
                    color = if (active) p.ink else p.muted,
                    fontSize = 14.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                )
            }
            if (active) {
                Text(
                    text = telemetry.protocol.ifBlank { String.format(Locale.US, "%.0fV", telemetry.voltage) },
                    color = p.muted,
                    fontSize = 12.sp
                )
            }
        }
    }
}

private fun chartCeiling(maxValue: Double): Double = when {
    maxValue <= 25.0 -> 30.0
    maxValue <= 55.0 -> 60.0
    maxValue <= 95.0 -> 100.0
    else -> ceil(maxValue / 20.0) * 20.0
}

@Composable
private fun TotalPowerAreaChart(
    samples: List<PowerSample>,
    fallbackWatts: Double
) {
    val p = LocalCuktechPalette.current
    val points = remember(samples, fallbackWatts) {
        if (samples.size >= 2) {
            samples.map { it.totalW }
        } else {
            val v = samples.lastOrNull()?.totalW ?: fallbackWatts
            listOf(v, v)
        }
    }
    val ceiling = chartCeiling(points.maxOrNull() ?: 0.0)
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val startLabel = remember(samples) {
        val ts = samples.firstOrNull()?.timestampMs ?: (System.currentTimeMillis() - 60_000L)
        timeFmt.format(Date(ts))
    }
    val endLabel = remember(samples) {
        val ts = samples.lastOrNull()?.timestampMs ?: System.currentTimeMillis()
        timeFmt.format(Date(ts))
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(106.dp)
            ) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                val gridColor = Color(0x3364748B)
                // Top & bottom dashed guidelines
                drawLine(gridColor, Offset(0f, 6f), Offset(size.width, 6f), strokeWidth = 2f, pathEffect = dash)
                drawLine(gridColor, Offset(0f, size.height - 4f), Offset(size.width, size.height - 4f), strokeWidth = 2f, pathEffect = dash)

                val plotTop = 8f
                val plotBottom = size.height - 4f
                val plotH = (plotBottom - plotTop).coerceAtLeast(1f)
                val stepX = size.width / max(1, points.size - 1)

                val linePath = Path()
                val fillPath = Path()
                points.forEachIndexed { idx, w ->
                    val x = idx * stepX
                    val ratio = (w / ceiling).coerceIn(0.0, 1.0).toFloat()
                    val y = plotBottom - ratio * plotH
                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, plotBottom)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                    if (idx == points.lastIndex) {
                        fillPath.lineTo(x, plotBottom)
                        fillPath.close()
                    }
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0x400EA5E9), Color(0x050EA5E9)),
                        startY = plotTop,
                        endY = plotBottom
                    )
                )
                drawPath(
                    path = linePath,
                    color = Color(0xFF0EA5E9),
                    style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                modifier = Modifier.height(106.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = ceiling.toInt().toString(),
                    color = p.muted,
                    fontSize = 11.sp
                )
                Text(
                    text = "0",
                    color = p.muted,
                    fontSize = 11.sp
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 26.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = startLabel, color = p.muted, fontSize = 11.sp)
            Text(text = endLabel, color = p.muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun MultiPortPowerChart(
    samples: List<PowerSample>,
    state: ChargerSnapshot
) {
    val p = LocalCuktechPalette.current
    val effectiveSamples = remember(samples, state) {
        if (samples.size >= 2) {
            samples
        } else {
            val s = samples.lastOrNull() ?: PowerSample(
                timestampMs = System.currentTimeMillis(),
                totalW = state.totalWatts,
                c1W = state.ports[PortId.C1]?.power ?: 0.0,
                c2W = state.ports[PortId.C2]?.power ?: 0.0,
                c3W = state.ports[PortId.C3]?.power ?: 0.0,
                a1W = state.ports[PortId.A1]?.power ?: 0.0
            )
            listOf(s, s)
        }
    }
    val maxPortW = effectiveSamples.maxOf { max(max(it.c1W, it.c2W), max(it.c3W, it.a1W)) }
    val ceiling = chartCeiling(maxPortW)

    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val startLabel = timeFmt.format(Date(effectiveSamples.first().timestampMs))
    val endLabel = timeFmt.format(Date(effectiveSamples.last().timestampMs))

    val series = listOf(
        PortC1Color to effectiveSamples.map { it.c1W },
        PortC2Color to effectiveSamples.map { it.c2W },
        PortC3Color to effectiveSamples.map { it.c3W },
        PortA1Color to effectiveSamples.map { it.a1W }
    )

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(100.dp)
            ) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                val gridColor = Color(0x3364748B)
                drawLine(gridColor, Offset(0f, 6f), Offset(size.width, 6f), strokeWidth = 2f, pathEffect = dash)
                drawLine(gridColor, Offset(0f, size.height - 4f), Offset(size.width, size.height - 4f), strokeWidth = 2f, pathEffect = dash)

                val plotTop = 8f
                val plotBottom = size.height - 4f
                val plotH = (plotBottom - plotTop).coerceAtLeast(1f)
                val stepX = size.width / max(1, effectiveSamples.size - 1)

                series.forEach { (color, values) ->
                    if (values.any { it > 0.05 }) {
                        val linePath = Path()
                        val fillPath = Path()
                        values.forEachIndexed { idx, w ->
                            val x = idx * stepX
                            val ratio = (w / ceiling).coerceIn(0.0, 1.0).toFloat()
                            val y = plotBottom - ratio * plotH
                            if (idx == 0) {
                                linePath.moveTo(x, y)
                                fillPath.moveTo(x, plotBottom)
                                fillPath.lineTo(x, y)
                            } else {
                                linePath.lineTo(x, y)
                                fillPath.lineTo(x, y)
                            }
                            if (idx == values.lastIndex) {
                                fillPath.lineTo(x, plotBottom)
                                fillPath.close()
                            }
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(color.copy(alpha = 0.28f), color.copy(alpha = 0.02f)),
                                startY = plotTop,
                                endY = plotBottom
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = color,
                            style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                modifier = Modifier.height(100.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(text = ceiling.toInt().toString(), color = p.muted, fontSize = 11.sp)
                Text(text = "0", color = p.muted, fontSize = 11.sp)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 26.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = startLabel, color = p.muted, fontSize = 11.sp)
            Text(text = endLabel, color = p.muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun PowerDistributionBar(state: ChargerSnapshot) {
    val p = LocalCuktechPalette.current
    val entries = listOf(
        Triple("C1", PortC1Color, state.ports[PortId.C1]?.power ?: 0.0),
        Triple("C2", PortC2Color, state.ports[PortId.C2]?.power ?: 0.0),
        Triple("C3", PortC3Color, state.ports[PortId.C3]?.power ?: 0.0),
        Triple("A", PortA1Color, state.ports[PortId.A1]?.power ?: 0.0)
    )
    val sum = entries.sumOf { it.third }
    val activeEntries = entries.filter { it.third > 0.05 }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Slanted segmented distribution bar matching Mi Home
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50))
        ) {
            if (sum <= 0.05 || activeEntries.isEmpty()) {
                drawRect(color = Color(0x2664748B))
            } else {
                val slant = 8f
                val gapPx = 6f
                var cursor = 0f
                activeEntries.forEachIndexed { idx, (_, color, watts) ->
                    val segW = (watts / sum).toFloat() * size.width
                    val leftTop = if (idx == 0) 0f else cursor + slant / 2f + gapPx / 2f
                    val leftBot = if (idx == 0) 0f else cursor - slant / 2f + gapPx / 2f
                    val rightTop = if (idx == activeEntries.lastIndex) size.width else cursor + segW + slant / 2f - gapPx / 2f
                    val rightBot = if (idx == activeEntries.lastIndex) size.width else cursor + segW - slant / 2f - gapPx / 2f

                    val p = Path().apply {
                        moveTo(leftTop, 0f)
                        lineTo(rightTop, 0f)
                        lineTo(rightBot, size.height)
                        lineTo(leftBot, size.height)
                        close()
                    }
                    drawPath(path = p, color = color)
                    cursor += segW
                }
            }
        }

        // Percentage labels row: C1 62%   C2 38%   C3 --   A --
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            entries.forEach { (label, _, watts) ->
                val pctText = if (sum > 0.05 && watts > 0.05) {
                    "${((watts / sum) * 100).toInt()}%"
                } else {
                    "--"
                }
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = label,
                        color = p.ink,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = pctText,
                        color = p.muted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
