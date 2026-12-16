package cl.duoc.prestaaula

import okhttp3.MediaType
import okhttp3.ResponseBody
import okio.Buffer
import okio.BufferedSource
import retrofit2.HttpException
import retrofit2.Response

/**
 * Crea un error HTTP como el que devuelven los microservicios: {"mensaje": "..."}.
 * Usa un ResponseBody propio para funcionar con cualquier versión de OkHttp.
 */
fun errorHttp(codigo: Int, mensaje: String? = null): HttpException {
    val bytes = (if (mensaje == null) "{}" else """{"mensaje":"$mensaje"}""").toByteArray()
    val cuerpo = object : ResponseBody() {
        override fun contentType(): MediaType? = null
        override fun contentLength(): Long = bytes.size.toLong()
        override fun source(): BufferedSource = Buffer().write(bytes)
    }
    return HttpException(Response.error<Any>(codigo, cuerpo))
}
