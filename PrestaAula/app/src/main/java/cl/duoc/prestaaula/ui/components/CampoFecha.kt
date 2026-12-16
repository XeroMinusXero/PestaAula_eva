@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.prestaaula.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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

/**
 * Campo de fecha que abre un calendario al tocarlo (nunca se escribe la fecha a mano).
 * Muestra la fecha completa, por ejemplo "Lunes 14 de diciembre de 2026".
 * Por defecto no deja elegir días pasados.
 */
@Composable
fun CampoFecha(
    fecha: LocalDate,
    onFecha: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    etiqueta: String = "Fecha",
    permitirPasadas: Boolean = false,
    error: String? = null
) {
    var abierto by remember { mutableStateOf(false) }

    Box(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = fecha.format(Formatos.FECHA_LARGA).replaceFirstChar { it.uppercase() },
            onValueChange = {},
            readOnly = true,
            label = { Text(etiqueta) },
            leadingIcon = { Icon(Icons.Filled.DateRange, contentDescription = null) },
            singleLine = true,
            isError = error != null,
            supportingText = { if (error != null) Text(error) },
            modifier = Modifier.fillMaxWidth()
        )
        // Capa transparente encima del campo: un campo de solo lectura no recibe el toque.
        Box(Modifier.matchParentSize().clickable { abierto = true })
    }

    if (abierto) {
        // El calendario de Material 3 trabaja con milisegundos en UTC.
        val estado = rememberDatePickerState(
            initialSelectedDateMillis = fecha.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    permitirPasadas || !aFecha(utcTimeMillis).isBefore(LocalDate.now())
            }
        )
        DatePickerDialog(
            onDismissRequest = { abierto = false },
            confirmButton = {
                TextButton(onClick = {
                    estado.selectedDateMillis?.let { onFecha(aFecha(it)) }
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
