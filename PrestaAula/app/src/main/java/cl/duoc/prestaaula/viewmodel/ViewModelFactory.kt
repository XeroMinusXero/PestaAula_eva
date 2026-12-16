package cl.duoc.prestaaula.viewmodel

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.prestaaula.AppContainer
import cl.duoc.prestaaula.PrestaAulaApp

/** Crea los ViewModels pasándoles los repositorios (inyección manual). */
class AppViewModelFactory(private val c: AppContainer) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val vm: ViewModel = when {
            modelClass.isAssignableFrom(AuthViewModel::class.java) -> AuthViewModel(c.usuarios)
            modelClass.isAssignableFrom(HorarioViewModel::class.java) -> HorarioViewModel(c.horarios)
            modelClass.isAssignableFrom(DisponibilidadViewModel::class.java) ->
                DisponibilidadViewModel(c.equipos, c.prestamos)
            modelClass.isAssignableFrom(InventarioViewModel::class.java) -> InventarioViewModel(c.equipos)
            modelClass.isAssignableFrom(EquipoFormViewModel::class.java) -> EquipoFormViewModel(c.equipos)
            modelClass.isAssignableFrom(PedirEquipoViewModel::class.java) ->
                PedirEquipoViewModel(c.equipos, c.prestamos, c.feriados)
            modelClass.isAssignableFrom(MisReservasViewModel::class.java) -> MisReservasViewModel(c.prestamos)
            modelClass.isAssignableFrom(GestionPrestamosViewModel::class.java) ->
                GestionPrestamosViewModel(c.prestamos)
            modelClass.isAssignableFrom(DevolucionViewModel::class.java) -> DevolucionViewModel(c.prestamos)
            modelClass.isAssignableFrom(HistorialViewModel::class.java) ->
                HistorialViewModel(c.equipos, c.prestamos)
            modelClass.isAssignableFrom(ReportesViewModel::class.java) -> ReportesViewModel(c.prestamos)
            modelClass.isAssignableFrom(FeriadosViewModel::class.java) -> FeriadosViewModel(c.feriados)
            modelClass.isAssignableFrom(PerfilViewModel::class.java) -> PerfilViewModel(c.horarios, c.prestamos)
            modelClass.isAssignableFrom(EquiposPracticaViewModel::class.java) ->
                EquiposPracticaViewModel(c.equipos)
            else -> throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
        }
        return vm as T
    }
}

@Composable
inline fun <reified VM : ViewModel> appViewModel(): VM {
    val app = LocalContext.current.applicationContext as PrestaAulaApp
    return viewModel(factory = AppViewModelFactory(app.container))
}

fun Exception.mensajeAmigable(): String = message ?: "Ocurrió un error inesperado"
