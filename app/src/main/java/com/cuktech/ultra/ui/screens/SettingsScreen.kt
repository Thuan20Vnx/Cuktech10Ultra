package com.cuktech.ultra.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.cuktech.ultra.OtaUiState
import com.cuktech.ultra.ble.BleConnectionStatus
import com.cuktech.ultra.ble.ChargerSnapshot
import com.cuktech.ultra.ble.ScannedBleDevice
import com.cuktech.ultra.data.AppThemeMode
import com.cuktech.ultra.data.BackgroundPreset
import com.cuktech.ultra.data.ChargerProfile
import com.cuktech.ultra.data.SavedDeviceConfig
import com.cuktech.ultra.network.OtaUpdateManager
import com.cuktech.ultra.ui.components.AppleSwitch
import com.cuktech.ultra.ui.components.GlassCard
import com.cuktech.ultra.ui.components.GlassPillBadge
import com.cuktech.ultra.ui.components.StickyFadeHeaderScaffold
import com.cuktech.ultra.ui.theme.CuktechColors
import com.cuktech.ultra.ui.theme.LocalCuktechPalette
import com.cuktech.ultra.widget.CuktechBarWidgetProvider
import com.cuktech.ultra.widget.CuktechCompactWidgetProvider
import com.cuktech.ultra.widget.CuktechLiquidGlassWidgetProvider
import com.cuktech.ultra.widget.CuktechWidgetHub
import org.json.JSONObject
import java.util.Locale

@Composable
fun SettingsScreen(
    state: ChargerSnapshot,
    savedConfig: SavedDeviceConfig,
    scannedDevices: List<ScannedBleDevice>,
    otaState: OtaUiState,
    onScanBle: () -> Unit,
    onConnectMac: (String?) -> Unit,
    onDisconnectBle: () -> Unit,
    onOpenQrLogin: () -> Unit,
    onLogoutMiAccount: () -> Unit,
    onSwitchCharger: (mac: String) -> Unit,
    onAddOrUpdateCharger: (name: String, mac: String, tokenHex: String, bleKeyHex: String, server: String, did: String) -> Unit,
    onEditCharger: (oldMac: String, name: String, mac: String, tokenHex: String, bleKeyHex: String, server: String) -> Unit,
    onRemoveCharger: (mac: String) -> Unit,
    onClearAllChargers: () -> Unit,
    onToggleAutoConnect: (Boolean) -> Unit,
    onToggleKeepBackground: (Boolean) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectBackgroundPreset: (BackgroundPreset) -> Unit,
    onCycleRefreshInterval: () -> Unit,
    onOpenDebugLog: () -> Unit,
    onSaveOtaConfig: (source: String, autoCheck: Boolean) -> Unit,
    onCheckOtaUpdate: (source: String) -> Unit,
    onDownloadInstallOta: () -> Unit
) {
    val p = LocalCuktechPalette.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showKeys by remember { mutableStateOf(false) }
    var showAdvanced by remember { mutableStateOf(false) }
    var showScanDialog by remember { mutableStateOf(false) }
    var showAddDeviceDialog by remember { mutableStateOf(false) }
    var editTargetCharger by remember { mutableStateOf<ChargerProfile?>(null) }
    var deleteTargetCharger by remember { mutableStateOf<ChargerProfile?>(null) }
    var showConfirmClearAll by remember { mutableStateOf(false) }

    // Collapsible sections — all collapsed by default for a clean Settings page
    var showAppearanceSection by remember { mutableStateOf(false) }
    var showWidgetSection by remember { mutableStateOf(false) }
    var showSystemSection by remember { mutableStateOf(false) }
    var showOtaSection by remember { mutableStateOf(false) }

    val appVersion = remember { OtaUpdateManager.getCurrentVersion(context) }

    val pm = remember { context.getSystemService(Context.POWER_SERVICE) as PowerManager }
    var isBatteryIgnored by remember { mutableStateOf(pm.isIgnoringBatteryOptimizations(context.packageName)) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isBatteryIgnored = pm.isIgnoringBatteryOptimizations(context.packageName)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val isConnected = state.status == BleConnectionStatus.CONNECTED
    val isBleActive = state.status != BleConnectionStatus.DISCONNECTED

    fun copyToClipboard(label: String, text: String, toastMessage: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
    }

    StickyFadeHeaderScaffold(
        header = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Cài đặt",
                    color = p.ink,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = CircleShape,
                    color = p.cardBg,
                    border = BorderStroke(1.dp, p.cardBorder),
                    onClick = {
                        onScanBle()
                        showScanDialog = true
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Quét lại BLE",
                        tint = CuktechColors.AppleBlue,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(20.dp)
                    )
                }
            }
        }
    ) {
        // Card 1: Multi-Charger Manager & Xiaomi Account (Lumias-style unified card)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header row: Title + BLE status & quick switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    savedConfig.chargers.size > 1 -> "Danh sách củ sạc (${savedConfig.chargers.size})"
                                    savedConfig.isConfigured -> savedConfig.deviceName
                                    else -> "Chưa kết nối củ sạc"
                                },
                                color = p.ink,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    !savedConfig.isConfigured -> "Quét QR tài khoản Mi hoặc thêm củ sạc mới"
                                    isConnected -> "Đang kết nối BLE • ${state.rssi} dBm"
                                    isBleActive -> state.statusMessage
                                    else -> "Đã tắt kết nối BLE (Mi Home có thể dùng)"
                                },
                                color = if (isConnected) CuktechColors.EmeraldActive else p.muted,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (savedConfig.isConfigured) {
                            AppleSwitch(
                                checked = isBleActive,
                                onCheckedChange = { enable ->
                                    if (enable) onConnectMac(null) else onDisconnectBle()
                                }
                            )
                        } else {
                            GlassPillBadge(
                                text = "BLE Trực tiếp",
                                accentColor = CuktechColors.AppleBlue
                            )
                        }
                    }

                    // Active charger meta info + quick BLE toggle / scan when configured
                    if (savedConfig.isConfigured) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetaInfoChip(
                                label = "MAC đang chọn",
                                value = savedConfig.mac,
                                modifier = Modifier.weight(1.35f)
                            )
                            MetaInfoChip(
                                label = "Firmware",
                                value = state.firmwareVersion,
                                modifier = Modifier.weight(0.95f)
                            )
                        }
                    }

                    // Saved Chargers List (1-tap switch, Edit, Delete — matching Lumias)
                    if (savedConfig.chargers.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            savedConfig.chargers.forEach { charger ->
                                val isCurrent = charger.mac.equals(savedConfig.mac, ignoreCase = true)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isCurrent) p.softBlueSurface else p.subtleSurface)
                                        .border(
                                            1.dp,
                                            if (isCurrent) CuktechColors.AppleBlue.copy(alpha = 0.45f) else Color.Transparent,
                                            RoundedCornerShape(14.dp)
                                        )
                                        .clickable { onSwitchCharger(charger.mac) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append("MAC: ${charger.mac}")
                                                append(if (charger.hasBleAuth) " · Đã có Key" else " · Thiếu Token")
                                            },
                                            color = if (charger.hasBleAuth) p.muted else CuktechColors.AmberCaution,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    // Edit charger button (rename + edit MAC/Token/BLE Key)
                                    Surface(
                                        shape = CircleShape,
                                        color = p.cardBg,
                                        onClick = { editTargetCharger = charger },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.Edit,
                                                contentDescription = "Sửa củ sạc",
                                                tint = CuktechColors.AppleBlue,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }

                                    // Delete charger button
                                    Surface(
                                        shape = CircleShape,
                                        color = p.cardBg,
                                        onClick = { deleteTargetCharger = charger },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Xóa củ sạc",
                                                tint = CuktechColors.CoralAlert,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Primary 2-button action row: Quét QR Mi | Thêm thiết bị (matching Lumias)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onOpenQrLogin,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CuktechColors.AppleBlue),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = if (savedConfig.chargers.isNotEmpty()) "Thêm từ QR Mi" else "Quét QR Mi",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = p.softGreenSurface,
                            border = BorderStroke(1.dp, Color(0x4434C759)),
                            onClick = {
                                onScanBle()
                                showAddDeviceDialog = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AddCircleOutline,
                                    contentDescription = null,
                                    tint = CuktechColors.EmeraldActive,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.size(5.dp))
                                Text(
                                    text = "Thêm củ sạc",
                                    color = p.ink,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Signed-in Mi account compact strip + Logout (matching Lumias)
                    if (savedConfig.isMiSignedIn) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(p.subtleSurface)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tài khoản Mi: ${savedConfig.userId} (${savedConfig.server.uppercase()})",
                                color = p.ink,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        onLogoutMiAccount()
                                        Toast.makeText(context, "Đã đăng xuất tài khoản Mi", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = "Đăng xuất",
                                    tint = CuktechColors.CoralAlert,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Đăng xuất",
                                    color = CuktechColors.CoralAlert,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = p.divider)

                    // Quick BLE action strip when configured
                    if (savedConfig.isConfigured) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = if (isBleActive) {
                                    CuktechColors.CoralAlert.copy(alpha = if (p.isDark) 0.20f else 0.12f)
                                } else {
                                    p.softBlueSurface
                                },
                                onClick = {
                                    if (isBleActive) onDisconnectBle() else onConnectMac(null)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 9.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isBleActive) Icons.Rounded.BluetoothDisabled else Icons.Rounded.Bluetooth,
                                        contentDescription = null,
                                        tint = if (isBleActive) CuktechColors.CoralAlert else CuktechColors.AppleBlue,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (isBleActive) "Ngắt BLE" else "Kết nối BLE",
                                        color = if (isBleActive) CuktechColors.CoralAlert else CuktechColors.AppleBlue,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = p.subtleSurface,
                                onClick = {
                                    onScanBle()
                                    showScanDialog = true
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 9.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BluetoothSearching,
                                        contentDescription = null,
                                        tint = CuktechColors.AppleBlue,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Quét BLE",
                                        color = p.ink,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = p.divider)
                    }

                    // Collapsible Advanced row: BLE Keys, Copy/Paste JSON Config, Clear All (matching Lumias)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showAdvanced = !showAdvanced }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Khóa BLE, Sao chép cấu hình & Nâng cao",
                            color = p.muted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            imageVector = if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = p.muted,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    AnimatedVisibility(visible = showAdvanced) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Khóa BLE được lưu cục bộ trên máy, không cần mở Mi Home hay chuyển vùng.",
                                color = p.muted,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp
                            )

                            // Device Token & BLE Bind Key chips
                            if (savedConfig.isConfigured) {
                                Surface(
                                    shape = RoundedCornerShape(13.dp),
                                    color = p.subtleSurface
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Device Token (12 byte)", color = p.muted, fontSize = 10.5.sp)
                                            Text(
                                                text = when {
                                                    savedConfig.tokenHex.isBlank() -> "Chưa thiết lập"
                                                    showKeys -> savedConfig.tokenHex
                                                    else -> "••••••••••••••••"
                                                },
                                                color = p.ink,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row {
                                            IconButton(
                                                onClick = { showKeys = !showKeys },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (showKeys) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = "Hiện/Ẩn",
                                                    tint = p.muted,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    if (savedConfig.tokenHex.isNotBlank()) {
                                                        copyToClipboard("DeviceToken", savedConfig.tokenHex, "Đã sao chép Device Token")
                                                    }
                                                },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ContentCopy,
                                                    contentDescription = "Sao chép Token",
                                                    tint = p.muted,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(13.dp),
                                    color = p.subtleSurface
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("BLE Bind Key", color = p.muted, fontSize = 10.5.sp)
                                            Text(
                                                text = when {
                                                    savedConfig.bleKeyHex.isBlank() -> "Chưa thiết lập"
                                                    showKeys -> savedConfig.bleKeyHex
                                                    else -> "••••••••••••••••"
                                                },
                                                color = p.ink,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                if (savedConfig.bleKeyHex.isNotBlank()) {
                                                    copyToClipboard("BleBindKey", savedConfig.bleKeyHex, "Đã sao chép BLE Bind Key")
                                                }
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = "Sao chép BLE Key",
                                                tint = p.muted,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Copy / Paste BLE JSON config (matching Lumias)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (savedConfig.isConfigured) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = p.softBlueSurface,
                                        onClick = {
                                            val json = JSONObject().apply {
                                                put("mac", savedConfig.mac)
                                                put("did", savedConfig.did)
                                                put("token", savedConfig.tokenHex)
                                                put("bleKey", savedConfig.bleKeyHex)
                                                put("server", savedConfig.server)
                                                put("name", savedConfig.deviceName)
                                            }.toString()
                                            copyToClipboard("Cuktech10Ultra", json, "Đã sao chép cấu hình BLE")
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "Sao chép mã BLE",
                                                color = CuktechColors.AppleBlue,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = p.subtleSurface,
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        val text = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty().trim()
                                        runCatching {
                                            val obj = JSONObject(text)
                                            val mac = obj.optString("mac").trim().uppercase()
                                            val did = obj.optString("did").trim()
                                            val tk = obj.optString("token").ifBlank { obj.optString("tokenHex") }.trim()
                                            val key = obj.optString("bleKey").ifBlank { obj.optString("bleKeyHex") }.trim()
                                            val sv = obj.optString("server", ChargerProfile.DEFAULT_SERVER)
                                            val nm = obj.optString("name").ifBlank {
                                                obj.optString("deviceName", ChargerProfile.DEFAULT_DEVICE_NAME)
                                            }
                                            require(mac.isNotBlank())
                                            onAddOrUpdateCharger(nm, mac, tk, key, sv, did)
                                            Toast.makeText(context, "Đã dán cấu hình $nm!", Toast.LENGTH_SHORT).show()
                                        }.onFailure {
                                            Toast.makeText(context, "Clipboard không có mã cấu hình hợp lệ", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Dán mã BLE",
                                            color = p.ink,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { showAddDeviceDialog = true }) {
                                    Text(
                                        text = "Thêm thủ công",
                                        color = CuktechColors.AppleBlue,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (savedConfig.chargers.isNotEmpty()) {
                                    TextButton(onClick = { showConfirmClearAll = true }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteForever,
                                            contentDescription = null,
                                            tint = CuktechColors.CoralAlert,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.size(4.dp))
                                        Text(
                                            text = "Xóa tất cả",
                                            color = CuktechColors.CoralAlert,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Card 2: Appearance & Background Presets (Collapsible, hidden by default)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val presetDisplay = if (savedConfig.backgroundPreset == BackgroundPreset.PURE_WHITE && p.isDark) {
                        "Thuần đen"
                    } else {
                        savedConfig.backgroundPreset.label
                    }
                    CollapsibleCardHeader(
                        icon = Icons.Rounded.Palette,
                        iconTint = CuktechColors.AppleBlue,
                        title = "Giao diện & Nền",
                        subtitle = "${savedConfig.themeMode.label} · $presetDisplay",
                        expanded = showAppearanceSection,
                        onToggle = { showAppearanceSection = !showAppearanceSection }
                    )

                    AnimatedVisibility(visible = showAppearanceSection) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            HorizontalDivider(color = p.divider)

                            // Theme Mode: Sáng | Tối | Hệ thống
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(p.subtleSurface)
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AppThemeMode.entries.forEach { mode ->
                                    val sel = savedConfig.themeMode == mode
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (sel) CuktechColors.AppleBlue else Color.Transparent)
                                            .clickable { onSelectThemeMode(mode) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = mode.label,
                                            color = if (sel) Color.White else p.muted,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            // 5 Background Presets (2 balanced rows: 3 + 2, incl. Liquid Glass)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Màu nền (Preset)",
                                    color = p.muted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                val presetRows = remember {
                                    listOf(
                                        listOf(BackgroundPreset.PURE_WHITE, BackgroundPreset.ICE_GLASS, BackgroundPreset.SOFT_MINT),
                                        listOf(BackgroundPreset.WARM_SAND, BackgroundPreset.LIQUID_GLASS)
                                    )
                                }
                                presetRows.forEach { rowPresets ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowPresets.forEach { preset ->
                                            val sel = savedConfig.backgroundPreset == preset
                                            val swatchBrush = when (preset) {
                                                BackgroundPreset.PURE_WHITE -> Brush.linearGradient(
                                                    if (p.isDark) listOf(Color(0xFF090D14), Color(0xFF1C2433))
                                                    else listOf(Color(0xFFFFFFFF), Color(0xFFF1F5F9))
                                                )
                                                BackgroundPreset.ICE_GLASS -> Brush.linearGradient(
                                                    if (p.isDark) listOf(Color(0xFF102542), Color(0xFF1D3B66))
                                                    else listOf(Color(0xFFD6E9FF), Color(0xFFEBF4FF))
                                                )
                                                BackgroundPreset.SOFT_MINT -> Brush.linearGradient(
                                                    if (p.isDark) listOf(Color(0xFF0E2C24), Color(0xFF164236))
                                                    else listOf(Color(0xFFD8F5E9), Color(0xFFECFAF4))
                                                )
                                                BackgroundPreset.WARM_SAND -> Brush.linearGradient(
                                                    if (p.isDark) listOf(Color(0xFF2B2218), Color(0xFF3E3123))
                                                    else listOf(Color(0xFFF6ECDC), Color(0xFFFDF7EC))
                                                )
                                                BackgroundPreset.LIQUID_GLASS -> Brush.linearGradient(
                                                    if (p.isDark) listOf(Color(0xFF38BDF8), Color(0xFF818CF8), Color(0xFF2DD4BF))
                                                    else listOf(Color(0xFF93C5FD), Color(0xFFC4B5FD), Color(0xFF99F6E4))
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (sel) p.softBlueSurface else p.subtleSurface,
                                                border = BorderStroke(
                                                    if (sel) 1.5.dp else 1.dp,
                                                    if (sel) CuktechColors.AppleBlue else p.cardBorder
                                                ),
                                                onClick = { onSelectBackgroundPreset(preset) },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(22.dp)
                                                            .clip(CircleShape)
                                                            .background(swatchBrush)
                                                            .border(1.dp, p.muted.copy(alpha = 0.35f), CircleShape)
                                                    )
                                                    Text(
                                                        text = if (preset == BackgroundPreset.PURE_WHITE && p.isDark) "Thuần đen" else preset.label,
                                                        color = if (sel) CuktechColors.AppleBlue else p.ink,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Card 3: Honor MagicOS 11 Liquid Glass Widgets (Collapsible, hidden by default)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CollapsibleCardHeader(
                        icon = Icons.Rounded.Dashboard,
                        iconTint = CuktechColors.AppleBlue,
                        title = "Widget màn hình chính",
                        subtitle = "Ghim nhanh kích thước TFT 4×2 · Thanh 4×1 · Gọn 2×2",
                        expanded = showWidgetSection,
                        onToggle = { showWidgetSection = !showWidgetSection }
                    )

                    AnimatedVisibility(visible = showWidgetSection) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            HorizontalDivider(color = p.divider)

                            fun pin(label: String, cls: Class<out android.appwidget.AppWidgetProvider>) {
                                val ok = CuktechWidgetHub.requestPin(context, cls)
                                if (!ok) {
                                    Toast.makeText(
                                        context,
                                        "Nhấn giữ màn hình chính → Tiện ích → CUKTECH 10U · $label",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                WidgetPinTile(
                                    title = "TFT 4×2",
                                    subtitle = "Đầy đủ",
                                    icon = Icons.Rounded.Dashboard,
                                    onClick = { pin("TFT 4×2", CuktechLiquidGlassWidgetProvider::class.java) },
                                    modifier = Modifier.weight(1f)
                                )
                                WidgetPinTile(
                                    title = "Thanh 4×1",
                                    subtitle = "Thanh ngang",
                                    icon = Icons.Rounded.ViewAgenda,
                                    onClick = { pin("Thanh 4×1", CuktechBarWidgetProvider::class.java) },
                                    modifier = Modifier.weight(1f)
                                )
                                WidgetPinTile(
                                    title = "Gọn 2×2",
                                    subtitle = "Vuông gọn",
                                    icon = Icons.Rounded.Widgets,
                                    onClick = { pin("Gọn 2×2", CuktechCompactWidgetProvider::class.java) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Card 4: Background 24/7 & System (Collapsible, hidden by default)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CollapsibleCardHeader(
                        icon = Icons.Rounded.Tune,
                        iconTint = CuktechColors.AppleBlue,
                        title = "Chạy ngầm 24/7 & Hệ thống",
                        subtitle = buildString {
                            append(if (savedConfig.keepBackground) "Chạy ngầm: Bật" else "Chạy ngầm: Tắt")
                            append(" · Làm mới ${savedConfig.refreshIntervalSec}s")
                        },
                        expanded = showSystemSection,
                        onToggle = { showSystemSection = !showSystemSection }
                    )

                    AnimatedVisibility(visible = showSystemSection) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            HorizontalDivider(color = p.divider)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Tự động kết nối BLE khi mở app",
                                    color = p.ink,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                AppleSwitch(checked = savedConfig.autoConnect, onCheckedChange = onToggleAutoConnect)
                            }

                            HorizontalDivider(color = p.divider)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = "Chạy ngầm giữ kết nối BLE 24/7",
                                        color = p.ink,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Tự kết nối lại & cập nhật Widget liên tục",
                                        color = p.muted,
                                        fontSize = 11.5.sp
                                    )
                                }
                                AppleSwitch(checked = savedConfig.keepBackground, onCheckedChange = onToggleKeepBackground)
                            }

                            HorizontalDivider(color = p.divider)

                            // Battery Optimization Exemption
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        runCatching {
                                            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                                data = Uri.parse("package:${context.packageName}")
                                            }
                                            context.startActivity(intent)
                                        }.onFailure {
                                            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                        }
                                    }
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.BatteryChargingFull, null, tint = CuktechColors.AppleBlue, modifier = Modifier.size(19.dp))
                                    Column {
                                        Text(
                                            text = "Bỏ qua tối ưu pin",
                                            color = p.ink,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = if (isBatteryIgnored) "Đã cấp quyền" else "Ngăn hệ thống tự ngắt BLE khi tắt màn hình",
                                            color = p.muted,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                }
                                GlassPillBadge(
                                    text = if (isBatteryIgnored) "Đã bỏ qua" else "Cấp quyền",
                                    accentColor = if (isBatteryIgnored) CuktechColors.EmeraldActive else CuktechColors.AppleBlue
                                )
                            }

                            HorizontalDivider(color = p.divider)

                            // Honor App Launch / Auto-Start Shortcut
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                        context.startActivity(intent)
                                    }
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.RocketLaunch, null, tint = CuktechColors.AppleBlue, modifier = Modifier.size(19.dp))
                                    Column {
                                        Text(
                                            text = "Khởi chạy ứng dụng (Honor)",
                                            color = p.ink,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "Pin → Khởi chạy ứng dụng → chuyển sang Thủ công",
                                            color = p.muted,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = p.muted
                                )
                            }

                            HorizontalDivider(color = p.divider)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onCycleRefreshInterval)
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Tần suất cập nhật thông số",
                                    color = p.ink,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                GlassPillBadge(
                                    text = "${savedConfig.refreshIntervalSec} giây",
                                    accentColor = CuktechColors.AppleBlue
                                )
                            }

                            HorizontalDivider(color = p.divider)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onOpenDebugLog)
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Terminal, null, tint = CuktechColors.AppleBlue, modifier = Modifier.size(19.dp))
                                    Text(
                                        text = "Nhật ký gói tin BLE (Debug Log)",
                                        color = p.ink,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = p.muted
                                )
                            }
                        }
                    }
                }
            }
        }

        // Card 5: In-App OTA Update (Collapsible, hidden by default, clean consumer UI)
        item {
            val hasNewOta = otaState.release?.isNewer == true
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                highlightBorder = hasNewOta
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showOtaSection = !showOtaSection }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = if (hasNewOta) CuktechColors.EmeraldActive else CuktechColors.AppleBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Cập nhật ứng dụng (OTA)",
                                    color = p.ink,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (hasNewOta) {
                                        "Có bản mới v${otaState.release?.versionName} · Chạm để cập nhật"
                                    } else {
                                        "Hiện tại: v${appVersion.versionName} (Mã ${appVersion.versionCode})"
                                    },
                                    color = if (hasNewOta) CuktechColors.EmeraldActive else p.muted,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (hasNewOta) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                        if (hasNewOta) {
                            GlassPillBadge(
                                text = "Mới",
                                accentColor = CuktechColors.EmeraldActive
                            )
                            Spacer(Modifier.size(4.dp))
                        }
                        Icon(
                            imageVector = if (showOtaSection) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = p.muted,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    AnimatedVisibility(visible = showOtaSection) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            HorizontalDivider(color = p.divider)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Tự kiểm tra khi mở ứng dụng",
                                        color = p.ink,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Tự báo khi có phiên bản mới",
                                        color = p.muted,
                                        fontSize = 11.sp
                                    )
                                }
                                AppleSwitch(
                                    checked = savedConfig.otaAutoCheck,
                                    onCheckedChange = { enabled ->
                                        onSaveOtaConfig(SavedDeviceConfig.DEFAULT_OTA_SOURCE, enabled)
                                    }
                                )
                            }

                            Button(
                                onClick = { onCheckOtaUpdate(SavedDeviceConfig.DEFAULT_OTA_SOURCE) },
                                enabled = !otaState.isChecking && !otaState.isDownloading,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CuktechColors.AppleBlue),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (otaState.isChecking) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.size(8.dp))
                                    Text("Đang kiểm tra…", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Kiểm tra cập nhật", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            otaState.statusMessage?.let { msg ->
                                Text(
                                    text = msg,
                                    color = if (hasNewOta) CuktechColors.EmeraldActive else p.muted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    lineHeight = 16.sp
                                )
                            }

                            otaState.error?.let { err ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CuktechColors.CoralAlert.copy(alpha = 0.12f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = err,
                                        color = CuktechColors.CoralAlert,
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            otaState.release?.takeIf { it.isNewer }?.let { rel ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = p.softBlueSurface,
                                    border = BorderStroke(1.dp, CuktechColors.EmeraldActive.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = rel.title.ifBlank { "Phiên bản v${rel.versionName}" },
                                                color = p.ink,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (rel.apkSizeBytes > 0L) {
                                                val mb = rel.apkSizeBytes / (1024.0 * 1024.0)
                                                Text(
                                                    text = String.format(Locale.US, "%.1f MB", mb),
                                                    color = p.muted,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }

                                        if (rel.changelog.isNotBlank()) {
                                            Text(
                                                text = rel.changelog,
                                                color = p.ink.copy(alpha = 0.85f),
                                                fontSize = 12.sp,
                                                lineHeight = 17.sp
                                            )
                                        }

                                        if (otaState.isDownloading) {
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                LinearProgressIndicator(
                                                    progress = { (otaState.downloadPercent.coerceIn(0, 100)) / 100f },
                                                    color = CuktechColors.EmeraldActive,
                                                    trackColor = p.inactiveTrack,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(6.dp)
                                                        .clip(RoundedCornerShape(50))
                                                )
                                                val dlMb = otaState.downloadedBytes / (1024.0 * 1024.0)
                                                val totText = if (otaState.totalBytes > 0L) {
                                                    String.format(Locale.US, " / %.1f MB", otaState.totalBytes / (1024.0 * 1024.0))
                                                } else ""
                                                Text(
                                                    text = String.format(
                                                        Locale.US,
                                                        "Đang tải: %d%% (%.1f MB%s)",
                                                        otaState.downloadPercent,
                                                        dlMb,
                                                        totText
                                                    ),
                                                    color = p.muted,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }

                                        Button(
                                            onClick = onDownloadInstallOta,
                                            enabled = !otaState.isDownloading,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = CuktechColors.EmeraldActive),
                                            contentPadding = PaddingValues(vertical = 10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = when {
                                                    otaState.isDownloading -> "Đang tải xuống…"
                                                    otaState.downloadedApkPath != null -> "Cài đặt ngay v${rel.versionName}"
                                                    else -> "Tải & Cài đặt v${rel.versionName}"
                                                },
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add New Charger Dialog (with quick nearby BLE pick + manual entry)
    if (showAddDeviceDialog) {
        ChargerEditorDialog(
            title = "Thêm củ sạc mới",
            confirmLabel = "Thêm thiết bị",
            initialName = if (savedConfig.chargers.isEmpty()) ChargerProfile.DEFAULT_DEVICE_NAME else "",
            initialMac = "",
            initialToken = "",
            initialBleKey = "",
            initialServer = savedConfig.server,
            scannedDevices = scannedDevices,
            onRescanBle = onScanBle,
            onDismiss = { showAddDeviceDialog = false },
            onSave = { name, mac, token, bleKey, server ->
                onAddOrUpdateCharger(
                    name.ifBlank { ChargerProfile.DEFAULT_DEVICE_NAME },
                    mac,
                    token,
                    bleKey,
                    server,
                    ""
                )
                showAddDeviceDialog = false
                Toast.makeText(context, "Đã thêm ${name.ifBlank { ChargerProfile.DEFAULT_DEVICE_NAME }}", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Edit Existing Charger Dialog (rename + edit MAC / Token / BLE Key / Server)
    editTargetCharger?.let { target ->
        ChargerEditorDialog(
            title = "Sửa thông tin củ sạc",
            confirmLabel = "Lưu thay đổi",
            initialName = target.deviceName,
            initialMac = target.mac,
            initialToken = target.tokenHex,
            initialBleKey = target.bleKeyHex,
            initialServer = target.server,
            scannedDevices = scannedDevices,
            onRescanBle = onScanBle,
            onDismiss = { editTargetCharger = null },
            onSave = { name, mac, token, bleKey, server ->
                onEditCharger(
                    target.mac,
                    name.ifBlank { ChargerProfile.DEFAULT_DEVICE_NAME },
                    mac,
                    token,
                    bleKey,
                    server
                )
                editTargetCharger = null
                Toast.makeText(context, "Đã cập nhật ${name.ifBlank { target.deviceName }}", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Confirm Delete Single Charger Dialog
    deleteTargetCharger?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTargetCharger = null },
            containerColor = p.sheetBg,
            titleContentColor = p.ink,
            textContentColor = p.muted,
            title = { Text("Xóa củ sạc?") },
            text = {
                Text("Bạn có chắc muốn xóa \"${target.deviceName}\" (${target.mac}) khỏi danh sách không?")
            },
            confirmButton = {
                TextButton(onClick = {
                    onRemoveCharger(target.mac)
                    deleteTargetCharger = null
                    Toast.makeText(context, "Đã xóa ${target.deviceName}", Toast.LENGTH_SHORT).show()
                }) {
                    Text("Xóa", color = CuktechColors.CoralAlert, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTargetCharger = null }) {
                    Text("Hủy", color = p.muted)
                }
            }
        )
    }

    // Confirm Clear All Chargers Dialog
    if (showConfirmClearAll) {
        AlertDialog(
            onDismissRequest = { showConfirmClearAll = false },
            containerColor = p.sheetBg,
            titleContentColor = p.ink,
            textContentColor = p.muted,
            title = { Text("Xóa tất cả củ sạc?") },
            text = {
                Text("Thao tác này sẽ xóa toàn bộ danh sách củ sạc và khóa BLE đang lưu cục bộ trên máy.")
            },
            confirmButton = {
                TextButton(onClick = {
                    onClearAllChargers()
                    showConfirmClearAll = false
                    Toast.makeText(context, "Đã xóa toàn bộ thiết bị", Toast.LENGTH_SHORT).show()
                }) {
                    Text("Xóa tất cả", color = CuktechColors.CoralAlert, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClearAll = false }) {
                    Text("Hủy", color = p.muted)
                }
            }
        )
    }

    // BLE Scan Dialog
    if (showScanDialog) {
        AlertDialog(
            onDismissRequest = { showScanDialog = false },
            containerColor = p.sheetBg,
            titleContentColor = p.ink,
            textContentColor = p.muted,
            title = { Text("Thiết bị BLE xung quanh") },
            text = {
                if (scannedDevices.isEmpty()) {
                    Text("Đang quét tìm Cuktech 10 Ultra (0xFE95)… Hãy đảm bảo củ sạc đang cắm điện và Bluetooth đã bật.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        scannedDevices.take(8).forEach { dev ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = p.subtleSurface,
                                onClick = {
                                    showScanDialog = false
                                    onConnectMac(dev.mac)
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(dev.name, color = p.ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        Text(dev.mac, color = p.muted, fontSize = 12.sp)
                                    }
                                    Text("${dev.rssi} dBm", color = CuktechColors.AppleBlue, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onScanBle) { Text("Quét lại", color = CuktechColors.AppleBlue) }
            },
            dismissButton = {
                TextButton(onClick = { showScanDialog = false }) { Text("Đóng", color = p.muted) }
            }
        )
    }
}

@Composable
private fun ChargerEditorDialog(
    title: String,
    confirmLabel: String,
    initialName: String,
    initialMac: String,
    initialToken: String,
    initialBleKey: String,
    initialServer: String,
    scannedDevices: List<ScannedBleDevice>,
    onRescanBle: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (name: String, mac: String, token: String, bleKey: String, server: String) -> Unit
) {
    val p = LocalCuktechPalette.current
    var nameInput by remember { mutableStateOf(initialName) }
    var macInput by remember { mutableStateOf(initialMac) }
    var tokenInput by remember { mutableStateOf(initialToken) }
    var keyInput by remember { mutableStateOf(initialBleKey) }
    var serverInput by remember { mutableStateOf(initialServer.ifBlank { ChargerProfile.DEFAULT_SERVER }) }

    val canSave = macInput.trim().isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.sheetBg,
        titleContentColor = p.ink,
        textContentColor = p.muted,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Tên củ sạc (vd: Củ sạc bàn làm việc)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = macInput,
                    onValueChange = { macInput = it },
                    label = { Text("Địa chỉ MAC (VD: A4:C1:38:...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    label = { Text("Device Token (24 ký tự hex)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it },
                    label = { Text("BLE Bind Key (32 ký tự hex, tùy chọn)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ServerChoiceChip(
                        label = "Trung Quốc (CN)",
                        selected = serverInput != "sg",
                        modifier = Modifier.weight(1f),
                        onClick = { serverInput = "cn" }
                    )
                    ServerChoiceChip(
                        label = "Việt Nam (SG)",
                        selected = serverInput == "sg",
                        modifier = Modifier.weight(1f),
                        onClick = { serverInput = "sg" }
                    )
                }

                // Quick pick from nearby BLE scan
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Chọn nhanh từ BLE gần đây",
                        color = p.muted,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(
                        onClick = onRescanBle,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text("Quét lại", color = CuktechColors.AppleBlue, fontSize = 12.sp)
                    }
                }
                if (scannedDevices.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        scannedDevices.take(4).forEach { dev ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = p.subtleSurface,
                                onClick = {
                                    macInput = dev.mac
                                    if (nameInput.isBlank()) nameInput = dev.name
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(dev.name, color = p.ink, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                        Text(dev.mac, color = p.muted, fontSize = 11.sp)
                                    }
                                    Text("${dev.rssi} dBm", color = CuktechColors.AppleBlue, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    onSave(nameInput.trim(), macInput.trim(), tokenInput.trim(), keyInput.trim(), serverInput)
                }
            ) {
                Text(
                    text = confirmLabel,
                    color = if (canSave) CuktechColors.AppleBlue else p.muted,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy", color = p.muted)
            }
        }
    )
}

@Composable
private fun ServerChoiceChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val p = LocalCuktechPalette.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) CuktechColors.AppleBlue else p.subtleSurface,
        onClick = onClick,
        modifier = modifier.height(34.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = if (selected) Color.White else p.ink,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun CollapsibleCardHeader(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val p = LocalCuktechPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(icon, null, tint = iconTint, modifier = Modifier.size(20.dp))
            Column {
                Text(
                    text = title,
                    color = p.ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    color = p.muted,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = null,
            tint = p.muted,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun WidgetPinTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalCuktechPalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = p.subtleSurface,
        border = BorderStroke(1.dp, p.cardBorder),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(p.softBlueSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = CuktechColors.AppleBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    color = p.ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitle,
                    color = p.muted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = p.softBlueSurface
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = CuktechColors.AppleBlue,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Ghim",
                        color = CuktechColors.AppleBlue,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun MetaInfoChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val p = LocalCuktechPalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = p.subtleSurface
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Text(text = label, color = p.muted, fontSize = 10.5.sp)
            Text(
                text = value,
                color = p.ink,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
