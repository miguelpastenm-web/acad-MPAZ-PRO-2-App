package cl.duoc.mpazpro.usuarios.exception;

import org.springframework.http.HttpStatus;

/** El usuario, vínculo o código pedido no existe (404). */
public class RecursoNoEncontradoException extends MpazException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }

    @Override
    public HttpStatus estado() {
        return HttpStatus.NOT_FOUND;
    }
}
