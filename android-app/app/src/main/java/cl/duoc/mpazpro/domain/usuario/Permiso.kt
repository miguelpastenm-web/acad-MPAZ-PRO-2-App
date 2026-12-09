package cl.duoc.mpazpro.domain.usuario

/** Acciones que la app habilita o bloquea según el rol. Coincide con el enum de ms-usuarios. */
enum class Permiso {
    GESTIONAR_CONTENIDOS,
    GESTIONAR_USUARIOS,
    VALIDAR_VINCULOS,
    ASIGNAR_OA,
    VER_INFORMES,
    RESOLVER_EVALUACION,
    VER_PROGRESO_PROPIO,
    VER_PROGRESO_VINCULADOS,
    EDITAR_PERFIL
}
