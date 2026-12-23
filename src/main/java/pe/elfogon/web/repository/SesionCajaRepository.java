package pe.elfogon.web.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.elfogon.web.model.EstadoSesionCaja;
import pe.elfogon.web.model.SesionCaja;

import java.util.List;
import java.util.Optional;

public interface SesionCajaRepository extends JpaRepository<SesionCaja, Integer> {

    @EntityGraph(attributePaths = "usuario")
    Optional<SesionCaja> findFirstByEstadoOrderByFechaAperturaDesc(EstadoSesionCaja estado);

    @EntityGraph(attributePaths = "usuario")
    List<SesionCaja> findAllByOrderByFechaAperturaDesc();
}
