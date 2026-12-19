package pe.elfogon.web.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.elfogon.web.model.Plato;
import pe.elfogon.web.service.PedidoService;
import pe.elfogon.web.service.PlatoService;

@Controller
@RequestMapping("/platos")
public class PlatoController {

    private final PlatoService platos;
    private final pe.elfogon.web.service.CategoriaService categorias;
    private final PedidoService pedidos;

    public PlatoController(PlatoService platos, pe.elfogon.web.service.CategoriaService categorias,
                           PedidoService pedidos) {
        this.platos = platos;
        this.categorias = categorias;
        this.pedidos = pedidos;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("platos", platos.listar(q));
        model.addAttribute("q", q);
        model.addAttribute("activo", "platos");
        return "platos/lista";
    }

    @GetMapping("/nuevo")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    public String nuevo(Model model) {
        model.addAttribute("plato", new Plato());
        return formulario(model, "Nuevo plato");
    }

    @GetMapping("/{id}/editar")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    public String editar(@PathVariable Integer id, Model model, RedirectAttributes flash) {
        return platos.buscar(id).map(p -> {
            model.addAttribute("plato", p);
            return formulario(model, "Editar plato");
        }).orElseGet(() -> {
            flash.addFlashAttribute("error", "El plato no existe.");
            return "redirect:/platos";
        });
    }

    @PostMapping("/guardar")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    public String guardar(@jakarta.validation.Valid @ModelAttribute("plato") Plato plato, BindingResult br,
                          Model model, RedirectAttributes flash) {
        if (plato.getCategoria() == null) plato.setCategoria(new pe.elfogon.web.model.Categoria());
        if (plato.getCategoria().getId() == null) {
            br.rejectValue("categoria.id", "required", "Selecciona una categoría");
        }
        if (br.hasErrors()) {
            return formulario(model, plato.getId() == null ? "Nuevo plato" : "Editar plato");
        }
        boolean nuevo = plato.getId() == null;
        try {
            platos.guardar(plato);
            flash.addFlashAttribute("ok", nuevo ? "Plato registrado correctamente." : "Plato actualizado correctamente.");
        } catch (pe.elfogon.web.exception.ReglaNegocioException e) {
            model.addAttribute("error", e.getMessage());
            return formulario(model, nuevo ? "Nuevo plato" : "Editar plato");
        }
        return "redirect:/platos";
    }

    /** Cambio rápido de disponibilidad (lo usa cocina cuando un plato se agota). */
    @PostMapping("/{id}/disponibilidad")
    public String disponibilidad(@PathVariable Integer id, RedirectAttributes flash) {
        try {
            boolean disponible = platos.alternarDisponibilidad(id);
            flash.addFlashAttribute("ok", disponible ? "Plato marcado como disponible." : "Plato marcado como agotado.");
        } catch (pe.elfogon.web.exception.ReglaNegocioException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/platos";
    }

    @PostMapping("/{id}/eliminar")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    public String eliminar(@PathVariable Integer id, RedirectAttributes flash) {
        try {
            platos.eliminar(id);
            flash.addFlashAttribute("ok", "Plato eliminado.");
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            flash.addFlashAttribute("error", "No se puede eliminar: el plato figura en pedidos. Márcalo como no disponible.");
        }
        return "redirect:/platos";
    }

    private String formulario(Model model, String titulo) {
        model.addAttribute("categorias", categorias.listar());
        model.addAttribute("titulo", titulo);
        model.addAttribute("activo", "platos");
        return "platos/form";
    }
}
