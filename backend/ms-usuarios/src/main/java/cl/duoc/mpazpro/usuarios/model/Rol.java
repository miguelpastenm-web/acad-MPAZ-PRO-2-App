package cl.duoc.mpazpro.usuarios.model;

/** Los cuatro roles del sistema. */
public enum Rol {
    UTP,
    DOCENTE,
    ESTUDIANTE,
    APODERADO;

    /** Solo el apoderado crea su cuenta desde la app; el resto de las cuentas las crea la UTP. */
    public boolean permiteRegistroPublico() {
        return this == APODERADO;
    }
}
