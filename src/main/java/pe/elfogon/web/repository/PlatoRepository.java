package pe.elfogon.web.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.elfogon.web.model.Categoria;
import pe.elfogon.web.model.EstadoPedido;
import pe.elfogon.web.model.Plato;

import java.time.LocalDateTime;
import java.util.List;

public interface PlatoRepository extends JpaRepository<Plato, Integer> {
    List<Plato> findAllByOrderByIdAsc();
    List<Plato> findByNombreContainingIgnoreCaseOrderByIdAsc(String texto);
    List<Plato> findByCategoriaOrderByIdAsc(Categoria categoria);
    List<Plato> findByDisponibleTrueOrderByIdAsc();
    long countByDisponibleTrue();
    long countByDisponibleFalse();
}
