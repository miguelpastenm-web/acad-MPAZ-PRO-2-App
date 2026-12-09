package cl.duoc.mpazpro.ui.screens.apoderado

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.mpazpro.domain.usuario.Usuario
import cl.duoc.mpazpro.domain.usuario.Vinculo
import cl.duoc.mpazpro.ui.components.AccionesSesion
import cl.duoc.mpazpro.ui.components.CustomValidatedField
import cl.duoc.mpazpro.ui.screens.auth.MensajeCuenta
import cl.duoc.mpazpro.ui.screens.auth.PantallaCuenta
import cl.duoc.mpazpro.ui.screens.auth.TarjetaCuenta
import cl.duoc.mpazpro.ui.screens.auth.TipoMensaje
import cl.duoc.mpazpro.ui.theme.AzulInstitucional
import cl.duoc.mpazpro.viewmodel.apoderado.ApoderadoInicioViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Inicio del apoderado: estudiantes vinculados (tocar uno abre su progreso), solicitudes
 * pendientes o rechazadas y botón para pedir un vínculo nuevo.
 */
@Composable
fun ApoderadoInicioScreen(
    viewModel: ApoderadoInicioViewModel,
    onEstudiante: (Int) -> Unit,
    onPerfil: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    if (estado.mostrarSolicitud) {
        DialogoSolicitud(
            correo = estado.correoSolicitud,
            error = estado.errorCorreoSolicitud,
            enviando = estado.enviando,
            onCorreo = viewModel::onCorreoSolicitudChange,
            onEnviar = viewModel::solicitarVinculo,
            onCerrar = viewModel::cerrarSolicitud
        )
    }

    PantallaCuenta(
        titulo = "Mis estudiantes",
        onBack = null,
        acciones = {
            IconButton(onClick = viewModel::cargar, enabled = !estado.cargando) {
                Icon(Icons.Default.Refresh, contentDescription = "Actualizar")
            }
            AccionesSesion(onPerfil = onPerfil, onCerrarSesion = onCerrarSesion)
        }
    ) {
        if (estado.sinPermiso) {
            MensajeCuenta("Tu cuenta no tiene permiso para ver el progreso de estudiantes.")
            return@PantallaCuenta
        }
        estado.apoderado?.let {
            Text("Hola, ${it.nombre}", style = MaterialTheme.typography.titleLarge)
            Text("Aquí ves el avance de los estudiantes que la UTP vinculó a tu cuenta. Es solo de lectura.")
        }
        estado.mensaje?.let { MensajeCuenta(it, TipoMensaje.EXITO) }
        estado.error?.let { MensajeCuenta(it) }
        if (estado.cargando) {
            CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
        }

        TarjetaCuenta(titulo = "Estudiantes vinculados") {
            if (estado.estudiantes.isEmpty() && !estado.cargando) {
                Text(
                    "Todavía no tienes estudiantes aprobados. Cuando la UTP apruebe tu solicitud, aparecerán aquí.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            estado.estudiantes.forEachIndexed { indice, estudiante ->
                if (indice > 0) HorizontalDivider()
                FilaEstudiante(estudiante, onClick = { onEstudiante(estudiante.id) })
            }
        }

        if (estado.solicitudes.isNotEmpty()) {
            TarjetaCuenta(titulo = "Mis solicitudes") {
                estado.solicitudes.forEachIndexed { indice, solicitud ->
                    if (indice > 0) HorizontalDivider()
                    FilaSolicitud(solicitud)
                }
            }
        }

        OutlinedButton(onClick = viewModel::abrirSolicitud, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Solicitar vínculo con otro estudiante")
        }
    }
}

@Composable
private fun FilaEstudiante(estudiante: Usuario, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.School, contentDescription = null, tint = AzulInstitucional, modifier = Modifier.size(32.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(estudiante.nombreCompleto, fontWeight = FontWeight.SemiBold)
            Text(estudiante.correo, style = MaterialTheme.typography.bodySmall)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Ver progreso")
    }
}

@Composable
private fun FilaSolicitud(solicitud: Vinculo) {
    Column(Modifier.padding(vertical = 8.dp)) {
        Text(solicitud.estudianteNombre.ifBlank { solicitud.estudianteCorreo }, fontWeight = FontWeight.SemiBold)
        Text(solicitud.estudianteCorreo, style = MaterialTheme.typography.bodySmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
            AssistChip(onClick = {}, label = { Text(solicitud.estado.etiqueta) })
            solicitud.fechaSolicitud?.let {
                Spacer(Modifier.width(8.dp))
                Text(formatearFecha(it), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun DialogoSolicitud(
    correo: String,
    error: String?,
    enviando: Boolean,
    onCorreo: (String) -> Unit,
    onEnviar: () -> Unit,
    onCerrar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!enviando) onCerrar() },
        title = { Text("Solicitar vínculo") },
        text = {
            Column {
                Text("Ingresa el correo institucional del estudiante. La UTP revisará la solicitud.")
                Spacer(Modifier.size(8.dp))
                CustomValidatedField(
                    value = correo,
                    onValueChange = onCorreo,
                    label = "Correo del estudiante",
                    placeholder = "estudiante@mpaz.cl",
                    errorMessage = error,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
                    enabled = !enviando
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onEnviar, enabled = !enviando) { Text(if (enviando) "Enviando…" else "Enviar") }
        },
        dismissButton = { TextButton(onClick = onCerrar, enabled = !enviando) { Text("Cancelar") } }
    )
}

/** Fecha corta para las solicitudes, por ejemplo 08-12-2026 15:30. */
fun formatearFecha(milisegundos: Long): String =
    SimpleDateFormat("dd-MM-yyyy HH:mm", Locale("es", "CL")).format(Date(milisegundos))
