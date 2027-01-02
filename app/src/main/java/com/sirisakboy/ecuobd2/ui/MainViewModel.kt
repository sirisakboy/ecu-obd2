package com.sirisakboy.ecuobd2.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sirisakboy.ecuobd2.diagnostic.*
import com.sirisakboy.ecuobd2.protocol.*
import com.sirisakboy.ecuobd2.transport.BluetoothSppHelper
import com.sirisakboy.ecuobd2.transport.BluetoothSppTransport
import com.sirisakboy.ecuobd2.transport.PairedBtDevice
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.*

data class LogEntry(
    val time: String,
    val message: String,
    val dir: String, // send, recv, info
    val kind: String? = null // ok, warn, error
)

data class DynoPoint(
    val timestampMs: Long,
    val rpm: Float,
    val speedKmh: Float,
    val powerIndex: Float, // kW (real V*I/1000 for E-Bike) or relative load/RPM power index for Moto
    val voltage: Float
)

data class ObdLiveState(
    val hasReceivedData: Boolean = false,
    val protocol: String = "AUTO",
    val detectedProtocol: String? = null,
    val unit: String = "metric",
    val pollIntervalMs: Long = 280L,
    val vin: String = "",
    val engineRunning: Boolean = false,
    val closedLoop: Boolean = false,
    val mil: Boolean = false,
    val rpm: Float = 0f,
    val speedKmh: Float = 0f,
    val coolantC: Float = 0f,
    val fuelPct: Float = 0f,
    val throttlePct: Float = 0f,
    val airTempC: Float = 0f,
    val maf: Float = 0f,
    val voltage: Float = 0f,
    val mapKpa: Float = 0f,
    val o2Volts: Float = 0f,
    val trimStPct: Float = 0f,
    val trimLtPct: Float = 0f,
    // Extended Asian Live_Dashboard fields (strictly null until received via BT SPP bridge)
    val limiterRpmMax: Float? = null,
    val ignitionDeg: Float? = null,
    val iacvValue: Float? = null,
    val tpsVolt: Float? = null,
    val mapVolt: Float? = null,
    val iatVolt: Float? = null,
    val ectVolt: Float? = null,
    val injectorMs: Float? = null,
    val fuelFlowRate: Float? = null,
    val afr: Float? = null,
    val coefficient: Float? = null,
    val fuelPumpOn: Boolean? = null,
    val sideStandDown: Boolean? = null,
    val starterSwitchOn: Boolean? = null,
    val relayStarterOn: Boolean? = null,
    val milOn: Boolean? = null,
    val dtcs: List<String> = emptyList(),
    val readinessMask: Int = 0,
    val freezeFrame: FreezeFrameData? = null
)

data class EbikeLiveState(
    val hasReceivedData: Boolean = false,
    val packVoltage: Float? = null,
    val currentAmp: Float? = null,
    val socPct: Float? = null,
    val rpm: Float? = null,
    val speedKmh: Float? = null,
    val throttlePct: Float? = null,
    val throttleVolt: Float? = null,
    val controllerTempC: Float? = null,
    val motorTempC: Float? = null,
    val hallOk: Boolean? = null,
    val brakeActive: Boolean? = null,
    val faultCodes: List<String> = emptyList()
)

data class MainUiState(
    val category: VehicleCategory = VehicleCategory.MOTO_ASIAN,
    val selectedProfile: VehicleProfile = VehicleCatalog.ALL_PROFILES.first(),
    val isConnected: Boolean = false,
    val isConnecting: Boolean = false,
    val connectedDevice: PairedBtDevice? = null,
    val pairedDevices: List<PairedBtDevice> = emptyList(),
    val btPermissionGranted: Boolean = false,
    val btEnabled: Boolean = false,
    val showDeviceSheet: Boolean = false,
    val isRecordingDyno: Boolean = true,
    val dynoPoints: List<DynoPoint> = emptyList(),
    val peakRpm: Float = 0f,
    val peakSpeedKmh: Float = 0f,
    val peakPower: Float = 0f,
    val unit: String = "metric",
    val language: AppLanguage = AppLanguage.TH,
    val sensorReports: List<SensorReport> = emptyList(),
    val lastErrorTh: String? = null
)

class MainViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(
        MainUiState(
            sensorReports = SensorHealthEngine.evaluateMotoSensors(emptyMotoSnapshot())
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _obdState = MutableStateFlow(ObdLiveState())
    val obdState: StateFlow<ObdLiveState> = _obdState.asStateFlow()

    private val _ebikeState = MutableStateFlow(EbikeLiveState())
    val ebikeState: StateFlow<EbikeLiveState> = _ebikeState.asStateFlow()

    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())
    val logs: StateFlow<List<LogEntry>> = _logs.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private var btTransport: BluetoothSppTransport? = null
    private var obdEngine: Elm327Engine? = null
    private var pollJob: Job? = null

    private val sampleLock = Any()
    private val o2History = ArrayDeque<Float>()
    private val tpsHistory = ArrayDeque<Float>()
    private val ebikeVoltHistory = ArrayDeque<Float>()

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    init {
        log("Motoboy Dyno พร้อมใช้งาน • โหมดเชื่อมต่อ Bluetooth Serial Port (SPP)", "info", "ok")
        log("เลือกประเภทรถและแตะ 'เชื่อมต่อ BT' เพื่ออ่านค่าสดโดยไม่ต้องถอดชุดสี", "info")
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun log(msg: String, dir: String = "info", kind: String? = null) {
        val timestamp = synchronized(timeFormat) { timeFormat.format(Date()) }
        val entry = LogEntry(timestamp, msg, dir, kind)
        _logs.update { list ->
            val updated = list + entry
            if (updated.size > 300) updated.takeLast(300) else updated
        }
    }

    fun clearLogs() {
        _logs.value = emptyList()
    }

    // -------------------------------------------------------- VEHICLE & UI

    fun selectCategory(category: VehicleCategory) {
        if (_uiState.value.category == category) return
        val firstProfile = VehicleCatalog.byCategory(category).first()
        _uiState.update {
            it.copy(
                category = category,
                selectedProfile = firstProfile,
                dynoPoints = emptyList(),
                peakRpm = 0f,
                peakSpeedKmh = 0f,
                peakPower = 0f
            )
        }
        clearSampleHistories()
        refreshSensorReports()
        log("เปลี่ยนโหมดเป็น ${category.labelTh} (${firstProfile.shortName})", "info")
        if (_uiState.value.isConnected) {
            disconnectBluetooth()
            showToast("เปลี่ยนโหมดแล้ว กรุณาเชื่อมต่อ BT ใหม่อีกครั้ง")
        }
    }

    fun selectProfile(profile: VehicleProfile) {
        _uiState.update { it.copy(selectedProfile = profile, category = profile.category) }
        refreshSensorReports()
        log("เลือกรุ่น/โปรไฟล์: ${profile.shortName} (${profile.protocolHint})", "info")
    }

    fun toggleUnit() {
        val next = if (_uiState.value.unit == "metric") "imperial" else "metric"
        _uiState.update { it.copy(unit = next) }
        _obdState.update { it.copy(unit = next) }
    }

    fun loadLanguagePreference(context: Context) {
        val saved = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, AppLanguage.TH.code)
        val lang = AppLanguage.fromCode(saved)
        if (_uiState.value.language != lang) {
            _uiState.update { it.copy(language = lang) }
        }
    }

    fun toggleLanguage(context: Context? = null) {
        setLanguage(_uiState.value.language.toggle(), context)
    }

    fun setLanguage(language: AppLanguage, context: Context? = null) {
        _uiState.update { it.copy(language = language) }
        context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putString(KEY_LANGUAGE, language.code)
            ?.apply()
        showToast(
            if (language == AppLanguage.TH) {
                "สลับเป็นภาษาไทยสำหรับช่างอู่บ้าน"
            } else {
                "Switched to English diagnostics"
            }
        )
    }

    fun toggleDynoRecording() {
        _uiState.update { it.copy(isRecordingDyno = !it.isRecordingDyno) }
    }

    fun clearDynoTrace() {
        _uiState.update {
            it.copy(
                dynoPoints = emptyList(),
                peakRpm = 0f,
                peakSpeedKmh = 0f,
                peakPower = 0f
            )
        }
        showToast("ล้างกราฟไดโน่แล้ว")
    }

    fun openDeviceSheet(context: Context) {
        refreshPairedDevices(context)
        _uiState.update { it.copy(showDeviceSheet = true) }
    }

    fun closeDeviceSheet() {
        _uiState.update { it.copy(showDeviceSheet = false) }
    }

    fun refreshPairedDevices(context: Context) {
        val granted = BluetoothSppHelper.hasConnectPermission(context)
        val adapter = BluetoothSppHelper.getAdapter(context)
        val enabled = adapter?.isEnabled == true
        val devices = if (granted && enabled) BluetoothSppHelper.listPairedDevices(context) else emptyList()
        _uiState.update {
            it.copy(
                btPermissionGranted = granted,
                btEnabled = enabled,
                pairedDevices = devices
            )
        }
    }

    // --------------------------------------------------- BLUETOOTH SPP

    fun connectToDevice(context: Context, device: PairedBtDevice) {
        if (_uiState.value.isConnecting) return
        val profile = _uiState.value.selectedProfile
        _uiState.update {
            it.copy(
                isConnecting = true,
                showDeviceSheet = false,
                lastErrorTh = null
            )
        }

        viewModelScope.launch {
            try {
                disconnectInternal()
                clearSampleHistories()
                log("กำลังเชื่อมต่อ Bluetooth SPP: ${device.name} (${device.address})...", "info")

                val transport = BluetoothSppTransport(
                    context = context.applicationContext,
                    deviceAddress = device.address,
                    scope = viewModelScope,
                    translateElmPrompt = profile.isElm327
                )
                btTransport = transport

                if (profile.isElm327) {
                    connectElm327(transport, device, profile)
                } else {
                    connectEbikeSpp(transport, device, profile)
                }
            } catch (e: Exception) {
                val msg = e.message ?: "เชื่อมต่อไม่สำเร็จ"
                log("เชื่อมต่อไม่สำเร็จ: $msg", "info", "error")
                _uiState.update {
                    it.copy(
                        isConnected = false,
                        isConnecting = false,
                        connectedDevice = null,
                        lastErrorTh = msg
                    )
                }
                showToast(msg)
                disconnectInternal()
            }
        }
    }

    private suspend fun connectElm327(
        transport: BluetoothSppTransport,
        device: PairedBtDevice,
        profile: VehicleProfile
    ) {
        val engine = Elm327Engine(
            transport = transport,
            onClosed = {
                viewModelScope.launch {
                    handleUnexpectedDisconnect("Bluetooth SPP ถูกตัดการเชื่อมต่อ")
                }
            },
            log = { msg, dir, kind ->
                log(msg, dir, kind)
                if (dir == "recv") {
                    MotoExtendedTelemetryParser.parseLine(msg)?.let { applyMotoExtended(it) }
                }
            }
        )
        obdEngine = engine
        transport.init()

        val fw = engine.reset()
        log("ตอบกลับตัวแปลง ELM327: $fw", "info", "ok")
        engine.setup()

        val detected = try {
            engine.detectProtocol()
        } catch (_: Exception) {
            "AUTO"
        }
        val vin = try {
            engine.readVin()
        } catch (_: Exception) {
            ""
        }
        val initialDtcs = try {
            engine.readDTCs()
        } catch (_: Exception) {
            emptyList()
        }
        val readiness = try {
            engine.readReadiness()
        } catch (_: Exception) {
            0
        }

        _obdState.update {
            it.copy(
                detectedProtocol = detected,
                vin = vin,
                dtcs = initialDtcs,
                readinessMask = readiness,
                mil = initialDtcs.isNotEmpty()
            )
        }
        _uiState.update {
            it.copy(
                isConnected = true,
                isConnecting = false,
                connectedDevice = device,
                lastErrorTh = null
            )
        }

        log("เชื่อมต่อ ${profile.shortName} สำเร็จ ($detected)", "info", "ok")
        showToast("เชื่อมต่อ ${device.name} สำเร็จ")
        startObdPolling()
    }

    private suspend fun connectEbikeSpp(
        transport: BluetoothSppTransport,
        device: PairedBtDevice,
        profile: VehicleProfile
    ) {
        transport.setOnDataListener { rawLine ->
            log(rawLine, "recv", null)
            val parsed = EbikeSerialParser.parseLine(rawLine)
            if (parsed != null) {
                applyEbikeUpdate(parsed)
            }
        }
        transport.setOnCloseListener {
            viewModelScope.launch {
                handleUnexpectedDisconnect("Bluetooth SPP ถูกตัดการเชื่อมต่อ")
            }
        }

        transport.init()
        _uiState.update {
            it.copy(
                isConnected = true,
                isConnecting = false,
                connectedDevice = device,
                lastErrorTh = null
            )
        }
        refreshSensorReports()
        log("เชื่อมต่อโหมดซีเรียล ${profile.shortName} สำเร็จ • รอรับข้อมูลสด...", "info", "ok")
        showToast("เชื่อมต่อ ${device.name} แล้ว")
    }

    private fun applyEbikeUpdate(u: EbikeTelemetryUpdate) {
        _ebikeState.update { curr ->
            val nextVolt = u.packVoltage ?: curr.packVoltage
            if (nextVolt != null) pushSample(ebikeVoltHistory, nextVolt, 24)
            curr.copy(
                hasReceivedData = true,
                packVoltage = nextVolt,
                currentAmp = u.currentAmp ?: curr.currentAmp,
                socPct = u.socPct ?: curr.socPct,
                rpm = u.rpm ?: curr.rpm,
                speedKmh = u.speedKmh ?: curr.speedKmh,
                throttlePct = u.throttlePct ?: curr.throttlePct,
                throttleVolt = u.throttleVolt ?: curr.throttleVolt,
                controllerTempC = u.controllerTempC ?: curr.controllerTempC,
                motorTempC = u.motorTempC ?: curr.motorTempC,
                hallOk = u.hallOk ?: curr.hallOk,
                brakeActive = u.brakeActive ?: curr.brakeActive,
                faultCodes = u.faultCodes ?: curr.faultCodes
            )
        }

        val st = _ebikeState.value
        val rpm = st.rpm ?: 0f
        val speed = st.speedKmh ?: 0f
        val v = st.packVoltage ?: 0f
        val amp = st.currentAmp ?: 0f
        val powerKw = if (v > 0f && amp > 0f) (v * amp) / 1000f else 0f

        recordDynoPoint(rpm = rpm, speedKmh = speed, powerIndex = powerKw, voltage = v)
        refreshSensorReports()
    }

    private fun applyMotoExtended(u: MotoExtendedUpdate) {
        _obdState.update { curr ->
            u.o2Volt?.let { pushSample(o2History, it, 24) }
            u.throttlePct?.let { pushSample(tpsHistory, it, 20) }
            val nextRpm = u.rpm ?: curr.rpm
            curr.copy(
                hasReceivedData = true,
                rpm = nextRpm,
                limiterRpmMax = u.limiterRpmMax ?: curr.limiterRpmMax,
                throttlePct = u.throttlePct ?: curr.throttlePct,
                tpsVolt = u.tpsVolt ?: curr.tpsVolt,
                injectorMs = u.injectorMs ?: curr.injectorMs,
                voltage = u.batteryVolt ?: curr.voltage,
                fuelFlowRate = u.fuelFlowRate ?: curr.fuelFlowRate,
                fuelPumpOn = u.fuelPumpOn ?: curr.fuelPumpOn,
                ignitionDeg = u.ignitionDeg ?: curr.ignitionDeg,
                mapKpa = u.mapKpa ?: curr.mapKpa,
                mapVolt = u.mapVolt ?: curr.mapVolt,
                o2Volts = u.o2Volt ?: curr.o2Volts,
                sideStandDown = u.sideStandDown ?: curr.sideStandDown,
                iatVolt = u.iatVolt ?: curr.iatVolt,
                starterSwitchOn = u.starterSwitchOn ?: curr.starterSwitchOn,
                coolantC = u.engineTempC ?: curr.coolantC,
                ectVolt = u.ectVolt ?: curr.ectVolt,
                airTempC = u.airTempC ?: curr.airTempC,
                relayStarterOn = u.relayStarterOn ?: curr.relayStarterOn,
                afr = u.afr ?: curr.afr,
                coefficient = u.coefficient ?: curr.coefficient,
                iacvValue = u.iacvValue ?: curr.iacvValue,
                milOn = u.milOn ?: curr.milOn,
                mil = u.milOn ?: curr.mil,
                engineRunning = nextRpm > 500f
            )
        }
        val o = _obdState.value
        val estKw = ((o.rpm / 1000f) * (o.throttlePct / 100f) * 1.4f).coerceAtLeast(0f)
        recordDynoPoint(rpm = o.rpm, speedKmh = o.speedKmh, powerIndex = estKw, voltage = o.voltage)
        refreshSensorReports()
    }

    private fun startObdPolling() {
        pollJob?.cancel()
        val pids = listOf(0x01, 0x0C, 0x0D, 0x0E, 0x08, 0x24, 0x25, 0x2F, 0x0B, 0x11, 0x04, 0x05, 0x42)
        pollJob = viewModelScope.launch(Dispatchers.IO) {
            while (isActive && _uiState.value.isConnected) {
                try {
                    val engine = obdEngine ?: break
                    val res = engine.readPids(pids)

                    val status = res[0x01] as? EngineStatus
                    val prev = _obdState.value
                    val rpm = (res[0x0C] as? Float) ?: prev.rpm
                    val coolant = (res[0x0D] as? Float) ?: prev.coolantC
                    val throttle = (res[0x0E] as? Float) ?: prev.throttlePct
                    val speed = (res[0x08] as? Float) ?: prev.speedKmh
                    val fuel = (res[0x24] as? Float) ?: prev.fuelPct
                    val airTemp = (res[0x25] as? Float) ?: prev.airTempC
                    val volt = (res[0x2F] as? Float) ?: prev.voltage
                    val map = (res[0x0B] as? Float) ?: prev.mapKpa
                    val o2 = (res[0x11] as? Float) ?: prev.o2Volts
                    val stft = (res[0x04] as? Float) ?: prev.trimStPct
                    val ltft = (res[0x05] as? Float) ?: prev.trimLtPct
                    val maf = (res[0x42] as? Float) ?: prev.maf

                    pushSample(o2History, o2, 24)
                    pushSample(tpsHistory, throttle, 20)

                    _obdState.update { s ->
                        s.copy(
                            hasReceivedData = true,
                            rpm = rpm,
                            speedKmh = speed,
                            coolantC = coolant,
                            fuelPct = fuel,
                            throttlePct = throttle,
                            airTempC = airTemp,
                            voltage = volt,
                            mapKpa = map,
                            o2Volts = o2,
                            trimStPct = stft,
                            trimLtPct = ltft,
                            maf = maf,
                            engineRunning = status?.running ?: (rpm > 500f),
                            closedLoop = status?.closedLoop ?: false,
                            mil = status?.mil ?: s.dtcs.isNotEmpty()
                        )
                    }

                    // Derived live dyno curve index based strictly on real RPM & TPS/MAF
                    val estKw = if (maf > 0f) (maf * 0.92f).coerceAtLeast(0f) else ((rpm / 1000f) * (throttle / 100f) * 1.4f)
                    recordDynoPoint(rpm = rpm, speedKmh = speed, powerIndex = estKw, voltage = volt)
                    refreshSensorReports()
                } catch (e: Exception) {
                    if (e.message?.contains("closed", ignoreCase = true) == true) {
                        disconnectBluetooth()
                        break
                    }
                    log("อ่านค่า Live Data ชะงัก: ${e.message}", "info", "warn")
                }
                delay(_obdState.value.pollIntervalMs)
            }
        }
    }

    private fun recordDynoPoint(rpm: Float, speedKmh: Float, powerIndex: Float, voltage: Float) {
        if (!_uiState.value.isRecordingDyno) return
        if (!rpm.isFinite() || !speedKmh.isFinite() || !powerIndex.isFinite() || !voltage.isFinite()) return
        val point = DynoPoint(System.currentTimeMillis(), rpm, speedKmh, powerIndex, voltage)
        _uiState.update { s ->
            val updated = (s.dynoPoints + point).let { if (it.size > 72) it.takeLast(72) else it }
            s.copy(
                dynoPoints = updated,
                peakRpm = maxOf(s.peakRpm, rpm),
                peakSpeedKmh = maxOf(s.peakSpeedKmh, speedKmh),
                peakPower = maxOf(s.peakPower, powerIndex)
            )
        }
    }

    fun disconnectBluetooth() {
        viewModelScope.launch {
            disconnectInternal()
            _uiState.update {
                it.copy(
                    isConnected = false,
                    isConnecting = false,
                    connectedDevice = null
                )
            }
            _obdState.value = ObdLiveState()
            _ebikeState.value = EbikeLiveState()
            clearSampleHistories()
            refreshSensorReports()
            log("ตัดการเชื่อมต่อ Bluetooth SPP แล้ว", "info")
            showToast("ตัดการเชื่อมต่อแล้ว")
        }
    }

    private suspend fun handleUnexpectedDisconnect(message: String) {
        if (!_uiState.value.isConnected && btTransport == null) return
        disconnectInternal()
        _uiState.update {
            it.copy(
                isConnected = false,
                isConnecting = false,
                connectedDevice = null
            )
        }
        _obdState.value = ObdLiveState()
        _ebikeState.value = EbikeLiveState()
        clearSampleHistories()
        refreshSensorReports()
        log(message, "info", "warn")
        showToast(message)
    }

    private suspend fun disconnectInternal() {
        pollJob?.cancel()
        pollJob = null
        val transport = btTransport
        btTransport = null
        obdEngine = null
        transport?.close()
    }

    // --------------------------------------------------- DTC READ / CLEAR

    fun readDtcs() {
        if (!_uiState.value.isConnected) {
            showToast("กรุณาเชื่อมต่อ Bluetooth SPP ก่อนอ่านโค้ด")
            return
        }
        viewModelScope.launch {
            if (_uiState.value.category == VehicleCategory.MOTO_ASIAN) {
                try {
                    log("กำลังอ่านโค้ดปัญหา (Mode 03)...", "info")
                    val codes = obdEngine?.readDTCs() ?: emptyList()
                    val readiness = obdEngine?.readReadiness() ?: 0
                    _obdState.update {
                        it.copy(dtcs = codes, readinessMask = readiness, mil = codes.isNotEmpty())
                    }
                    log(
                        if (codes.isEmpty()) "ไม่พบโค้ดปัญหา — ระบบปกติ" else "พบโค้ดปัญหา: ${codes.joinToString(", ")}",
                        "info",
                        if (codes.isEmpty()) "ok" else "warn"
                    )
                    showToast(if (codes.isEmpty()) "ไม่พบโค้ดปัญหา" else "พบ ${codes.size} โค้ดปัญหา")
                } catch (e: Exception) {
                    log("อ่านโค้ดไม่สำเร็จ: ${e.message}", "info", "error")
                    showToast("อ่านโค้ดไม่สำเร็จ: ${e.message}")
                }
            } else {
                sendRawSerialCommand("READ_ERR")
                showToast("ส่งคำสั่งขอโค้ดไปยังกล่อง E-Bike แล้ว")
            }
        }
    }

    fun clearDtcs() {
        if (!_uiState.value.isConnected) {
            showToast("กรุณาเชื่อมต่อ Bluetooth SPP ก่อนลบโค้ด")
            return
        }
        viewModelScope.launch {
            if (_uiState.value.category == VehicleCategory.MOTO_ASIAN) {
                try {
                    log("กำลังล้างโค้ดปัญหา (Mode 04)...", "info", "warn")
                    obdEngine?.clearDTCs()
                    _obdState.update { it.copy(dtcs = emptyList(), mil = false, freezeFrame = null) }
                    log("ล้างโค้ดปัญหาสำเร็จแล้ว", "info", "ok")
                    showToast("ล้างโค้ดปัญหาเรียบร้อย")
                } catch (e: Exception) {
                    log("ล้างโค้ดไม่สำเร็จ: ${e.message}", "info", "error")
                    showToast("ล้างโค้ดไม่สำเร็จ: ${e.message}")
                }
            } else {
                try {
                    btTransport?.sendLine("CLR_ERR")
                    log("CLR_ERR", "send", "warn")
                    _ebikeState.update { it.copy(faultCodes = emptyList()) }
                    showToast("ส่งคำสั่งล้างโค้ด E-Bike (CLR_ERR) แล้ว")
                } catch (e: Exception) {
                    log("ส่งคำสั่งล้างโค้ดไม่สำเร็จ: ${e.message}", "info", "error")
                    showToast("ส่งคำสั่งไม่สำเร็จ")
                }
            }
        }
    }

    fun inspectFreezeFrame(code: String) {
        if (_uiState.value.category != VehicleCategory.MOTO_ASIAN) return
        viewModelScope.launch {
            try {
                log("กำลังอ่านข้อมูล Freeze Frame สำหรับ $code...", "info")
                val ff = obdEngine?.readFreezeFrame(code) ?: FreezeFrameData(code = code)
                _obdState.update { it.copy(freezeFrame = ff) }
            } catch (e: Exception) {
                log("ไม่พบข้อมูล Freeze Frame: ${e.message}", "info", "warn")
                _obdState.update { it.copy(freezeFrame = FreezeFrameData(code = code)) }
            }
        }
    }

    fun closeFreezeFrame() {
        _obdState.update { it.copy(freezeFrame = null) }
    }

    // --------------------------------------------------- RAW SERIAL COMMAND

    fun sendRawSerialCommand(cmd: String) {
        val trimmed = cmd.trim()
        if (trimmed.isEmpty()) return
        val transport = btTransport
        if (transport == null || !_uiState.value.isConnected) {
            showToast("ยังไม่ได้เชื่อมต่อ Bluetooth SPP")
            return
        }
        viewModelScope.launch {
            try {
                log(trimmed, "send", null)
                transport.sendLine(trimmed)
            } catch (e: Exception) {
                log("ส่งคำสั่งไม่สำเร็จ: ${e.message}", "info", "error")
            }
        }
    }

    // --------------------------------------------------- SENSOR EVALUATION

    private fun refreshSensorReports() {
        val ui = _uiState.value
        val reports = if (ui.category == VehicleCategory.MOTO_ASIAN) {
            val o = _obdState.value
            SensorHealthEngine.evaluateMotoSensors(
                MotoSensorSnapshot(
                    isConnected = ui.isConnected,
                    hasReceivedData = o.hasReceivedData,
                    engineRunning = o.engineRunning,
                    rpm = if (o.hasReceivedData) o.rpm else null,
                    limiterRpmMax = o.limiterRpmMax,
                    ignitionDeg = o.ignitionDeg,
                    iacvValue = o.iacvValue,
                    throttlePct = if (o.hasReceivedData) o.throttlePct else null,
                    tpsVolt = o.tpsVolt,
                    mapKpa = if (o.hasReceivedData) o.mapKpa else null,
                    mapVolt = o.mapVolt,
                    airTempC = if (o.hasReceivedData) o.airTempC else null,
                    iatVolt = o.iatVolt,
                    injectorMs = o.injectorMs,
                    fuelFlowRate = o.fuelFlowRate,
                    afr = o.afr,
                    coefficient = o.coefficient,
                    trimStPct = if (o.hasReceivedData) o.trimStPct else null,
                    trimLtPct = if (o.hasReceivedData) o.trimLtPct else null,
                    o2Volts = if (o.hasReceivedData) o.o2Volts else null,
                    fuelPumpOn = o.fuelPumpOn,
                    engineTempC = if (o.hasReceivedData) o.coolantC else null,
                    ectVolt = o.ectVolt,
                    voltage = if (o.hasReceivedData) o.voltage else null,
                    sideStandDown = o.sideStandDown,
                    starterSwitchOn = o.starterSwitchOn,
                    relayStarterOn = o.relayStarterOn,
                    milOn = if (o.hasReceivedData) (o.milOn ?: o.mil) else null,
                    o2Samples = snapshotSamples(o2History),
                    tpsSamples = snapshotSamples(tpsHistory)
                )
            )
        } else {
            val e = _ebikeState.value
            SensorHealthEngine.evaluateEbikeSensors(
                EbikeSensorSnapshot(
                    isConnected = ui.isConnected,
                    hasReceivedData = e.hasReceivedData,
                    nominalVoltage = ui.selectedProfile.nominalVoltage,
                    packVoltage = e.packVoltage,
                    currentAmp = e.currentAmp,
                    socPct = e.socPct,
                    throttlePct = e.throttlePct,
                    throttleVolt = e.throttleVolt,
                    motorTempC = e.motorTempC,
                    controllerTempC = e.controllerTempC,
                    rpm = e.rpm,
                    hallOk = e.hallOk,
                    brakeActive = e.brakeActive,
                    voltageSamples = snapshotSamples(ebikeVoltHistory)
                )
            )
        }
        _uiState.update { it.copy(sensorReports = reports) }
    }

    private fun pushSample(buffer: ArrayDeque<Float>, value: Float, maxSize: Int) {
        if (!value.isFinite()) return
        synchronized(sampleLock) {
            buffer.addLast(value)
            while (buffer.size > maxSize) {
                buffer.removeFirst()
            }
        }
    }

    private fun snapshotSamples(buffer: ArrayDeque<Float>): List<Float> = synchronized(sampleLock) {
        buffer.toList()
    }

    private fun clearSampleHistories() = synchronized(sampleLock) {
        o2History.clear()
        tpsHistory.clear()
        ebikeVoltHistory.clear()
    }

    private fun emptyMotoSnapshot() = MotoSensorSnapshot(
        isConnected = false,
        hasReceivedData = false,
        engineRunning = false
    )

    override fun onCleared() {
        super.onCleared()
        pollJob?.cancel()
        pollJob = null
        val transport = btTransport
        btTransport = null
        obdEngine = null
        if (transport != null) {
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                runCatching { transport.close() }
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "motoboy_prefs"
        private const val KEY_LANGUAGE = "app_language"
    }
}
