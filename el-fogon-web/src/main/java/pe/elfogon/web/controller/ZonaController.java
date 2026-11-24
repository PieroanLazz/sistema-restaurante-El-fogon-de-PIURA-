package pe.elfogon.web.controller;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.elfogon.web.model.EstadoPedido;
import pe.elfogon.web.model.Modalidad;
import pe.elfogon.web.model.Pedido;
import pe.elfogon.web.model.Zona;
import pe.elfogon.web.service.PedidoService;
import pe.elfogon.web.service.ZonaService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/zonas")
public class ZonaController {

    private final ZonaService zonas;
    private final PedidoService pedidos;

    public ZonaController(ZonaService zonas, PedidoService pedidos) {
        this.zonas = zonas;
        this.pedidos = pedidos;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) Integer idSel, Model model) {
        var listaZonas = zonas.listar();
        model.addAttribute("zonas", listaZonas);
        model.addAttribute("activo", "zonas");

        Zona zonaSeleccionada = null;
        if (idSel != null) {
            zonaSeleccionada = zonas.buscar(idSel).orElse(null);
        } else if (!listaZonas.isEmpty()) {
            zonaSeleccionada = listaZonas.get(0);
        }

        if (zonaSeleccionada != null) {
            model.addAttribute("zonaSeleccionada", zonaSeleccionada);

            // Capacidad de la zona -> Calculamos cantidad de mesas (ej. 4 personas por mesa, mín 3 mesas, máx 12)
            int cantMesas = Math.max(4, Math.min(12, (zonaSeleccionada.getCapacidad() + 3) / 4));
            model.addAttribute("cantMesas", cantMesas);

            // Mapeamos pedidos en mesa activos a cada mesa
            List<Pedido> pedidosMesa = pedidos.listarPorModalidad(Modalidad.MESA).stream()
                    .filter(p -> p.getEstado() != EstadoPedido.ENTREGADO)
                    .toList();

            Map<Integer, Pedido> mesaPedidos = new HashMap<>();
            for (Pedido p : pedidosMesa) {
                // Si la dirección o nota contiene el número de mesa (ej. "Mesa 2" o mesa = (id % cantMesas) + 1)
                int numMesa = 1;
                if (p.getDireccion() != null && p.getDireccion().matches("(?i).*mesa\\s*(\\d+).*")) {
                    try {
                        String numStr = p.getDireccion().replaceAll("(?i).*mesa\\s*(\\d+).*", "$1");
                        numMesa = Integer.parseInt(numStr);
                    } catch (Exception ignored) {}
                } else {
                    numMesa = (p.getId() % cantMesas) + 1;
                }
                mesaPedidos.putIfAbsent(numMesa, p);
            }
            model.addAttribute("mesaPedidos", mesaPedidos);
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
