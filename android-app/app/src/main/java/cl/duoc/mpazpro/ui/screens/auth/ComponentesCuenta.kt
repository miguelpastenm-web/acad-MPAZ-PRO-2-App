package cl.duoc.mpazpro.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.duoc.mpazpro.ui.theme.AzulInstitucional
import cl.duoc.mpazpro.ui.theme.AzulPrincipal
import cl.duoc.mpazpro.ui.theme.FondoInstitucional

/** Tipo de mensaje de los formularios de cuenta. */
enum class TipoMensaje { ERROR, AVISO, EXITO }

/** Recuadro con el resultado de una operación de cuenta. */
@Composable
fun MensajeCuenta(texto: String, esAviso: Boolean = false) {
    MensajeCuenta(texto, if (esAviso) TipoMensaje.AVISO else TipoMensaje.ERROR)
}

@Composable
fun MensajeCuenta(texto: String, tipo: TipoMensaje) {
    val (fondo, color, icono) = when (tipo) {
        TipoMensaje.ERROR -> Triple(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.error, Icons.Default.ErrorOutline)
        TipoMensaje.AVISO -> Triple(Color(0xFFFFF4D6), Color(0xFF8A5A00), Icons.Default.Info)
        TipoMensaje.EXITO -> Triple(Color(0xFFE3F5E8), Color(0xFF1E6B34), Icons.Default.CheckCircle)
    }
    Surface(color = fondo, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icono as ImageVector, contentDescription = null, tint = color)
            Spacer(Modifier.width(10.dp))
            Text(texto, color = color, fontSize = 14.sp)
        }
    }
}

/** Botón principal que muestra un indicador mientras se espera al servidor. */
@Composable
fun BotonCuenta(texto: String, cargando: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        enabled = !cargando,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(26.dp),
        colors = ButtonDefaults.buttonColors(containerColor = AzulPrincipal)
    ) {
        if (cargando) {
            CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
        } else {
            Text(texto, fontWeight = FontWeight.SemiBold)
        }
    }
}

/**
 * Estructura común de registro, recuperación y perfil: barra institucional y contenido
 * desplazable que sube con el teclado.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaCuenta(
    titulo: String,
    onBack: (() -> Unit)?,
    acciones: @Composable () -> Unit = {},
    contenido: @Composable ColumnScope.() -> Unit
) {
    Scaffold(
        containerColor = FondoInstitucional,
        topBar = {
            TopAppBar(
                title = { Text(titulo) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                        }
                    }
                },
                actions = { acciones() },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AzulInstitucional,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = contenido
        )
    }
}

/** Tarjeta blanca que agrupa un formulario. */
@Composable
fun TarjetaCuenta(titulo: String? = null, contenido: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (titulo != null) {
                Text(titulo, style = MaterialTheme.typography.titleMedium, color = AzulInstitucional)
                Spacer(Modifier.height(4.dp))
            }
            contenido()
        }
    }
}
