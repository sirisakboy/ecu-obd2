package com.sirisakboy.ecuobd2.diagnostic

enum class VehicleCategory(val labelTh: String, val labelEn: String, val subtitleEn: String) {
    MOTO_ASIAN("มอเตอร์ไซค์", "MotoBike", "Asian MotoBike"),
    EBIKE("รถไฟฟ้า", "E-Bike", "E-Bike SPP");

    fun label(lang: AppLanguage): String = tr(lang, labelTh, labelEn)
}

data class VehicleProfile(
    val id: String,
    val category: VehicleCategory,
    val shortName: String,
    val fullNameTh: String,
    val fullNameEn: String,
    val protocolHint: String,
    val maxRpm: Float,
    val redlineRpm: Float,
    val maxSpeedKmh: Float,
    val nominalVoltage: Float,
    val tipTh: String,
    val tipEn: String,
    val isElm327: Boolean
) {
    fun fullName(lang: AppLanguage): String = tr(lang, fullNameTh, fullNameEn)
    fun tip(lang: AppLanguage): String = tr(lang, tipTh, tipEn)
}

object VehicleCatalog {
    val ALL_PROFILES: List<VehicleProfile> = listOf(
        VehicleProfile(
            id = "honda_pgmfi",
            category = VehicleCategory.MOTO_ASIAN,
            shortName = "Honda PGM-FI",
            fullNameTh = "Honda Wave / Scoopy / Click / PCX / Lead",
            fullNameEn = "Honda Wave / Scoopy / Click / PCX / Lead",
            protocolHint = "OBD2/ISO9141 via BT",
            maxRpm = 12000f,
            redlineRpm = 10000f,
            maxSpeedKmh = 160f,
            nominalVoltage = 12.6f,
            tipTh = "เสียบปลั๊ก DLC 4 พิน (ใต้เบาะ/บังลม) ผ่านตัวแปลง ELM327 BT เพื่ออ่านค่าสดก่อนถอดชุดสี",
            tipEn = "Plug your BT adapter into the 4-pin DLC port (under seat/shield) to read live data before removing fairings.",
            isElm327 = true
        ),
        VehicleProfile(
            id = "yamaha_fi",
            category = VehicleCategory.MOTO_ASIAN,
            shortName = "Yamaha FI",
            fullNameTh = "Yamaha Finn / Grand Filano / NMAX / Aerox",
            fullNameEn = "Yamaha Finn / Grand Filano / NMAX / Aerox",
            protocolHint = "OBD2/CAN via BT",
            maxRpm = 12000f,
            redlineRpm = 10200f,
            maxSpeedKmh = 160f,
            nominalVoltage = 12.6f,
            tipTh = "เปิดสวิตช์กุญแจ ON โดยยังไม่สตาร์ท เช็ก TPS และแรงดันแบตก่อนสตาร์ทจริง",
            tipEn = "Turn key ON (engine off) first to check TPS sweep and battery voltage before cranking.",
            isElm327 = true
        ),
        VehicleProfile(
            id = "suzuki_kawasaki",
            category = VehicleCategory.MOTO_ASIAN,
            shortName = "Suzuki / Kawa",
            fullNameTh = "Suzuki / Kawasaki / GPX / รถครอบครัวเอเชีย",
            fullNameEn = "Suzuki / Kawasaki / GPX / Asian commuter bikes",
            protocolHint = "AUTO ELM327",
            maxRpm = 14000f,
            redlineRpm = 12000f,
            maxSpeedKmh = 180f,
            nominalVoltage = 12.6f,
            tipTh = "ใช้โหมด AUTO เพื่อค้นหาโปรโตคอล ECU อัตโนมัติ ลดเวลาไล่สายและไม่ต้องรื้อหน้ากาก",
            tipEn = "Use AUTO protocol detection to connect fast without tracing wires or removing headlight covers.",
            isElm327 = true
        ),
        VehicleProfile(
            id = "ebike_universal",
            category = VehicleCategory.EBIKE,
            shortName = "E-Bike SPP",
            fullNameTh = "กล่องคอนโทรลทั่วไป / HC-05 / ESP32 Serial",
            fullNameEn = "Universal controller / HC-05 / ESP32 Serial",
            protocolHint = "ASCII KV over SPP",
            maxRpm = 2000f,
            redlineRpm = 1650f,
            maxSpeedKmh = 100f,
            nominalVoltage = 60f,
            tipTh = "รองรับข้อความซีเรียลเช่น V=60.2 I=8.5 SOC=78 RPM=520 TCTRL=36 TMOT=41 THR=1.8 ERR=E01",
            tipEn = "Accepts ASCII serial lines such as V=60.2 I=8.5 SOC=78 RPM=520 TCTRL=36 TMOT=41 THR=1.8 ERR=E01.",
            isElm327 = false
        ),
        VehicleProfile(
            id = "ebike_votol",
            category = VehicleCategory.EBIKE,
            shortName = "Votol / EM",
            fullNameTh = "Votol EM-50 / EM-100 / กล่องจูนรถไฟฟ้า",
            fullNameEn = "Votol EM-50 / EM-100 / E-Bike controllers",
            protocolHint = "BT SPP Serial Bridge",
            maxRpm = 1800f,
            redlineRpm = 1500f,
            maxSpeedKmh = 120f,
            nominalVoltage = 72f,
            tipTh = "ตั้งล้อหลังลอยบนขาตั้งคู่ก่อนบิดเทส เพื่อเช็กฮอลล์มอเตอร์และกระแสโหลดอย่างปลอดภัย",
            tipEn = "Lift the rear wheel on the center stand before throttle testing hall sensors and load current.",
            isElm327 = false
        ),
        VehicleProfile(
            id = "ebike_bms",
            category = VehicleCategory.EBIKE,
            shortName = "JBD / Daly BMS",
            fullNameTh = "เช็กแบตแพ็ก E-Bike & แบตลิเธียม",
            fullNameEn = "E-Bike & lithium pack BMS check",
            protocolHint = "BMS SPP Stream",
            maxRpm = 1500f,
            redlineRpm = 1200f,
            maxSpeedKmh = 90f,
            nominalVoltage = 48f,
            tipTh = "ดูแรงดันตกขณะเร่งเครื่อง เพื่อแยกอาการแบตเสื่อมออกจากปัญหาคอนโทรลเลอร์หรือสายไฟ",
            tipEn = "Watch voltage sag during acceleration to separate aging cells from controller or wiring faults.",
            isElm327 = false
        )
    )

    fun byCategory(category: VehicleCategory): List<VehicleProfile> =
        ALL_PROFILES.filter { it.category == category }

    fun findById(id: String): VehicleProfile =
        ALL_PROFILES.firstOrNull { it.id == id } ?: ALL_PROFILES.first()
}
