package cl.duoc.prestaaula.usuarios.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClaveSeguraTest {

    @Test
    void laClaveCorrectaSeVerifica() {
        String hash = ClaveSegura.generar("1234");
        assertTrue(ClaveSegura.verificar("1234", hash));
    }

    @Test
    void unaClaveDistintaNoSeVerifica() {
        assertFalse(ClaveSegura.verificar("4321", ClaveSegura.generar("1234")));
    }

    @Test
    void dosHashesDeLaMismaClaveSonDistintosPorLaSal() {
        assertNotEquals(ClaveSegura.generar("1234"), ClaveSegura.generar("1234"));
    }

    @Test
    void unHashMalFormadoNoRevientaYDevuelveFalso() {
        assertFalse(ClaveSegura.verificar("1234", "texto-plano"));
        assertFalse(ClaveSegura.verificar("1234", "pbkdf2$abc$x$y"));
    }
}
