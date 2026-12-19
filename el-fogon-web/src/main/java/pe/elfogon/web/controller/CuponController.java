package pe.elfogon.web.controller;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.elfogon.web.exception.ReglaNegocioException;
import pe.elfogon.web.model.Cupon;
import pe.elfogon.web.model.TipoCupon;
import pe.elfogon.web.service.CuponService;

@Controller
@RequestMapping("/cupones")
public class CuponController {

    private final CuponService cupones;

    public CuponController(CuponService cupones) {
        this.cupones = cupones;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("cupones", cupones.listar());
        model.addAttribute("activo", "cupones");
        return "cupones/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("cupon", new Cupon());
        return formulario(model, "Nuevo cupón");
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Integer id, Model model, RedirectAttributes flash) {
        return cupones.buscar(id).map(c -> {
            model.addAttribute("cupon", c);
            return formulario(model, "Editar cupón");
        }).orElseGet(() -> {
            flash.addFlashAttribute("error", "El cupón no existe.");
            return "redirect:/cupones";
        });
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("cupon") Cupon cupon, BindingResult br,
                          Model model, RedirectAttributes flash) {
        if (!br.hasFieldErrors("codigo") && cupones.codigoRepetido(cupon)) {
            br.rejectValue("codigo", "duplicado", "Ya existe un cupón con ese código");
        }
        if (br.hasErrors()) {
            return formulario(model, cupon.getId() == null ? "Nuevo cupón" : "Editar cupón");
        }
        boolean nuevo = cupon.getId() == null;
        try {
            cupones.guardar(cupon);
            flash.addFlashAttribute("ok", nuevo ? "Cupón registrado correctamente." : "Cupón actualizado correctamente.");
            return "redirect:/cupones";
        } catch (ReglaNegocioException e) {
            model.addAttribute("error", e.getMessage());
            return formulario(model, nuevo ? "Nuevo cupón" : "Editar cupón");
        }
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Integer id, RedirectAttributes flash) {
        try {
            cupones.eliminar(id);
            flash.addFlashAttribute("ok", "Cupón eliminado.");
        } catch (DataIntegrityViolationException ex) {
            flash.addFlashAttribute("error", "No se puede eliminar: el cupón está asociado a pedidos. Edítalo y desactívalo.");
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cupones";
    }

    private String formulario(Model model, String titulo) {
        model.addAttribute("tipos", TipoCupon.values());
        model.addAttribute("titulo", titulo);
        model.addAttribute("activo", "cupones");
        return "cupones/form";
    }
}
