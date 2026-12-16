package cl.duoc.prestaaula.usuarios.service;

/** Correo o clave incorrectos. Se transforma en HTTP 401. */
public class CredencialesInvalidasException extends RuntimeException {
    public CredencialesInvalidasException() {
        super("Correo o clave incorrectos");
    }
}
