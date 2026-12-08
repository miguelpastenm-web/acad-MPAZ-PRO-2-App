package cl.duoc.mpazpro.usuarios.exception;

import org.springframework.http.HttpStatus;

/**
 * Excepción de negocio base. Cada subclase indica su propio código HTTP, así el
 * manejador de errores trata a todas por igual (polimorfismo).
 */
public abstract class MpazException extends RuntimeException {

    protected MpazException(String mensaje) {
        super(mensaje);
    }

    public abstract HttpStatus estado();
}
