package cl.duoc.prestaaula.model

import java.text.Normalizer

/** "Cámara Fotográfica" -> "camara fotografica": sin tildes y en minúsculas, para comparar palabras. */
fun normalizarTexto(texto: String): String =
    Normalizer.normalize(texto.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}"), "")

/** Palabras clave para reconocer cada tipo del CRA dentro de un nombre libre. */
private val PALABRAS_POR_TIPO = linkedMapOf(
    "Notebook" to listOf("notebook", "laptop", "portatil", "computador"),
    "Tablet" to listOf("tablet", "ipad"),
    "Proyector" to listOf("proyector", "datashow", "data show"),
    "Impresora" to listOf("impresora", "printer", "multifuncional"),
    "Cable HDMI" to listOf("hdmi", "cable", "adaptador"),
    "Parlante" to listOf("parlante", "altavoz", "speaker"),
    "Cámara" to listOf("camara", "webcam")
)

/**
 * Deduce uno de los tipos del CRA a partir de un nombre libre:
 * "Notebook de aula" -> "Notebook", "Proyector" -> "Proyector", "Pizarra" -> "Otro".
 * Se usa al incorporar equipos del catálogo institucional, que no trae el tipo.
 */
fun inferirTipo(nombre: String): String {
    val texto = normalizarTexto(nombre)
    return PALABRAS_POR_TIPO.entries.firstOrNull { (_, palabras) -> palabras.any { texto.contains(it) } }?.key
        ?: "Otro"
}

/** Prefijo del código interno según el tipo: Notebook -> NTB (NTB-001, NTB-002...). */
val PREFIJOS_CODIGO = mapOf(
    "Notebook" to "NTB",
    "Tablet" to "TAB",
    "Proyector" to "PRY",
    "Impresora" to "IMP",
    "Cable HDMI" to "HDMI",
    "Parlante" to "PAR",
    "Cámara" to "CAM",
    "Otro" to "OTR"
)

fun prefijoCodigo(tipo: String): String = PREFIJOS_CODIGO[tipo] ?: "OTR"

/**
 * Siguiente código libre para un tipo, mirando los ya registrados:
 * con NTB-001, NTB-002 y NTB-004 registrados -> "NTB-005" (sigue al mayor, no rellena huecos,
 * así un código dado de baja no se reutiliza para otro equipo).
 */
fun siguienteCodigo(tipo: String, registrados: Collection<String>): String {
    val prefijo = prefijoCodigo(tipo)
    val patron = Regex("^${Regex.escape(prefijo)}-(\\d+)$")
    val mayor = registrados.mapNotNull { patron.find(it.trim().uppercase())?.groupValues?.get(1)?.toIntOrNull() }
        .maxOrNull() ?: 0
    return "%s-%03d".format(prefijo, mayor + 1)
}
