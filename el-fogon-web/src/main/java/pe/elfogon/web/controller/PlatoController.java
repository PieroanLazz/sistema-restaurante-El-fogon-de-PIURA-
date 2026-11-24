package pe.elfogon.web.controller;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.elfogon.web.model.Categoria;
import pe.elfogon.web.model.Plato;
import pe.elfogon.web.service.CategoriaService;
import pe.elfogon.web.service.PlatoService;

@Controller
@RequestMapping("/platos")
public class PlatoController {

    private final PlatoService platos;
    private final CategoriaService categorias;

    public PlatoController(PlatoService platos, CategoriaService categorias) {
        this.platos = platos;
        this.categorias = categorias;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("platos", platos.listar(q));
        model.addAttribute("q", q);
        model.addAttribute("activo", "platos");
        return "platos/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("plato", new Plato());
        return formulario(model, "Nuevo plato");
    }

    @GetMapping("/{id}/editar")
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
    public String guardar(@Valid @ModelAttribute("plato") Plato plato, BindingResult br,
                          Model model, RedirectAttributes flash) {
        if (plato.getCategoria() == null) plato.setCategoria(new Categoria());
        if (plato.getCategoria().getId() == null) {
            br.rejectValue("categoria.id", "required", "Selecciona una categoría");
        }
        if (br.hasErrors()) {
            return formulario(model, plato.getId() == null ? "Nuevo plato" : "Editar plato");
        }
        boolean nuevo = plato.getId() == null;
        platos.guardar(plato);
        flash.addFlashAttribute("ok", nuevo ? "Plato registrado correctamente." : "Plato actualizado correctamente.");
        return "redirect:/platos";
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Integer id, RedirectAttributes flash) {
        try {
            platos.eliminar(id);
            flash.addFlashAttribute("ok", "Plato eliminado.");
        } catch (DataIntegrityViolationException ex) {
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
