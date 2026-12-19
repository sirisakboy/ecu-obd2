package com.sirisakboy.ecuobd2

import com.sirisakboy.ecuobd2.diagnostic.EbikeSerialParser
import com.sirisakboy.ecuobd2.diagnostic.EbikeSensorSnapshot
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
    fun testMotoSensorHealthWaitingWhenDisconnected() {
        val reports = SensorHealthEngine.evaluateMotoSensors(
            MotoSensorSnapshot(
                isConnected = false,
                hasReceivedData = false,
                engineRunning = false,
                rpm = 0f,
                throttlePct = 0f,
                coolantC = 0f,
                airTempC = 0f,
                mapKpa = 0f,
                o2Volts = 0f,
                voltage = 0f,
                trimStPct = 0f,
                trimLtPct = 0f,
                o2Samples = emptyList(),
                tpsSamples = emptyList()
            )
        )
        assertTrue(reports.isNotEmpty())
        assertTrue(reports.all { it.status == SensorHealth.WAITING })
    }

    @Test
    fun testMotoSensorHealthDetectsFaultAndDegraded() {
        val reports = SensorHealthEngine.evaluateMotoSensors(
            MotoSensorSnapshot(
                isConnected = true,
                hasReceivedData = true,
                engineRunning = true,
                rpm = 1500f,
                throttlePct = 15f,
                coolantC = -40f, // open circuit fault
                airTempC = 32f,
                mapKpa = 38f,
                o2Volts = 0.45f,
                voltage = 12.6f, // low charging while running -> degraded
                trimStPct = 14f, // degraded lean trim
                trimLtPct = 3f,
                o2Samples = listOf(0.45f, 0.46f, 0.45f, 0.46f, 0.45f, 0.45f),
                tpsSamples = listOf(15f, 15f, 15f, 15f)
            )
        )
        val ect = reports.first { it.id == "ect" }
        val bat = reports.first { it.id == "volt" }
        val trim = reports.first { it.id == "trim" }
        assertEquals(SensorHealth.FAULT, ect.status)
        assertEquals(SensorHealth.DEGRADED, bat.status)
        assertEquals(SensorHealth.DEGRADED, trim.status)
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
        val hall = reports.first { it.id == "hall" }
        assertEquals(SensorHealth.FAULT, hall.status)
    }

    @Test
    fun testThaiDtcDictionaryLookup() {
        val e01 = ThaiDtcDictionary.lookup("e01")
        assertEquals("E01", e01.code)
        assertTrue(e01.checkFirstTh.isNotEmpty())
        val fallback = ThaiDtcDictionary.lookup("P0420")
        assertEquals("P0420", fallback.code)
        assertTrue(fallback.saveCostTipTh.isNotEmpty())
    }
}
