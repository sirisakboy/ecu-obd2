package com.sirisakboy.ecuobd2.diagnostic

import com.sirisakboy.ecuobd2.protocol.ObdConstants

enum class DtcSeverity(val labelTh: String) {
    WARN("ควรเช็ก"),
    HIGH("สำคัญ")
}

data class DtcGuidance(
    val code: String,
    val titleTh: String,
    val titleEn: String,
    val checkFirstTh: String,
    val saveCostTipTh: String,
    val severity: DtcSeverity
)

object ThaiDtcDictionary {
    private val catalog: Map<String, DtcGuidance> = mapOf(
        // Asian MotoBike common OBD2 / PGM-FI
        "P0107" to DtcGuidance(
            "P0107",
            "เซ็นเซอร์แรงดันท่อไอดี (MAP) สัญญาณต่ำ",
            "Manifold Pressure Circuit Low",
            "ขยับปลั๊กเซ็นเซอร์ MAP ใต้ถัง/ท่อไอดี ตรวจสายกราวด์ขาดหรือขั้วออกไซด์ก่อน",
            "ส่วนใหญ่มักเป็นที่ขั้วหลวมหรือท่อแวคคั่มแตก — ลองเป่าทำความสะอาดก่อนเปลี่ยนชุดเรือนลิ้นเร่ง",
            DtcSeverity.HIGH
        ),
        "P0108" to DtcGuidance(
            "P0108",
            "เซ็นเซอร์แรงดันท่อไอดี (MAP) สัญญาณสูง",
            "Manifold Pressure Circuit High",
            "เช็กท่ออากาศรั่ว/ปลั๊ก MAP หลุด ดูค่า MAP ตอนดับเครื่องควรใกล้เคียง 95–103 kPa",
            "ไม่ต้องรีบถอดแฟริ่งหน้า ตรวจจากช่องเช็กใต้เบาะและขั้วสายก่อน",
            DtcSeverity.HIGH
        ),
        "P0112" to DtcGuidance(
            "P0112",
            "เซ็นเซอร์อุณหภูมิอากาศเข้า (IAT) สัญญาณต่ำ",
            "Intake Air Temp Circuit Low",
            "เช็กสายเซ็นเซอร์กรองอากาศว่าช็อตลงกราวด์หรือเปียกน้ำจากการล้างรถหรือไม่",
            "ถ้าค่า IAT ค้างสูงเกิน 100°C ให้เป่าปลั๊กให้แห้งและลบโค้ดลองดูใหม่",
            DtcSeverity.WARN
        ),
        "P0113" to DtcGuidance(
            "P0113",
            "เซ็นเซอร์อุณหภูมิอากาศเข้า (IAT) ขาดวงจร",
            "Intake Air Temp Circuit High",
            "เปิดฝาเช็กสายปลั๊กกรองอากาศ (มักหลุดหลังเปลี่ยนไส้กรอง)",
            "เช็กปลั๊กหลวมก่อนเปลี่ยนเซ็นเซอร์ ช่วยประหยัดงบลูกค้าได้มาก",
            DtcSeverity.WARN
        ),
        "P0117" to DtcGuidance(
            "P0117",
            "เซ็นเซอร์ความร้อนเครื่อง/น้ำหล่อเย็น (ECT) ต่ำเกิน",
            "Coolant Temp Circuit Low",
            "ตรวจปลั๊ก ECT ที่เสื้อสูบว่าเปียกชื้นหรือช็อตหรือไม่ เช็กค่า ECT ในหน้าไดโน่",
            "ถ้าค่า ECT ค้างสูงตอนเครื่องเย็น มักเป็นที่สายช็อตมากกว่าตัวเซ็นเซอร์พัง",
            DtcSeverity.HIGH
        ),
        "P0118" to DtcGuidance(
            "P0118",
            "เซ็นเซอร์ความร้อนเครื่อง/น้ำหล่อเย็น (ECT) ขาดวงจร",
            "Coolant Temp Circuit High",
            "ตรวจขั้ว ECT และสายไฟช่วงโค้งคอแฮนด์/ข้างเสื้อสูบว่าหักในหรือไม่",
            "วัดค่า Live ก่อนซื้ออะไหล่ ถ้าค่ากระโดด -40°C แปลว่าสายขาดหรือปลั๊กหลุด",
            DtcSeverity.HIGH
        ),
        "P0121" to DtcGuidance(
            "P0121",
            "เซ็นเซอร์ตำแหน่งคันเร่ง (TPS) ค่าไม่นิ่ง",
            "TPS Range / Performance",
            "เปิดกุญแจ ON (ยังไม่สตาร์ท) บิดคันเร่งช้าๆ 0→100% ดูค่าในหน้าเซ็นเซอร์ว่าสะดุดไหม",
            "ถ้าค่าโดดเป็นช่วงเดียว ลองล้างคอนแทคและเช็กสายคันเร่งฝืดก่อนเปลี่ยนเรือนลิ้นเร่ง",
            DtcSeverity.WARN
        ),
        "P0122" to DtcGuidance(
            "P0122",
            "เซ็นเซอร์คันเร่ง (TPS) สัญญาณต่ำ / สายหลุด",
            "TPS Circuit Low Input",
            "ตรวจปลั๊ก 3 สายที่เรือนลิ้นเร่ง สายไฟ 5V หรือขั้วสกปรก",
            "ทำความสะอาดขั้วปลั๊กด้วยสเปรย์ล้างคอนแทคก่อนเปลี่ยนอะไหล่ทั้งชุด",
            DtcSeverity.HIGH
        ),
        "P0123" to DtcGuidance(
            "P0123",
            "เซ็นเซอร์คันเร่ง (TPS) สัญญาณสูง / กราวด์ขาด",
            "TPS Circuit High Input",
            "เช็กสายกราวด์สีเขียว/ดำที่เรือนลิ้นเร่ง ดูค่า TPS ว่าค้างใกล้ 100% หรือไม่",
            "มักเกิดจากสายกราวด์ขาดใน แค่ต่อซ่อมสายก็กลับมาปกติโดยไม่ต้องเปลี่ยน TPS",
            DtcSeverity.HIGH
        ),
        "P0130" to DtcGuidance(
            "P0130",
            "เซ็นเซอร์ออกซิเจน (O2) ทำงานผิดปกติ",
            "O2 Sensor Circuit Malfunction",
            "สตาร์ทอุ่นเครื่อง 2–3 นาที ดูค่า O2 ว่าสลับขึ้นลง 0.1–0.9V หรือค้างนิ่ง",
            "เขม่าหนาจากน้ำมันหรือหัวเทียนเสื่อมก็ทำให้ O2 อ่านช้าได้ — เช็กหัวเทียนก่อนเปลี่ยน O2",
            DtcSeverity.WARN
        ),
        "P0131" to DtcGuidance(
            "P0131",
            "เซ็นเซอร์ O2 แรงดันต่ำ (ส่วนผสมบาง)",
            "O2 Sensor Low Voltage",
            "ตรวจท่อไอเสีย/คอท่อรั่ว หัวฉีดตัน หรือปั๊มติ๊กแรงดันตก",
            "ล้างหัวฉีด/กรองเบนซินมักหายโดยไม่ต้องรีบเปลี่ยนเซ็นเซอร์ O2",
            DtcSeverity.WARN
        ),
        "P0134" to DtcGuidance(
            "P0134",
            "ไม่พบสัญญาณจากเซ็นเซอร์ O2",
            "O2 Sensor No Activity",
            "ตรวจปลั๊ก O2 ข้างเครื่องและสายไฟว่าขาดหรือโดนความร้อนท่อไอเสียละลายหรือไม่",
            "สังเกตแนวสายใกล้คอท่อก่อนเปลี่ยนตัวใหม่",
            DtcSeverity.WARN
        ),
        "P0171" to DtcGuidance(
            "P0171",
            "น้ำมันบาง (อากาศเกิน)",
            "System Too Lean",
            "เช็กยางคอหลีดรั่ว ท่อไอดี และค่า STFT/LTFT เกิน +10%",
            "เช็กยางคอหลีด/โอริงหัวฉีดราคาหลักสิบก่อนเปลี่ยนหัวฉีดแพงๆ",
            DtcSeverity.WARN
        ),
        "P0172" to DtcGuidance(
            "P0172",
            "น้ำมันหนา (หัวฉีดรั่ว/กรองตัน)",
            "System Too Rich",
            "เช็กไส้กรองอากาศตัน หัวเทียนบอด และค่า STFT/LTFT ต่ำกว่า -10%",
            "เปลี่ยน/เป่าไส้กรองอากาศและเช็กหัวเทียนก่อนโทษ ECU",
            DtcSeverity.WARN
        ),
        "P0300" to DtcGuidance(
            "P0300",
            "เครื่องยนต์จุดระเบิดสะดุด",
            "Random Misfire Detected",
            "เช็กปลั๊กหัวเทียน คอยล์จุดระเบิด และแรงดันแบตเตอรี่ขณะสตาร์ท",
            "เริ่มจากหัวเทียนและปลั๊กหัวเทียนก่อนเสมอ ค่าใช้จ่ายต่ำสุด",
            DtcSeverity.HIGH
        ),
        "P0301" to DtcGuidance(
            "P0301",
            "สูบ 1 จุดระเบิดสะดุด",
            "Cylinder 1 Misfire",
            "เช็กเขี้ยวหัวเทียน ปลั๊กคอยล์ และแรงดันไฟชาร์จ",
            "เปลี่ยนหัวเทียนก่อนตรวจคอยล์/หัวฉีด",
            DtcSeverity.HIGH
        ),
        "P0335" to DtcGuidance(
            "P0335",
            "เซ็นเซอร์พัลเซอร์/เพลาข้อเหวี่ยง (CKP) ผิดปกติ",
            "Crankshaft Position Sensor Circuit",
            "ตรวจขั้วปลั๊ก CKP ข้างแคร้งและสายไฟว่าหนูกัดหรือเปียกน้ำหรือไม่",
            "เช็กขั้วและสายไฟให้ชัวร์ก่อนรื้อฝาจานไฟ",
            DtcSeverity.HIGH
        ),
        "P0505" to DtcGuidance(
            "P0505",
            "ระบบเดินเบา (IACV / ISC) ผิดปกติ",
            "Idle Air Control System",
            "เช็กคราบเขม่าที่ลิ้นปีกผีเสื้อและรอบเดินเบาตอนเครื่องอุ่น",
            "ล้างปีกผีเสื้อและรีเซ็ตโค้ด ส่วนใหญ่หายไม่ต้องเปลี่ยนชุด IACV",
            DtcSeverity.WARN
        ),
        "P0562" to DtcGuidance(
            "P0562",
            "แรงดันไฟระบบต่ำ (แบตอ่อน/ไม่ชาร์จ)",
            "System Voltage Low",
            "วัดแรงดันแบตขณะดับ (≥12.4V) และขณะเร่ง 3,000 RPM (13.2–14.8V)",
            "เช็กขั้วแบตหลวม/ขึ้นขี้เกลือก่อนเปลี่ยนแบตหรือแผ่นชาร์จ",
            DtcSeverity.HIGH
        ),
        "P0563" to DtcGuidance(
            "P0563",
            "แรงดันไฟชาร์จสูงเกิน (แผ่นชาร์จอาจเสีย)",
            "System Voltage High",
            "รีบเช็กแรงดันขณะเร่งเครื่อง ถ้าเกิน 15.2V ควรพักการเร่งเพื่อป้องกันกล่องพัง",
            "ตรวจกราวด์ตัวถังและขั้วแผ่นชาร์จก่อนเปลี่ยนทั้งลูก",
            DtcSeverity.HIGH
        ),
        // E-Bike standard / SPP fault codes
        "E01" to DtcGuidance(
            "E01",
            "เซ็นเซอร์ฮอลล์มอเตอร์ (Hall) ผิดปกติ",
            "Motor Hall Sensor Fault",
            "หมุนล้อหลังเบาๆ ดูสัญญาณ HALL/RPM ในหน้าไดโน่ว่ากระตุกหรือหายเป็นช่วงไหม",
            "เช็กปลั๊ก 5 พินสีแดง-ดำ-เหลือง-เขียว-น้ำเงินก่อนผ่าดุมมอเตอร์",
            DtcSeverity.HIGH
        ),
        "E02" to DtcGuidance(
            "E02",
            "คันเร่งฮอลล์ (Throttle) สัญญาณผิดปกติ",
            "E-Bike Throttle Fault",
            "เปิดสวิตช์แล้วดูค่าคันเร่ง: ปล่อยควร ~0.8V บิดสุด ~4.2V",
            "ถ้าค่าค้าง 0V หรือ 5V มักเป็นที่สายคันเร่งขาดช่วงคอแฮนด์ — เปลี่ยนปลั๊กหรือคันเร่งราคาประหยัด",
            DtcSeverity.HIGH
        ),
        "E03" to DtcGuidance(
            "E03",
            "สวิตช์ตัดไฟเบรกค้าง (Brake Cutoff)",
            "Brake Sensor Active / Fault",
            "ดูสถานะ BRAKE ในหน้าเซ็นเซอร์ หากไม่ได้กำเบรกแต่ขึ้น ON ให้ขยับปลั๊กมือเบรก",
            "มักเป็นไมโครสวิตช์เบรกค้างหรือน้ำเข้า — ถอดเป่าแห้งก่อนเปลี่ยนมือเบรก",
            DtcSeverity.WARN
        ),
        "E04" to DtcGuidance(
            "E04",
            "อุณหภูมิกล่องคอนโทรล/มอเตอร์สูง",
            "Controller / Motor Overtemp",
            "พักรถให้เย็นลงแล้วเช็กค่า TCTRL / TMOT ว่าลดลงตามจริงหรือไม่",
            "ระวังล้อฝืดหรือเบรกสีจาน ทำให้กินกระแสสูงจนกล่องร้อน",
            DtcSeverity.HIGH
        ),
        "E05" to DtcGuidance(
            "E05",
            "แรงดันแบตแพ็กต่ำเกินกำหนด (Under-voltage)",
            "Battery Undervoltage Protection",
            "เช็กแรงดันแบตขณะปล่อยและขณะบิดเร่ง หากตกวูบเกิน 5V แสดงว่าเซลล์แบตเริ่มเสื่อม",
            "เช็กขั้วเบรกเกอร์/ฟิวส์หลักว่าหลวมร้อนก่อนเปลี่ยนแบตยกแพ็ก",
            DtcSeverity.HIGH
        ),
        "E06" to DtcGuidance(
            "E06",
            "กระแสเกิน / ช็อตเฟสมอเตอร์ (Over-current)",
            "Controller Overcurrent / Phase Short",
            "หยุดบิดคันเร่งทันที ตรวจสายเฟส 3 สี (เหลือง/เขียว/น้ำเงิน) ว่าขั้วละลายติดกันไหม",
            "เปลี่ยนแค่ขั้วต่อละลายอาจช่วยได้ก่อนเปลี่ยนกล่องคอนโทรลทั้งตัว",
            DtcSeverity.HIGH
        )
    )

    fun lookup(code: String): DtcGuidance {
        val clean = code.trim().uppercase()
        catalog[clean]?.let { return it }

        val enDesc = ObdConstants.DTC_INFO[clean] ?: "รหัสความผิดปกติจาก ECU ($clean)"
        return DtcGuidance(
            code = clean,
            titleTh = if (ObdConstants.DTC_INFO.containsKey(clean)) "โค้ด $clean: $enDesc" else "รหัสปัญหา $clean",
            titleEn = enDesc,
            checkFirstTh = "เช็กขั้วปลั๊ก สายไฟ ฟิวส์ และค่าเซ็นเซอร์ที่เกี่ยวข้องในแท็บเซ็นเซอร์ก่อนถอดชุดสี",
            saveCostTipTh = "ลองขยับขั้วให้แน่นแล้วลบโค้ด จากนั้นทดสอบเครื่องซ้ำว่าโค้ดกลับมาอีกหรือไม่",
            severity = DtcSeverity.WARN
        )
    }
}
