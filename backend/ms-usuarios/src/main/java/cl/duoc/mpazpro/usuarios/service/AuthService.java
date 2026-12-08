package cl.duoc.mpazpro.usuarios.service;

import cl.duoc.mpazpro.usuarios.dto.LoginRequest;
import cl.duoc.mpazpro.usuarios.dto.RecuperarResponse;
import cl.duoc.mpazpro.usuarios.dto.RegistroRequest;
import cl.duoc.mpazpro.usuarios.dto.RestablecerRequest;
import cl.duoc.mpazpro.usuarios.dto.UsuarioResponse;
import cl.duoc.mpazpro.usuarios.exception.CredencialesInvalidasException;
import cl.duoc.mpazpro.usuarios.exception.RecursoNoEncontradoException;
import cl.duoc.mpazpro.usuarios.exception.ReglaNegocioException;
import cl.duoc.mpazpro.usuarios.model.CodigoRecuperacion;
import cl.duoc.mpazpro.usuarios.model.Rol;
import cl.duoc.mpazpro.usuarios.model.Usuario;
import cl.duoc.mpazpro.usuarios.repository.CodigoRecuperacionRepository;
import cl.duoc.mpazpro.usuarios.repository.UsuarioRepository;
import java.security.SecureRandom;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registro, inicio de sesión y recuperación de contraseña. */
@Service
public class AuthService {

    static final String CREDENCIALES_INVALIDAS = "Correo o contraseña incorrectos";

    private final UsuarioRepository usuarios;
    private final CodigoRecuperacionRepository codigos;
    private final UsuarioService usuarioService;
    private final VinculoService vinculoService;
    private final PasswordEncoder encoder;
    private final Clock clock;
    private final int minutosVigencia;
    private final SecureRandom random = new SecureRandom();

    public AuthService(UsuarioRepository usuarios, CodigoRecuperacionRepository codigos,
                       UsuarioService usuarioService, VinculoService vinculoService,
                       PasswordEncoder encoder, Clock clock,
                       @Value("${usuarios.recuperacion.minutos:10}") int minutosVigencia) {
        this.usuarios = usuarios;
        this.codigos = codigos;
        this.usuarioService = usuarioService;
        this.vinculoService = vinculoService;
        this.encoder = encoder;
        this.clock = clock;
        this.minutosVigencia = minutosVigencia;
    }

    /**
     * Registro público, solo para apoderados. La cuenta queda inactiva y se crea una solicitud
     * de vínculo PENDIENTE con el estudiante; al aprobarla, la UTP activa la cuenta.
     */
    @Transactional
    public UsuarioResponse registrar(RegistroRequest request) {
        if (!request.rol().permiteRegistroPublico()) {
            throw new ReglaNegocioException("El registro es solo para apoderados. Las demás cuentas las crea la UTP");
        }
        if (request.rol() == Rol.APODERADO && esVacio(request.correoEstudiante())) {
            throw new ReglaNegocioException("Indica el correo del estudiante que quieres vincular");
        }
        Usuario creado = usuarioService.guardarNuevo(request.nombre(), request.apellido(),
                request.correo(), request.password(), request.rol());
        creado.setActivo(false);
        usuarios.save(creado);
        vinculoService.solicitar(creado.getId(), request.correoEstudiante());
        return UsuarioResponse.desde(creado);
    }

    public UsuarioResponse login(LoginRequest request) {
        Usuario usuario = usuarios.findByCorreo(UsuarioService.normalizar(request.correo()))
                .orElseThrow(() -> new CredencialesInvalidasException(CREDENCIALES_INVALIDAS));
        if (!encoder.matches(request.password(), usuario.getPasswordHash())) {
            throw new CredencialesInvalidasException(CREDENCIALES_INVALIDAS);
        }
        if (!usuario.isActivo() && vinculoService.tieneSolicitudPendiente(usuario.getId())) {
            throw new CredencialesInvalidasException("Tu cuenta está pendiente de validación por la UTP");
        }
        if (!usuario.isActivo()) {
            throw new CredencialesInvalidasException("La cuenta está desactivada. Contacta a la UTP");
        }
        return UsuarioResponse.desde(usuario);
    }

    /** Genera un código de 6 dígitos que vence en unos minutos. */
    @Transactional
    public RecuperarResponse recuperar(String correo) {
        Usuario usuario = usuarios.findByCorreo(UsuarioService.normalizar(correo))
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe una cuenta con ese correo"));
        CodigoRecuperacion codigo = new CodigoRecuperacion();
        codigo.setUsuarioId(usuario.getId());
        codigo.setCodigo(String.format("%06d", random.nextInt(1_000_000)));
        codigo.setExpiraEn(clock.millis() + minutosVigencia * 60_000L);
        codigos.save(codigo);
        return new RecuperarResponse("Código generado. En la app se muestra como simulación del correo",
                codigo.getCodigo(), minutosVigencia);
    }

    /** Cambia la contraseña si el código existe, no se usó y no venció. */
    @Transactional
    public void restablecer(RestablecerRequest request) {
        Usuario usuario = usuarios.findByCorreo(UsuarioService.normalizar(request.correo()))
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe una cuenta con ese correo"));
        CodigoRecuperacion codigo = codigos
                .findFirstByUsuarioIdAndCodigoOrderByIdDesc(usuario.getId(), request.codigo())
                .filter(c -> c.estaVigente(clock.millis()))
                .orElseThrow(() -> new ReglaNegocioException("El código no es válido o ya venció"));
        codigo.setUsado(true);
        codigos.save(codigo);
        usuario.setPasswordHash(encoder.encode(request.passwordNueva()));
        usuarios.save(usuario);
    }

    private static boolean esVacio(String texto) {
        return texto == null || texto.isBlank();
    }
}
