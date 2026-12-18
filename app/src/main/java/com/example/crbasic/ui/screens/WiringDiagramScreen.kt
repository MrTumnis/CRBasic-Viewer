package com.example.crbasic.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Cable
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.crbasic.domain.CrBasicWiringExtractor
import com.example.crbasic.model.PortBank
import com.example.crbasic.model.PortNode
import com.example.crbasic.model.SensorNode
import com.example.crbasic.model.SignalRole
import com.example.crbasic.model.ThemeMode
import com.example.crbasic.model.WiringConnection
import com.example.crbasic.model.WiringMap
import com.example.crbasic.ui.components.LoggerBadge
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSyntaxPalette
import com.example.ui.theme.SyntaxPalette
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WiringDiagramScreen(
  documentTitle: String,
  wiringMap: WiringMap,
  themeMode: ThemeMode,
  onBack: () -> Unit,
  onJumpToLine: (Int) -> Unit,
  onToggleTheme: () -> Unit
) {
  BackHandler { onBack() }

  val syntax = LocalSyntaxPalette.current
  val clipboard = LocalClipboardManager.current
  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  var selectedBank by remember { mutableStateOf<PortBank?>(null) }
  var selectedSensorId by remember { mutableStateOf<String?>(null) }
  var selectedPortId by remember { mutableStateOf<String?>(null) }

  val availableBanks = remember(wiringMap) {
    wiringMap.ports.map { it.bank }.distinct()
  }

  val filteredPorts = remember(wiringMap, selectedBank) {
    if (selectedBank == null) wiringMap.ports
    else wiringMap.ports.filter { it.bank == selectedBank }
  }
  val visiblePortIds = remember(filteredPorts) {
    filteredPorts.map { it.id }.toSet()
  }
  val filteredSensors = remember(wiringMap, selectedBank, visiblePortIds) {
    if (selectedBank == null) wiringMap.sensors
    else wiringMap.sensors.filter { sensor ->
      sensor.connections.any { it.portId in visiblePortIds }
    }
  }
  val filteredConnections = remember(wiringMap, filteredSensors, visiblePortIds) {
    val sensorIds = filteredSensors.map { it.id }.toSet()
    wiringMap.connections.filter { it.sensorId in sensorIds && it.portId in visiblePortIds }
  }

  val highlightedSensorIds = remember(selectedSensorId, selectedPortId, filteredConnections) {
    when {
      selectedSensorId != null -> setOf(selectedSensorId!!)
      selectedPortId != null -> filteredConnections
        .filter { it.portId == selectedPortId }
        .map { it.sensorId }
        .toSet()
      else -> emptySet()
    }
  }

  val highlightedPortIds = remember(selectedSensorId, selectedPortId, filteredConnections) {
    when {
      selectedPortId != null -> setOf(selectedPortId!!)
      selectedSensorId != null -> filteredConnections
        .filter { it.sensorId == selectedSensorId }
        .map { it.portId }
        .toSet()
      else -> emptySet()
    }
  }

  val hasSelection = selectedSensorId != null || selectedPortId != null

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = syntax.codeBackground,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      TopAppBar(
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("wiring_back_button")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.wiring_back_cd)
            )
          }
        },
        title = {
          Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
              LoggerBadge(loggerType = wiringMap.loggerType)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.wiring_map_title),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            Text(
              text = "$documentTitle • ${wiringMap.sensors.size} devices → ${wiringMap.ports.size} ports",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        },
        actions = {
          IconButton(
            onClick = {
              val checklist = CrBasicWiringExtractor.formatAsChecklist(documentTitle, wiringMap)
              clipboard.setText(AnnotatedString(checklist))
              scope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.copied_to_clipboard))
              }
            },
            modifier = Modifier.testTag("wiring_copy_button")
          ) {
            Icon(
              imageVector = Icons.Outlined.ContentCopy,
              contentDescription = stringResource(R.string.wiring_copy_summary_cd)
            )
          }
          IconButton(
            onClick = onToggleTheme,
            modifier = Modifier.testTag("wiring_theme_toggle")
          ) {
            Icon(
              imageVector = if (themeMode == ThemeMode.DARK_IDE) {
                Icons.Outlined.LightMode
              } else {
                Icons.Outlined.DarkMode
              },
              contentDescription = stringResource(R.string.toggle_theme_cd)
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.surface
        )
      )
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .navigationBarsPadding()
    ) {
      if (wiringMap.sensors.isEmpty()) {
        EmptyWiringState(modifier = Modifier.fillMaxSize())
      } else {
        // Bank filter chips + signal color legend
        Surface(color = MaterialTheme.colorScheme.surface) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              FilterChip(
                selected = selectedBank == null,
                onClick = {
                  selectedBank = null
                  selectedSensorId = null
                  selectedPortId = null
                },
                label = { Text("All (${wiringMap.ports.size})") }
              )
              availableBanks.forEach { bank ->
                val count = wiringMap.ports.count { it.bank == bank }
                FilterChip(
                  selected = selectedBank == bank,
                  onClick = {
                    selectedBank = if (selectedBank == bank) null else bank
                    selectedSensorId = null
                    selectedPortId = null
                  },
                  label = { Text("${bank.shortLabel} ($count)") }
                )
              }
            }

            WireLegendStrip(syntax = syntax)
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
          }
        }

        // Scrollable Schematic Diagram
        val containerCoords = remember { mutableStateOf<LayoutCoordinates?>(null) }
        val sensorCoords = remember { mutableStateMapOf<String, LayoutCoordinates>() }
        val portCoords = remember { mutableStateMapOf<String, LayoutCoordinates>() }

        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .onGloballyPositioned { containerCoords.value = it }
          ) {
            // Wire Trace Canvas
            Canvas(modifier = Modifier.matchParentSize()) {
              val parent = containerCoords.value
              if (parent == null || !parent.isAttached) return@Canvas

              // Group outgoing connections by sensor so multi-wire sensors fan out cleanly
              val connsBySensor = filteredConnections.groupBy { it.sensorId }

              for ((sensorId, sensorConns) in connsBySensor) {
                val sCoord = sensorCoords[sensorId] ?: continue
                if (!sCoord.isAttached) continue
                val sRect = parent.localBoundingBoxOf(sCoord, clipBounds = false)

                sensorConns.forEachIndexed { idx, conn ->
                  val pCoord = portCoords[conn.portId] ?: return@forEachIndexed
                  if (!pCoord.isAttached) return@forEachIndexed
                  val pRect = parent.localBoundingBoxOf(pCoord, clipBounds = false)

                  val isHighlighted = !hasSelection ||
                    (conn.sensorId in highlightedSensorIds && conn.portId in highlightedPortIds)

                  val spreadOffset = if (sensorConns.size <= 1) {
                    0f
                  } else {
                    val span = (sRect.height * 0.42f).coerceAtMost(24.dp.toPx())
                    val step = span / (sensorConns.size - 1)
                    -span / 2f + idx * step
                  }

                  val start = Offset(sRect.right, sRect.center.y + spreadOffset)
                  val end = Offset(pRect.left, pRect.center.y)
                  val wireColor = roleColor(conn.role, syntax)
                  val alpha = if (isHighlighted) 0.95f else 0.16f
                  val strokeWidth = if (hasSelection && isHighlighted) 3.5.dp.toPx() else 2.dp.toPx()

                  val dx = (end.x - start.x).coerceAtLeast(24.dp.toPx())
                  val path = Path().apply {
                    moveTo(start.x, start.y)
                    cubicTo(
                      start.x + dx * 0.52f, start.y,
                      end.x - dx * 0.52f, end.y,
                      end.x, end.y
                    )
                  }

                  if (hasSelection && isHighlighted) {
                    drawPath(
                      path = path,
                      color = wireColor.copy(alpha = 0.22f),
                      style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                    )
                  }

                  drawPath(
                    path = path,
                    color = wireColor.copy(alpha = alpha),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                  )

                  drawCircle(
                    color = wireColor.copy(alpha = alpha),
                    radius = if (hasSelection && isHighlighted) 4.dp.toPx() else 3.dp.toPx(),
                    center = start
                  )
                  drawCircle(
                    color = wireColor.copy(alpha = alpha),
                    radius = if (hasSelection && isHighlighted) 4.dp.toPx() else 3.dp.toPx(),
                    center = end
                  )
                }
              }
            }

            // Left Sensor Column + Center Trace Space + Right Terminal Block
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
              verticalAlignment = Alignment.Top
            ) {
              // Sensors Column
              Column(
                modifier = Modifier.weight(0.45f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Text(
                  text = "SENSORS & DEVICES",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                )
                filteredSensors.forEach { sensor ->
                  val isSelected = sensor.id == selectedSensorId
                  val isRelated = !hasSelection || sensor.id in highlightedSensorIds
                  SensorSchematicCard(
                    sensor = sensor,
                    isSelected = isSelected,
                    isDimmed = hasSelection && !isRelated,
                    syntax = syntax,
                    onClick = {
                      selectedPortId = null
                      selectedSensorId = if (selectedSensorId == sensor.id) null else sensor.id
                    },
                    modifier = Modifier
                      .fillMaxWidth()
                      .onGloballyPositioned { sensorCoords[sensor.id] = it }
                  )
                }
              }

              // Center Wiring Harness Space
              Spacer(modifier = Modifier.weight(0.17f))

              // Logger Terminal Strip Column
              Column(
                modifier = Modifier.weight(0.38f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Text(
                  text = "${wiringMap.loggerType.badge} TERMINALS",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                )

                val groupedPorts = remember(filteredPorts) {
                  filteredPorts.groupBy { it.bank }
                }

                groupedPorts.forEach { (bank, portsInBank) ->
                  Text(
                    text = bank.shortLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                  )
                  portsInBank.forEach { port ->
                    val wireCount = filteredConnections.count { it.portId == port.id }
                    val primaryRole = filteredConnections.firstOrNull { it.portId == port.id }?.role
                      ?: SignalRole.SIGNAL
                    val isSelected = port.id == selectedPortId
                    val isRelated = !hasSelection || port.id in highlightedPortIds
                    TerminalPinCard(
                      port = port,
                      wireCount = wireCount,
                      pinColor = roleColor(primaryRole, syntax),
                      isSelected = isSelected,
                      isDimmed = hasSelection && !isRelated,
                      onClick = {
                        selectedSensorId = null
                        selectedPortId = if (selectedPortId == port.id) null else port.id
                      },
                      modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { portCoords[port.id] = it }
                    )
                  }
                }
              }
            }
          }
        }

        // Bottom Selection Detail Bar (or helpful hint)
        val selectedSensor = filteredSensors.firstOrNull { it.id == selectedSensorId }
        val selectedPort = filteredPorts.firstOrNull { it.id == selectedPortId }

        AnimatedVisibility(visible = selectedSensor != null || selectedPort != null) {
          when {
            selectedSensor != null -> {
              SelectedSensorDetailCard(
                sensor = selectedSensor,
                portsById = wiringMap.ports.associateBy { it.id },
                syntax = syntax,
                onJumpToLine = { onJumpToLine(selectedSensor.lineIndex) },
                onClear = { selectedSensorId = null }
              )
            }
            selectedPort != null -> {
              val connected = filteredConnections.filter { it.portId == selectedPort.id }
              val sensorsById = wiringMap.sensors.associateBy { it.id }
              SelectedPortDetailCard(
                port = selectedPort,
                connections = connected,
                sensorsById = sensorsById,
                syntax = syntax,
                onJumpToSensor = { sensor -> onJumpToLine(sensor.lineIndex) },
                onClear = { selectedPortId = null }
              )
            }
          }
        }

        if (!hasSelection) {
          Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = stringResource(R.string.wiring_tap_hint),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
          }
        }
      }
    }
  }
}

@Composable
private fun WireLegendStrip(syntax: SyntaxPalette) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .horizontalScroll(rememberScrollState())
      .padding(horizontal = 14.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.spacedBy(14.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    LegendDot(color = syntax.keyword, label = "Signal (SE/Diff)")
    LegendDot(color = syntax.instruction, label = "Excitation (VX/IX)")
    LegendDot(color = syntax.userRoutine, label = "Pulse (P)")
    LegendDot(color = syntax.stringLiteral, label = "Control / SDI-12")
    LegendDot(color = syntax.preprocessor, label = "Comms / SW12")
  }
}

@Composable
private fun LegendDot(color: Color, label: String) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier = Modifier
        .size(9.dp)
        .background(color, CircleShape)
    )
    Spacer(modifier = Modifier.width(5.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
  }
}

@Composable
private fun SensorSchematicCard(
  sensor: SensorNode,
  isSelected: Boolean,
  isDimmed: Boolean,
  syntax: SyntaxPalette,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val borderColor = if (isSelected) {
    MaterialTheme.colorScheme.primary
  } else {
    MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
  }

  Surface(
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
    modifier = modifier
      .alpha(if (isDimmed) 0.45f else 1f)
      .clickable(onClick = onClick)
      .testTag("wiring_sensor_${sensor.id}")
  ) {
    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = sensor.name,
          style = MaterialTheme.typography.titleMedium.copy(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
          ),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f)
        )
        if (!sensor.units.isNullOrBlank()) {
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = sensor.units,
            style = MaterialTheme.typography.labelSmall,
            color = syntax.constant,
            maxLines = 1
          )
        }
      }
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = "${sensor.instruction} • L${sensor.lineIndex + 1}",
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
        color = syntax.instruction,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      if (sensor.aliases.isNotEmpty()) {
        Text(
          text = "→ ${sensor.aliases.joinToString(", ")}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }
}

@Composable
private fun TerminalPinCard(
  port: PortNode,
  wireCount: Int,
  pinColor: Color,
  isSelected: Boolean,
  isDimmed: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val borderColor = if (isSelected) {
    MaterialTheme.colorScheme.primary
  } else {
    MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
  }

  Surface(
    shape = RoundedCornerShape(8.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
    modifier = modifier
      .alpha(if (isDimmed) 0.45f else 1f)
      .clickable(onClick = onClick)
      .testTag("wiring_port_${port.id}")
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      // Screw-terminal visual circle
      Box(
        modifier = Modifier
          .size(12.dp)
          .border(2.dp, pinColor, CircleShape)
          .background(pinColor.copy(alpha = 0.25f), CircleShape)
      )
      Spacer(modifier = Modifier.width(8.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = port.label,
          style = MaterialTheme.typography.labelLarge.copy(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
          ),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        val meta = buildString {
          if (!port.subLabel.isNullOrBlank()) append(port.subLabel)
          if (wireCount > 1) {
            if (isNotEmpty()) append(" • ")
            append("$wireCount wires")
          }
        }
        if (meta.isNotEmpty()) {
          Text(
            text = meta,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
    }
  }
}

@Composable
private fun SelectedSensorDetailCard(
  sensor: SensorNode,
  portsById: Map<String, PortNode>,
  syntax: SyntaxPalette,
  onJumpToLine: () -> Unit,
  onClear: () -> Unit
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 6.dp,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("wiring_detail_card")
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = sensor.name + (sensor.units?.let { " ($it)" } ?: ""),
            style = MaterialTheme.typography.titleMedium.copy(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold
            )
          )
          Text(
            text = "${sensor.instruction} • ${sensor.summary}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        IconButton(onClick = onClear) {
          Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = stringResource(R.string.close_search_cd)
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      sensor.connections.forEach { conn ->
        val port = portsById[conn.portId]
        val color = roleColor(conn.role, syntax)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .size(10.dp)
              .background(color, CircleShape)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "${conn.role.label} → ${port?.label ?: conn.portId}",
            style = MaterialTheme.typography.bodyMedium.copy(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.SemiBold
            ),
            color = color
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = conn.detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Button(
        onClick = onJumpToLine,
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("wiring_jump_line_button")
      ) {
        Icon(
          imageVector = Icons.Rounded.Code,
          contentDescription = null,
          modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = stringResource(R.string.wiring_jump_to_line, sensor.lineIndex + 1))
      }
    }
  }
}

@Composable
private fun SelectedPortDetailCard(
  port: PortNode,
  connections: List<WiringConnection>,
  sensorsById: Map<String, SensorNode>,
  syntax: SyntaxPalette,
  onJumpToSensor: (SensorNode) -> Unit,
  onClear: () -> Unit
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 6.dp,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("wiring_detail_card")
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Terminal ${port.label}",
            style = MaterialTheme.typography.titleMedium.copy(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold
            )
          )
          Text(
            text = "${port.bank.label}${port.subLabel?.let { " • $it" }.orEmpty()}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        IconButton(onClick = onClear) {
          Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = stringResource(R.string.close_search_cd)
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      connections.forEach { conn ->
        val sensor = sensorsById[conn.sensorId] ?: return@forEach
        val color = roleColor(conn.role, syntax)
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clickable { onJumpToSensor(sensor) }
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(9.dp)
                .background(color, CircleShape)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "${sensor.name} (${sensor.instruction})",
              style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
              modifier = Modifier.weight(1f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "L${sensor.lineIndex + 1}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary
            )
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyWiringState(modifier: Modifier = Modifier) {
  Box(
    modifier = modifier.padding(24.dp),
    contentAlignment = Alignment.Center
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Icon(
        imageVector = Icons.Outlined.Cable,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(48.dp)
      )
      Text(
        text = stringResource(R.string.wiring_empty_title),
        style = MaterialTheme.typography.titleMedium
      )
      Text(
        text = stringResource(R.string.wiring_empty_body),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

private fun roleColor(role: SignalRole, syntax: SyntaxPalette): Color = when (role) {
  SignalRole.SIGNAL -> syntax.keyword
  SignalRole.EXCITATION -> syntax.instruction
  SignalRole.PULSE -> syntax.userRoutine
  SignalRole.SDI12_BUS, SignalRole.ENABLE, SignalRole.CLOCK, SignalRole.RESET -> syntax.stringLiteral
  SignalRole.COMMS, SignalRole.POWER -> syntax.preprocessor
}
