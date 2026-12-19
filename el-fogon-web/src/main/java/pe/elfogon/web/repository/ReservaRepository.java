package pe.elfogon.web.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.elfogon.web.model.EstadoReserva;
import pe.elfogon.web.model.Reserva;

import java.time.LocalDate;
import java.util.List;

public interface ReservaRepository extends JpaRepository<Reserva, Integer> {

    @EntityGraph(attributePaths = {"cliente", "zona"})
    List<Reserva> findAllByOrderByFechaAscHoraAsc();

    @EntityGraph(attributePaths = {"cliente", "zona"})
    List<Reserva> findByEstadoOrderByFechaAscHoraAsc(EstadoReserva estado);

    @EntityGraph(attributePaths = {"cliente", "zona"})
    List<Reserva> findByFechaGreaterThanEqualAndEstadoNotOrderByFechaAscHoraAsc(LocalDate fecha, EstadoReserva estado);

    long countByEstado(EstadoReserva estado);

    long countByFechaGreaterThanEqualAndEstadoNot(LocalDate fecha, EstadoReserva estado);
}
