package cl.duoc.mpazpro.usuarios.repository;

import cl.duoc.mpazpro.usuarios.model.CodigoRecuperacion;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CodigoRecuperacionRepository extends JpaRepository<CodigoRecuperacion, Integer> {

    Optional<CodigoRecuperacion> findFirstByUsuarioIdAndCodigoOrderByIdDesc(Integer usuarioId, String codigo);
}
