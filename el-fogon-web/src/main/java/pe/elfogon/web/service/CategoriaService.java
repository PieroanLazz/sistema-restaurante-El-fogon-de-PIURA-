package pe.elfogon.web.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.elfogon.web.model.Categoria;
import pe.elfogon.web.repository.CategoriaRepository;

import java.util.List;
import java.util.Optional;

@Service
public class CategoriaService {

    private final CategoriaRepository repo;

    public CategoriaService(CategoriaRepository repo) { this.repo = repo; }

    public List<Categoria> listar() { return repo.findAll(); }

    public Optional<Categoria> buscar(Integer id) { return repo.findById(id); }

    public boolean nombreRepetido(Categoria c) {
        return c.getId() == null
                ? repo.existsByNombreIgnoreCase(c.getNombre().trim())
                : repo.existsByNombreIgnoreCaseAndIdNot(c.getNombre().trim(), c.getId());
    }

    @Transactional
    public void guardar(Categoria c) {
        c.setNombre(c.getNombre().trim());
        repo.save(c);
    }

    /** Falla con DataIntegrityViolationException si hay platos de esta categoría. */
    @Transactional
    public void eliminar(Integer id) {
        repo.deleteById(id);
        repo.flush();
    }
}
