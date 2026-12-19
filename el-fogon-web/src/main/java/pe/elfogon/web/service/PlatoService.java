package pe.elfogon.web.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.elfogon.web.exception.ReglaNegocioException;
import pe.elfogon.web.model.Categoria;
import pe.elfogon.web.model.Plato;
import pe.elfogon.web.repository.CategoriaRepository;
import pe.elfogon.web.repository.PlatoRepository;

import java.util.List;
import java.util.Optional;

@Service
public class PlatoService {

    private final PlatoRepository repo;
    private final CategoriaRepository categorias;

    public PlatoService(PlatoRepository repo, CategoriaRepository categorias) {
        this.repo = repo;
        this.categorias = categorias;
    }

    public List<Plato> listar(String texto) {
        if (texto == null || texto.isBlank()) return repo.findAllByOrderByIdAsc();
        return repo.findByNombreContainingIgnoreCaseOrderByIdAsc(texto.trim());
    }

    public List<Plato> listarDisponibles() { return repo.findByDisponibleTrueOrderByIdAsc(); }

    public List<Plato> listarPorCategoria(Categoria categoria) {
        return repo.findByCategoriaOrderByIdAsc(categoria);
    }

    public Optional<Plato> buscar(Integer id) { return repo.findById(id); }

    /** Reemplaza la categoría "solo con id" que llega del formulario por la entidad real. */
    @Transactional
    public void guardar(Plato p) {
        if (p.getCategoria() == null || p.getCategoria().getId() == null) {
            throw new ReglaNegocioException("Selecciona una categoría para el plato.");
        }
        Categoria cat = categorias.findById(p.getCategoria().getId())
                .orElseThrow(() -> new ReglaNegocioException("La categoría seleccionada no existe."));
        p.setCategoria(cat);
        p.setNombre(p.getNombre().trim());
        if (p.getDescripcion() != null && p.getDescripcion().isBlank()) p.setDescripcion(null);
        repo.save(p);
    }

    /** Cambia rápida de disponibilidad (cocina / administrador). */
    @Transactional
    public boolean alternarDisponibilidad(Integer id) {
        Plato p = repo.findById(id).orElseThrow(() -> new ReglaNegocioException("El plato no existe."));
        p.setDisponible(!p.isDisponible());
        repo.save(p);
        return p.isDisponible();
    }

    /** Falla con DataIntegrityViolationException si el plato ya figura en un pedido. */
    @Transactional
    public void eliminar(Integer id) {
        repo.deleteById(id);
        repo.flush();
    }
}
