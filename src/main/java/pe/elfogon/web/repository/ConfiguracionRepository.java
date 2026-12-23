package pe.elfogon.web.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.elfogon.web.model.Configuracion;

public interface ConfiguracionRepository extends JpaRepository<Configuracion, Integer> {
}
