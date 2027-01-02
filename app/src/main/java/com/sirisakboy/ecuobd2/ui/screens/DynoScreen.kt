package com.sirisakboy.ecuobd2.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sirisakboy.ecuobd2.diagnostic.SensorHealth
import com.sirisakboy.ecuobd2.diagnostic.VehicleCatalog
import com.sirisakboy.ecuobd2.diagnostic.VehicleCategory
import com.sirisakboy.ecuobd2.diagnostic.tr
import com.sirisakboy.ecuobd2.ui.MainViewModel
import com.sirisakboy.ecuobd2.ui.components.*
import com.sirisakboy.ecuobd2.ui.theme.*

@Composable
fun DynoScreen(
    viewModel: MainViewModel,
    onOpenSensorsTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ui by viewModel.uiState.collectAsState()
    val obd by viewModel.obdState.collectAsState()
    val ebike by viewModel.ebikeState.collectAsState()
    val isMoto = ui.category == VehicleCategory.MOTO_ASIAN
    val isMetric = ui.unit == "metric"
    val lang = ui.language

    val faultCount = ui.sensorReports.count { it.status == SensorHealth.FAULT }
    val degradedCount = ui.sensorReports.count { it.status == SensorHealth.DEGRADED }
    val normalCount = ui.sensorReports.count { it.status == SensorHealth.NORMAL }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_dyno"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Compact Vehicle Mode & Profile Selector (BT toggle lives globally in TopAppBar)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MbSurface)
                        .border(1.dp, MbLine, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    VehicleCategory.entries.forEach { cat ->
                        val selected = ui.category == cat
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) MbSurfaceRaised else Color.Transparent)
                                .border(
                                    width = if (selected) 1.dp else 0.dp,
                                    color = if (selected) MbLavenderSoft.copy(alpha = 0.45f) else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { viewModel.selectCategory(cat) }
                                .testTag("category_${cat.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (cat == VehicleCategory.MOTO_ASIAN) Icons.Default.TwoWheeler else Icons.Default.ElectricBolt,
                                    contentDescription = cat.label(lang),
                                    tint = if (selected) MbLavenderSoft else MbTextMuted,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = cat.label(lang),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MbText else MbTextMuted,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VehicleCatalog.byCategory(ui.category).forEach { profile ->
                        val active = profile.id == ui.selectedProfile.id
                        FilterChip(
                            selected = active,
                            onClick = { viewModel.selectProfile(profile) },
                            label = {
                                Text(
                                    text = profile.shortName,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MbLavender.copy(alpha = 0.22f),
                                selectedLabelColor = MbLavenderSoft,
                                containerColor = MbSurface,
                                labelColor = MbTextMuted
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = active,
                                borderColor = MbLine,
                                selectedBorderColor = MbLavenderSoft.copy(alpha = 0.55f)
                            ),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        // 2. Hero Live Dyno Graph + Peaks
        item {
            CalmCard(heroTint = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = tr(lang, "ไดโน่สด", "Live Dyno"),
                            style = MaterialTheme.typography.titleLarge,
                            color = MbText
                        )
                        if (ui.isConnected) {
                            CalmStatusPill(
                                label = if (ui.isRecordingDyno) tr(lang, "บันทึก", "REC") else tr(lang, "พัก", "PAUSE"),
                                color = if (ui.isRecordingDyno) MbMint else MbAmber
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isMoto) {
                            TextButton(
                                onClick = { viewModel.toggleUnit() },
                                modifier = Modifier.testTag("button_unit_toggle")
                            ) {
                                Text(
                                    text = if (isMetric) "km/h · °C" else "mph · °F",
                                    color = MbSky,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        IconButton(
                            onClick = { viewModel.toggleDynoRecording() },
                            modifier = Modifier.testTag("button_dyno_record")
                        ) {
                            Icon(
                                imageVector = if (ui.isRecordingDyno) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                                contentDescription = if (ui.isRecordingDyno) {
                                    tr(lang, "พักกราฟ", "Pause trace")
                                } else {
                                    tr(lang, "บันทึกต่อ", "Resume trace")
                                },
                                tint = if (ui.isRecordingDyno) MbMint else MbTextMuted
                            )
                        }
                        IconButton(
                            onClick = { viewModel.clearDynoTrace() },
                            modifier = Modifier.testTag("button_dyno_clear")
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = tr(lang, "ล้างกราฟ", "Clear trace"),
                                tint = MbTextMuted
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                LiveDynoChart(
                    points = ui.dynoPoints,
                    maxRpm = ui.selectedProfile.maxRpm,
                    maxPower = if (isMoto) 18f else 6f,
                    isConnected = ui.isConnected,
                    powerLabel = if (isMoto) tr(lang, "โหลด", "Load") else "kW",
                    onConnectPrompt = { viewModel.openDeviceSheet(context) },
                    lang = lang
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PeakChip(
                        label = "PEAK RPM",
                        value = if (ui.peakRpm > 0f) "%.0f".format(ui.peakRpm) else "--",
                        unit = "",
                        color = MbSky,
                        modifier = Modifier.weight(1f)
                    )
                    PeakChip(
                        label = "PEAK SPD",
                        value = if (ui.peakSpeedKmh > 0f) {
                            val sp = if (isMetric) ui.peakSpeedKmh else ui.peakSpeedKmh * 0.621371f
                            "%.0f".format(sp)
                        } else "--",
                        unit = if (isMetric) "km/h" else "mph",
                        color = MbMint,
                        modifier = Modifier.weight(1f)
                    )
                    PeakChip(
                        label = if (isMoto) "PEAK LOAD" else "PEAK kW",
                        value = if (ui.peakPower > 0f) "%.1f".format(ui.peakPower) else "--",
                        unit = if (isMoto) "idx" else "kW",
                        color = MbLavenderSoft,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3. Dual Arc Gauges
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val rpmVal: Float? = if (isMoto) {
                    if (obd.hasReceivedData) obd.rpm else null
                } else {
                    if (ebike.hasReceivedData) ebike.rpm else null
                }
                CalmArcGauge(
                    title = if (isMoto) "RPM" else tr(lang, "รอบมอเตอร์", "Motor RPM"),
                    value = rpmVal,
                    unit = "rpm",
                    min = 0f,
                    max = ui.selectedProfile.maxRpm,
                    warnStart = ui.selectedProfile.redlineRpm * 0.85f,
                    faultStart = ui.selectedProfile.redlineRpm,
                    accentColor = MbSky,
                    modifier = Modifier.weight(1f),
                    testTag = "gauge_rpm"
                )

                if (isMoto) {
                    val speedVal = if (obd.hasReceivedData) {
                        if (isMetric) obd.speedKmh else obd.speedKmh * 0.621371f
                    } else null
                    CalmArcGauge(
                        title = tr(lang, "ความเร็ว", "Speed"),
                        value = speedVal,
                        unit = if (isMetric) "km/h" else "mph",
                        min = 0f,
                        max = if (isMetric) ui.selectedProfile.maxSpeedKmh else ui.selectedProfile.maxSpeedKmh * 0.62f,
                        accentColor = MbMint,
                        modifier = Modifier.weight(1f),
                        testTag = "gauge_speed"
                    )
                } else {
                    val nom = ui.selectedProfile.nominalVoltage
                    CalmArcGauge(
                        title = tr(lang, "แบตแพ็ก", "Pack Volt"),
                        value = if (ebike.hasReceivedData) ebike.packVoltage else null,
                        unit = "V",
                        min = nom * 0.65f,
                        max = nom * 1.25f,
                        faultStart = nom * 1.20f,
                        accentColor = MbLavenderSoft,
                        precision = 1,
                        modifier = Modifier.weight(1f),
                        testTag = "gauge_voltage"
                    )
                }
            }
        }

        // 4. Compact 4-Metric Quick Glance (no duplicate full sensor list)
        item {
            CalmCard(contentPadding = PaddingValues(12.dp)) {
                if (isMoto) {
                    val ect = if (isMetric) obd.coolantC else obd.coolantC * 9f / 5f + 32f
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompactStat("TPS", if (obd.hasReceivedData) "%.0f".format(obd.throttlePct) else "--", "%", MbSky, Modifier.weight(1f))
                        CompactStat(tr(lang, "แบต", "VOLT"), if (obd.hasReceivedData) "%.1f".format(obd.voltage) else "--", "V", if (obd.hasReceivedData && obd.voltage < 12.2f) MbAmber else MbMint, Modifier.weight(1f))
                        CompactStat("ECT", if (obd.hasReceivedData) "%.0f".format(ect) else "--", if (isMetric) "°C" else "°F", if (obd.hasReceivedData && obd.coolantC >= 105f) MbPeach else MbAmber, Modifier.weight(1f))
                        CompactStat("MAP", if (obd.hasReceivedData) "%.0f".format(obd.mapKpa) else "--", "kPa", MbLavenderSoft, Modifier.weight(1f))
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompactStat(tr(lang, "กระแส", "AMP"), ebike.currentAmp?.let { "%.1f".format(it) } ?: "--", "A", MbAmber, Modifier.weight(1f))
                        CompactStat("SOC", ebike.socPct?.let { "%.0f".format(it) } ?: "--", "%", MbMint, Modifier.weight(1f))
                        CompactStat("T-MOT", ebike.motorTempC?.let { "%.0f".format(it) } ?: "--", "°C", if ((ebike.motorTempC ?: 0f) > 78f) MbPeach else MbSky, Modifier.weight(1f))
                        CompactStat("T-CTRL", ebike.controllerTempC?.let { "%.0f".format(it) } ?: "--", "°C", if ((ebike.controllerTempC ?: 0f) > 68f) MbPeach else MbLavenderSoft, Modifier.weight(1f))
                    }
                }
            }
        }

        // 5. Compact Sensor Health Link
        item {
            CalmCard(
                modifier = Modifier
                    .clickable { onOpenSensorsTab() }
                    .testTag("card_sensor_summary"),
                borderColor = when {
                    faultCount > 0 -> MbPeach.copy(alpha = 0.45f)
                    degradedCount > 0 -> MbAmber.copy(alpha = 0.45f)
                    normalCount > 0 -> MbMint.copy(alpha = 0.35f)
                    else -> MbLine
                },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = tr(lang, "เช็กเซ็นเซอร์ (${ui.sensorReports.size})", "Sensors (${ui.sensorReports.size})"),
                            style = MaterialTheme.typography.titleMedium,
                            color = MbText
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MiniCount(tr(lang, "ปกติ $normalCount", "OK $normalCount"), if (normalCount > 0) MbMint else MbTextFaint)
                            MiniCount(tr(lang, "เสื่อม $degradedCount", "Warn $degradedCount"), if (degradedCount > 0) MbAmber else MbTextFaint)
                            MiniCount(tr(lang, "เสีย $faultCount", "Fault $faultCount"), if (faultCount > 0) MbPeach else MbTextFaint)
                        }
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = tr(lang, "ไปหน้าเซ็นเซอร์", "Open Sensors"),
                        tint = MbLavenderSoft
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactStat(
    label: String,
    value: String,
    unit: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MbSurfaceSunken)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MbTextFaint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMonoFont,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = if (value == "--") MbTextFaint else accent,
            maxLines = 1
        )
        if (value != "--" && unit.isNotEmpty()) {
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                color = MbTextFaint,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MiniCount(text: String, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        maxLines = 1
    )
}

@Composable
private fun PeakChip(
    label: String,
    value: String,
    unit: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MbSurfaceSunken)
            .border(1.dp, MbLine, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MbTextFaint,
            maxLines = 1
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                fontFamily = JetBrainsMonoFont,
                fontWeight = FontWeight.Bold,
                color = if (value == "--") MbTextFaint else color,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                maxLines = 1
            )
            if (value != "--" && unit.isNotEmpty()) {
                Spacer(modifier = Modifier.width(3.dp))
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
