package pe.elfogon.web.controller;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.elfogon.web.exception.ReglaNegocioException;
import pe.elfogon.web.model.Mesa;
import pe.elfogon.web.model.Pedido;
import pe.elfogon.web.model.Zona;
import pe.elfogon.web.service.MesaService;
import pe.elfogon.web.service.PedidoService;
import pe.elfogon.web.service.ZonaService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/mesas")
public class MesaController {

    private final MesaService mesas;
    private final ZonaService zonas;
    private final PedidoService pedidos;

    public MesaController(MesaService mesas, ZonaService zonas, PedidoService pedidos) {
        this.mesas = mesas;
        this.zonas = zonas;
        this.pedidos = pedidos;
    }

    /** Mapa operativo de mesas por zona con los pedidos activos. */
    @GetMapping
    public String listar(@RequestParam(required = false) Integer idZona, Model model) {
        List<Zona> listaZonas = zonas.listar();
        model.addAttribute("zonas", listaZonas);
        model.addAttribute("activo", "mesas");

        Zona zonaSeleccionada = null;
        if (idZona != null) zonaSeleccionada = zonas.buscar(idZona).orElse(null);
        if (zonaSeleccionada == null && !listaZonas.isEmpty()) zonaSeleccionada = listaZonas.get(0);
        model.addAttribute("zonaSeleccionada", zonaSeleccionada);

        List<Mesa> mesasZona = zonaSeleccionada != null
                ? mesas.listarPorZona(zonaSeleccionada.getId()).stream().filter(Mesa::isActivo).toList()
                : List.of();
        model.addAttribute("mesas", mesasZona);

        Map<Integer, Pedido> mesaPedidos = new HashMap<>();
        for (Pedido p : pedidos.listarActivos()) {
            if (p.getMesa() != null) mesaPedidos.putIfAbsent(p.getMesa().getId(), p);
        }
        model.addAttribute("mesaPedidos", mesaPedidos);
        return "mesas/lista";
    }

    @GetMapping("/nuevo")
    @PreAuthorize("hasRole('ADMIN')")
    public String nueva(@RequestParam(required = false) Integer idZona, Model model) {
        Mesa mesa = new Mesa();
        if (idZona != null) {
            Zona z = new Zona();
            z.setId(idZona);
            mesa.setZona(z);
        }
        model.addAttribute("mesa", mesa);
        return formulario(model, "Nueva mesa");
    }

    @GetMapping("/{id}/editar")
    @PreAuthorize("hasRole('ADMIN')")
    public String editar(@PathVariable Integer id, Model model, RedirectAttributes flash) {
        return mesas.buscar(id).map(m -> {
            model.addAttribute("mesa", m);
            return formulario(model, "Editar mesa");
        }).orElseGet(() -> {
            flash.addFlashAttribute("error", "La mesa no existe.");
            return "redirect:/zonas";
        });
    }

    @PostMapping("/guardar")
    @PreAuthorize("hasRole('ADMIN')")
    public String guardar(@Valid @ModelAttribute("mesa") Mesa mesa, BindingResult br,
                          Model model, RedirectAttributes flash) {
        if (mesa.getZona() == null || mesa.getZona().getId() == null) {
            br.rejectValue("zona.id", "required", "Selecciona una zona para la mesa.");
        } else if (!br.hasFieldErrors("numero") && mesas.numeroRepetido(mesa)) {
            br.rejectValue("numero", "duplicado", "Ya existe una mesa con ese número en la zona.");
        }
        if (br.hasErrors()) {
            return formulario(model, mesa.getId() == null ? "Nueva mesa" : "Editar mesa");
        }
        boolean nueva = mesa.getId() == null;
        try {
            mesas.guardar(mesa);
            flash.addFlashAttribute("ok", nueva ? "Mesa registrada correctamente." : "Mesa actualizada correctamente.");
            return "redirect:/zonas?idSel=" + mesa.getZona().getId();
        } catch (ReglaNegocioException e) {
            model.addAttribute("error", e.getMessage());
            return formulario(model, nueva ? "Nueva mesa" : "Editar mesa");
        }
    }

    @PostMapping("/{id}/eliminar")
    @PreAuthorize("hasRole('ADMIN')")
    public String eliminar(@PathVariable Integer id, RedirectAttributes flash) {
        try {
            boolean eliminada = mesas.eliminar(id);
            flash.addFlashAttribute("ok", eliminada
                    ? "Mesa eliminada."
                    : "La mesa figura en pedidos anteriores: se desactivó para conservar el historial.");
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("error", e.getMessage());
        } catch (DataIntegrityViolationException e) {
            flash.addFlashAttribute("error", "No se pudo eliminar la mesa porque tiene información relacionada.");
        }
        return "redirect:/zonas";
    }

    private String formulario(Model model, String titulo) {
        model.addAttribute("zonas", zonas.listar());
        model.addAttribute("titulo", titulo);
        model.addAttribute("activo", "zonas");
        return "mesas/form";
    }
}
