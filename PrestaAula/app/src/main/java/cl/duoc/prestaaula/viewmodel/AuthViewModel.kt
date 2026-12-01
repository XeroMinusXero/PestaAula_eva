package cl.duoc.prestaaula.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.prestaaula.repository.UsuarioRepository
import cl.duoc.prestaaula.model.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUi(
    val correo: String = "",
    val clave: String = "",
    val cargando: Boolean = false,
    val error: String? = null,
    val usuario: Usuario? = null
)

class AuthViewModel(private val repo: UsuarioRepository) : ViewModel() {

    private val _ui = MutableStateFlow(AuthUi())
    val ui: StateFlow<AuthUi> = _ui.asStateFlow()

    private val regexCorreo = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    fun onCorreo(valor: String) = _ui.update { it.copy(correo = valor, error = null) }

    fun onClave(valor: String) = _ui.update { it.copy(clave = valor, error = null) }

    fun iniciarSesion() {
        val s = _ui.value
        if (!regexCorreo.matches(s.correo.trim())) {
            _ui.update { it.copy(error = "Ingresa un correo válido") }
            return
        }
        if (s.clave.isBlank()) {
            _ui.update { it.copy(error = "Ingresa tu clave") }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(cargando = true, error = null) }
            try {
                val u = repo.login(s.correo, s.clave)
                if (u == null) {
                    _ui.update { it.copy(cargando = false, error = "Correo o clave incorrectos") }
                } else {
                    _ui.update { it.copy(cargando = false, usuario = u) }
                }
            } catch (e: Exception) {
                _ui.update { it.copy(cargando = false, error = e.mensajeAmigable()) }
            }
        }
    }

    fun cerrarSesion() {
        _ui.value = AuthUi()
    }
}
