package com.sirisakboy.ecuobd2.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sirisakboy.ecuobd2.diagnostic.AppLanguage
import com.sirisakboy.ecuobd2.diagnostic.SensorGroup
import com.sirisakboy.ecuobd2.diagnostic.SensorHealth
import com.sirisakboy.ecuobd2.diagnostic.SensorReport
import com.sirisakboy.ecuobd2.diagnostic.tr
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
    val lang = ui.language
    var filterKey by remember { mutableStateOf("ALL") }
    var isGridView by remember { mutableStateOf(false) }
    var expandedId by remember { mutableStateOf<String?>(null) }
    var selectedGridReport by remember { mutableStateOf<SensorReport?>(null) }

    val normalCount = ui.sensorReports.count { it.status == SensorHealth.NORMAL }
    val degradedCount = ui.sensorReports.count { it.status == SensorHealth.DEGRADED }
    val faultCount = ui.sensorReports.count { it.status == SensorHealth.FAULT }
    val waitingCount = ui.sensorReports.count { it.status == SensorHealth.WAITING }

    val availableGroups = remember(ui.sensorReports) {
        ui.sensorReports.map { it.group }.distinct()
    }

    val filtered = remember(ui.sensorReports, filterKey) {
        when (filterKey) {
            "ALL" -> ui.sensorReports
            "ISSUE" -> ui.sensorReports.filter { it.status == SensorHealth.FAULT || it.status == SensorHealth.DEGRADED }
            "OK" -> ui.sensorReports.filter { it.status == SensorHealth.NORMAL }
            else -> ui.sensorReports.filter { it.group.name == filterKey }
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(
                                lang,
                                "เช็กเซ็นเซอร์ครบ ${ui.sensorReports.size} รายการ",
                                "Check all ${ui.sensorReports.size} sensors"
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            color = MbText
                        )
                        Text(
                            text = tr(
                                lang,
                                "ตรวจทั้งแรงดันดิบ สวิตช์ขาตั้ง ปั๊มติ๊ก รีเลย์สตาร์ท โดยไม่ต้องถอดชุดสี",
                                "Raw voltages, switches, fuel pump & relays without removing fairings"
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MbTextMuted
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = { isGridView = !isGridView },
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(MbSurfaceSunken)
                            .border(1.dp, MbLine, RoundedCornerShape(12.dp))
                            .testTag("button_toggle_sensor_view")
                    ) {
                        Icon(
                            imageVector = if (isGridView) Icons.Default.ViewAgenda else Icons.Default.GridView,
                            contentDescription = if (isGridView) {
                                tr(lang, "สลับเป็นการ์ดละเอียด", "Switch to detail cards")
                            } else {
                                tr(lang, "สลับเป็นตาราง Live Dashboard", "Switch to Live Dashboard grid")
                            },
                            tint = MbSky
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HealthStatBox(SensorHealth.NORMAL.label(lang), normalCount, MbMint, Modifier.weight(1f))
                    HealthStatBox(SensorHealth.DEGRADED.label(lang), degradedCount, MbAmber, Modifier.weight(1f))
                    HealthStatBox(SensorHealth.FAULT.label(lang), faultCount, MbPeach, Modifier.weight(1f))
                    HealthStatBox(SensorHealth.WAITING.label(lang), waitingCount, MbTextFaint, Modifier.weight(1f))
                }

                if (!ui.isConnected) {
                    Spacer(modifier = Modifier.height(14.dp))
                    CalmPrimaryButton(
                        text = tr(
                            lang,
                            "เชื่อมต่อ Bluetooth SPP เพื่อเริ่มตรวจ",
                            "Connect Bluetooth SPP to start"
                        ),
                        icon = Icons.Default.Bluetooth,
                        onClick = { viewModel.openDeviceSheet(context) },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "button_sensor_connect_bt"
                    )
                }
            }
        }

        // Scrollable Status & Group Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val baseChips = listOf(
                    "ALL" to tr(lang, "ทั้งหมด (${ui.sensorReports.size})", "All (${ui.sensorReports.size})"),
                    "ISSUE" to tr(lang, "ต้องเช็ก (${faultCount + degradedCount})", "Needs Check (${faultCount + degradedCount})"),
                    "OK" to tr(lang, "ปกติ ($normalCount)", "Normal ($normalCount)")
                ) + availableGroups.map { it.name to it.label(lang) }

                baseChips.forEach { (key, label) ->
                    val selected = filterKey == key
                    FilterChip(
                        selected = selected,
                        onClick = { filterKey = key },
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
                            text = if (filterKey == "ISSUE") {
                                tr(lang, "ยังไม่พบเซ็นเซอร์เสื่อมสภาพหรือเสียหาย", "No degraded or faulty sensors yet")
                            } else {
                                tr(lang, "ไม่มีรายการในหมวดนี้", "No sensors in this group")
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MbText
                        )
                        Text(
                            text = tr(
                                lang,
                                "แตะ 'ทั้งหมด' เพื่อดูรายการและวิธีตรวจโดยไม่รื้อแฟริ่ง",
                                "Tap 'All' to view items and fairing-safe check tips"
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MbTextMuted
                        )
                    }
                }
            }
        } else if (isGridView) {
            // Compact Live_Dashboard 2-column matrix inspired by the user's reference photo
            val rows = filtered.chunked(2)
            items(rows) { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { report ->
                        CompactSensorTile(
                            report = report,
                            lang = lang,
                            onClick = { selectedGridReport = report },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { report ->
                SensorHealthCard(
                    report = report,
                    lang = lang,
                    expanded = expandedId == report.id,
                    onToggle = {
                        expandedId = if (expandedId == report.id) null else report.id
                    }
                )
            }
        }
    }

    // Detail dialog when tapping a compact grid tile
    selectedGridReport?.let { rep ->
        val (color, icon) = statusStyle(rep.status)
        AlertDialog(
            onDismissRequest = { selectedGridReport = null },
            containerColor = MbSurface,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rep.name(lang), style = MaterialTheme.typography.titleLarge, color = MbText)
                        Text(
                            text = "${rep.shortCode} • ${rep.group.label(lang)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MbTextFaint
                        )
                    }
                    CalmStatusPill(label = rep.status.label(lang), color = color, icon = icon)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = rep.valueText,
                            fontFamily = JetBrainsMonoFont,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                            color = color
                        )
                        if (rep.unit.isNotEmpty() && rep.valueText != "--") {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(rep.unit, style = MaterialTheme.typography.labelMedium, color = MbTextMuted)
                        }
                    }
                    Text(
                        text = tr(lang, "ค่ามาตรฐาน: ${rep.normalRange(lang)}", "Normal range: ${rep.normalRange(lang)}"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MbTextFaint
                    )
                    Text(rep.summary(lang), style = MaterialTheme.typography.bodyMedium, color = MbText)
                    HorizontalDivider(color = MbLine)
                    AdviceLine(
                        icon = Icons.Default.Visibility,
                        title = tr(lang, "วิธีเช็กโดยไม่ถอดชุดสี", "Fairing-safe check"),
                        body = rep.checkNoDisassembly(lang),
                        tint = MbSky
                    )
                    AdviceLine(
                        icon = Icons.Default.Savings,
                        title = tr(lang, "ทริกประหยัดงบลูกค้า", "Budget-saving repair hint"),
                        body = rep.saveCostTip(lang),
                        tint = MbMint
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedGridReport = null }) {
                    Text(tr(lang, "ปิด", "Close"), color = MbLavenderSoft)
                }
            }
        )
    }
}

@Composable
private fun CompactSensorTile(
    report: SensorReport,
    lang: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (color, icon) = statusStyle(report.status)
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(MbSurface)
            .border(
                width = 1.dp,
                color = when (report.status) {
                    SensorHealth.FAULT -> MbPeach.copy(alpha = 0.5f)
                    SensorHealth.DEGRADED -> MbAmber.copy(alpha = 0.45f)
                    else -> MbLine
                },
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("grid_sensor_${report.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = report.shortCode,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont),
                color = MbSky,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = icon,
                contentDescription = report.status.label(lang),
                tint = color,
                modifier = Modifier.size(14.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = report.name(lang),
            style = MaterialTheme.typography.labelSmall,
            color = MbTextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = report.valueText,
                fontFamily = JetBrainsMonoFont,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = if (report.status == SensorHealth.WAITING) MbTextFaint else MbText,
                maxLines = 1
            )
            if (report.unit.isNotEmpty() && report.valueText != "--") {
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = report.unit,
                    style = MaterialTheme.typography.labelSmall,
                    color = MbTextFaint,
                    maxLines = 1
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
    lang: AppLanguage,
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
                        text = report.name(lang),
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
                    text = report.summary(lang),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MbTextMuted
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            CalmStatusPill(label = report.status.label(lang), color = color, icon = icon)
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
                text = tr(lang, "มาตรฐาน: ${report.normalRange(lang)}", "Spec: ${report.normalRange(lang)}"),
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
                    title = tr(lang, "วิธีเช็กโดยไม่ถอดชุดสี", "Fairing-safe check"),
                    body = report.checkNoDisassembly(lang),
                    tint = MbSky
                )
                AdviceLine(
                    icon = Icons.Default.Savings,
                    title = tr(lang, "ทริกประหยัดงบลูกค้า", "Budget-saving repair hint"),
                    body = report.saveCostTip(lang),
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
