package com.cuktech.ultra.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cuktech.ultra.ble.BleLogCategory
import com.cuktech.ultra.ble.BleLogEntry
import com.cuktech.ultra.ble.ChargerSnapshot
import com.cuktech.ultra.ui.components.GlassCard
import com.cuktech.ultra.ui.components.GlassPillBadge
import com.cuktech.ultra.ui.theme.CuktechColors
import com.cuktech.ultra.ui.theme.LocalCuktechPalette

private enum class LogFilter(val label: String) {
    ALL("Tất cả"),
    RX("RX (Nhận)"),
    TX("TX (Gửi)"),
    AUTH("Auth")
}

@Composable
fun BleLogScreen(
    state: ChargerSnapshot,
    logs: List<BleLogEntry>,
    onBack: () -> Unit,
    onTogglePause: (Boolean) -> Unit,
    onClearLogs: () -> Unit
) {
    val p = LocalCuktechPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var filter by remember { mutableStateOf(LogFilter.ALL) }
    var autoScroll by remember { mutableStateOf(true) }
    var paused by remember { mutableStateOf(false) }

    val filtered = remember(logs, filter) {
        when (filter) {
            LogFilter.ALL -> logs
            LogFilter.RX -> logs.filter { it.category == BleLogCategory.RX }
            LogFilter.TX -> logs.filter { it.category == BleLogCategory.TX }
            LogFilter.AUTH -> logs.filter { it.category == BleLogCategory.AUTH }
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(filtered.size, autoScroll) {
        if (autoScroll && filtered.isNotEmpty()) {
            listState.animateScrollToItem(filtered.size - 1)
        }
    }

    val exportText = remember(filtered) {
        filtered.joinToString("\n") { "[${it.timestamp}] ${it.category.name}: ${it.message}" }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Quay lại",
                            tint = p.ink
                        )
                    }
                    Column {
                        Text(
                            text = "Nhật ký gói tin BLE",
                            color = p.ink,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${state.deviceName} (${state.deviceModel})",
                            color = p.muted,
                            fontSize = 12.sp
                        )
                    }
                }
                Row {
                    IconButton(onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Cuktech 10 Ultra BLE Log")
                            putExtra(Intent.EXTRA_TEXT, exportText.ifBlank { "(Trống)" })
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Chia sẻ nhật ký BLE"))
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Chia sẻ", tint = CuktechColors.AppleBlue)
                    }
                    IconButton(onClick = onClearLogs) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Xóa", tint = CuktechColors.CoralAlert)
                    }
                }
            }

            // 2. Summary Strip
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassPillBadge(text = "MTU: ${state.mtu}B", accentColor = p.ink)
                    GlassPillBadge(text = "RSSI: ${state.rssi} dBm", accentColor = p.muted)
                    GlassPillBadge(
                        text = "Gói tin: ${state.packetCount}",
                        accentColor = CuktechColors.AppleBlue,
                        dotColor = CuktechColors.AppleBlue
                    )
                }
            }

            // 3. Scrollable Filter Bar + Auto-scroll toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LogFilter.entries.forEach { item ->
                    val sel = filter == item
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (sel) CuktechColors.AppleBlue else p.cardBg,
                        border = if (sel) null else BorderStroke(1.dp, p.cardBorder),
                        onClick = { filter = item }
                    ) {
                        Text(
                            text = item.label,
                            color = if (sel) Color.White else p.ink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (autoScroll) p.softBlueSurface else p.cardBg,
                    border = BorderStroke(
                        1.dp,
                        if (autoScroll) CuktechColors.AppleBlue else p.cardBorder
                    ),
                    onClick = { autoScroll = !autoScroll }
                ) {
                    Text(
                        text = if (autoScroll) "Tự cuộn: Bật" else "Tự cuộn: Tắt",
                        color = CuktechColors.AppleBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // 4. GATT Packet Stream Card
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(bottom = 96.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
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
                                imageVector = Icons.Rounded.Terminal,
                                contentDescription = null,
                                tint = CuktechColors.AppleBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "GATT Packet Stream",
                                color = p.ink,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        GlassPillBadge(
                            text = if (paused) "Đã tạm dừng" else "Đang thu thập",
                            accentColor = if (paused) CuktechColors.AmberCaution else CuktechColors.AppleBlue
                        )
                    }

                    if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Chưa có gói tin BLE nào. Kết nối củ sạc để bắt đầu theo dõi.",
                                color = p.muted,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize().padding(top = 10.dp),
                            contentPadding = PaddingValues(bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filtered, key = { it.id }) { entry ->
                                val badgeColor = when (entry.category) {
                                    BleLogCategory.AUTH -> Color(0xFF7C3AED)
                                    BleLogCategory.TX -> CuktechColors.AppleBlue
                                    BleLogCategory.RX -> CuktechColors.EmeraldActive
                                }
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = p.subtleSurface
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "[${entry.timestamp}]",
                                                color = p.muted,
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace
                                            )
                                            GlassPillBadge(text = entry.category.name, accentColor = badgeColor)
                                        }
                                        Text(
                                            text = entry.message,
                                            color = p.ink,
                                            fontSize = 12.sp,
                                            fontFamily = FontFamily.Monospace,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Floating Liquid Glass Bottom Action Bar
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(20.dp, RoundedCornerShape(50), ambientColor = Color(0x28007AFF)),
                shape = RoundedCornerShape(50),
                color = p.dockTop,
                border = BorderStroke(1.dp, p.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                paused = !paused
                                onTogglePause(paused)
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = null,
                            tint = p.ink,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (paused) "Tiếp tục" else "Tạm dừng",
                            color = p.ink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { clipboard.setText(AnnotatedString(exportText)) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            tint = p.ink,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Sao chép",
                            color = p.ink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CuktechColors.AppleBlue,
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "cuktech_ble_log.txt")
                                putExtra(Intent.EXTRA_TEXT, exportText.ifBlank { "(Trống)" })
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Xuất nhật ký BLE"))
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Xuất .txt",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
