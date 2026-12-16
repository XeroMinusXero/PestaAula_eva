package cl.duoc.prestaaula.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavBackStackEntry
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
import cl.duoc.prestaaula.ui.screens.FeriadosScreen
import cl.duoc.prestaaula.ui.screens.HistorialScreen
import cl.duoc.prestaaula.ui.screens.HorarioScreen
import cl.duoc.prestaaula.ui.screens.HomeScreen
import cl.duoc.prestaaula.ui.screens.InventarioScreen
import cl.duoc.prestaaula.ui.screens.LoginScreen
import cl.duoc.prestaaula.ui.screens.MisReservasScreen
import cl.duoc.prestaaula.ui.screens.PedirEquipoScreen
import cl.duoc.prestaaula.ui.screens.PerfilScreen
import cl.duoc.prestaaula.ui.screens.PrestamosScreen
import cl.duoc.prestaaula.ui.screens.ReportesScreen
import cl.duoc.prestaaula.viewmodel.AuthViewModel
import cl.duoc.prestaaula.viewmodel.appViewModel

object Rutas {
    const val LOGIN = "login"
    const val HOME = "home"
    const val HORARIO = "horario"
    const val DISPONIBILIDAD = "disponibilidad"
    const val PEDIR_EQUIPO = "pedir_equipo"
    const val MIS_RESERVAS = "mis_reservas"
    const val INVENTARIO = "inventario"
    /** Formulario de equipo: sin id = nuevo; con id = editar. */
    const val EQUIPO_FORM = "equipo_form?equipoId={equipoId}"
    const val PRESTAMOS = "prestamos"
    const val DEVOLUCION = "devolucion/{prestamoId}"
    const val REPORTES = "reportes"
    const val HISTORIAL = "historial/{equipoId}"
    const val FERIADOS = "feriados"
    const val PERFIL = "perfil"
    const val PRACTICA = "practica"
    const val PRACTICA_DETALLE = "practica/{idEquipo}"
    fun practicaDetalle(id: Long) = "practica/$id"

    fun equipoForm(equipoId: Long? = null) = if (equipoId == null) "equipo_form" else "equipo_form?equipoId=$equipoId"
    fun devolucion(prestamoId: Long) = "devolucion/$prestamoId"
    fun historial(equipoId: Long) = "historial/$equipoId"
}

/**
 * Ruta "real" de una pantalla, con sus argumentos: "historial/{equipoId}" -> "historial/3".
 * Se guarda en Room para reabrir esa misma pantalla.
 */
@Suppress("DEPRECATION")
private fun rutaConcreta(entrada: NavBackStackEntry): String {
    var ruta = entrada.destination.route ?: return Rutas.HOME
    Regex("\\{([^}]+)\\}").findAll(ruta).toList().forEach { m ->
        ruta = ruta.replace(m.value, entrada.arguments?.get(m.groupValues[1])?.toString().orEmpty())
    }
    return ruta
}

@Composable
fun AppNavigation() {
    val authVm: AuthViewModel = appViewModel() // ligado a la Activity: sobrevive a la navegación
    val auth by authVm.ui.collectAsState()

    // Mientras se lee la sesión guardada en Room se muestra un indicador (un instante).
    if (auth.restaurando) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    val navController = rememberNavController()
    val usuario = auth.usuario
    // Si había sesión guardada se parte en el inicio; si no, en el login. Se decide una sola vez.
    val inicio = remember { if (usuario != null) Rutas.HOME else Rutas.LOGIN }

    val entrada = navController.currentBackStackEntryAsState().value
    val rutaActual = entrada?.destination?.route

    // Si no hay sesión (cerró sesión), se vuelve al login.
    LaunchedEffect(usuario, rutaActual) {
        if (usuario == null && rutaActual != null && rutaActual != Rutas.LOGIN) {
            navController.navigate(Rutas.LOGIN) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
    }

    // Recuerda en Room la pantalla abierta (como Facebook: al volver, sigues donde estabas).
    LaunchedEffect(entrada) {
        val e = entrada ?: return@LaunchedEffect
        if (usuario != null && e.destination.route != Rutas.LOGIN) authVm.recordarPantalla(rutaConcreta(e))
    }

    // Al abrir la app: reabre la última pantalla guardada (una sola vez).
    // Si Android ya restauró la navegación por su cuenta, no se repite.
    LaunchedEffect(rutaActual == null) {
        if (rutaActual == null) return@LaunchedEffect
        val pendiente = auth.rutaPendiente ?: return@LaunchedEffect
        authVm.rutaPendienteAbierta()
        if (usuario != null && rutaActual == Rutas.HOME && pendiente != Rutas.HOME) {
            runCatching { navController.navigate(pendiente) }
        }
    }

    // Volver seguro: tocar la flecha varias veces muy rápido sacaba también la pantalla de
    // inicio y la app quedaba en blanco. Solo se vuelve si la pantalla actual ya terminó de
    // abrirse (RESUMED) y hay una pantalla anterior a la que regresar.
    val volver: () -> Unit = {
        val actual = navController.currentBackStackEntry
        if (actual != null &&
            actual.lifecycle.currentState == Lifecycle.State.RESUMED &&
            navController.previousBackStackEntry != null
        ) {
            navController.popBackStack()
        }
    }

    NavHost(navController = navController, startDestination = inicio) {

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
            if (usuario != null && usuario.rol != Rol.DOCENTE) DisponibilidadScreen(
                vm = appViewModel(),
                onHistorial = { id -> navController.navigate(Rutas.historial(id)) },
                onVolver = volver
            )
        }

        composable(Rutas.PERFIL) {
            if (usuario != null) PerfilScreen(
                usuario = usuario,
                vm = appViewModel(),
                onEditarHorario = { navController.navigate(Rutas.HORARIO) },
                onVerReservas = { navController.navigate(Rutas.MIS_RESERVAS) },
                onCerrarSesion = authVm::cerrarSesion,
                onVolver = volver
            )
        }

        composable(Rutas.PEDIR_EQUIPO) {
            if (usuario?.rol == Rol.DOCENTE) PedirEquipoScreen(
                vm = appViewModel(),
                docenteId = usuario.id,
                onVerReservas = {
                    navController.navigate(Rutas.MIS_RESERVAS) { popUpTo(Rutas.HOME) }
                },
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
                MisReservasScreen(
                    vm = appViewModel(),
                    docenteId = usuario.id,
                    onPedirEquipo = { navController.navigate(Rutas.PEDIR_EQUIPO) },
                    onVolver = volver
                )
            }
        }

        composable(Rutas.INVENTARIO) {
            if (usuario?.rol == Rol.ENCARGADO_CRA) InventarioScreen(
                vm = appViewModel(),
                onNuevoEquipo = { navController.navigate(Rutas.equipoForm()) },
                onEditar = { navController.navigate(Rutas.equipoForm(it)) },
                onHistorial = { navController.navigate(Rutas.historial(it)) },
                onVolver = volver
            )
        }

        composable(
            Rutas.EQUIPO_FORM,
            arguments = listOf(navArgument("equipoId") { type = NavType.LongType; defaultValue = -1L })
        ) { entry ->
            if (usuario?.rol == Rol.ENCARGADO_CRA) EquipoFormScreen(
                vm = appViewModel(),
                equipoId = entry.arguments?.getLong("equipoId")?.takeIf { it > 0 },
                onVolver = volver
            )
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

        // ---------- Pantallas conectadas por Retrofit (APIs externas) ----------

        composable(Rutas.FERIADOS) {
            if (usuario != null) FeriadosScreen(vm = appViewModel(), onVolver = volver)
        }

        // Catálogo institucional: ms-equipos consulta la API del profesor (EduForal). El detalle vuelve a consultar por id.
        // Catálogo: inventario completo con el contrato de la API del profesor (lo publica ms-equipos).
        composable(Rutas.PRACTICA) {
            if (usuario != null) CatalogoPracticaScreen(
                vm = appViewModel(),
                onEquipoClick = { id -> navController.navigate(Rutas.practicaDetalle(id)) },
                onVolver = volver
            )
        }

        composable(
            Rutas.PRACTICA_DETALLE,
            arguments = listOf(navArgument("idEquipo") { type = NavType.LongType })
        ) { entry ->
            if (usuario != null) DetallePracticaScreen(
                vm = appViewModel(),
                idEquipo = entry.arguments?.getLong("idEquipo") ?: 0L,
                onHistorial = if (usuario.rol != Rol.DOCENTE) ({ id -> navController.navigate(Rutas.historial(id)) }) else null,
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
