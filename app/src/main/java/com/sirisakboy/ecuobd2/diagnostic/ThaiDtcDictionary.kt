package com.sirisakboy.ecuobd2.diagnostic

import com.sirisakboy.ecuobd2.protocol.ObdConstants

enum class DtcSeverity(val labelTh: String, val labelEn: String) {
    WARN("ควรเช็ก", "Check"),
    HIGH("สำคัญ", "Urgent");

    fun label(lang: AppLanguage): String = tr(lang, labelTh, labelEn)
}

data class DtcGuidance(
    val code: String,
    val titleTh: String,
    val titleEn: String,
    val checkFirstTh: String,
    val checkFirstEn: String,
    val saveCostTipTh: String,
    val saveCostTipEn: String,
    val severity: DtcSeverity
) {
    fun title(lang: AppLanguage): String = tr(lang, titleTh, titleEn)
    fun checkFirst(lang: AppLanguage): String = tr(lang, checkFirstTh, checkFirstEn)
    fun saveCostTip(lang: AppLanguage): String = tr(lang, saveCostTipTh, saveCostTipEn)
}

object ThaiDtcDictionary {
    private val catalog: Map<String, DtcGuidance> = mapOf(
        // Asian MotoBike common OBD2 / PGM-FI
        "P0107" to DtcGuidance(
            "P0107",
            "เซ็นเซอร์แรงดันท่อไอดี (MAP) สัญญาณต่ำ",
            "Manifold Pressure (MAP) Circuit Low",
            "ขยับปลั๊กเซ็นเซอร์ MAP ใต้ถัง/ท่อไอดี ตรวจสายกราวด์ขาดหรือขั้วออกไซด์ก่อน",
            "Wiggle the MAP plug under the tank/intake and inspect for broken ground wires or oxidized pins first.",
            "ส่วนใหญ่มักเป็นที่ขั้วหลวมหรือท่อแวคคั่มแตก — ลองเป่าทำความสะอาดก่อนเปลี่ยนชุดเรือนลิ้นเร่ง",
            "Usually a loose pin or cracked vacuum hose — clean and reseat before replacing the throttle body.",
            DtcSeverity.HIGH
        ),
        "P0108" to DtcGuidance(
            "P0108",
            "เซ็นเซอร์แรงดันท่อไอดี (MAP) สัญญาณสูง",
            "Manifold Pressure (MAP) Circuit High",
            "เช็กท่ออากาศรั่ว/ปลั๊ก MAP หลุด ดูค่า MAP ตอนดับเครื่องควรใกล้เคียง 95–103 kPa",
            "Check for air leaks or an unplugged MAP sensor; key-ON pressure should sit near 95–103 kPa.",
            "ไม่ต้องรีบถอดแฟริ่งหน้า ตรวจจากช่องเช็กใต้เบาะและขั้วสายก่อน",
            "Skip pulling the front fairing — check through the under-seat service gap and connector first.",
            DtcSeverity.HIGH
        ),
        "P0112" to DtcGuidance(
            "P0112",
            "เซ็นเซอร์อุณหภูมิอากาศเข้า (IAT) สัญญาณต่ำ",
            "Intake Air Temp (IAT) Circuit Low",
            "เช็กสายเซ็นเซอร์กรองอากาศว่าช็อตลงกราวด์หรือเปียกน้ำจากการล้างรถหรือไม่",
            "Check the airbox sensor wires for a short to ground or water intrusion after washing.",
            "ถ้าค่า IAT ค้างสูงเกิน 100°C ให้เป่าปลั๊กให้แห้งและลบโค้ดลองดูใหม่",
            "If IAT reads over 100°C, blow the plug dry, clear codes, and retest.",
            DtcSeverity.WARN
        ),
        "P0113" to DtcGuidance(
            "P0113",
            "เซ็นเซอร์อุณหภูมิอากาศเข้า (IAT) ขาดวงจร",
            "Intake Air Temp (IAT) Circuit High",
            "เปิดฝาเช็กสายปลั๊กกรองอากาศ (มักหลุดหลังเปลี่ยนไส้กรอง)",
            "Inspect the airbox plug — it is frequently left unclipped after an air-filter change.",
            "เช็กปลั๊กหลวมก่อนเปลี่ยนเซ็นเซอร์ ช่วยประหยัดงบลูกค้าได้มาก",
            "Confirm plug connection before ordering a sensor to save customer cost.",
            DtcSeverity.WARN
        ),
        "P0117" to DtcGuidance(
            "P0117",
            "เซ็นเซอร์ความร้อนเครื่อง/น้ำหล่อเย็น (ECT) ต่ำเกิน",
            "Engine Temp (ECT) Circuit Low",
            "ตรวจปลั๊ก ECT ที่เสื้อสูบว่าเปียกชื้นหรือช็อตหรือไม่ เช็กค่า ECT ในหน้าไดโน่",
            "Inspect the cylinder ECT plug for moisture or shorts and compare live ECT on the Dyno tab.",
            "ถ้าค่า ECT ค้างสูงตอนเครื่องเย็น มักเป็นที่สายช็อตมากกว่าตัวเซ็นเซอร์พัง",
            "High temp when stone-cold usually indicates a shorted wire, not a dead sensor.",
            DtcSeverity.HIGH
        ),
        "P0118" to DtcGuidance(
            "P0118",
            "เซ็นเซอร์ความร้อนเครื่อง/น้ำหล่อเย็น (ECT) ขาดวงจร",
            "Engine Temp (ECT) Circuit High",
            "ตรวจขั้ว ECT และสายไฟช่วงโค้งคอแฮนด์/ข้างเสื้อสูบว่าหักในหรือไม่",
            "Check ECT pins and harness bends along the cylinder side for internal wire breaks.",
            "วัดค่า Live ก่อนซื้ออะไหล่ ถ้าค่ากระโดด -40°C แปลว่าสายขาดหรือปลั๊กหลุด",
            "Watch live data before buying parts: -40°C means open wire or unplugged connector.",
            DtcSeverity.HIGH
        ),
        "P0121" to DtcGuidance(
            "P0121",
            "เซ็นเซอร์ตำแหน่งคันเร่ง (TPS) ค่าไม่นิ่ง",
            "TPS Range / Performance",
            "เปิดกุญแจ ON (ยังไม่สตาร์ท) บิดคันเร่งช้าๆ 0→100% ดูค่าในหน้าเซ็นเซอร์ว่าสะดุดไหม",
            "With key ON (engine off), sweep throttle 0→100% on the Sensors tab to spot glitches.",
            "ถ้าค่าโดดเป็นช่วงเดียว ลองล้างคอนแทคและเช็กสายคันเร่งฝืดก่อนเปลี่ยนเรือนลิ้นเร่ง",
            "For single-spot jumps, clean contacts and lube the throttle cable before replacing the unit.",
            DtcSeverity.WARN
        ),
        "P0122" to DtcGuidance(
            "P0122",
            "เซ็นเซอร์คันเร่ง (TPS) สัญญาณต่ำ / สายหลุด",
            "TPS Circuit Low Input",
            "ตรวจปลั๊ก 3 สายที่เรือนลิ้นเร่ง สายไฟ 5V หรือขั้วสกปรก",
            "Inspect the 3-pin throttle body plug, 5V supply wire, and dirty terminals.",
            "ทำความสะอาดขั้วปลั๊กด้วยสเปรย์ล้างคอนแทคก่อนเปลี่ยนอะไหล่ทั้งชุด",
            "Use contact cleaner on the pins before replacing the whole throttle assembly.",
            DtcSeverity.HIGH
        ),
        "P0123" to DtcGuidance(
            "P0123",
            "เซ็นเซอร์คันเร่ง (TPS) สัญญาณสูง / กราวด์ขาด",
            "TPS Circuit High Input",
            "เช็กสายกราวด์สีเขียว/ดำที่เรือนลิ้นเร่ง ดูค่า TPS ว่าค้างใกล้ 100% หรือไม่",
            "Check the green/black ground wire at the throttle body and see if TPS sticks near 100%.",
            "มักเกิดจากสายกราวด์ขาดใน แค่ต่อซ่อมสายก็กลับมาปกติโดยไม่ต้องเปลี่ยน TPS",
            "Often caused by a broken ground wire — repairing the wire restores normal TPS reading.",
            DtcSeverity.HIGH
        ),
        "P0130" to DtcGuidance(
            "P0130",
            "เซ็นเซอร์ออกซิเจน (O2) ทำงานผิดปกติ",
            "O2 Sensor Circuit Malfunction",
            "สตาร์ทอุ่นเครื่อง 2–3 นาที ดูค่า O2 ว่าสลับขึ้นลง 0.1–0.9V หรือค้างนิ่ง",
            "Warm up for 2–3 min and verify O2 voltage swings between 0.1–0.9V instead of freezing.",
            "เขม่าหนาจากน้ำมันหรือหัวเทียนเสื่อมก็ทำให้ O2 อ่านช้าได้ — เช็กหัวเทียนก่อนเปลี่ยน O2",
            "Carbon fouling or a worn spark plug slows O2 response — inspect the plug first.",
            DtcSeverity.WARN
        ),
        "P0131" to DtcGuidance(
            "P0131",
            "เซ็นเซอร์ O2 แรงดันต่ำ (ส่วนผสมบาง)",
            "O2 Sensor Low Voltage (Lean)",
            "ตรวจท่อไอเสีย/คอท่อรั่ว หัวฉีดตัน หรือปั๊มติ๊กแรงดันตก",
            "Inspect exhaust header leaks, a partially clogged injector, or weak fuel pressure.",
            "ล้างหัวฉีด/กรองเบนซินมักหายโดยไม่ต้องรีบเปลี่ยนเซ็นเซอร์ O2",
            "Cleaning the injector and fuel strainer often resolves this without swapping the O2 sensor.",
            DtcSeverity.WARN
        ),
        "P0134" to DtcGuidance(
            "P0134",
            "ไม่พบสัญญาณจากเซ็นเซอร์ O2",
            "O2 Sensor No Activity",
            "ตรวจปลั๊ก O2 ข้างเครื่องและสายไฟว่าขาดหรือโดนความร้อนท่อไอเสียละลายหรือไม่",
            "Check the O2 plug on the engine side for broken or heat-melted wiring near the exhaust.",
            "สังเกตแนวสายใกล้คอท่อก่อนเปลี่ยนตัวใหม่",
            "Trace the wire routing past the header before ordering a new sensor.",
            DtcSeverity.WARN
        ),
        "P0171" to DtcGuidance(
            "P0171",
            "น้ำมันบาง (อากาศเกิน)",
            "System Too Lean",
            "เช็กยางคอหลีดรั่ว ท่อไอดี และค่า STFT/LTFT เกิน +10%",
            "Look for cracked intake boots, air leaks, and STFT/LTFT climbing above +10%.",
            "เช็กยางคอหลีด/โอริงหัวฉีดราคาหลักสิบก่อนเปลี่ยนหัวฉีดแพงๆ",
            "Check low-cost intake boots and injector O-rings before replacing an expensive injector.",
            DtcSeverity.WARN
        ),
        "P0172" to DtcGuidance(
            "P0172",
            "น้ำมันหนา (หัวฉีดรั่ว/กรองตัน)",
            "System Too Rich",
            "เช็กไส้กรองอากาศตัน หัวเทียนบอด และค่า STFT/LTFT ต่ำกว่า -10%",
            "Check for a choked air filter, fouled spark plug, and fuel trims below -10%.",
            "เปลี่ยน/เป่าไส้กรองอากาศและเช็กหัวเทียนก่อนโทษ ECU",
            "Service the air filter and spark plug before suspecting the ECU.",
            DtcSeverity.WARN
        ),
        "P0300" to DtcGuidance(
            "P0300",
            "เครื่องยนต์จุดระเบิดสะดุด",
            "Random Misfire Detected",
            "เช็กปลั๊กหัวเทียน คอยล์จุดระเบิด และแรงดันแบตเตอรี่ขณะสตาร์ท",
            "Check the spark plug cap, ignition coil, and cranking battery voltage.",
            "เริ่มจากหัวเทียนและปลั๊กหัวเทียนก่อนเสมอ ค่าใช้จ่ายต่ำสุด",
            "Always start with the spark plug and cap — lowest cost fix first.",
            DtcSeverity.HIGH
        ),
        "P0301" to DtcGuidance(
            "P0301",
            "สูบ 1 จุดระเบิดสะดุด",
            "Cylinder 1 Misfire",
            "เช็กเขี้ยวหัวเทียน ปลั๊กคอยล์ และแรงดันไฟชาร์จ",
            "Inspect spark plug gap, coil connector, and charging voltage.",
            "เปลี่ยนหัวเทียนก่อนตรวจคอยล์/หัวฉีด",
            "Swap the spark plug first before testing the coil or injector.",
            DtcSeverity.HIGH
        ),
        "P0335" to DtcGuidance(
            "P0335",
            "เซ็นเซอร์พัลเซอร์/เพลาข้อเหวี่ยง (CKP) ผิดปกติ",
            "Crankshaft Position Sensor (CKP)",
            "ตรวจขั้วปลั๊ก CKP ข้างแคร้งและสายไฟว่าหนูกัดหรือเปียกน้ำหรือไม่",
            "Check the CKP connector beside the crankcase for moisture or rodent-chewed wires.",
            "เช็กขั้วและสายไฟให้ชัวร์ก่อนรื้อฝาจานไฟ",
            "Rule out connector and wiring faults before opening the stator cover.",
            DtcSeverity.HIGH
        ),
        "P0505" to DtcGuidance(
            "P0505",
            "ระบบเดินเบา (IACV / ISC) ผิดปกติ",
            "Idle Air Control System (IACV)",
            "เช็กคราบเขม่าที่ลิ้นปีกผีเสื้อและรอบเดินเบาตอนเครื่องอุ่น",
            "Inspect carbon deposits in the throttle body and warm idle stability.",
            "ล้างปีกผีเสื้อและรีเซ็ตโค้ด ส่วนใหญ่หายไม่ต้องเปลี่ยนชุด IACV",
            "Cleaning the throttle body and resetting codes usually fixes this without replacing IACV.",
            DtcSeverity.WARN
        ),
        "P0562" to DtcGuidance(
            "P0562",
            "แรงดันไฟระบบต่ำ (แบตอ่อน/ไม่ชาร์จ)",
            "System Voltage Low",
            "วัดแรงดันแบตขณะดับ (≥12.4V) และขณะเร่ง 3,000 RPM (13.2–14.8V)",
            "Check resting voltage (≥12.4V) and charging output at 3,000 RPM (13.2–14.8V).",
            "เช็กขั้วแบตหลวม/ขึ้นขี้เกลือก่อนเปลี่ยนแบตหรือแผ่นชาร์จ",
            "Clean loose or corroded battery terminals before buying a battery or rectifier.",
            DtcSeverity.HIGH
        ),
        "P0563" to DtcGuidance(
            "P0563",
            "แรงดันไฟชาร์จสูงเกิน (แผ่นชาร์จอาจเสีย)",
            "System Voltage High",
            "รีบเช็กแรงดันขณะเร่งเครื่อง ถ้าเกิน 15.2V ควรพักการเร่งเพื่อป้องกันกล่องพัง",
            "Check voltage while revving; stop revving above 15.2V to protect the ECU.",
            "ตรวจกราวด์ตัวถังและขั้วแผ่นชาร์จก่อนเปลี่ยนทั้งลูก",
            "Inspect chassis ground and rectifier plug pins before replacing the regulator.",
            DtcSeverity.HIGH
        ),
        // E-Bike standard / SPP fault codes
        "E01" to DtcGuidance(
            "E01",
            "เซ็นเซอร์ฮอลล์มอเตอร์ (Hall) ผิดปกติ",
            "Motor Hall Sensor Fault",
            "หมุนล้อหลังเบาๆ ดูสัญญาณ HALL/RPM ในหน้าไดโน่ว่ากระตุกหรือหายเป็นช่วงไหม",
            "Spin the rear wheel gently and watch HALL/RPM on the Dyno tab for dropouts.",
            "เช็กปลั๊ก 5 พินสีแดง-ดำ-เหลือง-เขียว-น้ำเงินก่อนผ่าดุมมอเตอร์",
            "Inspect the 5-pin plug (red/black/yellow/green/blue) before opening the hub motor.",
            DtcSeverity.HIGH
        ),
        "E02" to DtcGuidance(
            "E02",
            "คันเร่งฮอลล์ (Throttle) สัญญาณผิดปกติ",
            "E-Bike Throttle Fault",
            "เปิดสวิตช์แล้วดูค่าคันเร่ง: ปล่อยควร ~0.8V บิดสุด ~4.2V",
            "With power ON, read throttle voltage: ~0.8V released, ~4.2V full twist.",
            "ถ้าค่าค้าง 0V หรือ 5V มักเป็นที่สายคันเร่งขาดช่วงคอแฮนด์ — เปลี่ยนปลั๊กหรือคันเร่งราคาประหยัด",
            "Stuck 0V or 5V usually means a broken neck-area wire — cheaper plug/grip swap fixes it.",
            DtcSeverity.HIGH
        ),
        "E03" to DtcGuidance(
            "E03",
            "สวิตช์ตัดไฟเบรกค้าง (Brake Cutoff)",
            "Brake Sensor Active / Fault",
            "ดูสถานะ BRAKE ในหน้าเซ็นเซอร์ หากไม่ได้กำเบรกแต่ขึ้น ON ให้ขยับปลั๊กมือเบรก",
            "Watch BRAKE state on Sensors; if ON with levers released, wiggle the lever switch plugs.",
            "มักเป็นไมโครสวิตช์เบรกค้างหรือน้ำเข้า — ถอดเป่าแห้งก่อนเปลี่ยนมือเบรก",
            "Often a stuck or wet microswitch — blow dry before replacing the brake lever.",
            DtcSeverity.WARN
        ),
        "E04" to DtcGuidance(
            "E04",
            "อุณหภูมิกล่องคอนโทรล/มอเตอร์สูง",
            "Controller / Motor Overtemp",
            "พักรถให้เย็นลงแล้วเช็กค่า TCTRL / TMOT ว่าลดลงตามจริงหรือไม่",
            "Let the bike cool down and verify TCTRL / TMOT drop back toward ambient.",
            "ระวังล้อฝืดหรือเบรกสีจาน ทำให้กินกระแสสูงจนกล่องร้อน",
            "Check for dragging brakes or stiff bearings causing high current and overheating.",
            DtcSeverity.HIGH
        ),
        "E05" to DtcGuidance(
            "E05",
            "แรงดันแบตแพ็กต่ำเกินกำหนด (Under-voltage)",
            "Battery Undervoltage Protection",
            "เช็กแรงดันแบตขณะปล่อยและขณะบิดเร่ง หากตกวูบเกิน 5V แสดงว่าเซลล์แบตเริ่มเสื่อม",
            "Compare resting vs throttle pack voltage; >5V sag suggests aging cells.",
            "เช็กขั้วเบรกเกอร์/ฟิวส์หลักว่าหลวมร้อนก่อนเปลี่ยนแบตยกแพ็ก",
            "Inspect the main breaker and fuse for loose heat damage before replacing the battery pack.",
            DtcSeverity.HIGH
        ),
        "E06" to DtcGuidance(
            "E06",
            "กระแสเกิน / ช็อตเฟสมอเตอร์ (Over-current)",
            "Controller Overcurrent / Phase Short",
            "หยุดบิดคันเร่งทันที ตรวจสายเฟส 3 สี (เหลือง/เขียว/น้ำเงิน) ว่าขั้วละลายติดกันไหม",
            "Stop twisting throttle immediately; inspect the 3 phase wires (yellow/green/blue) for melted joints.",
            "เปลี่ยนแค่ขั้วต่อละลายอาจช่วยได้ก่อนเปลี่ยนกล่องคอนโทรลทั้งตัว",
            "Replacing melted terminal blocks may restore operation without replacing the controller.",
            DtcSeverity.HIGH
        )
    )

    fun lookup(code: String): DtcGuidance {
        val clean = code.trim().uppercase()
        catalog[clean]?.let { return it }

        val enDesc = ObdConstants.DTC_INFO[clean]
        return DtcGuidance(
            code = clean,
            titleTh = if (enDesc != null) "โค้ด $clean: $enDesc" else "รหัสปัญหา $clean",
            titleEn = enDesc ?: "ECU Fault Code ($clean)",
            checkFirstTh = "เช็กขั้วปลั๊ก สายไฟ ฟิวส์ และค่าเซ็นเซอร์ที่เกี่ยวข้องในแท็บเซ็นเซอร์ก่อนถอดชุดสี",
            checkFirstEn = "Inspect connectors, wiring, fuses, and related live values on the Sensors tab before pulling fairings.",
            saveCostTipTh = "ลองขยับขั้วให้แน่นแล้วลบโค้ด จากนั้นทดสอบเครื่องซ้ำว่าโค้ดกลับมาอีกหรือไม่",
            saveCostTipEn = "Reseat connectors firmly, clear the code, and retest to see if it actually returns.",
            severity = DtcSeverity.WARN
        )
    }
}
