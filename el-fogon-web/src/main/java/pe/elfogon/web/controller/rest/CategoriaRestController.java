package pe.elfogon.web.controller.rest;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pe.elfogon.web.model.Categoria;
import pe.elfogon.web.service.CategoriaService;

import java.net.URI;
import java.util.List;

/**
 * Controlador REST para operaciones CRUD de Categorías.
 */
@RestController
@RequestMapping("/api/categorias")
public class CategoriaRestController {

    private final CategoriaService categorias;

    public CategoriaRestController(CategoriaService categorias) {
        this.categorias = categorias;
    }

    @GetMapping
    public List<Categoria> listar() {
        return categorias.listar();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Categoria> buscar(@PathVariable Integer id) {
        return categorias.buscar(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<?> crear(@Valid @RequestBody Categoria categoria) {
        if (categorias.nombreRepetido(categoria)) {
            return ResponseEntity.badRequest().body("Ya existe una categoría con ese nombre");
        }
        categoria.setId(null);
        categorias.guardar(categoria);
        return ResponseEntity.created(URI.create("/api/categorias/" + categoria.getId())).body(categoria);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Integer id, @Valid @RequestBody Categoria categoria) {
        if (categorias.buscar(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        categoria.setId(id);
        if (categorias.nombreRepetido(categoria)) {
            return ResponseEntity.badRequest().body("Ya existe una categoría con ese nombre");
        }
        categorias.guardar(categoria);
        return ResponseEntity.ok(categoria);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Integer id) {
        if (categorias.buscar(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        try {
            categorias.eliminar(id);
            return ResponseEntity.noContent().build();
        } catch (DataIntegrityViolationException ex) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("No se puede eliminar: la categoría tiene platos asociados.");
        }
    }
}

