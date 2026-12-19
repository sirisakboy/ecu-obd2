package com.sirisakboy.ecuobd2

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.sirisakboy.ecuobd2.diagnostic.AppLanguage
import com.sirisakboy.ecuobd2.diagnostic.SensorHealth
import com.sirisakboy.ecuobd2.diagnostic.tr
import com.sirisakboy.ecuobd2.ui.MainViewModel
import com.sirisakboy.ecuobd2.ui.components.BluetoothDeviceSheet
import com.sirisakboy.ecuobd2.ui.screens.DtcScreen
import com.sirisakboy.ecuobd2.ui.screens.DynoScreen
import com.sirisakboy.ecuobd2.ui.screens.SensorCheckScreen
import com.sirisakboy.ecuobd2.ui.screens.SerialLogScreen
import com.sirisakboy.ecuobd2.ui.theme.*

enum class AppDestination(
    val route: String,
    val titleTh: String,
    val titleEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DYNO("dyno", "ไดโน่", "Dyno", Icons.Filled.Speed, Icons.Outlined.Speed),
    SENSORS("sensors", "เซ็นเซอร์", "Sensors", Icons.Filled.Sensors, Icons.Outlined.Sensors),
    DTC("dtc", "โค้ดปัญหา", "DTC", Icons.Filled.BuildCircle, Icons.Outlined.BuildCircle),
    SERIAL("serial", "ซีเรียล", "Serial", Icons.Filled.Terminal, Icons.Outlined.Terminal);

    fun title(lang: AppLanguage): String = tr(lang, titleTh, titleEn)
}

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            EcuObd2Theme {
                val context = LocalContext.current
                var currentScreen by remember { mutableStateOf(AppDestination.DYNO) }
                val ui by viewModel.uiState.collectAsState()
                val lang = ui.language
                val toastMessage by viewModel.toastMessage.collectAsState()

                LaunchedEffect(Unit) {
                    viewModel.loadLanguagePreference(context)
                }

                val hasSensorIssue = remember(ui.sensorReports) {
                    ui.sensorReports.any { it.status == SensorHealth.FAULT || it.status == SensorHealth.DEGRADED }
                }

                LaunchedEffect(toastMessage) {
                    toastMessage?.let {
                        Toast.makeText(this@MainActivity, it, Toast.LENGTH_SHORT).show()
                        viewModel.clearToast()
                    }
                }

                if (currentScreen != AppDestination.DYNO) {
                    BackHandler { currentScreen = AppDestination.DYNO }
                }

                val eveningGradient = Brush.verticalGradient(listOf(MbBgTop, MbBgBottom))

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(eveningGradient)
                ) {
                    val useRail = maxWidth >= 600.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = MbSurface.copy(alpha = 0.92f),
                                contentColor = MbText,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
                            ) {
                                Spacer(modifier = Modifier.height(12.dp))
                                AppDestination.entries.forEach { dest ->
                                    val selected = currentScreen == dest
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentScreen = dest },
                                        icon = {
                                            NavIconWithDot(
                                                icon = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                label = dest.title(lang),
                                                showDot = dest == AppDestination.SENSORS && hasSensorIssue
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = dest.title(lang),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = MbLavenderSoft,
                                            selectedTextColor = MbLavenderSoft,
                                            indicatorColor = MbLavender.copy(alpha = 0.18f),
                                            unselectedIconColor = MbTextFaint,
                                            unselectedTextColor = MbTextFaint
                                        ),
                                        modifier = Modifier.testTag("nav_item_${dest.route}")
                                    )
                                }
                            }
                        }

                        Scaffold(
                            modifier = Modifier.weight(1f),
                            containerColor = Color.Transparent,
                            topBar = {
                                TopAppBar(
                                    title = {
                                        Column {
                                            Text(
                                                text = "Motoboy Dyno",
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MbText
                                            )
                                            Text(
                                                text = tr(
                                                    lang,
                                                    "ไดโน่เทส • เช็กเซ็นเซอร์ไม่ต้องถอดชุดสี",
                                                    "Dyno Test • Fairing-safe sensor checks"
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MbTextMuted,
                                                maxLines = 1
                                            )
                                        }
                                    },
                                    actions = {
                                        // Thai / EN diagnostic language toggle
                                        Surface(
                                            color = MbLavender.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(999.dp),
                                            border = BorderStroke(1.dp, MbLavenderSoft.copy(alpha = 0.4f)),
                                            modifier = Modifier
                                                .padding(end = 6.dp)
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .clickable { viewModel.toggleLanguage(context) }
                                                .testTag("topbar_lang_toggle")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Translate,
                                                    contentDescription = tr(lang, "สลับภาษา ไทย/อังกฤษ", "Toggle Thai/English language"),
                                                    tint = MbLavenderSoft,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = lang.shortLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MbLavenderSoft
                                                )
                                            }
                                        }

                                        val pillColor = when {
                                            ui.isConnected -> MbMint
                                            ui.isConnecting -> MbAmber
                                            else -> MbLavenderSoft
                                        }
                                        Surface(
                                            color = pillColor.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(999.dp),
                                            border = BorderStroke(1.dp, pillColor.copy(alpha = 0.38f)),
                                            modifier = Modifier
                                                .padding(end = 10.dp)
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .clickable {
                                                    if (ui.isConnected) {
                                                        viewModel.disconnectBluetooth()
                                                    } else {
                                                        viewModel.openDeviceSheet(context)
                                                    }
                                                }
                                                .testTag("topbar_bt_chip")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (ui.isConnected) Icons.Default.BluetoothConnected else Icons.Default.Bluetooth,
                                                    contentDescription = tr(lang, "สถานะ Bluetooth SPP", "Bluetooth SPP status"),
                                                    tint = pillColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = when {
                                                        ui.isConnected -> "BT OK"
                                                        ui.isConnecting -> "..."
                                                        else -> tr(lang, "ต่อ BT", "BT")
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = pillColor
                                                )
                                            }
                                        }
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = Color.Transparent,
                                        titleContentColor = MbText
                                    )
                                )
                            },
                            bottomBar = {
                                if (!useRail) {
                                    NavigationBar(
                                        containerColor = MbSurface,
                                        contentColor = MbText,
                                        tonalElevation = 0.dp
                                    ) {
                                        AppDestination.entries.forEach { dest ->
                                            val selected = currentScreen == dest
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { currentScreen = dest },
                                                icon = {
                                                    NavIconWithDot(
                                                        icon = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                        label = dest.title(lang),
                                                        showDot = dest == AppDestination.SENSORS && hasSensorIssue
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = dest.title(lang),
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = MbLavenderSoft,
                                                    selectedTextColor = MbLavenderSoft,
                                                    indicatorColor = MbLavender.copy(alpha = 0.18f),
                                                    unselectedIconColor = MbTextFaint,
                                                    unselectedTextColor = MbTextFaint
                                                ),
                                                modifier = Modifier.testTag("nav_item_${dest.route}")
                                            )
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 840.dp)
                                        .align(Alignment.TopCenter)
                                ) {
                                    when (currentScreen) {
                                        AppDestination.DYNO -> DynoScreen(
                                            viewModel = viewModel,
                                            onOpenSensorsTab = { currentScreen = AppDestination.SENSORS }
                                        )
                                        AppDestination.SENSORS -> SensorCheckScreen(viewModel = viewModel)
                                        AppDestination.DTC -> DtcScreen(viewModel = viewModel)
                                        AppDestination.SERIAL -> SerialLogScreen(viewModel = viewModel)
                                    }
                                }
                            }
                        }
                    }

                    if (ui.showDeviceSheet) {
                        BluetoothDeviceSheet(
                            uiState = ui,
                            onDismiss = { viewModel.closeDeviceSheet() },
                            onRefresh = { viewModel.refreshPairedDevices(context) },
                            onSelectDevice = { device ->
                                viewModel.connectToDevice(context, device)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavIconWithDot(
    icon: ImageVector,
    label: String,
    showDot: Boolean
) {
    // Calm v2.0 rule: subtle lavender indicator dot, never a loud red numbered badge
    Box(contentAlignment = Alignment.TopEnd) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(22.dp)
        )
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .offset(x = 2.dp, y = (-1).dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MbLavenderSoft)
            )
        }
    }
}
