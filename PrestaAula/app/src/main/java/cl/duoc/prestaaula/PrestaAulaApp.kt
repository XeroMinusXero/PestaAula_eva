package cl.duoc.prestaaula

import android.app.Application
import android.content.Context
import cl.duoc.prestaaula.data.remote.RetrofitClient
import cl.duoc.prestaaula.data.room.PrestaAulaDatabase
import cl.duoc.prestaaula.repository.EquipoRepository
import cl.duoc.prestaaula.repository.FeriadoRepository
import cl.duoc.prestaaula.repository.HorarioRepository
import cl.duoc.prestaaula.repository.PrestamoRepository
import cl.duoc.prestaaula.repository.UsuarioRepository

/**
 * Inyección manual de dependencias.
 * - Retrofit: los 3 microservicios (MySQL en XAMPP) + API de feriados (Nager.Date).
 *   La API del profesor (EduForal) la consume ms-equipos, no la app.
 * - Room: copia local (caché) de lo descargado + sesión y última pantalla abierta.
 */
class AppContainer(context: Context) {
    private val db = PrestaAulaDatabase.obtener(context)

    val usuarios = UsuarioRepository(RetrofitClient.usuariosApi, db.usuarios(), db.sesion())
    val equipos = EquipoRepository(RetrofitClient.equiposApi, RetrofitClient.prestamosApi, db.equipos())
    val prestamos = PrestamoRepository(RetrofitClient.prestamosApi, db.prestamos(), equipos)
    val horarios = HorarioRepository(RetrofitClient.usuariosApi, db.horarios())
    val feriados = FeriadoRepository(RetrofitClient.feriadosApi)
}

class PrestaAulaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
