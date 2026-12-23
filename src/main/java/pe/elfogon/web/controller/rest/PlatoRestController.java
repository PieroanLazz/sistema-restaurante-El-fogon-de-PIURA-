package pe.elfogon.web.controller.rest;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pe.elfogon.web.exception.ReglaNegocioException;
import pe.elfogon.web.model.Plato;
import pe.elfogon.web.service.PlatoService;

import java.net.URI;
import java.util.List;

/**
 * Controlador REST para operaciones CRUD de Platos.
 * Cumple con el logro de la Unidad 3 (Semana 10):
 * "Construcción de proyectos web y REST con Spring para realizar operaciones CRUD a una base de datos MySQL".
 */
@RestController
@RequestMapping("/api/platos")
public class PlatoRestController {

    private final PlatoService platos;

    public PlatoRestController(PlatoService platos) {
        this.platos = platos;
    }

    /** GET /api/platos o /api/platos?q=texto */
    @GetMapping
    public List<Plato> listar(@RequestParam(required = false) String q) {
        return platos.listar(q);
    }

    /** GET /api/platos/{id} */
    @GetMapping("/{id}")
    public ResponseEntity<Plato> buscar(@PathVariable Integer id) {
        return platos.buscar(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /** POST /api/platos */
    @PostMapping
    public ResponseEntity<?> crear(@Valid @RequestBody Plato plato) {
        if (plato.getCategoria() == null || plato.getCategoria().getId() == null) {
            return ResponseEntity.badRequest().body("Debe especificar la categoría del plato con su ID");
        }
        plato.setId(null);
        try {
            platos.guardar(plato);
        } catch (ReglaNegocioException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
        return ResponseEntity.created(URI.create("/api/platos/" + plato.getId())).body(plato);
    }

    /** PUT /api/platos/{id} */
    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Integer id, @Valid @RequestBody Plato plato) {
        if (platos.buscar(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        if (plato.getCategoria() == null || plato.getCategoria().getId() == null) {
            return ResponseEntity.badRequest().body("Debe especificar la categoría del plato con su ID");
        }
        plato.setId(id);
        try {
            platos.guardar(plato);
        } catch (ReglaNegocioException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
        return ResponseEntity.ok(plato);
    }

    /** DELETE /api/platos/{id} */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Integer id) {
        if (platos.buscar(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        try {
            platos.eliminar(id);
            return ResponseEntity.noContent().build();
        } catch (DataIntegrityViolationException ex) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("No se puede eliminar el plato porque figura en pedidos.");
        } catch (ReglaNegocioException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}

