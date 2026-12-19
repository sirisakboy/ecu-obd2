package com.sirisakboy.ecuobd2.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sirisakboy.ecuobd2.diagnostic.SensorHealth
import com.sirisakboy.ecuobd2.diagnostic.SensorReport
import com.sirisakboy.ecuobd2.ui.MainViewModel
import com.sirisakboy.ecuobd2.ui.components.CalmCard
import com.sirisakboy.ecuobd2.ui.components.CalmPrimaryButton
import com.sirisakboy.ecuobd2.ui.components.CalmProgressBar
import com.sirisakboy.ecuobd2.ui.components.CalmStatusPill
import com.sirisakboy.ecuobd2.ui.theme.*

@Composable
fun SensorCheckScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ui by viewModel.uiState.collectAsState()
    var filterMode by remember { mutableStateOf("ALL") }
    var expandedId by remember { mutableStateOf<String?>(null) }

    val normalCount = ui.sensorReports.count { it.status == SensorHealth.NORMAL }
    val degradedCount = ui.sensorReports.count { it.status == SensorHealth.DEGRADED }
    val faultCount = ui.sensorReports.count { it.status == SensorHealth.FAULT }
    val waitingCount = ui.sensorReports.count { it.status == SensorHealth.WAITING }

    val filtered = remember(ui.sensorReports, filterMode) {
        when (filterMode) {
            "ISSUE" -> ui.sensorReports.filter { it.status == SensorHealth.FAULT || it.status == SensorHealth.DEGRADED }
            "OK" -> ui.sensorReports.filter { it.status == SensorHealth.NORMAL }
            else -> ui.sensorReports
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_sensors"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Summary Card
        item {
            CalmCard(heroTint = true) {
                Text(
                    text = "ตรวจเช็กเซ็นเซอร์ทีละตัว",
                    style = MaterialTheme.typography.titleLarge,
                    color = MbText
                )
                Text(
                    text = "วินิจฉัยเบื้องต้นว่า ปกติ / เสื่อมสภาพ / เสียหาย โดยไม่ต้องถอดชุดสีให้เสียเวลา",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MbTextMuted
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HealthStatBox("ปกติ", normalCount, MbMint, Modifier.weight(1f))
                    HealthStatBox("เสื่อมสภาพ", degradedCount, MbAmber, Modifier.weight(1f))
                    HealthStatBox("เสียหาย", faultCount, MbPeach, Modifier.weight(1f))
                    HealthStatBox("รอข้อมูล", waitingCount, MbTextFaint, Modifier.weight(1f))
                }

                if (!ui.isConnected) {
                    Spacer(modifier = Modifier.height(14.dp))
                    CalmPrimaryButton(
                        text = "เชื่อมต่อ Bluetooth SPP เพื่อเริ่มตรวจ",
                        icon = Icons.Default.Bluetooth,
                        onClick = { viewModel.openDeviceSheet(context) },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "button_sensor_connect_bt"
                    )
                }
            }
        }

        // Filter Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "ALL" to "ทั้งหมด (${ui.sensorReports.size})",
                    "ISSUE" to "ต้องเช็ก (${faultCount + degradedCount})",
                    "OK" to "ปกติ ($normalCount)"
                ).forEach { (key, label) ->
                    val selected = filterMode == key
                    FilterChip(
                        selected = selected,
                        onClick = { filterMode = key },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MbLavender.copy(alpha = 0.22f),
                            selectedLabelColor = MbLavenderSoft,
                            containerColor = MbSurface,
                            labelColor = MbTextMuted
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = MbLine,
                            selectedBorderColor = MbLavenderSoft.copy(alpha = 0.55f)
                        ),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("filter_sensor_$key")
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                CalmCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircleOutline,
                            contentDescription = null,
                            tint = MbMint,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = if (filterMode == "ISSUE") "ยังไม่พบเซ็นเซอร์เสื่อมสภาพหรือเสียหาย" else "ไม่มีรายการในหมวดนี้",
                            style = MaterialTheme.typography.titleMedium,
                            color = MbText
                        )
                        Text(
                            text = "สามารถดูคู่มือวิธีเช็กของทุกตัวได้ในแท็บ 'ทั้งหมด'",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MbTextMuted
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { report ->
                SensorHealthCard(
                    report = report,
                    expanded = expandedId == report.id,
                    onToggle = {
                        expandedId = if (expandedId == report.id) null else report.id
                    }
                )
            }
        }
    }
}

@Composable
private fun HealthStatBox(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MbSurfaceSunken)
            .border(1.dp, MbLine, RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = count.toString(),
            fontFamily = JetBrainsMonoFont,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
            color = if (count > 0) color else MbTextFaint
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MbTextMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun SensorHealthCard(
    report: SensorReport,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val (color, icon) = statusStyle(report.status)
    CalmCard(
        modifier = Modifier
            .clickable { onToggle() }
            .testTag("sensor_card_${report.id}"),
        borderColor = when (report.status) {
            SensorHealth.FAULT -> MbPeach.copy(alpha = 0.45f)
            SensorHealth.DEGRADED -> MbAmber.copy(alpha = 0.4f)
            else -> MbLine
        },
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = report.nameTh,
                        style = MaterialTheme.typography.titleMedium,
                        color = MbText
                    )
                    Text(
                        text = report.shortCode,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont),
                        color = MbTextFaint
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = report.summaryTh,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MbTextMuted
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            CalmStatusPill(label = report.status.labelTh, color = color, icon = icon)
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = report.valueText,
                    fontFamily = JetBrainsMonoFont,
                    fontWeight = FontWeight.Bold,
                    color = if (report.status == SensorHealth.WAITING) MbTextFaint else MbText,
                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum")
                )
                if (report.unit.isNotEmpty() && report.valueText != "--") {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = report.unit,
                        style = MaterialTheme.typography.labelSmall,
                        color = MbTextMuted,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
            }
            Text(
                text = "ค่ามาตรฐาน: ${report.normalRangeText}",
                style = MaterialTheme.typography.labelSmall,
                color = MbTextFaint
            )
        }

        if (report.normalizedRatio != null) {
            Spacer(modifier = Modifier.height(8.dp))
            CalmProgressBar(ratio = report.normalizedRatio, color = color)
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MbSurfaceSunken)
                    .border(1.dp, MbLine, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdviceLine(
                    icon = Icons.Default.Visibility,
                    title = "วิธีเช็กโดยไม่ถอดชุดสี",
                    body = report.checkNoDisassemblyTh,
                    tint = MbSky
                )
                AdviceLine(
                    icon = Icons.Default.Savings,
                    title = "ทริกประหยัดงบลูกค้า",
                    body = report.saveCostTipTh,
                    tint = MbMint
                )
            }
        }
    }
}

@Composable
private fun AdviceLine(
    icon: ImageVector,
    title: String,
    body: String,
    tint: Color
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .size(16.dp)
                .padding(top = 2.dp)
        )
        Column {
            Text(text = title, style = MaterialTheme.typography.labelMedium, color = tint)
            Text(text = body, style = MaterialTheme.typography.bodyMedium, color = MbTextMuted)
        }
    }
}

private fun statusStyle(status: SensorHealth): Pair<Color, ImageVector> = when (status) {
    SensorHealth.NORMAL -> MbMint to Icons.Default.CheckCircle
    SensorHealth.DEGRADED -> MbAmber to Icons.Default.WarningAmber
    SensorHealth.FAULT -> MbPeach to Icons.Default.ErrorOutline
    SensorHealth.WAITING -> MbTextFaint to Icons.Default.HourglassEmpty
}
