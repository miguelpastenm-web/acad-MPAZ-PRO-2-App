package cl.duoc.mpazpro.usuarios.repository;

import cl.duoc.mpazpro.usuarios.model.EstadoVinculo;
import cl.duoc.mpazpro.usuarios.model.Vinculo;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VinculoRepository extends JpaRepository<Vinculo, Integer> {

    List<Vinculo> findByEstado(EstadoVinculo estado);

    List<Vinculo> findByApoderadoId(Integer apoderadoId);

    List<Vinculo> findByApoderadoIdAndEstado(Integer apoderadoId, EstadoVinculo estado);

    boolean existsByApoderadoIdAndEstudianteId(Integer apoderadoId, Integer estudianteId);
}
