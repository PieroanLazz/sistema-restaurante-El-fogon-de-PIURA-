package pe.elfogon.web.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.elfogon.web.model.Categoria;

public interface CategoriaRepository extends JpaRepository<Categoria, Integer> {
    boolean existsByNombreIgnoreCase(String nombre);
    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Integer id);
}
