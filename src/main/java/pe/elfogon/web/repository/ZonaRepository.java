package pe.elfogon.web.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.elfogon.web.model.Zona;

public interface ZonaRepository extends JpaRepository<Zona, Integer> {
    boolean existsByNombreIgnoreCase(String nombre);
    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Integer id);
}
