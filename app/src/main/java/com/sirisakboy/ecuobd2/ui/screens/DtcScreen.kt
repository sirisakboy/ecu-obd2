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

    val codes = if (isMoto) obd.dtcs else ebike.faultCodes
    var showClearDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_dtc"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Action Header
        item {
            CalmCard(heroTint = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "อ่าน / ล้างโค้ดปัญหา (DTC)",
                            style = MaterialTheme.typography.titleLarge,
                            color = MbText
                        )
                        Text(
                            text = if (isMoto) {
                                "มาตรฐาน OBD-II Mode 03 / 04 • ${ui.selectedProfile.shortName}"
                            } else {
                                "รหัสความผิดปกติรถไฟฟ้า SPP • ${ui.selectedProfile.shortName}"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MbTextMuted
                        )
                    }
                    CalmStatusPill(
                        label = if (codes.isEmpty()) "ไม่พบโค้ด" else "${codes.size} โค้ด",
                        color = if (codes.isEmpty()) MbMint else MbPeach,
                        icon = if (codes.isEmpty()) Icons.Default.CheckCircle else Icons.Default.ReportProblem
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CalmPrimaryButton(
                        text = "อ่านโค้ด (Read)",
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
                            contentDescription = "ล้างโค้ดปัญหา",
                            tint = if (ui.isConnected && codes.isNotEmpty()) MbPeach else MbTextFaint,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ล้างโค้ด (Clean)",
                            color = if (ui.isConnected && codes.isNotEmpty()) MbPeach else MbTextFaint,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Code list or calm empty state
        if (codes.isEmpty()) {
            item {
                CalmCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (ui.isConnected) Icons.Default.VerifiedUser else Icons.Default.BluetoothSearching,
                            contentDescription = null,
                            tint = if (ui.isConnected) MbMint else MbLavenderSoft,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = if (ui.isConnected) "ยังไม่พบโค้ดปัญหาในระบบ" else "รอเชื่อมต่อ Bluetooth SPP",
                            style = MaterialTheme.typography.titleMedium,
                            color = MbText
                        )
                        Text(
                            text = if (ui.isConnected) {
                                "กด 'อ่านโค้ด (Read)' เพื่อตรวจซ้ำหลังจากซ่อมหรือขยับปลั๊กเซ็นเซอร์แล้ว"
                            } else {
                                "เชื่อมต่อตัวแปลง Bluetooth เพื่ออ่านและล้างโค้ดปัญหาจากรถจริง"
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
                    borderColor = badgeColor.copy(alpha = 0.42f)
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
                        CalmStatusPill(label = info.severity.labelTh, color = badgeColor)
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = info.titleTh, style = MaterialTheme.typography.titleMedium, color = MbText)
                    Text(text = info.titleEn, style = MaterialTheme.typography.labelSmall, color = MbTextFaint)

                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MbSurfaceSunken)
                            .border(1.dp, MbLine, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "เช็กจุดนี้ก่อนเปลี่ยนอะไหล่",
                            style = MaterialTheme.typography.labelMedium,
                            color = MbSky
                        )
                        Text(text = info.checkFirstTh, style = MaterialTheme.typography.bodyMedium, color = MbTextMuted)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "ช่วยประหยัดงบลูกค้า",
                            style = MaterialTheme.typography.labelMedium,
                            color = MbMint
                        )
                        Text(text = info.saveCostTipTh, style = MaterialTheme.typography.bodyMedium, color = MbTextMuted)
                    }

                    if (isMoto) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "แตะการ์ดนี้เพื่อดูข้อมูล Freeze Frame ตอนเกิดโค้ด",
                            style = MaterialTheme.typography.labelSmall,
                            color = MbLavenderSoft
                        )
                    }
                }
            }
        }

        // Readiness Monitors (Moto OBD-II only)
        if (isMoto && obd.hasReceivedData) {
            item {
                CalmCard {
                    Text(
                        text = "สถานะความพร้อมระบบ (I/M Readiness)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MbText
                    )
                    Spacer(modifier = Modifier.height(10.dp))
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
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(name, style = MaterialTheme.typography.labelSmall, color = MbTextMuted)
                                        Text(
                                            text = if (ready) "พร้อม" else "รอ",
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

    // Calm Clear Confirmation Dialog
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = MbSurface,
            title = {
                Text(
                    text = "ยืนยันการล้างโค้ดปัญหา?",
                    style = MaterialTheme.typography.titleLarge,
                    color = MbText
                )
            },
            text = {
                Text(
                    text = "ควรถ่ายรูปหรือจดรหัสปัญหาไว้ก่อน และตรวจปลั๊ก/สายไฟเรียบร้อยแล้ว หากสาเหตุยังไม่หาย โค้ดจะกลับมาใหม่เมื่อใช้งานจริง",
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
                    Text("ล้างโค้ดได้เลย", color = MbPeach, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("ยกเลิก", color = MbTextMuted)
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
                        text = "Freeze Frame: ${ff.code}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MbSky
                    )
                    Text(text = guidance.titleTh, style = MaterialTheme.typography.labelMedium, color = MbTextMuted)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FreezeValueRow("รอบเครื่อง (RPM)", ff.rpm?.let { "%.0f rpm".format(it) } ?: "--")
                    FreezeValueRow("ความเร็ว", ff.speedKmh?.let { "%.0f km/h".format(it) } ?: "--")
                    FreezeValueRow("ความร้อน (ECT)", ff.coolantC?.let { "%.1f °C".format(it) } ?: "--")
                    FreezeValueRow("คันเร่ง (TPS)", ff.throttlePct?.let { "%.1f %%".format(it) } ?: "--")
                    FreezeValueRow("แรงดันแบต", ff.voltage?.let { "%.2f V".format(it) } ?: "--")
                    FreezeValueRow("อุณหภูมิอากาศ", ff.airTempC?.let { "%.1f °C".format(it) } ?: "--")
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.closeFreezeFrame() }) {
                    Text("ปิดหน้าต่าง", color = MbLavenderSoft)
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
