@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.prestaaula.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import cl.duoc.prestaaula.model.Formatos
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeParseException

/**
 * Campo de fecha que abre un calendario al tocarlo.
 * Entrega la fecha como texto "dd/mm/aaaa", igual que antes, así el ViewModel no cambia.
 * Las fechas pasadas aparecen deshabilitadas en el calendario.
 */
@Composable
fun SelectorFecha(
    fechaTexto: String,
    onFecha: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null
) {
    var abierto by remember { mutableStateOf(false) }

    Box(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = fechaTexto,
            onValueChange = {},
            readOnly = true,
            label = { Text("Fecha (toca para elegir)") },
            singleLine = true,
            isError = error != null,
            supportingText = { if (error != null) Text(error) },
            modifier = Modifier.fillMaxWidth()
        )
        // Capa transparente encima del campo: un campo de solo lectura no recibe el clic.
        Box(Modifier.matchParentSize().clickable { abierto = true })
    }

    if (abierto) {
        // El calendario de Material 3 trabaja en milisegundos UTC.
        val actual = try {
            LocalDate.parse(fechaTexto, Formatos.FECHA)
        } catch (e: DateTimeParseException) {
            null
        }
        val estado = rememberDatePickerState(
            initialSelectedDateMillis = actual?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    !aFecha(utcTimeMillis).isBefore(LocalDate.now())
            }
        )
        DatePickerDialog(
            onDismissRequest = { abierto = false },
            confirmButton = {
                TextButton(onClick = {
                    estado.selectedDateMillis?.let { onFecha(aFecha(it).format(Formatos.FECHA)) }
                    abierto = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { abierto = false }) { Text("Cancelar") } }
        ) {
            DatePicker(state = estado)
        }
    }
}

private fun aFecha(utcMillis: Long): LocalDate =
    Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
