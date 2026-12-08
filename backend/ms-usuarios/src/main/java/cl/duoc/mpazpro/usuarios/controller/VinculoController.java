package cl.duoc.mpazpro.usuarios.controller;

import cl.duoc.mpazpro.usuarios.dto.UsuarioResponse;
import cl.duoc.mpazpro.usuarios.dto.VinculoRequest;
import cl.duoc.mpazpro.usuarios.dto.VinculoResponse;
import cl.duoc.mpazpro.usuarios.model.EstadoVinculo;
import cl.duoc.mpazpro.usuarios.service.VinculoService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class VinculoController {

    private final VinculoService service;

    public VinculoController(VinculoService service) {
        this.service = service;
    }

    /** Bandeja de la UTP. Ejemplo: /api/vinculos?estado=PENDIENTE */
    @GetMapping("/api/vinculos")
    public List<VinculoResponse> listar(@RequestParam(required = false) EstadoVinculo estado) {
        return service.listar(estado);
    }

    @PutMapping("/api/vinculos/{id}/aprobar")
    public VinculoResponse aprobar(@PathVariable Integer id) {
        return service.aprobar(id);
    }

    @PutMapping("/api/vinculos/{id}/rechazar")
    public VinculoResponse rechazar(@PathVariable Integer id) {
        return service.rechazar(id);
    }

    @DeleteMapping("/api/vinculos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Integer id) {
        service.eliminar(id);
    }

    /** Solicitudes del apoderado con su estado. */
    @GetMapping("/api/usuarios/{apoderadoId}/vinculos")
    public List<VinculoResponse> vinculosDeApoderado(@PathVariable Integer apoderadoId) {
        return service.listarDeApoderado(apoderadoId);
    }

    /** El apoderado solicita un vínculo nuevo con el correo del estudiante. */
    @PostMapping("/api/usuarios/{apoderadoId}/vinculos")
    @ResponseStatus(HttpStatus.CREATED)
    public VinculoResponse solicitar(@PathVariable Integer apoderadoId, @Valid @RequestBody VinculoRequest request) {
        return service.solicitar(apoderadoId, request.correoEstudiante());
    }

    /** Estudiantes con vínculo aprobado: los únicos cuyo progreso puede ver el apoderado. */
    @GetMapping("/api/usuarios/{apoderadoId}/estudiantes")
    public List<UsuarioResponse> estudiantes(@PathVariable Integer apoderadoId) {
        return service.estudiantesAprobados(apoderadoId);
    }

    /** La UTP vincula directamente (queda aprobado). */
    @PostMapping("/api/usuarios/{apoderadoId}/estudiantes/{estudianteId}")
    @ResponseStatus(HttpStatus.CREATED)
    public VinculoResponse vincular(@PathVariable Integer apoderadoId, @PathVariable Integer estudianteId) {
        return service.vincularDirecto(apoderadoId, estudianteId);
    }
}
