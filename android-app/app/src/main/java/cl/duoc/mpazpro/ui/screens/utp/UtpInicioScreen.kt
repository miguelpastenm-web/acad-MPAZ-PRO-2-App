package cl.duoc.mpazpro.ui.screens.utp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material.icons.filled.People
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import cl.duoc.mpazpro.data.model.Asignatura
import cl.duoc.mpazpro.data.model.Asignaturas
import cl.duoc.mpazpro.ui.components.AccionesSesion
import cl.duoc.mpazpro.ui.theme.AzulInstitucional

/**
 * Inicio del perfil UTP: lista las 4 asignaturas del nivel.
 * Al elegir una, la UTP administra sus objetivos de aprendizaje. No ve resultados de alumnos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UtpInicioScreen(
    onPerfil: () -> Unit,
    onCerrarSesion: () -> Unit,
    /** null si el usuario no tiene el permiso VALIDAR_VINCULOS: la opción no se muestra. */
    onSolicitudes: (() -> Unit)? = null
) {
    var asignaturaElegida by remember { mutableStateOf<Asignatura?>(null) }
    asignaturaElegida?.let {
        ContenidosDocenteDialog(it.id, onCerrar = { asignaturaElegida = null })
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Panel UTP") },
                actions = { AccionesSesion(onPerfil = onPerfil, onCerrarSesion = onCerrarSesion) },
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
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (onSolicitudes != null) {
                FilledTonalButton(
                    onClick = onSolicitudes,
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    Icon(Icons.Default.People, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Solicitudes de apoderados")
                }
            }
            Text("Asignaturas de 2.° Básico", style = MaterialTheme.typography.titleLarge)
            Text("Elige una asignatura para crear, editar y autorizar sus objetivos de aprendizaje.")
            Asignaturas.todas.forEach { asignatura ->
                Button(
                    onClick = { asignaturaElegida = asignatura },
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) { Text(asignatura.nombre) }
            }
        }
    }
}
