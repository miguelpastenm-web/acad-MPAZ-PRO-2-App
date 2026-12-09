package cl.duoc.mpazpro.ui.screens.teacher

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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import cl.duoc.mpazpro.data.model.Asignaturas
import cl.duoc.mpazpro.ui.components.AccionesSesion
import cl.duoc.mpazpro.ui.theme.AzulInstitucional

/**
 * Inicio del perfil docente: primero elige su asignatura (MVP sin login)
 * y luego accede a sus parámetros, sus objetivos y sus informes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocenteInicioScreen(
    onPerfil: () -> Unit,
    onCerrarSesion: () -> Unit,
    onParametros: (asignaturaId: Int) -> Unit,
    onObjetivos: (asignaturaId: Int) -> Unit,
    onInformes: () -> Unit
) {
    var asignaturaId by rememberSaveable { mutableStateOf<Int?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Panel Docente") },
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
            Text("¿Qué asignatura enseñas?", style = MaterialTheme.typography.titleLarge)
            Asignaturas.todas.forEach { asignatura ->
                FilterChip(
                    selected = asignaturaId == asignatura.id,
                    onClick = { asignaturaId = asignatura.id },
                    label = { Text(asignatura.nombre) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            val elegida = asignaturaId
            if (elegida != null) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Button(
                    onClick = { onObjetivos(elegida) },
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) { Text("Objetivos de aprendizaje") }
                FilledTonalButton(
                    onClick = { onParametros(elegida) },
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) { Text("Parámetros de evaluación") }
            }

            // El informe abarca todas las asignaturas: siempre está disponible.
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            FilledTonalButton(
                onClick = onInformes,
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) { Text("Informes y observaciones") }
        }
    }
}
