package cl.duoc.mpazpro.contenidos.seguridad;

/** El rol del usuario no permite la operación (403). */
public class AccesoDenegadoException extends RuntimeException {

    public AccesoDenegadoException(String mensaje) {
        super(mensaje);
    }
}
