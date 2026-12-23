package pe.elfogon.web.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.elfogon.web.model.EstadoReserva;
import pe.elfogon.web.model.Reserva;
import pe.elfogon.web.model.Zona;
import pe.elfogon.web.repository.ClienteRepository;
import pe.elfogon.web.repository.ReservaRepository;
import pe.elfogon.web.repository.ZonaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class ReservaService {

    private final ReservaRepository repo;
    private final ClienteRepository clientes;
    private final ZonaRepository zonas;

    public ReservaService(ReservaRepository repo, ClienteRepository clientes, ZonaRepository zonas) {
        this.repo = repo;
        this.clientes = clientes;
        this.zonas = zonas;
    }

    public List<Reserva> listar(EstadoReserva estado) {
        return estado == null ? repo.findAllByOrderByFechaAscHoraAsc()
                              : repo.findByEstadoOrderByFechaAscHoraAsc(estado);
    }

    /** Reservas de hoy en adelante que no están canceladas (panel y dashboard). */
    public List<Reserva> proximas() {
        return repo.findByFechaGreaterThanEqualAndEstadoNotOrderByFechaAscHoraAsc(
                LocalDate.now(), EstadoReserva.CANCELADA);
    }

    public long contarProximas() {
        return repo.countByFechaGreaterThanEqualAndEstadoNot(LocalDate.now(), EstadoReserva.CANCELADA);
    }

    public long contarPorEstado(EstadoReserva estado) { return repo.countByEstado(estado); }

    public Optional<Reserva> buscar(Integer id) { return repo.findById(id); }

    /** Regla de negocio: el grupo no puede superar la capacidad de la zona. */
    public boolean excedeCapacidad(Reserva r) {
        if (r.getZona() == null || r.getZona().getId() == null || r.getNumPersonas() == null) return false;
        return zonas.findById(r.getZona().getId())
                .map(z -> r.getNumPersonas() > z.getCapacidad())
                .orElse(false);
    }

    public Integer capacidadDe(Integer idZona) {
        return zonas.findById(idZona).map(Zona::getCapacidad).orElse(null);
    }

    @Transactional
    public void guardar(Reserva r) {
        r.setCliente(clientes.findById(r.getCliente().getId())
                .orElseThrow(() -> new IllegalArgumentException("El cliente seleccionado no existe")));
        r.setZona(zonas.findById(r.getZona().getId())
                .orElseThrow(() -> new IllegalArgumentException("La zona seleccionada no existe")));
        if (r.getNota() != null && r.getNota().isBlank()) r.setNota(null);
        if (r.getEstado() == null) r.setEstado(EstadoReserva.PENDIENTE);
        repo.save(r);
    }

    @Transactional
    public void eliminar(Integer id) {
        repo.deleteById(id);
        repo.flush();
    }
}
