package com.sirisakboy.ecuobd2.diagnostic

import kotlin.math.abs

enum class SensorHealth(val labelTh: String, val labelEn: String) {
    WAITING("รอข้อมูล", "Waiting"),
    NORMAL("ปกติ", "Normal"),
    DEGRADED("เสื่อมสภาพ", "Degraded"),
    FAULT("เสียหาย", "Fault");

    fun label(lang: AppLanguage): String = tr(lang, labelTh, labelEn)
}

enum class SensorGroup(val labelTh: String, val labelEn: String) {
    ENGINE_RPM("เครื่อง / ไฟจุดระเบิด", "Engine / Ignition"),
    AIR_THROTTLE("คันเร่ง / อากาศ", "Throttle / Air"),
    FUEL_EXHAUST("น้ำมัน / ไอเสีย", "Fuel / Exhaust"),
    TEMP_POWER("ความร้อน / แบตเตอรี่", "Temp / Battery"),
    SWITCH_SAFETY("สวิตช์ / รีเลย์", "Switches / Relays"),
    EBIKE_POWER("ระบบไฟ / แบต E-Bike", "E-Bike Power"),
    EBIKE_DRIVE("ขับเคลื่อน E-Bike", "E-Bike Drive");

    fun label(lang: AppLanguage): String = tr(lang, labelTh, labelEn)
}

data class SensorReport(
    val id: String,
    val nameTh: String,
    val nameEn: String,
    val shortCode: String,
    val group: SensorGroup,
    val status: SensorHealth,
    val valueText: String,
    val unit: String,
    val normalRangeText: String,
    val normalRangeEn: String,
    val normalizedRatio: Float?, // 0f..1f for calm gauge bar, null when waiting
    val summaryTh: String,
    val summaryEn: String,
    val checkNoDisassemblyTh: String,
    val checkNoDisassemblyEn: String,
    val saveCostTipTh: String,
    val saveCostTipEn: String
) {
    fun name(lang: AppLanguage): String = tr(lang, nameTh, nameEn)
    fun normalRange(lang: AppLanguage): String = tr(lang, normalRangeText, normalRangeEn)
    fun summary(lang: AppLanguage): String = tr(lang, summaryTh, summaryEn)
    fun checkNoDisassembly(lang: AppLanguage): String = tr(lang, checkNoDisassemblyTh, checkNoDisassemblyEn)
    fun saveCostTip(lang: AppLanguage): String = tr(lang, saveCostTipTh, saveCostTipEn)
}

data class MotoSensorSnapshot(
    val isConnected: Boolean,
    val hasReceivedData: Boolean,
    val engineRunning: Boolean,
    // Primary & Engine
    val rpm: Float? = null,
    val limiterRpmMax: Float? = null,
    val ignitionDeg: Float? = null,
    val iacvValue: Float? = null,
    // Air & Throttle (value + raw voltage)
    val throttlePct: Float? = null,
    val tpsVolt: Float? = null,
    val mapKpa: Float? = null,
    val mapVolt: Float? = null,
    val airTempC: Float? = null,
    val iatVolt: Float? = null,
    // Fuel & Exhaust
    val injectorMs: Float? = null,
    val fuelFlowRate: Float? = null,
    val afr: Float? = null,
    val coefficient: Float? = null,
    val trimStPct: Float? = null,
    val trimLtPct: Float? = null,
    val o2Volts: Float? = null,
    val fuelPumpOn: Boolean? = null,
    // Temperature & Power
    val engineTempC: Float? = null,
    val ectVolt: Float? = null,
    val voltage: Float? = null,
    // Switches & Safety Indicators
    val sideStandDown: Boolean? = null,
    val starterSwitchOn: Boolean? = null,
    val relayStarterOn: Boolean? = null,
    val milOn: Boolean? = null,
    // Rolling history
    val o2Samples: List<Float> = emptyList(),
    val tpsSamples: List<Float> = emptyList()
)

data class EbikeSensorSnapshot(
    val isConnected: Boolean,
    val hasReceivedData: Boolean,
    val nominalVoltage: Float,
    val packVoltage: Float?,
    val currentAmp: Float?,
    val socPct: Float?,
    val throttlePct: Float?,
    val throttleVolt: Float?,
    val motorTempC: Float?,
    val controllerTempC: Float?,
    val rpm: Float?,
    val hallOk: Boolean?,
    val brakeActive: Boolean?,
    val voltageSamples: List<Float>
)

private data class EvalOutcome(
    val status: SensorHealth,
    val summaryTh: String,
    val summaryEn: String
)

object SensorHealthEngine {

    /**
     * Evaluates all 23 Asian motorcycle Live_Dashboard sensors, voltages, actuators, and safety switches
     * so rural workshops can check condition without pulling off fragile plastic fairings.
     */
    fun evaluateMotoSensors(s: MotoSensorSnapshot): List<SensorReport> {
        val live = s.isConnected && s.hasReceivedData
        val reports = mutableListOf<SensorReport>()

        // ==================== GROUP 1: ENGINE / IGNITION ====================
        reports += evalNumeric(
            id = "rpm",
            copyKey = "rpm",
            shortCode = "RPM",
            group = SensorGroup.ENGINE_RPM,
            value = if (live) s.rpm else null,
            unit = "RPM",
            ratioMax = (s.limiterRpmMax ?: 12000f).coerceAtLeast(6000f),
            formatter = { "%.0f".format(it) }
        ) { rpm ->
            when {
                s.engineRunning && rpm <= 100f -> EvalOutcome(
                    SensorHealth.FAULT,
                    "เครื่องติดแต่ไม่มีสัญญาณรอบ ตรวจปลั๊ก CKP",
                    "Engine running with zero RPM signal — check CKP plug"
                )
                s.engineRunning && rpm < 950f -> EvalOutcome(
                    SensorHealth.DEGRADED,
                    "รอบเดินเบาต่ำกว่าเกณฑ์ อาจใกล้ดับ",
                    "Idle RPM too low — risk of stalling"
                )
                s.limiterRpmMax != null && rpm >= s.limiterRpmMax -> EvalOutcome(
                    SensorHealth.DEGRADED,
                    "แตะรอบตัดสูงสุดแล้ว",
                    "Reached maximum RPM limiter"
                )
                else -> EvalOutcome(
                    SensorHealth.NORMAL,
                    if (s.engineRunning) "รอบเครื่องเสถียร สัญญาณ CKP ปกติ" else "พร้อมรับสัญญาณเมื่อสตาร์ท",
                    if (s.engineRunning) "Stable RPM — CKP signal looks healthy" else "Ready to read RPM on cranking"
                )
            }
        }

        reports += evalNumeric(
            id = "rlim",
            copyKey = "rlim",
            shortCode = "RLIM",
            group = SensorGroup.ENGINE_RPM,
            value = if (live) s.limiterRpmMax else null,
            unit = "RPM",
            ratioMax = 14000f,
            formatter = { "%.0f".format(it) }
        ) { lim ->
            if (lim < 4000f) {
                EvalOutcome(
                    SensorHealth.DEGRADED,
                    "ค่าตัดรอบต่ำผิดปกติ อาจอยู่ในโหมดเซฟ/รีเซ็ตกล่อง",
                    "Rev limit unusually low — may be in safe/limp mode"
                )
            } else {
                EvalOutcome(
                    SensorHealth.NORMAL,
                    "ค่าจำกัดรอบตัดสูงสุดปกติ",
                    "ECU rev limiter ceiling is normal"
                )
            }
        }

        reports += evalNumeric(
            id = "ign",
            copyKey = "ign",
            shortCode = "IGN",
            group = SensorGroup.ENGINE_RPM,
            value = if (live) s.ignitionDeg else null,
            unit = "°",
            ratioMax = 45f,
            formatter = { "%.1f".format(it) }
        ) { deg ->
            when {
                deg < -5f || deg > 55f -> EvalOutcome(
                    SensorHealth.FAULT,
                    "องศาไฟหลุดช่วง ตรวจลิ่มจานไฟ/เซ็นเซอร์ CKP",
                    "Timing out of range — check flywheel key/CKP sensor"
                )
                s.engineRunning && deg < 4f -> EvalOutcome(
                    SensorHealth.DEGRADED,
                    "ไฟแก่/อ่อนผิดปกติขณะเดินเบา",
                    "Abnormal advance angle at idle"
                )
                else -> EvalOutcome(
                    SensorHealth.NORMAL,
                    "จังหวะไฟจุดระเบิดปกติ",
                    "Ignition timing looks healthy"
                )
            }
        }

        reports += evalNumeric(
            id = "iacv",
            copyKey = "iacv",
            shortCode = "IACV",
            group = SensorGroup.ENGINE_RPM,
            value = if (live) s.iacvValue else null,
            unit = "step",
            ratioMax = 120f,
            formatter = { "%.0f".format(it) }
        ) { step ->
            when {
                step <= 0f || step >= 120f -> EvalOutcome(
                    SensorHealth.FAULT,
                    "ค่าสุดสเกล คาดว่ามอเตอร์ IACV ติดหรือสายขาด",
                    "At scale limit — IACV motor likely jammed or open circuit"
                )
                step > 85f -> EvalOutcome(
                    SensorHealth.DEGRADED,
                    "วาล์วเปิดสูงเกินไป รอบเดินเบาอาจรั่วอากาศหรือเขม่าตัน",
                    "High step count — check for air leaks or carbon buildup"
                )
                else -> EvalOutcome(
                    SensorHealth.NORMAL,
                    "การคุมรอบเดินเบาปกติ",
                    "Idle air control operating normally"
                )
            }
        }

        // ==================== GROUP 2: AIR / THROTTLE ====================
        val tpsJitter = computeJitter(s.tpsSamples)
        reports += evalNumeric(
            id = "tps",
            copyKey = "tps",
            shortCode = "TPS",
            group = SensorGroup.AIR_THROTTLE,
            value = if (live) s.throttlePct else null,
            unit = "%",
            ratioMax = 100f,
            formatter = { "%.1f".format(it) }
        ) { pct ->
            when {
                pct < 0f || pct > 100f -> EvalOutcome(
                    SensorHealth.FAULT,
                    "ค่าคันเร่งผิดช่วง",
                    "TPS percentage out of valid range"
                )
                !s.engineRunning && pct > 98f -> EvalOutcome(
                    SensorHealth.DEGRADED,
                    "คันเร่งอยู่ที่ 100% — หากปล่อยมือแล้วยังค้างให้ตรวจสาย/กราวด์ TPS",
                    "Throttle at 100% — if hand is off grip, check TPS wiring/ground"
                )
                tpsJitter > 18f -> EvalOutcome(
                    SensorHealth.DEGRADED,
                    "สัญญาณคันเร่งกระโดด/สะดุด เริ่มเสื่อมสภาพ",
                    "Jumpy throttle signal — wear or dirty track suspected"
                )
                else -> EvalOutcome(
                    SensorHealth.NORMAL,
                    "สัญญาณคันเร่งเรียบ ตอบสนองดี",
                    "Smooth and responsive throttle signal"
                )
            }
        }

        reports += evalNumeric(
            id = "tps_v",
            copyKey = "tps_v",
            shortCode = "TPS Volt",
            group = SensorGroup.AIR_THROTTLE,
            value = if (live) s.tpsVolt else null,
            unit = "V",
            ratioMax = 5f,
            formatter = { "%.2f".format(it) }
        ) { v ->
            when {
                v < 0.25f || v > 4.92f -> EvalOutcome(
                    SensorHealth.FAULT,
                    "ขาดวงจรหรือช็อตไฟ 5V/กราวด์",
                    "Open circuit or short to 5V/ground"
                )
                (s.throttlePct ?: 0f) < 3f && v > 0.85f -> EvalOutcome(
                    SensorHealth.DEGRADED,
                    "แรงดันเดินเบาสูงเกิน ควรรีเซ็ต TPS",
                    "Closed-throttle voltage high — try TPS reset"
                )
                else -> EvalOutcome(
                    SensorHealth.NORMAL,
                    "แรงดัน TPS อยู่ในเกณฑ์มาตรฐาน",
                    "TPS raw voltage within spec"
                )
            }
        }

        reports += evalNumeric(
            id = "map",
            copyKey = "map",
            shortCode = "MAP",
            group = SensorGroup.AIR_THROTTLE,
            value = if (live) s.mapKpa else null,
            unit = "kPa",
            ratioMax = 115f,
            formatter = { "%.0f".format(it) }
        ) { kpa ->
            when {
                kpa <= 8f || kpa >= 120f -> EvalOutcome(
                    SensorHealth.FAULT,
                    "ไม่พบแรงดันท่อไอดีที่ถูกต้อง",
                    "Invalid manifold pressure reading"
                )
                s.engineRunning && (s.rpm ?: 0f) in 1000f..2200f && kpa > 65f -> EvalOutcome(
                    SensorHealth.DEGRADED,
                    "แรงดันเดินเบาสูง อาจมีอากาศรั่ว/วาล์วยัน",
                    "High idle pressure — check vacuum leak or tight valves"
                )
                !s.engineRunning && (kpa < 80f || kpa > 110f) -> EvalOutcome(
                    SensorHealth.DEGRADED,
                    "ค่าขณะดับเครื่องไม่ตรงความดันบรรยากาศ",
                    "Key-ON pressure does not match barometric air"
                )
                else -> EvalOutcome(
                    SensorHealth.NORMAL,
                    "แรงดันท่อไอดีปกติ",
                    "Manifold pressure looks healthy"
                )
            }
        }

        reports += evalNumeric(
            id = "map_v",
            copyKey = "map_v",
            shortCode = "MAP Volt",
            group = SensorGroup.AIR_THROTTLE,
            value = if (live) s.mapVolt else null,
            unit = "V",
            ratioMax = 5f,
            formatter = { "%.2f".format(it) }
        ) { v ->
            if (v < 0.25f || v > 4.90f) {
                EvalOutcome(
                    SensorHealth.FAULT,
                    "สายสัญญาณขาดหรือช็อตไฟ 5V",
                    "Signal open or shorted to 5V"
                )
            } else {
                EvalOutcome(
                    SensorHealth.NORMAL,
                    "แรงดันขาออก MAP ปกติ",
                    "MAP output voltage is normal"
                )
            }
        }

        reports += evalNumeric(
            id = "iat",
            copyKey = "iat",
            shortCode = "IAT Temp",
            group = SensorGroup.AIR_THROTTLE,
            value = if (live) s.airTempC else null,
            unit = "°C",
            ratioMax = 100f,
            formatter = { "%.0f".format(it) }
        ) { t ->
            when {
                t <= -25f || t >= 95f -> EvalOutcome(
                    SensorHealth.FAULT,
                    "ค่าอุณหภูมิหลุดช่วง ตรวจปลั๊กกรองอากาศ",
                    "Reading out of range — check airbox connector"
                )
                t >= 60f -> EvalOutcome(
                    SensorHealth.DEGRADED,
                    "อากาศเข้าค่อนข้างร้อน",
                    "Intake air is running warm"
                )
                else -> EvalOutcome(
                    SensorHealth.NORMAL,
                    "อุณหภูมิอากาศเข้าปกติ",
                    "Intake air temperature is normal"
                )
            }
        }

        reports += evalNumeric(
            id = "iat_v",
            copyKey = "iat_v",
            shortCode = "IAT Volt",
            group = SensorGroup.AIR_THROTTLE,
            value = if (live) s.iatVolt else null,
            unit = "V",
            ratioMax = 5f,
            formatter = { "%.2f".format(it) }
        ) { v ->
            if (v < 0.20f || v > 4.85f) {
                EvalOutcome(
                    SensorHealth.FAULT,
                    "สายขาดหรือช็อตลงกราวด์",
                    "Open circuit or short to ground"
                )
            } else {
                EvalOutcome(
                    SensorHealth.NORMAL,
                    "แรงดันเทอร์มิสเตอร์อากาศเข้าปกติ",
                    "IAT thermistor voltage is normal"
                )
            }
        }

        // ==================== GROUP 3: FUEL / EXHAUST ====================
        reports += evalNumeric(
            id = "inj",
            copyKey = "inj",
            shortCode = "Injector",
            group = SensorGroup.FUEL_EXHAUST,
            value = if (live) s.injectorMs else null,
            unit = "ms",
            ratioMax = 12f,
            formatter = { "%.2f".format(it) }
        ) { ms ->
            when {
                s.engineRunning && (ms <= 0.2f || ms > 15f) -> EvalOutcome(
                    SensorHealth.FAULT,
                    "เวลาฉีดผิดปกติมาก ตรวจหัวฉีด/ปั๊มติ๊ก",
                    "Extreme pulse width — check injector or fuel pump"
                )
                s.engineRunning && (s.rpm ?: 0f) < 2000f && ms > 4.2f -> EvalOutcome(
                    SensorHealth.DEGRADED,
                    "สั่งฉีดนานเกินปกติ (หัวฉีดเริ่มตันหรือแรงดันน้ำมันตก)",
                    "Long idle pulse — injector may be fouled or fuel pressure low"
                )
                else -> EvalOutcome(
                    SensorHealth.NORMAL,
                    "จังหวะการฉีดน้ำมันอยู่ในช่วงปกติ",
                    "Injector pulse width within normal range"
                )
            }
        }

        reports += evalNumeric(
            id = "ffr",
            copyKey = "ffr",
            shortCode = "Fuel Flow",
            group = SensorGroup.FUEL_EXHAUST,
            value = if (live) s.fuelFlowRate else null,
            unit = "L/h",
            ratioMax = 3.5f,
            formatter = { "%.2f".format(it) }
        ) { flow ->
            if (s.engineRunning && (s.rpm ?: 0f) < 2000f && flow > 0.9f) {
                EvalOutcome(
                    SensorHealth.DEGRADED,
                    "อัตราสิ้นเปลืองเดินเบาสูงผิดปกติ",
                    "Idle fuel flow higher than expected"
                )
            } else {
                EvalOutcome(
                    SensorHealth.NORMAL,
                    "อัตราการจ่ายน้ำมันสมดุล",
                    "Fuel flow rate looks balanced"
                )
            }
        }

        reports += evalNumeric(
            id = "afr",
            copyKey = "afr",
            shortCode = "AFR",
            group = SensorGroup.FUEL_EXHAUST,
            value = if (live) s.afr else null,
            unit = ":1",
            ratioMax = 20f,
            formatter = { "%.1f".format(it) }
        ) { afr ->
            when {
                afr < 10.5f || afr > 18.5f -> EvalOutcome(
                    SensorHealth.FAULT,
                    if (afr > 18.5f) "บางจัด เสี่ยงเครื่องร้อน/ลูกสูบเสียหาย" else "หนาจัด หัวเทียนบอดง่าย",
                    if (afr > 18.5f) "Critically lean — overheating risk" else "Critically rich — plug fouling risk"
                )
                afr < 12.5f || afr > 15.8f -> EvalOutcome(
                    SensorHealth.DEGRADED,
                    if (afr > 15.8f) "ส่วนผสมเริ่มบาง" else "ส่วนผสมเริ่มหนา",
                    if (afr > 15.8f) "Mixture running lean" else "Mixture running rich"
                )
                else -> EvalOutcome(
                    SensorHealth.NORMAL,
                    "ส่วนผสมอากาศ–น้ำมันกำลังดี",
                    "Air–fuel ratio is well balanced"
                )
            }
        }

        val effectiveCoef = if (live) (s.coefficient ?: s.trimStPct) else null
        val isCoefMode = s.coefficient != null
        reports += evalNumeric(
            id = "coef",
            copyKey = if (isCoefMode) "coef_mul" else "coef_trim",
            shortCode = "Coefficient",
            group = SensorGroup.FUEL_EXHAUST,
            value = effectiveCoef,
            unit = if (isCoefMode) "×" else "%",
            ratioMax = if (isCoefMode) 1.5f else 25f,
            formatter = { if (isCoefMode) "%.2f".format(it) else "%+.1f".format(it) }
        ) { valNum ->
            if (isCoefMode) {
                when {
                    abs(valNum - 1f) >= 0.22f -> EvalOutcome(
                        SensorHealth.FAULT,
                        "กล่องต้องชดเชยน้ำมันสูงมาก ตรวจรั่ว/แรงดันน้ำมัน",
                        "Heavy fuel correction — check air leaks or fuel pressure"
                    )
                    abs(valNum - 1f) >= 0.10f -> EvalOutcome(
                        SensorHealth.DEGRADED,
                        "ค่าชดเชยเริ่มเบี่ยงออกจากปกติ",
                        "Fuel correction drifting away from 1.00"
                    )
                    else -> EvalOutcome(
                        SensorHealth.NORMAL,
                        "ค่าชดเชยน้ำมันสมดุล",
                        "Fuel correction factor is balanced"
                    )
                }
            } else {
                val lt = abs(s.trimLtPct ?: 0f)
                when {
                    abs(valNum) >= 22f || lt >= 22f -> EvalOutcome(
                        SensorHealth.FAULT,
                        "ค่าชดเชยน้ำมันเพี้ยนสูงมาก",
                        "Extreme fuel trim deviation"
                    )
                    abs(valNum) >= 10f || lt >= 10f -> EvalOutcome(
                        SensorHealth.DEGRADED,
                        if (valNum > 0) "กล่องกำลังเพิ่มน้ำมันชดเชย" else "กล่องกำลังลดน้ำมันชดเชย",
                        if (valNum > 0) "ECU is adding extra fuel" else "ECU is pulling fuel back"
                    )
                    else -> EvalOutcome(
                        SensorHealth.NORMAL,
                        "ส่วนผสมน้ำมันสมดุลดี",
                        "Fuel trim looks well balanced"
                    )
                }
            }
        }

        val o2Span = if (s.o2Samples.size >= 5) {
            (s.o2Samples.maxOrNull() ?: 0f) - (s.o2Samples.minOrNull() ?: 0f)
        } else -1f
        reports += evalNumeric(
            id = "o2",
            copyKey = "o2",
            shortCode = "O2 Volt",
            group = SensorGroup.FUEL_EXHAUST,
            value = if (live) s.o2Volts else null,
            unit = "V",
            ratioMax = 1.0f,
            formatter = { "%.3f".format(it) }
        ) { v ->
            when {
                v < 0f || v > 1.25f -> EvalOutcome(
                    SensorHealth.FAULT,
                    "แรงดันเกินช่วงมาตรฐาน เสี่ยงสายช็อต",
                    "Voltage out of range — check for shorted wire"
                )
                s.engineRunning && (s.engineTempC ?: 0f) >= 65f && o2Span in 0f..0.08f -> EvalOutcome(
                    SensorHealth.DEGRADED,
                    "สัญญาณแกว่งช้าหรือค้างนิ่ง เริ่มเสื่อม/เขม่าเกาะ",
                    "Sluggish or flat O2 signal — aging or carbon-fouled"
                )
                else -> EvalOutcome(
                    SensorHealth.NORMAL,
                    "สัญญาณ O2 ตอบสนองปกติ",
                    "O2 sensor responding normally"
                )
            }
        }

        reports += evalSwitch(
            id = "fpump",
            copyKey = "fpump",
            shortCode = "Fuel Pump",
            group = SensorGroup.FUEL_EXHAUST,
            state = if (live) s.fuelPumpOn else null,
            trueText = "ON",
            falseText = "OFF"
        ) { on ->
            if (!on && s.engineRunning) {
                EvalOutcome(
                    SensorHealth.FAULT,
                    "เครื่องติดแต่สถานะปั๊มติ๊ก OFF ตรวจรีเลย์",
                    "Pump reports OFF while engine runs — check relay"
                )
            } else {
                EvalOutcome(
                    SensorHealth.NORMAL,
                    if (on) "รีเลย์สั่งจ่ายไฟให้ปั๊มติ๊กปกติ" else "ตัดไฟปั๊มตามเงื่อนไขกล่อง",
                    if (on) "Fuel pump relay energized normally" else "Pump paused by ECU logic"
                )
            }
        }

        // ==================== GROUP 4: TEMP / POWER ====================
        reports += evalNumeric(
            id = "ect",
            copyKey = "ect",
            shortCode = "Suhu Mesin",
            group = SensorGroup.TEMP_POWER,
            value = if (live) s.engineTempC else null,
            unit = "°C",
            ratioMax = 130f,
            formatter = { "%.0f".format(it) }
        ) { t ->
            when {
                t <= -30f || t >= 128f -> EvalOutcome(
                    SensorHealth.FAULT,
                    "อ่านค่าสุดสเกล (สายขาดหรือช็อตลงกราวด์)",
                    "Extreme reading — open or shorted circuit"
                )
                t >= 106f -> EvalOutcome(
                    SensorHealth.DEGRADED,
                    "เครื่องเริ่มร้อนสูง ควรเช็กพัดลม/น้ำหล่อเย็น",
                    "Running hot — inspect fan and coolant level"
                )
                s.engineRunning && t < 45f -> EvalOutcome(
                    SensorHealth.DEGRADED,
                    "อุณหภูมิขึ้นช้า อาจต้องอุ่นเครื่องเพิ่ม",
                    "Warming up slowly — let engine reach temp"
                )
                else -> EvalOutcome(
                    SensorHealth.NORMAL,
                    "อุณหภูมิทำงานอยู่ในช่วงเหมาะสม",
                    "Operating temperature looks healthy"
                )
            }
        }

        reports += evalNumeric(
            id = "ect_v",
            copyKey = "ect_v",
            shortCode = "EOT/ECT V",
            group = SensorGroup.TEMP_POWER,
            value = if (live) s.ectVolt else null,
            unit = "V",
            ratioMax = 5f,
            formatter = { "%.2f".format(it) }
        ) { v ->
            if (v < 0.15f || v > 4.85f) {
                EvalOutcome(
                    SensorHealth.FAULT,
                    "สายขาดวงจรหรือช็อตลงกราวด์",
                    "Open circuit or short to ground"
                )
            } else {
                EvalOutcome(
                    SensorHealth.NORMAL,
                    "แรงดันเซ็นเซอร์ความร้อนปกติ",
                    "Temperature sensor voltage is normal"
                )
            }
        }

        reports += evalNumeric(
            id = "volt",
            copyKey = "volt",
            shortCode = "Baterai",
            group = SensorGroup.TEMP_POWER,
            value = if (live) s.voltage else null,
            unit = "V",
            ratioMax = 16f,
            formatter = { "%.2f".format(it) }
        ) { v ->
            when {
                v < 11.4f -> EvalOutcome(
                    SensorHealth.FAULT,
                    "ไฟแบตต่ำมาก สตาร์ทติดยาก",
                    "Battery critically low — hard start likely"
                )
                v > 15.5f -> EvalOutcome(
                    SensorHealth.FAULT,
                    "ไฟชาร์จสูงเกิน! เสี่ยงกล่อง ECU เสียหาย",
                    "Overcharging! Risk of ECU damage"
                )
                (!s.engineRunning && v < 12.2f) || (s.engineRunning && v < 12.9f) -> EvalOutcome(
                    SensorHealth.DEGRADED,
                    "แบตอ่อนหรือระบบชาร์จเริ่มจ่ายไฟต่ำ",
                    "Weak battery or low charging output"
                )
                else -> EvalOutcome(
                    SensorHealth.NORMAL,
                    "แรงดันแบตและไฟชาร์จปกติ",
                    "Battery and charging voltage are healthy"
                )
            }
        }

        // ==================== GROUP 5: SWITCHES / SAFETY ====================
        reports += evalSwitch(
            id = "stand",
            copyKey = "stand",
            shortCode = "Switch Stand",
            group = SensorGroup.SWITCH_SAFETY,
            state = if (live) s.sideStandDown else null,
            trueText = "ON",
            falseText = "OFF"
        ) { down ->
            if (down) {
                EvalOutcome(
                    SensorHealth.DEGRADED,
                    "ขาตั้งข้างยังลงอยู่ — ระบบจะตัดสตาร์ท/ตัดไฟเครื่อง",
                    "Side stand is DOWN — starter/ignition cutout active"
                )
            } else {
                EvalOutcome(
                    SensorHealth.NORMAL,
                    "สวิตช์ขาตั้งเก็บขึ้นปกติ พร้อมสตาร์ท",
                    "Side stand stowed — ready to start"
                )
            }
        }

        reports += evalSwitch(
            id = "starter",
            copyKey = "starter",
            shortCode = "Starter",
            group = SensorGroup.SWITCH_SAFETY,
            state = if (live) s.starterSwitchOn else null,
            trueText = "ON",
            falseText = "OFF"
        ) { pressed ->
            if (pressed && s.engineRunning) {
                EvalOutcome(
                    SensorHealth.DEGRADED,
                    "เครื่องติดแล้วแต่ปุ่มสตาร์ทยังขึ้น ON — อาจค้าง",
                    "Starter button still reads ON while running — may be stuck"
                )
            } else {
                EvalOutcome(
                    SensorHealth.NORMAL,
                    if (pressed) "รับสัญญาณปุ่มสตาร์ทปกติ" else "ปล่อยปุ่มสตาร์ทปกติ",
                    if (pressed) "Starter button input detected" else "Starter button released normally"
                )
            }
        }

        reports += evalSwitch(
            id = "relay_starter",
            copyKey = "relay_starter",
            shortCode = "Relay Starter",
            group = SensorGroup.SWITCH_SAFETY,
            state = if (live) s.relayStarterOn else null,
            trueText = "ON",
            falseText = "OFF"
        ) { on ->
            if (on && s.engineRunning) {
                EvalOutcome(
                    SensorHealth.DEGRADED,
                    "รีเลย์สตาร์ทค้างขณะเครื่องติด ควรหยุดเช็ก",
                    "Starter relay stuck ON while running — inspect immediately"
                )
            } else {
                EvalOutcome(
                    SensorHealth.NORMAL,
                    if (on) "กล่องสั่งงานรีเลย์สตาร์ทปกติ" else "สถานะรีเลย์ปกติ",
                    if (on) "ECU engaging starter relay normally" else "Starter relay standing by"
                )
            }
        }

        reports += evalSwitch(
            id = "mil",
            copyKey = "mil",
            shortCode = "MIL Indikator",
            group = SensorGroup.SWITCH_SAFETY,
            state = if (live) s.milOn else null,
            trueText = "ON",
            falseText = "OFF"
        ) { on ->
            if (on) {
                EvalOutcome(
                    SensorHealth.FAULT,
                    "ไฟเครื่องติด — เปิดแท็บโค้ดปัญหาเพื่ออ่านรหัส",
                    "MIL is ON — open the DTC tab to read stored codes"
                )
            } else {
                EvalOutcome(
                    SensorHealth.NORMAL,
                    "ไม่พบการสั่งเปิดไฟเตือนเครื่องยนต์",
                    "No check-engine alert commanded"
                )
            }
        }

        return reports
    }

    fun evaluateEbikeSensors(s: EbikeSensorSnapshot): List<SensorReport> {
        val live = s.isConnected && s.hasReceivedData
        val nom = s.nominalVoltage.coerceAtLeast(36f)
        val sag = if (s.voltageSamples.size >= 4) {
            (s.voltageSamples.maxOrNull() ?: 0f) - (s.voltageSamples.minOrNull() ?: 0f)
        } else 0f
        val packRange = "%.0f–%.0f V".format(nom * 0.88f, nom * 1.20f)

        return listOf(
            evalNumeric(
                id = "pack_v",
                copyKey = "pack_v",
                shortCode = "PACK V",
                group = SensorGroup.EBIKE_POWER,
                value = if (live) s.packVoltage else null,
                unit = "V",
                ratioMax = nom * 1.25f,
                formatter = { "%.1f".format(it) },
                overrideRangeTh = packRange,
                overrideRangeEn = packRange
            ) { pv ->
                when {
                    pv < nom * 0.78f || pv > nom * 1.24f -> EvalOutcome(
                        SensorHealth.FAULT,
                        "แรงดันหลุดพิกัด เสี่ยง BMS ตัดการทำงาน",
                        "Pack voltage outside limits — BMS cutoff risk"
                    )
                    pv < nom * 0.88f || sag > nom * 0.12f -> EvalOutcome(
                        SensorHealth.DEGRADED,
                        "แรงดันตกวูบขณะโหลด เซลล์อาจเริ่มเสื่อม",
                        "Heavy voltage sag under load — aging cells likely"
                    )
                    else -> EvalOutcome(
                        SensorHealth.NORMAL,
                        "แรงดันแบตแพ็กเสถียรดี",
                        "Battery pack voltage looks stable"
                    )
                }
            },
            evalNumeric(
                id = "amp",
                copyKey = "amp",
                shortCode = "CURRENT",
                group = SensorGroup.EBIKE_POWER,
                value = if (live) s.currentAmp else null,
                unit = "A",
                ratioMax = 70f,
                formatter = { "%.1f".format(it) }
            ) { amp ->
                when {
                    abs(amp) > 65f -> EvalOutcome(
                        SensorHealth.FAULT,
                        "กระแสสูงผิดปกติ ระวังสายเฟสช็อต",
                        "Dangerously high current — check for phase short"
                    )
                    abs(amp) > 45f -> EvalOutcome(
                        SensorHealth.DEGRADED,
                        "กระแสสูง เช็กเบรกสีจาน/ลูกปืนล้อ",
                        "High load current — check brake drag or bearings"
                    )
                    else -> EvalOutcome(
                        SensorHealth.NORMAL,
                        "การดึงกระแสอยู่ในช่วงปลอดภัย",
                        "Current draw within safe range"
                    )
                }
            },
            evalNumeric(
                id = "soc",
                copyKey = "soc",
                shortCode = "SOC",
                group = SensorGroup.EBIKE_POWER,
                value = if (live) s.socPct else null,
                unit = "%",
                ratioMax = 100f,
                formatter = { "%.0f".format(it) }
            ) { soc ->
                when {
                    soc < 10f -> EvalOutcome(
                        SensorHealth.FAULT,
                        "แบตต่ำมาก เสี่ยงแรงดันตกจนกล่องตัด",
                        "Very low charge — controller undervoltage risk"
                    )
                    soc < 25f -> EvalOutcome(
                        SensorHealth.DEGRADED,
                        "แบตใกล้หมด แนะนำชาร์จก่อนเทส",
                        "Low battery — charge before load testing"
                    )
                    else -> EvalOutcome(
                        SensorHealth.NORMAL,
                        "ระดับแบตพร้อมใช้งาน",
                        "Battery charge level ready"
                    )
                }
            },
            evalNumeric(
                id = "thr_e",
                copyKey = "thr_e",
                shortCode = "THROTTLE",
                group = SensorGroup.EBIKE_DRIVE,
                value = if (live) (s.throttleVolt ?: s.throttlePct) else null,
                unit = if (s.throttleVolt != null) "V" else "%",
                ratioMax = if (s.throttleVolt != null) 5f else 100f,
                formatter = { if (s.throttleVolt != null) "%.2f".format(it) else "%.0f".format(it) }
            ) { v ->
                val fault = if (s.throttleVolt != null) (v < 0.3f || v > 4.8f) else (v < 0f || v > 100f)
                if (fault) {
                    EvalOutcome(
                        SensorHealth.FAULT,
                        "แรงดันคันเร่งหลุดช่วง เสี่ยงสายขาดหรือฮอลล์เสีย",
                        "Throttle signal out of range — check wire or hall sensor"
                    )
                } else {
                    EvalOutcome(
                        SensorHealth.NORMAL,
                        "สัญญาณคันเร่งฮอลล์ปกติ",
                        "Hall throttle signal looks healthy"
                    )
                }
            },
            evalSwitch(
                id = "hall",
                copyKey = "hall",
                shortCode = "HALL",
                group = SensorGroup.EBIKE_DRIVE,
                state = if (live) s.hallOk else null,
                trueText = "OK",
                falseText = "ERR"
            ) { ok ->
                if (ok) {
                    EvalOutcome(
                        SensorHealth.NORMAL,
                        "เซ็นเซอร์ฮอลล์ทั้ง 3 เฟสตอบสนองปกติ",
                        "All 3 motor hall phases responding normally"
                    )
                } else {
                    EvalOutcome(
                        SensorHealth.FAULT,
                        "พบความผิดปกติของฮอลล์มอเตอร์",
                        "Motor hall sensor fault detected"
                    )
                }
            },
            evalNumeric(
                id = "tmot",
                copyKey = "tmot",
                shortCode = "T-MOT",
                group = SensorGroup.TEMP_POWER,
                value = if (live) s.motorTempC else null,
                unit = "°C",
                ratioMax = 110f,
                formatter = { "%.0f".format(it) }
            ) { t ->
                when {
                    t >= 100f || t <= -20f -> EvalOutcome(
                        SensorHealth.FAULT,
                        "ร้อนเกินพิกัดหรือเซ็นเซอร์เทอร์มิสเตอร์ผิดปกติ",
                        "Overtemp limit or thermistor fault"
                    )
                    t >= 78f -> EvalOutcome(
                        SensorHealth.DEGRADED,
                        "มอเตอร์เริ่มร้อนสูง ควรพักก่อนเร่งต่อ",
                        "Motor running hot — let it cool before pushing"
                    )
                    else -> EvalOutcome(
                        SensorHealth.NORMAL,
                        "ความร้อนมอเตอร์ปกติ",
                        "Motor temperature looks normal"
                    )
                }
            },
            evalNumeric(
                id = "tctrl",
                copyKey = "tctrl",
                shortCode = "T-CTRL",
                group = SensorGroup.TEMP_POWER,
                value = if (live) s.controllerTempC else null,
                unit = "°C",
                ratioMax = 100f,
                formatter = { "%.0f".format(it) }
            ) { t ->
                when {
                    t >= 90f || t <= -20f -> EvalOutcome(
                        SensorHealth.FAULT,
                        "กล่องร้อนเกินพิกัด เสี่ยง MOSFET เสียหาย",
                        "Controller overheating — MOSFET damage risk"
                    )
                    t >= 68f -> EvalOutcome(
                        SensorHealth.DEGRADED,
                        "กล่องเริ่มร้อน เช็กการระบายอากาศและขั้วสาย",
                        "Controller warm — check cooling and wire joints"
                    )
                    else -> EvalOutcome(
                        SensorHealth.NORMAL,
                        "ความร้อนกล่องคอนโทรลปกติ",
                        "Controller temperature is normal"
                    )
                }
            },
            evalSwitch(
                id = "brake",
                copyKey = "brake",
                shortCode = "BRAKE",
                group = SensorGroup.SWITCH_SAFETY,
                state = if (live) s.brakeActive else null,
                trueText = "ON",
                falseText = "OFF"
            ) { active ->
                if (active) {
                    EvalOutcome(
                        SensorHealth.DEGRADED,
                        "กำลังตัดไฟเบรก — หากปล่อยแล้วแสดงว่าสวิตช์ค้าง",
                        "Brake cutoff active — if levers released, switch is stuck"
                    )
                } else {
                    EvalOutcome(
                        SensorHealth.NORMAL,
                        "สวิตช์เบรกปล่อยสนิท พร้อมส่งกำลัง",
                        "Brake levers released — drive enabled"
                    )
                }
            }
        )
    }

    private fun evalNumeric(
        id: String,
        copyKey: String,
        shortCode: String,
        group: SensorGroup,
        value: Float?,
        unit: String,
        ratioMax: Float,
        formatter: (Float) -> String,
        overrideRangeTh: String? = null,
        overrideRangeEn: String? = null,
        evaluator: (Float) -> EvalOutcome
    ): SensorReport {
        val copy = SensorTextCatalog[copyKey]
        val rangeTh = overrideRangeTh ?: copy.normalRangeTh
        val rangeEn = overrideRangeEn ?: copy.normalRangeEn
        if (value == null || !value.isFinite()) {
            return SensorReport(
                id = id,
                nameTh = copy.nameTh,
                nameEn = copy.nameEn,
                shortCode = shortCode,
                group = group,
                status = SensorHealth.WAITING,
                valueText = "--",
                unit = unit,
                normalRangeText = rangeTh,
                normalRangeEn = rangeEn,
                normalizedRatio = null,
                summaryTh = "รอรับค่าจริงจาก Bluetooth SPP",
                summaryEn = "Waiting for live value over Bluetooth SPP",
                checkNoDisassemblyTh = copy.checkTh,
                checkNoDisassemblyEn = copy.checkEn,
                saveCostTipTh = copy.saveTipTh,
                saveCostTipEn = copy.saveTipEn
            )
        }
        val out = evaluator(value)
        return SensorReport(
            id = id,
            nameTh = copy.nameTh,
            nameEn = copy.nameEn,
            shortCode = shortCode,
            group = group,
            status = out.status,
            valueText = formatter(value),
            unit = unit,
            normalRangeText = rangeTh,
            normalRangeEn = rangeEn,
            normalizedRatio = (value / ratioMax.coerceAtLeast(1f)).takeIf { it.isFinite() }?.coerceIn(0f, 1f),
            summaryTh = out.summaryTh,
            summaryEn = out.summaryEn,
            checkNoDisassemblyTh = copy.checkTh,
            checkNoDisassemblyEn = copy.checkEn,
            saveCostTipTh = copy.saveTipTh,
            saveCostTipEn = copy.saveTipEn
        )
    }

    private fun evalSwitch(
        id: String,
        copyKey: String,
        shortCode: String,
        group: SensorGroup,
        state: Boolean?,
        trueText: String,
        falseText: String,
        evaluator: (Boolean) -> EvalOutcome
    ): SensorReport {
        val copy = SensorTextCatalog[copyKey]
        if (state == null) {
            return SensorReport(
                id = id,
                nameTh = copy.nameTh,
                nameEn = copy.nameEn,
                shortCode = shortCode,
                group = group,
                status = SensorHealth.WAITING,
                valueText = "--",
                unit = "",
                normalRangeText = copy.normalRangeTh,
                normalRangeEn = copy.normalRangeEn,
                normalizedRatio = null,
                summaryTh = "รอรับสถานะจริงจาก Bluetooth SPP",
                summaryEn = "Waiting for live switch state over Bluetooth SPP",
                checkNoDisassemblyTh = copy.checkTh,
                checkNoDisassemblyEn = copy.checkEn,
                saveCostTipTh = copy.saveTipTh,
                saveCostTipEn = copy.saveTipEn
            )
        }
        val out = evaluator(state)
        return SensorReport(
            id = id,
            nameTh = copy.nameTh,
            nameEn = copy.nameEn,
            shortCode = shortCode,
            group = group,
            status = out.status,
            valueText = if (state) trueText else falseText,
            unit = "",
            normalRangeText = copy.normalRangeTh,
            normalRangeEn = copy.normalRangeEn,
            normalizedRatio = if (state) 1f else 0f,
            summaryTh = out.summaryTh,
            summaryEn = out.summaryEn,
            checkNoDisassemblyTh = copy.checkTh,
            checkNoDisassemblyEn = copy.checkEn,
            saveCostTipTh = copy.saveTipTh,
            saveCostTipEn = copy.saveTipEn
        )
    }

    private fun computeJitter(samples: List<Float>): Float {
        if (samples.size < 4) return 0f
        var maxJump = 0f
        for (i in 1 until samples.size) {
            val jump = abs(samples[i] - samples[i - 1])
            if (jump > maxJump) maxJump = jump
        }
        return maxJump
    }
}
