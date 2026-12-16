package cl.duoc.prestaaula.model

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

/**
 * Regla de conversión del catálogo institucional: el tipo se deduce del nombre.
 * Herramienta: Kotest (StringSpec), igual que las reglas de bloques horarios.
 */
class TiposEquipoTest : StringSpec({

    "un nombre con 'notebook' se reconoce como Notebook" {
        inferirTipo("Notebook de aula") shouldBe "Notebook"
    }

    "se ignoran mayúsculas y tildes" {
        inferirTipo("CÁMARA web") shouldBe "Cámara"
        inferirTipo("proyector EPSON") shouldBe "Proyector"
    }

    "un cable HDMI se reconoce aunque diga solo 'hdmi'" {
        inferirTipo("Adaptador HDMI 2m") shouldBe "Cable HDMI"
    }

    "un nombre desconocido queda como Otro" {
        inferirTipo("Pizarra interactiva") shouldBe "Otro"
    }

    "el resultado siempre es uno de los tipos del CRA" {
        listOf("Notebook de aula", "Proyector", "Impresora láser", "Parlante", "Cosa").forEach {
            (inferirTipo(it) in TIPOS_EQUIPO) shouldBe true
        }
    }

    "normalizar quita tildes y pasa a minúsculas" {
        normalizarTexto("Biblioteca CRA · Música") shouldBe "biblioteca cra · musica"
    }
})
