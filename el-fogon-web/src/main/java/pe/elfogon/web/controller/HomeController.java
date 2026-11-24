package pe.elfogon.web.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import pe.elfogon.web.model.EstadoPedido;
import pe.elfogon.web.model.EstadoReserva;
import pe.elfogon.web.repository.ClienteRepository;
import pe.elfogon.web.repository.PlatoRepository;
import pe.elfogon.web.repository.ReservaRepository;
import pe.elfogon.web.service.PedidoService;

@Controller
public class HomeController {

    private final PlatoRepository platos;
    private final ClienteRepository clientes;
    private final ReservaRepository reservas;
    private final PedidoService pedidos;

    public HomeController(PlatoRepository platos, ClienteRepository clientes,
                          ReservaRepository reservas, PedidoService pedidos) {
        this.platos = platos;
        this.clientes = clientes;
        this.reservas = reservas;
        this.pedidos = pedidos;
    }

    @GetMapping("/")
    public String inicio(Model model) {
        model.addAttribute("totalPlatos", platos.count());
        model.addAttribute("platosDisponibles", platos.countByDisponibleTrue());
        model.addAttribute("totalClientes", clientes.count());
        model.addAttribute("reservasPendientes", reservas.countByEstado(EstadoReserva.PENDIENTE));
        model.addAttribute("pedidosPendientes", pedidos.contarPorEstado(EstadoPedido.RECIBIDO)
                + pedidos.contarPorEstado(EstadoPedido.EN_PREPARACION)
                + pedidos.contarPorEstado(EstadoPedido.EN_CAMINO));
        model.addAttribute("pedidosEntregados", pedidos.contarPorEstado(EstadoPedido.ENTREGADO));
        model.addAttribute("activo", "inicio");
        return "index";
    }
}
