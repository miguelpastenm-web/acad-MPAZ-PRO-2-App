package cl.duoc.mpazpro.usuarios.exception;

import org.springframework.http.HttpStatus;

/** Correo o contraseña incorrectos, o cuenta desactivada (401). */
public class CredencialesInvalidasException extends MpazException {

    public CredencialesInvalidasException(String mensaje) {
        super(mensaje);
    }

    @Override
    public HttpStatus estado() {
        return HttpStatus.UNAUTHORIZED;
    }
}
