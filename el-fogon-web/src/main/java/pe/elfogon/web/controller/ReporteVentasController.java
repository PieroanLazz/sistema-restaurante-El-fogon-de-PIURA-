package pe.elfogon.web.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class ReporteVentasController {

    private final PedidoController pedidoController;

    public ReporteVentasController(PedidoController pedidoController) {
        this.pedidoController = pedidoController;
    }

    @GetMapping("/reportes/ventas")
    public String reporteVentas(@RequestParam(required = false) Integer anio,
                                @RequestParam(required = false) Integer mes,
                                Model model) {
        return pedidoController.reportes(anio, mes, model);
    }
}

