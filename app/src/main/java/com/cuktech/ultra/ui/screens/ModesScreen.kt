package com.cuktech.ultra.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cuktech.ultra.ble.BleConnectionStatus
import com.cuktech.ultra.ble.ChargerSnapshot
import com.cuktech.ultra.protocol.CuktechProtocol.SceneMode
import com.cuktech.ultra.protocol.CuktechProtocol.ScreenTimeout
import com.cuktech.ultra.ui.components.AppleSwitch
import com.cuktech.ultra.ui.components.Cuktech10UltraLiveDisplay
import com.cuktech.ultra.ui.components.GlassCard
import com.cuktech.ultra.ui.components.GlassPillBadge
import com.cuktech.ultra.ui.components.StickyFadeHeaderScaffold
import com.cuktech.ultra.ui.theme.CuktechColors
import com.cuktech.ultra.ui.theme.LocalCuktechPalette

@Composable
fun ModesScreen(
    state: ChargerSnapshot,
    onSelectMode: (SceneMode) -> Unit,
    onOpenModeDetails: () -> Unit,
    onSelectTimeout: (ScreenTimeout) -> Unit,
    onSelectLanguageCn: (Boolean) -> Unit,
    onToggleIdleScreenOff: (Boolean) -> Unit,
    onToggleScreenOrientLock: (Boolean) -> Unit
) {
    val p = LocalCuktechPalette.current
    var langMenuExpanded by remember { mutableStateOf(false) }

    StickyFadeHeaderScaffold(
        header = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Chế độ & Màn hình",
                    color = p.ink,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tùy chỉnh phân bổ công suất & cài đặt TFT 1.57\"",
                    color = p.muted,
                    fontSize = 12.5.sp
                )
            }
        }
    ) {
        // 2. Power Allocation Mode Grid (2x2)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Chế độ phân bổ công suất",
                            color = p.ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = p.softBlueSurface,
                            onClick = onOpenModeDetails
                        ) {
                            Text(
                                text = "Chi tiết",
                                color = CuktechColors.AppleBlue,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ModeTile(
                            mode = SceneMode.AI,
                            displayTitle = "Chế độ AI",
                            displaySubtitle = "Tự động tối ưu linh hoạt",
                            icon = Icons.Rounded.AutoAwesome,
                            selected = state.sceneMode == SceneMode.AI,
                            onClick = { onSelectMode(SceneMode.AI) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        ModeTile(
                            mode = SceneMode.DIGITAL_ECO,
                            displayTitle = "Kết hợp",
                            displaySubtitle = "C1 70W + nhiều thiết bị",
                            icon = Icons.Rounded.DevicesOther,
                            selected = state.sceneMode == SceneMode.DIGITAL_ECO,
                            onClick = { onSelectMode(SceneMode.DIGITAL_ECO) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ModeTile(
                            mode = SceneMode.SINGLE_PORT,
                            displayTitle = "Một Laptop",
                            displaySubtitle = "Ưu tiên 100W cho laptop",
                            icon = Icons.Rounded.Bolt,
                            selected = state.sceneMode == SceneMode.SINGLE_PORT,
                            onClick = { onSelectMode(SceneMode.SINGLE_PORT) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        ModeTile(
                            mode = SceneMode.BALANCED,
                            displayTitle = "Hai Laptop",
                            displaySubtitle = "Cân bằng 60W + 60W",
                            icon = Icons.Rounded.Balance,
                            selected = state.sceneMode == SceneMode.BALANCED,
                            onClick = { onSelectMode(SceneMode.BALANCED) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }

        // 3. Display Settings Card (PIID 6, 13, 19, 20)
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
                        Text(
                            text = "Cài đặt màn hình TFT 1.57\"",
                            color = p.ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        GlassPillBadge(
                            text = if (state.status == BleConnectionStatus.CONNECTED) "Live" else "Chờ BLE",
                            accentColor = if (state.status == BleConnectionStatus.CONNECTED) CuktechColors.EmeraldActive else CuktechColors.MutedSteel,
                            dotColor = if (state.status == BleConnectionStatus.CONNECTED) CuktechColors.EmeraldActive else CuktechColors.MutedSteel
                        )
                    }

                    Cuktech10UltraLiveDisplay(
                        state = state,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Mẹo: Nhấn giữ nút cảm ứng trên củ sạc 2 giây để xoay hướng màn hình (khi tắt Khóa xoay).",
                        color = p.muted,
                        fontSize = 11.sp
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Thời gian tắt màn hình",
                            color = p.ink,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ScreenTimeout.entries) { option ->
                                val selected = state.screenTimeout == option
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) CuktechColors.AppleBlue else p.subtleSurface,
                                    onClick = { onSelectTimeout(option) }
                                ) {
                                    Text(
                                        text = option.label,
                                        color = if (selected) Color.White else p.ink,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Language Dropdown Menu
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ngôn ngữ hiển thị",
                            color = p.ink,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Box {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = p.subtleSurface,
                                border = BorderStroke(1.dp, CuktechColors.AppleBlue.copy(alpha = 0.28f)),
                                onClick = { langMenuExpanded = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (state.languageCn) "Tiếng Trung (中文)" else "Tiếng Anh (EN)",
                                        color = CuktechColors.AppleBlue,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Chọn ngôn ngữ",
                                        tint = CuktechColors.AppleBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = langMenuExpanded,
                                onDismissRequest = { langMenuExpanded = false },
                                modifier = Modifier.background(p.sheetBg)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Tiếng Anh (English)", color = p.ink, fontWeight = FontWeight.Medium) },
                                    trailingIcon = {
                                        if (!state.languageCn) {
                                            Icon(Icons.Rounded.Check, null, tint = CuktechColors.AppleBlue)
                                        }
                                    },
                                    onClick = {
                                        langMenuExpanded = false
                                        onSelectLanguageCn(false)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Tiếng Trung (中文)", color = p.ink, fontWeight = FontWeight.Medium) },
                                    trailingIcon = {
                                        if (state.languageCn) {
                                            Icon(Icons.Rounded.Check, null, tint = CuktechColors.AppleBlue)
                                        }
                                    },
                                    onClick = {
                                        langMenuExpanded = false
                                        onSelectLanguageCn(true)
                                    }
                                )
                            }
                        }
                    }

                    // Screen Orientation Lock (PIID 20)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            Text(
                                text = "Khóa xoay màn hình",
                                color = p.ink,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Cố định hướng hiển thị trên màn hình củ sạc",
                                color = p.muted,
                                fontSize = 12.sp
                            )
                        }
                        AppleSwitch(
                            checked = state.screenOrientLock,
                            onCheckedChange = onToggleScreenOrientLock
                        )
                    }

                    // Idle Screen Off (PIID 19)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            Text(
                                text = "Tự động tắt màn hình khi chờ",
                                color = p.ink,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Tiết kiệm năng lượng khi không có thiết bị sạc",
                                color = p.muted,
                                fontSize = 12.sp
                            )
                        }
                        AppleSwitch(
                            checked = state.idleScreenOff,
                            onCheckedChange = onToggleIdleScreenOff
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeTile(
    mode: SceneMode,
    displayTitle: String,
    displaySubtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalCuktechPalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) p.softBlueSurface else p.subtleSurface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) CuktechColors.AppleBlue else p.cardBorder
        ),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (selected) CuktechColors.AppleBlue else p.cardBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) Color.White else CuktechColors.AppleBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = CuktechColors.AppleBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = displayTitle,
                color = p.ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = displaySubtitle,
                color = p.muted,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
