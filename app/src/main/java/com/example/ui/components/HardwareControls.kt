package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.ParametricEqHelper
import com.example.domain.model.ParametricBand
import com.example.ui.theme.HardwareKeyStyle
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.VerlynCharcoal
import com.example.ui.theme.VerlynEmerald
import com.example.ui.theme.VerlynEmeraldBright
import com.example.ui.theme.VerlynOutline
import com.example.ui.theme.VerlynPillWhite
import com.example.ui.theme.VerlynPillWhiteText
import com.example.ui.theme.VerlynSurfaceHigh
import com.example.ui.theme.VerlynTextSecondary
import com.example.ui.theme.VerlynZinc
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Industrial hardware module card matching the POWER_SUPPLY / AUDIO_MODE / OUTPUT_GAIN / CORE_SYSTEM grid.
 */
@Composable
fun IndustrialModuleCard(
    keyLabel: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onMoreClick: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = VerlynZinc,
        border = BorderStroke(1.dp, VerlynOutline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF151918), VerlynZinc),
                    ),
                )
                .padding(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = VerlynTextSecondary,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = keyLabel.uppercase(),
                        style = HardwareKeyStyle,
                        color = VerlynTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (onMoreClick != null) {
                    Box(
                        modifier = Modifier
                            .size(width = 32.dp, height = 24.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onMoreClick),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "Module options",
                            tint = VerlynTextSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
fun WhitePillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = VerlynPillWhite,
            contentColor = VerlynPillWhiteText,
            disabledContainerColor = VerlynSurfaceHigh,
            disabledContentColor = VerlynTextSecondary,
        ),
        contentPadding = contentPadding,
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
fun DarkOutlinedPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
) {
    OutlinedButton(
        onClick = onClick,
        shape = CircleShape,
        border = BorderStroke(1.dp, if (active) VerlynEmerald else VerlynOutline),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (active) VerlynEmerald.copy(alpha = 0.14f) else Color(0xFF0D100F),
            contentColor = if (active) Color.White else VerlynTextSecondary,
        ),
        contentPadding = contentPadding,
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
        )
    }
}

@Composable
fun HardwareLinearBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    color: Color = VerlynEmeraldBright,
    trackColor: Color = Color(0xFF222826),
    height: Dp = 4.dp,
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
    ) {
        drawRoundRect(
            color = trackColor,
            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
        )
        if (clamped > 0.005f) {
            drawRoundRect(
                color = color,
                size = Size(size.width * clamped, size.height),
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
            )
        }
    }
}

/**
 * Crisp white hardware gain slider with a vertical-bar tactile thumb matching OUTPUT_GAIN screenshot.
 */
@Composable
fun HardwareGainSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "hardware_gain_slider",
) {
    val clamped = value.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .testTag(testTag)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onValueChange(frac)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onValueChange(frac)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val midY = size.height / 2f
            val trackH = 3.dp.toPx()
            drawRoundRect(
                color = Color(0xFF2B312F),
                topLeft = Offset(0f, midY - trackH / 2f),
                size = Size(size.width, trackH),
                cornerRadius = CornerRadius(trackH, trackH),
            )
            val thumbX = (size.width * clamped).coerceIn(4.dp.toPx(), size.width - 4.dp.toPx())
            drawRoundRect(
                color = VerlynPillWhite,
                topLeft = Offset(0f, midY - trackH / 2f),
                size = Size(thumbX, trackH),
                cornerRadius = CornerRadius(trackH, trackH),
            )
            val barW = 4.dp.toPx()
            val barH = 16.dp.toPx()
            drawRoundRect(
                color = VerlynPillWhite,
                topLeft = Offset(thumbX - barW / 2f, midY - barH / 2f),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            )
        }
    }
}

/**
 * Interactive circular rotary arc-gauge dial (drag vertically to adjust) matching screenshots 3 & 4.
 */
@Composable
fun RotaryArcDial(
    label: String,
    valueText: String,
    fraction: Float,
    onFractionChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 58.dp,
    accent: Color = VerlynEmeraldBright,
    showKnobCap: Boolean = true,
    enabled: Boolean = true,
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(sizeDp)
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectVerticalDragGestures { change, dragAmount ->
                        change.consume()
                        val delta = -dragAmount / 180f
                        onFractionChange((clamped + delta).coerceIn(0f, 1f))
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeW = if (showKnobCap) 3.5.dp.toPx() else 7.dp.toPx()
                val pad = strokeW / 2f + 2.dp.toPx()
                val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                val startAngle = 135f
                val maxSweep = 270f
                val activeColor = if (enabled) accent else Color(0xFF47504D)

                drawArc(
                    color = Color(0xFF232927),
                    startAngle = startAngle,
                    sweepAngle = maxSweep,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                )
                if (clamped > 0.01f) {
                    drawArc(
                        color = activeColor,
                        startAngle = startAngle,
                        sweepAngle = maxSweep * clamped,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )
                }

                if (showKnobCap) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val knobR = size.minDimension * 0.34f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF252A28), Color(0xFF121514)),
                            center = Offset(center.x - knobR * 0.25f, center.y - knobR * 0.25f),
                            radius = knobR * 1.4f,
                        ),
                        radius = knobR,
                        center = center,
                    )
                    drawCircle(
                        color = Color(0xFF313936),
                        radius = knobR,
                        center = center,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                    val angleRad = Math.toRadians((startAngle + maxSweep * clamped).toDouble())
                    val dotStart = Offset(
                        x = center.x + (cos(angleRad) * knobR * 0.35f).toFloat(),
                        y = center.y + (sin(angleRad) * knobR * 0.35f).toFloat(),
                    )
                    val dotEnd = Offset(
                        x = center.x + (cos(angleRad) * knobR * 0.80f).toFloat(),
                        y = center.y + (sin(angleRad) * knobR * 0.80f).toFloat(),
                    )
                    drawLine(
                        color = if (enabled) Color.White else VerlynTextSecondary,
                        start = dotStart,
                        end = dotEnd,
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = VerlynTextSecondary,
            maxLines = 1,
        )
        Text(
            text = valueText,
            style = MonoCodeStyle.copy(fontSize = 10.sp),
            color = if (enabled) Color.White else VerlynTextSecondary,
            maxLines = 1,
        )
    }
}

/**
 * Luminous diagonally-striped vertical EQ fader with tactile ribbed horizontal cap matching Screenshot 4.
 */
@Composable
fun VerticalStripedEqFader(
    freqLabel: String,
    valueDb: Float,
    minDb: Float,
    maxDb: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 190.dp,
    testTag: String = "eq_fader",
) {
    val range = (maxDb - minDb).coerceAtLeast(1f)
    val frac = ((valueDb - minDb) / range).coerceIn(0f, 1f)
    val barColor = if (enabled) VerlynEmerald else Color(0xFF47504D)
    val barGlow = if (enabled) VerlynEmeraldBright else Color(0xFF5A6562)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(height)
                .testTag(testTag)
                .pointerInput(enabled, minDb, maxDb) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        val f = (1f - offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                        onValueChange(minDb + f * range)
                    }
                }
                .pointerInput(enabled, minDb, maxDb) {
                    if (!enabled) return@pointerInput
                    detectDragGestures { change, _ ->
                        change.consume()
                        val f = (1f - change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                        onValueChange(minDb + f * range)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackW = 14.dp.toPx()
                val left = (size.width - trackW) / 2f
                val capH = 20.dp.toPx()
                val usableH = (size.height - capH).coerceAtLeast(1f)
                val capTop = (1f - frac) * usableH

                // Background rail
                drawRoundRect(
                    color = Color(0xFF1A1F1D),
                    topLeft = Offset(left, capH / 2f),
                    size = Size(trackW, size.height - capH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                )

                // Active emerald gradient + diagonal stripes
                val fillTop = capTop + capH / 2f
                val fillBottom = size.height - capH / 2f
                if (fillBottom > fillTop) {
                    clipRect(left = left, top = fillTop, right = left + trackW, bottom = fillBottom) {
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(barGlow, barColor.copy(alpha = 0.72f)),
                                startY = fillTop,
                                endY = fillBottom,
                            ),
                            topLeft = Offset(left, fillTop),
                            size = Size(trackW, fillBottom - fillTop),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        )
                        // Diagonal industrial hash stripes
                        val step = 7.dp.toPx()
                        var y = fillTop - trackW
                        while (y < fillBottom + trackW) {
                            drawLine(
                                color = Color(0x33000000),
                                start = Offset(left, y + trackW),
                                end = Offset(left + trackW, y),
                                strokeWidth = 2.dp.toPx(),
                            )
                            y += step
                        }
                    }
                }

                // Tactile horizontal ribbed fader cap
                val capW = 24.dp.toPx()
                val capLeft = (size.width - capW) / 2f
                drawRoundRect(
                    color = if (enabled) VerlynPillWhite else Color(0xFF94A09C),
                    topLeft = Offset(capLeft, capTop),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                )
                listOf(0.32f, 0.50f, 0.68f).forEach { r ->
                    val ly = capTop + capH * r
                    drawLine(
                        color = Color(0xFF3E4543),
                        start = Offset(capLeft + 5.dp.toPx(), ly),
                        end = Offset(capLeft + capW - 5.dp.toPx(), ly),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = freqLabel,
            style = MonoCodeStyle.copy(fontSize = 9.sp),
            color = VerlynTextSecondary,
            maxLines = 1,
        )
    }
}

/**
 * Interactive 4-node parametric EQ graph with dark grid and numbered draggable green nodes (1-4)
 * matching Screenshot 3.
 */
@Composable
fun ParametricEqGraph(
    nodes: List<ParametricBand>,
    minGainDb: Float,
    maxGainDb: Float,
    enabled: Boolean,
    onNodeDrag: (id: Int, freqHz: Float, gainDb: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeNodeId by remember { mutableIntStateOf(-1) }
    val lineColor = if (enabled) VerlynEmeraldBright else Color(0xFF56605D)
    val gainRange = (maxGainDb - minGainDb).coerceAtLeast(1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(VerlynCharcoal)
            .border(1.dp, VerlynOutline, RoundedCornerShape(14.dp))
            .pointerInput(enabled, nodes, minGainDb, maxGainDb) {
                if (!enabled) return@pointerInput
                detectDragGestures(
                    onDragStart = { start ->
                        val padX = 20.dp.toPx()
                        val padY = 20.dp.toPx()
                        val w = (size.width - padX * 2f).coerceAtLeast(1f)
                        val h = (size.height - padY * 2f).coerceAtLeast(1f)
                        var closest = -1
                        var bestDist = Float.MAX_VALUE
                        nodes.forEach { node ->
                            val x = padX + ParametricEqHelper.freqToNormalized(node.freqHz) * w
                            val y = padY + ((maxGainDb - node.gainDb) / gainRange).coerceIn(0f, 1f) * h
                            val d = hypot(start.x - x, start.y - y)
                            if (d < bestDist && d <= 48.dp.toPx()) {
                                bestDist = d
                                closest = node.id
                            }
                        }
                        activeNodeId = closest
                    },
                    onDragEnd = { activeNodeId = -1 },
                    onDragCancel = { activeNodeId = -1 },
                ) { change, _ ->
                    if (activeNodeId == -1) return@detectDragGestures
                    change.consume()
                    val padX = 20.dp.toPx()
                    val padY = 20.dp.toPx()
                    val w = (size.width - padX * 2f).coerceAtLeast(1f)
                    val h = (size.height - padY * 2f).coerceAtLeast(1f)
                    val normX = ((change.position.x - padX) / w).coerceIn(0f, 1f)
                    val normY = ((change.position.y - padY) / h).coerceIn(0f, 1f)
                    val freq = ParametricEqHelper.normalizedToFreq(normX)
                    val gain = (maxGainDb - normY * gainRange).coerceIn(minGainDb, maxGainDb)
                    onNodeDrag(activeNodeId, freq, gain)
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val padX = 20.dp.toPx()
            val padY = 20.dp.toPx()
            val w = (size.width - padX * 2f).coerceAtLeast(1f)
            val h = (size.height - padY * 2f).coerceAtLeast(1f)
            val midY = padY + h / 2f

            // Precision grid lines
            for (i in 0..8) {
                val x = padX + (i / 8f) * w
                drawLine(
                    color = Color(0xFF1A201E),
                    start = Offset(x, padY),
                    end = Offset(x, size.height - padY),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            for (i in 0..6) {
                val y = padY + (i / 6f) * h
                drawLine(
                    color = if (i == 3) Color(0xFF2D3633) else Color(0xFF1A201E),
                    start = Offset(padX, y),
                    end = Offset(size.width - padX, y),
                    strokeWidth = if (i == 3) 1.5.dp.toPx() else 1.dp.toPx(),
                )
            }

            // Sample continuous parametric response curve
            val sampleCount = 72
            val curveFreqs = List(sampleCount) { i ->
                ParametricEqHelper.normalizedToFreq(i.toFloat() / (sampleCount - 1)).toInt()
            }
            val curveGains = ParametricEqHelper.nodesToBandGains(nodes, curveFreqs, minGainDb, maxGainDb)
            val path = Path()
            curveGains.forEachIndexed { i, g ->
                val x = padX + (i.toFloat() / (sampleCount - 1)) * w
                val y = padY + ((maxGainDb - g) / gainRange).coerceIn(0f, 1f) * h
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }

            val fill = Path().apply {
                addPath(path)
                lineTo(size.width - padX, midY)
                lineTo(padX, midY)
                close()
            }
            drawPath(
                path = fill,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.25f), Color.Transparent),
                    startY = padY,
                    endY = size.height - padY,
                ),
            )
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
            )

            // Draw draggable numbered node circles (1..4)
            nodes.forEach { node ->
                val nx = padX + ParametricEqHelper.freqToNormalized(node.freqHz) * w
                val ny = padY + ((maxGainDb - node.gainDb) / gainRange).coerceIn(0f, 1f) * h
                val isSelected = node.id == activeNodeId
                drawCircle(
                    color = lineColor.copy(alpha = if (isSelected) 0.45f else 0.20f),
                    radius = if (isSelected) 22.dp.toPx() else 17.dp.toPx(),
                    center = Offset(nx, ny),
                )
                drawCircle(
                    color = if (enabled) Color(0xFF10B981) else Color(0xFF3E4744),
                    radius = 13.dp.toPx(),
                    center = Offset(nx, ny),
                )
                drawCircle(
                    color = Color(0xFF0A0C0B),
                    radius = 13.dp.toPx(),
                    center = Offset(nx, ny),
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }
        }

        // Crisp node numbers centered over canvas circles
        androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val density = androidx.compose.ui.platform.LocalDensity.current
            val wPx = with(density) { (maxWidth - 40.dp).toPx() }.coerceAtLeast(1f)
            val hPx = with(density) { (maxHeight - 40.dp).toPx() }.coerceAtLeast(1f)
            nodes.forEach { node ->
                val xDp = with(density) { (20.dp.toPx() + ParametricEqHelper.freqToNormalized(node.freqHz) * wPx).toDp() } - 12.dp
                val yDp = with(density) { (20.dp.toPx() + ((maxGainDb - node.gainDb) / gainRange).coerceIn(0f, 1f) * hPx).toDp() } - 12.dp
                Box(
                    modifier = Modifier
                        .padding(start = xDp.coerceAtLeast(0.dp), top = yDp.coerceAtLeast(0.dp))
                        .size(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = node.id.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF050806),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
