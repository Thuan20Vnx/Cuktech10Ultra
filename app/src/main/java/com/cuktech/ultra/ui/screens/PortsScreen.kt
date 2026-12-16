package com.cuktech.ultra.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.cuktech.ultra.ble.ChargerSnapshot
import com.cuktech.ultra.data.SavedDeviceConfig
import com.cuktech.ultra.protocol.CuktechProtocol.PortId
import com.cuktech.ultra.protocol.CuktechProtocol.ProtocolSwitches
import com.cuktech.ultra.ui.components.AppleSwitch
import com.cuktech.ultra.ui.components.GlassCard
import com.cuktech.ultra.ui.components.GlassPillBadge
import com.cuktech.ultra.ui.components.StickyFadeHeaderScaffold
import com.cuktech.ultra.ui.theme.CuktechColors
import com.cuktech.ultra.ui.theme.LocalCuktechPalette
import java.util.Locale

@Composable
fun PortsScreen(
    state: ChargerSnapshot,
    savedConfig: SavedDeviceConfig,
    selectedPort: PortId,
    onSelectPort: (PortId) -> Unit,
    onTogglePort: (PortId, Boolean) -> Unit,
    onSetPortTimer: (PortId, Int) -> Unit,
    onSetWhLimit: (PortId, Boolean, Float) -> Unit,
    onUpdateProtocols: (ProtocolSwitches) -> Unit,
    onToggleUsbATrickle: (Boolean) -> Unit,
    onToggleFullChargeCutoff: (Boolean) -> Unit
) {
    val p = LocalCuktechPalette.current
    val telemetry = state.ports[selectedPort]!!
    val portEnabled = state.portEnabled[selectedPort] ?: true
    val timerMin = state.portTimersMin[selectedPort] ?: 0
    val whValue = savedConfig.whLimitValues[selectedPort] ?: 45f
    val whEnabled = savedConfig.whLimitEnabled[selectedPort] ?: false
    val history = state.powerHistory[selectedPort].orEmpty()

    var showCustomTimerDialog by remember { mutableStateOf(false) }

    StickyFadeHeaderScaffold(
        header = {
            Text(
                text = "Cổng sạc & Hẹn giờ",
                color = p.ink,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }
    ) {
        // 1. Swipeable Segmented Port Selector (drag like LiquidGlassBottomBar or tap)
        item {
            SwipeablePortSegmentedBar(
                selectedPort = selectedPort,
                onSelectPort = onSelectPort
            )
        }

        // 2. Live Power Waveform Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = "CÔNG SUẤT THỰC (CỔNG ${selectedPort.label})",
                                color = p.muted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = String.format(Locale.US, "%.1f W", telemetry.power),
                                color = p.ink,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        GlassPillBadge(
                            text = telemetry.protocol,
                            accentColor = CuktechColors.AppleBlue,
                            dotColor = if (telemetry.active) CuktechColors.AppleBlue else CuktechColors.MutedSteel
                        )
                    }

                    PowerWaveformCanvas(
                        points = history,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelemetryCell(
                            label = "Điện áp",
                            value = String.format(Locale.US, "%.2f V", telemetry.voltage),
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryCell(
                            label = "Dòng điện",
                            value = String.format(Locale.US, "%.2f A", telemetry.current),
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryCell(
                            label = "Năng lượng",
                            value = String.format(Locale.US, "%.1f Wh", state.portEnergyWh[selectedPort] ?: 0.0),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 3. Power, Timer & Wh Cutoff Controls
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CuktechColors.AppleBlue.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PowerSettingsNew,
                                    contentDescription = null,
                                    tint = CuktechColors.AppleBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Nguồn cổng ${selectedPort.label}",
                                    color = p.ink,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (portEnabled) "Đang bật cấp nguồn" else "Cổng đang ngắt",
                                    color = p.muted,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        AppleSwitch(
                            checked = portEnabled,
                            onCheckedChange = { onTogglePort(selectedPort, it) }
                        )
                    }

                    // Countdown timer
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = CuktechColors.AmberCaution,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Hẹn giờ tắt tự động",
                                    color = p.ink,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            GlassPillBadge(
                                text = if (timerMin > 0) "Còn ${timerMin / 60}g ${timerMin % 60}p" else "Chưa đặt",
                                accentColor = if (timerMin > 0) CuktechColors.AmberCaution else CuktechColors.MutedSteel
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val presets = listOf(0 to "Tắt", 30 to "30p", 60 to "1g", 120 to "2g")
                            presets.forEach { (mins, label) ->
                                val selected = timerMin == mins
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) CuktechColors.AppleBlue else p.subtleSurface,
                                    onClick = { onSetPortTimer(selectedPort, mins) }
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (selected) Color.White else p.ink,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1.2f),
                                shape = RoundedCornerShape(50),
                                color = p.subtleSurface,
                                onClick = { showCustomTimerDialog = true }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Tùy chỉnh",
                                        color = CuktechColors.AppleBlue,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    // Energy cutoff Wh slider
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Giới hạn năng lượng (Wh)",
                                    color = p.ink,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Tự động ngắt khi đạt ngưỡng",
                                    color = p.muted,
                                    fontSize = 12.sp
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "${whValue.toInt()} Wh",
                                    color = CuktechColors.AppleBlue,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                AppleSwitch(
                                    checked = whEnabled,
                                    onCheckedChange = { onSetWhLimit(selectedPort, it, whValue) }
                                )
                            }
                        }
                        Slider(
                            value = whValue,
                            onValueChange = { onSetWhLimit(selectedPort, whEnabled, it) },
                            valueRange = 5f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = CuktechColors.AppleBlue,
                                activeTrackColor = CuktechColors.AppleBlue,
                                inactiveTrackColor = p.inactiveTrack
                            )
                        )
                    }
                }
            }
        }

        // 4. Protocol & Protection Settings (PIID 21, PIID 15)
        item {
            val ps = state.protocolSwitches
            val ufcsEnabled = when (selectedPort) {
                PortId.C1 -> ps.c1Ufcs
                PortId.C2 -> ps.c2Ufcs
                PortId.C3 -> ps.c3Ufcs
                PortId.A1 -> ps.aUfcs
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Giao thức & Bảo vệ",
                        color = p.ink,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    ProtocolSwitchRow(
                        title = "Giao thức UFCS",
                        subtitle = "Sạc nhanh tương thích Huawei, OPPO, vivo",
                        checked = ufcsEnabled,
                        onCheckedChange = { on ->
                            val updated = when (selectedPort) {
                                PortId.C1 -> ps.copy(c1Ufcs = on)
                                PortId.C2 -> ps.copy(c2Ufcs = on)
                                PortId.C3 -> ps.copy(c3Ufcs = on)
                                PortId.A1 -> ps.copy(aUfcs = on)
                            }
                            onUpdateProtocols(updated)
                        }
                    )

                    if (selectedPort == PortId.C1 || selectedPort == PortId.C2) {
                        val ppsOn = if (selectedPort == PortId.C1) ps.c1Pps else ps.c2Pps
                        ProtocolSwitchRow(
                            title = "Giao thức PPS 2.0",
                            subtitle = "Điều chỉnh điện áp tuyến tính cho Xiaomi / Samsung",
                            checked = ppsOn,
                            onCheckedChange = { on ->
                                val updated = if (selectedPort == PortId.C1) ps.copy(c1Pps = on) else ps.copy(c2Pps = on)
                                onUpdateProtocols(updated)
                            }
                        )
                    } else {
                        val scpOn = if (selectedPort == PortId.C3) ps.c3Scp else ps.aScp
                        ProtocolSwitchRow(
                            title = "Giao thức SCP",
                            subtitle = "Hỗ trợ sạc nhanh Huawei SCP cho cổng ${selectedPort.label}",
                            checked = scpOn,
                            onCheckedChange = { on ->
                                val updated = if (selectedPort == PortId.C3) ps.copy(c3Scp = on) else ps.copy(aScp = on)
                                onUpdateProtocols(updated)
                            }
                        )
                    }

                    ProtocolSwitchRow(
                        title = "Chế độ sạc nhỏ giọt (USB-A)",
                        subtitle = "Tự động tối ưu cho tai nghe, đồng hồ",
                        checked = state.usbATrickle,
                        onCheckedChange = onToggleUsbATrickle
                    )

                    ProtocolSwitchRow(
                        title = "Ngắt khi sạc đầy",
                        subtitle = "Tự tắt cổng khi công suất < 1W trong 10 phút",
                        checked = savedConfig.fullChargeCutoffEnabled,
                        onCheckedChange = onToggleFullChargeCutoff
                    )
                }
            }
        }
    }

    if (showCustomTimerDialog) {
        var inputMin by remember { mutableStateOf(if (timerMin > 0) timerMin.toString() else "45") }
        AlertDialog(
            onDismissRequest = { showCustomTimerDialog = false },
            containerColor = p.sheetBg,
            title = { Text("Hẹn giờ tắt cổng ${selectedPort.label}", color = p.ink, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = inputMin,
                    onValueChange = { inputMin = it.filter(Char::isDigit) },
                    label = { Text("Số phút (0 – 1440)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val mins = (inputMin.toIntOrNull() ?: 0).coerceIn(0, 1440)
                    onSetPortTimer(selectedPort, mins)
                    showCustomTimerDialog = false
                }) {
                    Text("Lưu")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomTimerDialog = false }) {
                    Text("Hủy")
                }
            }
        )
    }
}

@Composable
private fun SwipeablePortSegmentedBar(
    selectedPort: PortId,
    onSelectPort: (PortId) -> Unit
) {
    val p = LocalCuktechPalette.current
    val view = LocalView.current
    val ports = remember { PortId.entries }
    val selectedIndex = ports.indexOf(selectedPort).coerceAtLeast(0)

    val latestSelectedPort by rememberUpdatedState(selectedPort)
    val latestOnSelectPort by rememberUpdatedState(onSelectPort)

    var isDragging by remember { mutableStateOf(false) }
    var dragIndexFloat by remember { mutableFloatStateOf(selectedIndex.toFloat()) }

    fun triggerHaptic() {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    val pillScale by animateFloatAsState(
        targetValue = if (isDragging) 1.03f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
        label = "portPillScale"
    )

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 50.dp
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(4.dp)
        ) {
            val count = ports.size.coerceAtLeast(1)
            val slotWidth = maxWidth / count
            val slotPx = with(LocalDensity.current) { slotWidth.toPx().coerceAtLeast(1f) }
            val targetOffset = if (isDragging) {
                slotWidth * dragIndexFloat.coerceIn(0f, (count - 1).toFloat())
            } else {
                slotWidth * selectedIndex
            }
            val indicatorOffset by animateDpAsState(
                targetValue = targetOffset,
                animationSpec = if (isDragging) {
                    spring(dampingRatio = 1f, stiffness = Spring.StiffnessHigh)
                } else {
                    spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                },
                label = "portIndicatorOffset"
            )

            // Sliding active pill
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = pillScale
                        scaleY = pillScale
                    }
                    .clip(RoundedCornerShape(50))
                    .background(CuktechColors.AppleBlue)
            )

            // Interactive labels + horizontal drag gesture
            val activeIndex = if (isDragging) {
                dragIndexFloat.roundToInt().coerceIn(0, count - 1)
            } else {
                selectedIndex
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(count) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                val idxFloat = (offset.x / slotPx - 0.5f).coerceIn(0f, (count - 1).toFloat())
                                dragIndexFloat = idxFloat
                                val idx = idxFloat.roundToInt().coerceIn(0, count - 1)
                                if (ports[idx] != latestSelectedPort) {
                                    triggerHaptic()
                                    latestOnSelectPort(ports[idx])
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                val prevIdx = dragIndexFloat.roundToInt().coerceIn(0, count - 1)
                                dragIndexFloat = (dragIndexFloat + dragAmount / slotPx)
                                    .coerceIn(0f, (count - 1).toFloat())
                                val nextIdx = dragIndexFloat.roundToInt().coerceIn(0, count - 1)
                                if (nextIdx != prevIdx) {
                                    triggerHaptic()
                                    latestOnSelectPort(ports[nextIdx])
                                }
                            },
                            onDragEnd = {
                                val snapped = dragIndexFloat.roundToInt().coerceIn(0, count - 1)
                                isDragging = false
                                triggerHaptic()
                                latestOnSelectPort(ports[snapped])
                            },
                            onDragCancel = {
                                isDragging = false
                            }
                        )
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                ports.forEachIndexed { idx, port ->
                    val isSel = idx == activeIndex
                    val textColor by animateColorAsState(
                        targetValue = if (isSel) Color.White else p.muted,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "portLabelColor"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (port != selectedPort) {
                                    triggerHaptic()
                                    onSelectPort(port)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = port.label,
                            color = textColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PowerWaveformCanvas(
    points: List<Float>,
    modifier: Modifier = Modifier
) {
    val samples = if (points.size >= 2) points else listOf(0f, 0f)
    val maxVal = (samples.maxOrNull() ?: 10f).coerceAtLeast(10f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stepX = w / (samples.size - 1).coerceAtLeast(1)

        val linePath = Path()
        val fillPath = Path()

        samples.forEachIndexed { idx, value ->
            val x = idx * stepX
            val y = h - ((value / maxVal).coerceIn(0f, 1f) * (h * 0.85f)) - h * 0.05f
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, h)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(w, h)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0x44007AFF), Color(0x00007AFF))
            )
        )
        drawPath(
            path = linePath,
            color = CuktechColors.AppleBlue,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        val lastY = h - ((samples.last() / maxVal).coerceIn(0f, 1f) * (h * 0.85f)) - h * 0.05f
        drawCircle(
            color = Color.White,
            radius = 5.dp.toPx(),
            center = Offset(w, lastY)
        )
        drawCircle(
            color = CuktechColors.AppleBlue,
            radius = 3.5.dp.toPx(),
            center = Offset(w, lastY)
        )
    }
}

@Composable
private fun TelemetryCell(label: String, value: String, modifier: Modifier = Modifier) {
    val p = LocalCuktechPalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = p.subtleSurface
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, color = p.muted, fontSize = 11.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = value, color = p.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ProtocolSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val p = LocalCuktechPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                color = p.ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = p.muted,
                fontSize = 12.sp
            )
        }
        AppleSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
