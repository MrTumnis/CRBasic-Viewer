package com.example.crbasic.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.example.R

@Composable
fun JumpToLineDialog(
  maxLine: Int,
  onConfirmLine: (Int) -> Unit,
  onDismiss: () -> Unit
) {
  var input by remember { mutableStateOf("") }
  val parsed = input.trim().toIntOrNull()
  val isValid = parsed != null && parsed in 1..maxLine

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.jump_line_dialog_title)) },
    text = {
      OutlinedTextField(
        value = input,
        onValueChange = { raw -> input = raw.filter { it.isDigit() } },
        label = { Text(stringResource(R.string.jump_line_hint, maxLine)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
          keyboardType = KeyboardType.Number,
          imeAction = ImeAction.Go
        ),
        keyboardActions = KeyboardActions(
          onGo = {
            if (isValid && parsed != null) {
              onConfirmLine(parsed - 1)
            }
          }
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("jump_line_input")
      )
    },
    confirmButton = {
      TextButton(
        enabled = isValid,
        onClick = { if (parsed != null) onConfirmLine(parsed - 1) },
        modifier = Modifier.testTag("jump_line_confirm")
      ) {
        Text(stringResource(R.string.go_action))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.cancel_action))
      }
    }
  )
}
