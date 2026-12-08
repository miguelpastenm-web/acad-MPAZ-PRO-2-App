package cl.duoc.mpazpro.usuarios.dto;

/**
 * Como el MVP no tiene servidor de correo, el código se devuelve para mostrarlo en la app
 * (simulación declarada). En producción se enviaría por correo y no viajaría en la respuesta.
 */
public record RecuperarResponse(String mensaje, String codigo, int minutosVigencia) {
}
