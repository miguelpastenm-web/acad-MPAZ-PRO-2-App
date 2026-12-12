package cl.duoc.mpazpro.ui.screens.student

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.mpazpro.viewmodel.student.EvaluacionConfigUi
import cl.duoc.mpazpro.viewmodel.student.ObjetivoEstudianteUi
import cl.duoc.mpazpro.viewmodel.student.ObjetivosEstudianteUiState
import cl.duoc.mpazpro.viewmodel.student.ObjetivosEstudianteViewModel
import cl.duoc.mpazpro.viewmodel.student.textoIntentosUsados
import cl.duoc.mpazpro.viewmodel.student.textoBotonMaterial
import cl.duoc.mpazpro.viewmodel.student.tieneMaterialDeAprendizaje
import cl.duoc.mpazpro.viewmodel.student.StudentHomeViewModel
import cl.duoc.mpazpro.ui.components.AccionesSesion
import cl.duoc.mpazpro.ui.theme.AzulInstitucional

/**
 * Modelo de datos inmutable para representar una materia escolar.
 * Define la estructura que necesita la tarjeta visual.
 */
data class MateriaItem(
    val asignaturaId: Int,
    val nombre: String,
    val icono: ImageVector,
    val objetivos: List<ObjetivoEstudianteUi>
)

/**
 * Pantalla principal del Estudiante de 2.º Básico.
 *
 * RESPONSABILIDADES:
 * 1. Presentar de forma amigable y ordenada las 4 asignaturas del currículum.
 * 2. Conectar y reflejar los parámetros de evaluación fijados por el docente (fecha, docente, intentos).
 * 3. Acceder a la credencial y perfil escolar del propio estudiante.
 * 4. Desacoplamiento total: no conoce NavController ni la capa data/local, solo emite callbacks.
 *
 * MVVM: La pantalla solo interactúa con StudentHomeViewModel.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentHomeScreen(
    onPerfil: () -> Unit,
    onCerrarSesion: () -> Unit,
    onSelectMateria: (Int) -> Unit,
    onNavigateToProfile: () -> Unit,
    homeViewModel: StudentHomeViewModel = viewModel(),
    objetivosViewModel: ObjetivosEstudianteViewModel = viewModel()
) {
    val scrollState = rememberScrollState()
    val uiState by homeViewModel.uiState.collectAsStateWithLifecycle()

    val objetivosUi by objetivosViewModel.uiState.collectAsStateWithLifecycle()
    var materialAbierto by remember { mutableStateOf(false) }

    if (materialAbierto) {
        AlertDialog(
            onDismissRequest = { materialAbierto = false },
            confirmButton = { TextButton(onClick = { materialAbierto = false }) { Text("Cerrar") } },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) { ExplorarPerrosRecurso() } }
        )
    }

    // Al volver de una actividad o del perfil se recarga para actualizar objetivos y saludo.
    LifecycleResumeEffect(Unit) {
        homeViewModel.recargar()
        objetivosViewModel.cargar()
        onPauseOrDispose { }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mis Asignaturas") },
                actions = { AccionesSesion(onPerfil = onPerfil, onCerrarSesion = onCerrarSesion) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AzulInstitucional,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(scrollState)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Tarjeta de Bienvenida y Motivación Pedagógica
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (uiState.avatarBitmap != null) {
                        Image(
                            bitmap = uiState.avatarBitmap!!.asImageBitmap(),
                            contentDescription = "Avatar de ${uiState.nombreCompleto}",
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = uiState.saludo,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${uiState.curso} - Escuela Marcela Paz",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        if (uiState.mostrarPersonalizarPerfil) {
                            TextButton(
                                onClick = onNavigateToProfile,
                                contentPadding = PaddingValues(0.dp)
                            ) { Text("Personaliza tu perfil") }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Selecciona una materia para practicar tus desafíos:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Solo las asignaturas con objetivos asignados por el docente
            when (val estado = objetivosUi) {
                ObjetivosEstudianteUiState.Cargando -> CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                is ObjetivosEstudianteUiState.Error -> {
                    Text(estado.mensaje, color = MaterialTheme.colorScheme.error)
                    Button(onClick = objetivosViewModel::cargar, modifier = Modifier.fillMaxWidth()) {
                        Text("Reintentar")
                    }
                }
                is ObjetivosEstudianteUiState.Exito -> {
                    if (estado.asignaturas.isEmpty()) {
                        Text("Aún no tienes objetivos asignados")
                    }
                    estado.asignaturas.forEach { grupo ->
                        val materia = MateriaItem(
                            asignaturaId = grupo.asignatura.id,
                            nombre = grupo.asignatura.nombre,
                            icono = iconoDe(grupo.asignatura.id),
                            objetivos = grupo.objetivos
                        )
                        MateriaCard(
                            materia = materia,
                            config = homeViewModel.obtenerConfiguracion(materia.nombre),
                            intentosUsados = uiState.intentosUsados[materia.asignaturaId] ?: 0,
                            onClick = { onSelectMateria(materia.asignaturaId) },
                            onMaterial = { materialAbierto = true }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Botón en la sección del Estudiante para gestionar su Credencial Escolar
            OutlinedButton(
                onClick = onNavigateToProfile,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Mi Credencial y Perfil Escolar",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * Componente reutilizable para cada tarjeta de Asignatura.
 * Sigue los principios de accesibilidad para lectores iniciales:
 * - Botones amplios
 * - Tipografía grande y de alto contraste
 * - Información oficial docente integrada
 */
@Composable
private fun MateriaCard(
    materia: MateriaItem,
    config: EvaluacionConfigUi?,
    intentosUsados: Int,
    onClick: () -> Unit,
    onMaterial: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Encabezado de la Tarjeta con Ícono Oficial de Compose
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = materia.icono,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = materia.nombre,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        )
                    }
                }
            }

            // Objetivos asignados con su estado simple (sin puntajes ni promedios)
            materia.objetivos.forEach { objetivo ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (objetivo.logrado) "✓" else "…",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (objetivo.logrado) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(objetivo.codigo, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(objetivo.descripcion, style = MaterialTheme.typography.bodyMedium)
                        if (!objetivo.tieneActividades) {
                            Text(
                                text = "Este objetivo aún no tiene actividades",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    Text(
                        text = if (objetivo.logrado) "Logrado" else "En proceso",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Panel de Parámetros Docentes Conectados (Sin emojis, usando Icons oficiales)
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (config != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Docente: ${config.docente} (${config.codigoDocente})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Límite: ${config.fechaLimite}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.FormatListNumbered,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = textoIntentosUsados(intentosUsados, config.maxIntentos),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Tu docente aún no habilitó esta evaluación",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Botón interactivo de inicio de actividades
            Button(
                onClick = onClick,
                enabled = config != null && materia.objetivos.any { it.tieneActividades },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = "Iniciar Desafío",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null
                )
            }

            // Material de aprendizaje: independiente de la evaluación
            OutlinedButton(
                onClick = onMaterial,
                enabled = tieneMaterialDeAprendizaje(materia.asignaturaId),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = textoBotonMaterial(materia.asignaturaId),
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
    }
}

private fun iconoDe(asignaturaId: Int): ImageVector = when (asignaturaId) {
    1 -> Icons.Default.AutoStories
    2 -> Icons.Default.Calculate
    3 -> Icons.Default.Forest
    else -> Icons.Default.Public
}
