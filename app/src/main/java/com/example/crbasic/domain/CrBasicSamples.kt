package com.example.crbasic.domain

data class SampleScript(
  val id: String,
  val fileName: String,
  val subtitle: String,
  val content: String
)

object CrBasicSamples {
  val all: List<SampleScript> = listOf(
    SampleScript(
      id = "sample_cr1x_met",
      fileName = "AlpineMetStation_CR1X.CR1X",
      subtitle = "CR1000X meteorological station with DataTables, SDI-12, WindVector & Subroutines",
      content = """
'=============================================================================
' Campbell Scientific CR1000X Meteorological Monitoring Program
' Station: Alpine Ridge Met Tower (Elev. 2,480 m)
' Sensors: 107 Temp, HygroVUE10 (SDI-12), RM Young Wind Monitor, TE525 Rain
'=============================================================================

SequentialMode
AngleDegrees
PreserveVariables

'--- Constants & Calibration Multipliers ---
Const SCAN_INTERVAL = 5
Const RAIN_MM_PER_TIP = 0.254
Const PYRANOMETER_MULT = 100.0
Const LOW_BATT_THRESH = 11.6

'--- Public Monitored Variables ---
Public PTemp_C : Units PTemp_C = DegC
Public BattV : Units BattV = Volts
Public AirTemp_C : Units AirTemp_C = DegC
Public Pyran_Wm2 : Units Pyran_Wm2 = W/m2
Public WindSpd_ms : Units WindSpd_ms = m/s
Public WindDir_deg : Units WindDir_deg = Deg
Public Rain_mm : Units Rain_mm = mm
Public SDI_Data(2)
Public LowBatteryFlag As Boolean
Public VaporPress_kPa : Units VaporPress_kPa = kPa

Alias SDI_Data(1) = HygroTemp_C : Units HygroTemp_C = DegC
Alias SDI_Data(2) = RelHumidity : Units RelHumidity = pct

Dim ModbusResult As Long
Dim ModbusRegs(4)

'--- Output Data Tables ---
DataTable (HourlyMet, True, -1)
  DataInterval (0, 60, Min, 10)
  CardOut (0, -1)
  Sample (1, BattV, FP2)
  Minimum (1, BattV, FP2, False, True)
  Average (1, AirTemp_C, FP2, False)
  Maximum (1, AirTemp_C, FP2, False, True)
  Minimum (1, AirTemp_C, FP2, False, True)
  Average (1, RelHumidity, FP2, False)
  Average (1, Pyran_Wm2, IEEE4, False)
  WindVector (1, WindSpd_ms, WindDir_deg, FP2, False, 0, 0, 0)
  FieldNames ("WS_ms_Avg,WS_ms_Rslt,WD_deg_Rslt,WD_deg_StdDev")
  Totalize (1, Rain_mm, FP2, False)
EndTable

DataTable (DailySummary, True, -1)
  DataInterval (0, 1, Day, 10)
  Average (1, AirTemp_C, FP2, False)
  Maximum (1, AirTemp_C, FP2, False, True)
  Minimum (1, AirTemp_C, FP2, False, True)
  Totalize (1, Rain_mm, IEEE4, False)
EndTable

'--- User Functions & Subroutines ---
Function CalcSatVaporPress(TempC As Float) As Float
  ' Magnus-Tetens saturation vapor pressure (kPa)
  CalcSatVaporPress = 0.61078 * EXP((17.27 * TempC) / (TempC + 237.3))
EndFunction

Sub UpdatePowerStatus(Voltage As Float, Threshold As Float, ByRef AlarmFlag As Boolean)
  If Voltage < Threshold Then
    AlarmFlag = True
    SW12 (SW12_2, 0)
  Else
    AlarmFlag = False
    SW12 (SW12_2, 1)
  EndIf
EndSub

'--- Main Program Execution ---
BeginProg
  Scan (SCAN_INTERVAL, Sec, 3, 0)
    PanelTemp (PTemp_C, _60Hz)
    Battery (BattV)

    ' Thermistor temperature & differential pyranometer
    Therm107 (AirTemp_C, 1, SE1, VX1, 0, _60Hz, 1.0, 0.0)
    VoltDiff (Pyran_Wm2, 1, mV200, Diff2, True, 0, _60Hz, PYRANOMETER_MULT, 0.0)
    If Pyran_Wm2 < 0 Then Pyran_Wm2 = 0

    ' Anemometer & Tipping Bucket Rain Gauge
    PulseCount (WindSpd_ms, 1, P1, 1, 1, 0.098, 0.0)
    VoltSe (WindDir_deg, 1, mV2500, SE5, True, 0, _60Hz, 0.144, 0.0)
    PulseCount (Rain_mm, 1, P2, 2, 0, RAIN_MM_PER_TIP, 0.0)

    ' Smart SDI-12 HygroVUE10 Temp/RH probe every 15 seconds
    If IfTime (0, 15, Sec) Then
      SDI12Recorder (SDI_Data(), C1, "0", "M!", 1.0, 0.0)
      VaporPress_kPa = CalcSatVaporPress(HygroTemp_C) * (RelHumidity / 100.0)
    EndIf

    Call UpdatePowerStatus(BattV, LOW_BATT_THRESH, LowBatteryFlag)

    CallTable HourlyMet
    CallTable DailySummary
  NextScan

  SlowSequence
  Scan (1, Min, 1, 0)
    ' Poll external Modbus solar charge controller over RS-485
    ModbusMaster (ModbusResult, ComC5, 19200, 1, 3, ModbusRegs(), 100, 4, 3, 100, 0)
    If TimeIntoInterval (0, 6, Hr) Then
      FTPClient ("192.168.10.45", "logger_upload", "secret", "HourlyMet", "alpine_hourly.dat", 8)
    EndIf
  NextScan
  EndSequence
EndProg
      """.trimIndent()
    ),
    SampleScript(
      id = "sample_cr6_hydro",
      fileName = "RiverGauge_Telemetry.CR6",
      subtitle = "CR6 hydrological stage, turbidity SDI-12, full bridge & email alerts",
      content = """
'=============================================================================
' Campbell Scientific CR6 Hydrological Monitoring & Telemetry
' Universal Channels (U1-U12) + SDI-12 + Serial Radar + Email Alerts
'=============================================================================

#Const ENABLE_ALERTS = 1

Public PTemp_C : Units PTemp_C = DegC
Public BattV : Units BattV = Volts
Public Stage_m : Units Stage_m = m
Public Discharge_cfs : Units Discharge_cfs = cfs
Public Turbidity_NTU : Units Turbidity_NTU = NTU
Public WaterTemp_C : Units WaterTemp_C = DegC
Public BridgeStrain_mVV

Public SondeVals(3)
Public RadarString As String * 64
Public RadarBytes As Long
Public AlertStatus As String * 64
Public AlertSent As Boolean

Dim i As Long
Dim RawSamples(5)
Dim FilteredStage As Float

DataTable (Streamflow_15Min, True, -1)
  DataInterval (0, 15, Min, 5)
  CardOut (0, 50000)
  Sample (1, BattV, FP2)
  Average (1, Stage_m, IEEE4, False)
  Maximum (1, Stage_m, IEEE4, False, True)
  Average (1, Discharge_cfs, IEEE4, False)
  Median (1, Turbidity_NTU, 15, FP2, False)
  Average (1, WaterTemp_C, FP2, False)
EndTable

Function ComputeRatingCurve(StageMeters As Float) As Float
  ' Stage-discharge rating power curve Q = C * (h - h0)^b
  Dim EffectiveHead As Float
  EffectiveHead = StageMeters - 0.12
  If EffectiveHead <= 0 Then
    ComputeRatingCurve = 0.0
  Else
    ComputeRatingCurve = 18.45 * (EffectiveHead ^ 1.72)
  EndIf
EndFunction

BeginProg
  SerialOpen (ComU7, 9600, 3, 0, 256)

  Scan (10, Sec, 2, 0)
    PanelTemp (PTemp_C, 60)
    Battery (BattV)

    ' Read 5 rapid stage samples on U1 and compute spatial average
    For i = 1 To 5
      VoltSe (RawSamples(i), 1, mV5000, U1, True, 0, 15000, 0.002, 0.0)
      Delay (0, 20, mSec)
    Next i
    AvgSpa (FilteredStage, 5, RawSamples(1))
    Stage_m = FilteredStage
    Discharge_cfs = ComputeRatingCurve(Stage_m)

    ' Full-bridge scour transducer on U3/U4 with U5 excitation
    BrFull (BridgeStrain_mVV, 1, mV200, U3, U5, 1, 2500, True, True, 0, 60, 1.0, 0.0)

    ' SDI-12 multi-parameter water quality sonde on U11
    If TimeIntoInterval (0, 1, Min) Then
      SDI12Recorder (SondeVals(), U11, "0", "M!", 1.0, 0.0)
      WaterTemp_C = SondeVals(1)
      Turbidity_NTU = SondeVals(2)
    EndIf

    ' Read ASCII serial radar sensor
    SerialInRecord (ComU7, RadarString, &H02, 0, &H0D0A, RadarBytes, 01)

    #If ENABLE_ALERTS = 1 Then
      If Stage_m > 3.50 And Not AlertSent Then
        Sprintf (AlertStatus, "FLOOD ALERT: Stage=%.2f m, Flow=%.1f cfs", Stage_m, Discharge_cfs)
        EmailRelay ("hydro-ops@example.org", "CR6 Flood Threshold", AlertStatus, AlertStatus)
        AlertSent = True
      ElseIf Stage_m < 3.10 Then
        AlertSent = False
      EndIf
    #EndIf

    CallTable Streamflow_15Min
  NextScan
EndProg
      """.trimIndent()
    )
  )

  fun findById(id: String): SampleScript? = all.firstOrNull { it.id == id }
}
