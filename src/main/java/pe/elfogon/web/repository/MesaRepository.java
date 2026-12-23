package pe.elfogon.web.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.elfogon.web.model.Mesa;

import java.util.List;

public interface MesaRepository extends JpaRepository<Mesa, Integer> {

    @Query("SELECT m FROM Mesa m JOIN FETCH m.zona z ORDER BY z.id, m.numero")
    List<Mesa> listarConZona();

    @Query("SELECT m FROM Mesa m JOIN FETCH m.zona z WHERE z.id = :idZona ORDER BY m.numero")
    List<Mesa> listarPorZona(@Param("idZona") Integer idZona);

    List<Mesa> findByZonaIdAndActivoTrueOrderByNumeroAsc(Integer idZona);

    boolean existsByZonaIdAndNumero(Integer idZona, Integer numero);
    boolean existsByZonaIdAndNumeroAndIdNot(Integer idZona, Integer numero, Integer id);
    boolean existsByZonaId(Integer idZona);
    long countByActivoTrue();
}
