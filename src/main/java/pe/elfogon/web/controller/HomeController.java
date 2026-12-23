package pe.elfogon.web.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import pe.elfogon.web.model.*;
import pe.elfogon.web.service.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Controller
public class HomeController {

    private final PlatoService platos;
    private final ClienteService clientes;
    private final ReservaService reservas;
    private final PedidoService pedidos;
    private final MesaService mesas;
    private final ConfiguracionService configuracion;

    public HomeController(PlatoService platos, ClienteService clientes, ReservaService reservas,
                          PedidoService pedidos, MesaService mesas, ConfiguracionService configuracion) {
        this.platos = platos;
        this.clientes = clientes;
        this.reservas = reservas;
        this.pedidos = pedidos;
        this.mesas = mesas;
        this.configuracion = configuracion;
    }

    @GetMapping("/")
    public String inicio(Authentication auth, Model model) {
        Usuario u = auth != null && auth.getPrincipal() instanceof Usuario us ? us : null;

        LocalDate hoy = LocalDate.now();
        LocalDateTime inicioDia = hoy.atStartOfDay();
        LocalDateTime finDia = inicioDia.plusDays(1);

        List<Pedido> pedidosHoy = pedidos.pedidosDeHoy();
        List<Pedido> ventasHoy = pedidosHoy.stream()
                .filter(p -> p.isPagado() && p.getEstado() != EstadoPedido.CANCELADO)
                .toList();
        BigDecimal ventasDelDia = ventasHoy.stream().map(Pedido::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        BigDecimal ticketPromedio = ventasHoy.isEmpty() ? BigDecimal.ZERO
                : ventasDelDia.divide(BigDecimal.valueOf(ventasHoy.size()), 2, RoundingMode.HALF_UP);

        List<Pedido> activos = pedidos.listarActivos();
        Set<Integer> mesasOcupadas = new HashSet<>();
        for (Pedido p : activos) {
            if (p.getMesa() != null) mesasOcupadas.add(p.getMesa().getId());
        }

        long recibidos = activos.stream().filter(p -> p.getEstado() == EstadoPedido.RECIBIDO).count();
        long enPreparacion = activos.stream().filter(p -> p.getEstado() == EstadoPedido.EN_PREPARACION).count();
        long listos = activos.stream().filter(p -> p.getEstado() == EstadoPedido.LISTO).count();
        long enCamino = activos.stream().filter(p -> p.getEstado() == EstadoPedido.EN_CAMINO).count();

        List<Plato> agotados = platos.listar(null).stream().filter(p -> !p.isDisponible()).toList();

        model.addAttribute("config", configuracion.obtener());
        model.addAttribute("totalPlatos", platos.listar(null).size());
        model.addAttribute("platosDisponibles", platos.listarDisponibles().size());
        model.addAttribute("platosAgotados", agotados.size());
        model.addAttribute("listaAgotados", agotados);
        model.addAttribute("totalClientes", clientes.listar().size());
        model.addAttribute("reservasPendientes", reservas.contarPorEstado(EstadoReserva.PENDIENTE));
        model.addAttribute("reservasProximas", reservas.proximas().stream().limit(5).toList());
        model.addAttribute("pedidosActivos", activos.size());
        model.addAttribute("pedidosRecibidos", recibidos);
        model.addAttribute("pedidosEnPreparacion", enPreparacion);
        model.addAttribute("pedidosListos", listos);
        model.addAttribute("pedidosEnCamino", enCamino);
        model.addAttribute("pedidosEntregados", pedidos.contarPorEstado(EstadoPedido.ENTREGADO));
        model.addAttribute("mesasOcupadas", mesasOcupadas.size());
        model.addAttribute("totalMesas", mesas.listarActivas().size());
        model.addAttribute("ventasHoy", ventasDelDia);
        model.addAttribute("cantidadVentasHoy", ventasHoy.size());
        model.addAttribute("ticketPromedioHoy", ticketPromedio);
        model.addAttribute("ultimosPedidos", pedidos.ultimos());
        model.addAttribute("hoy", hoy);
        model.addAttribute("activo", "inicio");
        return "index";
    }
}
