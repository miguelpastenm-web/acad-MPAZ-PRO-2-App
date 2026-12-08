package cl.duoc.mpazpro.usuarios.dto;

import cl.duoc.mpazpro.usuarios.model.EstadoVinculo;

/** Vínculo con los nombres de ambas personas, para la bandeja de la UTP. */
public record VinculoResponse(
        Integer id,
        Integer apoderadoId,
        String apoderadoNombre,
        Integer estudianteId,
        String estudianteNombre,
        String estudianteCorreo,
        EstadoVinculo estado,
        Long fechaSolicitud
) {
}
