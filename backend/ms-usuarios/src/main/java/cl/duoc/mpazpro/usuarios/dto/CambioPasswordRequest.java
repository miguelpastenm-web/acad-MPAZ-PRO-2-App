package cl.duoc.mpazpro.usuarios.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CambioPasswordRequest(
        @NotBlank(message = "La contraseña actual es obligatoria") String passwordActual,
        @NotBlank @Pattern(regexp = Validaciones.PASSWORD, message = Validaciones.MENSAJE_PASSWORD) String passwordNueva
) {
}
