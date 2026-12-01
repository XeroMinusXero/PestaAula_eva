package cl.duoc.prestaaula.util

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Hash PBKDF2 con sal individual. Formato: pbkdf2$iteraciones$sal$hash. */
object ClaveSegura {
    private const val ITERACIONES = 120_000
    private const val BYTES_HASH = 32

    fun generar(clave: String): String {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = derivar(clave, salt, ITERACIONES)
        return "pbkdf2$${ITERACIONES}$${codificar(salt)}$${codificar(hash)}"
    }

    fun verificar(clave: String, almacenada: String): Boolean {
        val campos = almacenada.split('$')
        if (campos.size != 4 || campos[0] != "pbkdf2") return false
        return runCatching {
            val iteraciones = campos[1].toInt()
            require(iteraciones in 10_000..500_000)
            val salt = Base64.decode(campos[2], Base64.NO_WRAP)
            val esperado = Base64.decode(campos[3], Base64.NO_WRAP)
            esperado.size == BYTES_HASH && MessageDigest.isEqual(
                esperado, derivar(clave, salt, iteraciones)
            )
        }.getOrDefault(false)
    }

    private fun codificar(datos: ByteArray) = Base64.encodeToString(datos, Base64.NO_WRAP)

    private fun derivar(clave: String, salt: ByteArray, iteraciones: Int): ByteArray {
        val spec = PBEKeySpec(clave.toCharArray(), salt, iteraciones, BYTES_HASH * 8)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally { spec.clearPassword() }
    }
}
