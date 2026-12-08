package cl.duoc.mpazpro.usuarios.model;

/** Los cuatro roles del sistema. */
public enum Rol {
    UTP,
    DOCENTE,
    ESTUDIANTE,
    APODERADO;

    /** Solo estos roles pueden crear su cuenta desde la app; el resto lo crea la UTP. */
    public boolean permiteRegistroPublico() {
        return this == ESTUDIANTE || this == APODERADO;
    }
}
