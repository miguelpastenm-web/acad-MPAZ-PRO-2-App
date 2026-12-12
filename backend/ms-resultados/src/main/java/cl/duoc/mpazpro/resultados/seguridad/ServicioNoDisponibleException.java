package cl.duoc.mpazpro.resultados.seguridad;

/** ms-usuarios no respondió y no se pudo verificar el vínculo del apoderado (503). */
public class ServicioNoDisponibleException extends RuntimeException {

    public ServicioNoDisponibleException(String mensaje) {
        super(mensaje);
    }
}
