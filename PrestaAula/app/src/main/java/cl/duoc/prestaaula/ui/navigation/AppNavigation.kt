package cl.duoc.prestaaula.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cl.duoc.prestaaula.model.Rol
import cl.duoc.prestaaula.ui.screens.DevolucionScreen
import cl.duoc.prestaaula.ui.screens.DisponibilidadScreen
import cl.duoc.prestaaula.ui.screens.CatalogoPracticaScreen
import cl.duoc.prestaaula.ui.screens.DetallePracticaScreen
import cl.duoc.prestaaula.ui.screens.EquipoFormScreen
import cl.duoc.prestaaula.ui.screens.EquiposRemotosScreen
import cl.duoc.prestaaula.ui.screens.FeriadosScreen
import cl.duoc.prestaaula.ui.screens.HistorialScreen
import cl.duoc.prestaaula.ui.screens.HorarioScreen
import cl.duoc.prestaaula.ui.screens.HomeScreen
import cl.duoc.prestaaula.ui.screens.InventarioScreen
import cl.duoc.prestaaula.ui.screens.LoginScreen
import cl.duoc.prestaaula.ui.screens.MisReservasScreen
import cl.duoc.prestaaula.ui.screens.PrestamosScreen
import cl.duoc.prestaaula.ui.screens.ReportesScreen
import cl.duoc.prestaaula.ui.screens.ReservaScreen
import cl.duoc.prestaaula.ui.screens.ReservasRemotasScreen
import cl.duoc.prestaaula.viewmodel.AuthViewModel
import cl.duoc.prestaaula.viewmodel.appViewModel

object Rutas {
    const val LOGIN = "login"
    const val HOME = "home"
    const val HORARIO = "horario"
    const val DISPONIBILIDAD = "disponibilidad"
    const val RESERVAR = "reservar/{equipoId}/{fecha}/{desde}/{hasta}"
    const val MIS_RESERVAS = "mis_reservas"
    const val INVENTARIO = "inventario"
    const val EQUIPO_FORM = "equipo_form"
    const val PRESTAMOS = "prestamos"
    const val DEVOLUCION = "devolucion/{prestamoId}"
    const val REPORTES = "reportes"
    const val HISTORIAL = "historial/{equipoId}"
    const val EQUIPOS_SERVIDOR = "equipos_servidor"
    const val RESERVAS_SERVIDOR = "reservas_servidor"
    const val FERIADOS = "feriados"
    const val PRACTICA = "practica"
    const val PRACTICA_DETALLE = "practica/{idEquipo}"
    fun practicaDetalle(id: Int) = "practica/$id"

    fun reservar(equipoId: Long, fecha: String, desde: Int, hasta: Int) =
        "reservar/$equipoId/$fecha/$desde/$hasta"
    fun devolucion(prestamoId: Long) = "devolucion/$prestamoId"
    fun historial(equipoId: Long) = "historial/$equipoId"
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val authVm: AuthViewModel = appViewModel() // ligado a la Activity: sobrevive a la navegación
    val auth by authVm.ui.collectAsState()
    val usuario = auth.usuario

    // Si no hay sesión (cerró sesión o la app se reinició), se vuelve al login.
    val rutaActual = navController.currentBackStackEntryAsState().value?.destination?.route
    LaunchedEffect(usuario, rutaActual) {
        if (usuario == null && rutaActual != null && rutaActual != Rutas.LOGIN) {
            navController.navigate(Rutas.LOGIN) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
    }

    val volver: () -> Unit = { navController.popBackStack() }

    NavHost(navController = navController, startDestination = Rutas.LOGIN) {

        composable(Rutas.LOGIN) {
            LoginScreen(authVm) {
                navController.navigate(Rutas.HOME) { popUpTo(Rutas.LOGIN) { inclusive = true } }
            }
        }

        composable(Rutas.HOME) {
            if (usuario != null) {
                HomeScreen(
                    usuario = usuario,
                    onNavegar = { navController.navigate(it) },
                    onCerrarSesion = { authVm.cerrarSesion() }
                )
            }
        }

        composable(Rutas.DISPONIBILIDAD) {
            val esDocente = usuario?.rol == Rol.DOCENTE
            val irAHistorial: (Long) -> Unit = { id -> navController.navigate(Rutas.historial(id)) }
            DisponibilidadScreen(
                vm = appViewModel(),
                puedeReservar = esDocente,
                onReservar = { id, fecha, desde, hasta ->
                    navController.navigate(Rutas.reservar(id, fecha, desde, hasta))
                },
                onHistorial = if (esDocente) null else irAHistorial,
                onVolver = volver
            )
        }

        composable(
            Rutas.RESERVAR,
            arguments = listOf(
                navArgument("equipoId") { type = NavType.LongType },
                navArgument("fecha") { type = NavType.StringType },
                navArgument("desde") { type = NavType.IntType },
                navArgument("hasta") { type = NavType.IntType }
            )
        ) { entry ->
            if (usuario?.rol == Rol.DOCENTE) ReservaScreen(
                vm = appViewModel(),
                equipoId = entry.arguments?.getLong("equipoId") ?: 0L,
                docenteId = usuario?.id ?: 0L,
                fechaISO = entry.arguments?.getString("fecha") ?: "",
                bloqueDesde = entry.arguments?.getInt("desde") ?: 0,
                bloqueHasta = entry.arguments?.getInt("hasta") ?: 0,
                onVolver = volver
            )
        }

        composable(Rutas.HORARIO) {
            if (usuario?.rol == Rol.DOCENTE) {
                HorarioScreen(vm = appViewModel(), docenteId = usuario.id, onVolver = volver)
            }
        }

        composable(Rutas.MIS_RESERVAS) {
            if (usuario?.rol == Rol.DOCENTE) {
                MisReservasScreen(vm = appViewModel(), docenteId = usuario.id, onVolver = volver)
            }
        }

        composable(Rutas.INVENTARIO) {
            if (usuario?.rol == Rol.ENCARGADO_CRA) InventarioScreen(
                vm = appViewModel(),
                onNuevoEquipo = { navController.navigate(Rutas.EQUIPO_FORM) },
                onHistorial = { navController.navigate(Rutas.historial(it)) },
                onVolver = volver
            )
        }

        composable(Rutas.EQUIPO_FORM) {
            if (usuario?.rol == Rol.ENCARGADO_CRA) {
                EquipoFormScreen(vm = appViewModel(), onVolver = volver)
            }
        }

        composable(Rutas.PRESTAMOS) {
            if (usuario?.rol == Rol.ENCARGADO_CRA) PrestamosScreen(
                vm = appViewModel(),
                onDevolucion = { navController.navigate(Rutas.devolucion(it)) },
                onVolver = volver
            )
        }

        composable(
            Rutas.DEVOLUCION,
            arguments = listOf(navArgument("prestamoId") { type = NavType.LongType })
        ) { entry ->
            if (usuario?.rol == Rol.ENCARGADO_CRA) DevolucionScreen(
                vm = appViewModel(),
                prestamoId = entry.arguments?.getLong("prestamoId") ?: 0L,
                onVolver = volver
            )
        }

        composable(Rutas.REPORTES) {
            if (usuario?.rol in setOf(Rol.ENCARGADO_CRA, Rol.UTP, Rol.ADMIN_FINANZAS)) ReportesScreen(
                vm = appViewModel(),
                onHistorial = { navController.navigate(Rutas.historial(it)) },
                onVolver = volver
            )
        }

        // ---------- Pantallas conectadas por Retrofit ----------

        composable(Rutas.EQUIPOS_SERVIDOR) {
            if (usuario?.rol == Rol.ENCARGADO_CRA) EquiposRemotosScreen(vm = appViewModel(), onVolver = volver)
        }

        composable(Rutas.RESERVAS_SERVIDOR) {
            if (usuario?.rol == Rol.DOCENTE) ReservasRemotasScreen(
                vm = appViewModel(),
                correoDocente = usuario.correo,
                onVolver = volver
            )
        }

        composable(Rutas.FERIADOS) {
            if (usuario != null) FeriadosScreen(vm = appViewModel(), onVolver = volver)
        }

        // Ruta C del taller: catálogo de práctica (API EduForal). El detalle vuelve a consultar por id.
        composable(Rutas.PRACTICA) {
            if (usuario != null) CatalogoPracticaScreen(
                vm = appViewModel(),
                onEquipoClick = { id -> navController.navigate(Rutas.practicaDetalle(id)) },
                onVolver = volver
            )
        }

        composable(
            Rutas.PRACTICA_DETALLE,
            arguments = listOf(navArgument("idEquipo") { type = NavType.IntType })
        ) { entry ->
            if (usuario != null) DetallePracticaScreen(
                vm = appViewModel(),
                idEquipo = entry.arguments?.getInt("idEquipo") ?: 0,
                onVolver = volver
            )
        }

        composable(
            Rutas.HISTORIAL,
            arguments = listOf(navArgument("equipoId") { type = NavType.LongType })
        ) { entry ->
            if (usuario?.rol != Rol.DOCENTE) HistorialScreen(
                vm = appViewModel(),
                equipoId = entry.arguments?.getLong("equipoId") ?: 0L,
                onVolver = volver
            )
        }
    }
}
