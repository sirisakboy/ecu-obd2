package com.sirisakboy.ecuobd2

import com.sirisakboy.ecuobd2.diagnostic.EbikeSerialParser
import com.sirisakboy.ecuobd2.diagnostic.EbikeSensorSnapshot
import com.sirisakboy.ecuobd2.diagnostic.MotoExtendedTelemetryParser
import com.sirisakboy.ecuobd2.diagnostic.MotoSensorSnapshot
import com.sirisakboy.ecuobd2.diagnostic.SensorHealth
import com.sirisakboy.ecuobd2.diagnostic.SensorHealthEngine
import com.sirisakboy.ecuobd2.diagnostic.ThaiDtcDictionary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticEngineTest {

    @Test
    fun testEbikeSerialParserKvLine() {
        val parsed = EbikeSerialParser.parseLine("V=60.4 I=12.5 SOC=82 RPM=640 SPD=42.5 THR=2.5 HALL=OK BRAKE=0 ERR=E01,E04")
        assertNotNull(parsed)
        assertEquals(60.4f, parsed!!.packVoltage!!, 0.01f)
        assertEquals(12.5f, parsed.currentAmp!!, 0.01f)
        assertEquals(82f, parsed.socPct!!, 0.01f)
        assertEquals(640f, parsed.rpm!!, 0.01f)
        assertEquals(42.5f, parsed.speedKmh!!, 0.01f)
        assertEquals(2.5f, parsed.throttleVolt!!, 0.01f)
        assertEquals(true, parsed.hallOk)
        assertEquals(false, parsed.brakeActive)
        assertEquals(listOf("E01", "E04"), parsed.faultCodes)
    }

    @Test
    fun testMotoExtendedTelemetryParserAll23Fields() {
        val line = "RPM=1450 RLIM=9500 TPS=0.0 TPSV=0.49 INJ=2.15 BAT=13.8 FFR=0.42 FPUMP=1 " +
            "IGN=12.5 MAP=38 MAPV=1.22 O2V=0.45 STAND=0 IATV=2.30 START=0 ECT=79 ECTV=0.91 " +
            "IAT=31 RSTART=0 AFR=14.6 COEF=1.02 IACV=38 MIL=0"
        val p = MotoExtendedTelemetryParser.parseLine(line)
        assertNotNull(p)
        assertEquals(1450f, p!!.rpm!!, 0.01f)
        assertEquals(9500f, p.limiterRpmMax!!, 0.01f)
        assertEquals(0.49f, p.tpsVolt!!, 0.01f)
        assertEquals(2.15f, p.injectorMs!!, 0.01f)
        assertEquals(true, p.fuelPumpOn)
        assertEquals(false, p.sideStandDown)
        assertEquals(false, p.starterSwitchOn)
        assertEquals(false, p.relayStarterOn)
        assertEquals(14.6f, p.afr!!, 0.01f)
        assertEquals(1.02f, p.coefficient!!, 0.01f)
        assertEquals(38f, p.iacvValue!!, 0.01f)
        assertEquals(false, p.milOn)
    }

    @Test
    fun testMotoSensorHealthHasAll23ItemsAndWaitingWhenDisconnected() {
        val reports = SensorHealthEngine.evaluateMotoSensors(
            MotoSensorSnapshot(isConnected = false, hasReceivedData = false, engineRunning = false)
        )
        assertEquals(23, reports.size)
        assertTrue(reports.all { it.status == SensorHealth.WAITING })
    }

    @Test
    fun testMotoSensorHealthDetectsVoltageAndSwitchFaults() {
        val reports = SensorHealthEngine.evaluateMotoSensors(
            MotoSensorSnapshot(
                isConnected = true,
                hasReceivedData = true,
                engineRunning = true,
                rpm = 1500f,
                limiterRpmMax = 9500f,
                throttlePct = 15f,
                tpsVolt = 0.05f, // shorted/open fault
                engineTempC = -40f, // open circuit fault
                airTempC = 32f,
                mapKpa = 38f,
                o2Volts = 0.45f,
                voltage = 12.6f, // degraded charging while running
                trimStPct = 14f, // degraded lean trim
                sideStandDown = true, // degraded safety cutoff
                fuelPumpOn = false, // fault while engine running
                milOn = true, // fault
                o2Samples = listOf(0.45f, 0.46f, 0.45f, 0.46f, 0.45f, 0.45f),
                tpsSamples = listOf(15f, 15f, 15f, 15f)
            )
        )
        assertEquals(SensorHealth.FAULT, reports.first { it.id == "tps_v" }.status)
        assertEquals(SensorHealth.FAULT, reports.first { it.id == "ect" }.status)
        assertEquals(SensorHealth.FAULT, reports.first { it.id == "fpump" }.status)
        assertEquals(SensorHealth.FAULT, reports.first { it.id == "mil" }.status)
        assertEquals(SensorHealth.DEGRADED, reports.first { it.id == "volt" }.status)
        assertEquals(SensorHealth.DEGRADED, reports.first { it.id == "stand" }.status)
        assertEquals(SensorHealth.DEGRADED, reports.first { it.id == "coef" }.status)
    }

    @Test
    fun testEbikeSensorHealthDetectsHallFault() {
        val reports = SensorHealthEngine.evaluateEbikeSensors(
            EbikeSensorSnapshot(
                isConnected = true,
                hasReceivedData = true,
                nominalVoltage = 60f,
                packVoltage = 60.5f,
                currentAmp = 5.2f,
                socPct = 78f,
                throttlePct = 20f,
                throttleVolt = 1.5f,
                motorTempC = 42f,
                controllerTempC = 36f,
                rpm = 300f,
                hallOk = false,
                brakeActive = false,
                voltageSamples = listOf(60.5f, 60.4f, 60.5f, 60.3f)
            )
        )
        assertEquals(SensorHealth.FAULT, reports.first { it.id == "hall" }.status)
    }

    @Test
    fun testThaiDtcDictionaryLookup() {
        val e01 = ThaiDtcDictionary.lookup("e01")
        assertEquals("E01", e01.code)
        assertTrue(e01.checkFirstTh.isNotEmpty())
        assertTrue(e01.checkFirstEn.isNotEmpty())
        assertTrue(e01.saveCostTip(com.sirisakboy.ecuobd2.diagnostic.AppLanguage.TH).isNotEmpty())
        assertTrue(e01.saveCostTip(com.sirisakboy.ecuobd2.diagnostic.AppLanguage.EN).isNotEmpty())
        val fallback = ThaiDtcDictionary.lookup("P0420")
        assertEquals("P0420", fallback.code)
        assertTrue(fallback.saveCostTipTh.isNotEmpty())
        assertTrue(fallback.saveCostTipEn.isNotEmpty())
    }

    @Test
    fun testBilingualSensorReportsAndLanguageToggle() {
        assertEquals(
            com.sirisakboy.ecuobd2.diagnostic.AppLanguage.EN,
            com.sirisakboy.ecuobd2.diagnostic.AppLanguage.TH.toggle()
        )
        assertEquals(
            com.sirisakboy.ecuobd2.diagnostic.AppLanguage.TH,
            com.sirisakboy.ecuobd2.diagnostic.AppLanguage.EN.toggle()
        )
        val reports = SensorHealthEngine.evaluateMotoSensors(
            MotoSensorSnapshot(isConnected = true, hasReceivedData = true, engineRunning = true, rpm = 1400f)
        )
        val rpm = reports.first { it.id == "rpm" }
        assertTrue(rpm.name(com.sirisakboy.ecuobd2.diagnostic.AppLanguage.TH).isNotBlank())
        assertTrue(rpm.name(com.sirisakboy.ecuobd2.diagnostic.AppLanguage.EN).isNotBlank())
        assertTrue(rpm.checkNoDisassembly(com.sirisakboy.ecuobd2.diagnostic.AppLanguage.EN).isNotBlank())
        assertTrue(rpm.saveCostTip(com.sirisakboy.ecuobd2.diagnostic.AppLanguage.EN).isNotBlank())
    }

    @Test
    fun testEbikeParserSemicolonErrorsAndRejectsNonFinite() {
        val parsed = EbikeSerialParser.parseLine("V=NaN I=Infinity SOC=80 ERR=E01;E04 BRAKE=0")
        assertNotNull(parsed)
        assertEquals(null, parsed!!.packVoltage)
        assertEquals(null, parsed.currentAmp)
        assertEquals(80f, parsed.socPct!!, 0.01f)
        assertEquals(listOf("E01", "E04"), parsed.faultCodes)
        assertEquals(false, parsed.brakeActive)

        val splitNextKey = EbikeSerialParser.parseLine("ERR=E01;V=60.5")
        assertNotNull(splitNextKey)
        assertEquals(listOf("E01"), splitNextKey!!.faultCodes)
        assertEquals(60.5f, splitNextKey.packVoltage!!, 0.01f)
    }

    @Test
    fun testMotoParserRejectsNonFiniteFloats() {
        val parsed = MotoExtendedTelemetryParser.parseLine("RPM=NaN TPS=-Infinity BAT=13.2")
        assertNotNull(parsed)
        assertEquals(null, parsed!!.rpm)
        assertEquals(null, parsed.throttlePct)
        assertEquals(13.2f, parsed.batteryVolt!!, 0.01f)
    }

    @Test
    fun testSensorHealthHandlesNaNAndThrottleSweepGracefully() {
        val reports = SensorHealthEngine.evaluateMotoSensors(
            MotoSensorSnapshot(
                isConnected = true,
                hasReceivedData = true,
                engineRunning = false,
                rpm = Float.NaN,
                throttlePct = 100f
            )
        )
        assertEquals(SensorHealth.WAITING, reports.first { it.id == "rpm" }.status)
        assertEquals(SensorHealth.DEGRADED, reports.first { it.id == "tps" }.status)
    }
}
