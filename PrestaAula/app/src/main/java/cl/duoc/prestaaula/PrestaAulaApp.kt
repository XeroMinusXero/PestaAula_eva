package cl.duoc.prestaaula

import android.app.Application
import android.content.Context
import cl.duoc.prestaaula.data.remote.RetrofitClient
import cl.duoc.prestaaula.data.room.PrestaAulaDatabase
import cl.duoc.prestaaula.repository.EquipoRemotoRepository
import cl.duoc.prestaaula.repository.EquipoRepository
import cl.duoc.prestaaula.repository.EquiposPracticaRepository
import cl.duoc.prestaaula.repository.FeriadoRepository
import cl.duoc.prestaaula.repository.HorarioRepository
import cl.duoc.prestaaula.repository.PrestamoRepository
import cl.duoc.prestaaula.repository.ReservaRemotaRepository
import cl.duoc.prestaaula.repository.UsuarioRepository

/**
 * Inyección manual de dependencias.
 * - Room: persistencia local del teléfono (usuarios, horarios, préstamos).
 * - Retrofit: microservicios propios (ms-equipos, ms-reservas), API externa de feriados
 *   y API de práctica del profesor (EduForal).
 */
class AppContainer(context: Context) {
    private val db = PrestaAulaDatabase.obtener(context)
    val usuarios = UsuarioRepository(db)
    val equipos = EquipoRepository(db)
    val prestamos = PrestamoRepository(db)
    val horarios = HorarioRepository(db)

    // Persistencia remota y API externa (Retrofit)
    val equiposRemotos = EquipoRemotoRepository(RetrofitClient.equiposApi)
    val reservasRemotas = ReservaRemotaRepository(RetrofitClient.reservasApi)
    val feriados = FeriadoRepository(RetrofitClient.feriadosApi)
    val equiposPractica = EquiposPracticaRepository(RetrofitClient.eduForalApi)
}

class PrestaAulaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
