package cl.duoc.mpazpro.viewmodel.apoderado

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.mpazpro.data.local.preferences.SesionStore
import cl.duoc.mpazpro.data.model.Asignaturas
import cl.duoc.mpazpro.data.remote.dto.AprobacionDto
import cl.duoc.mpazpro.data.remote.dto.ObjetivoDto
import cl.duoc.mpazpro.data.repository.ContenidosRemoteRepository
import cl.duoc.mpazpro.data.repository.ResultadosRemoteRepository
import cl.duoc.mpazpro.data.repository.VinculosRemoteRepository
import cl.duoc.mpazpro.data.repository.VinculosRepository
import cl.duoc.mpazpro.domain.usuario.Permiso
import cl.duoc.mpazpro.domain.usuario.Usuario
import cl.duoc.mpazpro.viewmodel.teacher.EstadoRendimiento
import cl.duoc.mpazpro.viewmodel.teacher.estadoRendimiento
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Un objetivo con su rendimiento; aprobacion es null si ms-resultados no respondió. */
data class ProgresoObjetivo(val objetivo: ObjetivoDto, val aprobacion: AprobacionDto?) {
    val estado: EstadoRendimiento get() = estadoRendimiento(aprobacion)
}

data class ProgresoAsignatura(val asignaturaId: Int, val nombre: String, val objetivos: List<ProgresoObjetivo>) {
    val logrados: Int get() = objetivos.count { it.estado == EstadoRendimiento.LOGRADO }
}

data class ProgresoEstudianteUiState(
    val estudiante: Usuario? = null,
    val asignaturas: List<ProgresoAsignatura> = emptyList(),
    val cargando: Boolean = false,
    /** Error que impide mostrar el progreso (sin permiso, sin vínculo o ms-contenidos apagado). */
    val error: String? = null,
    /** ms-resultados no respondió: se muestran los objetivos sin rendimiento. */
    val aviso: String? = null
)

/**
 * Progreso en solo lectura de un estudiante vinculado, por asignatura y objetivo.
 * Usa la misma regla que el docente (Logrado, Refuerzo o En proceso) a partir de la
 * aprobación que calcula ms-resultados.
 */
class ProgresoEstudianteViewModel(
    private val sesionStore: SesionStore,
    private val vinculos: VinculosRepository = VinculosRemoteRepository(),
    private val resultados: ResultadosRemoteRepository = ResultadosRemoteRepository(),
    private val contenidos: ContenidosRemoteRepository = ContenidosRemoteRepository()
) : ViewModel() {

    private val _estado = MutableStateFlow(ProgresoEstudianteUiState())
    val estado: StateFlow<ProgresoEstudianteUiState> = _estado.asStateFlow()

    fun cargar(estudianteId: Int) {
        if (_estado.value.cargando) return
        _estado.update { it.copy(cargando = true, error = null, aviso = null) }
        viewModelScope.launch {
            _estado.value = consultar(estudianteId)
        }
    }

    private suspend fun consultar(estudianteId: Int): ProgresoEstudianteUiState {
        val apoderado = sesionStore.usuario.first()
        if (apoderado == null || !apoderado.tienePermiso(Permiso.VER_PROGRESO_VINCULADOS)) {
            return ProgresoEstudianteUiState(error = "Tu cuenta no tiene permiso para ver el progreso de estudiantes.")
        }
        val vinculados = vinculos.estudiantesVinculados(apoderado.id).getOrElse {
            return ProgresoEstudianteUiState(error = it.message ?: "No se pudo verificar el vínculo.")
        }
        val estudiante = vinculados.firstOrNull { it.id == estudianteId }
            ?: return ProgresoEstudianteUiState(error = "Este estudiante no está vinculado a tu cuenta.")

        val objetivos = contenidos.listarObjetivos().getOrElse {
            return ProgresoEstudianteUiState(estudiante = estudiante, error = it.message ?: "No se pudo conectar con ms-contenidos.")
        }
        val conResultados = resultados.listar(estudianteId = estudianteId)
        val idsConResultados = conResultados.getOrNull()?.map { it.oaId }?.toSet().orEmpty()
        val visibles = objetivos.filter { it.autorizado || it.id in idsConResultados }

        val progreso = visibles.map { objetivo ->
            val aprobacion = when {
                conResultados.isFailure -> null
                // Sin resultados no hace falta consultar: queda en proceso con 0 intentos.
                objetivo.id !in idsConResultados -> AprobacionDto(estudianteId, objetivo.id, 0, 0.0, false)
                else -> resultados.aprobacion(estudianteId, objetivo.id).getOrNull()
            }
            ProgresoObjetivo(objetivo, aprobacion)
        }
        val asignaturas = progreso.groupBy { it.objetivo.asignaturaId }
            .toSortedMap()
            .map { (id, lista) ->
                ProgresoAsignatura(id, Asignaturas.nombreDe(id), lista.sortedBy { it.objetivo.codigoMineduc })
            }
        val aviso = when {
            conResultados.isFailure -> "No se pudo conectar con ms-resultados. Se muestran los objetivos sin rendimiento."
            progreso.any { it.aprobacion == null } -> "Algunos objetivos no tienen rendimiento disponible por ahora."
            else -> null
        }
        return ProgresoEstudianteUiState(estudiante = estudiante, asignaturas = asignaturas, aviso = aviso)
    }
}
