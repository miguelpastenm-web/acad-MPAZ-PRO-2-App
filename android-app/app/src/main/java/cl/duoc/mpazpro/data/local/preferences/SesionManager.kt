package cl.duoc.mpazpro.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cl.duoc.mpazpro.data.remote.SesionActual
import cl.duoc.mpazpro.domain.usuario.Rol
import cl.duoc.mpazpro.domain.usuario.Usuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

/** Sesión del usuario en el dispositivo. Los ViewModels dependen de esta interfaz. */
interface SesionStore {
    /** Usuario con sesión abierta, o null si hay que iniciar sesión. */
    val usuario: Flow<Usuario?>
    suspend fun guardar(usuario: Usuario)
    suspend fun cerrar()
}

private val Context.sesionDataStore: DataStore<Preferences> by preferencesDataStore(name = "sesion_usuario")

/**
 * Guarda la sesión con DataStore para no pedir el login cada vez que se abre la app.
 * ms-usuarios no entrega token (límite del MVP), por eso se guardan los datos del usuario
 * y el rol; los permisos se obtienen de la subclase de [Usuario].
 */
class SesionManager(context: Context) : SesionStore {

    private val dataStore = context.applicationContext.sesionDataStore

    override val usuario: Flow<Usuario?> = dataStore.data.map { prefs ->
        val id = prefs[ID] ?: return@map null
        val rol = Rol.desde(prefs[ROL]) ?: return@map null
        Usuario.crear(rol, id, prefs[NOMBRE].orEmpty(), prefs[APELLIDO].orEmpty(), prefs[CORREO].orEmpty())
    }.onEach { SesionActual.actualizar(it) }

    override suspend fun guardar(usuario: Usuario) {
        dataStore.edit { prefs ->
            prefs[ID] = usuario.id
            prefs[ROL] = usuario.rol.name
            prefs[NOMBRE] = usuario.nombre
            prefs[APELLIDO] = usuario.apellido
            prefs[CORREO] = usuario.correo
        }
        SesionActual.actualizar(usuario)
    }

    override suspend fun cerrar() {
        dataStore.edit { it.clear() }
        SesionActual.actualizar(null)
    }

    private companion object {
        val ID = intPreferencesKey("id")
        val ROL = stringPreferencesKey("rol")
        val NOMBRE = stringPreferencesKey("nombre")
        val APELLIDO = stringPreferencesKey("apellido")
        val CORREO = stringPreferencesKey("correo")
    }
}
