package com.sirisakboy.ecuobd2.diagnostic

import kotlin.math.abs

enum class SensorHealth(val labelTh: String) {
    WAITING("รอข้อมูล"),
    NORMAL("ปกติ"),
    DEGRADED("เสื่อมสภาพ"),
    FAULT("เสียหาย")
}

data class SensorReport(
    val id: String,
    val nameTh: String,
    val shortCode: String,
    val status: SensorHealth,
    val valueText: String,
    val unit: String,
    val normalRangeText: String,
    val normalizedRatio: Float?, // 0f..1f for calm gauge bar, null when waiting
    val summaryTh: String,
    val checkNoDisassemblyTh: String,
    val saveCostTipTh: String
)

data class MotoSensorSnapshot(
    val isConnected: Boolean,
    val hasReceivedData: Boolean,
    val engineRunning: Boolean,
    val rpm: Float,
    val throttlePct: Float,
    val coolantC: Float,
    val airTempC: Float,
    val mapKpa: Float,
    val o2Volts: Float,
    val voltage: Float,
    val trimStPct: Float,
    val trimLtPct: Float,
    val o2Samples: List<Float>,
    val tpsSamples: List<Float>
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

object SensorHealthEngine {

    fun evaluateMotoSensors(s: MotoSensorSnapshot): List<SensorReport> {
        if (!s.isConnected || !s.hasReceivedData) {
            return listOf(
                waitingReport("tps", "เซ็นเซอร์คันเร่ง", "TPS", "%", "0–100%", "บิดคันเร่งช้าๆ เช็กว่าตัวเลขไล่ขึ้นเรียบไม่สะดุดโดยไม่ต้องเปิดฝา"),
                waitingReport("ect", "ความร้อนเครื่อง / น้ำ", "ECT", "°C", "70–102°C", "ดูค่าตอนเครื่องเย็นควรใกล้เคียงอุณหภูมิห้อง (~25–35°C)"),
                waitingReport("iat", "อุณหภูมิอากาศเข้า", "IAT", "°C", "15–55°C", "เช็กผ่านปลั๊กกรองอากาศ หากค้าง -40°C แสดงว่าสายขาด"),
                waitingReport("map", "แรงดันท่อไอดี", "MAP", "kPa", "25–102 kPa", "ดับเครื่องควรอ่าน ~95–103 kPa เดินเบาควรลงมา 28–45 kPa"),
                waitingReport("o2", "ออกซิเจนไอเสีย", "O2", "V", "0.10–0.90 V", "เมื่อเครื่องอุ่น ค่าควรแกว่งขึ้นลงสม่ำเสมอ ไม่ค้างนิ่ง"),
                waitingReport("volt", "แบตเตอรี่และไฟชาร์จ", "BAT", "V", "12.4–14.8 V", "เช็กได้ทันทีผ่านปลั๊ก OBD โดยไม่ต้องรื้อกล่องแบต"),
                waitingReport("trim", "การปรับจ่ายน้ำมัน", "STFT/LTFT", "%", "-10 ถึง +10%", "ช่วยแยกอาการคอหลีดรั่ว/กรองตัน ก่อนเปลี่ยนหัวฉีด"),
                waitingReport("ckp", "สัญญาณรอบเครื่อง", "CKP/RPM", "RPM", "1,200–1,800 (เดินเบา)", "ดูว่าเข็มรอบนิ่งไม่แกว่งหรือตกวูบขณะเดินเบา")
            )
        }

        val reports = mutableListOf<SensorReport>()

        // 1. TPS
        val tpsJitter = computeJitter(s.tpsSamples)
        val tpsStatus = when {
            s.throttlePct < 0f || s.throttlePct > 100f -> SensorHealth.FAULT
            !s.engineRunning && s.throttlePct > 98f -> SensorHealth.FAULT
            tpsJitter > 18f -> SensorHealth.DEGRADED
            else -> SensorHealth.NORMAL
        }
        reports += SensorReport(
            id = "tps",
            nameTh = "เซ็นเซอร์คันเร่ง",
            shortCode = "TPS",
            status = tpsStatus,
            valueText = "%.1f".format(s.throttlePct),
            unit = "%",
            normalRangeText = "0–100% (เรียบไม่สะดุด)",
            normalizedRatio = (s.throttlePct / 100f).coerceIn(0f, 1f),
            summaryTh = when (tpsStatus) {
                SensorHealth.NORMAL -> "สัญญาณคันเร่งปกติ ตอบสนองสม่ำเสมอ"
                SensorHealth.DEGRADED -> "สัญญาณมีอาการแกว่ง/สะดุด เริ่มเสื่อมสภาพ"
                SensorHealth.FAULT -> "ค่าคันเร่งผิดปกติหรือค้างสุด เสี่ยงสายขาด/กราวด์หลุด"
                SensorHealth.WAITING -> "รอข้อมูล"
            },
            checkNoDisassemblyTh = "ดับเครื่อง เปิดกุญแจ ON แล้วบิดคันเร่งช้าๆ 0→100% สังเกตตัวเลขที่หน้าจอว่าขึ้นลงเรียบหรือไม่",
            saveCostTipTh = "เช็กสายคันเร่งฝืดและขั้วปลั๊ก 3 สายก่อนตัดสินใจเปลี่ยนเรือนลิ้นเร่ง"
        )

        // 2. ECT
        val ectStatus = when {
            s.coolantC <= -30f || s.coolantC >= 128f -> SensorHealth.FAULT
            s.coolantC >= 106f || (s.engineRunning && s.coolantC < 45f) -> SensorHealth.DEGRADED
            else -> SensorHealth.NORMAL
        }
        reports += SensorReport(
            id = "ect",
            nameTh = "ความร้อนเครื่อง / น้ำ",
            shortCode = "ECT",
            status = ectStatus,
            valueText = "%.0f".format(s.coolantC),
            unit = "°C",
            normalRangeText = "70–102°C (อุ่นเครื่อง)",
            normalizedRatio = ((s.coolantC - 0f) / 130f).coerceIn(0f, 1f),
            summaryTh = when (ectStatus) {
                SensorHealth.NORMAL -> "อุณหภูมิทำงานอยู่ในช่วงเหมาะสม"
                SensorHealth.DEGRADED -> if (s.coolantC >= 106f) "เครื่องเริ่มร้อนสูง ควรเช็กพัดลม/น้ำหล่อเย็น" else "อุณหภูมิขึ้นช้า อาจต้องอุ่นเครื่องเพิ่ม"
                SensorHealth.FAULT -> "อ่านค่าสุดสเกล (ขาดวงจรหรือช็อตลงกราวด์)"
                SensorHealth.WAITING -> "รอข้อมูล"
            },
            checkNoDisassemblyTh = "เทียบค่า ECT กับอุณหภูมิห้องก่อนสตาร์ท หากต่างกันมากแสดงว่าเซ็นเซอร์เพี้ยนหรือสายมีออกไซด์",
            saveCostTipTh = "ตรวจปลั๊ก ECT ข้างเสื้อสูบและระดับน้ำหล่อเย็นก่อนเปลี่ยนอะไหล่"
        )

        // 3. IAT
        val iatStatus = when {
            s.airTempC <= -25f || s.airTempC >= 95f -> SensorHealth.FAULT
            s.airTempC >= 60f -> SensorHealth.DEGRADED
            else -> SensorHealth.NORMAL
        }
        reports += SensorReport(
            id = "iat",
            nameTh = "อุณหภูมิอากาศเข้า",
            shortCode = "IAT",
            status = iatStatus,
            valueText = "%.0f".format(s.airTempC),
            unit = "°C",
            normalRangeText = "15–55°C",
            normalizedRatio = ((s.airTempC + 10f) / 100f).coerceIn(0f, 1f),
            summaryTh = when (iatStatus) {
                SensorHealth.NORMAL -> "ค่าอากาศเข้าอยู่ในเกณฑ์ปกติ"
                SensorHealth.DEGRADED -> "อากาศเข้าค่อนข้างร้อน ควรเช็กตำแหน่งกรองอากาศ"
                SensorHealth.FAULT -> "ค่าอากาศผิดช่วง คาดว่าปลั๊กกรองอากาศหลุดหรือสายขาด"
                SensorHealth.WAITING -> "รอข้อมูล"
            },
            checkNoDisassemblyTh = "ดูค่าก่อนสตาร์ท หากขึ้น -40°C หรือเกิน 90°C ให้เช็กปลั๊กที่หม้อกรองก่อน",
            saveCostTipTh = "เป่าทำความสะอาดขั้วปลั๊กกรองอากาศ ช่วยให้ประหยัดค่าอะไหล่"
        )

        // 4. MAP
        val mapStatus = when {
            s.mapKpa <= 8f || s.mapKpa >= 120f -> SensorHealth.FAULT
            s.engineRunning && s.rpm in 1000f..2200f && s.mapKpa > 65f -> SensorHealth.DEGRADED
            !s.engineRunning && (s.mapKpa < 80f || s.mapKpa > 110f) -> SensorHealth.DEGRADED
            else -> SensorHealth.NORMAL
        }
        reports += SensorReport(
            id = "map",
            nameTh = "แรงดันท่อไอดี",
            shortCode = "MAP",
            status = mapStatus,
            valueText = "%.0f".format(s.mapKpa),
            unit = "kPa",
            normalRangeText = "ดับเครื่อง 95–103 / เดินเบา 28–55 kPa",
            normalizedRatio = (s.mapKpa / 115f).coerceIn(0f, 1f),
            summaryTh = when (mapStatus) {
                SensorHealth.NORMAL -> "แรงดันท่อไอดีตอบสนองตรงจังหวะ"
                SensorHealth.DEGRADED -> "แรงดันสูงกว่าปกติขณะเดินเบา อาจมีอากาศรั่วหรือวาล์วยัน"
                SensorHealth.FAULT -> "ไม่พบแรงดันที่ถูกต้อง เสี่ยงปลั๊กหลุดหรือสายสัญญาณขาด"
                SensorHealth.WAITING -> "รอข้อมูล"
            },
            checkNoDisassemblyTh = "เปรียบเทียบค่าก่อนสตาร์ท (~100 kPa) กับตอนเดินเบา (ควรลดลงเหลือราว 30–50 kPa)",
            saveCostTipTh = "ตรวจยางคอหลีดและท่อแวคคั่มก่อนเปลี่ยนชุด MAP ราคาสูง"
        )

        // 5. O2 Sensor
        val o2Span = if (s.o2Samples.size >= 5) {
            (s.o2Samples.maxOrNull() ?: 0f) - (s.o2Samples.minOrNull() ?: 0f)
        } else {
            -1f
        }
        val o2Status = when {
            s.o2Volts < 0f || s.o2Volts > 1.25f -> SensorHealth.FAULT
            s.engineRunning && s.coolantC >= 65f && o2Span >= 0f && o2Span < 0.08f -> SensorHealth.DEGRADED
            else -> SensorHealth.NORMAL
        }
        reports += SensorReport(
            id = "o2",
            nameTh = "ออกซิเจนไอเสีย",
            shortCode = "O2",
            status = o2Status,
            valueText = "%.3f".format(s.o2Volts),
            unit = "V",
            normalRangeText = "0.10–0.90 V (แกว่งขึ้นลง)",
            normalizedRatio = (s.o2Volts / 1.0f).coerceIn(0f, 1f),
            summaryTh = when (o2Status) {
                SensorHealth.NORMAL -> "สัญญาณ O2 ตอบสนองปกติ"
                SensorHealth.DEGRADED -> "สัญญาณ O2 แกว่งช้าหรือค้างนิ่ง อาจเริ่มเสื่อมหรือเขม่าเกาะ"
                SensorHealth.FAULT -> "แรงดันเกินช่วงมาตรฐาน เสี่ยงสายช็อตหรือเซ็นเซอร์เสีย"
                SensorHealth.WAITING -> "รอข้อมูล"
            },
            checkNoDisassemblyTh = "อุ่นเครื่องให้ถึง ~70°C แล้วเร่งเบาๆ สังเกตว่าตัวเลขขยับข้าม 0.2V ↔ 0.7V หรือไม่",
            saveCostTipTh = "เช็กหัวเทียนและไส้กรองอากาศก่อนเปลี่ยนเซ็นเซอร์ O2 ตัวใหม่"
        )

        // 6. Battery / Charging
        val voltStatus = when {
            s.voltage < 11.4f || s.voltage > 15.5f -> SensorHealth.FAULT
            (!s.engineRunning && s.voltage < 12.2f) || (s.engineRunning && s.voltage < 12.9f) -> SensorHealth.DEGRADED
            else -> SensorHealth.NORMAL
        }
        reports += SensorReport(
            id = "volt",
            nameTh = "แบตเตอรี่และไฟชาร์จ",
            shortCode = "BAT",
            status = voltStatus,
            valueText = "%.2f".format(s.voltage),
            unit = "V",
            normalRangeText = "ดับ 12.4–12.8 / ติดเครื่อง 13.2–14.8 V",
            normalizedRatio = ((s.voltage - 10f) / 6f).coerceIn(0f, 1f),
            summaryTh = when (voltStatus) {
                SensorHealth.NORMAL -> "แรงดันแบตและระบบชาร์จปกติ"
                SensorHealth.DEGRADED -> if (s.engineRunning) "ไฟชาร์จค่อนข้างต่ำ ควรเช็กแผ่นชาร์จ/มัดไฟ" else "แบตเริ่มอ่อน ควรชาร์จฟื้นฟู"
                SensorHealth.FAULT -> if (s.voltage > 15.5f) "ไฟชาร์จสูงเกิน! เสี่ยงกล่อง ECU เสียหาย" else "ไฟแบตต่ำมาก สตาร์ทติดยาก"
                SensorHealth.WAITING -> "รอข้อมูล"
            },
            checkNoDisassemblyTh = "ดูค่าในหน้านี้ทั้งตอนดับเครื่องและตอนเร่ง 3,000 RPM ช่วยแยกแบตเสื่อมกับแผ่นชาร์จได้ทันที",
            saveCostTipTh = "ขัดขั้วแบตและตรวจสายกราวด์ก่อนเปลี่ยนแบตใหม่"
        )

        // 7. Fuel Trim (STFT/LTFT)
        val trimMax = maxOf(abs(s.trimStPct), abs(s.trimLtPct))
        val trimStatus = when {
            trimMax >= 22f -> SensorHealth.FAULT
            trimMax >= 10f -> SensorHealth.DEGRADED
            else -> SensorHealth.NORMAL
        }
        reports += SensorReport(
            id = "trim",
            nameTh = "การปรับจ่ายน้ำมัน",
            shortCode = "STFT/LTFT",
            status = trimStatus,
            valueText = "%+.1f / %+.1f".format(s.trimStPct, s.trimLtPct),
            unit = "%",
            normalRangeText = "-10 ถึง +10%",
            normalizedRatio = ((s.trimStPct + 25f) / 50f).coerceIn(0f, 1f),
            summaryTh = when (trimStatus) {
                SensorHealth.NORMAL -> "ส่วนผสมอากาศ–น้ำมันสมดุลดี"
                SensorHealth.DEGRADED -> if (s.trimStPct > 0) "กล่องกำลังเพิ่มน้ำมัน (อากาศเกิน/กรอง/หัวฉีด)" else "กล่องกำลังลดน้ำมัน (ส่วนผสมหนา)"
                SensorHealth.FAULT -> "ค่าชดเชยน้ำมันเพี้ยนสูงมาก ควรตรวจรั่ว/แรงดันปั๊มติ๊ก"
                SensorHealth.WAITING -> "รอข้อมูล"
            },
            checkNoDisassemblyTh = "อ่านค่านี้ร่วมกับ O2 และ MAP เพื่อวินิจฉัยว่ารถกินน้ำมันหรือสะดุดจากสาเหตุใดโดยไม่ต้องถอดมั่ว",
            saveCostTipTh = "เช็กยางคอหลีดและกรองอากาศก่อนเปลี่ยนหัวฉีด"
        )

        // 8. CKP / RPM
        val ckpStatus = when {
            s.engineRunning && s.rpm <= 100f -> SensorHealth.FAULT
            s.engineRunning && s.rpm > 0f && s.rpm < 950f -> SensorHealth.DEGRADED
            else -> SensorHealth.NORMAL
        }
        reports += SensorReport(
            id = "ckp",
            nameTh = "สัญญาณรอบเครื่อง",
            shortCode = "CKP/RPM",
            status = ckpStatus,
            valueText = "%.0f".format(s.rpm),
            unit = "RPM",
            normalRangeText = "เดินเบา 1,200–1,800 RPM",
            normalizedRatio = (s.rpm / 12000f).coerceIn(0f, 1f),
            summaryTh = when (ckpStatus) {
                SensorHealth.NORMAL -> if (s.engineRunning) "รอบเครื่องเสถียร สัญญาณ CKP ปกติ" else "พร้อมรับสัญญาณเมื่อสตาร์ท"
                SensorHealth.DEGRADED -> "รอบเดินเบาต่ำกว่าเกณฑ์ อาจใกล้ดับ"
                SensorHealth.FAULT -> "เครื่องติดแต่ไม่มีสัญญาณรอบ ตรวจปลั๊ก CKP"
                SensorHealth.WAITING -> "รอข้อมูล"
            },
            checkNoDisassemblyTh = "ดูกราฟไดโน่ตอนเร่งเบาๆ หากกราฟขาดเป็นฟันปลาแสดงว่าสัญญาณ CKP/หัวเทียนสะดุด",
            saveCostTipTh = "เช็กขั้วปลั๊ก CKP ข้างแคร้งก่อนรื้อฝาจานไฟ"
        )

        return reports
    }

    fun evaluateEbikeSensors(s: EbikeSensorSnapshot): List<SensorReport> {
        if (!s.isConnected || !s.hasReceivedData) {
            return listOf(
                waitingReport("pack_v", "แรงดันแบตเตอรี่แพ็ก", "PACK V", "V", "ใกล้เคียง ${s.nominalVoltage.toInt()}V", "เช็กแรงดันตกขณะบิดเทสบนขาตั้งคู่ ช่วยแยกแบตเสื่อมออกจากกล่อง"),
                waitingReport("amp", "กระแสโหลดมอเตอร์", "CURRENT", "A", "0–45 A", "หากล้อฝืดหรือเบรกสีจาน กระแสขณะหมุนตัวเปล่าจะสูงผิดปกติ"),
                waitingReport("soc", "ความจุแบตเตอรี่", "SOC", "%", "20–100%", "ดูควบคู่กับแรงดัน เพื่อกันปัญหา BMS รายงาน % เพี้ยน"),
                waitingReport("thr_e", "คันเร่งฮอลล์", "THROTTLE", "V/%", "0.8–4.2 V", "ปล่อยควรใกล้ 0% / บิดสุดใกล้ 100% โดยไม่กระโดด"),
                waitingReport("hall", "ฮอลล์มอเตอร์", "HALL", "สัญญาณ", "OK", "ตรวจได้โดยไม่ต้องผ่าดุมมอเตอร์ เพียงหมุนล้อหลังเบาๆ"),
                waitingReport("tmot", "อุณหภูมิมอเตอร์", "T-MOT", "°C", "20–75°C", "หากร้อนเกิน 85°C ควรพักเครื่องและเช็กความฝืดล้อ"),
                waitingReport("tctrl", "อุณหภูมิกล่องคอนโทรล", "T-CTRL", "°C", "20–65°C", "กล่องร้อนจัดมักมาจากขั้วสายเฟสหลวมหรือโอเวอร์โหลด"),
                waitingReport("brake", "สวิตช์ตัดไฟเบรก", "BRAKE", "สถานะ", "OFF", "หากไม่กำเบรกแต่ขึ้น ON รถจะบิดไม่ไปทันที")
            )
        }

        val reports = mutableListOf<SensorReport>()
        val nom = s.nominalVoltage.coerceAtLeast(36f)
        val sag = if (s.voltageSamples.size >= 4) {
            (s.voltageSamples.maxOrNull() ?: 0f) - (s.voltageSamples.minOrNull() ?: 0f)
        } else 0f

        // 1. Pack Voltage
        val pv = s.packVoltage
        reports += if (pv == null) {
            waitingReport("pack_v", "แรงดันแบตเตอรี่แพ็ก", "PACK V", "V", "ใกล้เคียง ${nom.toInt()}V", "รอบอร์ดส่งค่า V=...")
        } else {
            val st = when {
                pv < nom * 0.78f || pv > nom * 1.24f -> SensorHealth.FAULT
                pv < nom * 0.88f || sag > nom * 0.12f -> SensorHealth.DEGRADED
                else -> SensorHealth.NORMAL
            }
            SensorReport(
                id = "pack_v",
                nameTh = "แรงดันแบตเตอรี่แพ็ก",
                shortCode = "PACK V",
                status = st,
                valueText = "%.1f".format(pv),
                unit = "V",
                normalRangeText = "%.0f–%.0f V".format(nom * 0.88f, nom * 1.20f),
                normalizedRatio = ((pv - nom * 0.7f) / (nom * 0.55f)).coerceIn(0f, 1f),
                summaryTh = when (st) {
                    SensorHealth.NORMAL -> "แรงดันแบตแพ็กเสถียรดี"
                    SensorHealth.DEGRADED -> if (sag > nom * 0.12f) "แรงดันตกวูบขณะโหลด (${"%.1f".format(sag)}V) เซลล์อาจเริ่มเสื่อม" else "แรงดันต่ำ ควรชาร์จแบต"
                    SensorHealth.FAULT -> "แรงดันต่ำหรือสูงเกินพิกัด เสี่ยง BMS ตัดการทำงาน"
                    SensorHealth.WAITING -> "รอข้อมูล"
                },
                checkNoDisassemblyTh = "บิดเทสบนขาตั้งคู่แล้วดูว่าแรงดันตกเกิน 5–7V หรือไม่โดยไม่ต้องแกะกล่องแบต",
                saveCostTipTh = "เช็กเบรกเกอร์และขั้วต่อหลักก่อนตัดสินใจเปลี่ยนแบตยกแพ็ก"
            )
        }

        // 2. Current
        val amp = s.currentAmp
        reports += if (amp == null) {
            waitingReport("amp", "กระแสโหลดมอเตอร์", "CURRENT", "A", "0–45 A", "รอบอร์ดส่งค่า I=...")
        } else {
            val st = when {
                abs(amp) > 65f -> SensorHealth.FAULT
                abs(amp) > 45f -> SensorHealth.DEGRADED
                else -> SensorHealth.NORMAL
            }
            SensorReport(
                id = "amp",
                nameTh = "กระแสโหลดมอเตอร์",
                shortCode = "CURRENT",
                status = st,
                valueText = "%.1f".format(amp),
                unit = "A",
                normalRangeText = "0–45 A",
                normalizedRatio = (abs(amp) / 70f).coerceIn(0f, 1f),
                summaryTh = when (st) {
                    SensorHealth.NORMAL -> "การดึงกระแสอยู่ในช่วงปลอดภัย"
                    SensorHealth.DEGRADED -> "กระแสค่อนข้างสูง เช็กเบรกสีจาน/ลูกปืนล้อ"
                    SensorHealth.FAULT -> "กระแสสูงผิดปกติ ระวังขั้วสายเฟสช็อตหรือมอเตอร์ติด"
                    SensorHealth.WAITING -> "รอข้อมูล"
                },
                checkNoDisassemblyTh = "เปรียบเทียบกระแสขณะหมุนตัวเปล่าบนขาตั้งคู่ (ปกติควรต่ำกว่า ~3A)",
                saveCostTipTh = "หล่อลื่นลูกปืนล้อและตั้งเบรกไม่ให้สี ช่วยประหยัดไฟและถนอมกล่อง"
            )
        }

        // 3. SOC
        val soc = s.socPct
        reports += if (soc == null) {
            waitingReport("soc", "ความจุแบตเตอรี่", "SOC", "%", "20–100%", "รอบอร์ดส่งค่า SOC=...")
        } else {
            val st = when {
                soc < 10f -> SensorHealth.FAULT
                soc < 25f -> SensorHealth.DEGRADED
                else -> SensorHealth.NORMAL
            }
            SensorReport(
                id = "soc",
                nameTh = "ความจุแบตเตอรี่",
                shortCode = "SOC",
                status = st,
                valueText = "%.0f".format(soc),
                unit = "%",
                normalRangeText = "25–100%",
                normalizedRatio = (soc / 100f).coerceIn(0f, 1f),
                summaryTh = when (st) {
                    SensorHealth.NORMAL -> "ระดับแบตพร้อมใช้งาน"
                    SensorHealth.DEGRADED -> "แบตใกล้หมด แนะนำชาร์จก่อนเทสโหลดหนัก"
                    SensorHealth.FAULT -> "แบตต่ำมาก เสี่ยงแรงดันตกจนกล่องตัด"
                    SensorHealth.WAITING -> "รอข้อมูล"
                },
                checkNoDisassemblyTh = "เทียบ % แบตกับค่าแรงดัน PACK V เพื่อตรวจว่า BMS อ่านเพี้ยนหรือไม่",
                saveCostTipTh = "อย่าปล่อยแบตต่ำกว่า 15% บ่อย ช่วยยืดอายุแบตลูกค้า"
            )
        }

        // 4. Throttle Hall
        val thrPct = s.throttlePct
        val thrV = s.throttleVolt
        reports += if (thrPct == null && thrV == null) {
            waitingReport("thr_e", "คันเร่งฮอลล์", "THROTTLE", "V/%", "0.8–4.2 V", "รอบอร์ดส่งค่า THR=...")
        } else {
            val st = when {
                thrV != null && (thrV < 0.3f || thrV > 4.8f) -> SensorHealth.FAULT
                thrPct != null && (thrPct < 0f || thrPct > 100f) -> SensorHealth.FAULT
                else -> SensorHealth.NORMAL
            }
            val valStr = if (thrV != null) "%.2f V".format(thrV) else "%.0f".format(thrPct ?: 0f)
            SensorReport(
                id = "thr_e",
                nameTh = "คันเร่งฮอลล์",
                shortCode = "THROTTLE",
                status = st,
                valueText = valStr,
                unit = if (thrV != null) "" else "%",
                normalRangeText = "0.8–4.2 V / 0–100%",
                normalizedRatio = ((thrPct ?: 0f) / 100f).coerceIn(0f, 1f),
                summaryTh = when (st) {
                    SensorHealth.NORMAL -> "สัญญาณคันเร่งฮอลล์ปกติ"
                    SensorHealth.FAULT -> "แรงดันคันเร่งหลุดช่วง เสี่ยงสายขาดหรือฮอลล์เสีย"
                    SensorHealth.DEGRADED -> "สัญญาณเริ่มเพี้ยน"
                    SensorHealth.WAITING -> "รอข้อมูล"
                },
                checkNoDisassemblyTh = "บิดคันเร่งช้าๆ โดยไม่ต้องแกะหัวรถ หากค่าไม่ขยับให้เช็กสายที่คอแฮนด์",
                saveCostTipTh = "เปลี่ยนเฉพาะชุดคันเร่งราคาถูกได้ ไม่ต้องเปลี่ยนกล่องคอนโทรล"
            )
        }

        // 5. Hall sensor
        val hallOk = s.hallOk
        reports += if (hallOk == null) {
            waitingReport("hall", "ฮอลล์มอเตอร์", "HALL", "สัญญาณ", "OK", "รอบอร์ดส่งค่า HALL=OK/ERR")
        } else {
            val st = if (hallOk) SensorHealth.NORMAL else SensorHealth.FAULT
            SensorReport(
                id = "hall",
                nameTh = "ฮอลล์มอเตอร์",
                shortCode = "HALL",
                status = st,
                valueText = if (hallOk) "OK" else "ERR",
                unit = "",
                normalRangeText = "OK (สัญญาณครบ 3 เฟส)",
                normalizedRatio = if (hallOk) 1f else 0.1f,
                summaryTh = if (hallOk) "เซ็นเซอร์ฮอลล์ทั้ง 3 เฟสตอบสนองปกติ" else "พบความผิดปกติของฮอลล์มอเตอร์",
                checkNoDisassemblyTh = "เช็กปลั๊กฮอลล์ 5 พินสีแดง/ดำ/เหลือง/เขียว/น้ำเงินก่อนผ่าดุมมอเตอร์",
                saveCostTipTh = "บ่อยครั้งเกิดจากน้ำเข้าปลั๊กหรือขั้วหลวมเท่านั้น"
            )
        }

        // 6. Motor Temp
        val tMot = s.motorTempC
        reports += if (tMot == null) {
            waitingReport("tmot", "อุณหภูมิมอเตอร์", "T-MOT", "°C", "20–75°C", "รอบอร์ดส่งค่า TMOT=...")
        } else {
            val st = when {
                tMot >= 100f || tMot <= -20f -> SensorHealth.FAULT
                tMot >= 78f -> SensorHealth.DEGRADED
                else -> SensorHealth.NORMAL
            }
            SensorReport(
                id = "tmot",
                nameTh = "อุณหภูมิมอเตอร์",
                shortCode = "T-MOT",
                status = st,
                valueText = "%.0f".format(tMot),
                unit = "°C",
                normalRangeText = "20–75°C",
                normalizedRatio = (tMot / 110f).coerceIn(0f, 1f),
                summaryTh = when (st) {
                    SensorHealth.NORMAL -> "ความร้อนมอเตอร์ปกติ"
                    SensorHealth.DEGRADED -> "มอเตอร์เริ่มร้อนสูง ควรพักก่อนเร่งต่อ"
                    SensorHealth.FAULT -> "ร้อนเกินพิกัดหรือเซ็นเซอร์เทอร์มิสเตอร์ผิดปกติ"
                    SensorHealth.WAITING -> "รอข้อมูล"
                },
                checkNoDisassemblyTh = "เช็กค่าก่อนใช้งานว่าตรงกับอุณหภูมิห้องไหมเพื่อแยกเซ็นเซอร์เพี้ยนออกจากเครื่องร้อนจริง",
                saveCostTipTh = "ตรวจลมยางและเบรกไม่ให้ฝืด ช่วยลดความร้อนมอเตอร์"
            )
        }

        // 7. Controller Temp
        val tCtrl = s.controllerTempC
        reports += if (tCtrl == null) {
            waitingReport("tctrl", "อุณหภูมิกล่องคอนโทรล", "T-CTRL", "°C", "20–65°C", "รอบอร์ดส่งค่า TCTRL=...")
        } else {
            val st = when {
                tCtrl >= 90f || tCtrl <= -20f -> SensorHealth.FAULT
                tCtrl >= 68f -> SensorHealth.DEGRADED
                else -> SensorHealth.NORMAL
            }
            SensorReport(
                id = "tctrl",
                nameTh = "อุณหภูมิกล่องคอนโทรล",
                shortCode = "T-CTRL",
                status = st,
                valueText = "%.0f".format(tCtrl),
                unit = "°C",
                normalRangeText = "20–65°C",
                normalizedRatio = (tCtrl / 100f).coerceIn(0f, 1f),
                summaryTh = when (st) {
                    SensorHealth.NORMAL -> "ความร้อนกล่องคอนโทรลปกติ"
                    SensorHealth.DEGRADED -> "กล่องเริ่มร้อน ควรเช็กการระบายอากาศและขั้วสาย"
                    SensorHealth.FAULT -> "กล่องร้อนเกินพิกัด เสี่ยง MOSFET เสียหาย"
                    SensorHealth.WAITING -> "รอข้อมูล"
                },
                checkNoDisassemblyTh = "ดูอุณหภูมิสดขณะเทสโหลดโดยไม่ต้องเปิดฝาครอบใต้เบาะ",
                saveCostTipTh = "ขันน็อตขั้วสายแบตและสายเฟสให้แน่นเพื่อลดความร้อนสะสม"
            )
        }

        // 8. Brake Cutoff Switch
        val brake = s.brakeActive
        reports += if (brake == null) {
            waitingReport("brake", "สวิตช์ตัดไฟเบรก", "BRAKE", "สถานะ", "OFF", "รอบอร์ดส่งค่า BRAKE=0/1")
        } else {
            val st = if (brake) SensorHealth.DEGRADED else SensorHealth.NORMAL
            SensorReport(
                id = "brake",
                nameTh = "สวิตช์ตัดไฟเบรก",
                shortCode = "BRAKE",
                status = st,
                valueText = if (brake) "ON" else "OFF",
                unit = "",
                normalRangeText = "OFF (เมื่อปล่อยมือเบรก)",
                normalizedRatio = if (brake) 1f else 0f,
                summaryTh = if (brake) "กำลังตัดไฟเบรกอยู่ — หากปล่อยเบรกแล้วแสดงว่าสวิตช์ค้าง" else "สวิตช์เบรกปล่อยสนิท พร้อมส่งกำลัง",
                checkNoDisassemblyTh = "ลองบีบ–ปล่อยมือเบรกซ้ายและขวาแล้วดูว่าสถานะสลับ ON/OFF ตามมือจริงหรือไม่",
                saveCostTipTh = "เช็กสวิตช์เบรกก่อนรื้อกล่อง — เป็นสาเหตุยอดฮิตที่รถไฟฟ้าบิดไม่ไป"
            )
        }

        return reports
    }

    private fun waitingReport(
        id: String,
        nameTh: String,
        shortCode: String,
        unit: String,
        rangeText: String,
        tipTh: String
    ) = SensorReport(
        id = id,
        nameTh = nameTh,
        shortCode = shortCode,
        status = SensorHealth.WAITING,
        valueText = "--",
        unit = unit,
        normalRangeText = rangeText,
        normalizedRatio = null,
        summaryTh = "รอเชื่อมต่อ Bluetooth SPP เพื่ออ่านค่าจริง",
        checkNoDisassemblyTh = tipTh,
        saveCostTipTh = "วิเคราะห์จากค่าสดก่อนรื้อชุดสี ช่วยลดความเสี่ยงแฟริ่งแตกหัก"
    )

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
