package pe.elfogon.web.controller;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.elfogon.web.model.Categoria;
import pe.elfogon.web.service.CategoriaService;
import pe.elfogon.web.service.PlatoService;

@Controller
@RequestMapping("/categorias")
public class CategoriaController {

    private final CategoriaService categorias;
    private final PlatoService platos;

    public CategoriaController(CategoriaService categorias, PlatoService platos) {
        this.categorias = categorias;
        this.platos = platos;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) Integer idSel, Model model) {
        var listaCats = categorias.listar();
        model.addAttribute("categorias", listaCats);
        model.addAttribute("activo", "categorias");

        Categoria catSeleccionada = null;
        if (idSel != null) {
            catSeleccionada = categorias.buscar(idSel).orElse(null);
        } else if (!listaCats.isEmpty()) {
            catSeleccionada = listaCats.get(0);
        }

        if (catSeleccionada != null) {
            model.addAttribute("catSeleccionada", catSeleccionada);
            model.addAttribute("platosDeCategoria", platos.listarPorCategoria(catSeleccionada));
        }

        return "categorias/lista";
    }

    @GetMapping("/nueva")
    public String nueva(Model model) {
        model.addAttribute("categoria", new Categoria());
        return formulario(model, "Nueva categoría");
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Integer id, Model model, RedirectAttributes flash) {
        return categorias.buscar(id).map(c -> {
            model.addAttribute("categoria", c);
            return formulario(model, "Editar categoría");
        }).orElseGet(() -> {
            flash.addFlashAttribute("error", "La categoría no existe.");
            return "redirect:/categorias";
        });
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("categoria") Categoria categoria, BindingResult br,
                          Model model, RedirectAttributes flash) {
        if (!br.hasFieldErrors("nombre") && categorias.nombreRepetido(categoria)) {
            br.rejectValue("nombre", "duplicado", "Ya existe una categoría con ese nombre");
        }
        if (br.hasErrors()) {
            return formulario(model, categoria.getId() == null ? "Nueva categoría" : "Editar categoría");
        }
        boolean nueva = categoria.getId() == null;
        categorias.guardar(categoria);
        flash.addFlashAttribute("ok", nueva ? "Categoría registrada correctamente." : "Categoría actualizada correctamente.");
        return "redirect:/categorias";
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Integer id, RedirectAttributes flash) {
        try {
            categorias.eliminar(id);
            flash.addFlashAttribute("ok", "Categoría eliminada.");
        } catch (DataIntegrityViolationException ex) {
            flash.addFlashAttribute("error", "No se puede eliminar: la categoría tiene platos asociados.");
        }
        return "redirect:/categorias";
    }

    private String formulario(Model model, String titulo) {
        model.addAttribute("titulo", titulo);
        model.addAttribute("activo", "categorias");
        return "categorias/form";
    }
}
