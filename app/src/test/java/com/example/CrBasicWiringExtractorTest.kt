package com.example

import com.example.crbasic.domain.CrBasicParser
import com.example.crbasic.domain.CrBasicSamples
import com.example.crbasic.domain.CrBasicWiringExtractor
import com.example.crbasic.model.PortBank
import com.example.crbasic.model.SignalRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CrBasicWiringExtractorTest {

  @Test
  fun `extracts full sensor and port map from CR1X sample`() {
    val sample = CrBasicSamples.all.first { it.id == "sample_cr1x_met" }
    val doc = CrBasicParser.parseDocument(sample.fileName, sample.content, isSample = true)
    val wiring = CrBasicWiringExtractor.extract(doc)

    val portLabels = wiring.ports.map { it.label }.toSet()
    assertTrue(portLabels.contains("SE1"))
    assertTrue(portLabels.contains("VX1"))
    assertTrue(portLabels.contains("Diff2"))
    assertTrue(portLabels.contains("P1"))
    assertTrue(portLabels.contains("P2"))
    assertTrue(portLabels.contains("SE5"))
    assertTrue(portLabels.contains("C1"))
    assertTrue(portLabels.contains("SW12_2"))
    assertTrue(portLabels.contains("ComC5"))

    val airTemp = wiring.sensors.firstOrNull { it.name == "AirTemp_C" }
    assertNotNull(airTemp)
    assertEquals("Therm107", airTemp!!.instruction)
    assertEquals("DegC", airTemp.units)
    assertEquals(2, airTemp.connections.size)
    assertTrue(airTemp.connections.any { it.role == SignalRole.SIGNAL && it.portId == "SE_1" })
    assertTrue(airTemp.connections.any { it.role == SignalRole.EXCITATION && it.portId == "VX_1" })

    val sdi = wiring.sensors.firstOrNull { it.instruction == "SDI12Recorder" }
    assertNotNull(sdi)
    assertTrue(sdi!!.aliases.contains("HygroTemp_C"))
    assertTrue(sdi.aliases.contains("RelHumidity"))
  }

  @Test
  fun `extracts CR6 universal terminal channels`() {
    val sample = CrBasicSamples.all.first { it.id == "sample_cr6_hydro" }
    val doc = CrBasicParser.parseDocument(sample.fileName, sample.content, isSample = true)
    val wiring = CrBasicWiringExtractor.extract(doc)

    val universalPorts = wiring.ports.filter { it.bank == PortBank.UNIVERSAL }.map { it.label }
    assertTrue(universalPorts.containsAll(listOf("U1", "U3", "U5", "U11")))
    assertTrue(wiring.ports.any { it.label == "ComU7" })
  }

  @Test
  fun `resolves Const port identifiers and multiline continuations`() {
    val script = """
      Const SOIL_SE = SE7
      Const SOIL_EN = C3
      Public SoilVWC : Units SoilVWC = pct
      BeginProg
        Scan (1, Min, 0, 0)
          CS616 (SoilVWC, 1, SOIL_SE, _
            SOIL_EN, 1, 1.0, 0.0)
        NextScan
      EndProg
    """.trimIndent()

    val doc = CrBasicParser.parseDocument("Soil.CR1X", script)
    val wiring = CrBasicWiringExtractor.extract(doc)

    assertEquals(1, wiring.sensors.size)
    val sensor = wiring.sensors.first()
    assertEquals("SoilVWC", sensor.name)
    assertTrue(wiring.ports.any { it.label == "SE7" })
    assertTrue(wiring.ports.any { it.label == "C3" })

    val checklist = CrBasicWiringExtractor.formatAsChecklist("Soil.CR1X", wiring)
    assertTrue(checklist.contains("SE7"))
    assertTrue(checklist.contains("C3"))
  }

  @Test
  fun `keeps bare numeric SE channel 8 and Diff channel 8 as distinct ports`() {
    val script = """
      Public SensorSE8, SensorDiff8, RainPulse, Temp107
      BeginProg
        Scan (5, Sec, 0, 0)
          VoltSe (SensorSE8, 1, mV2500, 8, True, 0, 60, 1.0, 0.0)
          VoltDiff (SensorDiff8, 1, mV200, 8, True, 0, 60, 1.0, 0.0)
          PulseCount (RainPulse, 1, 1, 2, 0, 0.254, 0.0)
          Therm107 (Temp107, 1, 1, 1, 0, 60, 1.0, 0.0)
        NextScan
      EndProg
    """.trimIndent()

    val doc = CrBasicParser.parseDocument("BarePorts.CR1", script)
    val wiring = CrBasicWiringExtractor.extract(doc)

    val se8 = wiring.ports.firstOrNull { it.id == "SE_8" }
    val diff8 = wiring.ports.firstOrNull { it.id == "DIFF_8" }
    assertNotNull("Expected SE8 port", se8)
    assertNotNull("Expected Diff8 port", diff8)
    assertEquals("SE8", se8!!.label)
    assertEquals(PortBank.ANALOG_SE, se8.bank)
    assertEquals("Diff8", diff8!!.label)
    assertEquals(PortBank.ANALOG_DIFF, diff8.bank)

    val sensorSe8 = wiring.sensors.first { it.name == "SensorSE8" }
    val sensorDiff8 = wiring.sensors.first { it.name == "SensorDiff8" }
    assertEquals("SE_8", sensorSe8.connections.single().portId)
    assertEquals("DIFF_8", sensorDiff8.connections.single().portId)

    // Bare "1" across PulseCount, Therm107 SE, and Therm107 VX must map to P1, SE1, and VX1
    assertTrue(wiring.ports.any { it.id == "P_1" && it.label == "P1" && it.bank == PortBank.PULSE })
    assertTrue(wiring.ports.any { it.id == "SE_1" && it.label == "SE1" && it.bank == PortBank.ANALOG_SE })
    assertTrue(wiring.ports.any { it.id == "VX_1" && it.label == "VX1" && it.bank == PortBank.EXCITATION })
  }
}
