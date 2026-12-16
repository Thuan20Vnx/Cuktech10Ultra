package com.cuktech.ultra.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cuktech.ultra.data.BackgroundPreset
import com.cuktech.ultra.ui.theme.CuktechColors
import com.cuktech.ultra.ui.theme.LocalCuktechPalette
import kotlin.math.roundToInt

@Composable
fun AmbientGlassBackground(
    preset: BackgroundPreset = BackgroundPreset.LIQUID_GLASS,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val p = LocalCuktechPalette.current
    val baseColors = when (preset) {
        BackgroundPreset.PURE_WHITE -> if (p.isDark) {
            listOf(Color(0xFF090D14), Color(0xFF0B1019), Color(0xFF090D14))
        } else {
            listOf(Color(0xFFFFFFFF), Color(0xFFFFFFFF), Color(0xFFFAFCFF))
        }
        BackgroundPreset.ICE_GLASS -> if (p.isDark) {
            listOf(Color(0xFF0A1222), Color(0xFF0E1729), Color(0xFF0C1324))
        } else {
            listOf(CuktechColors.IceMist, CuktechColors.PearlCanvas, CuktechColors.MistLavender)
        }
        BackgroundPreset.SOFT_MINT -> if (p.isDark) {
            listOf(Color(0xFF081714), Color(0xFF0B1E1A), Color(0xFF0A1815))
        } else {
            listOf(Color(0xFFE6F7F0), Color(0xFFF3FBF8), Color(0xFFE9F5F2))
        }
        BackgroundPreset.WARM_SAND -> if (p.isDark) {
            listOf(Color(0xFF17130E), Color(0xFF1C1712), Color(0xFF14110D))
        } else {
            listOf(Color(0xFFFAF5EC), Color(0xFFFDFBF7), Color(0xFFF5EFE4))
        }
        BackgroundPreset.LIQUID_GLASS -> if (p.isDark) {
            listOf(Color(0xFF050B18), Color(0xFF0A1429), Color(0xFF071222))
        } else {
            listOf(Color(0xFFDCEBFF), Color(0xFFEDE8FF), Color(0xFFD9F6FF))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = baseColors))
    ) {
        if (preset == BackgroundPreset.LIQUID_GLASS) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                if (p.isDark) Color(0x4838BDF8) else Color(0x8038BDF8),
                                Color.Transparent
                            ),
                            center = Offset(920f, 220f),
                            radius = 760f
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                if (p.isDark) Color(0x44818CF8) else Color(0x66A78BFA),
                                Color.Transparent
                            ),
                            center = Offset(140f, 920f),
                            radius = 780f
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                if (p.isDark) Color(0x382DD4BF) else Color(0x602DD4BF),
                                Color.Transparent
                            ),
                            center = Offset(960f, 1780f),
                            radius = 800f
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                if (p.isDark) Color(0x36007AFF) else Color(0x52007AFF),
                                Color.Transparent
                            ),
                            center = Offset(220f, 2200f),
                            radius = 740f
                        )
                    )
            )
        } else if (preset != BackgroundPreset.PURE_WHITE) {
            val topGlow = when (preset) {
                BackgroundPreset.ICE_GLASS -> if (p.isDark) Color(0x2838BDF8) else Color(0x5538BDF8)
                BackgroundPreset.SOFT_MINT -> if (p.isDark) Color(0x2434C759) else Color(0x4034C759)
                BackgroundPreset.WARM_SAND -> if (p.isDark) Color(0x22FF9500) else Color(0x30FFB84D)
                else -> Color.Transparent
            }
            val bottomGlow = when (preset) {
                BackgroundPreset.ICE_GLASS -> if (p.isDark) Color(0x22007AFF) else Color(0x33007AFF)
                BackgroundPreset.SOFT_MINT -> if (p.isDark) Color(0x1E007AFF) else Color(0x2638BDF8)
                BackgroundPreset.WARM_SAND -> if (p.isDark) Color(0x18F59E0B) else Color(0x22F59E0B)
                else -> Color.Transparent
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(topGlow, Color.Transparent),
                            center = Offset(900f, 180f),
                            radius = 700f
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(bottomGlow, Color.Transparent),
                            center = Offset(140f, 1850f),
                            radius = 780f
                        )
                    )
            )
        }
        content()
    }
}

/**
 * Sticky top header with Gemini-style progressive scroll fade.
 */
@Composable
fun StickyFadeHeaderScaffold(
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 112.dp,
    content: LazyListScope.() -> Unit
) {
    val p = LocalCuktechPalette.current
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    var headerHeightPx by remember { mutableIntStateOf(0) }

    val scrollProgress by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / 48f).coerceIn(0f, 1f)
        }
    }
    val fadeStrength by animateFloatAsState(
        targetValue = scrollProgress,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "headerFadeStrength"
    )

    val topPaddingDp = with(density) { headerHeightPx.toDp() }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    if (fadeStrength > 0.01f && headerHeightPx > 0) {
                        val fadeStartY = (headerHeightPx * 0.90f).coerceAtLeast(0f)
                        val fadeEndY = headerHeightPx + 32.dp.toPx()
                        val minAlpha = 1f - fadeStrength
                        val maskBrush = Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = minAlpha),
                            (fadeStartY / size.height).coerceIn(0f, 0.9f) to Color.Black.copy(alpha = minAlpha),
                            (fadeEndY / size.height).coerceIn(0.01f, 1f) to Color.Black,
                            1f to Color.Black
                        )
                        drawRect(brush = maskBrush, blendMode = BlendMode.DstIn)
                    }
                },
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = if (headerHeightPx > 0) topPaddingDp + 6.dp else 96.dp,
                bottom = bottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )

        // Pinned top header overlay
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .onGloballyPositioned { coords ->
                    if (coords.size.height > 0 && coords.size.height != headerHeightPx) {
                        headerHeightPx = coords.size.height
                    }
                }
                .background(
                    Brush.verticalGradient(
                        0f to p.headerFadeColor.copy(alpha = 0.86f * fadeStrength),
                        0.72f to p.headerFadeColor.copy(alpha = 0.58f * fadeStrength),
                        1f to Color.Transparent
                    )
                )
                .statusBarsPadding()
                .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 10.dp)
        ) {
            header()
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    highlightBorder: Boolean = false,
    containerColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val p = LocalCuktechPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = if (highlightBorder) {
        Brush.linearGradient(
            colors = listOf(CuktechColors.AppleBlue, CuktechColors.SkyCyan)
        )
    } else if (p.isLiquidGlass) {
        if (p.isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0x70E0F2FE),
                    Color(0x3893C5FD),
                    Color(0x28A78BFA),
                    Color(0x4038BDF8)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xCCFFFFFF),
                    Color(0x5538BDF8),
                    Color(0xAAFFFFFF)
                )
            )
        }
    } else if (p.isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color(0x33FFFFFF),
                Color(0x1AFFFFFF),
                Color(0x14007AFF)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                p.cardBorder,
                p.cardBorder.copy(alpha = 0.7f),
                Color(0x22007AFF)
            )
        )
    }

    Surface(
        modifier = modifier
            .shadow(
                elevation = if (p.isDark) 8.dp else 10.dp,
                shape = shape,
                ambientColor = if (p.isDark) Color(0x44000000) else Color(0x16007AFF),
                spotColor = if (p.isDark) Color(0x44000000) else Color(0x120051D5)
            )
            .clip(shape)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        shape = shape,
        color = containerColor ?: if (highlightBorder) p.cardHighlightBg else p.cardBg,
        border = BorderStroke(if (highlightBorder) 1.5.dp else 1.dp, borderBrush)
    ) {
        content()
    }
}

@Composable
fun GlassPillBadge(
    text: String,
    accentColor: Color = CuktechColors.AppleBlue,
    dotColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val p = LocalCuktechPalette.current
    val isNeutral = accentColor == CuktechColors.MutedSteel || accentColor == p.muted || accentColor == p.ink
    val pillBg = when {
        isNeutral -> p.softBlueSurface
        accentColor == CuktechColors.AppleBlue -> p.softBlueSurface
        accentColor == CuktechColors.EmeraldActive -> p.softGreenSurface
        else -> if (p.isDark) {
            accentColor.copy(alpha = 0.22f).compositeOver(p.cardBg)
        } else {
            accentColor.copy(alpha = 0.14f).compositeOver(Color.White)
        }
    }
    val labelColor = when {
        isNeutral -> if (p.isDark) Color(0xFF93C5FD) else CuktechColors.AppleBlue
        p.isDark -> lerp(accentColor, Color.White, 0.34f)
        accentColor == CuktechColors.EmeraldActive -> Color(0xFF16A34A)
        accentColor == CuktechColors.AmberCaution -> Color(0xFFD97706)
        else -> accentColor
    }
    val effectiveDot = dotColor?.let {
        if (it == CuktechColors.MutedSteel) labelColor.copy(alpha = 0.72f) else it
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = pillBg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (effectiveDot != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(effectiveDot)
                )
            }
            Text(
                text = text,
                color = labelColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AppleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalCuktechPalette.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) CuktechColors.AppleBlue else p.switchOffTrack,
        label = "switchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 2.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "switchThumb"
    )

    Box(
        modifier = modifier
            .width(48.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .shadow(3.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

data class LiquidNavItem(
    val title: String,
    val icon: ImageVector
)

/**
 * Honor MagicOS 11 / iOS 26 Liquid Glass Floating Dock — preset-synced & stutter-free.
 */
@Composable
fun LiquidGlassBottomBar(
    items: List<LiquidNavItem>,
    selectedIndex: Int,
    pagerPositionProvider: () -> Float = { selectedIndex.toFloat() },
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val view = LocalView.current
    val mainItems = if (items.size > 1) items.dropLast(1) else items
    val detachedItem = if (items.size > 1) items.last() else null
    val detachedIndex = items.lastIndex

    var isDragging by remember { mutableStateOf(false) }
    var dragIndexFloat by remember { mutableFloatStateOf(selectedIndex.coerceAtMost(mainItems.lastIndex).toFloat()) }

    fun triggerHaptic() {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    val pillScale by animateFloatAsState(
        targetValue = if (isDragging) 1.025f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
        label = "liquidPillScale"
    )

    val p = LocalCuktechPalette.current
    val glassSurfaceBrush = remember(p.dockTop, p.dockMid, p.dockBottom) {
        Brush.verticalGradient(
            colors = listOf(p.dockTop, p.dockMid, p.dockBottom)
        )
    }
    val glassRimBrush = remember(p.isDark, p.isLiquidGlass, p.cardBorder) {
        if (p.isLiquidGlass) {
            if (p.isDark) {
                Brush.verticalGradient(
                    colors = listOf(Color(0x77E0F2FE), Color(0x3838BDF8), Color(0x22A78BFA))
                )
            } else {
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFFFFF), Color(0xDDFFFFFF), Color(0x6638BDF8))
                )
            }
        } else if (p.isDark) {
            Brush.verticalGradient(
                colors = listOf(Color(0x44FFFFFF), Color(0x22FFFFFF), Color(0x11000000))
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(Color(0xFFFFFFFF), p.cardBorder, p.cardBorder.copy(alpha = 0.55f))
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        p.dockScrim.copy(alpha = 0.55f),
                        p.dockScrim.copy(alpha = 0.90f)
                    )
                )
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(60.dp)
                    .graphicsLayer {
                        scaleX = pillScale
                        scaleY = pillScale
                    }
                    .shadow(
                        elevation = 16.dp,
                        shape = RoundedCornerShape(50),
                        ambientColor = Color(0x2A0F172A),
                        spotColor = Color(0x280F172A)
                    ),
                shape = RoundedCornerShape(50),
                color = Color.Transparent,
                border = BorderStroke(width = 1.25.dp, brush = glassRimBrush)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(glassSurfaceBrush)
                        .padding(horizontal = 5.dp, vertical = 5.dp)
                ) {
                    val mainCount = mainItems.size.coerceAtLeast(1)
                    val slotPx = with(LocalDensity.current) { (maxWidth / mainCount).toPx() }

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(mainCount) {
                                detectHorizontalDragGestures(
                                    onDragStart = { offset ->
                                        isDragging = true
                                        dragIndexFloat = (offset.x / slotPx - 0.5f)
                                            .coerceIn(0f, (mainCount - 1).toFloat())
                                    },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        val prev = dragIndexFloat.roundToInt()
                                        dragIndexFloat = (dragIndexFloat + dragAmount / slotPx)
                                            .coerceIn(0f, (mainCount - 1).toFloat())
                                        if (dragIndexFloat.roundToInt() != prev) {
                                            triggerHaptic()
                                        }
                                    },
                                    onDragEnd = {
                                        val snapped = dragIndexFloat.roundToInt().coerceIn(0, mainCount - 1)
                                        isDragging = false
                                        triggerHaptic()
                                        onSelect(snapped)
                                    },
                                    onDragCancel = {
                                        isDragging = false
                                    }
                                )
                            },
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val activeMainIndex = if (isDragging) dragIndexFloat.roundToInt() else selectedIndex
                        mainItems.forEachIndexed { index, item ->
                            val selected = index == activeMainIndex
                            val chipBg by animateColorAsState(
                                targetValue = if (selected) p.softBlueSurface else Color.Transparent,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "liquidChipBg"
                            )
                            val chipBorder by animateColorAsState(
                                targetValue = if (selected) (if (p.isDark) Color(0x4438BDF8) else Color(0x99FFFFFF)) else Color.Transparent,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "liquidChipBorder"
                            )
                            val iconTint by animateColorAsState(
                                targetValue = if (selected) CuktechColors.AppleBlue else p.muted,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "liquidIconTint"
                            )
                            val iconScale by animateFloatAsState(
                                targetValue = if (selected) 1.05f else 1f,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                                label = "liquidIconScale"
                            )
                            val tabWeight by animateFloatAsState(
                                targetValue = if (selected) 2.25f else 1f,
                                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                                label = "liquidTabWeight"
                            )

                            Row(
                                modifier = Modifier
                                    .weight(tabWeight.coerceAtLeast(0.1f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(50))
                                    .background(chipBg)
                                    .border(1.dp, chipBorder, RoundedCornerShape(50))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        if (selectedIndex != index) triggerHaptic()
                                        onSelect(index)
                                    }
                                    .padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = iconTint,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        }
                                )
                                AnimatedVisibility(
                                    visible = selected,
                                    enter = expandHorizontally(
                                        animationSpec = spring(
                                            dampingRatio = 0.85f,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    ) + fadeIn(),
                                    exit = shrinkHorizontally(
                                        animationSpec = spring(
                                            dampingRatio = 0.85f,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    ) + fadeOut()
                                ) {
                                    Text(
                                        text = item.title,
                                        color = CuktechColors.AppleBlue,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(start = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (detachedItem != null) {
                val isSettingsSelected = selectedIndex == detachedIndex
                val sqTint by animateColorAsState(
                    targetValue = if (isSettingsSelected) CuktechColors.AppleBlue else p.muted,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "liquidSqTint"
                )
                val sqInnerTint by animateColorAsState(
                    targetValue = if (isSettingsSelected) p.softBlueSurface else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "liquidSqInnerTint"
                )
                val gearRot by animateFloatAsState(
                    targetValue = if (isSettingsSelected) 45f else 0f,
                    animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
                    label = "liquidGearRot"
                )
                val sqScale by animateFloatAsState(
                    targetValue = if (isSettingsSelected) 1.04f else 1f,
                    animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
                    label = "liquidSqScale"
                )

                Surface(
                    modifier = Modifier
                        .size(60.dp)
                        .graphicsLayer {
                            scaleX = sqScale
                            scaleY = sqScale
                        }
                        .shadow(
                            elevation = 16.dp,
                            shape = CircleShape,
                            ambientColor = Color(0x2A0F172A),
                            spotColor = Color(0x260F172A)
                        ),
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = 1.25.dp,
                        brush = glassRimBrush
                    ),
                    onClick = {
                        if (!isSettingsSelected) triggerHaptic()
                        onSelect(detachedIndex)
                    }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(glassSurfaceBrush)
                            .padding(5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(sqInnerTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = detachedItem.icon,
                                contentDescription = detachedItem.title,
                                tint = sqTint,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer { rotationZ = gearRot }
                            )
                        }
                    }
                }
            }
        }
    }
}
