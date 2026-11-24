package pe.elfogon.web.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.elfogon.web.model.EstadoPedido;
import pe.elfogon.web.model.Pedido;

import java.util.List;

public interface PedidoRepository extends JpaRepository<Pedido, Integer> {

    List<Pedido> findAllByOrderByFechaDesc();

    List<Pedido> findByEstadoOrderByFechaDesc(EstadoPedido estado);

    List<Pedido> findByModalidadOrderByFechaDesc(pe.elfogon.web.model.Modalidad modalidad);

    long countByEstado(EstadoPedido estado);

    /** Pedidos filtrados por mes y año. */
    @Query("SELECT p FROM Pedido p WHERE YEAR(p.fecha) = :anio AND MONTH(p.fecha) = :mes ORDER BY p.fecha DESC")
    List<Pedido> findByMesYAnio(@Param("anio") int anio, @Param("mes") int mes);

    /** Años distintos con pedidos, para el combo de filtro. */
    @Query("SELECT DISTINCT YEAR(p.fecha) FROM Pedido p ORDER BY YEAR(p.fecha) DESC")
    List<Integer> findAniosConPedidos();
}

