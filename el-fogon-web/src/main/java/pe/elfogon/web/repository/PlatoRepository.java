package pe.elfogon.web.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.elfogon.web.model.Categoria;
import pe.elfogon.web.model.Plato;

import java.util.List;

public interface PlatoRepository extends JpaRepository<Plato, Integer> {
    List<Plato> findAllByOrderByIdAsc();
    List<Plato> findByNombreContainingIgnoreCaseOrderByIdAsc(String texto);
    List<Plato> findByCategoriaOrderByIdAsc(Categoria categoria);
    long countByDisponibleTrue();
}
