package cl.duoc.mpazpro.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cl.duoc.mpazpro.data.local.preferences.SesionManager
import cl.duoc.mpazpro.data.local.preferences.SesionStore
import cl.duoc.mpazpro.domain.usuario.Permiso
import cl.duoc.mpazpro.ui.screens.apoderado.ApoderadoInicioScreen
import cl.duoc.mpazpro.ui.screens.apoderado.ProgresoEstudianteScreen
import cl.duoc.mpazpro.ui.screens.auth.LoginScreen
import cl.duoc.mpazpro.ui.screens.auth.PerfilScreen
import cl.duoc.mpazpro.ui.screens.auth.RecuperarPasswordScreen
import cl.duoc.mpazpro.ui.screens.auth.RegistroScreen
import cl.duoc.mpazpro.ui.screens.student.ProfileCameraScreen
import cl.duoc.mpazpro.ui.screens.student.StudentActivityScreen
import cl.duoc.mpazpro.ui.screens.student.StudentHomeScreen
import cl.duoc.mpazpro.ui.screens.teacher.DocenteInicioScreen
import cl.duoc.mpazpro.ui.screens.teacher.ExportReportScreen
import cl.duoc.mpazpro.ui.screens.teacher.ObjetivosAprendizajeScreen
import cl.duoc.mpazpro.ui.screens.teacher.TeacherFormScreen
import cl.duoc.mpazpro.ui.screens.utp.BandejaVinculosScreen
import cl.duoc.mpazpro.ui.screens.utp.UtpInicioScreen
import cl.duoc.mpazpro.ui.theme.FondoInstitucional
import cl.duoc.mpazpro.viewmodel.apoderado.ApoderadoInicioViewModel
import cl.duoc.mpazpro.viewmodel.apoderado.ProgresoEstudianteViewModel
import cl.duoc.mpazpro.viewmodel.auth.AuthViewModel
import cl.duoc.mpazpro.viewmodel.auth.EstadoSesion
import cl.duoc.mpazpro.viewmodel.auth.PerfilViewModel
import cl.duoc.mpazpro.viewmodel.utp.BandejaVinculosViewModel

/**
 * Grafo centralizado de navegacion con transiciones fluidas.
 *
 * La primera pantalla depende de la sesión guardada: sin sesión se abre el login y con
 * sesión se abre directamente el inicio del usuario (usuario.rutaInicio()).
 */
@Composable
fun AppNavigation(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val contexto = LocalContext.current.applicationContext
    val sesionStore: SesionStore = remember { SesionManager(contexto) }
    val authViewModel: AuthViewModel = viewModel(
        factory = viewModelFactory { initializer { AuthViewModel(sesionStore) } }
    )
    val sesion by authViewModel.sesion.collectAsStateWithLifecycle()

    if (sesion == EstadoSesion.Cargando) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(FondoInstitucional),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    // Se calcula una sola vez: el NavHost no admite cambiar su destino inicial.
    val inicio = remember {
        (sesion as? EstadoSesion.Activa)?.usuario?.rutaInicio() ?: AppScreens.Login.route
    }
    val cerrarSesion: () -> Unit = {
        authViewModel.cerrarSesion {
            navController.navigate(AppScreens.Login.route) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
    }
    val abrirPerfil: () -> Unit = { navController.navigate(AppScreens.Perfil.route) }
    // Las opciones de la UTP se muestran según el permiso, no según el rol.
    val puedeValidarVinculos =
        (sesion as? EstadoSesion.Activa)?.usuario?.tienePermiso(Permiso.VALIDAR_VINCULOS) == true

    NavHost(
        navController = navController,
        startDestination = inicio,
        modifier = modifier,
        enterTransition = {
            fadeIn(animationSpec = tween(300)) + slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(300)
            )
        },
        exitTransition = {
            fadeOut(animationSpec = tween(300)) + slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(300)
            )
        },
        popEnterTransition = {
            fadeIn(animationSpec = tween(300)) + slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(300)
            )
        },
        popExitTransition = {
            fadeOut(animationSpec = tween(300)) + slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(300)
            )
        }
    ) {
        cuentaGraph(navController, authViewModel, sesionStore, cerrarSesion)
        utpGraph(navController, sesionStore, abrirPerfil, cerrarSesion, puedeValidarVinculos)
        apoderadoGraph(navController, sesionStore, abrirPerfil, cerrarSesion)
        docenteGraph(navController, abrirPerfil, cerrarSesion)
        estudianteGraph(navController, abrirPerfil, cerrarSesion)
    }
}

/** Login, registro de apoderado, recuperación de contraseña y perfil. */
private fun NavGraphBuilder.cuentaGraph(
    navController: NavHostController,
    authViewModel: AuthViewModel,
    sesionStore: SesionStore,
    cerrarSesion: () -> Unit
) {
    composable(AppScreens.Login.route) {
        LoginScreen(
            viewModel = authViewModel,
            onIngresar = { usuario ->
                // Polimorfismo: cada subclase de Usuario sabe cuál es su pantalla de inicio.
                navController.navigate(usuario.rutaInicio()) {
                    popUpTo(AppScreens.Login.route) { inclusive = true }
                }
            },
            onRegistro = { navController.navigate(AppScreens.Registro.route) },
            onRecuperar = { navController.navigate(AppScreens.RecuperarPassword.route) }
        )
    }
    composable(AppScreens.Registro.route) {
        RegistroScreen(onBack = { navController.popBackStack() })
    }
    composable(AppScreens.RecuperarPassword.route) {
        RecuperarPasswordScreen(onBack = { navController.popBackStack() })
    }
    composable(AppScreens.Perfil.route) {
        PerfilDestino(sesionStore, navController, onBack = { navController.popBackStack() }, cerrarSesion)
    }
}

/** Rutas del apoderado: sus estudiantes vinculados y el progreso de cada uno. */
private fun NavGraphBuilder.apoderadoGraph(
    navController: NavHostController,
    sesionStore: SesionStore,
    abrirPerfil: () -> Unit,
    cerrarSesion: () -> Unit
) {
    composable(AppScreens.InicioApoderado.route) {
        val inicioViewModel: ApoderadoInicioViewModel = viewModel(
            factory = viewModelFactory { initializer { ApoderadoInicioViewModel(sesionStore) } }
        )
        ApoderadoInicioScreen(
            viewModel = inicioViewModel,
            onEstudiante = { navController.navigate(AppScreens.ProgresoEstudiante.createRoute(it)) },
            onPerfil = abrirPerfil,
            onCerrarSesion = cerrarSesion
        )
    }
    composable(
        route = AppScreens.ProgresoEstudiante.route,
        arguments = listOf(navArgument("estudianteId") { type = NavType.IntType })
    ) { backStackEntry ->
        val progresoViewModel: ProgresoEstudianteViewModel = viewModel(
            factory = viewModelFactory { initializer { ProgresoEstudianteViewModel(sesionStore) } }
        )
        ProgresoEstudianteScreen(
            estudianteId = backStackEntry.arguments?.getInt("estudianteId") ?: -1,
            viewModel = progresoViewModel,
            onBack = { navController.popBackStack() }
        )
    }
}

@Composable
private fun PerfilDestino(
    sesionStore: SesionStore,
    navController: NavHostController,
    onBack: (() -> Unit)?,
    cerrarSesion: () -> Unit
) {
    val perfilViewModel: PerfilViewModel = viewModel(
        factory = viewModelFactory { initializer { PerfilViewModel(sesionStore) } }
    )
    PerfilScreen(
        viewModel = perfilViewModel,
        onBack = onBack,
        onCerrarSesion = cerrarSesion,
        onFotoCredencial = { navController.navigate(AppScreens.PerfilCamara.route) }
    )
}

/** Rutas del perfil UTP. */
private fun NavGraphBuilder.utpGraph(
    navController: NavHostController,
    sesionStore: SesionStore,
    abrirPerfil: () -> Unit,
    cerrarSesion: () -> Unit,
    puedeValidarVinculos: Boolean
) {
    composable(AppScreens.InicioUtp.route) {
        UtpInicioScreen(
            onPerfil = abrirPerfil,
            onCerrarSesion = cerrarSesion,
            onSolicitudes = if (puedeValidarVinculos) {
                { navController.navigate(AppScreens.BandejaVinculos.route) }
            } else null
        )
    }
    composable(AppScreens.BandejaVinculos.route) {
        val bandejaViewModel: BandejaVinculosViewModel = viewModel(
            factory = viewModelFactory { initializer { BandejaVinculosViewModel(sesionStore) } }
        )
        BandejaVinculosScreen(viewModel = bandejaViewModel, onBack = { navController.popBackStack() })
    }
}

/** Rutas del perfil docente. */
private fun NavGraphBuilder.docenteGraph(
    navController: NavHostController,
    abrirPerfil: () -> Unit,
    cerrarSesion: () -> Unit
) {
    composable(AppScreens.InicioDocente.route) {
        DocenteInicioScreen(
            onPerfil = abrirPerfil,
            onCerrarSesion = cerrarSesion,
            onParametros = { asignaturaId ->
                navController.navigate(AppScreens.FormularioDocente.createRoute(asignaturaId))
            },
            onObjetivos = { asignaturaId ->
                navController.navigate(AppScreens.ObjetivosDocente.createRoute(asignaturaId))
            },
            onInformes = { navController.navigate(AppScreens.ExportarReporte.route) }
        )
    }
    composable(
        route = AppScreens.FormularioDocente.route,
        arguments = listOf(navArgument("asignaturaId") { type = NavType.IntType })
    ) { backStackEntry ->
        TeacherFormScreen(
            asignaturaId = backStackEntry.arguments?.getInt("asignaturaId") ?: 1,
            onBack = { navController.popBackStack() }
        )
    }
    composable(
        route = AppScreens.ObjetivosDocente.route,
        arguments = listOf(navArgument("asignaturaId") { type = NavType.IntType })
    ) { backStackEntry ->
        ObjetivosAprendizajeScreen(
            asignaturaId = backStackEntry.arguments?.getInt("asignaturaId") ?: 1,
            onBack = { navController.popBackStack() }
        )
    }
    composable(AppScreens.ExportarReporte.route) {
        ExportReportScreen(
            onBack = { navController.popBackStack() }
        )
    }
}

/** Rutas del perfil estudiante. */
private fun NavGraphBuilder.estudianteGraph(
    navController: NavHostController,
    abrirPerfil: () -> Unit,
    cerrarSesion: () -> Unit
) {
    composable(AppScreens.HomeEstudiante.route) {
        StudentHomeScreen(
            onPerfil = abrirPerfil,
            onCerrarSesion = cerrarSesion,
            onSelectMateria = { oaId ->
                navController.navigate(AppScreens.ActividadesEstudiante.createRoute(oaId))
            },
            onNavigateToProfile = { navController.navigate(AppScreens.PerfilCamara.route) }
        )
    }
    composable(
        route = AppScreens.ActividadesEstudiante.route,
        arguments = listOf(
            navArgument("oaId") {
                type = NavType.IntType
                defaultValue = -1
            }
        )
    ) { backStackEntry ->
        val oaId = backStackEntry.arguments?.getInt("oaId") ?: -1
        StudentActivityScreen(
            onBack = { navController.popBackStack() },
            oaId = oaId
        )
    }
    composable(AppScreens.PerfilCamara.route) {
        ProfileCameraScreen(
            onBack = { navController.popBackStack() }
        )
    }
}
