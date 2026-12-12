package cl.duoc.mpazpro.usuarios.seguridad;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cl.duoc.mpazpro.usuarios.model.Rol;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class IdentidadTest {

    @Test
    void leeElIdYElRolSinImportarMayusculas() {
        Identidad identidad = Identidad.desde(" 7 ", "apoderado");

        assertEquals(7, identidad.usuarioId());
        assertEquals(Rol.APODERADO, identidad.rol());
    }

    @ParameterizedTest
    @CsvSource(value = {"NULL,UTP", "3,NULL", "' ',UTP", "3,' '", "abc,UTP", "0,UTP", "-2,UTP"}, nullValues = "NULL")
    void sinCabecerasValidasRespondeQueFaltaIdentificarAlUsuario(String id, String rol) {
        NoIdentificadoException ex = assertThrows(NoIdentificadoException.class, () -> Identidad.desde(id, rol));

        assertEquals("Falta identificar al usuario", ex.getMessage());
    }

    @Test
    void unRolDesconocidoNoSeAcepta() {
        NoIdentificadoException ex = assertThrows(NoIdentificadoException.class, () -> Identidad.desde("3", "DIRECTOR"));

        assertEquals("El rol DIRECTOR no existe", ex.getMessage());
    }

    @Test
    void exigirDejaPasarSoloALosRolesIndicados() {
        Identidad docente = new Identidad(2, Rol.DOCENTE);

        assertTrue(docente.esAlguno(Rol.UTP, Rol.DOCENTE));
        assertFalse(docente.esAlguno(Rol.UTP));
        assertDoesNotThrow(() -> docente.exigir("no", Rol.DOCENTE));
        AccesoDenegadoException ex = assertThrows(AccesoDenegadoException.class, () -> docente.exigir("Solo UTP", Rol.UTP));
        assertEquals("Solo UTP", ex.getMessage());
    }
}
