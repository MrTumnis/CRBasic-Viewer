package com.example.crbasic.domain

import com.example.crbasic.model.CrDocument
import com.example.crbasic.model.LoggerType
import com.example.crbasic.model.PortBank
import com.example.crbasic.model.PortNode
import com.example.crbasic.model.SensorNode
import com.example.crbasic.model.SignalRole
import com.example.crbasic.model.WiringConnection
import com.example.crbasic.model.WiringMap

object CrBasicWiringExtractor {

  private data class ParsedStatement(
    val lineIndex: Int,
    val text: String
  )

  private enum class ExpectedPortKind {
    SINGLE_ENDED,
    DIFFERENTIAL,
    EXCITATION_V,
    EXCITATION_I,
    PULSE,
    CONTROL_SDI12,
    COMMS,
    POWER_SW12
  }

  private data class PortSpec(
    val rawPort: String,
    val role: SignalRole,
    val expectedKind: ExpectedPortKind,
    val detail: String,
    val reps: Int = 1
  )

  fun extract(document: CrDocument): WiringMap {
    val constants = extractConstants(document.lines)
    val unitsMap = extractUnits(document.lines)
    val aliasMap = extractAliases(document.lines)
    val statements = collectLogicalStatements(document.lines)

    val sensors = mutableListOf<SensorNode>()
    val portNodesById = linkedMapOf<String, PortNode>()
    val allConnections = mutableListOf<WiringConnection>()

    var sensorSeq = 0
    for (stmt in statements) {
      val clean = stmt.text.trim()
      if (clean.isEmpty()) continue

      val callMatch = CALL_REGEX.find(clean) ?: continue
      val instrName = callMatch.groupValues[1]
      val args = splitTopLevelArgs(callMatch.groupValues[2])

      val extraction = extractFromInstruction(
        instrName = instrName,
        args = args,
        constants = constants
      ) ?: continue

      if (extraction.ports.isEmpty()) continue

      sensorSeq++
      val sensorId = "sensor_${stmt.lineIndex}_$sensorSeq"
      val baseVarName = normalizeVarName(extraction.targetName)
      val aliases = aliasMap[baseVarName.lowercase()].orEmpty()
      val unit = unitsMap[baseVarName.lowercase()]
        ?: aliases.firstNotNullOfOrNull { unitsMap[it.lowercase()] }

      val sensorConnections = mutableListOf<WiringConnection>()
      extraction.ports.forEachIndexed { idx, portSpec ->
        val resolvedRaw = resolveConstant(portSpec.rawPort, constants)
        val normalized = normalizePort(
          raw = resolvedRaw,
          role = portSpec.role,
          expectedKind = portSpec.expectedKind,
          loggerType = document.loggerType
        )
        val portId = normalized.id
        portNodesById.putIfAbsent(portId, normalized)

        val repSuffix = if (portSpec.reps > 1) " (${portSpec.reps} ch)" else ""
        val conn = WiringConnection(
          id = "${sensorId}_$idx",
          sensorId = sensorId,
          portId = portId,
          role = portSpec.role,
          detail = "${portSpec.detail}$repSuffix"
        )
        sensorConnections.add(conn)
        allConnections.add(conn)
      }

      sensors.add(
        SensorNode(
          id = sensorId,
          name = extraction.displayLabel,
          instruction = extraction.canonicalInstruction,
          lineIndex = stmt.lineIndex,
          units = unit,
          aliases = aliases,
          summary = extraction.extraNote,
          connections = sensorConnections
        )
      )
    }

    val sortedPorts = portNodesById.values.sortedWith(
      compareBy<PortNode> { it.bank.ordinal }.thenBy { it.sortOrder }.thenBy { it.label }
    )

    return WiringMap(
      loggerType = document.loggerType,
      sensors = sensors,
      ports = sortedPorts,
      connections = allConnections
    )
  }

  fun formatAsChecklist(title: String, wiringMap: WiringMap): String {
    if (wiringMap.sensors.isEmpty()) return "$title: No wired sensor/port instructions found."
    val sb = StringBuilder()
    sb.appendLine("CRBasic Wiring Map — $title (${wiringMap.loggerType.fullName})")
    sb.appendLine("=".repeat(56))
    for (sensor in wiringMap.sensors) {
      val unitTag = sensor.units?.let { " [$it]" }.orEmpty()
      sb.appendLine("• ${sensor.name}$unitTag (${sensor.instruction}, Line ${sensor.lineIndex + 1})")
      if (sensor.aliases.isNotEmpty()) {
        sb.appendLine("  Aliases: ${sensor.aliases.joinToString(", ")}")
      }
      for (conn in sensor.connections) {
        val port = wiringMap.ports.firstOrNull { it.id == conn.portId }
        sb.appendLine("  - ${conn.role.label}: ${port?.label ?: conn.portId} (${conn.detail})")
      }
    }
    return sb.toString().trimEnd()
  }

  private data class InstructionWiringResult(
    val canonicalInstruction: String,
    val targetName: String,
    val displayLabel: String,
    val extraNote: String,
    val ports: List<PortSpec>
  )

  private fun extractFromInstruction(
    instrName: String,
    args: List<String>,
    constants: Map<String, String>
  ): InstructionWiringResult? {
    val lower = instrName.lowercase()
    fun arg(i: Int): String? = args.getOrNull(i)?.trim()?.takeIf { it.isNotEmpty() }
    fun reps(i: Int): Int = resolveConstant(arg(i).orEmpty(), constants).toIntOrNull()?.coerceAtLeast(1) ?: 1

    return when (lower) {
      "voltse" -> {
        val dest = arg(0) ?: return null
        val r = reps(1)
        val range = arg(2) ?: ""
        val se = arg(3) ?: return null
        InstructionWiringResult(
          canonicalInstruction = "VoltSe",
          targetName = dest,
          displayLabel = cleanDisplayVar(dest),
          extraNote = if (range.isNotEmpty()) "Range: $range" else "Single-ended voltage",
          ports = listOf(PortSpec(se, SignalRole.SIGNAL, ExpectedPortKind.SINGLE_ENDED, "Signal (+ / ⏚)", r))
        )
      }
      "voltdiff" -> {
        val dest = arg(0) ?: return null
        val r = reps(1)
        val range = arg(2) ?: ""
        val diff = arg(3) ?: return null
        InstructionWiringResult(
          canonicalInstruction = "VoltDiff",
          targetName = dest,
          displayLabel = cleanDisplayVar(dest),
          extraNote = if (range.isNotEmpty()) "Range: $range" else "Differential voltage",
          ports = listOf(PortSpec(diff, SignalRole.SIGNAL, ExpectedPortKind.DIFFERENTIAL, "Differential H/L", r))
        )
      }
      "therm107", "therm109" -> {
        val dest = arg(0) ?: return null
        val r = reps(1)
        val se = arg(2) ?: return null
        val vx = arg(3)
        val canonical = if (lower == "therm107") "Therm107" else "Therm109"
        val ports = buildList {
          add(PortSpec(se, SignalRole.SIGNAL, ExpectedPortKind.SINGLE_ENDED, "Signal (Red/Clear)", r))
          if (vx != null) add(PortSpec(vx, SignalRole.EXCITATION, ExpectedPortKind.EXCITATION_V, "Switched Excitation", 1))
        }
        InstructionWiringResult(
          canonicalInstruction = canonical,
          targetName = dest,
          displayLabel = cleanDisplayVar(dest),
          extraNote = "Thermistor probe",
          ports = ports
        )
      }
      "tcse" -> {
        val dest = arg(0) ?: return null
        val r = reps(1)
        val se = arg(3) ?: return null
        val tcType = arg(4) ?: "Thermocouple"
        InstructionWiringResult(
          canonicalInstruction = "TCSe",
          targetName = dest,
          displayLabel = cleanDisplayVar(dest),
          extraNote = tcType,
          ports = listOf(PortSpec(se, SignalRole.SIGNAL, ExpectedPortKind.SINGLE_ENDED, "Thermocouple SE", r))
        )
      }
      "tcdiff" -> {
        val dest = arg(0) ?: return null
        val r = reps(1)
        val diff = arg(3) ?: return null
        val tcType = arg(4) ?: "Thermocouple"
        InstructionWiringResult(
          canonicalInstruction = "TCDiff",
          targetName = dest,
          displayLabel = cleanDisplayVar(dest),
          extraNote = tcType,
          ports = listOf(PortSpec(diff, SignalRole.SIGNAL, ExpectedPortKind.DIFFERENTIAL, "Thermocouple H/L", r))
        )
      }
      "brhalf" -> {
        val dest = arg(0) ?: return null
        val r = reps(1)
        val se = arg(3) ?: return null
        val vx = arg(4)
        val ports = buildList {
          add(PortSpec(se, SignalRole.SIGNAL, ExpectedPortKind.SINGLE_ENDED, "Bridge Sense SE", r))
          if (vx != null) add(PortSpec(vx, SignalRole.EXCITATION, ExpectedPortKind.EXCITATION_V, "Bridge Excitation", 1))
        }
        InstructionWiringResult(
          canonicalInstruction = "BrHalf",
          targetName = dest,
          displayLabel = cleanDisplayVar(dest),
          extraNote = "Half-bridge ratio",
          ports = ports
        )
      }
      "brfull", "resistance" -> {
        val dest = arg(0) ?: return null
        val r = reps(1)
        val diff = arg(3) ?: return null
        val ex = arg(4)
        val isRes = lower == "resistance"
        val ports = buildList {
          add(PortSpec(diff, SignalRole.SIGNAL, ExpectedPortKind.DIFFERENTIAL, "Differential H/L", r))
          if (ex != null) {
            add(
              PortSpec(
                ex,
                SignalRole.EXCITATION,
                if (isRes) ExpectedPortKind.EXCITATION_I else ExpectedPortKind.EXCITATION_V,
                if (isRes) "Current Excitation" else "Bridge Excitation",
                1
              )
            )
          }
        }
        InstructionWiringResult(
          canonicalInstruction = if (isRes) "Resistance" else "BrFull",
          targetName = dest,
          displayLabel = cleanDisplayVar(dest),
          extraNote = if (isRes) "4-wire RTD / Resistance" else "Full Wheatstone bridge",
          ports = ports
        )
      }
      "pulsecount" -> {
        val dest = arg(0) ?: return null
        val r = reps(1)
        val pChan = arg(2) ?: return null
        InstructionWiringResult(
          canonicalInstruction = "PulseCount",
          targetName = dest,
          displayLabel = cleanDisplayVar(dest),
          extraNote = "Pulse / switch / freq",
          ports = listOf(PortSpec(pChan, SignalRole.PULSE, ExpectedPortKind.PULSE, "Pulse Input", r))
        )
      }
      "sdi12recorder" -> {
        val dest = arg(0) ?: return null
        val sdiPort = arg(1) ?: return null
        val sdiAddr = arg(2)?.trim('"') ?: "0"
        val sdiCmd = arg(3)?.trim('"') ?: "M!"
        InstructionWiringResult(
          canonicalInstruction = "SDI12Recorder",
          targetName = dest,
          displayLabel = cleanDisplayVar(dest),
          extraNote = "SDI-12 Addr \"$sdiAddr\" • $sdiCmd",
          ports = listOf(PortSpec(sdiPort, SignalRole.SDI12_BUS, ExpectedPortKind.CONTROL_SDI12, "SDI-12 Data (Addr \"$sdiAddr\")", 1))
        )
      }
      "cs616" -> {
        val dest = arg(0) ?: return null
        val r = reps(1)
        val se = arg(2) ?: return null
        val en = arg(3)
        val ports = buildList {
          add(PortSpec(se, SignalRole.SIGNAL, ExpectedPortKind.SINGLE_ENDED, "Signal (Green)", r))
          if (en != null) add(PortSpec(en, SignalRole.ENABLE, ExpectedPortKind.CONTROL_SDI12, "Enable (Orange)", 1))
        }
        InstructionWiringResult(
          canonicalInstruction = "CS616",
          targetName = dest,
          displayLabel = cleanDisplayVar(dest),
          extraNote = "Soil water content probe",
          ports = ports
        )
      }
      "am25t" -> {
        val dest = arg(0) ?: return null
        val r = reps(1)
        val diff = arg(3) ?: return null
        val clk = arg(4)
        val res = arg(5)
        val ports = buildList {
          add(PortSpec(diff, SignalRole.SIGNAL, ExpectedPortKind.DIFFERENTIAL, "Mux Diff H/L", 1))
          if (clk != null) add(PortSpec(clk, SignalRole.CLOCK, ExpectedPortKind.CONTROL_SDI12, "Mux Clock", 1))
          if (res != null) add(PortSpec(res, SignalRole.RESET, ExpectedPortKind.CONTROL_SDI12, "Mux Reset", 1))
        }
        InstructionWiringResult(
          canonicalInstruction = "AM25T",
          targetName = dest,
          displayLabel = "${cleanDisplayVar(dest)} ($r ch)",
          extraNote = "25-ch Thermocouple Mux",
          ports = ports
        )
      }
      "serialopen" -> {
        val port = arg(0) ?: return null
        val baud = arg(1) ?: ""
        InstructionWiringResult(
          canonicalInstruction = "SerialOpen",
          targetName = port,
          displayLabel = "Serial ($port)",
          extraNote = if (baud.isNotEmpty()) "$baud bps" else "Serial configuration",
          ports = listOf(PortSpec(port, SignalRole.COMMS, ExpectedPortKind.COMMS, "Serial TX/RX", 1))
        )
      }
      "serialinrecord" -> {
        val port = arg(0) ?: return null
        val dest = arg(1) ?: return null
        InstructionWiringResult(
          canonicalInstruction = "SerialInRecord",
          targetName = dest,
          displayLabel = cleanDisplayVar(dest),
          extraNote = "Serial framed stream",
          ports = listOf(PortSpec(port, SignalRole.COMMS, ExpectedPortKind.COMMS, "Serial RX", 1))
        )
      }
      "serialin" -> {
        val dest = arg(0) ?: return null
        val port = arg(1) ?: return null
        InstructionWiringResult(
          canonicalInstruction = "SerialIn",
          targetName = dest,
          displayLabel = cleanDisplayVar(dest),
          extraNote = "Serial receive",
          ports = listOf(PortSpec(port, SignalRole.COMMS, ExpectedPortKind.COMMS, "Serial RX", 1))
        )
      }
      "modbusmaster" -> {
        val port = arg(1) ?: return null
        val addr = arg(3) ?: "?"
        val targetVar = arg(5) ?: "Modbus"
        InstructionWiringResult(
          canonicalInstruction = "ModbusMaster",
          targetName = targetVar,
          displayLabel = cleanDisplayVar(targetVar),
          extraNote = "Modbus Slave ID $addr",
          ports = listOf(PortSpec(port, SignalRole.COMMS, ExpectedPortKind.COMMS, "RS-485/232 Bus (ID $addr)", 1))
        )
      }
      "modbusslave" -> {
        val port = arg(0) ?: return null
        val addr = arg(2) ?: "?"
        val targetVar = arg(3) ?: "ModbusSlave"
        InstructionWiringResult(
          canonicalInstruction = "ModbusSlave",
          targetName = targetVar,
          displayLabel = cleanDisplayVar(targetVar),
          extraNote = "Slave Server ID $addr",
          ports = listOf(PortSpec(port, SignalRole.COMMS, ExpectedPortKind.COMMS, "Modbus Port", 1))
        )
      }
      "portset" -> {
        val port = arg(0) ?: return null
        val state = arg(1) ?: ""
        InstructionWiringResult(
          canonicalInstruction = "PortSet",
          targetName = port,
          displayLabel = "Control Output ($port)",
          extraNote = if (state.isNotEmpty()) "State: $state" else "Digital output",
          ports = listOf(PortSpec(port, SignalRole.ENABLE, ExpectedPortKind.CONTROL_SDI12, "Digital Control", 1))
        )
      }
      "sw12" -> {
        val port = if (args.size >= 2) arg(0) ?: "SW12_1" else "SW12_1"
        val state = if (args.size >= 2) arg(1).orEmpty() else arg(0).orEmpty()
        InstructionWiringResult(
          canonicalInstruction = "SW12",
          targetName = port,
          displayLabel = "Switched 12V ($port)",
          extraNote = if (state.isNotEmpty()) "Power state: $state" else "12V Power Control",
          ports = listOf(PortSpec(port, SignalRole.POWER, ExpectedPortKind.POWER_SW12, "12V Power Out", 1))
        )
      }
      "excitev" -> {
        val port = arg(0) ?: return null
        val mv = arg(1) ?: ""
        InstructionWiringResult(
          canonicalInstruction = "ExciteV",
          targetName = port,
          displayLabel = "Excitation ($port)",
          extraNote = if (mv.isNotEmpty()) "$mv mV" else "Voltage excitation",
          ports = listOf(PortSpec(port, SignalRole.EXCITATION, ExpectedPortKind.EXCITATION_V, "Switched Voltage", 1))
        )
      }
      "pwm" -> {
        val src = arg(0) ?: "PWM"
        val port = arg(1) ?: return null
        InstructionWiringResult(
          canonicalInstruction = "PWM",
          targetName = src,
          displayLabel = "PWM (${cleanDisplayVar(src)})",
          extraNote = "Pulse-width modulation",
          ports = listOf(PortSpec(port, SignalRole.ENABLE, ExpectedPortKind.CONTROL_SDI12, "PWM Output", 1))
        )
      }
      else -> null
    }
  }

  private fun normalizePort(
    raw: String,
    role: SignalRole,
    expectedKind: ExpectedPortKind,
    loggerType: LoggerType
  ): PortNode {
    val clean = raw.trim().replace("(", "").replace(")", "").replace("\"", "")
    val upper = clean.uppercase()

    // Extract trailing number if present
    val num = Regex("""(\d+)$""").find(upper)?.groupValues?.get(1)?.toIntOrNull() ?: 99
    val isBareNumber = upper.isNotEmpty() && upper.all { it.isDigit() }

    if (isBareNumber) {
      val idx = upper.toIntOrNull() ?: 1
      return when (expectedKind) {
        ExpectedPortKind.SINGLE_ENDED -> PortNode(
          id = "SE_$idx",
          label = "SE$idx",
          bank = PortBank.ANALOG_SE,
          sortOrder = idx,
          subLabel = "Single-Ended"
        )
        ExpectedPortKind.DIFFERENTIAL -> PortNode(
          id = "DIFF_$idx",
          label = "Diff$idx",
          bank = PortBank.ANALOG_DIFF,
          sortOrder = idx,
          subLabel = "SE${idx * 2 - 1} (H) / SE${idx * 2} (L)"
        )
        ExpectedPortKind.EXCITATION_V -> PortNode(
          id = "VX_$idx",
          label = "VX$idx",
          bank = PortBank.EXCITATION,
          sortOrder = idx,
          subLabel = "Excitation"
        )
        ExpectedPortKind.EXCITATION_I -> PortNode(
          id = "IX_$idx",
          label = "IX$idx",
          bank = PortBank.EXCITATION,
          sortOrder = idx,
          subLabel = "Current Excitation"
        )
        ExpectedPortKind.PULSE -> PortNode(
          id = "P_$idx",
          label = "P$idx",
          bank = PortBank.PULSE,
          sortOrder = idx,
          subLabel = "Pulse Counter"
        )
        ExpectedPortKind.CONTROL_SDI12 -> PortNode(
          id = "C_$idx",
          label = "C$idx",
          bank = PortBank.DIGITAL_SDI12,
          sortOrder = idx,
          subLabel = if (role == SignalRole.SDI12_BUS) "Control / SDI-12" else "Control I/O"
        )
        ExpectedPortKind.COMMS -> PortNode(
          id = "COM_$idx",
          label = "Com$idx",
          bank = PortBank.COMMS,
          sortOrder = idx,
          subLabel = "Serial / Fieldbus"
        )
        ExpectedPortKind.POWER_SW12 -> PortNode(
          id = "SW12_$idx",
          label = "SW12_$idx",
          bank = PortBank.POWER_SW12,
          sortOrder = idx,
          subLabel = "Switched 12V"
        )
      }
    }

    return when {
      upper.matches(Regex("""(?:DIFF|DF)\d+""")) -> {
        val idx = num.takeIf { it in 1..32 } ?: 1
        val label = "Diff$idx"
        PortNode(
          id = "DIFF_$idx",
          label = label,
          bank = PortBank.ANALOG_DIFF,
          sortOrder = idx,
          subLabel = "SE${idx * 2 - 1} (H) / SE${idx * 2} (L)"
        )
      }
      upper.matches(Regex("""SE\d+""")) -> {
        val idx = num.takeIf { it in 1..64 } ?: 1
        PortNode(
          id = "SE_$idx",
          label = "SE$idx",
          bank = PortBank.ANALOG_SE,
          sortOrder = idx,
          subLabel = "Single-Ended"
        )
      }
      upper.startsWith("U") && upper.drop(1).all { it.isDigit() } -> {
        val idx = num.takeIf { it in 1..24 } ?: 1
        PortNode(
          id = "U_$idx",
          label = "U$idx",
          bank = PortBank.UNIVERSAL,
          sortOrder = idx,
          subLabel = if (loggerType == LoggerType.CR6) "Universal Terminal" else "Universal I/O"
        )
      }
      upper.matches(Regex("""(?:VX|EX|IX)\d+""")) -> {
        val prefix = when {
          upper.startsWith("IX") -> "IX"
          upper.startsWith("EX") -> "EX"
          else -> "VX"
        }
        val idx = num.takeIf { it in 1..12 } ?: 1
        PortNode(
          id = "${prefix}_$idx",
          label = "$prefix$idx",
          bank = PortBank.EXCITATION,
          sortOrder = idx,
          subLabel = "Excitation"
        )
      }
      upper == "P_LL" || upper == "P_SW" || (upper.startsWith("P") && upper.drop(1).all { it.isDigit() }) -> {
        val idx = num.takeIf { it in 1..12 } ?: 1
        val id = if (upper == "P_LL" || upper == "P_SW") upper else "P_$idx"
        val label = if (upper == "P_LL" || upper == "P_SW") clean else "P$idx"
        PortNode(
          id = id,
          label = label,
          bank = PortBank.PULSE,
          sortOrder = idx,
          subLabel = "Pulse Counter"
        )
      }
      upper.startsWith("C") && upper.drop(1).all { it.isDigit() } -> {
        val idx = num.takeIf { it in 1..16 } ?: 1
        PortNode(
          id = "C_$idx",
          label = "C$idx",
          bank = PortBank.DIGITAL_SDI12,
          sortOrder = idx,
          subLabel = if (role == SignalRole.SDI12_BUS) "Control / SDI-12" else "Control I/O"
        )
      }
      upper.matches(Regex("""SDI\d+""")) -> {
        PortNode(
          id = "SDI_$upper",
          label = clean,
          bank = PortBank.DIGITAL_SDI12,
          sortOrder = num,
          subLabel = "SDI-12 Port"
        )
      }
      upper.startsWith("SW12") -> {
        val idx = if (upper.contains("2")) 2 else 1
        val label = if (upper.contains("_")) "SW12_$idx" else if (idx == 2) "SW12_2" else "SW12_1"
        PortNode(
          id = "SW12_$idx",
          label = label,
          bank = PortBank.POWER_SW12,
          sortOrder = idx,
          subLabel = "Switched 12V"
        )
      }
      upper.startsWith("COM") -> {
        val canonicalLabel = when {
          upper == "COMRS232" -> "ComRS232"
          upper == "COMME" -> "ComME"
          upper.startsWith("COMC") -> "ComC${upper.drop(4)}"
          upper.startsWith("COMU") -> "ComU${upper.drop(4)}"
          upper.startsWith("COMSDC") -> "ComSDC${upper.drop(6)}"
          else -> clean
        }
        PortNode(
          id = "COM_$upper",
          label = canonicalLabel,
          bank = PortBank.COMMS,
          sortOrder = num,
          subLabel = "Serial / Fieldbus"
        )
      }
      else -> {
        val fallbackBank = when (expectedKind) {
          ExpectedPortKind.SINGLE_ENDED -> PortBank.ANALOG_SE
          ExpectedPortKind.DIFFERENTIAL -> PortBank.ANALOG_DIFF
          ExpectedPortKind.EXCITATION_V, ExpectedPortKind.EXCITATION_I -> PortBank.EXCITATION
          ExpectedPortKind.PULSE -> PortBank.PULSE
          ExpectedPortKind.CONTROL_SDI12 -> PortBank.DIGITAL_SDI12
          ExpectedPortKind.COMMS -> PortBank.COMMS
          ExpectedPortKind.POWER_SW12 -> PortBank.POWER_SW12
        }
        PortNode(
          id = "PORT_${expectedKind.name}_$upper",
          label = clean.ifEmpty { "?" },
          bank = fallbackBank,
          sortOrder = num,
          subLabel = "${fallbackBank.shortLabel} (${role.label})"
        )
      }
    }
  }

  private fun extractConstants(lines: List<String>): Map<String, String> {
    val map = mutableMapOf<String, String>()
    val regex = Regex("""^\s*Const\s+([A-Za-z_][A-Za-z0-9_]*)\s*=\s*([^\s':]+)""", RegexOption.IGNORE_CASE)
    for (line in lines) {
      val clean = stripCommentOnly(line)
      val m = regex.find(clean) ?: continue
      map[m.groupValues[1].lowercase()] = m.groupValues[2].trim()
    }
    return map
  }

  private fun extractUnits(lines: List<String>): Map<String, String> {
    val map = mutableMapOf<String, String>()
    val regex = Regex("""\bUnits\s+([A-Za-z_][A-Za-z0-9_]*(?:\([^)]*\))?)\s*=\s*([^\s':]+)""", RegexOption.IGNORE_CASE)
    for (line in lines) {
      val clean = stripCommentOnly(line)
      for (m in regex.findAll(clean)) {
        val varName = normalizeVarName(m.groupValues[1]).lowercase()
        map[varName] = m.groupValues[2].trim()
      }
    }
    return map
  }

  private fun extractAliases(lines: List<String>): Map<String, List<String>> {
    val map = mutableMapOf<String, MutableList<String>>()
    val regex = Regex("""\bAlias\s+([A-Za-z_][A-Za-z0-9_]*)\s*(?:\([^)]*\))?\s*=\s*([A-Za-z_][A-Za-z0-9_]*)""", RegexOption.IGNORE_CASE)
    for (line in lines) {
      val clean = stripCommentOnly(line)
      for (m in regex.findAll(clean)) {
        val base = m.groupValues[1].lowercase()
        val alias = m.groupValues[2]
        map.getOrPut(base) { mutableListOf() }.add(alias)
      }
    }
    return map
  }

  private fun collectLogicalStatements(lines: List<String>): List<ParsedStatement> {
    val result = mutableListOf<ParsedStatement>()
    var i = 0
    while (i < lines.size) {
      val startLine = i
      val sb = StringBuilder()
      while (i < lines.size) {
        val codeNoComment = stripCommentOnly(lines[i])
        val trimmedEnd = codeNoComment.trimEnd()
        val hasContinuation = trimmedEnd.endsWith(" _") || trimmedEnd == "_"
        val chunk = if (hasContinuation) trimmedEnd.dropLast(1).trimEnd() else codeNoComment
        if (sb.isEmpty()) sb.append(chunk) else sb.append(' ').append(chunk.trimStart())
        i++
        if (!hasContinuation) break
      }
      val logical = sb.toString()
      for (part in splitStatementsOutsideStrings(logical)) {
        if (part.isNotBlank()) {
          result.add(ParsedStatement(startLine, part))
        }
      }
    }
    return result
  }

  private fun resolveConstant(token: String, constants: Map<String, String>): String {
    val clean = token.trim()
    return constants[clean.lowercase()] ?: clean
  }

  private fun normalizeVarName(raw: String): String {
    return raw.trim().substringBefore('(').trim()
  }

  private fun cleanDisplayVar(raw: String): String {
    val trimmed = raw.trim()
    return if (trimmed.endsWith("()")) trimmed.dropLast(2) else trimmed
  }

  private fun splitTopLevelArgs(inner: String): List<String> {
    if (inner.isBlank()) return emptyList()
    val args = mutableListOf<String>()
    val sb = StringBuilder()
    var depth = 0
    var inString = false
    for (c in inner) {
      if (c == '"') {
        inString = !inString
        sb.append(c)
      } else if (!inString) {
        when (c) {
          '(' -> {
            depth++
            sb.append(c)
          }
          ')' -> {
            depth = (depth - 1).coerceAtLeast(0)
            sb.append(c)
          }
          ',' -> {
            if (depth == 0) {
              args.add(sb.toString().trim())
              sb.clear()
            } else {
              sb.append(c)
            }
          }
          else -> sb.append(c)
        }
      } else {
        sb.append(c)
      }
    }
    if (sb.isNotBlank() || args.isNotEmpty()) {
      args.add(sb.toString().trim())
    }
    return args
  }

  private fun stripCommentOnly(line: String): String {
    var inString = false
    for (i in line.indices) {
      val c = line[i]
      if (c == '"') inString = !inString
      else if (c == '\'' && !inString) return line.substring(0, i)
    }
    return line
  }

  private fun splitStatementsOutsideStrings(line: String): List<String> {
    val result = mutableListOf<String>()
    val sb = StringBuilder()
    var inString = false
    for (c in line) {
      if (c == '"') {
        inString = !inString
        sb.append(c)
      } else if (c == ':' && !inString) {
        result.add(sb.toString())
        sb.clear()
      } else {
        sb.append(c)
      }
    }
    if (sb.isNotEmpty()) result.add(sb.toString())
    return result
  }

  private val CALL_REGEX = Regex("""^([A-Za-z_][A-Za-z0-9_]*)\s*\((.*)\)\s*$""")
}
