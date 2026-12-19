package com.sirisakboy.ecuobd2.ui.components

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sirisakboy.ecuobd2.transport.BluetoothSppHelper
import com.sirisakboy.ecuobd2.transport.PairedBtDevice
import com.sirisakboy.ecuobd2.ui.MainUiState
import com.sirisakboy.ecuobd2.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BluetoothDeviceSheet(
    uiState: MainUiState,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onSelectDevice: (PairedBtDevice) -> Unit
) {
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onRefresh()
    }

    LaunchedEffect(Unit) {
        onRefresh()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MbSurface,
        contentColor = MbText,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "เลือกอุปกรณ์ Bluetooth SPP",
                        style = MaterialTheme.typography.titleLarge,
                        color = MbText
                    )
                    Text(
                        text = "รองรับ ELM327 BT / HC-05 / HC-06 / ESP32 Serial",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MbTextMuted
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("button_refresh_bt")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "รีเฟรชรายการอุปกรณ์",
                        tint = MbSky
                    )
                }
            }

            if (!uiState.btPermissionGranted) {
                CalmCard(borderColor = MbAmber.copy(alpha = 0.4f)) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = MbAmber
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "ต้องอนุญาตสิทธิ์ Bluetooth เพื่ออ่านรายการอะแดปเตอร์ที่จับคู่ไว้",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MbText
                            )
                            CalmPrimaryButton(
                                text = "อนุญาตสิทธิ์ Bluetooth",
                                icon = Icons.Default.Bluetooth,
                                onClick = {
                                    permissionLauncher.launch(BluetoothSppHelper.requiredPermissions())
                                },
                                testTag = "button_grant_bt_permission"
                            )
                        }
                    }
                }
            } else if (!uiState.btEnabled) {
                CalmCard(borderColor = MbPeach.copy(alpha = 0.4f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Bluetooth ในมือถือปิดอยู่ กรุณาเปิดก่อนเชื่อมต่อ",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MbText
                        )
                        CalmPrimaryButton(
                            text = "เปิดการตั้งค่า Bluetooth",
                            icon = Icons.Default.SettingsBluetooth,
                            onClick = {
                                context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                            }
                        )
                    }
                }
            } else if (uiState.pairedDevices.isEmpty()) {
                CalmCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BluetoothDisabled,
                            contentDescription = null,
                            tint = MbTextFaint,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "ยังไม่พบอุปกรณ์ที่จับคู่ไว้",
                            style = MaterialTheme.typography.titleMedium,
                            color = MbText
                        )
                        Text(
                            text = "1. เปิดสวิตช์กุญแจและเสียบตัวแปลงที่รถ\n2. ไปตั้งค่า Bluetooth แล้วจับคู่ (รหัสผ่านมักเป็น 1234 หรือ 0000)\n3. กลับมากดรีเฟรชด้านบน",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MbTextMuted
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = {
                                context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MbLavenderSoft.copy(alpha = 0.5f)),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.SettingsBluetooth, contentDescription = null, tint = MbLavenderSoft, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ไปหน้าตั้งค่า Bluetooth", color = MbLavenderSoft)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.pairedDevices, key = { it.address }) { dev ->
                        val shape = RoundedCornerShape(14.dp)
                        Surface(
                            color = MbSurfaceSunken,
                            shape = shape,
                            border = BorderStroke(1.dp, MbLine),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .clickable { onSelectDevice(dev) }
                                .testTag("bt_device_${dev.address}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MbLavender.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.BluetoothConnected,
                                        contentDescription = null,
                                        tint = MbLavenderSoft,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = dev.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MbText,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = dev.address,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont),
                                        color = MbTextFaint
                                    )
                                }
                                CalmStatusPill(
                                    label = dev.badge,
                                    color = if (dev.badge.contains("E-Bike")) MbMint else MbSky
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
