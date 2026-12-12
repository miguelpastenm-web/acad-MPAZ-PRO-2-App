package cl.duoc.mpazpro.usuarios.seguridad;

import cl.duoc.mpazpro.usuarios.exception.MpazException;
import org.springframework.http.HttpStatus;

/** La solicitud no trae las cabeceras X-Usuario-Id y X-Rol, o no son válidas (401). */
public class NoIdentificadoException extends MpazException {

    public NoIdentificadoException(String mensaje) {
        super(mensaje);
    }

    @Override
    public HttpStatus estado() {
        return HttpStatus.UNAUTHORIZED;
    }
}
