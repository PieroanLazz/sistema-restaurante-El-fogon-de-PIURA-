package pe.elfogon.web.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.elfogon.web.model.Comprobante;
import pe.elfogon.web.model.TipoComprobante;

import java.util.Optional;

public interface ComprobanteRepository extends JpaRepository<Comprobante, Integer> {
    Optional<Comprobante> findByPedidoId(Integer idPedido);
    Optional<Comprobante> findTopByTipoAndSerieOrderByNumeroDesc(TipoComprobante tipo, String serie);
}
