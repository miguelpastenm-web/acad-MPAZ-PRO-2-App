package cl.duoc.mpazpro.ui.navigation

/**
 * Rutas selladas para navegacion tipada y desacoplada
 */
sealed class AppScreens(val route: String) {
    data object Login : AppScreens("login")
    data object Registro : AppScreens("registro")
    data object RecuperarPassword : AppScreens("recuperar_password")
    data object Perfil : AppScreens("perfil")
    data object InicioApoderado : AppScreens("inicio_apoderado")
    data object ProgresoEstudiante : AppScreens("progreso_estudiante/{estudianteId}") {
        fun createRoute(estudianteId: Int) = "progreso_estudiante/$estudianteId"
    }
    data object BandejaVinculos : AppScreens("bandeja_vinculos")
    data object InicioUtp : AppScreens("inicio_utp")
    data object InicioDocente : AppScreens("inicio_docente")
    data object FormularioDocente : AppScreens("formulario_docente/{asignaturaId}") {
        fun createRoute(asignaturaId: Int) = "formulario_docente/$asignaturaId"
    }
    data object HomeEstudiante : AppScreens("home_estudiante")
    data object ActividadesEstudiante : AppScreens("actividades_estudiante/{oaId}") {
        fun createRoute(oaId: Int) = "actividades_estudiante/$oaId"
    }
    data object PerfilCamara : AppScreens("perfil_camara")
    data object ObjetivosDocente : AppScreens("objetivos_docente/{asignaturaId}") {
        fun createRoute(asignaturaId: Int) = "objetivos_docente/$asignaturaId"
    }
    data object ExportarReporte : AppScreens("exportar_reporte")
}
