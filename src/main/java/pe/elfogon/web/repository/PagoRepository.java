package pe.elfogon.web.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.elfogon.web.model.Pago;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PagoRepository extends JpaRepository<Pago, Integer> {

    Optional<Pago> findByPedidoId(Integer idPedido);

    @EntityGraph(attributePaths = {"pedido", "pedido.cliente", "pedido.mesa", "pedido.mesa.zona", "usuario", "sesionCaja"})
    List<Pago> findBySesionCajaIdOrderByFechaDesc(Integer idSesionCaja);

    @EntityGraph(attributePaths = {"pedido", "pedido.cliente", "usuario"})
    @Query("SELECT p FROM Pago p WHERE p.fecha >= :desde AND p.fecha < :hasta ORDER BY p.fecha DESC")
    List<Pago> listarPorRango(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);
}
