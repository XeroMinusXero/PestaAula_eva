@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.prestaaula.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.model.Rol
import cl.duoc.prestaaula.model.Usuario
import cl.duoc.prestaaula.ui.components.PantallaBase
import cl.duoc.prestaaula.ui.navigation.Rutas

private data class OpcionMenu(val titulo: String, val descripcion: String, val ruta: String)

@Composable
fun HomeScreen(usuario: Usuario, onNavegar: (String) -> Unit, onCerrarSesion: () -> Unit) {
    val opciones = when (usuario.rol) {
        Rol.DOCENTE -> listOf(
            OpcionMenu("Mi horario", "Indica cuándo necesitas recursos en tus clases", Rutas.HORARIO),
            OpcionMenu("Disponibilidad y reservas", "Revisa qué equipos están libres y reserva", Rutas.DISPONIBILIDAD),
            OpcionMenu("Mis reservas", "Estado de tus reservas y retiros", Rutas.MIS_RESERVAS),
            OpcionMenu("Reservas en servidor", "Reserva guardada en el microservicio (valida feriados)", Rutas.RESERVAS_SERVIDOR),
            OpcionMenu("Feriados", "Feriados nacionales desde la API externa", Rutas.FERIADOS),
            OpcionMenu("Catálogo remoto de práctica", "Equipos de la API del profesor (EduForal)", Rutas.PRACTICA)
        )
        Rol.ENCARGADO_CRA -> listOf(
            OpcionMenu("Préstamos activos", "Registrar entregas y devoluciones", Rutas.PRESTAMOS),
            OpcionMenu("Disponibilidad", "Qué equipos están libres por bloque", Rutas.DISPONIBILIDAD),
            OpcionMenu("Inventario", "Equipos del colegio y su estado", Rutas.INVENTARIO),
            OpcionMenu("Reportes", "Uso e incidencias por equipo", Rutas.REPORTES),
            OpcionMenu("Inventario en servidor", "Crear, editar y eliminar equipos en el microservicio", Rutas.EQUIPOS_SERVIDOR),
            OpcionMenu("Feriados", "Feriados nacionales desde la API externa", Rutas.FERIADOS),
            OpcionMenu("Catálogo remoto de práctica", "Equipos de la API del profesor (EduForal)", Rutas.PRACTICA)
        )
        Rol.UTP, Rol.ADMIN_FINANZAS -> listOf(
            OpcionMenu("Reportes", "Uso e incidencias por equipo", Rutas.REPORTES)
        )
    }

    PantallaBase(
        titulo = "PrestaAula",
        acciones = { TextButton(onClick = onCerrarSesion) { Text("Salir") } }
    ) { padding ->
        Column(
            Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Hola, ${usuario.nombre}", style = MaterialTheme.typography.headlineSmall)
            Text(usuario.rol.etiqueta, style = MaterialTheme.typography.bodyMedium)
            opciones.forEach { op ->
                Card(onClick = { onNavegar(op.ruta) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(op.titulo, style = MaterialTheme.typography.titleMedium)
                        Text(op.descripcion, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
