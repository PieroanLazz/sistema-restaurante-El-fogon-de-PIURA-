package pe.elfogon.web.controller;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.elfogon.web.exception.ReglaNegocioException;
import pe.elfogon.web.model.Configuracion;
import pe.elfogon.web.service.ConfiguracionService;

@Controller
@RequestMapping("/configuracion")
public class ConfiguracionController {

    private final ConfiguracionService configuracion;

    public ConfiguracionController(ConfiguracionService configuracion) {
        this.configuracion = configuracion;
    }

    @GetMapping
    public String ver(Model model) {
        model.addAttribute("configuracion", configuracion.obtener());
        model.addAttribute("activo", "configuracion");
        return "configuracion/form";
    }

    @PostMapping
    public String guardar(@Valid @ModelAttribute("configuracion") Configuracion config, BindingResult br,
                          Model model, RedirectAttributes flash) {
        if (br.hasErrors()) {
            model.addAttribute("activo", "configuracion");
            return "configuracion/form";
        }
        try {
            configuracion.guardar(config);
            flash.addFlashAttribute("ok", "Configuración guardada correctamente.");
            return "redirect:/configuracion";
        } catch (ReglaNegocioException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("activo", "configuracion");
            return "configuracion/form";
        }
    }
}
