package pe.elfogon.web.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.elfogon.web.exception.ReglaNegocioException;
import pe.elfogon.web.model.EstadoPedido;
import pe.elfogon.web.model.Pedido;
import pe.elfogon.web.service.PedidoService;

import java.util.List;

@Controller
@RequestMapping("/cocina")
public class CocinaController {

    private final PedidoService pedidos;

    public CocinaController(PedidoService pedidos) {
        this.pedidos = pedidos;
    }

    @GetMapping
    public String tablero(Model model) {
        List<Pedido> activos = pedidos.listarActivos();
        model.addAttribute("porPreparar", activos.stream()
                .filter(p -> p.getEstado() == EstadoPedido.RECIBIDO).toList());
        model.addAttribute("enPreparacion", activos.stream()
                .filter(p -> p.getEstado() == EstadoPedido.EN_PREPARACION).toList());
        model.addAttribute("listos", activos.stream()
                .filter(p -> p.getEstado() == EstadoPedido.LISTO).toList());
        model.addAttribute("activo", "cocina");
        return "cocina/tablero";
    }

    /** La cocina solo puede pasar de RECIBIDO a EN_PREPARACION o de EN_PREPARACION a LISTO. */
    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Integer id,
                                @RequestParam(required = false) EstadoPedido estado,
                                RedirectAttributes flash) {
        if (estado != EstadoPedido.EN_PREPARACION && estado != EstadoPedido.LISTO) {
            flash.addFlashAttribute("error", "La cocina solo puede iniciar la preparación o marcar un pedido como listo.");
            return "redirect:/cocina";
        }
        try {
            Pedido p = pedidos.cambiarEstado(id, estado);
            flash.addFlashAttribute("ok", "Pedido #" + p.getId() + " marcado como " + p.getEstado().getEtiqueta() + ".");
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cocina";
    }
}
