package cl.duoc.prestaaula.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Base64

object FotoStorage {
    /** Guarda la foto en el almacenamiento interno de la app y devuelve su ruta. */
    fun guardar(context: Context, bitmap: Bitmap, prestamoId: Long): String {
        val carpeta = File(context.filesDir, "fotos").apply { mkdirs() }
        val archivo = File(carpeta, "devolucion_${prestamoId}_${System.currentTimeMillis()}.jpg")
        FileOutputStream(archivo).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        return archivo.absolutePath
    }

    /**
     * Comprime la foto (lado mayor máx. 1024 px, JPEG 70 %) y la devuelve en Base64
     * para enviarla a ms-prestamos. Pesa ~100 KB: entra sin problema en MySQL de XAMPP.
     */
    fun aBase64(ruta: String): String? {
        val original = BitmapFactory.decodeFile(ruta) ?: return null
        val escala = minOf(1f, 1024f / maxOf(original.width, original.height))
        val foto = if (escala < 1f) Bitmap.createScaledBitmap(
            original, (original.width * escala).toInt(), (original.height * escala).toInt(), true
        ) else original
        val bytes = ByteArrayOutputStream().use { salida ->
            foto.compress(Bitmap.CompressFormat.JPEG, 70, salida)
            salida.toByteArray()
        }
        return Base64.getEncoder().encodeToString(bytes)
    }
}
