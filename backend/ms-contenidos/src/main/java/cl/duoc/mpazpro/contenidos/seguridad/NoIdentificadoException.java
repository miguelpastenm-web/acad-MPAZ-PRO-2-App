package cl.duoc.mpazpro.contenidos.seguridad;

/** La solicitud no trae las cabeceras X-Usuario-Id y X-Rol, o no son válidas (401). */
public class NoIdentificadoException extends RuntimeException {

    public NoIdentificadoException(String mensaje) {
        super(mensaje);
    }
}
