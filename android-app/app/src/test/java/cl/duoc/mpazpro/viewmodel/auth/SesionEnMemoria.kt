package cl.duoc.mpazpro.viewmodel.auth

import cl.duoc.mpazpro.data.local.preferences.SesionStore
import cl.duoc.mpazpro.domain.usuario.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Sesión en memoria que reemplaza a DataStore en las pruebas. */
class SesionEnMemoria(inicial: Usuario? = null) : SesionStore {
    private val actual = MutableStateFlow(inicial)
    override val usuario: StateFlow<Usuario?> = actual

    override suspend fun guardar(usuario: Usuario) {
        actual.value = usuario
    }

    override suspend fun cerrar() {
        actual.value = null
    }
}
