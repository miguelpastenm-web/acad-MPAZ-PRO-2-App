package cl.duoc.mpazpro.usuarios.dto;

/** Reglas de formato compartidas por los DTO. */
public final class Validaciones {

    /** Al menos 8 caracteres, con una letra y un número. */
    public static final String PASSWORD = "^(?=.*[A-Za-z])(?=.*\\d).{8,}$";
    public static final String MENSAJE_PASSWORD =
            "La contraseña debe tener al menos 8 caracteres, con una letra y un número";

    private Validaciones() {
    }
}
