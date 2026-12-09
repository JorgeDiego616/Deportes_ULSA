package com.ulsa.deportes.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.ulsa.deportes.R
import java.util.Locale

/**
 * Campo de hora: al tocarlo abre un reloj en vez de dejar escribir.
 * Guarda la hora como "08:00", de 24 horas y con dos dígitos, que es como la pide el servidor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeField(
    label: String,
    value: String,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false
) {
    var open by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { Icon(Icons.Filled.Schedule, contentDescription = null) },
            isError = isError,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        // Una capa encima del campo para que todo él abra el reloj al tocarlo.
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { open = true }
        )
    }

    if (open) {
        // Si ya había hora, el reloj abre en ella; si no, a las 7:00.
        val parts = value.split(":").mapNotNull { it.toIntOrNull() }
        val pickerState = rememberTimePickerState(
            initialHour = parts.getOrNull(0) ?: 7,
            initialMinute = parts.getOrNull(1) ?: 0,
            is24Hour = true
        )

        AlertDialog(
            onDismissRequest = { open = false },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(onClick = {
                    onPick(String.format(Locale.US, "%02d:%02d", pickerState.hour, pickerState.minute))
                    open = false
                }) {
                    Text(stringResource(R.string.common_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { open = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }
}
