package com.sirisakboy.ecuobd2.diagnostic

data class SensorCopy(
    val nameTh: String,
    val nameEn: String,
    val normalRangeTh: String,
    val normalRangeEn: String,
    val checkTh: String,
    val checkEn: String,
    val saveTipTh: String,
    val saveTipEn: String
)

/**
 * Bilingual sensor descriptions and repair hints tailored for rural Thai workshops
 * (Thai copy emphasizes fairing-safe checks and low-cost fixes before replacing expensive parts).
 */
object SensorTextCatalog {
    val entries: Map<String, SensorCopy> = mapOf(
        // ==================== GROUP 1: ENGINE / IGNITION ====================
        "rpm" to SensorCopy(
            nameTh = "รอบเครื่องยนต์",
            nameEn = "Engine RPM",
            normalRangeTh = "เดินเบา 1,200–1,800 RPM",
            normalRangeEn = "Idle 1,200–1,800 RPM",
            checkTh = "สังเกตกราฟไดโน่ตอนเร่งเบาๆ หากกราฟขาดเป็นฟันปลาแสดงว่าสัญญาณ CKP หรือระบบไฟสะดุด",
            checkEn = "Watch the live dyno trace during a gentle rev; jagged dropouts point to CKP signal or ignition cutouts.",
            saveTipTh = "เช็กขั้วปลั๊ก CKP ข้างแคร้งและเขี้ยวหัวเทียนก่อนรื้อฝาจานไฟ",
            saveTipEn = "Check the CKP connector beside the crankcase and spark plug gap before pulling the stator cover."
        ),
        "rlim" to SensorCopy(
            nameTh = "รอบตัดสูงสุด",
            nameEn = "RPM Limiter Max",
            normalRangeTh = "ประมาณ 8,500–11,500 RPM",
            normalRangeEn = "Approx. 8,500–11,500 RPM",
            checkTh = "ใช้ดูค่าเพดานรอบของกล่อง ECU โดยไม่ต้องเร่งเครื่องสุดเสียงให้รบกวนหรือเสี่ยงลูกสูบพัง",
            checkEn = "Reads the ECU rev-limit ceiling without redlining the engine and risking internal wear.",
            saveTipTh = "เทียบค่ารอบตัดกับรุ่นรถก่อนสงสัยกล่อง ECM ตัดรอบผิดปกติ",
            saveTipEn = "Compare the reported limit against model spec before suspecting a faulty ECM."
        ),
        "ign" to SensorCopy(
            nameTh = "องศาไฟจุดระเบิด",
            nameEn = "Ignition Advance",
            normalRangeTh = "เดินเบา 8–18° BTDC",
            normalRangeEn = "Idle 8–18° BTDC",
            checkTh = "ดูค่าองศาไฟตอนเดินเบาและตอนเปิดคันเร่งเบาๆ ค่าควรขยับเพิ่มขึ้นตามรอบเครื่อง",
            checkEn = "Observe timing at idle and light throttle; advance angle should climb smoothly with RPM.",
            saveTipTh = "เช็กค่าผ่านสายก่อนรื้อฝาครอบจานไฟหรือตั้งวาล์ว",
            saveTipEn = "Verify advance data over the port before removing covers or adjusting valve lash."
        ),
        "iacv" to SensorCopy(
            nameTh = "วาล์วคุมรอบเดินเบา",
            nameEn = "Idle Air Valve (IACV)",
            normalRangeTh = "15–75 step (อุ่นเครื่อง)",
            normalRangeEn = "15–75 step (warm idle)",
            checkTh = "ดูค่าขณะเครื่องร้อนเดินเบา หากค้างสูงเกิน 85 step มักมีคราบเขม่าที่ลิ้นปีกผีเสื้อ",
            checkEn = "Check warm idle steps; readings stuck above 85 usually mean carbon buildup or an air leak.",
            saveTipTh = "ล้างทำความสะอาดเรือนลิ้นเร่งก่อนเปลี่ยนชุด IACV ทั้งตัว",
            saveTipEn = "Clean the throttle body and air passage before replacing the whole IACV assembly."
        ),

        // ==================== GROUP 2: AIR / THROTTLE ====================
        "tps" to SensorCopy(
            nameTh = "ตำแหน่งคันเร่ง",
            nameEn = "Throttle Position (TPS)",
            normalRangeTh = "0% (ปล่อย) – 100% (บิดสุด)",
            normalRangeEn = "0% (closed) – 100% (WOT)",
            checkTh = "ดับเครื่อง เปิดกุญแจ ON แล้วบิดคันเร่งช้าๆ 0→100% ดูตัวเลขว่าขยับต่อเนื่องไม่กระโดด",
            checkEn = "With ignition ON (engine off), sweep throttle slowly 0→100% and verify smooth readings with no jumps.",
            saveTipTh = "เช็กสายคันเร่งฝืดและสเปรย์ล้างคอนแทคปลั๊ก 3 สายก่อนเปลี่ยนเรือนลิ้นเร่ง",
            saveTipEn = "Check cable binding and spray contact cleaner on the 3-pin plug before swapping the throttle body."
        ),
        "tps_v" to SensorCopy(
            nameTh = "แรงดันเซ็นเซอร์คันเร่ง",
            nameEn = "TPS Raw Voltage",
            normalRangeTh = "ปล่อย 0.40–0.65V / สุด 4.20–4.75V",
            normalRangeEn = "Closed 0.40–0.65V / WOT 4.20–4.75V",
            checkTh = "เช็กแรงดันดิบจาก ECU ได้ตรงนี้โดยไม่ต้องจิ้มเข็มมิเตอร์เจาะสายไฟให้ฉนวนขาด",
            checkEn = "Inspect raw TPS voltage directly from the ECU without back-probing or piercing wire insulation.",
            saveTipTh = "หากปล่อยคันเร่งแล้วเพี้ยนเล็กน้อย ลองรีเซ็ตตำแหน่งลิ้นเร่งก่อนซื้ออะไหล่",
            saveTipEn = "If closed-throttle voltage drifts slightly, run a TPS reset before buying new parts."
        ),
        "map" to SensorCopy(
            nameTh = "แรงดันท่อไอดี",
            nameEn = "Intake Pressure (MAP)",
            normalRangeTh = "ดับ 95–103 / เดินเบา 28–55 kPa",
            normalRangeEn = "Key-ON 95–103 / Idle 28–55 kPa",
            checkTh = "เทียบค่าตอนดับเครื่อง (~100 kPa) กับตอนเดินเบา (ควรลดลงเหลือ 28–55 kPa)",
            checkEn = "Compare key-ON pressure (~100 kPa) with idle vacuum (should drop to 28–55 kPa).",
            saveTipTh = "เช็กยางคอหลีดและท่อแวคคั่มแตกก่อนเปลี่ยนชุด MAP ราคาแพง",
            saveTipEn = "Inspect the intake boot and vacuum hose for cracks before replacing the MAP sensor unit."
        ),
        "map_v" to SensorCopy(
            nameTh = "แรงดันเซ็นเซอร์ MAP",
            nameEn = "MAP Raw Voltage",
            normalRangeTh = "เดินเบา 0.9–1.8V / ดับเครื่อง 3.4–4.1V",
            normalRangeEn = "Idle 0.9–1.8V / Key-ON 3.4–4.1V",
            checkTh = "ใช้แยกอาการปลั๊กหลุด/สายขาดออกจากปัญหาเครื่องยนต์หลวมได้ทันทีไม่ต้องถอดชุดสี",
            checkEn = "Separates open wiring or loose plugs from mechanical compression issues without removing fairings.",
            saveTipTh = "ทำความสะอาดขั้วปลั๊กเซ็นเซอร์ก่อนเปลี่ยนทั้งชุดเรือน",
            saveTipEn = "Clean and reseat the sensor connector before ordering a replacement body."
        ),
        "iat" to SensorCopy(
            nameTh = "อุณหภูมิอากาศเข้า",
            nameEn = "Intake Air Temp (IAT)",
            normalRangeTh = "15–55°C",
            normalRangeEn = "15–55°C",
            checkTh = "ดูค่าก่อนสตาร์ทควรใกล้เคียงอุณหภูมิห้อง หากค้าง -40°C แสดงว่าสายขาด",
            checkEn = "Before starting, reading should match ambient air; a stuck -40°C points to an open circuit.",
            saveTipTh = "มักหลุดตอนเปลี่ยนไส้กรองอากาศ แค่เสียบให้แน่นก็หาย",
            saveTipEn = "Often left unplugged after an air-filter swap — firmly reseating the connector usually fixes it."
        ),
        "iat_v" to SensorCopy(
            nameTh = "แรงดันเซ็นเซอร์ IAT",
            nameEn = "IAT Raw Voltage",
            normalRangeTh = "1.2–3.4V (อากาศปกติ)",
            normalRangeEn = "1.2–3.4V (ambient air)",
            checkTh = "เช็กความต้านทานเสื่อมจากแรงดันไฟตรงนี้ได้โดยไม่ต้องถอดกล่องกรองอากาศ",
            checkEn = "Verify thermistor drift via raw voltage without disassembling the airbox.",
            saveTipTh = "เป่าความชื้นออกจากปลั๊ก IAT หลังล้างรถ",
            saveTipEn = "Blow moisture out of the IAT plug after washing the bike."
        ),

        // ==================== GROUP 3: FUEL / EXHAUST ====================
        "inj" to SensorCopy(
            nameTh = "เวลาฉีดหัวฉีด",
            nameEn = "Injector Pulse Width",
            normalRangeTh = "เดินเบา 1.6–3.2 ms",
            normalRangeEn = "Idle 1.6–3.2 ms",
            checkTh = "เทียบเวลาฉีดเดินเบา หากพุ่งสูงเกิน 4 ms รถจะกินน้ำมันและอืดโดยไม่ต้องถอดหัวฉีดมาเดา",
            checkEn = "Compare idle pulse width; readings above 4 ms often explain poor fuel economy without pulling the injector.",
            saveTipTh = "ล้างหัวฉีดและเช็กไส้กรองปั๊มติ๊กก่อนเปลี่ยนหัวฉีดใหม่",
            saveTipEn = "Clean the injector and check the fuel pump strainer before buying a new injector."
        ),
        "ffr" to SensorCopy(
            nameTh = "อัตราการจ่ายน้ำมัน",
            nameEn = "Fuel Flow Rate",
            normalRangeTh = "เดินเบา 0.15–0.55 L/h",
            normalRangeEn = "Idle 0.15–0.55 L/h",
            checkTh = "ช่วยให้ลูกค้าเห็นภาพชัดว่ารถกินน้ำมันจริงหรือไม่ก่อน/หลังล้างหัวฉีดและตั้งวาล์ว",
            checkEn = "Shows customers clearly before/after fuel usage around injector cleaning or valve adjustment.",
            saveTipTh = "เป่ากรองอากาศและเช็กแรงดันลมยางช่วยลดการกินน้ำมันได้ทันที",
            saveTipEn = "Cleaning the air filter and setting tire pressure immediately improves fuel economy."
        ),
        "afr" to SensorCopy(
            nameTh = "อัตราส่วนอากาศ:น้ำมัน",
            nameEn = "Air–Fuel Ratio (AFR)",
            normalRangeTh = "13.5–15.0 (ใกล้ 14.7)",
            normalRangeEn = "13.5–15.0 (near 14.7)",
            checkTh = "ช่วยเช็กอาการรถวอด/กินน้ำมันจากการจูนหรือคอหลีดรั่วได้แม่นยำขึ้น",
            checkEn = "Pinpoints hesitation or heavy fuel use caused by air leaks or fueling drift.",
            saveTipTh = "เช็กยางคอหลีดและกรองอากาศก่อนเปลี่ยนหัวฉีด",
            saveTipEn = "Inspect the intake rubber boot and air filter before replacing fuel injectors."
        ),
        "coef_mul" to SensorCopy(
            nameTh = "ค่าชดเชยการจ่ายน้ำมัน",
            nameEn = "Fuel Correction Factor",
            normalRangeTh = "0.90–1.10",
            normalRangeEn = "0.90–1.10",
            checkTh = "ค่านี้ช่วยบอกว่ากล่อง ECU กำลังแก้ปัญหาให้เครื่องอยู่หรือไม่ แม้ยังไม่ขึ้นไฟเครื่อง",
            checkEn = "Shows whether the ECU is compensating heavily even before the check-engine light turns on.",
            saveTipTh = "เช็กกรองอากาศและหัวเทียนก่อนเปลี่ยนเซ็นเซอร์ราคาแพง",
            saveTipEn = "Check the air filter and spark plug before replacing expensive sensors."
        ),
        "coef_trim" to SensorCopy(
            nameTh = "การปรับจ่ายน้ำมัน (STFT)",
            nameEn = "Short-Term Fuel Trim",
            normalRangeTh = "-10 ถึง +10%",
            normalRangeEn = "-10% to +10%",
            checkTh = "ค่านี้ช่วยบอกว่ากล่อง ECU กำลังแก้ปัญหาให้เครื่องอยู่หรือไม่ แม้ยังไม่ขึ้นไฟเครื่อง",
            checkEn = "Shows whether the ECU is adding/pulling fuel even before a trouble code is stored.",
            saveTipTh = "เช็กกรองอากาศและหัวเทียนก่อนเปลี่ยนเซ็นเซอร์ราคาแพง",
            saveTipEn = "Check the air filter and spark plug before replacing expensive sensors."
        ),
        "o2" to SensorCopy(
            nameTh = "ออกซิเจนไอเสีย",
            nameEn = "O2 Sensor Voltage",
            normalRangeTh = "0.10–0.90 V (แกว่งขึ้นลง)",
            normalRangeEn = "0.10–0.90 V (switching)",
            checkTh = "อุ่นเครื่องให้ถึง ~70°C แล้วเร่งเบาๆ สังเกตว่าตัวเลขขยับสลับ 0.2V ↔ 0.7V หรือไม่",
            checkEn = "Warm up to ~70°C and blip gently; healthy voltage alternates between ~0.2V and ~0.7V.",
            saveTipTh = "ตรวจหัวเทียนและคอท่อรั่วก่อนรีบเปลี่ยนเซ็นเซอร์ O2 ตัวใหม่",
            saveTipEn = "Check spark plug fouling and exhaust header leaks before replacing the O2 sensor."
        ),
        "fpump" to SensorCopy(
            nameTh = "ปั๊มติ๊ก / ปั๊มน้ำมัน",
            nameEn = "Fuel Pump Status",
            normalRangeTh = "ON (ตอนบิดกุญแจแรก / เครื่องติด)",
            normalRangeEn = "ON (prime / engine running)",
            checkTh = "ฟังเสียงปั๊มทำงานร่วมกับสถานะ ON/OFF บนจอโดยไม่ต้องรื้อเบาะเปิดถังน้ำมัน",
            checkEn = "Listen for pump priming alongside ON/OFF status without opening the seat or fuel tank.",
            saveTipTh = "เช็กฟิวส์และรีเลย์ปั๊มติ๊กก่อนเปลี่ยนชุดปั๊มทั้งลูก",
            saveTipEn = "Test the fuse and fuel pump relay before replacing the entire pump module."
        ),

        // ==================== GROUP 4: TEMP / POWER ====================
        "ect" to SensorCopy(
            nameTh = "อุณหภูมิเครื่องยนต์",
            nameEn = "Engine Temp (EOT/ECT)",
            normalRangeTh = "70–102°C (อุ่นเครื่อง)",
            normalRangeEn = "70–102°C (warmed up)",
            checkTh = "เทียบค่าตอนเครื่องเย็นกับอุณหภูมิห้อง หากต่างกันเกิน 15°C อาจเป็นเซ็นเซอร์เพี้ยน",
            checkEn = "Compare cold reading to ambient temperature; >15°C drift indicates a skewed sensor.",
            saveTipTh = "ตรวจปลั๊กข้างเสื้อสูบและระดับน้ำหล่อเย็นก่อนเปลี่ยนเซ็นเซอร์",
            saveTipEn = "Inspect the cylinder-side plug and coolant level before swapping the sensor."
        ),
        "ect_v" to SensorCopy(
            nameTh = "แรงดันเซ็นเซอร์ความร้อน",
            nameEn = "EOT/ECT Raw Voltage",
            normalRangeTh = "เย็น 2.5–3.8V / ร้อน 0.4–1.2V",
            normalRangeEn = "Cold 2.5–3.8V / Warm 0.4–1.2V",
            checkTh = "ตรวจแรงดันขาเข้าของเซ็นเซอร์ความร้อนได้โดยไม่ต้องถอดบังลมหรือชุดสายไฟ",
            checkEn = "Check temperature sensor voltage without removing leg shields or unwrapping harnesses.",
            saveTipTh = "สังเกตคราบขี้เกลือที่ขั้วปลั๊กก่อนเปลี่ยนตัวใหม่",
            saveTipEn = "Look for green corrosion on connector pins before ordering a new sensor."
        ),
        "volt" to SensorCopy(
            nameTh = "แบตเตอรี่ / ไฟชาร์จ",
            nameEn = "Battery / Charging",
            normalRangeTh = "ดับ 12.4–12.8 / ติด 13.2–14.8 V",
            normalRangeEn = "Off 12.4–12.8 / Run 13.2–14.8 V",
            checkTh = "เช็กค่าทั้งตอนดับเครื่องและตอนเร่ง 3,000 RPM ช่วยแยกแบตเสื่อมกับแผ่นชาร์จได้ทันที",
            checkEn = "Check both key-OFF and 3,000 RPM to separate a weak battery from a bad regulator/rectifier.",
            saveTipTh = "ขัดขั้วแบตและเช็กสายกราวด์ก่อนเปลี่ยนแบตหรือมัดไฟใหม่",
            saveTipEn = "Clean battery terminals and frame ground before replacing the battery or stator."
        ),

        // ==================== GROUP 5: SWITCHES / SAFETY ====================
        "stand" to SensorCopy(
            nameTh = "สวิตช์ขาตั้งข้าง",
            nameEn = "Side Stand Switch",
            normalRangeTh = "สลับตรงตามตำแหน่งขาตั้ง",
            normalRangeEn = "Matches physical stand position",
            checkTh = "ลองพับ–กางขาตั้งข้างแล้วดูสถานะบนจอ ช่วยเช็กโดยไม่ต้องมุดรื้อแฟริ่งล่าง",
            checkEn = "Fold and deploy the side stand while watching live status — no need to remove lower panels.",
            saveTipTh = "อาการยอดฮิตที่รถสตาร์ทไม่ติด — ล้างโคลนหรือสเปรย์ล้างคอนแทคก่อนเปลี่ยนสวิตช์",
            saveTipEn = "Common no-start cause — wash out mud and spray contact cleaner before replacing the switch."
        ),
        "starter" to SensorCopy(
            nameTh = "สวิตช์สตาร์ทมือ",
            nameEn = "Starter Button",
            normalRangeTh = "ON เฉพาะตอนกดปุ่มสตาร์ท",
            normalRangeEn = "ON only while pressed",
            checkTh = "บีบเบรกแล้วกดปุ่มสตาร์ทเบาๆ ดูว่าหน้าจอเปลี่ยนจาก OFF → ON ตามมือหรือไม่",
            checkEn = "Hold brake and tap starter button to confirm OFF → ON response on screen.",
            saveTipTh = "ช่วยแยกอาการปุ่มสตาร์ทเสียออกจากรีเลย์/ไดสตาร์ท โดยไม่ต้องแกะประกับแฮนด์",
            saveTipEn = "Separates a faulty button from relay or starter motor issues without opening handlebar pods."
        ),
        "relay_starter" to SensorCopy(
            nameTh = "รีเลย์สตาร์ท",
            nameEn = "Starter Relay",
            normalRangeTh = "ทำงานขณะสั่งสตาร์ทเท่านั้น",
            normalRangeEn = "Active only during cranking",
            checkTh = "เทียบระหว่างปุ่มสตาร์ท (Starter) กับรีเลย์สตาร์ท เพื่อรู้ทันทีว่าขาดจุดไหน",
            checkEn = "Compare Starter button vs Starter Relay states to isolate the exact break in the start circuit.",
            saveTipTh = "เช็กขั้วรีเลย์ขึ้นขี้เกลือก่อนเปลี่ยนไดสตาร์ทราคาแพง",
            saveTipEn = "Inspect relay terminals for corrosion before replacing an expensive starter motor."
        ),
        "mil" to SensorCopy(
            nameTh = "ไฟแจ้งเตือนเครื่องยนต์",
            nameEn = "MIL Indicator",
            normalRangeTh = "OFF (เมื่อระบบไม่มีโค้ดปัญหา)",
            normalRangeEn = "OFF (no active fault codes)",
            checkTh = "ตรวจได้ว่ากล่อง ECU สั่งเปิดไฟ MIL จริงหรือหลอดหน้าปัดขาด โดยไม่ต้องรื้อเรือนไมล์",
            checkEn = "Confirms whether the ECU commands MIL ON versus a burned-out dash bulb without pulling the cluster.",
            saveTipTh = "อ่านโค้ดปัญหาให้แน่ใจก่อนซื้ออะไหล่มาเปลี่ยน",
            saveTipEn = "Read stored trouble codes first before buying replacement parts."
        ),

        // ==================== E-BIKE SENSORS ====================
        "pack_v" to SensorCopy(
            nameTh = "แรงดันแบตเตอรี่แพ็ก",
            nameEn = "Battery Pack Voltage",
            normalRangeTh = "",
            normalRangeEn = "",
            checkTh = "บิดเทสบนขาตั้งคู่แล้วดูว่าแรงดันตกเกิน 5–7V หรือไม่โดยไม่ต้องแกะกล่องแบต",
            checkEn = "Test on the center stand and watch if voltage sags more than 5–7V under throttle.",
            saveTipTh = "เช็กเบรกเกอร์และขั้วต่อหลักก่อนตัดสินใจเปลี่ยนแบตยกแพ็ก",
            saveTipEn = "Inspect the main breaker and high-current plugs before replacing the entire pack."
        ),
        "amp" to SensorCopy(
            nameTh = "กระแสโหลดมอเตอร์",
            nameEn = "Motor Load Current",
            normalRangeTh = "0–45 A",
            normalRangeEn = "0–45 A",
            checkTh = "หมุนตัวเปล่าบนขาตั้งคู่ กระแสปกติควรต่ำกว่า ~3A",
            checkEn = "Free-spinning on the stand, no-load current should stay below ~3A.",
            saveTipTh = "หล่อลื่นลูกปืนและตั้งเบรกไม่ให้สี ช่วยประหยัดไฟและถนอมกล่อง",
            saveTipEn = "Lube wheel bearings and clear brake drag to save range and protect the controller."
        ),
        "soc" to SensorCopy(
            nameTh = "ความจุแบตเตอรี่",
            nameEn = "Battery Charge (SOC)",
            normalRangeTh = "25–100%",
            normalRangeEn = "25–100%",
            checkTh = "เทียบ % แบตกับค่าแรงดัน PACK V เพื่อเช็กว่า BMS อ่านเพี้ยนหรือไม่",
            checkEn = "Cross-check SOC % against pack voltage to detect BMS calibration drift.",
            saveTipTh = "อย่าปล่อยแบตต่ำกว่า 15% บ่อย ช่วยยืดอายุแบตลูกค้า",
            saveTipEn = "Avoid frequent discharges below 15% to extend battery pack life."
        ),
        "thr_e" to SensorCopy(
            nameTh = "คันเร่งฮอลล์",
            nameEn = "Hall Throttle",
            normalRangeTh = "0.8–4.2 V / 0–100%",
            normalRangeEn = "0.8–4.2 V / 0–100%",
            checkTh = "บิดคันเร่งช้าๆ โดยไม่ต้องแกะหัวรถ หากค่าไม่ขยับให้เช็กสายที่คอแฮนด์",
            checkEn = "Twist slowly without removing headlight covers; no movement points to neck-area harness wires.",
            saveTipTh = "เปลี่ยนเฉพาะชุดคันเร่งราคาถูกได้ ไม่ต้องเปลี่ยนกล่องคอนโทรล",
            saveTipEn = "Replacing just the throttle grip is cheap — no need to replace the controller."
        ),
        "hall" to SensorCopy(
            nameTh = "ฮอลล์มอเตอร์",
            nameEn = "Motor Hall Sensors",
            normalRangeTh = "OK (สัญญาณครบ 3 เฟส)",
            normalRangeEn = "OK (all 3 phases valid)",
            checkTh = "เช็กปลั๊กฮอลล์ 5 พินสีแดง/ดำ/เหลือง/เขียว/น้ำเงินก่อนผ่าดุมมอเตอร์",
            checkEn = "Check the 5-pin hall plug (red/black/yellow/green/blue) before opening the hub motor.",
            saveTipTh = "บ่อยครั้งเกิดจากน้ำเข้าปลั๊กหรือขั้วหลวมเท่านั้น",
            saveTipEn = "Moisture or loose pins in the plug cause most intermittent hall faults."
        ),
        "tmot" to SensorCopy(
            nameTh = "อุณหภูมิมอเตอร์",
            nameEn = "Motor Temperature",
            normalRangeTh = "20–75°C",
            normalRangeEn = "20–75°C",
            checkTh = "เทียบอุณหภูมิก่อนใช้งานกับอากาศห้องเพื่อแยกเซ็นเซอร์เพี้ยนออกจากเครื่องร้อนจริง",
            checkEn = "Compare cold reading to ambient air to separate sensor drift from genuine overheating.",
            saveTipTh = "ตรวจลมยางและเบรกไม่ให้ฝืด ช่วยลดความร้อนมอเตอร์",
            saveTipEn = "Proper tire pressure and free-spinning brakes greatly reduce motor heat."
        ),
        "tctrl" to SensorCopy(
            nameTh = "อุณหภูมิกล่องคอนโทรล",
            nameEn = "Controller Temp",
            normalRangeTh = "20–65°C",
            normalRangeEn = "20–65°C",
            checkTh = "ดูอุณหภูมิสดขณะเทสโหลดโดยไม่ต้องเปิดฝาครอบใต้เบาะ",
            checkEn = "Monitor live temperature under load without opening the under-seat panel.",
            saveTipTh = "ขันน็อตขั้วสายแบตและสายเฟสให้แน่นเพื่อลดความร้อนสะสม",
            saveTipEn = "Tighten battery and phase-wire bolts to stop resistive heat buildup."
        ),
        "brake" to SensorCopy(
            nameTh = "สวิตช์ตัดไฟเบรก",
            nameEn = "Brake Cutoff Switch",
            normalRangeTh = "OFF (เมื่อปล่อยมือเบรก)",
            normalRangeEn = "OFF (levers released)",
            checkTh = "บีบ–ปล่อยมือเบรกซ้ายและขวาแล้วดูว่าสถานะสลับ ON/OFF ตามมือจริงหรือไม่",
            checkEn = "Squeeze and release both levers to verify ON/OFF switches cleanly.",
            saveTipTh = "เช็กสวิตช์เบรกก่อนรื้อกล่อง — สาเหตุยอดฮิตที่รถไฟฟ้าบิดไม่ไป",
            saveTipEn = "Always check brake switches before pulling the controller — a top cause of no-drive."
        )
    )

    operator fun get(key: String): SensorCopy = entries.getValue(key)
}
