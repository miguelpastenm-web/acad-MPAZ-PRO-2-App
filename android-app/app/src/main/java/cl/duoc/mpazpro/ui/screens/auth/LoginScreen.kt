package cl.duoc.mpazpro.ui.screens.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.mpazpro.domain.usuario.Usuario
import cl.duoc.mpazpro.ui.components.CampoPassword
import cl.duoc.mpazpro.ui.components.CustomValidatedField
import cl.duoc.mpazpro.ui.theme.AzulInstitucional
import cl.duoc.mpazpro.ui.theme.AzulPrincipal
import cl.duoc.mpazpro.ui.theme.FondoInstitucional
import cl.duoc.mpazpro.viewmodel.auth.AuthViewModel
import androidx.compose.ui.res.painterResource
import cl.duoc.mpazpro.R

/**
 * Inicio de sesión con correo y contraseña de ms-usuarios. Reemplaza a la antigua
 * pantalla de elección de perfil: el rol lo define la cuenta.
 */
@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onIngresar: (Usuario) -> Unit,
    onRegistro: () -> Unit,
    onRecuperar: () -> Unit
) {
    val estado by viewModel.login.collectAsStateWithLifecycle()
    val foco = LocalFocusManager.current
    val ingresar = {
        foco.clearFocus()
        viewModel.iniciarSesion(onIngresar)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoInstitucional)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EncabezadoInstitucional()

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .offset(y = (-28).dp),
                shape = RoundedCornerShape(30.dp),
                color = Color.White,
                shadowElevation = 10.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Escuela Escritora\nMarcela Paz",
                        fontSize = 24.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = AzulInstitucional,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Ingresa con tu cuenta institucional",
                        fontSize = 14.sp,
                        color = Color(0xFF53678C)
                    )
                    Spacer(Modifier.height(12.dp))

                    CustomValidatedField(
                        value = estado.correo,
                        onValueChange = viewModel::onCorreoChange,
                        label = "Correo",
                        placeholder = "nombre@mpaz.cl",
                        errorMessage = estado.errorCorreo,
                        leadingIcon = Icons.Default.Email,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                        enabled = !estado.cargando
                    )
                    CampoPassword(
                        value = estado.password,
                        onValueChange = viewModel::onPasswordChange,
                        label = "Contraseña",
                        mostrar = estado.mostrarPassword,
                        onAlternarMostrar = viewModel::alternarMostrarPassword,
                        errorMessage = estado.errorPassword,
                        imeAction = ImeAction.Done,
                        keyboardActions = KeyboardActions(onDone = { ingresar() }),
                        enabled = !estado.cargando
                    )

                    estado.error?.let { mensaje ->
                        MensajeCuenta(texto = mensaje, esAviso = estado.cuentaPendiente)
                    }

                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = ingresar,
                        enabled = !estado.cargando,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AzulPrincipal)
                    ) {
                        if (estado.cargando) {
                            CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text("Ingresar", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    TextButton(onClick = onRecuperar, enabled = !estado.cargando) {
                        Text("¿Olvidaste tu contraseña?")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("¿Eres apoderado?", fontSize = 14.sp, color = Color(0xFF53678C))
                        TextButton(onClick = onRegistro, enabled = !estado.cargando) {
                            Text("Crea tu cuenta")
                        }
                    }
                }
            }

            Text(
                text = "Las cuentas de UTP, docentes y estudiantes las crea la Jefatura UTP.",
                fontSize = 12.sp,
                color = Color(0xFF6D80A3),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(start = 30.dp, end = 30.dp, bottom = 32.dp)
            )
        }
    }
}

@Composable
private fun EncabezadoInstitucional() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF102B61), Color(0xFF234B98), Color(0xFF3264BB))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 30.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.logo_mpaz),
                contentDescription = "Logo de MPAZ PRO",
                modifier = Modifier.size(88.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "MPAZ PRO 2.0",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(text = "Aprender • Evaluar • Crecer", color = Color(0xFFD7E5FF), fontSize = 13.sp)
        }
    }
}
