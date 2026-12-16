package com.cuktech.ultra.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cuktech.ultra.protocol.CuktechProtocol.SceneMode
import com.cuktech.ultra.ui.components.GlassCard
import com.cuktech.ultra.ui.components.StickyFadeHeaderScaffold
import com.cuktech.ultra.ui.theme.CuktechColors
import com.cuktech.ultra.ui.theme.LocalCuktechPalette

private enum class MiDeviceIcon {
    LAPTOP,
    TABLET,
    PHONE,
    WATCH,
    EARBUDS
}

private data class PortSlotSpec(
    val icon: MiDeviceIcon,
    val portLabel: String,
    val powerLabel: String?,
    val deviceLabel: String
)

@Composable
fun ModeDetailsScreen(
    currentMode: SceneMode,
    onSelectMode: (SceneMode) -> Unit,
    onBack: () -> Unit
) {
    val p = LocalCuktechPalette.current

    StickyFadeHeaderScaffold(
        bottomPadding = 36.dp,
        header = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = p.cardBg,
                    border = BorderStroke(1.dp, p.cardBorder),
                    onClick = onBack
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Quay lại",
                        tint = p.ink,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(20.dp)
                    )
                }
                Text(
                    text = "Chế độ phân bổ công suất",
                    color = p.ink,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) {

        // 1. Chế độ AI
        item {
            ModeDetailCard(
                title = "Chế độ AI",
                description = "Thích ứng với nhu cầu của thiết bị và điều chỉnh công suất đầu ra linh hoạt.\nKhông cần cài đặt thủ công. Thiết bị tự động nhận diện và cung cấp giải pháp cấp nguồn tối ưu.",
                selected = currentMode == SceneMode.AI,
                onActivate = { onSelectMode(SceneMode.AI) },
                combos = emptyList()
            )
        }

        // 2. Chế độ kết hợp (Digital Eco)
        item {
            ModeDetailCard(
                title = "Chế độ kết hợp",
                description = "Sạc nhanh phối hợp nhiều thiết bị, chỉ một chạm để đạt công suất tối đa cho toàn bộ hệ thống.",
                selected = currentMode == SceneMode.DIGITAL_ECO,
                onActivate = { onSelectMode(SceneMode.DIGITAL_ECO) },
                combos = listOf(
                    listOf(
                        PortSlotSpec(MiDeviceIcon.LAPTOP, "C1", "70W", "Laptop"),
                        PortSlotSpec(MiDeviceIcon.TABLET, "C2", null, "Bảng/Điện thoại")
                    ),
                    listOf(
                        PortSlotSpec(MiDeviceIcon.LAPTOP, "C1", "70W", "Laptop"),
                        PortSlotSpec(MiDeviceIcon.TABLET, "C2", null, "Bảng"),
                        PortSlotSpec(MiDeviceIcon.PHONE, "C3", null, "Điện thoại")
                    ),
                    listOf(
                        PortSlotSpec(MiDeviceIcon.LAPTOP, "C1", "70W", "Laptop"),
                        PortSlotSpec(MiDeviceIcon.PHONE, "C2", null, "Điện thoại"),
                        PortSlotSpec(MiDeviceIcon.WATCH, "C3", null, "Đồng hồ"),
                        PortSlotSpec(MiDeviceIcon.EARBUDS, "A", null, "Tai nghe")
                    )
                )
            )
        }

        // 3. Một Laptop (Single Port)
        item {
            ModeDetailCard(
                title = "Một Laptop",
                description = "Ưu tiên sạc công suất cao cho laptop và phân bổ công suất sạc thông minh cho các thiết bị khác.",
                selected = currentMode == SceneMode.SINGLE_PORT,
                onActivate = { onSelectMode(SceneMode.SINGLE_PORT) },
                combos = listOf(
                    listOf(
                        PortSlotSpec(MiDeviceIcon.LAPTOP, "C1", "100W", "Laptop"),
                        PortSlotSpec(MiDeviceIcon.PHONE, "C2", null, "Điện thoại")
                    ),
                    listOf(
                        PortSlotSpec(MiDeviceIcon.LAPTOP, "C1/C2", "100W", "Laptop"),
                        PortSlotSpec(MiDeviceIcon.PHONE, "C3/A", null, "Điện thoại")
                    ),
                    listOf(
                        PortSlotSpec(MiDeviceIcon.LAPTOP, "C1", "70W", "Laptop"),
                        PortSlotSpec(MiDeviceIcon.TABLET, "C2", null, "Bảng/Điện thoại"),
                        PortSlotSpec(MiDeviceIcon.WATCH, "C3/A", null, "Khác")
                    )
                )
            )
        }

        // 4. Hai Laptop (Balanced)
        item {
            ModeDetailCard(
                title = "Hai Laptop",
                description = "Cấp nguồn cân bằng cho hai laptop mỏng nhẹ, đảm bảo hiệu suất và tuổi thọ pin.",
                selected = currentMode == SceneMode.BALANCED,
                onActivate = { onSelectMode(SceneMode.BALANCED) },
                combos = listOf(
                    listOf(
                        PortSlotSpec(MiDeviceIcon.LAPTOP, "C1", "60W", "Laptop"),
                        PortSlotSpec(MiDeviceIcon.LAPTOP, "C2", "60W", "Laptop")
                    ),
                    listOf(
                        PortSlotSpec(MiDeviceIcon.LAPTOP, "C1", "45W", "Laptop/\nĐiện thoại"),
                        PortSlotSpec(MiDeviceIcon.LAPTOP, "C2", "45W", "Laptop/\nĐiện thoại"),
                        PortSlotSpec(MiDeviceIcon.PHONE, "C3", null, "Điện thoại")
                    ),
                    listOf(
                        PortSlotSpec(MiDeviceIcon.LAPTOP, "C1", "45W", "Laptop/\nĐiện thoại"),
                        PortSlotSpec(MiDeviceIcon.LAPTOP, "C2", "45W", "Laptop/\nĐiện thoại"),
                        PortSlotSpec(MiDeviceIcon.WATCH, "C3", null, "Đồng hồ"),
                        PortSlotSpec(MiDeviceIcon.EARBUDS, "A", null, "Tai nghe")
                    )
                )
            )
        }
    }
}

@Composable
private fun ModeDetailCard(
    title: String,
    description: String,
    selected: Boolean,
    onActivate: () -> Unit,
    combos: List<List<PortSlotSpec>>
) {
    val p = LocalCuktechPalette.current
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        highlightBorder = selected
    ) {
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
                    text = title,
                    color = p.ink,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) p.softBlueSurface else Color.Transparent,
                    border = if (selected) null else BorderStroke(1.dp, CuktechColors.AppleBlue),
                    onClick = onActivate
                ) {
                    Text(
                        text = if (selected) "Đã bật" else "Bật",
                        color = CuktechColors.AppleBlue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                    )
                }
            }

            HorizontalDivider(color = p.divider)

            Text(
                text = description,
                color = p.muted,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )

            if (combos.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    combos.forEach { rowSlots ->
                        MiHomeComboRow(slots = rowSlots)
                    }
                }
            }
        }
    }
}

/**
 * Exact Mi Home style compact left-aligned combo row:
 * - Thin line-art device icons aligned neatly above each compact sky-blue bordered port box
 * - "+" separators placed cleanly between the icons on the top row
 */
@Composable
private fun MiHomeComboRow(slots: List<PortSlotSpec>) {
    val p = LocalCuktechPalette.current
    val isFourSlots = slots.size >= 4
    val portTextColor = if (p.isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7)
    val portBoxBorder = if (p.isDark) Color(0x6638BDF8) else Color(0xFF7DD3FC)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (isFourSlots) 5.dp else 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        slots.forEachIndexed { idx, slot ->
            Column(
                modifier = if (isFourSlots) Modifier.weight(1f) else Modifier,
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Top icon aligned neatly above the box
                Row(
                    modifier = Modifier.height(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isFourSlots) 4.dp else 8.dp)
                ) {
                    MiHomeDeviceIcon(
                        type = slot.icon,
                        strokeColor = p.ink.copy(alpha = 0.85f),
                        modifier = Modifier.size(22.dp)
                    )
                    if (idx < slots.lastIndex) {
                        Text(
                            text = "+",
                            color = p.muted,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Compact sky-blue bordered port box matching Mi Home
                Surface(
                    modifier = if (isFourSlots) {
                        Modifier.fillMaxWidth()
                    } else {
                        Modifier.widthIn(min = 66.dp)
                    },
                    shape = RoundedCornerShape(6.dp),
                    color = p.subtleSurface,
                    border = BorderStroke(1.dp, portBoxBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(
                            horizontal = if (isFourSlots) 6.dp else 9.dp,
                            vertical = 6.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = slot.portLabel,
                            color = portTextColor,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 14.sp
                        )
                        if (slot.powerLabel != null) {
                            Text(
                                text = slot.powerLabel,
                                color = portTextColor,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 14.sp
                            )
                        }
                        Text(
                            text = slot.deviceLabel,
                            color = portTextColor,
                            fontSize = 11.sp,
                            lineHeight = 14.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Minimalist Mi Home thin-stroke outline device icons drawn natively on Canvas.
 */
@Composable
private fun MiHomeDeviceIcon(
    type: MiDeviceIcon,
    strokeColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.072f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (type) {
            MiDeviceIcon.LAPTOP -> {
                // Screen rectangle
                drawRoundRect(
                    color = strokeColor,
                    topLeft = Offset(w * 0.14f, h * 0.18f),
                    size = Size(w * 0.72f, h * 0.52f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = stroke
                )
                // Bottom base bar
                drawLine(
                    color = strokeColor,
                    start = Offset(w * 0.05f, h * 0.80f),
                    end = Offset(w * 0.95f, h * 0.80f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
            }

            MiDeviceIcon.TABLET -> {
                drawRoundRect(
                    color = strokeColor,
                    topLeft = Offset(w * 0.20f, h * 0.10f),
                    size = Size(w * 0.60f, h * 0.80f),
                    cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
                    style = stroke
                )
                drawLine(
                    color = strokeColor,
                    start = Offset(w * 0.44f, h * 0.79f),
                    end = Offset(w * 0.56f, h * 0.79f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
            }

            MiDeviceIcon.PHONE -> {
                drawRoundRect(
                    color = strokeColor,
                    topLeft = Offset(w * 0.27f, h * 0.10f),
                    size = Size(w * 0.46f, h * 0.80f),
                    cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                    style = stroke
                )
                drawLine(
                    color = strokeColor,
                    start = Offset(w * 0.44f, h * 0.79f),
                    end = Offset(w * 0.56f, h * 0.79f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
            }

            MiDeviceIcon.WATCH -> {
                // Top strap
                drawLine(strokeColor, Offset(w * 0.36f, h * 0.10f), Offset(w * 0.64f, h * 0.10f), sw, StrokeCap.Round)
                drawLine(strokeColor, Offset(w * 0.36f, h * 0.10f), Offset(w * 0.36f, h * 0.26f), sw, StrokeCap.Round)
                drawLine(strokeColor, Offset(w * 0.64f, h * 0.10f), Offset(w * 0.64f, h * 0.26f), sw, StrokeCap.Round)
                // Watch face
                drawRoundRect(
                    color = strokeColor,
                    topLeft = Offset(w * 0.25f, h * 0.26f),
                    size = Size(w * 0.50f, h * 0.48f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                    style = stroke
                )
                // Bottom strap
                drawLine(strokeColor, Offset(w * 0.36f, h * 0.74f), Offset(w * 0.36f, h * 0.90f), sw, StrokeCap.Round)
                drawLine(strokeColor, Offset(w * 0.64f, h * 0.74f), Offset(w * 0.64f, h * 0.90f), sw, StrokeCap.Round)
                drawLine(strokeColor, Offset(w * 0.36f, h * 0.90f), Offset(w * 0.64f, h * 0.90f), sw, StrokeCap.Round)
            }

            MiDeviceIcon.EARBUDS -> {
                // Left earbud head + stem
                drawRoundRect(
                    color = strokeColor,
                    topLeft = Offset(w * 0.16f, h * 0.16f),
                    size = Size(w * 0.24f, h * 0.28f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                    style = stroke
                )
                drawLine(strokeColor, Offset(w * 0.34f, h * 0.42f), Offset(w * 0.34f, h * 0.84f), sw, StrokeCap.Round)
                // Right earbud head + stem
                drawRoundRect(
                    color = strokeColor,
                    topLeft = Offset(w * 0.60f, h * 0.16f),
                    size = Size(w * 0.24f, h * 0.28f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                    style = stroke
                )
                drawLine(strokeColor, Offset(w * 0.66f, h * 0.42f), Offset(w * 0.66f, h * 0.84f), sw, StrokeCap.Round)
            }
        }
    }
}
