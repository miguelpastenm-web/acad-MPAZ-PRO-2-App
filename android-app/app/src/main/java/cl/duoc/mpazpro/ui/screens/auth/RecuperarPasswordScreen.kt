package cl.duoc.mpazpro.ui.screens.auth

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.mpazpro.ui.components.CampoPassword
import cl.duoc.mpazpro.ui.components.CustomValidatedField
import cl.duoc.mpazpro.viewmodel.auth.PasoRecuperacion
import cl.duoc.mpazpro.viewmodel.auth.RecuperarViewModel

/**
 * Recuperación de contraseña en dos pasos. Como el MVP no tiene servidor de correo, el
 * código que genera ms-usuarios se muestra en pantalla simulando el correo recibido.
 */
@Composable
fun RecuperarPasswordScreen(
    onBack: () -> Unit,
    viewModel: RecuperarViewModel = viewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val foco = LocalFocusManager.current
    var mostrarPassword by remember { mutableStateOf(false) }

    PantallaCuenta(titulo = "Recuperar contraseña", onBack = onBack) {
        when (estado.paso) {
            PasoRecuperacion.CORREO -> {
                Text("Paso 1 de 2 · Ingresa el correo de tu cuenta y te enviaremos un código de 6 dígitos.")
                TarjetaCuenta {
                    CustomValidatedField(
                        value = estado.correo,
                        onValueChange = viewModel::onCorreoChange,
                        label = "Correo",
                        errorMessage = estado.errorCorreo,
                        leadingIcon = Icons.Default.Email,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            foco.clearFocus()
                            viewModel.solicitarCodigo()
                        }),
                        enabled = !estado.cargando
                    )
                }
                estado.error?.let { MensajeCuenta(it) }
                BotonCuenta(texto = "Enviar código", cargando = estado.cargando, onClick = {
                    foco.clearFocus()
                    viewModel.solicitarCodigo()
                })
            }

            PasoRecuperacion.CODIGO -> {
                Text("Paso 2 de 2 · Ingresa el código y tu nueva contraseña.")
                TarjetaCuenta(titulo = "Correo simulado") {
                    Text("Para: ${estado.correo.trim()}")
                    Text("Tu código de recuperación es:")
                    Text(
                        estado.codigoSimulado.orEmpty(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Vence en ${estado.minutosVigencia} minutos y sirve una sola vez.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                TarjetaCuenta {
                    CustomValidatedField(
                        value = estado.codigo,
                        onValueChange = { viewModel.onCodigoChange(it.filter(Char::isDigit).take(6)) },
                        label = "Código",
                        errorMessage = estado.errorCodigo,
                        leadingIcon = Icons.Default.Pin,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Next),
                        enabled = !estado.cargando
                    )
                    CampoPassword(
                        value = estado.passwordNueva,
                        onValueChange = viewModel::onPasswordChange,
                        label = "Nueva contraseña",
                        mostrar = mostrarPassword,
                        onAlternarMostrar = { mostrarPassword = !mostrarPassword },
                        errorMessage = estado.errorPassword,
                        enabled = !estado.cargando
                    )
                    CampoPassword(
                        value = estado.confirmacion,
                        onValueChange = viewModel::onConfirmacionChange,
                        label = "Confirmar contraseña",
                        mostrar = mostrarPassword,
                        onAlternarMostrar = { mostrarPassword = !mostrarPassword },
                        errorMessage = estado.errorConfirmacion,
                        imeAction = ImeAction.Done,
                        enabled = !estado.cargando
                    )
                }
                estado.error?.let { MensajeCuenta(it) }
                BotonCuenta(texto = "Cambiar contraseña", cargando = estado.cargando, onClick = {
                    foco.clearFocus()
                    viewModel.restablecer()
                })
                TextButton(onClick = viewModel::volverAlCorreo, enabled = !estado.cargando) {
                    Text("Pedir otro código")
                }
            }

            PasoRecuperacion.LISTO -> {
                MensajeCuenta("Tu contraseña se cambió. Ya puedes iniciar sesión.", TipoMensaje.EXITO)
                BotonCuenta(texto = "Volver al inicio de sesión", cargando = false, onClick = onBack)
            }
        }
    }
}
