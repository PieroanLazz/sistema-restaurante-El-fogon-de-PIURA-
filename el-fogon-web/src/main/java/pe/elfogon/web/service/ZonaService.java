package pe.elfogon.web.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.elfogon.web.model.Zona;
import pe.elfogon.web.repository.ZonaRepository;

import java.util.List;
import java.util.Optional;

@Service
public class ZonaService {

    private final ZonaRepository repo;

    public ZonaService(ZonaRepository repo) { this.repo = repo; }

    public List<Zona> listar() { return repo.findAll(); }

    public Optional<Zona> buscar(Integer id) { return repo.findById(id); }

    public boolean nombreRepetido(Zona z) {
        return z.getId() == null
                ? repo.existsByNombreIgnoreCase(z.getNombre().trim())
                : repo.existsByNombreIgnoreCaseAndIdNot(z.getNombre().trim(), z.getId());
    }

    @Transactional
    public void guardar(Zona z) {
        z.setNombre(z.getNombre().trim());
        repo.save(z);
    }

    @Transactional
    public void eliminar(Integer id) {
        repo.deleteById(id);
        repo.flush();
    }
}
