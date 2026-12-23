package pe.elfogon.web.controller;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.elfogon.web.exception.ReglaNegocioException;
import pe.elfogon.web.form.CheckoutForm;
import pe.elfogon.web.form.ReservaPublicaForm;
import pe.elfogon.web.model.*;
import pe.elfogon.web.service.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Carta digital, carrito, checkout, seguimiento de pedidos y reservas para clientes. */
@Controller
public class PublicoController {

    private final ConfiguracionService configuracion;
    private final CategoriaService categorias;
    private final PlatoService platos;
    private final CarritoService carrito;
    private final ClienteService clientes;
    private final PedidoService pedidos;
    private final PagoService pagos;
    private final ReservaService reservas;
    private final ZonaService zonas;

    public PublicoController(ConfiguracionService configuracion, CategoriaService categorias,
                             PlatoService platos, CarritoService carrito, ClienteService clientes,
                             PedidoService pedidos, PagoService pagos, ReservaService reservas,
                             ZonaService zonas) {
        this.configuracion = configuracion;
        this.categorias = categorias;
        this.platos = platos;
        this.carrito = carrito;
        this.clientes = clientes;
        this.pedidos = pedidos;
        this.pagos = pagos;
        this.reservas = reservas;
        this.zonas = zonas;
    }

    /** Categoría con sus platos para la carta pública (incluye agotados). */
    public static class CategoriaMenu {
        private final Categoria categoria;
        private final List<Plato> platos;

        public CategoriaMenu(Categoria categoria, List<Plato> platos) {
            this.categoria = categoria;
            this.platos = platos;
        }

        public Categoria getCategoria() { return categoria; }
        public List<Plato> getPlatos() { return platos; }
    }

    // ==================== Carta pública ====================

    @GetMapping("/carta")
    public String carta(Model model) {
        model.addAttribute("categoriasMenu", menu());
        model.addAttribute("config", configuracion.obtener());
        model.addAttribute("activo", "carta");
        return "publico/carta";
    }

    private List<CategoriaMenu> menu() {
        List<CategoriaMenu> lista = new ArrayList<>();
        for (Categoria c : categorias.listar()) {
            lista.add(new CategoriaMenu(c, platos.listarPorCategoria(c)));
        }
        return lista;
    }

    // ==================== Carrito ====================

    @PostMapping("/carrito/agregar")
    public String agregarCarrito(@RequestParam Integer platoId,
                                 @RequestParam(defaultValue = "1") int cantidad,
                                 HttpSession session, RedirectAttributes flash) {
        try {
            carrito.agregar(session, platoId, cantidad);
            flash.addFlashAttribute("ok", "Plato agregado al carrito.");
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/carta";
    }

    @GetMapping("/carrito")
    public String verCarrito(HttpSession session, Model model) {
        List<CarritoService.LineaCarrito> lineas = carrito.lineas(session);
        model.addAttribute("lineas", lineas);
        model.addAttribute("subtotal", carrito.subtotal(lineas));
        model.addAttribute("config", configuracion.obtener());
        model.addAttribute("activo", "carrito");
        return "publico/carrito";
    }

    @PostMapping("/carrito/actualizar")
    public String actualizarCarrito(@RequestParam(required = false) List<Integer> idPlatos,
                                    @RequestParam(required = false) List<Integer> cantidades,
                                    HttpSession session, RedirectAttributes flash) {
        carrito.actualizar(session, idPlatos, cantidades);
        flash.addFlashAttribute("ok", "Carrito actualizado.");
        return "redirect:/carrito";
    }

    @PostMapping("/carrito/quitar")
    public String quitarCarrito(@RequestParam(required = false) Integer platoId,
                                HttpSession session, RedirectAttributes flash) {
        if (platoId != null) carrito.quitar(session, platoId);
        flash.addFlashAttribute("ok", "Producto retirado del carrito.");
        return "redirect:/carrito";
    }

    // ==================== Checkout ====================

    @GetMapping("/checkout")
    public String checkout(HttpSession session, Model model, RedirectAttributes flash) {
        List<CarritoService.LineaCarrito> lineas = carrito.lineas(session);
        if (lineas.isEmpty()) {
            flash.addFlashAttribute("error", "Tu carrito está vacío. Agrega platos de la carta para continuar.");
            return "redirect:/carrito";
        }
        model.addAttribute("form", new CheckoutForm());
        cargarModeloCheckout(model, lineas);
        return "publico/checkout";
    }

    @PostMapping("/checkout")
    public String confirmarPedido(@Valid @ModelAttribute("form") CheckoutForm form, BindingResult br,
                                  HttpSession session, Model model, RedirectAttributes flash) {
        List<CarritoService.LineaCarrito> lineas = carrito.lineas(session);
        if (lineas.isEmpty()) {
            flash.addFlashAttribute("error", "Tu carrito está vacío. Agrega platos de la carta para continuar.");
            return "redirect:/carrito";
        }

        if (form.getModalidad() == null
                || (form.getModalidad() != Modalidad.DELIVERY && form.getModalidad() != Modalidad.RECOJO)) {
            br.rejectValue("modalidad", "invalida", "Selecciona delivery o recojo en tienda.");
        }
        if (form.getModalidad() == Modalidad.DELIVERY
                && (form.getDireccion() == null || form.getDireccion().isBlank())) {
            br.rejectValue("direccion", "required", "Ingresa la dirección de entrega para el delivery.");
        }
        if (br.hasErrors()) {
            cargarModeloCheckout(model, lineas);
            return "publico/checkout";
        }

        try {
            Cliente cliente = clientes.buscarOCrear(form.getNombre(), form.getCorreo(), form.getTelefono());
            Pedido pedido = pedidos.registrar(cliente.getId(), null, form.getModalidad(), form.getDireccion(),
                    form.getCodigoCupon(), form.getNotas(), carrito.ids(lineas), carrito.cantidades(lineas),
                    "WEB", form.getMetodoPagoPreferido());
            carrito.vaciar(session);
            return "redirect:/pedido/" + pedido.getCodigo() + "?nuevo=1";
        } catch (ReglaNegocioException e) {
            model.addAttribute("error", e.getMessage());
            cargarModeloCheckout(model, lineas);
            return "publico/checkout";
        }
    }

    private void cargarModeloCheckout(Model model, List<CarritoService.LineaCarrito> lineas) {
        model.addAttribute("lineas", lineas);
        model.addAttribute("subtotal", carrito.subtotal(lineas));
        model.addAttribute("config", configuracion.obtener());
        model.addAttribute("metodos", MetodoPago.values());
        model.addAttribute("activo", "carrito");
    }

    // ==================== Seguimiento público ====================

    @GetMapping("/pedido/{codigo}")
    public String seguimiento(@PathVariable String codigo,
                              @RequestParam(required = false) String nuevo,
                              Model model) {
        Pedido pedido = pedidos.buscarPorCodigo(codigo).orElse(null);
        Pago pago = pedido != null ? pagos.buscarPorPedido(pedido.getId()).orElse(null) : null;
        model.addAttribute("pedido", pedido);
        model.addAttribute("pago", pago);
        model.addAttribute("config", configuracion.obtener());
        model.addAttribute("nuevo", nuevo != null);
        model.addAttribute("codigoBuscado", codigo);
        model.addAttribute("activo", "seguimiento");
        return "publico/seguimiento";
    }

    // ==================== Reserva pública ====================

    @GetMapping("/reservar")
    public String reservar(Model model) {
        model.addAttribute("form", new ReservaPublicaForm());
        cargarModeloReserva(model);
        return "publico/reserva";
    }

    @PostMapping("/reservar")
    public String guardarReserva(@Valid @ModelAttribute("form") ReservaPublicaForm form, BindingResult br,
                                 Model model) {
        if (form.getFecha() != null && form.getFecha().isBefore(LocalDate.now())) {
            br.rejectValue("fecha", "pasada", "La fecha de la reserva no puede ser anterior a hoy.");
        }
        Zona zona = null;
        if (form.getZonaId() != null) {
            zona = zonas.buscar(form.getZonaId()).orElse(null);
            if (zona == null) {
                br.rejectValue("zonaId", "invalida", "La zona seleccionada no existe.");
            } else if (form.getNumPersonas() != null && !br.hasFieldErrors("numPersonas")
                    && zona.getCapacidad() != null && form.getNumPersonas() > zona.getCapacidad()) {
                br.rejectValue("numPersonas", "capacidad",
                        "La zona " + zona.getNombre() + " solo admite " + zona.getCapacidad() + " personas.");
            }
        }
        if (br.hasErrors()) {
            cargarModeloReserva(model);
            return "publico/reserva";
        }

        try {
            Cliente cliente = clientes.buscarOCrear(form.getNombre(), form.getCorreo(), form.getTelefono());
            Reserva reserva = new Reserva();
            Cliente refCliente = new Cliente();
            refCliente.setId(cliente.getId());
            Zona refZona = new Zona();
            refZona.setId(zona.getId());
            reserva.setCliente(refCliente);
            reserva.setZona(refZona);
            reserva.setFecha(form.getFecha());
            reserva.setHora(form.getHora());
            reserva.setNumPersonas(form.getNumPersonas());
            reserva.setNota(form.getNota() == null || form.getNota().isBlank() ? null : form.getNota().trim());
            reserva.setEstado(EstadoReserva.PENDIENTE);
            reservas.guardar(reserva);

            model.addAttribute("reserva", reserva);
            model.addAttribute("config", configuracion.obtener());
            model.addAttribute("activo", "reservar");
            return "publico/reserva_ok";
        } catch (ReglaNegocioException | IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            cargarModeloReserva(model);
            return "publico/reserva";
        }
    }

    private void cargarModeloReserva(Model model) {
        model.addAttribute("zonas", zonas.listar());
        model.addAttribute("config", configuracion.obtener());
        model.addAttribute("hoy", LocalDate.now().toString());
        model.addAttribute("activo", "reservar");
    }
}
