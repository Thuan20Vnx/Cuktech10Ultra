package com.cuktech.ultra.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cuktech.ultra.QrSheetUiState
import com.cuktech.ultra.cloud.XiaomiDeviceCredential
import com.cuktech.ultra.ui.components.GlassPillBadge
import com.cuktech.ultra.ui.theme.CuktechColors
import com.cuktech.ultra.ui.theme.LocalCuktechPalette
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrXiaomiSheet(
    qrState: QrSheetUiState,
    savedMacs: Set<String>,
    onSelectServer: (String) -> Unit,
    onDismiss: () -> Unit,
    onRefreshQr: () -> Unit,
    onSelectDevice: (XiaomiDeviceCredential) -> Unit
) {
    if (!qrState.visible) return

    val context = LocalContext.current
    val p = LocalCuktechPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = p.sheetBg,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Đăng nhập QR Xiaomi",
                        color = p.ink,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tự động lấy MAC, Device Token & BLE Key cục bộ",
                        color = p.muted,
                        fontSize = 12.sp
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Đóng",
                        tint = p.muted
                    )
                }
            }

            // Server switcher (Default CN for Cuktech 10 Ultra, supports SG too)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val isCn = qrState.server != "sg"
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isCn) CuktechColors.AppleBlue else p.subtleSurface,
                    onClick = { onSelectServer("cn") },
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Trung Quốc (CN)",
                            color = if (isCn) Color.White else p.ink,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (!isCn) CuktechColors.AppleBlue else p.subtleSurface,
                    onClick = { onSelectServer("sg") },
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Việt Nam / Quốc tế (SG)",
                            color = if (!isCn) Color.White else p.ink,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Important warning not to remove from Mi Home
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CuktechColors.AmberCaution.copy(alpha = if (p.isDark) 0.16f else 0.12f),
                border = BorderStroke(1.dp, CuktechColors.AmberCaution.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = CuktechColors.AmberCaution,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Lưu ý: Không xóa củ sạc khỏi app Mi Home sau khi kết nối để tránh thiết bị tự đổi Token / BLE Key mới.",
                        color = p.ink,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                }
            }

            if (qrState.loginResult != null && !qrState.loading) {
                val devices = qrState.fetchedDevices
                Text(
                    text = if (devices.isEmpty()) {
                        "Không tìm thấy thiết bị nào ở máy chủ ${qrState.server.uppercase()}. Hãy thử đổi vùng CN ↔ SG bên trên."
                    } else {
                        "Chọn củ sạc Cuktech 10 Ultra để thêm vào danh sách:"
                    },
                    color = p.muted,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                if (devices.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(devices, key = { it.did.ifBlank { it.mac } }) { dev ->
                            val alreadySaved = savedMacs.contains(dev.mac.uppercase())
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (dev.isCuktech10Ultra) p.softBlueSurface else p.cardBg,
                                border = BorderStroke(
                                    width = if (dev.isCuktech10Ultra) 1.5.dp else 1.dp,
                                    color = if (dev.isCuktech10Ultra) CuktechColors.AppleBlue else p.cardBorder
                                ),
                                onClick = { onSelectDevice(dev) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp)
                                    ) {
                                        Text(
                                            text = dev.name.ifBlank { dev.model.ifBlank { "Thiết bị Xiaomi" } },
                                            color = p.ink,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "MAC: ${dev.mac} • ${dev.model.ifBlank { "BLE" }}",
                                            color = p.muted,
                                            fontSize = 11.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.End,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (dev.isCuktech10Ultra) {
                                            GlassPillBadge(
                                                text = "10 Ultra",
                                                accentColor = CuktechColors.AppleBlue
                                            )
                                        }
                                        if (alreadySaved) {
                                            GlassPillBadge(
                                                text = "Đã lưu",
                                                accentColor = CuktechColors.EmeraldActive
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (qrState.loading) {
                Box(
                    modifier = Modifier
                        .size(204.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(p.subtleSurface),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = CuktechColors.AppleBlue)
                }
                Text(
                    text = qrState.statusText,
                    color = p.muted,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            } else if (qrState.errorText != null && qrState.qrBitmap == null) {
                Text(
                    text = qrState.errorText,
                    color = CuktechColors.CoralAlert,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onRefreshQr,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CuktechColors.AppleBlue)
                ) {
                    Text("Tạo lại mã QR", fontWeight = FontWeight.SemiBold)
                }
            } else {
                // QR Box
                Surface(
                    modifier = Modifier
                        .size(210.dp)
                        .shadow(10.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x22007AFF)),
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, p.cardBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        qrState.qrBitmap?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Mã QR đăng nhập Xiaomi",
                                modifier = Modifier
                                    .size(186.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }
                    }
                }

                // Countdown + Refresh row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val m = qrState.countdownSec / 60
                    val s = qrState.countdownSec % 60
                    GlassPillBadge(
                        text = String.format(Locale.US, "Hết hạn sau %02d:%02d", m, s),
                        accentColor = CuktechColors.AppleBlue,
                        dotColor = CuktechColors.AppleBlue
                    )
                    TextButton(onClick = onRefreshQr) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = CuktechColors.AppleBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Làm mới mã", color = CuktechColors.AppleBlue, fontSize = 13.sp)
                    }
                }

                if (!qrState.loginUrl.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(qrState.loginUrl)))
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CuktechColors.AppleBlue.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInBrowser,
                            contentDescription = null,
                            tint = CuktechColors.AppleBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = "Mở trang xác nhận ngay trên máy này",
                            color = CuktechColors.AppleBlue,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }

                if (qrState.errorText != null) {
                    Text(
                        text = qrState.errorText,
                        color = CuktechColors.CoralAlert,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }

                // 3-step guide
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = p.subtleSurface
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        GuideStepRow(1, "Mở ứng dụng Mi Home trên điện thoại (hoặc bấm nút mở trực tiếp)")
                        GuideStepRow(2, "Quét mã QR hoặc xác nhận đăng nhập tài khoản Xiaomi")
                        GuideStepRow(3, "Chọn củ sạc Cuktech 10 Ultra — App sẽ lưu khóa BLE cục bộ")
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = p.muted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Không lưu mật khẩu • Khóa BLE chỉ lưu cục bộ trên máy",
                        color = p.muted,
                        fontSize = 11.5.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun GuideStepRow(step: Int, text: String) {
    val p = LocalCuktechPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(CuktechColors.AppleBlue.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = step.toString(),
                color = CuktechColors.AppleBlue,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = text,
            color = p.ink,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f)
        )
    }
}
