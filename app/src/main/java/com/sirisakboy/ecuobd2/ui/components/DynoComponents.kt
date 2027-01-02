package com.sirisakboy.ecuobd2.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.BluetoothSearching
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sirisakboy.ecuobd2.diagnostic.AppLanguage
import com.sirisakboy.ecuobd2.diagnostic.tr
import com.sirisakboy.ecuobd2.ui.DynoPoint
import com.sirisakboy.ecuobd2.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CalmCard(
    modifier: Modifier = Modifier,
    heroTint: Boolean = false,
    borderColor: Color = MbLine,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val bgModifier = if (heroTint) {
        Modifier.background(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF23223D), MbSurface, Color(0xFF192233))
            ),
            shape = shape
        )
    } else {
        Modifier.background(MbSurface, shape)
    }

    Box(
        modifier = modifier
            .clip(shape)
            .then(bgModifier)
            .border(BorderStroke(1.dp, borderColor), shape)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun CalmPrimaryButton(
    text: String,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val shape = RoundedCornerShape(14.dp)
    val gradient = if (enabled) {
        Brush.linearGradient(listOf(MbLavenderGradStart, MbSky))
    } else {
        Brush.linearGradient(listOf(MbSurfaceRaised, MbSurfaceRaised))
    }
    val contentColor = if (enabled) MbOnLavender else MbTextFaint

    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(gradient, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun CalmStatusPill(
    label: String,
    color: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(13.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun LiveDynoChart(
    points: List<DynoPoint>,
    maxRpm: Float,
    maxPower: Float,
    isConnected: Boolean,
    powerLabel: String,
    onConnectPrompt: () -> Unit,
    modifier: Modifier = Modifier,
    lang: AppLanguage = AppLanguage.TH
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(shape)
            .background(MbSurfaceSunken)
            .border(1.dp, MbLine, shape)
            .testTag("dyno_chart")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 18.dp)
        ) {
            drawDynoGrid()
            if (points.size >= 2) {
                drawDynoSeries(
                    values = points.map { it.rpm },
                    maxVal = maxRpm.coerceAtLeast(1000f),
                    lineColor = MbSky,
                    fillTop = MbSky.copy(alpha = 0.24f),
                    strokeDp = 2.6f
                )
                drawDynoSeries(
                    values = points.map { it.powerIndex },
                    maxVal = maxPower.coerceAtLeast(2f),
                    lineColor = MbLavenderSoft,
                    fillTop = MbLavender.copy(alpha = 0.26f),
                    strokeDp = 2.2f
                )
            }
        }

        // Top Legend
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LegendDot("RPM", MbSky)
                LegendDot(powerLabel, MbLavenderSoft)
            }
            if (points.isNotEmpty()) {
                Text(
                    text = tr(lang, "${points.size} จุด", "${points.size} pts"),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFont,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MbTextFaint
                )
            }
        }

        // Clean empty state when waiting for real samples
        if (points.size < 2) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MbLavender.copy(alpha = 0.14f))
                        .clickable { onConnectPrompt() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.BluetoothSearching,
                        contentDescription = tr(lang, "เชื่อมต่อ Bluetooth", "Connect Bluetooth"),
                        tint = MbLavenderSoft,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = if (isConnected) {
                        tr(lang, "รอข้อมูลสด...", "Waiting for live data...")
                    } else {
                        tr(lang, "ยังไม่มีกราฟ", "No trace yet")
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MbText
                )
                Text(
                    text = if (isConnected) {
                        tr(lang, "บิดคันเร่งเบาๆ เพื่อเริ่มบันทึก", "Open throttle gently to plot")
                    } else {
                        tr(lang, "แตะเพื่อต่อ BT และเริ่มวัด", "Tap to connect BT")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MbTextMuted
                )
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MbTextMuted
        )
    }
}

private fun DrawScope.drawDynoGrid() {
    val rows = 4
    val cols = 6
    val w = size.width
    val h = size.height
    for (r in 0..rows) {
        val y = h * (r.toFloat() / rows)
        drawLine(
            color = MbGridLine,
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 1.dp.toPx()
        )
    }
    for (c in 0..cols) {
        val x = w * (c.toFloat() / cols)
        drawLine(
            color = MbGridLine.copy(alpha = 0.06f),
            start = Offset(x, 0f),
            end = Offset(x, h),
            strokeWidth = 1.dp.toPx()
        )
    }
}

private fun safeNorm(v: Float, maxVal: Float): Float =
    if (!v.isFinite() || !maxVal.isFinite() || maxVal <= 0f) 0f else (v / maxVal).coerceIn(0f, 1f)

private fun DrawScope.drawDynoSeries(
    values: List<Float>,
    maxVal: Float,
    lineColor: Color,
    fillTop: Color,
    strokeDp: Float
) {
    if (values.size < 2 || !maxVal.isFinite() || maxVal <= 0f) return
    val w = size.width
    val h = size.height
    val stepX = w / (values.size - 1).coerceAtLeast(1)

    val linePath = Path()
    val fillPath = Path()

    values.forEachIndexed { idx, v ->
        val x = idx * stepX
        val norm = safeNorm(v, maxVal)
        val y = h - (norm * (h * 0.88f)) - (h * 0.04f)
        if (idx == 0) {
            linePath.moveTo(x, y)
            fillPath.moveTo(x, h)
            fillPath.lineTo(x, y)
        } else {
            val prevX = (idx - 1) * stepX
            val prevNorm = safeNorm(values[idx - 1], maxVal)
            val prevY = h - (prevNorm * (h * 0.88f)) - (h * 0.04f)
            val midX = (prevX + x) / 2f
            linePath.cubicTo(midX, prevY, midX, y, x, y)
            fillPath.cubicTo(midX, prevY, midX, y, x, y)
        }
    }

    val lastX = (values.size - 1) * stepX
    fillPath.lineTo(lastX, h)
    fillPath.close()

    drawPath(
        path = fillPath,
        brush = Brush.verticalGradient(listOf(fillTop, Color.Transparent))
    )
    drawPath(
        path = linePath,
        color = lineColor,
        style = Stroke(width = strokeDp.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    val lastNorm = safeNorm(values.last(), maxVal)
    val lastY = h - (lastNorm * (h * 0.88f)) - (h * 0.04f)
    drawCircle(color = lineColor.copy(alpha = 0.28f), radius = 7.dp.toPx(), center = Offset(lastX, lastY))
    drawCircle(color = lineColor, radius = 3.5.dp.toPx(), center = Offset(lastX, lastY))
}

@Composable
fun CalmArcGauge(
    title: String,
    value: Float?,
    unit: String,
    min: Float,
    max: Float,
    warnStart: Float? = null,
    faultStart: Float? = null,
    accentColor: Color = MbSky,
    precision: Int = 0,
    modifier: Modifier = Modifier,
    testTag: String = "gauge_$title"
) {
    val safeMax = if (max.isFinite() && max > min) max else min + 1f
    val validValue = value?.takeIf { it.isFinite() }
    val target = (validValue ?: min).coerceIn(min, safeMax)
    val animated by animateFloatAsState(
        targetValue = target,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "calmGauge"
    )

    CalmCard(
        modifier = modifier.testTag(testTag),
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MbTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .size(124.dp)
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCalmArc(
                        value = if (validValue == null) min else animated,
                        hasData = validValue != null,
                        min = min,
                        max = safeMax,
                        warnStart = warnStart,
                        faultStart = faultStart,
                        accentColor = accentColor
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val readout = if (validValue == null) {
                        "--"
                    } else if (precision == 0) {
                        animated.toInt().toString()
                    } else {
                        "%.${precision}f".format(animated)
                    }
                    val readoutColor = when {
                        validValue == null -> MbTextFaint
                        faultStart != null && animated >= faultStart -> MbPeach
                        warnStart != null && animated >= warnStart -> MbAmber
                        else -> MbText
                    }
                    Text(
                        text = readout,
                        fontFamily = JetBrainsMonoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        color = readoutColor,
                        style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                        maxLines = 1
                    )
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.labelSmall,
                        color = MbTextMuted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawCalmArc(
    value: Float,
    hasData: Boolean,
    min: Float,
    max: Float,
    warnStart: Float?,
    faultStart: Float?,
    accentColor: Color
) {
    val stroke = 9.dp.toPx()
    val pad = stroke / 2f + 4.dp.toPx()
    val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
    val topLeft = Offset(pad, pad)
    val startAngle = 140f
    val sweepTotal = 260f

    drawArc(
        color = MbGaugeTrack,
        startAngle = startAngle,
        sweepAngle = sweepTotal,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = stroke, cap = StrokeCap.Round)
    )

    val span = (max - min).takeIf { it.isFinite() && it > 0f } ?: 1f

    if (faultStart != null && faultStart.isFinite() && faultStart < max) {
        val pct = ((faultStart - min) / span).coerceIn(0f, 1f)
        drawArc(
            color = MbPeach.copy(alpha = 0.25f),
            startAngle = startAngle + sweepTotal * pct,
            sweepAngle = sweepTotal * (1f - pct),
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
    }

    if (hasData && value.isFinite()) {
        val pct = ((value - min) / span).coerceIn(0f, 1f)
        val sweep = sweepTotal * pct
        val activeColor = when {
            faultStart != null && value >= faultStart -> MbPeach
            warnStart != null && value >= warnStart -> MbAmber
            else -> accentColor
        }
        if (sweep > 0.5f) {
            drawArc(
                color = activeColor,
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            val rad = Math.toRadians((startAngle + sweep).toDouble())
            val radius = arcSize.width / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val tip = Offset(
                center.x + radius * cos(rad).toFloat(),
                center.y + radius * sin(rad).toFloat()
            )
            drawCircle(color = activeColor.copy(alpha = 0.3f), radius = 6.dp.toPx(), center = tip)
            drawCircle(color = MbText, radius = 2.5.dp.toPx(), center = tip)
        }
    }
}

@Composable
fun CalmMetricTile(
    labelTh: String,
    valueText: String,
    unit: String,
    icon: ImageVector,
    accentColor: Color = MbSky,
    hintText: String? = null,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(MbSurface)
            .border(1.dp, MbLine, shape)
            .padding(horizontal = 13.dp, vertical = 12.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = labelTh,
                    style = MaterialTheme.typography.labelSmall,
                    color = MbTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = icon,
                    contentDescription = labelTh,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = valueText,
                    fontFamily = JetBrainsMonoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = if (valueText == "--") MbTextFaint else MbText,
                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum")
                )
                if (unit.isNotEmpty() && valueText != "--") {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.labelSmall,
                        color = MbTextMuted,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
            }
            if (hintText != null) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = hintText,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun CalmProgressBar(
    ratio: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
    ) {
        drawRoundRect(
            color = MbGaugeTrack,
            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
            size = size
        )
        val clamped = ratio.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
        if (clamped > 0f) {
            drawRoundRect(
                color = color,
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                size = Size(size.width * clamped, size.height)
            )
        }
    }
}
