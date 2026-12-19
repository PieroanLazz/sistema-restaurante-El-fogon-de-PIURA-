package pe.elfogon.web.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.elfogon.web.model.EstadoPedido;
import pe.elfogon.web.model.Modalidad;
import pe.elfogon.web.model.Pedido;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PedidoRepository extends JpaRepository<Pedido, Integer> {

    @EntityGraph(attributePaths = {"cliente", "mesa", "mesa.zona", "cupon", "detalles", "detalles.plato"})
    List<Pedido> findAllByOrderByFechaDesc();

    @EntityGraph(attributePaths = {"cliente", "mesa", "mesa.zona", "cupon", "detalles", "detalles.plato"})
    List<Pedido> findByEstadoOrderByFechaDesc(EstadoPedido estado);

    @EntityGraph(attributePaths = {"cliente", "mesa", "mesa.zona", "cupon", "detalles", "detalles.plato"})
    List<Pedido> findByEstadoInOrderByFechaAsc(Collection<EstadoPedido> estados);

    @EntityGraph(attributePaths = {"cliente", "mesa", "mesa.zona", "cupon", "detalles", "detalles.plato"})
    List<Pedido> findByEstadoOrderByFechaAsc(EstadoPedido estado);

    @EntityGraph(attributePaths = {"cliente", "mesa", "mesa.zona", "cupon", "detalles", "detalles.plato"})
    List<Pedido> findByModalidadOrderByFechaDesc(Modalidad modalidad);

    @EntityGraph(attributePaths = {"cliente", "mesa", "mesa.zona", "cupon", "detalles", "detalles.plato"})
    Optional<Pedido> findByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCase(String codigo);

    @EntityGraph(attributePaths = {"cliente", "mesa", "mesa.zona", "cupon", "detalles", "detalles.plato"})
    List<Pedido> findTop5ByOrderByFechaDesc();

    @EntityGraph(attributePaths = {"cliente", "mesa", "mesa.zona", "cupon", "detalles", "detalles.plato"})
    List<Pedido> findByFechaBetweenOrderByFechaDesc(LocalDateTime desde, LocalDateTime hasta);

    @EntityGraph(attributePaths = {"cliente", "mesa", "mesa.zona", "cupon", "detalles", "detalles.plato"})
    List<Pedido> findByFechaGreaterThanEqualAndFechaLessThanOrderByFechaDesc(LocalDateTime desde, LocalDateTime hasta);

    @EntityGraph(attributePaths = {"cliente", "mesa", "mesa.zona", "cupon", "detalles", "detalles.plato"})
    List<Pedido> findByMesaIdAndEstadoInOrderByFechaDesc(Integer mesaId, Collection<EstadoPedido> estados);

    long countByEstado(EstadoPedido estado);
    long countByEstadoIn(Collection<EstadoPedido> estados);
    long countByMesaId(Integer mesaId);
}
