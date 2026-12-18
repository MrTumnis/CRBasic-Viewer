package com.example

import com.example.crbasic.domain.CrBasicParser
import com.example.crbasic.domain.CrBasicSamples
import com.example.crbasic.model.FoldBlockType
import com.example.crbasic.model.LoggerType
import com.example.crbasic.model.OutlineKind
import com.example.crbasic.model.TokenType
import com.example.crbasic.ui.CrBasicViewerViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CrBasicParserTest {

  @Test
  fun `detects logger types from file extension`() {
    assertEquals(LoggerType.CR1X, LoggerType.fromFileName("Station.CR1X"))
    assertEquals(LoggerType.CR6, LoggerType.fromFileName("Hydro.cr6"))
    assertEquals(LoggerType.CRB, LoggerType.fromFileName("Universal.CRB"))
    assertEquals(LoggerType.DLD, LoggerType.fromFileName("Legacy.DLD"))
  }

  @Test
  fun `parses bundled CR1X sample blocks, outline, and folding cleanly`() {
    val sample = CrBasicSamples.all.first { it.id == "sample_cr1x_met" }
    val doc = CrBasicParser.parseDocument(sample.fileName, sample.content, isSample = true)

    assertEquals(LoggerType.CR1X, doc.loggerType)
    assertTrue("Expected multiple fold regions", doc.foldRegions.size >= 8)

    val outlineKinds = doc.outlineItems.map { it.kind }
    assertTrue(outlineKinds.contains(OutlineKind.DATA_TABLE))
    assertTrue(outlineKinds.contains(OutlineKind.FUNCTION))
    assertTrue(outlineKinds.contains(OutlineKind.SUB))
    assertTrue(outlineKinds.contains(OutlineKind.SCAN))
    assertTrue(outlineKinds.contains(OutlineKind.SLOW_SEQUENCE))

    // Verify 3 block If statements fold while single-line If does not create a fold region
    val ifFolds = doc.foldRegions.filter { it.blockType == FoldBlockType.IF }
    assertEquals(3, ifFolds.size)
  }

  @Test
  fun `collapsing a fold region hides inner lines`() {
    val sample = CrBasicSamples.all.first { it.id == "sample_cr1x_met" }
    val doc = CrBasicParser.parseDocument(sample.fileName, sample.content, isSample = true)

    val dataTableFold = doc.foldRegions.first { it.blockType == FoldBlockType.DATA_TABLE }
    val visibleAll = CrBasicViewerViewModel.computeVisibleLines(doc, emptySet())
    val visibleCollapsed = CrBasicViewerViewModel.computeVisibleLines(doc, setOf(dataTableFold.startLine))

    assertEquals(doc.lines.size, visibleAll.size)
    assertEquals(doc.lines.size - dataTableFold.hiddenLineCount, visibleCollapsed.size)
    assertTrue(visibleCollapsed.contains(dataTableFold.startLine))
    assertTrue(visibleCollapsed.contains(dataTableFold.endLine + 1))
  }

  @Test
  fun `inspects built-in instruction and pairs multiline arguments`() {
    val script = """
      Public AirTemp, BattV
      BeginProg
        Scan (5, Sec, 3, 0)
          VoltSe (AirTemp, 1, mV2500, _
            SE1, True, 0, _60Hz, 1.0, 0.0)
        NextScan
      EndProg
    """.trimIndent()

    val doc = CrBasicParser.parseDocument("Test.CR1X", script)
    val voltLine = doc.lines.indexOfFirst { it.contains("VoltSe") }
    assertTrue(voltLine >= 0)

    val voltToken = doc.lineTokens[voltLine].firstOrNull {
      it.type == TokenType.INSTRUCTION && it.symbolKey.equals("VoltSe", ignoreCase = true)
    }
    assertNotNull("VoltSe token should be recognized", voltToken)

    val inspected = CrBasicParser.inspectSymbolAt(doc, voltLine, voltToken!!)
    assertNotNull(inspected)
    assertEquals("VoltSe", inspected!!.builtInDef?.name)
    assertEquals(9, inspected.matchedArguments.size)
    assertEquals("AirTemp", inspected.matchedArguments[0].passedValue)
    assertEquals("mV2500", inspected.matchedArguments[2].passedValue)
    assertEquals("SE1", inspected.matchedArguments[3].passedValue)
    assertEquals("_60Hz", inspected.matchedArguments[6].passedValue)
  }

  @Test
  fun `inspects user-defined function call and extracts argument values`() {
    val sample = CrBasicSamples.all.first { it.id == "sample_cr1x_met" }
    val doc = CrBasicParser.parseDocument(sample.fileName, sample.content, isSample = true)

    val callLine = doc.lines.indexOfFirst { it.contains("= CalcSatVaporPress(") }
    assertTrue(callLine >= 0)
    val token = doc.lineTokens[callLine].first { it.type == TokenType.USER_ROUTINE }
    val inspected = CrBasicParser.inspectSymbolAt(doc, callLine, token)

    assertNotNull(inspected)
    assertNotNull(inspected!!.userRoutineDef)
    assertEquals("CalcSatVaporPress", inspected.symbolName)
    assertEquals("HygroTemp_C", inspected.matchedArguments[0].passedValue)
  }
}
