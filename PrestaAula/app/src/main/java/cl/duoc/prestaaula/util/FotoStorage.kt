package cl.duoc.prestaaula.util

import android.content.Context
import android.graphics.Bitmap
import java.io.File
import java.io.FileOutputStream

object FotoStorage {
    /** Guarda la foto en el almacenamiento interno de la app y devuelve su ruta. */
    fun guardar(context: Context, bitmap: Bitmap, prestamoId: Long): String {
        val carpeta = File(context.filesDir, "fotos").apply { mkdirs() }
        val archivo = File(carpeta, "devolucion_${prestamoId}_${System.currentTimeMillis()}.jpg")
        FileOutputStream(archivo).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        return archivo.absolutePath
    }
}
