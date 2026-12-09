package cl.duoc.mpazpro.ui.screens.utp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.mpazpro.domain.usuario.Vinculo
import cl.duoc.mpazpro.ui.screens.apoderado.formatearFecha
import cl.duoc.mpazpro.ui.screens.auth.MensajeCuenta
import cl.duoc.mpazpro.ui.screens.auth.PantallaCuenta
import cl.duoc.mpazpro.ui.screens.auth.TarjetaCuenta
import cl.duoc.mpazpro.ui.screens.auth.TipoMensaje
import cl.duoc.mpazpro.ui.theme.AzulPrincipal
import cl.duoc.mpazpro.viewmodel.utp.BandejaVinculosViewModel

/** Bandeja de la UTP: solicitudes de apoderados pendientes con Aprobar y Rechazar. */
@Composable
fun BandejaVinculosScreen(
    viewModel: BandejaVinculosViewModel,
    onBack: () -> Unit
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    estado.porRechazar?.let { vinculo ->
        AlertDialog(
            onDismissRequest = viewModel::cancelarRechazo,
            title = { Text("Rechazar solicitud") },
            text = {
                Text(
                    "¿Rechazar el vínculo de ${vinculo.apoderadoNombre} con ${vinculo.estudianteNombre}? " +
                        "El apoderado no podrá ingresar con esta solicitud."
                )
            },
            confirmButton = { TextButton(onClick = viewModel::confirmarRechazo) { Text("Rechazar") } },
            dismissButton = { TextButton(onClick = viewModel::cancelarRechazo) { Text("Cancelar") } }
        )
    }

    PantallaCuenta(
        titulo = "Solicitudes de apoderados",
        onBack = onBack,
        acciones = {
            IconButton(onClick = { viewModel.cargar() }, enabled = !estado.cargando) {
                Icon(Icons.Default.Refresh, contentDescription = "Actualizar")
            }
        }
    ) {
        if (estado.sinPermiso) {
            MensajeCuenta("Tu cuenta no tiene permiso para validar vínculos.")
            return@PantallaCuenta
        }
        Text("Al aprobar, la cuenta del apoderado se activa y puede ver el progreso del estudiante.")
        estado.mensaje?.let { MensajeCuenta(it, TipoMensaje.EXITO) }
        estado.error?.let { MensajeCuenta(it) }
        if (estado.cargando && estado.pendientes.isEmpty()) {
            CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
        } else if (estado.pendientes.isEmpty() && estado.error == null) {
            MensajeCuenta("No hay solicitudes pendientes.", TipoMensaje.AVISO)
        }
        estado.pendientes.forEach { vinculo ->
            TarjetaSolicitud(
                vinculo = vinculo,
                procesando = estado.procesandoId == vinculo.id,
                bloqueado = estado.procesandoId != null,
                onAprobar = { viewModel.aprobar(vinculo) },
                onRechazar = { viewModel.pedirRechazo(vinculo) }
            )
        }
    }
}

@Composable
private fun TarjetaSolicitud(
    vinculo: Vinculo,
    procesando: Boolean,
    bloqueado: Boolean,
    onAprobar: () -> Unit,
    onRechazar: () -> Unit
) {
    TarjetaCuenta(titulo = vinculo.apoderadoNombre) {
        Text("Estudiante: ${vinculo.estudianteNombre}")
        Text(vinculo.estudianteCorreo, style = MaterialTheme.typography.bodySmall)
        vinculo.fechaSolicitud?.let {
            Text("Solicitado el ${formatearFecha(it)}", style = MaterialTheme.typography.bodySmall)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onRechazar, enabled = !bloqueado, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Close, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Rechazar")
            }
            Button(
                onClick = onAprobar,
                enabled = !bloqueado,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = AzulPrincipal)
            ) {
                if (procesando) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Aprobar")
                }
            }
        }
    }
}
