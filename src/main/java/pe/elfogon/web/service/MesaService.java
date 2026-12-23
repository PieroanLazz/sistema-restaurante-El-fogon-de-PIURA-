package pe.elfogon.web.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.elfogon.web.exception.ReglaNegocioException;
import pe.elfogon.web.model.Mesa;
import pe.elfogon.web.model.Zona;
import pe.elfogon.web.repository.MesaRepository;
import pe.elfogon.web.repository.PedidoRepository;
import pe.elfogon.web.repository.ZonaRepository;

import java.util.List;
import java.util.Optional;

@Service
public class MesaService {

    private final MesaRepository repo;
    private final ZonaRepository zonas;
    private final PedidoRepository pedidos;

    public MesaService(MesaRepository repo, ZonaRepository zonas, PedidoRepository pedidos) {
        this.repo = repo;
        this.zonas = zonas;
        this.pedidos = pedidos;
    }

    public List<Mesa> listar() { return repo.listarConZona(); }

    public List<Mesa> listarActivas() {
        return repo.listarConZona().stream().filter(Mesa::isActivo).toList();
    }

    public List<Mesa> listarPorZona(Integer idZona) { return repo.listarPorZona(idZona); }

    public Optional<Mesa> buscar(Integer id) { return repo.findById(id); }

    public boolean numeroRepetido(Mesa m) {
        if (m.getZona() == null || m.getZona().getId() == null || m.getNumero() == null) return false;
        return m.getId() == null
                ? repo.existsByZonaIdAndNumero(m.getZona().getId(), m.getNumero())
                : repo.existsByZonaIdAndNumeroAndIdNot(m.getZona().getId(), m.getNumero(), m.getId());
    }

    @Transactional
    public Mesa guardar(Mesa m) {
        if (m.getZona() == null || m.getZona().getId() == null) {
            throw new ReglaNegocioException("Selecciona la zona de la mesa.");
        }
        Zona zona = zonas.findById(m.getZona().getId())
                .orElseThrow(() -> new ReglaNegocioException("La zona seleccionada no existe."));
        if (numeroRepetido(m)) {
            throw new ReglaNegocioException("Ya existe una mesa con ese número en la zona " + zona.getNombre() + ".");
        }
        m.setZona(zona);
        return repo.save(m);
    }

    /**
     * Si la mesa ya aparece en pedidos históricos se desactiva (no se borra)
     * para conservar el historial; si nunca se usó, se elimina.
     * @return true si se eliminó definitivamente.
     */
    @Transactional
    public boolean eliminar(Integer id) {
        if (pedidos.countByMesaId(id) > 0) {
            Mesa m = repo.findById(id).orElseThrow(() -> new ReglaNegocioException("La mesa no existe."));
            m.setActivo(false);
            repo.save(m);
            return false;
        }
        repo.deleteById(id);
        repo.flush();
        return true;
    }
}
