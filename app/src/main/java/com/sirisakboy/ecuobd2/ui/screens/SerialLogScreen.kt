package com.sirisakboy.ecuobd2.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.unit.sp
import com.sirisakboy.ecuobd2.diagnostic.VehicleCategory
import com.sirisakboy.ecuobd2.diagnostic.tr
import com.sirisakboy.ecuobd2.ui.LogEntry
import com.sirisakboy.ecuobd2.ui.MainViewModel
import com.sirisakboy.ecuobd2.ui.components.CalmCard
import com.sirisakboy.ecuobd2.ui.components.CalmStatusPill
import com.sirisakboy.ecuobd2.ui.theme.*

@Composable
fun SerialLogScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ui by viewModel.uiState.collectAsState()
    val lang = ui.language
    val logs by viewModel.logs.collectAsState()

    var filterType by remember { mutableStateOf("ALL") }
    var commandText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val filteredLogs = remember(logs, filterType) {
        logs.filter { entry ->
            when (filterType) {
                "SEND" -> entry.dir == "send"
                "RECV" -> entry.dir == "recv"
                "WARN" -> entry.kind == "warn" || entry.kind == "error"
                else -> true
            }
        }
    }

    LaunchedEffect(filteredLogs.size) {
        if (filteredLogs.isNotEmpty()) {
            listState.animateScrollToItem(filteredLogs.size - 1)
        }
    }

    val quickCmds = remember(ui.category) {
        if (ui.category == VehicleCategory.MOTO_ASIAN) {
            listOf("ATZ", "ATRV", "ATDP", "010C", "03")
        } else {
            listOf("STATUS", "READ_ERR", "CLR_ERR")
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("screen_serial"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CalmCard(contentPadding = PaddingValues(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(lang, "บันทึกซีเรียล Bluetooth SPP", "Bluetooth SPP Serial Log"),
                        style = MaterialTheme.typography.titleMedium,
                        color = MbText
                    )
                    Text(
                        text = tr(
                            lang,
                            "สำหรับช่างเทสคำสั่งดิบ ELM327 / HC-05 / Votol",
                            "Raw command console for ELM327 / HC-05 / Votol"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MbTextMuted
                    )
                }
                Row {
                    IconButton(
                        onClick = {
                            val text = logs.joinToString("\n") { "[${it.time}] [${it.dir.uppercase()}] ${it.message}" }
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("Motoboy Serial Log", text))
                            viewModel.showToast(
                                tr(lang, "คัดลอกล็อกแล้ว ${logs.size} บรรทัด", "Copied ${logs.size} log lines")
                            )
                        },
                        modifier = Modifier.testTag("button_copy_logs")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = tr(lang, "คัดลอกล็อก", "Copy logs"), tint = MbSky, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = { viewModel.clearLogs() },
                        modifier = Modifier.testTag("button_clear_logs")
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = tr(lang, "ล้างล็อก", "Clear logs"), tint = MbPeach, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "ALL" to tr(lang, "ทั้งหมด (${logs.size})", "All (${logs.size})"),
                    "SEND" to tr(lang, "ส่ง TX", "TX"),
                    "RECV" to tr(lang, "รับ RX", "RX"),
                    "WARN" to tr(lang, "แจ้งเตือน", "Alerts")
                ).forEach { (key, label) ->
                    val selected = filterType == key
                    FilterChip(
                        selected = selected,
                        onClick = { filterType = key },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MbLavender.copy(alpha = 0.22f),
                            selectedLabelColor = MbLavenderSoft,
                            containerColor = MbSurfaceSunken,
                            labelColor = MbTextMuted
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = MbLine,
                            selectedBorderColor = MbLavenderSoft.copy(alpha = 0.55f)
                        ),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        // Console Log Body
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MbSurfaceSunken)
                .border(1.dp, MbLine, RoundedCornerShape(18.dp))
                .padding(12.dp)
        ) {
            if (filteredLogs.isEmpty()) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Terminal, contentDescription = null, tint = MbTextFaint, modifier = Modifier.size(28.dp))
                    Text(
                        tr(lang, "ยังไม่มีข้อความซีเรียล", "No serial traffic yet"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MbTextMuted
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredLogs) { entry ->
                        CalmLogRow(entry)
                    }
                }
            }
        }

        // Quick Serial Commands + Raw Input Bar
        CalmCard(contentPadding = PaddingValues(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickCmds.forEach { cmd ->
                    AssistChip(
                        onClick = { viewModel.sendRawSerialCommand(cmd) },
                        label = {
                            Text(
                                text = cmd,
                                fontFamily = JetBrainsMonoFont,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ui.isConnected) MbSky else MbTextFaint
                            )
                        },
                        enabled = ui.isConnected,
                        shape = RoundedCornerShape(999.dp),
                        colors = AssistChipDefaults.assistChipColors(containerColor = MbSurfaceSunken),
                        border = AssistChipDefaults.assistChipBorder(enabled = ui.isConnected, borderColor = MbLine),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = commandText,
                    onValueChange = { commandText = it },
                    placeholder = {
                        Text(
                            text = if (ui.isConnected) {
                                tr(lang, "พิมพ์คำสั่งเช่น ATRV, 010C...", "Type command e.g. ATRV, 010C...")
                            } else {
                                tr(lang, "เชื่อมต่อ BT ก่อนส่งคำสั่ง", "Connect BT to send commands")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MbTextFaint
                        )
                    },
                    singleLine = true,
                    enabled = ui.isConnected,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MbLavenderSoft,
                        unfocusedBorderColor = MbLine,
                        focusedContainerColor = MbSurfaceSunken,
                        unfocusedContainerColor = MbSurfaceSunken,
                        focusedTextColor = MbText,
                        unfocusedTextColor = MbText
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_serial_cmd")
                )
                IconButton(
                    onClick = {
                        viewModel.sendRawSerialCommand(commandText)
                        commandText = ""
                    },
                    enabled = ui.isConnected && commandText.isNotBlank(),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (ui.isConnected && commandText.isNotBlank()) MbLavender else MbSurfaceRaised)
                        .testTag("button_send_serial_cmd")
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "ส่งคำสั่งซีเรียล",
                        tint = if (ui.isConnected && commandText.isNotBlank()) MbOnLavender else MbTextFaint
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Motorboy Calm v2.0 • Face ID MB-33-MASTER-001",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont),
                    color = MbTextFaint
                )
                CalmStatusPill(
                    label = if (ui.isConnected) tr(lang, "SPP พร้อม", "SPP Ready") else tr(lang, "สแตนด์บาย", "Standby"),
                    color = if (ui.isConnected) MbMint else MbTextFaint
                )
            }
        }
    }
}

@Composable
private fun CalmLogRow(entry: LogEntry) {
    val dirColor = when (entry.dir) {
        "send" -> MbSky
        "recv" -> MbMint
        else -> MbTextFaint
    }
    val msgColor = when (entry.kind) {
        "error" -> MbPeach
        "warn" -> MbAmber
        "ok" -> MbMint
        else -> MbText
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = entry.time,
            fontFamily = JetBrainsMonoFont,
            fontSize = 10.sp,
            color = MbTextFaint
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = when (entry.dir) {
                "send" -> "TX"
                "recv" -> "RX"
                else -> "••"
            },
            fontFamily = JetBrainsMonoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = dirColor
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = entry.message,
            fontFamily = JetBrainsMonoFont,
            fontSize = 11.sp,
            color = msgColor,
            modifier = Modifier.weight(1f)
        )
    }
}
