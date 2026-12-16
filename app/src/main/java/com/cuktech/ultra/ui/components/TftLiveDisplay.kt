package com.cuktech.ultra.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cuktech.ultra.R
import com.cuktech.ultra.ble.BleConnectionStatus
import com.cuktech.ultra.ble.ChargerSnapshot
import com.cuktech.ultra.protocol.CuktechProtocol.PortId
import com.cuktech.ultra.protocol.CuktechProtocol.PortTelemetry
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalTextApi::class)
private val TekoFont = FontFamily(
    Font(
        resId = R.font.teko_var,
        weight = FontWeight.Light,
        variationSettings = FontVariation.Settings(FontVariation.weight(350))
    ),
    Font(
        resId = R.font.teko_var,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.teko_var,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(470))
    ),
    Font(
        resId = R.font.teko_var,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    )
)

/**
 * Teko is a Devanagari+Latin variable font whose TTF ascent/descent leave large invisible
 * vertical margins around Latin digits. Using Skia's exact [FirstBaseline] and Teko's true
 * Latin cap-height (0.665 * fontSize), this composable's top edge is the exact cap-top and
 * its bottom edge is the exact baseline — so digits ("0", "10.2") and units ("W") align on
 * the exact same pixel baseline with zero floating or clipping.
 */
@Suppress("DEPRECATION")
@Composable
private fun TekoText(
    text: String,
    color: Color,
    fontSize: TextUnit,
    fontWeight: FontWeight,
    modifier: Modifier = Modifier,
    letterSpacing: TextUnit = 0.sp
) {
    Text(
        text = text,
        color = color,
        style = TextStyle(
            fontFamily = TekoFont,
            fontSize = fontSize,
            fontWeight = fontWeight,
            letterSpacing = letterSpacing,
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        ),
        maxLines = 1,
        softWrap = false,
        modifier = modifier.layout { measurable, constraints ->
            val placeable = measurable.measure(
                constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
            )
            val baseline = placeable[FirstBaseline]
            val capHeightPx = (fontSize.toPx() * 0.665f).roundToInt().coerceAtLeast(1)
            val topOfInk = (baseline - capHeightPx).coerceAtLeast(0)
            layout(placeable.width, capHeightPx) {
                placeable.placeRelative(0, -topOfInk)
            }
        }
    )
}

/**
 * 100% pixel-faithful live replica of the real Cuktech 10 Ultra 1.57" TFT screen.
 */
@Composable
fun Cuktech10UltraLiveDisplay(
    state: ChargerSnapshot,
    modifier: Modifier = Modifier
) {
    val isCharging = state.totalWatts > 0.05
    val bleConnected = state.status == BleConnectionStatus.CONNECTED

    // Thin brushed titanium silver outer bezel
    Box(
        modifier = modifier
            .shadow(14.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x440F172A))
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFD5D9E0),
                        Color(0xFF8E96A4),
                        Color(0xFFBFC6D1)
                    )
                )
            )
            .padding(4.dp)
    ) {
        // Glossy black glass screen frame
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF141820),
                            Color(0xFF04060A),
                            Color(0xFF090C12)
                        )
                    )
                )
                .border(1.dp, Color(0x2AFFFFFF), RoundedCornerShape(18.dp))
                .padding(horizontal = 12.dp, vertical = 11.dp)
        ) {
            val density = LocalDensity.current
            val gap = (maxWidth * 0.020f).coerceIn(5.dp, 7.dp)
            val tileWidth = (maxWidth - gap * 2) / 3f
            // Measured directly from real AD1204U 1.57" TFT photo: h/w = 0.96
            val tileHeight = tileWidth * 0.96f
            // Top-left content band measured from real hardware: y = 9.5%..90.5% of tileHeight (height = 81%)
            val bandHeight = tileHeight * 0.81f
            val bigDigitSp = with(density) { (bandHeight.toPx() / 0.665f).toSp() }
            val bigWSp = with(density) { ((bandHeight * 0.25f).toPx() / 0.665f).toSp() }
            val bleIconSize = bandHeight * 0.27f

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF030407)),
                verticalArrangement = Arrangement.spacedBy(gap)
            ) {
                // TOP ROW (exact same height as Port A square tile)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(tileHeight),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isCharging) {
                        // ACTIVE STATE: Huge squared Teko total wattage + BLE icon (flush top) above W (flush bottom)
                        Row(
                            modifier = Modifier
                                .weight(2f)
                                .height(bandHeight)
                                .padding(end = 6.dp),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            val totalStr = if (state.totalWatts >= 100.0) {
                                String.format(Locale.US, "%.0f", state.totalWatts)
                            } else {
                                String.format(Locale.US, "%.1f", state.totalWatts)
                            }
                            TekoText(
                                text = totalStr,
                                color = Color(0xFFF8FAFC),
                                fontSize = bigDigitSp,
                                fontWeight = FontWeight.Light,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(
                                modifier = Modifier.height(bandHeight),
                                verticalArrangement = Arrangement.SpaceBetween,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (bleConnected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bluetooth,
                                        contentDescription = null,
                                        tint = Color(0xFFE2F1FF),
                                        modifier = Modifier.size(bleIconSize)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.size(bleIconSize))
                                }
                                TekoText(
                                    text = "W",
                                    color = Color(0xFFE2E8F0),
                                    fontSize = bigWSp,
                                    fontWeight = FontWeight.Light
                                )
                            }
                        }
                    } else {
                        // IDLE 0W STATE: Exact hardware band (top of 0, BLE, CUKTECH at 9.5%; bottom of 0, W, ULTRA at 90.5%)
                        Row(
                            modifier = Modifier
                                .weight(2f)
                                .height(bandHeight)
                                .padding(start = 8.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.height(bandHeight),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                TekoText(
                                    text = "0",
                                    color = Color(0xFFF8FAFC),
                                    fontSize = bigDigitSp,
                                    fontWeight = FontWeight.Light
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Column(
                                    modifier = Modifier.height(bandHeight),
                                    verticalArrangement = Arrangement.SpaceBetween,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    if (bleConnected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bluetooth,
                                            contentDescription = null,
                                            tint = Color(0xFFE2F1FF),
                                            modifier = Modifier.size(bleIconSize)
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.size(bleIconSize))
                                    }
                                    TekoText(
                                        text = "W",
                                        color = Color(0xFFE2E8F0),
                                        fontSize = bigWSp,
                                        fontWeight = FontWeight.Light
                                    )
                                }
                            }

                            Image(
                                painter = painterResource(id = R.drawable.ic_cuktech_10_ultra_logo),
                                contentDescription = "CUKTECH 10 ULTRA",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(bandHeight)
                                    .padding(start = 12.dp)
                            )
                        }
                    }

                    // Top-right: Gold Port A
                    TftPortBlock(
                        label = "A",
                        labelColor = Color(0xFF141004),
                        telemetry = state.ports[PortId.A1]!!,
                        headerTopColor = Color(0xFFFFE055),
                        headerBottomColor = Color(0xFFE5B425),
                        bodyTopColor = Color(0xFF0D0A03),
                        bodyMidColor = Color(0xFF7D5E15),
                        bodyBottomColor = Color(0xFFCC9D26),
                        borderColor = Color(0x40FAD84B),
                        tileHeight = tileHeight,
                        modifier = Modifier.weight(1f)
                    )
                }

                // BOTTOM ROW: C1 (Orange + white text), C2 (Cyan + dark text), C3 (Cyan + dark text)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(tileHeight),
                    horizontalArrangement = Arrangement.spacedBy(gap)
                ) {
                    TftPortBlock(
                        label = "C1",
                        labelColor = Color.White,
                        telemetry = state.ports[PortId.C1]!!,
                        headerTopColor = Color(0xFFFA7324),
                        headerBottomColor = Color(0xFFD94E12),
                        bodyTopColor = Color(0xFF110602),
                        bodyMidColor = Color(0xFF852E0D),
                        bodyBottomColor = Color(0xFFD9531A),
                        borderColor = Color(0x47F26B1D),
                        tileHeight = tileHeight,
                        modifier = Modifier.weight(1f)
                    )
                    TftPortBlock(
                        label = "C2",
                        labelColor = Color(0xFF061821),
                        telemetry = state.ports[PortId.C2]!!,
                        headerTopColor = Color(0xFF3BEBFF),
                        headerBottomColor = Color(0xFF16C8EC),
                        bodyTopColor = Color(0xFF030E14),
                        bodyMidColor = Color(0xFF0B6A87),
                        bodyBottomColor = Color(0xFF17A8D1),
                        borderColor = Color(0x472DE0FF),
                        tileHeight = tileHeight,
                        modifier = Modifier.weight(1f)
                    )
                    TftPortBlock(
                        label = "C3",
                        labelColor = Color(0xFF061821),
                        telemetry = state.ports[PortId.C3]!!,
                        headerTopColor = Color(0xFF3BEBFF),
                        headerBottomColor = Color(0xFF16C8EC),
                        bodyTopColor = Color(0xFF030E14),
                        bodyMidColor = Color(0xFF0B6A87),
                        bodyBottomColor = Color(0xFF17A8D1),
                        borderColor = Color(0x472DE0FF),
                        tileHeight = tileHeight,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TftPortBlock(
    label: String,
    labelColor: Color,
    telemetry: PortTelemetry,
    headerTopColor: Color,
    headerBottomColor: Color,
    bodyTopColor: Color,
    bodyMidColor: Color,
    bodyBottomColor: Color,
    borderColor: Color,
    tileHeight: Dp,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val headerHeight = tileHeight * 0.34f
    val headerLabelSp = with(density) { ((tileHeight * 0.185f).toPx() / 0.665f).toSp() }
    val portWattSp = with(density) { ((tileHeight * 0.255f).toPx() / 0.665f).toSp() }
    val portWSp = with(density) { ((tileHeight * 0.140f).toPx() / 0.665f).toSp() }
    val portVaSp = with(density) { ((tileHeight * 0.138f).toPx() / 0.665f).toSp() }

    Column(
        modifier = modifier
            .height(tileHeight)
            .clip(RoundedCornerShape(8.dp))
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to bodyTopColor,
                        0.40f to bodyTopColor,
                        0.78f to bodyMidColor,
                        1.0f to bodyBottomColor
                    )
                )
            )
            .border(0.8.dp, borderColor, RoundedCornerShape(8.dp))
    ) {
        // Rounded bright header pill matching real TFT
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 2.dp, end = 2.dp, top = 2.dp)
                .height(headerHeight)
                .clip(RoundedCornerShape(5.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(headerTopColor, headerBottomColor)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            TekoText(
                text = label,
                color = labelColor,
                fontSize = headerLabelSp,
                fontWeight = FontWeight.Normal
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(
                    start = 6.dp,
                    end = 6.dp,
                    top = tileHeight * 0.10f,
                    bottom = tileHeight * 0.08f
                ),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                val wText = if (telemetry.power <= 0.05) {
                    "0"
                } else if (telemetry.power >= 100.0) {
                    String.format(Locale.US, "%.0f", telemetry.power)
                } else {
                    String.format(Locale.US, "%.1f", telemetry.power)
                }
                TekoText(
                    text = wText,
                    color = Color.White,
                    fontSize = portWattSp,
                    fontWeight = FontWeight.Medium
                )
                TekoText(
                    text = "W",
                    color = Color(0xFFF1F5F9),
                    fontSize = portWSp,
                    fontWeight = FontWeight.Normal
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                val vText = if (telemetry.active) {
                    String.format(Locale.US, "%.1f V", telemetry.voltage)
                } else {
                    "00.0 V"
                }
                val aText = if (telemetry.active) {
                    String.format(Locale.US, "%.1f A", telemetry.current)
                } else {
                    "00.0 A"
                }
                TekoText(
                    text = vText,
                    color = Color(0xFFF8FAFC),
                    fontSize = portVaSp,
                    fontWeight = FontWeight.Normal
                )
                TekoText(
                    text = aText,
                    color = Color(0xFFF8FAFC),
                    fontSize = portVaSp,
                    fontWeight = FontWeight.Normal
                )
            }
        }
    }
}
