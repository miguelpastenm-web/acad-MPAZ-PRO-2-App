package cl.duoc.mpazpro.usuarios.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** El apoderado pide vincularse con un estudiante indicando su correo. */
public record VinculoRequest(
        @NotBlank(message = "El correo del estudiante es obligatorio")
        @Email(message = "El correo del estudiante no tiene un formato válido") String correoEstudiante
) {
}
