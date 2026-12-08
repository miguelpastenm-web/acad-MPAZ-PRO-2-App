package cl.duoc.mpazpro.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation

/** Campo de contraseña con validación y botón para mostrarla u ocultarla. */
@Composable
fun CampoPassword(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    mostrar: Boolean,
    onAlternarMostrar: () -> Unit,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    imeAction: ImeAction = ImeAction.Next,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    enabled: Boolean = true
) {
    CustomValidatedField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier,
        errorMessage = errorMessage,
        leadingIcon = Icons.Default.Lock,
        trailingCustomIcon = {
            IconButton(onClick = onAlternarMostrar) {
                Icon(
                    imageVector = if (mostrar) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (mostrar) "Ocultar contraseña" else "Mostrar contraseña"
                )
            }
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        keyboardActions = keyboardActions,
        visualTransformation = if (mostrar) VisualTransformation.None else PasswordVisualTransformation(),
        enabled = enabled
    )
}

/**
 * Botones de la barra superior en las pantallas de inicio: abrir el perfil y cerrar sesión
 * (con confirmación).
 */
@Composable
fun AccionesSesion(onPerfil: () -> Unit, onCerrarSesion: () -> Unit) {
    var confirmar by remember { mutableStateOf(false) }
    Row {
        IconButton(onClick = onPerfil) {
            Icon(Icons.Default.AccountCircle, contentDescription = "Mi perfil")
        }
        IconButton(onClick = { confirmar = true }) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Cerrar sesión")
        }
    }
    if (confirmar) {
        DialogoCerrarSesion(
            onConfirmar = {
                confirmar = false
                onCerrarSesion()
            },
            onCancelar = { confirmar = false }
        )
    }
}

@Composable
fun DialogoCerrarSesion(onConfirmar: () -> Unit, onCancelar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("Cerrar sesión") },
        text = { Text("¿Quieres cerrar tu sesión en este dispositivo?") },
        confirmButton = { TextButton(onClick = onConfirmar) { Text("Cerrar sesión") } },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } }
    )
}
