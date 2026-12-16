package cl.duoc.prestaaula.model

/** Letras de los cursos del colegio (tres por nivel). */
val LETRAS_CURSO = listOf("A", "B", "C")

/**
 * Cursos de educación básica en Chile: 1°A, 1°B, 1°C ... 8°A, 8°B, 8°C (24 cursos).
 * ms-prestamos valida el mismo formato, así nadie puede reservar con un curso inventado.
 */
val CURSOS: List<String> = (1..8).flatMap { nivel -> LETRAS_CURSO.map { letra -> "$nivel°$letra" } }

private val NIVELES = listOf("Primero", "Segundo", "Tercero", "Cuarto", "Quinto", "Sexto", "Séptimo", "Octavo")

/** "5°A" -> "Quinto básico A", para mostrarlo en el menú. */
fun nombreCurso(curso: String): String {
    val nivel = curso.substringBefore('°').toIntOrNull() ?: return curso
    val letra = curso.substringAfter('°')
    return NIVELES.getOrNull(nivel - 1)?.let { "$it básico $letra" } ?: curso
}
