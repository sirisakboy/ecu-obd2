package com.sirisakboy.ecuobd2.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Calm Hero Connection Card (Bluetooth Serial Port ONLY)
        item {
            CalmCard(heroTint = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        CalmStatusPill(
                            label = when {
                                ui.isConnected -> tr(lang, "เชื่อมต่อ BT SPP แล้ว", "BT SPP Connected")
                                ui.isConnecting -> tr(lang, "กำลังเชื่อมต่อ...", "Connecting...")
                                else -> tr(lang, "รอเชื่อมต่อ Bluetooth", "Ready to Connect BT")
                            },
                            color = when {
                                ui.isConnected -> MbMint
                                ui.isConnecting -> MbAmber
                                else -> MbTextMuted
                            },
                            icon = when {
                                ui.isConnected -> Icons.Default.BluetoothConnected
                                ui.isConnecting -> Icons.Default.BluetoothSearching
                                else -> Icons.Default.Bluetooth
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = ui.connectedDevice?.name ?: ui.selectedProfile.shortName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MbText
                        )
                        Text(
                            text = ui.connectedDevice?.address ?: ui.selectedProfile.fullName(lang),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MbTextMuted
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    if (ui.isConnected) {
                        OutlinedButton(
                            onClick = { viewModel.disconnectBluetooth() },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MbPeach.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("button_bt_disconnect")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PowerSettingsNew,
                                contentDescription = tr(lang, "ตัดการเชื่อมต่อ", "Disconnect"),
                                tint = MbPeach,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr(lang, "ตัดสาย", "Disconnect"), color = MbPeach, style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        CalmPrimaryButton(
                            text = if (ui.isConnecting) {
                                tr(lang, "กำลังต่อ...", "Connecting...")
                            } else {
                                tr(lang, "เชื่อมต่อ BT", "Connect BT")
                            },
                            icon = Icons.Default.Bluetooth,
                            enabled = !ui.isConnecting,
                            onClick = { viewModel.openDeviceSheet(context) },
                            testTag = "button_bt_connect"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Mode Switcher: Asian MotoBike / E-Bike
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MbSurfaceSunken)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    VehicleCategory.entries.forEach { cat ->
                        val selected = ui.category == cat
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (selected) MbSurfaceRaised else androidx.compose.ui.graphics.Color.Transparent)
                                .border(
                                    width = if (selected) 1.dp else 0.dp,
                                    color = if (selected) MbLavenderSoft.copy(alpha = 0.45f) else androidx.compose.ui.graphics.Color.Transparent,
                                    shape = RoundedCornerShape(11.dp)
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
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = cat.label(lang),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MbText else MbTextMuted,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Profile Chips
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
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MbLavender.copy(alpha = 0.22f),
                                selectedLabelColor = MbLavenderSoft,
                                containerColor = MbSurfaceSunken,
                                labelColor = MbTextMuted
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = active,
                                borderColor = MbLine,
                                selectedBorderColor = MbLavenderSoft.copy(alpha = 0.6f)
                            ),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        // 2. Dyno Live Curve Deck
        item {
            CalmCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = tr(lang, "กราฟไดโน่เทส (Live Dyno)", "Live Dyno Graph"),
                            style = MaterialTheme.typography.titleLarge,
                            color = MbText
                        )
                        Text(
                            text = if (isMoto) {
                                tr(lang, "เทียบรอบเครื่องกับกำลังโหลดสด", "Live RPM vs relative load curve")
                            } else {
                                tr(lang, "กำลังขับจริงจาก V × A (kW)", "Real power from V × A (kW)")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MbTextMuted
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { viewModel.toggleDynoRecording() },
                            modifier = Modifier.testTag("button_dyno_record")
                        ) {
                            Icon(
                                imageVector = if (ui.isRecordingDyno) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                                contentDescription = if (ui.isRecordingDyno) {
                                    tr(lang, "พักบันทึกกราฟ", "Pause dyno trace")
                                } else {
                                    tr(lang, "บันทึกกราฟต่อ", "Resume dyno trace")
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
                                contentDescription = tr(lang, "ล้างกราฟไดโน่", "Clear dyno trace"),
                                tint = MbTextMuted
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LiveDynoChart(
                    points = ui.dynoPoints,
                    maxRpm = ui.selectedProfile.maxRpm,
                    maxPower = if (isMoto) 18f else 6f,
                    isConnected = ui.isConnected,
                    powerLabel = if (isMoto) tr(lang, "ดัชนีกำลัง", "Load index") else tr(lang, "กำลัง kW", "Power kW"),
                    onConnectPrompt = { viewModel.openDeviceSheet(context) },
                    lang = lang
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Peak Readout Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PeakChip(
                        label = "Peak RPM",
                        value = if (ui.peakRpm > 0f) "%.0f".format(ui.peakRpm) else "--",
                        unit = "rpm",
                        color = MbSky,
                        modifier = Modifier.weight(1f)
                    )
                    PeakChip(
                        label = "Peak Speed",
                        value = if (ui.peakSpeedKmh > 0f) {
                            val sp = if (isMetric) ui.peakSpeedKmh else ui.peakSpeedKmh * 0.621371f
                            "%.0f".format(sp)
                        } else "--",
                        unit = if (isMetric) "km/h" else "mph",
                        color = MbMint,
                        modifier = Modifier.weight(1f)
                    )
                    PeakChip(
                        label = if (isMoto) "Peak Load" else "Peak kW",
                        value = if (ui.peakPower > 0f) "%.2f".format(ui.peakPower) else "--",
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
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val rpmVal: Float? = if (isMoto) {
                    if (obd.hasReceivedData) obd.rpm else null
                } else {
                    if (ebike.hasReceivedData) ebike.rpm else null
                }
                CalmArcGauge(
                    title = tr(lang, "รอบเครื่อง / มอเตอร์", "Engine / Motor RPM"),
                    value = rpmVal,
                    unit = "RPM",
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
                        title = tr(lang, "ความเร็วล้อ", "Wheel Speed"),
                        value = speedVal,
                        unit = if (isMetric) "km/h" else "mph",
                        min = 0f,
                        max = if (isMetric) ui.selectedProfile.maxSpeedKmh else ui.selectedProfile.maxSpeedKmh * 0.62f,
                        warnStart = null,
                        faultStart = null,
                        accentColor = MbMint,
                        modifier = Modifier.weight(1f),
                        testTag = "gauge_speed"
                    )
                } else {
                    val nom = ui.selectedProfile.nominalVoltage
                    CalmArcGauge(
                        title = tr(lang, "แรงดันแบตแพ็ก", "Pack Voltage"),
                        value = if (ebike.hasReceivedData) ebike.packVoltage else null,
                        unit = "V",
                        min = nom * 0.65f,
                        max = nom * 1.25f,
                        warnStart = null,
                        faultStart = nom * 1.20f,
                        accentColor = MbLavenderSoft,
                        precision = 1,
                        modifier = Modifier.weight(1f),
                        testTag = "gauge_voltage"
                    )
                }
            }
        }

        // 4. Quick Sensor Health Glance Card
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
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(
                                lang,
                                "สรุปสุขภาพเซ็นเซอร์ (ไม่ต้องถอดชุดสี)",
                                "Sensor Health (Fairing-safe)"
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = MbText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when {
                                faultCount > 0 -> tr(
                                    lang,
                                    "พบ $faultCount ตัวเสียหาย • $degradedCount เสื่อมสภาพ",
                                    "$faultCount fault • $degradedCount degraded"
                                )
                                degradedCount > 0 -> tr(
                                    lang,
                                    "พบ $degradedCount ตัวเริ่มเสื่อมสภาพ แตะเพื่อดูวิธีเช็ก",
                                    "$degradedCount degraded — tap for check hints"
                                )
                                normalCount > 0 -> tr(
                                    lang,
                                    "ปกติทั้งหมด $normalCount ตัว จากข้อมูลสด",
                                    "All $normalCount active sensors normal"
                                )
                                else -> tr(
                                    lang,
                                    "แตะเพื่อดูรายการเซ็นเซอร์และวิธีตรวจแบบไม่รื้อแฟริ่ง",
                                    "Tap to inspect sensors & fairing-safe check tips"
                                )
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = when {
                                faultCount > 0 -> MbPeach
                                degradedCount > 0 -> MbAmber
                                normalCount > 0 -> MbMint
                                else -> MbTextMuted
                            }
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = tr(lang, "เปิดหน้าเซ็นเซอร์", "Open Sensors tab"),
                        tint = MbLavenderSoft
                    )
                }
            }
        }

        // 5. Live Data Metric Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(lang, "ค่าสดจากระบบ (Live Data)", "Live Data"),
                    style = MaterialTheme.typography.titleMedium,
                    color = MbText
                )
                if (isMoto) {
                    TextButton(
                        onClick = { viewModel.toggleUnit() },
                        modifier = Modifier.testTag("button_unit_toggle")
                    ) {
                        Text(
                            text = if (isMetric) "km/h · °C" else "mph · °F",
                            color = MbSky,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        if (isMoto) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CalmMetricTile(
                            labelTh = tr(lang, "คันเร่ง (TPS)", "Throttle (TPS)"),
                            valueText = if (obd.hasReceivedData) "%.1f".format(obd.throttlePct) else "--",
                            unit = "%",
                            icon = Icons.Default.Speed,
                            accentColor = MbSky,
                            modifier = Modifier.weight(1f)
                        )
                        CalmMetricTile(
                            labelTh = tr(lang, "แบตเตอรี่ / ชาร์จ", "Battery / Charge"),
                            valueText = if (obd.hasReceivedData) "%.2f".format(obd.voltage) else "--",
                            unit = "V",
                            icon = Icons.Default.BatteryChargingFull,
                            accentColor = if (obd.hasReceivedData && obd.voltage < 12.2f) MbAmber else MbMint,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val ect = if (isMetric) obd.coolantC else obd.coolantC * 9f / 5f + 32f
                        CalmMetricTile(
                            labelTh = tr(lang, "ความร้อนเครื่อง (ECT)", "Engine Temp (ECT)"),
                            valueText = if (obd.hasReceivedData) "%.0f".format(ect) else "--",
                            unit = if (isMetric) "°C" else "°F",
                            icon = Icons.Default.Thermostat,
                            accentColor = if (obd.hasReceivedData && obd.coolantC >= 105f) MbPeach else MbAmber,
                            modifier = Modifier.weight(1f)
                        )
                        CalmMetricTile(
                            labelTh = tr(lang, "แรงดันไอดี (MAP)", "Manifold (MAP)"),
                            valueText = if (obd.hasReceivedData) "%.0f".format(obd.mapKpa) else "--",
                            unit = "kPa",
                            icon = Icons.Default.Compress,
                            accentColor = MbLavenderSoft,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CalmMetricTile(
                            labelTh = tr(lang, "ออกซิเจน (O2)", "Oxygen (O2)"),
                            valueText = if (obd.hasReceivedData) "%.3f".format(obd.o2Volts) else "--",
                            unit = "V",
                            icon = Icons.Default.Sensors,
                            accentColor = MbMint,
                            modifier = Modifier.weight(1f)
                        )
                        CalmMetricTile(
                            labelTh = tr(lang, "ชดเชยน้ำมัน (STFT)", "Fuel Trim (STFT)"),
                            valueText = if (obd.hasReceivedData) "%+.1f".format(obd.trimStPct) else "--",
                            unit = "%",
                            icon = Icons.Default.Tune,
                            accentColor = if (obd.hasReceivedData && kotlin.math.abs(obd.trimStPct) > 10f) MbAmber else MbTextMuted,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CalmMetricTile(
                            labelTh = tr(lang, "กระแสโหลด", "Load Current"),
                            valueText = ebike.currentAmp?.let { "%.1f".format(it) } ?: "--",
                            unit = "A",
                            icon = Icons.Default.ElectricBolt,
                            accentColor = MbAmber,
                            modifier = Modifier.weight(1f)
                        )
                        CalmMetricTile(
                            labelTh = tr(lang, "ความจุแบต (SOC)", "Battery (SOC)"),
                            valueText = ebike.socPct?.let { "%.0f".format(it) } ?: "--",
                            unit = "%",
                            icon = Icons.Default.BatteryStd,
                            accentColor = MbMint,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CalmMetricTile(
                            labelTh = tr(lang, "อุณหภูมิมอเตอร์", "Motor Temp"),
                            valueText = ebike.motorTempC?.let { "%.0f".format(it) } ?: "--",
                            unit = "°C",
                            icon = Icons.Default.Thermostat,
                            accentColor = if ((ebike.motorTempC ?: 0f) > 78f) MbPeach else MbSky,
                            modifier = Modifier.weight(1f)
                        )
                        CalmMetricTile(
                            labelTh = tr(lang, "อุณหภูมิกล่อง", "Controller Temp"),
                            valueText = ebike.controllerTempC?.let { "%.0f".format(it) } ?: "--",
                            unit = "°C",
                            icon = Icons.Default.Memory,
                            accentColor = if ((ebike.controllerTempC ?: 0f) > 68f) MbPeach else MbLavenderSoft,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CalmMetricTile(
                            labelTh = tr(lang, "คันเร่งฮอลล์", "Hall Throttle"),
                            valueText = ebike.throttleVolt?.let { "%.2f".format(it) }
                                ?: ebike.throttlePct?.let { "%.0f".format(it) }
                                ?: "--",
                            unit = if (ebike.throttleVolt != null) "V" else "%",
                            icon = Icons.Default.Speed,
                            accentColor = MbSky,
                            modifier = Modifier.weight(1f)
                        )
                        CalmMetricTile(
                            labelTh = tr(lang, "ฮอลล์มอเตอร์", "Hall Sensors"),
                            valueText = when (ebike.hallOk) {
                                true -> "OK"
                                false -> "ERR"
                                null -> "--"
                            },
                            unit = "",
                            icon = Icons.Default.SettingsInputComponent,
                            accentColor = if (ebike.hallOk == false) MbPeach else MbMint,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 6. Rural Shop Practical Tip
        item {
            CalmCard(
                borderColor = MbLavender.copy(alpha = 0.25f),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.TipsAndUpdates,
                        contentDescription = null,
                        tint = MbLavenderSoft,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = tr(
                                lang,
                                "ทริกช่างอู่บ้าน • ไม่ต้องรีบถอดชุดสี",
                                "Workshop tip • Check before pulling fairings"
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = MbLavenderSoft
                        )
                        Text(
                            text = ui.selectedProfile.tip(lang),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MbTextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PeakChip(
    label: String,
    value: String,
    unit: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MbSurfaceSunken)
            .border(1.dp, MbLine, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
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
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum")
            )
            if (value != "--") {
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelSmall,
                    color = MbTextMuted
                )
            }
        }
    }
}
