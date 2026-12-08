package cl.duoc.mpazpro.usuarios.service;

import cl.duoc.mpazpro.usuarios.model.Rol;
import cl.duoc.mpazpro.usuarios.model.Usuario;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Datos y objetos comunes para las pruebas de los servicios. */
final class Fixtures {

    static final long AHORA = 1_765_000_000_000L;
    static final Clock RELOJ = Clock.fixed(Instant.ofEpochMilli(AHORA), ZoneOffset.UTC);
    /** Costo bajo para que las pruebas sean rápidas; en producción se usa el valor por defecto. */
    static final PasswordEncoder ENCODER = new BCryptPasswordEncoder(4);

    private Fixtures() {
    }

    static Usuario usuario(int id, Rol rol, String correo, String password) {
        Usuario usuario = Usuario.crear(rol);
        usuario.setId(id);
        usuario.setNombre("Nombre" + id);
        usuario.setApellido("Apellido" + id);
        usuario.setCorreo(correo);
        usuario.setPasswordHash(ENCODER.encode(password));
        usuario.setActivo(true);
        usuario.setFechaCreacion(AHORA);
        return usuario;
    }
}
