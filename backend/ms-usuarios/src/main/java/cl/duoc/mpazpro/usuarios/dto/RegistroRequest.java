package cl.duoc.mpazpro.usuarios.dto;

import cl.duoc.mpazpro.usuarios.model.Rol;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Registro público desde la app, solo para apoderados. correoEstudiante indica el estudiante
 * con el que pide vincularse.
 */
public record RegistroRequest(
        @NotBlank(message = "El nombre es obligatorio") @Size(max = 60) String nombre,
        @NotBlank(message = "El apellido es obligatorio") @Size(max = 60) String apellido,
        @NotBlank(message = "El correo es obligatorio") @Email(message = "El correo no tiene un formato válido") String correo,
        @NotBlank @Pattern(regexp = Validaciones.PASSWORD, message = Validaciones.MENSAJE_PASSWORD) String password,
        @NotNull(message = "El rol es obligatorio") Rol rol,
        @Email(message = "El correo del estudiante no tiene un formato válido") String correoEstudiante
) {
}
