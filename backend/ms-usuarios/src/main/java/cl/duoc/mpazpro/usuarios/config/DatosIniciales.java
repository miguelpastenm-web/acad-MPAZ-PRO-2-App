package cl.duoc.mpazpro.usuarios.config;

import cl.duoc.mpazpro.usuarios.model.Rol;
import cl.duoc.mpazpro.usuarios.service.UsuarioService;
import cl.duoc.mpazpro.usuarios.service.VinculoService;
import cl.duoc.mpazpro.usuarios.dto.UsuarioRequest;
import cl.duoc.mpazpro.usuarios.dto.UsuarioResponse;
import cl.duoc.mpazpro.usuarios.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Carga un usuario de prueba por rol cuando la base está vacía. El estudiante se crea
 * primero para que tenga id 1, el mismo que la app usaba como estudiante de ejemplo.
 */
@Component
public class DatosIniciales implements CommandLineRunner {

    static final String PASSWORD_PRUEBA = "Mpaz2026";
    private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);

    private final UsuarioRepository repository;
    private final UsuarioService usuarioService;
    private final VinculoService vinculoService;

    public DatosIniciales(UsuarioRepository repository, UsuarioService usuarioService,
                          VinculoService vinculoService) {
        this.repository = repository;
        this.usuarioService = usuarioService;
        this.vinculoService = vinculoService;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        UsuarioResponse estudiante = crear("Martina", "Rojas", "estudiante@mpaz.cl", Rol.ESTUDIANTE);
        crear("Carolina", "Muñoz", "docente@mpaz.cl", Rol.DOCENTE);
        crear("Patricia", "Soto", "utp@mpaz.cl", Rol.UTP);
        UsuarioResponse apoderado = crear("Jorge", "Rojas", "apoderado@mpaz.cl", Rol.APODERADO);
        vinculoService.vincularDirecto(apoderado.id(), estudiante.id());
        log.info("Usuarios de prueba creados (contraseña {}): utp, docente, estudiante y apoderado @mpaz.cl",
                PASSWORD_PRUEBA);
    }

    private UsuarioResponse crear(String nombre, String apellido, String correo, Rol rol) {
        return usuarioService.crear(new UsuarioRequest(nombre, apellido, correo, PASSWORD_PRUEBA, rol));
    }
}
