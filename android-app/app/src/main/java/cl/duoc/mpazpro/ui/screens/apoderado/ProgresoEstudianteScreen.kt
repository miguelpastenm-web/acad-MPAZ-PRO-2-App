package cl.duoc.mpazpro.ui.screens.apoderado

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.mpazpro.ui.screens.auth.MensajeCuenta
import cl.duoc.mpazpro.ui.screens.auth.PantallaCuenta
import cl.duoc.mpazpro.ui.screens.auth.TarjetaCuenta
import cl.duoc.mpazpro.ui.screens.auth.TipoMensaje
import cl.duoc.mpazpro.viewmodel.apoderado.ProgresoEstudianteViewModel
import cl.duoc.mpazpro.viewmodel.apoderado.ProgresoObjetivo
import cl.duoc.mpazpro.viewmodel.teacher.EstadoRendimiento

/** Progreso de un estudiante vinculado, en solo lectura, por asignatura y objetivo. */
@Composable
fun ProgresoEstudianteScreen(
    estudianteId: Int,
    viewModel: ProgresoEstudianteViewModel,
    onBack: () -> Unit
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(estudianteId) { viewModel.cargar(estudianteId) }

    PantallaCuenta(
        titulo = estado.estudiante?.nombreCompleto ?: "Progreso",
        onBack = onBack,
        acciones = {
            IconButton(onClick = { viewModel.cargar(estudianteId) }, enabled = !estado.cargando) {
                Icon(Icons.Default.Refresh, contentDescription = "Actualizar")
            }
        }
    ) {
        if (estado.cargando) {
            CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            return@PantallaCuenta
        }
        estado.error?.let {
            MensajeCuenta(it)
            return@PantallaCuenta
        }
        Text(
            "Estado de cada objetivo de aprendizaje según las evaluaciones registradas. " +
                "Un objetivo se considera logrado con al menos 2 resultados y promedio de 60 o más.",
            style = MaterialTheme.typography.bodyMedium
        )
        estado.aviso?.let { MensajeCuenta(it, TipoMensaje.AVISO) }
        if (estado.asignaturas.isEmpty()) {
            MensajeCuenta("Todavía no hay objetivos disponibles para este curso.", TipoMensaje.AVISO)
        }
        estado.asignaturas.forEach { asignatura ->
            TarjetaCuenta(titulo = "${asignatura.nombre} · ${asignatura.logrados}/${asignatura.objetivos.size} logrados") {
                asignatura.objetivos.forEachIndexed { indice, progreso ->
                    if (indice > 0) HorizontalDivider()
                    FilaObjetivo(progreso)
                }
            }
        }
    }
}

@Composable
private fun FilaObjetivo(progreso: ProgresoObjetivo) {
    Column(Modifier.padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(progreso.objetivo.codigoMineduc, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            EtiquetaEstado(progreso.estado)
        }
        Text(progreso.objetivo.descripcion, style = MaterialTheme.typography.bodySmall)
        progreso.aprobacion?.takeIf { it.intentos > 0 }?.let {
            Text(
                "Resultados: ${it.intentos} · Promedio: ${"%.1f".format(it.promedio)}",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun EtiquetaEstado(estado: EstadoRendimiento) {
    val (texto, fondo, color) = when (estado) {
        EstadoRendimiento.LOGRADO -> Triple("Logrado", Color(0xFFE3F5E8), Color(0xFF1E6B34))
        EstadoRendimiento.REFUERZO -> Triple("Refuerzo", Color(0xFFFFE4E1), Color(0xFF9C2A1E))
        EstadoRendimiento.EN_PROCESO -> Triple("En proceso", Color(0xFFFFF4D6), Color(0xFF8A5A00))
        EstadoRendimiento.SIN_DATOS -> Triple("Sin datos", Color(0xFFECEFF4), Color(0xFF53678C))
    }
    Spacer(Modifier.width(8.dp))
    Surface(color = fondo, shape = RoundedCornerShape(12.dp)) {
        Text(texto, color = color, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}
