package pe.elfogon.web.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.elfogon.web.model.EstadoPedido;
import pe.elfogon.web.model.DetallePedido;
import pe.elfogon.web.model.DetallePedidoId;

import java.time.LocalDateTime;
import java.util.List;

public interface DetallePedidoRepository extends JpaRepository<DetallePedido, DetallePedidoId> {

    /**
     * Platos más vendidos en un rango (solo pedidos pagados y no cancelados).
     * Cada fila: [0] nombre del plato, [1] unidades vendidas, [2] importe vendido.
     */
    @Query("SELECT d.plato.nombre, SUM(d.cantidad), SUM(d.cantidad * d.precioUnitario) "
            + "FROM DetallePedido d JOIN d.pedido p "
            + "WHERE p.fecha >= :desde AND p.fecha < :hasta AND p.pagado = true AND p.estado <> :cancelado "
            + "GROUP BY d.plato.id, d.plato.nombre "
            + "ORDER BY SUM(d.cantidad * d.precioUnitario) DESC")
    List<Object[]> topPlatos(@Param("desde") LocalDateTime desde,
                             @Param("hasta") LocalDateTime hasta,
                             @Param("cancelado") EstadoPedido cancelado);
}
