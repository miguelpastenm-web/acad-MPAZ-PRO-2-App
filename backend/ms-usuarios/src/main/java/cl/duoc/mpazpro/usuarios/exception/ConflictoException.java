package cl.duoc.mpazpro.usuarios.exception;

import org.springframework.http.HttpStatus;

/** El correo ya está registrado o el vínculo ya existe (409). */
public class ConflictoException extends MpazException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }

    @Override
    public HttpStatus estado() {
        return HttpStatus.CONFLICT;
    }
}
