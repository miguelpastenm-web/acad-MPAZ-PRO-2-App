package cl.duoc.mpazpro.domain.usuario

import org.junit.Assert.assertEquals
import org.junit.Test

class VinculoTest {

    @Test
    fun elEstadoSeLeeDelTextoDelServidor() {
        assertEquals(EstadoVinculo.APROBADO, EstadoVinculo.desde("APROBADO"))
        assertEquals(EstadoVinculo.RECHAZADO, EstadoVinculo.desde(" rechazado "))
        assertEquals(EstadoVinculo.PENDIENTE, EstadoVinculo.desde("PENDIENTE"))
    }

    @Test
    fun unEstadoDesconocidoSeTrataComoPendiente() {
        assertEquals(EstadoVinculo.PENDIENTE, EstadoVinculo.desde("OTRO"))
        assertEquals(EstadoVinculo.PENDIENTE, EstadoVinculo.desde(null))
        assertEquals("Pendiente de la UTP", EstadoVinculo.PENDIENTE.etiqueta)
    }
}
