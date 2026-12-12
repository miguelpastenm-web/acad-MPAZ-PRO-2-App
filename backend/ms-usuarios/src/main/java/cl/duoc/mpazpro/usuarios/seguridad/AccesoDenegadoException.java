package cl.duoc.mpazpro.usuarios.seguridad;

import cl.duoc.mpazpro.usuarios.exception.MpazException;
import org.springframework.http.HttpStatus;

/** El rol del usuario no permite la operación (403). */
public class AccesoDenegadoException extends MpazException {

    public AccesoDenegadoException(String mensaje) {
        super(mensaje);
    }

    @Override
    public HttpStatus estado() {
        return HttpStatus.FORBIDDEN;
    }
}
