package com.example.crbasic.model

enum class LoggerType(val badge: String, val fullName: String) {
  CR1X("CR1X", "CR1000X Series"),
  CR6("CR6", "CR6 Series"),
  CR1000("CR1", "CR1000 Series"),
  CR300("CR300", "CR300 Series"),
  CR3000("CR3K", "CR3000 Series"),
  CR800("CR8", "CR800/CR850 Series"),
  CRB("CRB", "Universal CRBasic"),
  DLD("DLD", "Universal DLD"),
  UNKNOWN("CRB", "CRBasic Script");

  companion object {
    fun fromFileName(fileName: String): LoggerType {
      val ext = fileName.substringAfterLast('.', "").uppercase()
      return when (ext) {
        "CR1X" -> CR1X
        "CR6" -> CR6
        "CR1", "CR1000" -> CR1000
        "CR300", "CR350" -> CR300
        "CR3000", "CR3" -> CR3000
        "CR8", "CR800", "CR850" -> CR800
        "CRB" -> CRB
        "DLD" -> DLD
        else -> UNKNOWN
      }
    }
  }
}

enum class TokenType {
  KEYWORD,
  INSTRUCTION,
  USER_ROUTINE,
  COMMENT,
  STRING,
  NUMBER,
  PREPROCESSOR,
  CONSTANT,
  OPERATOR,
  PLAIN
}

data class CrToken(
  val start: Int,
  val end: Int,
  val type: TokenType,
  val symbolKey: String? = null
)

enum class FoldBlockType(val label: String) {
  PROGRAM("Program"),
  DATA_TABLE("DataTable"),
  SCAN("Scan"),
  SLOW_SEQUENCE("SlowSequence"),
  SUB("Sub"),
  FUNCTION("Function"),
  CONST_TABLE("ConstTable"),
  IF("If"),
  FOR("For"),
  DO("Do"),
  WHILE("While"),
  SELECT("Select Case"),
  COMMENT_BLOCK("Comments")
}

data class FoldRegion(
  val startLine: Int,
  val endLine: Int,
  val blockType: FoldBlockType,
  val label: String,
  val depth: Int
) {
  val hiddenLineCount: Int
    get() = (endLine - startLine).coerceAtLeast(0)
}

enum class OutlineKind(val displayName: String) {
  DATA_TABLE("DataTable"),
  SCAN("Scan"),
  SLOW_SEQUENCE("SlowSequence"),
  SUB("Sub"),
  FUNCTION("Function"),
  CONST_TABLE("ConstTable")
}

data class OutlineItem(
  val lineIndex: Int,
  val kind: OutlineKind,
  val name: String,
  val signature: String,
  val detail: String
)

data class UserRoutineDef(
  val name: String,
  val isFunction: Boolean,
  val lineIndex: Int,
  val returnType: String?,
  val parameters: List<String>,
  val rawSignature: String
)

enum class InstructionCategory(val label: String) {
  MEASUREMENT("Measurement"),
  DATA_TABLE("Data Table & Output"),
  PROCESSING("Processing & Math"),
  PROGRAM_CONTROL("Program Control"),
  COMMUNICATIONS("Communications & Telemetry"),
  HARDWARE_IO("Hardware & Control I/O"),
  FILE_UTILITY("File & System Utility")
}

data class CrParamDef(
  val name: String,
  val typeOrOptions: String,
  val description: String,
  val isOptional: Boolean = false
)

data class CrInstructionDef(
  val name: String,
  val category: InstructionCategory,
  val summary: String,
  val loggerCompatibility: String,
  val parameters: List<CrParamDef>
)

data class InspectedArgument(
  val index: Int,
  val paramDef: CrParamDef,
  val passedValue: String?
)

data class InspectedCallSite(
  val symbolName: String,
  val lineIndex: Int,
  val rawCallText: String,
  val builtInDef: CrInstructionDef?,
  val userRoutineDef: UserRoutineDef?,
  val matchedArguments: List<InspectedArgument>,
  val extraArguments: List<String>
)

data class SearchMatch(
  val lineIndex: Int,
  val startColumn: Int,
  val endColumn: Int
)

data class CrDocument(
  val id: String,
  val title: String,
  val loggerType: LoggerType,
  val lines: List<String>,
  val lineTokens: List<List<CrToken>>,
  val foldRegions: List<FoldRegion>,
  val outlineItems: List<OutlineItem>,
  val userRoutines: Map<String, UserRoutineDef>,
  val sourceUri: String? = null,
  val isSample: Boolean = false
) {
  val foldByStartLine: Map<Int, FoldRegion> = foldRegions.associateBy { it.startLine }
}

data class RecentFileEntry(
  val uriString: String,
  val fileName: String,
  val loggerType: LoggerType,
  val lastOpenedEpochMs: Long,
  val lineCount: Int
)

enum class ThemeMode(val label: String) {
  DARK_IDE("Dark IDE"),
  LIGHT_FIELD("Light Field")
}

enum class PortBank(val label: String, val shortLabel: String) {
  ANALOG_SE("Single-Ended Analog", "Analog SE"),
  ANALOG_DIFF("Differential Analog", "Analog Diff"),
  UNIVERSAL("Universal Channels (U)", "Universal"),
  EXCITATION("Switched Excitation", "Excitation"),
  PULSE("Pulse Counters", "Pulse"),
  DIGITAL_SDI12("Control / SDI-12", "Control"),
  COMMS("Serial & Fieldbus", "Comms"),
  POWER_SW12("Switched 12V Power", "Power")
}

enum class SignalRole(val label: String) {
  SIGNAL("Signal"),
  EXCITATION("Excitation"),
  ENABLE("Enable"),
  CLOCK("Clock"),
  RESET("Reset"),
  PULSE("Pulse"),
  SDI12_BUS("SDI-12 Bus"),
  COMMS("Comms"),
  POWER("12V Power")
}

data class WiringConnection(
  val id: String,
  val sensorId: String,
  val portId: String,
  val role: SignalRole,
  val detail: String
)

data class SensorNode(
  val id: String,
  val name: String,
  val instruction: String,
  val lineIndex: Int,
  val units: String?,
  val aliases: List<String>,
  val summary: String,
  val connections: List<WiringConnection>
)

data class PortNode(
  val id: String,
  val label: String,
  val bank: PortBank,
  val sortOrder: Int,
  val subLabel: String? = null
)

data class WiringMap(
  val loggerType: LoggerType,
  val sensors: List<SensorNode>,
  val ports: List<PortNode>,
  val connections: List<WiringConnection>
)

