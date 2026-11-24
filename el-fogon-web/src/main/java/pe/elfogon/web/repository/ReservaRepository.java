package pe.elfogon.web.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.elfogon.web.model.EstadoReserva;
import pe.elfogon.web.model.Reserva;

import java.util.List;

public interface ReservaRepository extends JpaRepository<Reserva, Integer> {
    List<Reserva> findAllByOrderByFechaAscHoraAsc();
    List<Reserva> findByEstadoOrderByFechaAscHoraAsc(EstadoReserva estado);
    long countByEstado(EstadoReserva estado);
}
