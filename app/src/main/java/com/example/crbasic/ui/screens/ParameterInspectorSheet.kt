package com.example.crbasic.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.crbasic.model.InspectedArgument
import com.example.crbasic.model.InspectedCallSite
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSyntaxPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParameterInspectorSheet(
  callSite: InspectedCallSite,
  onDismiss: () -> Unit,
  onCopied: () -> Unit
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val clipboard = LocalClipboardManager.current
  val syntax = LocalSyntaxPalette.current

  val categoryLabel = callSite.builtInDef?.category?.label
    ?: if (callSite.userRoutineDef?.isFunction == true) "User Function" else "User Subroutine"

  val summaryText = callSite.builtInDef?.summary
    ?: callSite.userRoutineDef?.let { def ->
      val kind = if (def.isFunction) "Function" else "Subroutine"
      val ret = def.returnType?.let { " returning $it" }.orEmpty()
      "User-defined $kind declared on line ${def.lineIndex + 1}$ret."
    }.orEmpty()

  val compatibilityText = callSite.builtInDef?.loggerCompatibility
    ?: "Defined inside current CRBasic script"

  val signatureLine = when {
    callSite.builtInDef != null -> {
      val paramNames = callSite.builtInDef.parameters.joinToString(", ") {
        if (it.isOptional) "[${it.name}]" else it.name
      }
      if (paramNames.isEmpty()) callSite.symbolName else "${callSite.symbolName} ($paramNames)"
    }
    callSite.userRoutineDef != null -> callSite.userRoutineDef.rawSignature
    else -> callSite.symbolName
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    modifier = Modifier.testTag("parameter_inspector_sheet")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(bottom = 12.dp)
    ) {
      // Header
      Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.secondaryContainer
          ) {
            Text(
              text = categoryLabel,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
          ) {
            Text(
              text = "Line ${callSite.lineIndex + 1}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = callSite.symbolName,
          style = MaterialTheme.typography.headlineMedium.copy(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
          ),
          color = syntax.instruction
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
          text = summaryText,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
          text = compatibilityText,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Syntax Signature Box
        Text(
          text = stringResource(R.string.parameter_inspector_syntax),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = syntax.codeBackground,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = signatureLine,
            style = MaterialTheme.typography.bodySmall.copy(
              fontFamily = JetBrainsMonoFamily,
              fontSize = 12.sp,
              lineHeight = 18.sp
            ),
            color = syntax.plainText,
            modifier = Modifier
              .horizontalScroll(rememberScrollState())
              .padding(horizontal = 12.dp, vertical = 10.dp)
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          OutlinedButton(
            onClick = {
              clipboard.setText(AnnotatedString(callSite.rawCallText))
              onCopied()
            },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f)
          ) {
            Icon(
              imageVector = Icons.Outlined.ContentCopy,
              contentDescription = null,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.parameter_inspector_copy_call),
              style = MaterialTheme.typography.labelLarge
            )
          }

          OutlinedButton(
            onClick = {
              clipboard.setText(AnnotatedString(signatureLine))
              onCopied()
            },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f)
          ) {
            Icon(
              imageVector = Icons.Outlined.ContentCopy,
              contentDescription = null,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.parameter_inspector_copy_sig),
              style = MaterialTheme.typography.labelLarge
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
      HorizontalDivider()

      if (callSite.matchedArguments.isEmpty()) {
        Text(
          text = "This instruction takes no parameters.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(20.dp)
        )
      } else {
        Text(
          text = stringResource(R.string.parameter_inspector_parameters, callSite.matchedArguments.size),
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
        )

        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 360.dp),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          items(callSite.matchedArguments, key = { it.index }) { arg ->
            ParameterRowCard(
              arg = arg,
              onClick = {
                val snippet = if (!arg.passedValue.isNullOrBlank()) {
                  "${arg.paramDef.name} = ${arg.passedValue}"
                } else {
                  arg.paramDef.name
                }
                clipboard.setText(AnnotatedString(snippet))
                onCopied()
              }
            )
          }

          if (callSite.extraArguments.isNotEmpty()) {
            item {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Text(
                    text = "Additional Arguments (${callSite.extraArguments.size})",
                    style = MaterialTheme.typography.labelLarge
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = callSite.extraArguments.joinToString(", "),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ParameterRowCard(
  arg: InspectedArgument,
  onClick: () -> Unit
) {
  val syntax = LocalSyntaxPalette.current
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("param_row_${arg.paramDef.name}")
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Surface(
          shape = RoundedCornerShape(6.dp),
          color = MaterialTheme.colorScheme.primaryContainer
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
          ) {
            Text(
              text = "${arg.index}",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onPrimaryContainer
            )
          }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = arg.paramDef.name,
          style = MaterialTheme.typography.titleMedium.copy(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
          ),
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f)
        )
        if (arg.paramDef.isOptional) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.surface
          ) {
            Text(
              text = "Optional",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = arg.paramDef.typeOrOptions,
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
        color = syntax.keyword
      )

      if (!arg.passedValue.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = syntax.codeBackground,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = stringResource(R.string.parameter_inspector_your_value) + ": ",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
              text = arg.passedValue,
              style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.SemiBold
              ),
              color = syntax.stringLiteral
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = arg.paramDef.description,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}
