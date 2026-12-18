package com.example.crbasic.domain

import com.example.crbasic.model.CrInstructionDef
import com.example.crbasic.model.CrParamDef
import com.example.crbasic.model.InstructionCategory

object CrBasicInstructionCatalog {

  val keywords: Set<String> = setOf(
    "beginprog", "endprog", "scan", "nextscan", "slowsequence", "endsequence",
    "sub", "endsub", "function", "endfunction", "datatable", "endtable",
    "if", "then", "elseif", "else", "endif", "for", "to", "step", "next",
    "do", "while", "until", "loop", "wend", "select", "case", "endselect",
    "public", "dim", "const", "alias", "units", "as", "call",
    "exitscan", "exitsub", "exitfunction", "exitfor", "exitdo", "return",
    "include", "preservevariables", "sequentialmode", "pipelinemode",
    "angledegrees", "consttable", "endconsttable", "displaymenu", "endmenu",
    "submenu", "endsubmenu", "menuitem", "menupick", "webpagebegin", "webpageend",
    "and", "or", "not", "xor", "mod", "true", "false", "nan", "inf",
    "ieee4", "ieee8", "fp2", "long", "float", "boolean", "string",
    "sec", "msec", "usec", "min", "hr", "day", "byref", "byval",
    "calltable", "dim", "redim", "erase", "exit"
  )

  val constants: Set<String> = setOf(
    // Voltage ranges
    "mv2500", "mv5000", "mv5000c", "mv250", "mv200", "mv1000", "mv25", "mv50",
    "mv20", "mv7_5", "mv2_5", "autorange", "auto", "autorangeC",
    // Analog / Universal / Control channels
    "se1", "se2", "se3", "se4", "se5", "se6", "se7", "se8", "se9", "se10",
    "se11", "se12", "se13", "se14", "se15", "se16", "se17", "se18", "se19", "se20",
    "se21", "se22", "se23", "se24", "se25", "se26", "se27", "se28", "se29", "se30",
    "se31", "se32",
    "diff1", "diff2", "diff3", "diff4", "diff5", "diff6", "diff7", "diff8",
    "diff9", "diff10", "diff11", "diff12", "diff13", "diff14", "diff15", "diff16",
    "u1", "u2", "u3", "u4", "u5", "u6", "u7", "u8", "u9", "u10", "u11", "u12",
    "c1", "c2", "c3", "c4", "c5", "c6", "c7", "c8",
    "vx1", "vx2", "vx3", "vx4", "ex1", "ex2", "ex3", "ex4",
    "p1", "p2", "p_ll", "p_sw", "sw12_1", "sw12_2", "sw12",
    // Comms ports & filter codes
    "comrs232", "comme", "comsdc7", "comsdc8", "comsdc10", "comsdc11",
    "comc1", "comc3", "comc5", "comc7", "comu1", "comu3", "comu5", "comu7", "comu9", "comu11",
    "_60hz", "_50hz", "fn1_50", "fn1_60",
    // Thermocouple types
    "typet", "typek", "typej", "typee", "typer", "types", "typeb", "typen",
    // Common units & flags
    "degc", "degf", "degk", "volts", "mv", "ohms", "hz", "deg", "pct", "w/m2",
    "m/s", "mm", "kpa", "us/cm", "mg/l", "ntu"
  )

  private val instructions: List<CrInstructionDef> = listOf(
    // --- PROGRAM CONTROL & TIMING ---
    CrInstructionDef(
      name = "Scan",
      category = InstructionCategory.PROGRAM_CONTROL,
      summary = "Establishes the primary timed execution interval for measurements, processing, and DataTable calls.",
      loggerCompatibility = "All CRBasic loggers (CR1000X, CR6, CR1000, CR300, CR3000, CR800)",
      parameters = listOf(
        CrParamDef("Interval", "Constant / Integer", "Execution period in Units. Must divide evenly into 24 hours when synchronized."),
        CrParamDef("Units", "uSec | mSec | Sec | Min | Hr | Day", "Time units applied to the Interval value."),
        CrParamDef("BufferSize", "Integer >= 0", "Number of scan records buffered in pipeline/DMA memory (0 or 1 = minimal; 3+ typical for pipeline mode)."),
        CrParamDef("Count", "Integer >= 0", "Number of times to run the scan; 0 runs continuously forever.")
      )
    ),
    CrInstructionDef(
      name = "SubScan",
      category = InstructionCategory.PROGRAM_CONTROL,
      summary = "Executes a nested high-rate measurement loop inside a main Scan block.",
      loggerCompatibility = "CR1000X, CR6, CR1000, CR300, CR3000",
      parameters = listOf(
        CrParamDef("SubInterval", "Constant / Integer", "Time interval between sub-scan executions."),
        CrParamDef("Units", "uSec | mSec | Sec | Min", "Time units for SubInterval."),
        CrParamDef("Count", "Integer > 0", "Number of sub-scan iterations to run per main scan.")
      )
    ),
    CrInstructionDef(
      name = "SlowSequence",
      category = InstructionCategory.PROGRAM_CONTROL,
      summary = "Starts an independent background execution sequence for slow sensors, comms, or telemetry without blocking the main Scan.",
      loggerCompatibility = "CR1000X, CR6, CR1000, CR300, CR3000",
      parameters = emptyList()
    ),
    CrInstructionDef(
      name = "Delay",
      category = InstructionCategory.PROGRAM_CONTROL,
      summary = "Pauses program execution in the current sequence for a specified duration.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Option", "0 | 1", "0 = delay in current execution mode; 1 = force delay during measurement/pipeline task."),
        CrParamDef("Delay", "Constant / Variable", "Duration to pause."),
        CrParamDef("Units", "uSec | mSec | Sec", "Time units for Delay.")
      )
    ),
    CrInstructionDef(
      name = "IfTime",
      category = InstructionCategory.PROGRAM_CONTROL,
      summary = "Returns True once whenever the datalogger real-time clock matches the specified offset into an interval.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("TintoInt", "Integer >= 0", "Offset into the interval (0 = top of the interval)."),
        CrParamDef("Interval", "Integer > 0", "Repeating interval length."),
        CrParamDef("Units", "Sec | Min | Hr | Day", "Time units for TintoInt and Interval.")
      )
    ),
    CrInstructionDef(
      name = "TimeIntoInterval",
      category = InstructionCategory.PROGRAM_CONTROL,
      summary = "Alternative name for IfTime; evaluates True when the real-time clock reaches TintoInt within Interval.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("TintoInt", "Integer >= 0", "Offset into the interval."),
        CrParamDef("Interval", "Integer > 0", "Repeating interval length."),
        CrParamDef("Units", "Sec | Min | Hr | Day", "Time units for TintoInt and Interval.")
      )
    ),
    CrInstructionDef(
      name = "TimeIsBetween",
      category = InstructionCategory.PROGRAM_CONTROL,
      summary = "Returns True when the current clock time falls inside a recurring window.",
      loggerCompatibility = "CR1000X, CR6, CR1000, CR300",
      parameters = listOf(
        CrParamDef("StartTime", "Integer", "Start time offset within the repeating period."),
        CrParamDef("EndTime", "Integer", "End time offset within the repeating period."),
        CrParamDef("Interval", "Integer", "Length of the repeating period."),
        CrParamDef("Units", "Sec | Min | Hr | Day", "Units for StartTime, EndTime, and Interval.")
      )
    ),
    CrInstructionDef(
      name = "RealTime",
      category = InstructionCategory.PROGRAM_CONTROL,
      summary = "Reads the datalogger real-time clock into a 9-element array (Year, Month, Day, Hour, Minute, Second, uSec, DayOfWeek, DayOfYear).",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Dest", "Variable Array(9)", "9-element Long/Float array to populate with clock fields.")
      )
    ),
    CrInstructionDef(
      name = "Timer",
      category = InstructionCategory.PROGRAM_CONTROL,
      summary = "Starts, stops, resets, or reads one of the datalogger's built-in microsecond timers.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("TimerNum", "Integer (1..30)", "Timer channel index."),
        CrParamDef("Units", "uSec | mSec | Sec | Min | Hr", "Time units returned when reading."),
        CrParamDef("TimerOpt", "0 | 1 | 2 | 3 | 4", "0 = Start, 1 = Stop, 2 = Reset & Start, 3 = Stop & Reset, 4 = Read.")
      )
    ),

    // --- MEASUREMENTS ---
    CrInstructionDef(
      name = "Battery",
      category = InstructionCategory.MEASUREMENT,
      summary = "Measures the datalogger's main supply/battery voltage in Volts DC.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Dest", "Variable", "Variable where supply voltage (Volts) is stored.")
      )
    ),
    CrInstructionDef(
      name = "PanelTemp",
      category = InstructionCategory.MEASUREMENT,
      summary = "Measures the datalogger wiring panel reference temperature (used for thermocouple cold-junction compensation).",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Dest", "Variable", "Variable to store panel temperature in °C."),
        CrParamDef("fN1", "Integration Code (e.g. 60, 50, 15000, _60Hz, _50Hz)", "First notch filter frequency for ADC noise rejection.")
      )
    ),
    CrInstructionDef(
      name = "VoltSe",
      category = InstructionCategory.MEASUREMENT,
      summary = "Measures one or more single-ended analog voltage channels referenced to analog ground (⏚).",
      loggerCompatibility = "CR1000X, CR6, CR1000, CR300, CR3000, CR800",
      parameters = listOf(
        CrParamDef("Dest", "Variable / Array", "Destination variable or array for voltage measurement(s)."),
        CrParamDef("Reps", "Integer >= 1", "Number of consecutive single-ended channels to measure."),
        CrParamDef("Range", "mV5000 | mV1000 | mV200 | mV2500 | AutoRange", "Full-scale voltage range code (logger-specific)."),
        CrParamDef("SEChan", "SE1..SE32 / U1..U12", "Starting single-ended analog input channel."),
        CrParamDef("MeasOff", "Boolean / 0 | 1", "True/1 enables auto-zero offset compensation; False/0 skips for higher speed."),
        CrParamDef("SettlingTime", "Integer (uSec)", "Input settling delay in microseconds (0 = automatic default settling)."),
        CrParamDef("fN1", "50 | 60 | 250 | 15000 | _60Hz | _50Hz", "ADC first-notch frequency (Hz) for AC mains rejection or fast sampling."),
        CrParamDef("Mult", "Float / Constant", "Multiplier applied to raw mV reading."),
        CrParamDef("Offset", "Float / Constant", "Offset added after applying Multiplier.")
      )
    ),
    CrInstructionDef(
      name = "VoltDiff",
      category = InstructionCategory.MEASUREMENT,
      summary = "Measures one or more differential analog voltage channels (High minus Low).",
      loggerCompatibility = "CR1000X, CR6, CR1000, CR300, CR3000, CR800",
      parameters = listOf(
        CrParamDef("Dest", "Variable / Array", "Destination variable or array for differential voltage."),
        CrParamDef("Reps", "Integer >= 1", "Number of consecutive differential channels to measure."),
        CrParamDef("Range", "mV5000 | mV1000 | mV200 | mV2500 | AutoRange", "Full-scale voltage range code."),
        CrParamDef("DiffChan", "Diff1..Diff16 / U1..U11", "Starting differential channel pair."),
        CrParamDef("RevDiff", "Boolean (True/False)", "True reverses differential polarity and averages to cancel thermal offsets."),
        CrParamDef("SettlingTime", "Integer (uSec)", "Settling delay in microseconds (0 = default)."),
        CrParamDef("fN1", "50 | 60 | 250 | 15000 | _60Hz | _50Hz", "ADC integration notch frequency."),
        CrParamDef("Mult", "Float / Constant", "Multiplier scaling factor."),
        CrParamDef("Offset", "Float / Constant", "Offset addition factor.")
      )
    ),
    CrInstructionDef(
      name = "Therm107",
      category = InstructionCategory.MEASUREMENT,
      summary = "Measures a Campbell Scientific 107 thermistor temperature probe using switched excitation and Steinhart-Hart linearization.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Dest", "Variable / Array", "Destination for temperature (°C by default)."),
        CrParamDef("Reps", "Integer >= 1", "Number of consecutive 107 probes to measure."),
        CrParamDef("SEChan", "SE1..SE32 / U1..U12", "Single-ended measurement channel."),
        CrParamDef("VxChan", "VX1..VX4 / U1..U12", "Switched voltage excitation channel."),
        CrParamDef("SettlingTime", "Integer (uSec)", "Settling delay in microseconds (0 = default)."),
        CrParamDef("fN1", "_60Hz | _50Hz | 250 | 15000", "ADC integration notch frequency."),
        CrParamDef("Mult", "Float", "Multiplier (1.0 for °C; 1.8 for °F)."),
        CrParamDef("Offset", "Float", "Offset (0.0 for °C; 32.0 for °F).")
      )
    ),
    CrInstructionDef(
      name = "Therm109",
      category = InstructionCategory.MEASUREMENT,
      summary = "Measures a Campbell Scientific 109 extended-range thermistor probe.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Dest", "Variable / Array", "Destination for temperature."),
        CrParamDef("Reps", "Integer >= 1", "Number of probes."),
        CrParamDef("SEChan", "SE1..SE32 / U1..U12", "Single-ended measurement channel."),
        CrParamDef("VxChan", "VX1..VX4 / U1..U12", "Switched voltage excitation channel."),
        CrParamDef("SettlingTime", "Integer (uSec)", "Settling delay in microseconds (0 = default)."),
        CrParamDef("fN1", "_60Hz | _50Hz | 250 | 15000", "ADC notch frequency."),
        CrParamDef("Mult", "Float", "Multiplier (1.0 for °C)."),
        CrParamDef("Offset", "Float", "Offset (0.0 for °C).")
      )
    ),
    CrInstructionDef(
      name = "TCDiff",
      category = InstructionCategory.MEASUREMENT,
      summary = "Measures one or more thermocouples differentially using a reference junction temperature.",
      loggerCompatibility = "CR1000X, CR6, CR1000, CR3000, CR800",
      parameters = listOf(
        CrParamDef("Dest", "Variable / Array", "Destination temperature variable(s)."),
        CrParamDef("Reps", "Integer >= 1", "Number of thermocouples."),
        CrParamDef("Range", "mV200 | mV20 | mV25 | mV7_5 | AutoRange", "Millivolt range suited to thermocouple output."),
        CrParamDef("DiffChan", "Diff1..Diff16 / U1..U11", "Starting differential channel."),
        CrParamDef("TCType", "TypeT | TypeK | TypeJ | TypeE | TypeR | TypeS | TypeB | TypeN", "Thermocouple alloy type."),
        CrParamDef("TRef", "Variable (°C)", "Reference junction temperature (typically from PanelTemp)."),
        CrParamDef("RevDiff", "Boolean", "True reverses input polarity to remove thermal EMF offsets."),
        CrParamDef("SettlingTime", "Integer (uSec)", "Settling time in microseconds (0 = default)."),
        CrParamDef("fN1", "_60Hz | _50Hz | 250 | 15000", "ADC notch frequency."),
        CrParamDef("Mult", "Float", "Multiplier (1.0 for °C)."),
        CrParamDef("Offset", "Float", "Offset (0.0 for °C).")
      )
    ),
    CrInstructionDef(
      name = "TCSe",
      category = InstructionCategory.MEASUREMENT,
      summary = "Measures one or more thermocouples single-endedly against a reference junction temperature.",
      loggerCompatibility = "CR1000X, CR6, CR1000, CR3000, CR800",
      parameters = listOf(
        CrParamDef("Dest", "Variable / Array", "Destination temperature variable(s)."),
        CrParamDef("Reps", "Integer >= 1", "Number of thermocouples."),
        CrParamDef("Range", "mV200 | mV20 | mV25 | AutoRange", "Millivolt range."),
        CrParamDef("SEChan", "SE1..SE32 / U1..U12", "Starting single-ended channel."),
        CrParamDef("TCType", "TypeT | TypeK | TypeJ | TypeE | TypeR | TypeS | TypeB | TypeN", "Thermocouple alloy type."),
        CrParamDef("TRef", "Variable (°C)", "Reference junction temperature."),
        CrParamDef("MeasOff", "Boolean / 0 | 1", "Auto-zero offset compensation."),
        CrParamDef("SettlingTime", "Integer (uSec)", "Settling delay in microseconds."),
        CrParamDef("fN1", "_60Hz | _50Hz | 250 | 15000", "ADC notch frequency."),
        CrParamDef("Mult", "Float", "Multiplier."),
        CrParamDef("Offset", "Float", "Offset.")
      )
    ),
    CrInstructionDef(
      name = "BrHalf",
      category = InstructionCategory.MEASUREMENT,
      summary = "Measures a 2-wire half-bridge sensor (returns ratio Vs/Vx) with switched excitation.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Dest", "Variable / Array", "Destination for bridge ratio (Vs/Vx)."),
        CrParamDef("Reps", "Integer >= 1", "Number of bridges."),
        CrParamDef("Range", "mV5000 | mV1000 | mV200 | mV2500", "Input voltage range."),
        CrParamDef("SEChan", "SE1..SE32 / U1..U12", "Single-ended measurement channel."),
        CrParamDef("VxChan", "VX1..VX4 / U1..U12", "Excitation channel."),
        CrParamDef("MeasPEx", "Integer >= 1", "Number of channels excited per excitation port."),
        CrParamDef("ExmV", "Float (mV)", "Excitation voltage in millivolts (e.g. 2500)."),
        CrParamDef("RevEx", "Boolean", "True reverses excitation polarity to cancel offsets."),
        CrParamDef("SettlingTime", "Integer (uSec)", "Settling delay in microseconds."),
        CrParamDef("fN1", "_60Hz | _50Hz | 250 | 15000", "ADC notch frequency."),
        CrParamDef("Mult", "Float", "Multiplier."),
        CrParamDef("Offset", "Float", "Offset.")
      )
    ),
    CrInstructionDef(
      name = "BrFull",
      category = InstructionCategory.MEASUREMENT,
      summary = "Measures a 4-wire full Wheatstone bridge (strain gauges, pressure transducers, load cells) returning mV/V.",
      loggerCompatibility = "CR1000X, CR6, CR1000, CR300, CR3000, CR800",
      parameters = listOf(
        CrParamDef("Dest", "Variable / Array", "Destination for bridge output (mV/V if Mult=1, Offset=0)."),
        CrParamDef("Reps", "Integer >= 1", "Number of full bridges."),
        CrParamDef("Range", "mV200 | mV20 | mV25 | mV2500", "Differential input range."),
        CrParamDef("DiffChan", "Diff1..Diff16 / U1..U11", "Differential measurement channel."),
        CrParamDef("VxChan", "VX1..VX4 / U1..U12", "Excitation channel."),
        CrParamDef("MeasPEx", "Integer >= 1", "Channels excited per port."),
        CrParamDef("ExmV", "Float (mV)", "Excitation voltage in millivolts."),
        CrParamDef("RevEx", "Boolean", "Reverse excitation polarity."),
        CrParamDef("RevDiff", "Boolean", "Reverse differential input polarity."),
        CrParamDef("SettlingTime", "Integer (uSec)", "Settling delay in microseconds."),
        CrParamDef("fN1", "_60Hz | _50Hz | 250 | 15000", "ADC notch frequency."),
        CrParamDef("Mult", "Float", "Multiplier."),
        CrParamDef("Offset", "Float", "Offset.")
      )
    ),
    CrInstructionDef(
      name = "Resistance",
      category = InstructionCategory.MEASUREMENT,
      summary = "Measures electrical resistance (e.g., RTD / PT100) using precision switched current or voltage excitation.",
      loggerCompatibility = "CR6, CR1000X, CR3000",
      parameters = listOf(
        CrParamDef("Dest", "Variable / Array", "Destination for resistance in Ohms."),
        CrParamDef("Reps", "Integer >= 1", "Number of sensors."),
        CrParamDef("Range", "mV200 | mV1000 | mV5000", "Measurement voltage range."),
        CrParamDef("DiffChan", "Diff1..Diff16 / U1..U11", "Differential measurement channel."),
        CrParamDef("IxChan", "U1..U12 / IX1..IX4", "Current excitation channel."),
        CrParamDef("MeasPEx", "Integer >= 1", "Sensors excited per excitation channel."),
        CrParamDef("ExuA", "Float (uA)", "Excitation current in microamps."),
        CrParamDef("RevEx", "Boolean", "Reverse excitation current."),
        CrParamDef("RevDiff", "Boolean", "Reverse differential inputs."),
        CrParamDef("SettlingTime", "Integer (uSec)", "Settling time in microseconds."),
        CrParamDef("fN1", "_60Hz | _50Hz | 250", "ADC notch frequency."),
        CrParamDef("Mult", "Float", "Multiplier."),
        CrParamDef("Offset", "Float", "Offset.")
      )
    ),
    CrInstructionDef(
      name = "PulseCount",
      category = InstructionCategory.MEASUREMENT,
      summary = "Counts switch closures, low-level AC pulses, or high-frequency pulses (anemometers, tipping-bucket rain gauges, flowmeters).",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Dest", "Variable / Array", "Destination for pulse counts or scaled rate."),
        CrParamDef("Reps", "Integer >= 1", "Number of pulse channels."),
        CrParamDef("PChan", "P1 | P2 | C1..C8 | U1..U12", "Pulse input channel."),
        CrParamDef("PConfig", "0 | 1 | 2 | 4 | 5", "0 = High-freq rising, 1 = Switch closure, 2 = Low-level AC, 4/5 = Falling edge."),
        CrParamDef("POption", "0 | 1 | 2", "0 = Counts since last scan, 1 = Frequency (Hz), 2 = Running average."),
        CrParamDef("Mult", "Float", "Multiplier (e.g. mm per tip or m/s per Hz)."),
        CrParamDef("Offset", "Float", "Offset added after Multiplier.")
      )
    ),
    CrInstructionDef(
      name = "SDI12Recorder",
      category = InstructionCategory.MEASUREMENT,
      summary = "Communicates with SDI-12 smart environmental sensors (soil moisture, water level, weather transmitters) over a digital C/U port.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Dest", "Variable / Array", "Destination variable or array sized for all values returned by the sensor."),
        CrParamDef("SDIPort", "C1..C8 | U1..U12 | SDI1..SDI4", "Control or Universal port wired to the SDI-12 data line."),
        CrParamDef("SDIAddress", "String (\"0\"..\"9\", \"A\"..\"Z\")", "SDI-12 bus address of the target sensor."),
        CrParamDef("SDICommand", "String (e.g. \"M!\", \"C!\", \"R0!\")", "SDI-12 command string without address prefix."),
        CrParamDef("Mult", "Float", "Multiplier applied to all returned values."),
        CrParamDef("Offset", "Float", "Offset applied to all returned values."),
        CrParamDef("FillNAN", "0 | 1 (Optional)", "0 = fill failed readings with NAN; 1 = retain prior values.", isOptional = true),
        CrParamDef("WaitonTimeout", "0 | 1 (Optional)", "Controls pause behavior on sensor communication timeout.", isOptional = true)
      )
    ),
    CrInstructionDef(
      name = "CS616",
      category = InstructionCategory.MEASUREMENT,
      summary = "Measures period output from CS616/CS625 water content reflectometers for volumetric soil moisture.",
      loggerCompatibility = "CR1000X, CR6, CR1000, CR300, CR3000, CR800",
      parameters = listOf(
        CrParamDef("Dest", "Variable / Array", "Destination for period (uSec) or VWC."),
        CrParamDef("Reps", "Integer >= 1", "Number of sensors."),
        CrParamDef("SEChan", "SE1..SE32 / U1..U12", "Single-ended signal channel."),
        CrParamDef("EnablePort", "C1..C8 | U1..U12", "Control port enabling the probe."),
        CrParamDef("MeasPEx", "Integer >= 1", "Number of probes per enable port."),
        CrParamDef("Mult", "Float", "Multiplier (1.0 returns raw period in microseconds)."),
        CrParamDef("Offset", "Float", "Offset.")
      )
    ),
    CrInstructionDef(
      name = "AM25T",
      category = InstructionCategory.MEASUREMENT,
      summary = "Controls and measures an AM25T 25-channel thermocouple multiplexer.",
      loggerCompatibility = "CR1000X, CR6, CR1000, CR3000",
      parameters = listOf(
        CrParamDef("Dest", "Array", "Destination array for thermocouple temperatures."),
        CrParamDef("Reps", "Integer (1..25)", "Number of multiplexer channels to measure."),
        CrParamDef("Range", "mV25 | mV2_5 | mV200 | AutoRange", "Differential voltage range."),
        CrParamDef("DiffChan", "Diff1..Diff16", "Differential channel connected to AM25T."),
        CrParamDef("ClkPort", "C1..C8 | U1..U12", "Clock control port."),
        CrParamDef("ResPort", "C1..C8 | U1..U12", "Reset control port."),
        CrParamDef("MuxChan", "Integer (1..25)", "Starting AM25T channel."),
        CrParamDef("TCType", "TypeT | TypeK | TypeJ | TypeE", "Thermocouple type."),
        CrParamDef("TRef", "Variable", "AM25T PRT reference temperature variable."),
        CrParamDef("RevDiff", "Boolean", "Reverse differential inputs."),
        CrParamDef("SettlingTime", "Integer (uSec)", "Settling delay."),
        CrParamDef("fN1", "_60Hz | _50Hz | 250", "ADC notch frequency."),
        CrParamDef("Mult", "Float", "Multiplier."),
        CrParamDef("Offset", "Float", "Offset.")
      )
    ),

    // --- DATA TABLES & OUTPUT PROCESSING ---
    CrInstructionDef(
      name = "DataTable",
      category = InstructionCategory.DATA_TABLE,
      summary = "Declares a named output data table stored in logger SRAM/Flash/microSD memory.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Name", "Identifier", "Unique table name (max 20 characters)."),
        CrParamDef("TrigVar", "Boolean / Condition", "Trigger expression controlling whether records store (True = always active)."),
        CrParamDef("Size", "Integer", "Max records to allocate (-1 = auto-allocate remaining memory; >0 = fixed ring buffer).")
      )
    ),
    CrInstructionDef(
      name = "DataInterval",
      category = InstructionCategory.DATA_TABLE,
      summary = "Sets the time-synchronized storage interval for a DataTable.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("TintoInt", "Integer >= 0", "Offset into the interval (0 = align on interval boundary)."),
        CrParamDef("Interval", "Integer >= 0", "Storage interval in Units (0 = store every scan when triggered)."),
        CrParamDef("Units", "uSec | mSec | Sec | Min | Hr | Day", "Interval time units."),
        CrParamDef("Lapses", "Integer", "Number of missed-interval lapses allowed before re-syncing (0 = no lapses; >0 = compress timestamps).")
      )
    ),
    CrInstructionDef(
      name = "CardOut",
      category = InstructionCategory.DATA_TABLE,
      summary = "Directs a DataTable to also write records to a removable microSD / CF memory card.",
      loggerCompatibility = "CR1000X, CR6, CR1000, CR3000",
      parameters = listOf(
        CrParamDef("StopRing", "0 | 1", "0 = Ring buffer (overwrite oldest), 1 = Fill and stop."),
        CrParamDef("Size", "Integer", "Number of records on card (-1 = auto-allocate free card space).")
      )
    ),
    CrInstructionDef(
      name = "TableHide",
      category = InstructionCategory.DATA_TABLE,
      summary = "Hides a DataTable from standard data collection software (LoggerNet/PC400) while keeping it accessible via CRBasic.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = emptyList()
    ),
    CrInstructionDef(
      name = "CallTable",
      category = InstructionCategory.DATA_TABLE,
      summary = "Executes output processing and evaluates storage triggers for the specified DataTable.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("TableName", "DataTable Name", "Name of the DataTable declared in the program.")
      )
    ),
    CrInstructionDef(
      name = "Sample",
      category = InstructionCategory.DATA_TABLE,
      summary = "Stores the instantaneous value of a variable or array at the moment the DataTable record is written.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Reps", "Integer >= 1", "Number of array elements to sample."),
        CrParamDef("Source", "Variable / Array", "Source variable or starting array element."),
        CrParamDef("DataType", "FP2 | IEEE4 | IEEE8 | Long | String | Boolean", "Storage precision/format in the table.")
      )
    ),
    CrInstructionDef(
      name = "Average",
      category = InstructionCategory.DATA_TABLE,
      summary = "Computes the arithmetic mean of a variable across the DataTable output interval.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Reps", "Integer >= 1", "Number of elements to average."),
        CrParamDef("Source", "Variable / Array", "Source variable or array."),
        CrParamDef("DataType", "FP2 | IEEE4 | IEEE8", "Output storage data type."),
        CrParamDef("DisableVar", "Boolean / Condition", "When True on a scan, excludes that scan's sample from the average.")
      )
    ),
    CrInstructionDef(
      name = "Maximum",
      category = InstructionCategory.DATA_TABLE,
      summary = "Records the maximum value observed during the DataTable output interval, optionally with timestamp.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Reps", "Integer >= 1", "Number of elements."),
        CrParamDef("Source", "Variable / Array", "Source variable."),
        CrParamDef("DataType", "FP2 | IEEE4 | IEEE8 | Long", "Storage data type."),
        CrParamDef("DisableVar", "Boolean", "Excludes current scan when True."),
        CrParamDef("TimeOption", "Boolean", "True also logs the exact timestamp of the maximum.")
      )
    ),
    CrInstructionDef(
      name = "Minimum",
      category = InstructionCategory.DATA_TABLE,
      summary = "Records the minimum value observed during the DataTable output interval, optionally with timestamp.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Reps", "Integer >= 1", "Number of elements."),
        CrParamDef("Source", "Variable / Array", "Source variable."),
        CrParamDef("DataType", "FP2 | IEEE4 | IEEE8 | Long", "Storage data type."),
        CrParamDef("DisableVar", "Boolean", "Excludes current scan when True."),
        CrParamDef("TimeOption", "Boolean", "True also logs the exact timestamp of the minimum.")
      )
    ),
    CrInstructionDef(
      name = "Totalize",
      category = InstructionCategory.DATA_TABLE,
      summary = "Sums a variable over the DataTable interval (commonly used for precipitation or flow totals).",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Reps", "Integer >= 1", "Number of elements."),
        CrParamDef("Source", "Variable / Array", "Source variable."),
        CrParamDef("DataType", "FP2 | IEEE4 | IEEE8 | Long", "Output storage data type."),
        CrParamDef("DisableVar", "Boolean", "Excludes current scan when True.")
      )
    ),
    CrInstructionDef(
      name = "StdDev",
      category = InstructionCategory.DATA_TABLE,
      summary = "Calculates the sample standard deviation over the DataTable output interval.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Reps", "Integer >= 1", "Number of elements."),
        CrParamDef("Source", "Variable / Array", "Source variable."),
        CrParamDef("DataType", "FP2 | IEEE4 | IEEE8", "Storage data type."),
        CrParamDef("DisableVar", "Boolean", "Excludes current scan when True.")
      )
    ),
    CrInstructionDef(
      name = "Median",
      category = InstructionCategory.DATA_TABLE,
      summary = "Computes the median value over a fixed number of scans or DataTable interval.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Reps", "Integer >= 1", "Number of elements."),
        CrParamDef("Source", "Variable / Array", "Source variable."),
        CrParamDef("Samples", "Integer > 0", "Number of samples buffered per median calculation."),
        CrParamDef("DataType", "FP2 | IEEE4 | IEEE8", "Storage data type."),
        CrParamDef("DisableVar", "Boolean", "Excludes current scan when True.")
      )
    ),
    CrInstructionDef(
      name = "WindVector",
      category = InstructionCategory.DATA_TABLE,
      summary = "Computes scalar/resultant mean wind speed, unit-vector mean wind direction, and Yamartino standard deviation.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Reps", "Integer >= 1", "Number of wind sensor pairs."),
        CrParamDef("Speed", "Variable", "Wind speed variable."),
        CrParamDef("Direction", "Variable (0..360°)", "Wind direction variable in degrees."),
        CrParamDef("DataType", "FP2 | IEEE4", "Storage data type."),
        CrParamDef("DisableVar", "Boolean", "Excludes current scan when True."),
        CrParamDef("SubInterval", "Integer", "Sub-interval count (0 = single interval over full table period)."),
        CrParamDef("SensorType", "0 | 1 | 2", "0 = Speed/Dir polar, 1 = U/V orthogonal, 2 = Polar + gust."),
        CrParamDef("OutputOpt", "0 | 1 | 2 | 3 | 4", "Controls which vector/scalar components are output.")
      )
    ),
    CrInstructionDef(
      name = "FieldNames",
      category = InstructionCategory.DATA_TABLE,
      summary = "Overrides the auto-generated column names of the immediately preceding DataTable output instruction.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("FieldNamesList", "String (\"Name1,Name2:Units\")", "Comma-separated custom field names (optional :Units suffix).")
      )
    ),

    // --- COMMUNICATIONS & TELEMETRY ---
    CrInstructionDef(
      name = "SerialOpen",
      category = InstructionCategory.COMMUNICATIONS,
      summary = "Opens and configures a serial or RS-232/RS-485/SDM/TCP communications port.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("ComPort", "ComRS232 | ComC1..C7 | ComU1..U11 | ComME", "Serial port identifier or TCP handle."),
        CrParamDef("BaudRate", "Long (e.g. 9600, 115200, -9600)", "Baud rate; negative enables autobaud/special framing."),
        CrParamDef("SerialFormat", "0..27", "Data/parity/stop bits and RS-485/TTL logic format code (0 = 8N1 RS-232, 3 = 8N1 TTL)."),
        CrParamDef("TXDelay", "Integer (uSec)", "Delay before transmitting."),
        CrParamDef("BufferSize", "Integer (Bytes)", "Ring buffer size allocated in memory for incoming serial bytes.")
      )
    ),
    CrInstructionDef(
      name = "SerialOut",
      category = InstructionCategory.COMMUNICATIONS,
      summary = "Transmits a string out of an open serial port and optionally waits for an echo/prompt.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("ComPort", "ComPort", "Open serial port."),
        CrParamDef("OutString", "String", "Text or binary string to transmit."),
        CrParamDef("WaitString", "String", "Expected response substring (\"\" = do not wait)."),
        CrParamDef("NumberTries", "Integer", "Retry count if WaitString is not matched."),
        CrParamDef("TimeOut", "Integer (0.01 sec)", "Timeout per try in hundredths of a second.")
      )
    ),
    CrInstructionDef(
      name = "SerialIn",
      category = InstructionCategory.COMMUNICATIONS,
      summary = "Reads characters from a serial receive buffer into a string variable.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Dest", "String Variable", "Destination string."),
        CrParamDef("ComPort", "ComPort", "Open serial port."),
        CrParamDef("TimeOut", "Integer (0.01 sec)", "Max wait time in hundredths of a second."),
        CrParamDef("TerminationChar", "Integer / String", "ASCII termination character code (e.g. 13 for CR, 10 for LF, or 0)."),
        CrParamDef("MaxNumChars", "Integer", "Maximum characters to read.")
      )
    ),
    CrInstructionDef(
      name = "SerialInRecord",
      category = InstructionCategory.COMMUNICATIONS,
      summary = "Extracts framed data records delimited by begin/end characters from an open serial buffer.",
      loggerCompatibility = "CR1000X, CR6, CR1000, CR300, CR3000",
      parameters = listOf(
        CrParamDef("ComPort", "ComPort", "Open serial port."),
        CrParamDef("Dest", "String Variable", "Destination string for the parsed record."),
        CrParamDef("BeginWord", "Long", "ASCII code of start-of-record byte (0 = ignore)."),
        CrParamDef("NBytes", "Integer", "Fixed byte count to read (0 = use EndWord instead)."),
        CrParamDef("EndWord", "Long", "ASCII code of end-of-record byte (e.g. &H0D0A for CRLF)."),
        CrParamDef("NBytesReturned", "Variable", "Stores actual number of bytes received."),
        CrParamDef("RecordOption", "00 | 01 | 10 | 11", "Controls whether newest/oldest record is read and buffer clearing.")
      )
    ),
    CrInstructionDef(
      name = "SerialClose",
      category = InstructionCategory.COMMUNICATIONS,
      summary = "Closes a serial port and releases its receive buffer.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("ComPort", "ComPort", "Serial port to close.")
      )
    ),
    CrInstructionDef(
      name = "ModbusMaster",
      category = InstructionCategory.COMMUNICATIONS,
      summary = "Polls or writes registers on a Modbus RTU/ASCII/TCP slave device.",
      loggerCompatibility = "CR1000X, CR6, CR1000, CR300, CR3000",
      parameters = listOf(
        CrParamDef("Result", "Variable", "0 = success; >0 = number of failed attempts; <0 = Modbus exception."),
        CrParamDef("ComPort", "ComPort / Socket", "Serial port or TCP socket handle."),
        CrParamDef("BaudRate", "Long", "Serial baud rate (ignored for TCP)."),
        CrParamDef("ModbusAddr", "Integer (1..247)", "Target Modbus slave address."),
        CrParamDef("Function", "1..6 | 15 | 16", "Modbus function code (e.g. 3 = Read Holding Registers, 4 = Read Input Registers)."),
        CrParamDef("Variable", "Variable / Array", "Destination (reads) or source (writes) variable."),
        CrParamDef("Start", "Long (>= 1)", "1-based Modbus register/coil start address."),
        CrParamDef("Length", "Integer", "Number of registers/coils to transfer."),
        CrParamDef("Tries", "Integer", "Number of attempts before reporting failure."),
        CrParamDef("TimeOut", "Integer (0.01 sec)", "Response timeout in 0.01s units."),
        CrParamDef("ModbusOption", "0 | 1 | 2 | 3 (Optional)", "Data encoding (0 = 32-bit float ABCD, 1 = 16-bit int, 2 = CDAB float, etc.).", isOptional = true)
      )
    ),
    CrInstructionDef(
      name = "ModbusSlave",
      category = InstructionCategory.COMMUNICATIONS,
      summary = "Exposes datalogger variables as a Modbus RTU or TCP slave server.",
      loggerCompatibility = "CR1000X, CR6, CR1000, CR300, CR3000",
      parameters = listOf(
        CrParamDef("ComPort", "ComPort / 502", "Serial port or TCP port (502 typical)."),
        CrParamDef("BaudRate", "Long", "Serial baud rate (0 for TCP)."),
        CrParamDef("ModbusAddr", "Integer (1..247)", "Slave address for this datalogger."),
        CrParamDef("ModbusVariable", "Variable / Array", "Public variable array mapped to Modbus registers."),
        CrParamDef("BooleanVariable", "Boolean Array (Optional)", "Array mapped to Modbus coils/discrete inputs.", isOptional = true),
        CrParamDef("ModbusOption", "0 | 1 | 2 (Optional)", "Register byte/word order encoding.", isOptional = true)
      )
    ),
    CrInstructionDef(
      name = "TCPOpen",
      category = InstructionCategory.COMMUNICATIONS,
      summary = "Opens a TCP/IP client connection or listening server socket over Ethernet/PPP/Cellular.",
      loggerCompatibility = "CR1000X, CR6, CR1000 (NL115/NL121), CR300 (Cell/Eth)",
      parameters = listOf(
        CrParamDef("IPAddr", "String", "Target IPv4/IPv6/hostname, or \"\" to listen as server."),
        CrParamDef("Port", "Integer (1..65535)", "TCP port number."),
        CrParamDef("TCPBuffer", "Integer (Bytes)", "Receive buffer size (0 = default)."),
        CrParamDef("Timeout", "Integer (0.01 sec) (Optional)", "Connection timeout.", isOptional = true),
        CrParamDef("Socket", "Variable (Optional)", "Optional socket variable.", isOptional = true)
      )
    ),
    CrInstructionDef(
      name = "EmailRelay",
      category = InstructionCategory.COMMUNICATIONS,
      summary = "Sends an email alert or attached data file using Campbell Scientific's cloud relay or configured SMTP relay.",
      loggerCompatibility = "CR1000X, CR6, CR300",
      parameters = listOf(
        CrParamDef("ToAddr", "String", "Recipient email address(es)."),
        CrParamDef("Subject", "String", "Email subject line."),
        CrParamDef("Message", "String", "Email body text."),
        CrParamDef("ServerResponse", "String Variable", "Stores server status/response string."),
        CrParamDef("Attach", "String (Optional)", "Optional file or table name to attach.", isOptional = true),
        CrParamDef("NumRecs", "Integer (Optional)", "Number of records or format option.", isOptional = true)
      )
    ),
    CrInstructionDef(
      name = "FTPClient",
      category = InstructionCategory.COMMUNICATIONS,
      summary = "Uploads or downloads files or DataTable records to/from an FTP/FTPS/SFTP server.",
      loggerCompatibility = "CR1000X, CR6, CR1000, CR300, CR3000",
      parameters = listOf(
        CrParamDef("IPAddress", "String", "FTP/SFTP server hostname or IP."),
        CrParamDef("UserName", "String", "Account username."),
        CrParamDef("Password", "String", "Account password."),
        CrParamDef("LocalFileName", "String", "Local file or DataTable name."),
        CrParamDef("RemoteFileName", "String", "Destination path/filename on server."),
        CrParamDef("PutGetOption", "Integer", "Transfer mode (e.g. 0 = Put file, 1 = Get file, 8 = Put DataTable CSV/TOA5).")
      )
    ),
    CrInstructionDef(
      name = "HTTPGet",
      category = InstructionCategory.COMMUNICATIONS,
      summary = "Performs an HTTP/HTTPS GET request to a web API or server.",
      loggerCompatibility = "CR1000X, CR6, CR300",
      parameters = listOf(
        CrParamDef("URI", "String", "Target URL."),
        CrParamDef("Response", "String Variable", "Destination string or filename for HTTP response."),
        CrParamDef("Header", "String", "Custom request headers (\"\" for none)."),
        CrParamDef("Timeout", "Integer (0.01 sec) (Optional)", "Request timeout.", isOptional = true)
      )
    ),

    // --- HARDWARE & CONTROL I/O ---
    CrInstructionDef(
      name = "PortSet",
      category = InstructionCategory.HARDWARE_IO,
      summary = "Sets a digital Control or Universal port high (1 / True) or low (0 / False).",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Port", "C1..C8 | U1..U12", "Digital control port to drive."),
        CrParamDef("State", "0 | 1 | Boolean", "1/True sets port high (3.3V/5V); 0/False sets port low (0V).")
      )
    ),
    CrInstructionDef(
      name = "SW12",
      category = InstructionCategory.HARDWARE_IO,
      summary = "Turns a switched 12V power terminal (SW12_1 / SW12_2) on or off to power sensors or modems.",
      loggerCompatibility = "CR1000X, CR6, CR1000, CR300, CR3000, CR800",
      parameters = listOf(
        CrParamDef("SW12Port", "SW12_1 | SW12_2 | 1 | 2", "Switched 12V channel (omitted on single-SW12 loggers like CR1000)."),
        CrParamDef("State", "0 | 1 | Boolean", "1/True = 12V ON; 0/False = OFF.")
      )
    ),
    CrInstructionDef(
      name = "WriteIO",
      category = InstructionCategory.HARDWARE_IO,
      summary = "Writes a bitmask pattern across multiple digital control ports simultaneously.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Mask", "Binary / Integer Mask", "Bitmask specifying which ports are enabled for update."),
        CrParamDef("Source", "Integer / Bitmask", "Bit values (0 or 1) to write to masked ports.")
      )
    ),
    CrInstructionDef(
      name = "ReadIO",
      category = InstructionCategory.HARDWARE_IO,
      summary = "Reads the digital state of multiple control ports into a bitmask variable.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Dest", "Variable (Long)", "Destination variable receiving bit states."),
        CrParamDef("Mask", "Binary / Integer Mask", "Bitmask selecting which ports to read.")
      )
    ),
    CrInstructionDef(
      name = "ExciteV",
      category = InstructionCategory.HARDWARE_IO,
      summary = "Applies a continuous or timed voltage excitation on a VX/EX/U port.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("ExChan", "VX1..VX4 | EX1..EX4 | U1..U12", "Excitation channel."),
        CrParamDef("ExmV", "Float (mV)", "Excitation voltage in millivolts."),
        CrParamDef("Delay", "Integer (uSec)", "Duration to hold excitation before continuing.")
      )
    ),
    CrInstructionDef(
      name = "PWM",
      category = InstructionCategory.HARDWARE_IO,
      summary = "Generates a Pulse-Width Modulated (PWM) square wave on a control port.",
      loggerCompatibility = "CR1000X, CR6, CR1000, CR300, CR3000",
      parameters = listOf(
        CrParamDef("Source", "Float (0.0 .. 1.0)", "Duty cycle fraction (0.0 = 0%, 1.0 = 100%)."),
        CrParamDef("Port", "C1..C8 | U1..U12", "Output control port."),
        CrParamDef("Period", "Float", "PWM period duration."),
        CrParamDef("Units", "uSec | mSec", "Units for Period.")
      )
    ),

    // --- PROCESSING, MATH & STRING ---
    CrInstructionDef(
      name = "Move",
      category = InstructionCategory.PROCESSING,
      summary = "Copies a scalar or block of array values from source to destination.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Dest", "Variable / Array", "Destination starting element."),
        CrParamDef("DestOffset", "Integer", "Index step in Dest (usually 1)."),
        CrParamDef("Source", "Variable / Array / Constant", "Source starting element."),
        CrParamDef("SourceOffset", "Integer", "Index step in Source (1 = copy elements, 0 = fill Dest with single Source)."),
        CrParamDef("Reps", "Integer >= 1", "Number of elements to move.")
      )
    ),
    CrInstructionDef(
      name = "AvgSpa",
      category = InstructionCategory.PROCESSING,
      summary = "Computes the spatial average across elements of an array in a single scan.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Dest", "Variable", "Variable to store spatial average."),
        CrParamDef("Swath", "Integer >= 1", "Number of array elements to average."),
        CrParamDef("Source", "Array", "Starting element of source array.")
      )
    ),
    CrInstructionDef(
      name = "MaxSpa",
      category = InstructionCategory.PROCESSING,
      summary = "Finds the maximum value and its index across an array swath.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Dest", "Array(2)", "2-element array: Dest(1)=Max Value, Dest(2)=1-based index."),
        CrParamDef("Swath", "Integer >= 1", "Number of array elements to inspect."),
        CrParamDef("Source", "Array", "Starting element of source array.")
      )
    ),
    CrInstructionDef(
      name = "MinSpa",
      category = InstructionCategory.PROCESSING,
      summary = "Finds the minimum value and its index across an array swath.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Dest", "Array(2)", "2-element array: Dest(1)=Min Value, Dest(2)=1-based index."),
        CrParamDef("Swath", "Integer >= 1", "Number of array elements to inspect."),
        CrParamDef("Source", "Array", "Starting element of source array.")
      )
    ),
    CrInstructionDef(
      name = "SplitStr",
      category = InstructionCategory.PROCESSING,
      summary = "Parses numeric values or substrings out of a formatted text string (ideal for NMEA/serial sensor strings).",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("Dest", "Variable / Array", "Destination array for parsed values."),
        CrParamDef("SearchString", "String", "Input string to parse."),
        CrParamDef("FilterString", "String", "Delimiter or match token (\"\" = extract all numbers)."),
        CrParamDef("NumVals", "Integer", "Number of values/fields to extract."),
        CrParamDef("SplitOption", "0..7", "Parsing mode (0 = numbers after FilterString, 5 = CSV strings between delimiters, etc.).")
      )
    ),
    CrInstructionDef(
      name = "Sprintf",
      category = InstructionCategory.PROCESSING,
      summary = "Formats variables into a C-style formatted string.",
      loggerCompatibility = "CR1000X, CR6, CR1000, CR300, CR3000",
      parameters = listOf(
        CrParamDef("Dest", "String Variable", "Destination string."),
        CrParamDef("Format", "String", "Format specification (e.g. \"Temp=%.2f C\")."),
        CrParamDef("Args...", "Variables / Expressions", "One or more values matching format specifiers.")
      )
    ),

    // --- FILE & SYSTEM UTILITY ---
    CrInstructionDef(
      name = "FileOpen",
      category = InstructionCategory.FILE_UTILITY,
      summary = "Opens a file on CPU:, CRD:, or USR: drives for reading or writing.",
      loggerCompatibility = "CR1000X, CR6, CR1000, CR300, CR3000",
      parameters = listOf(
        CrParamDef("FileName", "String", "Drive and file path (e.g. \"CRD:log.txt\")."),
        CrParamDef("Mode", "\"r\" | \"w\" | \"a\" | \"rb\" | \"wb\" | \"ab\"", "File access mode (read, write, append, binary)."),
        CrParamDef("Offset", "Long", "Byte offset (0 = start; -1 = end).")
      )
    ),
    CrInstructionDef(
      name = "FileWrite",
      category = InstructionCategory.FILE_UTILITY,
      summary = "Writes text or binary data to an open file handle.",
      loggerCompatibility = "CR1000X, CR6, CR1000, CR300, CR3000",
      parameters = listOf(
        CrParamDef("FileHandle", "Long", "Handle returned by FileOpen."),
        CrParamDef("Data", "String / Array", "Data to write."),
        CrParamDef("Length", "Long", "Number of bytes to write (0 = full string length).")
      )
    ),
    CrInstructionDef(
      name = "FileClose",
      category = InstructionCategory.FILE_UTILITY,
      summary = "Flushes and closes an open file handle.",
      loggerCompatibility = "CR1000X, CR6, CR1000, CR300, CR3000",
      parameters = listOf(
        CrParamDef("FileHandle", "Long", "Handle returned by FileOpen.")
      )
    ),
    CrInstructionDef(
      name = "SetSetting",
      category = InstructionCategory.FILE_UTILITY,
      summary = "Programmatically modifies a datalogger Settings Table parameter.",
      loggerCompatibility = "CR1000X, CR6, CR300",
      parameters = listOf(
        CrParamDef("SettingName", "String", "Exact setting key name (e.g. \"PakBusAddress\")."),
        CrParamDef("Value", "String / Number", "New setting value.")
      )
    ),
    CrInstructionDef(
      name = "Calibrate",
      category = InstructionCategory.FILE_UTILITY,
      summary = "Performs field zero/span calibration on a measurement channel and saves multipliers/offsets.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = listOf(
        CrParamDef("CalVal", "Variable", "Stores calculated multiplier or offset."),
        CrParamDef("CalReps", "Integer", "Number of calibration channels."),
        CrParamDef("CalType", "0 | 1 | 2", "0 = Zero/Offset, 1 = Gain/Multiplier, 2 = Two-point."),
        CrParamDef("RefVal", "Float", "Known physical reference standard value.")
      )
    ),
    CrInstructionDef(
      name = "PreserveVariables",
      category = InstructionCategory.FILE_UTILITY,
      summary = "Retains Public and Dim variable values across power cycles or program restarts.",
      loggerCompatibility = "All CRBasic loggers",
      parameters = emptyList()
    )
  )

  private val byLowerName: Map<String, CrInstructionDef> =
    instructions.associateBy { it.name.lowercase() }

  fun find(name: String): CrInstructionDef? = byLowerName[name.lowercase()]

  fun allInstructions(): List<CrInstructionDef> = instructions
}
