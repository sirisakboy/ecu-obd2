package com.sirisakboy.ecuobd2.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.BluetoothSearching
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sirisakboy.ecuobd2.diagnostic.DtcSeverity
import com.sirisakboy.ecuobd2.diagnostic.ThaiDtcDictionary
import com.sirisakboy.ecuobd2.diagnostic.VehicleCategory
import com.sirisakboy.ecuobd2.diagnostic.tr
import com.sirisakboy.ecuobd2.protocol.ObdConstants
import com.sirisakboy.ecuobd2.ui.MainViewModel
import com.sirisakboy.ecuobd2.ui.components.CalmCard
import com.sirisakboy.ecuobd2.ui.components.CalmPrimaryButton
import com.sirisakboy.ecuobd2.ui.components.CalmStatusPill
import com.sirisakboy.ecuobd2.ui.theme.*

@Composable
fun DtcScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ui by viewModel.uiState.collectAsState()
    val obd by viewModel.obdState.collectAsState()
    val ebike by viewModel.ebikeState.collectAsState()
    val isMoto = ui.category == VehicleCategory.MOTO_ASIAN
    val lang = ui.language

    val codes = if (isMoto) obd.dtcs else ebike.faultCodes
    var showClearDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_dtc"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Action Header (language toggle lives globally in TopAppBar)
        item {
            CalmCard(heroTint = true, contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(lang, "โค้ดปัญหา", "DTC Codes"),
                            style = MaterialTheme.typography.titleLarge,
                            color = MbText
                        )
                        Text(
                            text = if (isMoto) {
                                "Mode 03 / 04 · ${ui.selectedProfile.shortName}"
                            } else {
                                "E-Bike SPP · ${ui.selectedProfile.shortName}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MbTextMuted,
                            maxLines = 1
                        )
                    }
                    CalmStatusPill(
                        label = if (codes.isEmpty()) {
                            tr(lang, "ปกติ", "Clear")
                        } else {
                            tr(lang, "${codes.size} โค้ด", "${codes.size} DTC")
                        },
                        color = if (codes.isEmpty()) MbMint else MbPeach,
                        icon = if (codes.isEmpty()) Icons.Default.CheckCircle else Icons.Default.ReportProblem
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CalmPrimaryButton(
                        text = tr(lang, "อ่านโค้ด", "Read"),
                        icon = Icons.Default.Search,
                        onClick = {
                            if (ui.isConnected) viewModel.readDtcs() else viewModel.openDeviceSheet(context)
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "button_read_dtc"
                    )
                    OutlinedButton(
                        onClick = { showClearDialog = true },
                        enabled = ui.isConnected && codes.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (ui.isConnected && codes.isNotEmpty()) MbPeach.copy(alpha = 0.55f) else MbLine
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("button_clear_dtc")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CleaningServices,
                            contentDescription = tr(lang, "ล้างโค้ด", "Clear codes"),
                            tint = if (ui.isConnected && codes.isNotEmpty()) MbPeach else MbTextFaint,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tr(lang, "ล้างโค้ด", "Clear"),
                            color = if (ui.isConnected && codes.isNotEmpty()) MbPeach else MbTextFaint,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Code list or compact empty state
        if (codes.isEmpty()) {
            item {
                CalmCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (ui.isConnected) Icons.Default.VerifiedUser else Icons.AutoMirrored.Filled.BluetoothSearching,
                            contentDescription = null,
                            tint = if (ui.isConnected) MbMint else MbLavenderSoft,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = if (ui.isConnected) {
                                tr(lang, "ไม่พบโค้ดปัญหา", "No trouble codes")
                            } else {
                                tr(lang, "รอเชื่อมต่อ BT", "Waiting for BT")
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MbText
                        )
                        Text(
                            text = if (ui.isConnected) {
                                tr(lang, "กด 'อ่านโค้ด' เพื่อสแกนซ้ำ", "Tap 'Read' to scan again")
                            } else {
                                tr(lang, "แตะ 'ต่อ BT' ด้านบนเพื่อเริ่มอ่านโค้ด", "Tap 'BT' above to start reading")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MbTextMuted
                        )
                    }
                }
            }
        } else {
            items(codes, key = { it }) { code ->
                val info = ThaiDtcDictionary.lookup(code)
                val badgeColor = if (info.severity == DtcSeverity.HIGH) MbPeach else MbAmber
                CalmCard(
                    modifier = Modifier
                        .clickable(enabled = isMoto) { viewModel.inspectFreezeFrame(code) }
                        .testTag("dtc_card_$code"),
                    borderColor = badgeColor.copy(alpha = 0.42f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = info.code,
                            fontFamily = JetBrainsMonoFont,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.headlineMedium,
                            color = badgeColor
                        )
                        CalmStatusPill(label = info.severity.label(lang), color = badgeColor)
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = info.title(lang),
                        style = MaterialTheme.typography.titleMedium,
                        color = MbText
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MbSurfaceSunken)
                            .border(1.dp, MbLine, RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = tr(lang, "เช็กก่อน", "Check first"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MbSky
                            )
                            Text(text = info.checkFirst(lang), style = MaterialTheme.typography.bodyMedium, color = MbTextMuted)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = tr(lang, "ประหยัดงบ", "Cost tip"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MbMint
                            )
                            Text(text = info.saveCostTip(lang), style = MaterialTheme.typography.bodyMedium, color = MbTextMuted)
                        }
                    }

                    if (isMoto) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr(lang, "Freeze Frame", "Freeze Frame"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MbLavenderSoft
                            )
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = MbLavenderSoft,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Readiness Monitors (Moto OBD-II only)
        if (isMoto && obd.hasReceivedData) {
            item {
                CalmCard(contentPadding = PaddingValues(14.dp)) {
                    Text(
                        text = tr(lang, "ความพร้อมระบบ (I/M)", "I/M Readiness"),
                        style = MaterialTheme.typography.titleMedium,
                        color = MbText
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ObdConstants.READINESS_MONITORS.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { (name, bit) ->
                                    val ready = (obd.readinessMask and (1 shl bit)) == 0
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MbSurfaceSunken)
                                            .border(1.dp, MbLine, RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(name, style = MaterialTheme.typography.labelSmall, color = MbTextMuted)
                                        Text(
                                            text = if (ready) tr(lang, "พร้อม", "OK") else tr(lang, "รอ", "Wait"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (ready) MbMint else MbAmber,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Clear Confirmation Dialog
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = MbSurface,
            title = {
                Text(
                    text = tr(lang, "ล้างโค้ดปัญหา?", "Clear DTC codes?"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MbText
                )
            },
            text = {
                Text(
                    text = tr(
                        lang,
                        "จดรหัสไว้ก่อนล้าง หากจุดเสียยังไม่แก้โค้ดจะกลับมาใหม่",
                        "Note codes first. Unfixed faults will reappear."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MbTextMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        viewModel.clearDtcs()
                    },
                    modifier = Modifier.testTag("button_confirm_clear_dtc")
                ) {
                    Text(tr(lang, "ล้างโค้ด", "Clear"), color = MbPeach, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(tr(lang, "ยกเลิก", "Cancel"), color = MbTextMuted)
                }
            }
        )
    }

    // Freeze Frame Dialog
    obd.freezeFrame?.let { ff ->
        val guidance = ThaiDtcDictionary.lookup(ff.code)
        AlertDialog(
            onDismissRequest = { viewModel.closeFreezeFrame() },
            containerColor = MbSurface,
            title = {
                Column {
                    Text(
                        text = "Freeze Frame · ${ff.code}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MbSky
                    )
                    Text(text = guidance.title(lang), style = MaterialTheme.typography.labelSmall, color = MbTextMuted)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FreezeValueRow("RPM", ff.rpm?.let { "%.0f rpm".format(it) } ?: "--")
                    FreezeValueRow(tr(lang, "ความเร็ว", "Speed"), ff.speedKmh?.let { "%.0f km/h".format(it) } ?: "--")
                    FreezeValueRow("ECT", ff.coolantC?.let { "%.1f °C".format(it) } ?: "--")
                    FreezeValueRow("TPS", ff.throttlePct?.let { "%.1f %%".format(it) } ?: "--")
                    FreezeValueRow(tr(lang, "แบต", "Volt"), ff.voltage?.let { "%.2f V".format(it) } ?: "--")
                    FreezeValueRow("IAT", ff.airTempC?.let { "%.1f °C".format(it) } ?: "--")
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.closeFreezeFrame() }) {
                    Text(tr(lang, "ปิด", "Close"), color = MbLavenderSoft)
                }
            }
        )
    }
}

@Composable
private fun FreezeValueRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MbTextMuted)
        Text(
            text = value,
            fontFamily = JetBrainsMonoFont,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            color = MbText
        )
    }
}
