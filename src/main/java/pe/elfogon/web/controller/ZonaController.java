package pe.elfogon.web.controller;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.elfogon.web.model.Mesa;
import pe.elfogon.web.model.Zona;
import pe.elfogon.web.service.MesaService;
import pe.elfogon.web.service.ZonaService;

import java.util.List;

@Controller
@RequestMapping("/zonas")
public class ZonaController {

    private final ZonaService zonas;
    private final MesaService mesas;

    public ZonaController(ZonaService zonas, MesaService mesas) {
        this.zonas = zonas;
        this.mesas = mesas;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) Integer idSel, Model model) {
        List<Zona> listaZonas = zonas.listar();
        model.addAttribute("zonas", listaZonas);
        model.addAttribute("activo", "zonas");

        Zona zonaSeleccionada = null;
        if (idSel != null) {
            zonaSeleccionada = zonas.buscar(idSel).orElse(null);
        }
        if (zonaSeleccionada == null && !listaZonas.isEmpty()) {
            zonaSeleccionada = listaZonas.get(0);
        }
        model.addAttribute("zonaSeleccionada", zonaSeleccionada);
        if (zonaSeleccionada != null) {
            List<Mesa> mesasDeZona = mesas.listarPorZona(zonaSeleccionada.getId());
            model.addAttribute("mesasDeZona", mesasDeZona);
        } else {
            model.addAttribute("mesasDeZona", List.of());
        }
        return "zonas/lista";
    }

    @GetMapping("/nueva")
    public String nueva(Model model) {
        model.addAttribute("zona", new Zona());
        return formulario(model, "Nueva zona");
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Integer id, Model model, RedirectAttributes flash) {
        return zonas.buscar(id).map(z -> {
            model.addAttribute("zona", z);
            return formulario(model, "Editar zona");
        }).orElseGet(() -> {
            flash.addFlashAttribute("error", "La zona no existe.");
            return "redirect:/zonas";
        });
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("zona") Zona zona, BindingResult br,
                          Model model, RedirectAttributes flash) {
        if (!br.hasFieldErrors("nombre") && zonas.nombreRepetido(zona)) {
            br.rejectValue("nombre", "duplicado", "Ya existe una zona con ese nombre");
        }
        if (br.hasErrors()) {
            return formulario(model, zona.getId() == null ? "Nueva zona" : "Editar zona");
        }
        boolean nueva = zona.getId() == null;
        zonas.guardar(zona);
        flash.addFlashAttribute("ok", nueva ? "Zona registrada correctamente." : "Zona actualizada correctamente.");
        return "redirect:/zonas";
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Integer id, RedirectAttributes flash) {
        long mesasAsociadas = mesas.listarPorZona(id).size();
        if (mesasAsociadas > 0) {
            flash.addFlashAttribute("error", "No se puede eliminar la zona porque tiene " + mesasAsociadas
                    + " mesa(s) asociada(s). Elimina o reasigna las mesas primero.");
            return "redirect:/zonas";
        }
        try {
            zonas.eliminar(id);
            flash.addFlashAttribute("ok", "Zona eliminada.");
        } catch (DataIntegrityViolationException ex) {
            flash.addFlashAttribute("error", "No se puede eliminar: la zona tiene reservas asociadas.");
        }
        return "redirect:/zonas";
    }

    private String formulario(Model model, String titulo) {
        model.addAttribute("titulo", titulo);
        model.addAttribute("activo", "zonas");
        return "zonas/form";
    }
}
