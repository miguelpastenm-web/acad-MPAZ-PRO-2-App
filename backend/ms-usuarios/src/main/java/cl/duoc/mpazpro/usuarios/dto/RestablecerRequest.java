package cl.duoc.mpazpro.usuarios.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record RestablecerRequest(
        @NotBlank(message = "El correo es obligatorio") @Email(message = "El correo no tiene un formato válido") String correo,
        @NotBlank(message = "El código es obligatorio") @Pattern(regexp = "^\\d{6}$", message = "El código tiene 6 dígitos") String codigo,
        @NotBlank @Pattern(regexp = Validaciones.PASSWORD, message = Validaciones.MENSAJE_PASSWORD) String passwordNueva
) {
}
