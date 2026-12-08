package cl.duoc.mpazpro.usuarios.exception;

import org.springframework.http.HttpStatus;

/** Los datos son válidos en forma pero rompen una regla del negocio (400). */
public class ReglaNegocioException extends MpazException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }

    @Override
    public HttpStatus estado() {
        return HttpStatus.BAD_REQUEST;
    }
}
