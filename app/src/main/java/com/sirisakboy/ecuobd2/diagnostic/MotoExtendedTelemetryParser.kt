package com.sirisakboy.ecuobd2.diagnostic

/**
 * Parses extended Asian motorcycle ECU telemetry lines (e.g. Honda/Yamaha K-Line BT SPP bridge)
 * matching the classic Live_Dashboard parameters:
 *   RPM, RLIM, TPS, TPSV, INJ, BAT, FFR, FPUMP, IGN, MAP, MAPV, O2V,
 *   STAND, IATV, START, ECT, ECTV, IAT, RSTART, AFR, COEF, IACV, MIL
 */
data class MotoExtendedUpdate(
    val rpm: Float? = null,
    val limiterRpmMax: Float? = null,
    val throttlePct: Float? = null,
    val tpsVolt: Float? = null,
    val injectorMs: Float? = null,
    val batteryVolt: Float? = null,
    val fuelFlowRate: Float? = null,
    val fuelPumpOn: Boolean? = null,
    val ignitionDeg: Float? = null,
    val mapKpa: Float? = null,
    val mapVolt: Float? = null,
    val o2Volt: Float? = null,
    val sideStandDown: Boolean? = null,
    val iatVolt: Float? = null,
    val starterSwitchOn: Boolean? = null,
    val engineTempC: Float? = null,
    val ectVolt: Float? = null,
    val airTempC: Float? = null,
    val relayStarterOn: Boolean? = null,
    val afr: Float? = null,
    val coefficient: Float? = null,
    val iacvValue: Float? = null,
    val milOn: Boolean? = null
)

object MotoExtendedTelemetryParser {
    private val kvRegex = Regex("""([A-Za-z_][A-Za-z0-9_]*)\s*[:=]\s*([A-Za-z0-9.\-,]+)""")

    private fun parseFiniteFloat(raw: String): Float? = raw.toFloatOrNull()?.takeIf { it.isFinite() }

    fun parseLine(rawLine: String): MotoExtendedUpdate? {
        val line = rawLine.trim()
        if (line.isEmpty() || line.equals("READY", ignoreCase = true) || line.equals("OK", ignoreCase = true)) {
            return null
        }
        val matches = kvRegex.findAll(line).toList()
        if (matches.isEmpty()) return null

        var rpm: Float? = null
        var rlim: Float? = null
        var tps: Float? = null
        var tpsv: Float? = null
        var inj: Float? = null
        var bat: Float? = null
        var ffr: Float? = null
        var fpump: Boolean? = null
        var ign: Float? = null
        var map: Float? = null
        var mapv: Float? = null
        var o2v: Float? = null
        var stand: Boolean? = null
        var iatv: Float? = null
        var start: Boolean? = null
        var ect: Float? = null
        var ectv: Float? = null
        var iat: Float? = null
        var rstart: Boolean? = null
        var afr: Float? = null
        var coef: Float? = null
        var iacv: Float? = null
        var mil: Boolean? = null

        for (m in matches) {
            val k = m.groupValues[1].uppercase()
            val vStr = m.groupValues[2].trim()
            val num = parseFiniteFloat(vStr)
            val flag = parseFlag(vStr)

            when (k) {
                "RPM" -> if (num != null) rpm = num.coerceAtLeast(0f)
                "RLIM", "LIMITER", "RPM_MAX", "LIMITER_RPM" -> if (num != null) rlim = num.coerceAtLeast(0f)
                "TPS", "THR" -> if (num != null) tps = num.coerceIn(0f, 100f)
                "TPSV", "TPS_V", "TPS_VOLT" -> if (num != null) tpsv = num
                "INJ", "INJECTOR", "INJ_MS", "PW" -> if (num != null) inj = num.coerceAtLeast(0f)
                "BAT", "BATERAI", "BATT", "VBAT", "VOLT" -> if (num != null) bat = num
                "FFR", "FUEL_FLOW", "FLOW" -> if (num != null) ffr = num.coerceAtLeast(0f)
                "FPUMP", "FUEL_PUMP", "PUMP" -> if (flag != null) fpump = flag
                "IGN", "IGNITION", "ADV", "TIMING" -> if (num != null) ign = num
                "MAP" -> if (num != null) map = num.coerceAtLeast(0f)
                "MAPV", "MAP_V", "MAP_VOLT" -> if (num != null) mapv = num
                "O2", "O2V", "O2_V", "O2_VOLT" -> if (num != null) o2v = num
                "STAND", "SWITCH_STAND", "SIDESTAND" -> if (flag != null) stand = flag
                "IATV", "IAT_V", "IAT_VOLT" -> if (num != null) iatv = num
                "START", "STARTER", "SW_START" -> if (flag != null) start = flag
                "ECT", "EOT", "SUHU", "SUHU_MESIN", "TEMP", "COOLANT" -> if (num != null) ect = num
                "ECTV", "EOTV", "ECT_V", "EOT_V", "ECT_VOLT" -> if (num != null) ectv = num
                "IAT", "IAT_TEMP", "AIR_TEMP" -> if (num != null) iat = num
                "RSTART", "RELAY_STARTER", "STARTER_RELAY" -> if (flag != null) rstart = flag
                "AFR" -> if (num != null) afr = num
                "COEF", "COEFFICIENT", "FUEL_COEF" -> if (num != null) coef = num
                "IACV", "ISC", "IDLE_VALVE" -> if (num != null) iacv = num
                "MIL", "CHECK_ENG", "CEL" -> if (flag != null) mil = flag
            }
        }

        val hasAny = listOf<Any?>(
            rpm, rlim, tps, tpsv, inj, bat, ffr, fpump, ign, map, mapv, o2v,
            stand, iatv, start, ect, ectv, iat, rstart, afr, coef, iacv, mil
        ).any { it != null }

        if (!hasAny) return null
        return MotoExtendedUpdate(
            rpm = rpm,
            limiterRpmMax = rlim,
            throttlePct = tps,
            tpsVolt = tpsv,
            injectorMs = inj,
            batteryVolt = bat,
            fuelFlowRate = ffr,
            fuelPumpOn = fpump,
            ignitionDeg = ign,
            mapKpa = map,
            mapVolt = mapv,
            o2Volt = o2v,
            sideStandDown = stand,
            iatVolt = iatv,
            starterSwitchOn = start,
            engineTempC = ect,
            ectVolt = ectv,
            airTempC = iat,
            relayStarterOn = rstart,
            afr = afr,
            coefficient = coef,
            iacvValue = iacv,
            milOn = mil
        )
    }

    private fun parseFlag(raw: String): Boolean? = when (raw.uppercase()) {
        "1", "ON", "TRUE", "ACTIVE", "DOWN", "HIGH", "YES" -> true
        "0", "OFF", "FALSE", "INACTIVE", "UP", "LOW", "NO" -> false
        else -> null
    }
}
