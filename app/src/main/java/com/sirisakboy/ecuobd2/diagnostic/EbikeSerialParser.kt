package com.sirisakboy.ecuobd2.diagnostic

/**
 * Deterministic serial telemetry parser for E-Bike Bluetooth SPP bridges (HC-05 / ESP32 / controller UART).
 * Supports key=value, key:value, and semicolon/comma separated ASCII frames such as:
 *   V=60.4 I=12.3 SOC=81 RPM=640 SPD=42.5 THR=45 TCTRL=37 TMOT=42 HALL=OK BRAKE=0 ERR=E01,E04
 */
data class EbikeTelemetryUpdate(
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
    val faultCodes: List<String>? = null
)

object EbikeSerialParser {
    private val kvRegex = Regex("""([A-Za-z_][A-Za-z0-9_]*)\s*[:=]\s*([A-Za-z0-9.\-,]+(?:;(?![A-Za-z_][A-Za-z0-9_]*\s*[:=])[A-Za-z0-9.\-]+)*)""")

    private fun parseFiniteFloat(raw: String): Float? = raw.toFloatOrNull()?.takeIf { it.isFinite() }

    fun parseLine(rawLine: String): EbikeTelemetryUpdate? {
        val line = rawLine.trim()
        if (line.isEmpty() || line.equals("READY", ignoreCase = true) || line.equals("OK", ignoreCase = true)) {
            return null
        }

        val matches = kvRegex.findAll(line).toList()
        if (matches.isEmpty()) return null

        var packV: Float? = null
        var currentA: Float? = null
        var soc: Float? = null
        var rpm: Float? = null
        var speed: Float? = null
        var thrPct: Float? = null
        var thrV: Float? = null
        var tCtrl: Float? = null
        var tMot: Float? = null
        var hallOk: Boolean? = null
        var brake: Boolean? = null
        var faults: List<String>? = null

        for (m in matches) {
            val key = m.groupValues[1].uppercase()
            val valueStr = m.groupValues[2].trim()
            val num = parseFiniteFloat(valueStr)

            when (key) {
                "V", "VOLT", "VOLTAGE", "PACK_V", "VBAT" -> if (num != null) packV = num
                "I", "AMP", "AMPS", "CURRENT", "IBAT" -> if (num != null) currentA = num
                "SOC", "BAT", "BATT" -> if (num != null) soc = num.coerceIn(0f, 100f)
                "RPM", "ERPM", "MRPM" -> if (num != null) rpm = num.coerceAtLeast(0f)
                "SPD", "SPEED", "KMH" -> if (num != null) speed = num.coerceAtLeast(0f)
                "THR", "THROTTLE", "TPS" -> {
                    if (num != null) {
                        if (num <= 5.5f && key != "TPS") {
                            thrV = num
                            thrPct = ((num - 0.8f) / (4.2f - 0.8f) * 100f).coerceIn(0f, 100f)
                        } else {
                            thrPct = num.coerceIn(0f, 100f)
                        }
                    }
                }
                "THR_V", "THRV" -> {
                    if (num != null) {
                        thrV = num
                        thrPct = ((num - 0.8f) / (4.2f - 0.8f) * 100f).coerceIn(0f, 100f)
                    }
                }
                "TCTRL", "CTRL_T", "TEMP_CTRL", "MOS_T" -> if (num != null) tCtrl = num
                "TMOT", "MOT_T", "TEMP_MOT" -> if (num != null) tMot = num
                "HALL" -> {
                    hallOk = when (valueStr.uppercase()) {
                        "OK", "1", "TRUE", "GOOD", "NORMAL" -> true
                        "ERR", "FAIL", "FAULT", "0", "FALSE", "BAD" -> false
                        else -> null
                    }
                }
                "BRAKE", "BRK" -> {
                    brake = when (valueStr.uppercase()) {
                        "1", "ON", "TRUE", "ACTIVE" -> true
                        "0", "OFF", "FALSE" -> false
                        else -> null
                    }
                }
                "ERR", "DTC", "FAULT", "FAULTS" -> {
                    val upper = valueStr.uppercase()
                    faults = if (upper == "NONE" || upper == "0" || upper == "OK") {
                        emptyList()
                    } else {
                        upper.split(',', ';')
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                    }
                }
            }
        }

        val hasAny = packV != null || currentA != null || soc != null || rpm != null ||
            speed != null || thrPct != null || thrV != null || tCtrl != null ||
            tMot != null || hallOk != null || brake != null || faults != null

        if (!hasAny) return null
        return EbikeTelemetryUpdate(
            packVoltage = packV,
            currentAmp = currentA,
            socPct = soc,
            rpm = rpm,
            speedKmh = speed,
            throttlePct = thrPct,
            throttleVolt = thrV,
            controllerTempC = tCtrl,
            motorTempC = tMot,
            hallOk = hallOk,
            brakeActive = brake,
            faultCodes = faults
        )
    }
}
