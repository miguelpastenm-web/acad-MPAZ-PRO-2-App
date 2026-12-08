package cl.duoc.mpazpro.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.mpazpro.domain.usuario.Permiso
import cl.duoc.mpazpro.ui.components.CampoPassword
import cl.duoc.mpazpro.ui.components.CustomValidatedField
import cl.duoc.mpazpro.ui.components.DialogoCerrarSesion
import cl.duoc.mpazpro.ui.theme.AzulInstitucional
import cl.duoc.mpazpro.viewmodel.auth.PerfilViewModel

/**
 * Perfil común a los cuatro roles: datos personales, cambio de contraseña y cierre de sesión.
 * Lo que se muestra de más depende de los permisos del usuario, no de su rol.
 *
 * @param onBack null cuando el perfil es la pantalla de inicio (apoderado).
 */
@Composable
fun PerfilScreen(
    viewModel: PerfilViewModel,
    onBack: (() -> Unit)?,
    onCerrarSesion: () -> Unit,
    onFotoCredencial: () -> Unit
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val foco = LocalFocusManager.current
    var mostrarPassword by remember { mutableStateOf(false) }
    var confirmarCierre by remember { mutableStateOf(false) }
    val usuario = estado.usuario

    if (confirmarCierre) {
        DialogoCerrarSesion(
            onConfirmar = {
                confirmarCierre = false
                onCerrarSesion()
            },
            onCancelar = { confirmarCierre = false }
        )
    }

    PantallaCuenta(titulo = "Mi perfil", onBack = onBack) {
        if (usuario == null) {
            CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            return@PantallaCuenta
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.AccountCircle,
                contentDescription = null,
                tint = AzulInstitucional,
                modifier = Modifier.width(56.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Text(usuario.nombreCompleto, style = MaterialTheme.typography.titleLarge)
                AssistChip(onClick = {}, label = { Text(usuario.rol.etiqueta) })
            }
        }

        if (usuario.tienePermiso(Permiso.VER_PROGRESO_VINCULADOS)) {
            MensajeCuenta(
                "Tu cuenta está activa. Muy pronto podrás ver aquí el progreso de tus estudiantes vinculados.",
                TipoMensaje.AVISO
            )
        }

        estado.mensaje?.let { MensajeCuenta(it, TipoMensaje.EXITO) }
        estado.error?.let { MensajeCuenta(it) }

        TarjetaCuenta(titulo = "Datos personales") {
            CustomValidatedField(
                value = estado.nombre,
                onValueChange = viewModel::onNombreChange,
                label = "Nombre",
                errorMessage = estado.errorNombre,
                leadingIcon = Icons.Default.Person,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                enabled = !estado.cargando
            )
            CustomValidatedField(
                value = estado.apellido,
                onValueChange = viewModel::onApellidoChange,
                label = "Apellido",
                errorMessage = estado.errorApellido,
                leadingIcon = Icons.Default.Badge,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                enabled = !estado.cargando
            )
            CustomValidatedField(
                value = estado.correo,
                onValueChange = viewModel::onCorreoChange,
                label = "Correo",
                errorMessage = estado.errorCorreo,
                leadingIcon = Icons.Default.Email,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
                enabled = !estado.cargando
            )
            BotonCuenta(
                texto = "Guardar datos",
                cargando = estado.cargando,
                onClick = {
                    foco.clearFocus()
                    viewModel.guardarPerfil()
                }
            )
        }

        TarjetaCuenta(titulo = "Cambiar contraseña") {
            CampoPassword(
                value = estado.passwordActual,
                onValueChange = viewModel::onPasswordActualChange,
                label = "Contraseña actual",
                mostrar = mostrarPassword,
                onAlternarMostrar = { mostrarPassword = !mostrarPassword },
                errorMessage = estado.errorPasswordActual,
                enabled = !estado.cargando
            )
            CampoPassword(
                value = estado.passwordNueva,
                onValueChange = viewModel::onPasswordNuevaChange,
                label = "Nueva contraseña",
                mostrar = mostrarPassword,
                onAlternarMostrar = { mostrarPassword = !mostrarPassword },
                errorMessage = estado.errorPasswordNueva,
                enabled = !estado.cargando
            )
            CampoPassword(
                value = estado.confirmacion,
                onValueChange = viewModel::onConfirmacionChange,
                label = "Confirmar nueva contraseña",
                mostrar = mostrarPassword,
                onAlternarMostrar = { mostrarPassword = !mostrarPassword },
                errorMessage = estado.errorConfirmacion,
                imeAction = ImeAction.Done,
                enabled = !estado.cargando
            )
            BotonCuenta(
                texto = "Cambiar contraseña",
                cargando = estado.cargando,
                onClick = {
                    foco.clearFocus()
                    viewModel.cambiarPassword()
                }
            )
        }

        if (usuario.tienePermiso(Permiso.RESOLVER_EVALUACION)) {
            OutlinedButton(onClick = onFotoCredencial, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.CameraAlt, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Foto de mi credencial escolar")
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            OutlinedButton(onClick = { confirmarCierre = true }) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Cerrar sesión")
            }
        }
    }
}
