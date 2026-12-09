package cl.duoc.mpazpro.ui.screens.auth

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.mpazpro.ui.components.CampoPassword
import cl.duoc.mpazpro.ui.components.CustomValidatedField
import cl.duoc.mpazpro.viewmodel.auth.CampoRegistro
import cl.duoc.mpazpro.viewmodel.auth.RegistroViewModel

/**
 * Registro público del apoderado. Al terminar la cuenta queda pendiente hasta que la UTP
 * aprueba el vínculo con el estudiante.
 */
@Composable
fun RegistroScreen(
    onBack: () -> Unit,
    viewModel: RegistroViewModel = viewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val foco = LocalFocusManager.current
    val habilitado = !estado.cargando && !estado.registrado
    val textoNombre = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next)
    val textoCorreo = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next)

    PantallaCuenta(titulo = "Crear cuenta de apoderado", onBack = onBack) {
        if (estado.registrado) {
            MensajeCuenta(
                "Tu cuenta quedó pendiente de validación por la UTP. Podrás ingresar cuando apruebe " +
                    "el vínculo con ${estado.correoEstudiante.trim()}.",
                TipoMensaje.EXITO
            )
            BotonCuenta(texto = "Volver al inicio de sesión", cargando = false, onClick = onBack)
            return@PantallaCuenta
        }

        Text("Completa tus datos y el correo institucional de tu estudiante. La UTP revisará la solicitud.")
        TarjetaCuenta(titulo = "Tus datos") {
            CustomValidatedField(
                value = estado.nombre,
                onValueChange = { viewModel.onCambio(CampoRegistro.NOMBRE, it) },
                label = "Nombre",
                errorMessage = estado.errores[CampoRegistro.NOMBRE],
                leadingIcon = Icons.Default.Person,
                keyboardOptions = textoNombre,
                enabled = habilitado
            )
            CustomValidatedField(
                value = estado.apellido,
                onValueChange = { viewModel.onCambio(CampoRegistro.APELLIDO, it) },
                label = "Apellido",
                errorMessage = estado.errores[CampoRegistro.APELLIDO],
                leadingIcon = Icons.Default.Badge,
                keyboardOptions = textoNombre,
                enabled = habilitado
            )
            CustomValidatedField(
                value = estado.correo,
                onValueChange = { viewModel.onCambio(CampoRegistro.CORREO, it) },
                label = "Tu correo",
                errorMessage = estado.errores[CampoRegistro.CORREO],
                leadingIcon = Icons.Default.Email,
                keyboardOptions = textoCorreo,
                enabled = habilitado
            )
            CampoPassword(
                value = estado.password,
                onValueChange = { viewModel.onCambio(CampoRegistro.PASSWORD, it) },
                label = "Contraseña",
                mostrar = estado.mostrarPassword,
                onAlternarMostrar = viewModel::alternarMostrarPassword,
                errorMessage = estado.errores[CampoRegistro.PASSWORD],
                enabled = habilitado
            )
            CampoPassword(
                value = estado.confirmacion,
                onValueChange = { viewModel.onCambio(CampoRegistro.CONFIRMACION, it) },
                label = "Confirmar contraseña",
                mostrar = estado.mostrarPassword,
                onAlternarMostrar = viewModel::alternarMostrarPassword,
                errorMessage = estado.errores[CampoRegistro.CONFIRMACION],
                enabled = habilitado
            )
        }
        TarjetaCuenta(titulo = "Estudiante") {
            CustomValidatedField(
                value = estado.correoEstudiante,
                onValueChange = { viewModel.onCambio(CampoRegistro.CORREO_ESTUDIANTE, it) },
                label = "Correo del estudiante",
                placeholder = "estudiante@mpaz.cl",
                errorMessage = estado.errores[CampoRegistro.CORREO_ESTUDIANTE],
                leadingIcon = Icons.Default.School,
                keyboardOptions = textoCorreo.copy(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    foco.clearFocus()
                    viewModel.registrar()
                }),
                enabled = habilitado
            )
        }
        estado.error?.let { MensajeCuenta(it) }
        BotonCuenta(texto = "Crear cuenta", cargando = estado.cargando, onClick = {
            foco.clearFocus()
            viewModel.registrar()
        })
    }
}
