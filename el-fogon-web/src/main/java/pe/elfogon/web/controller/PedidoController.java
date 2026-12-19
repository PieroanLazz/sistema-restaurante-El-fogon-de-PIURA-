package pe.elfogon.web.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.dao.DataIntegrityViolationException;
import pe.elfogon.web.exception.ReglaNegocioException;
import pe.elfogon.web.model.*;
import pe.elfogon.web.service.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/pedidos")
public class PedidoController {

    private final PedidoService pedidos;
    private final ClienteService clientes;
    private final PlatoService platos;
    private final MesaService mesas;
    private final PagoService pagos;
    private final CajaService caja;
    private final ComprobanteService comprobantes;
    private final BoletaPdfService boletaPdf;
    private final ConfiguracionService configuracion;

    public PedidoController(PedidoService pedidos, ClienteService clientes, PlatoService platos,
                            MesaService mesas, PagoService pagos, CajaService caja,
                            ComprobanteService comprobantes, BoletaPdfService boletaPdf,
                            ConfiguracionService configuracion) {
        this.pedidos = pedidos;
        this.clientes = clientes;
        this.platos = platos;
        this.mesas = mesas;
        this.pagos = pagos;
        this.caja = caja;
        this.comprobantes = comprobantes;
        this.boletaPdf = boletaPdf;
        this.configuracion = configuracion;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) EstadoPedido estado, Model model) {
        model.addAttribute("pedidos", pedidos.listar(estado));
        model.addAttribute("estados", EstadoPedido.values());
        model.addAttribute("estadoSel", estado);
        model.addAttribute("activo", "pedidos");
        return "pedidos/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(@RequestParam(required = false) Modalidad modalidad,
                        @RequestParam(required = false) Integer mesaId,
                        @RequestParam(required = false) String direccion,
                        Model model) {
        Mesa mesaPrevia = mesaId != null ? mesas.buscar(mesaId).orElse(null) : null;
        Modalidad modalidadPrevia = modalidad;
        if (modalidadPrevia == null && mesaPrevia != null) modalidadPrevia = Modalidad.MESA;

        model.addAttribute("clientes", clientes.listar());
        model.addAttribute("platosDisp", platos.listarDisponibles());
        model.addAttribute("modalidades", Modalidad.values());
        model.addAttribute("mesas", mesas.listarActivas());
        model.addAttribute("mesaPrevia", mesaPrevia);
        model.addAttribute("modalidadPrevia", modalidadPrevia);
        model.addAttribute("direccionPrevia", direccion);
        model.addAttribute("activo", "pedidos");
        return "pedidos/form";
    }

    @PostMapping("/guardar")
    public String guardar(@RequestParam(required = false) Integer idCliente,
                          @RequestParam(required = false) Integer idMesa,
                          @RequestParam(required = false) Modalidad modalidad,
                          @RequestParam(required = false) String direccion,
                          @RequestParam(required = false) String codigoCupon,
                          @RequestParam(required = false) String notas,
                          @RequestParam(required = false) List<Integer> idPlatos,
                          @RequestParam(required = false) List<Integer> cantidades,
                          RedirectAttributes flash) {
        try {
            Pedido pedido = pedidos.registrar(idCliente, idMesa, modalidad, direccion, codigoCupon,
                    notas, idPlatos, cantidades, "POS", null);
            flash.addFlashAttribute("ok", "Pedido #" + pedido.getId() + " registrado. Código "
                    + pedido.getCodigo() + " · Total: S/ " + pedido.getTotal());
            return "redirect:/pedidos/" + pedido.getId();
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("error", e.getMessage());
            // Los datos de prellenado viajan en la URL (no como target params del flash):
            // así el mensaje flash aplica a cualquier GET /pedidos/nuevo y no queda huérfano.
            UriComponentsBuilder url = UriComponentsBuilder.fromPath("/pedidos/nuevo");
            if (modalidad != null) url.queryParam("modalidad", modalidad.name());
            if (idMesa != null) url.queryParam("mesaId", idMesa);
            if (direccion != null && !direccion.isBlank()) url.queryParam("direccion", direccion);
            return "redirect:" + url.encode().build().toUriString();
        }
    }

    @GetMapping("/{id}")
    public String ver(@PathVariable Integer id, Model model, RedirectAttributes flash) {
        Optional<Pedido> opt = pedidos.buscar(id);
        if (opt.isEmpty()) {
            flash.addFlashAttribute("error", "El pedido no existe.");
            return "redirect:/pedidos";
        }
        Pedido p = opt.get();
        model.addAttribute("pedido", p);
        model.addAttribute("transiciones", pedidos.transicionesPermitidas(p));
        model.addAttribute("pago", pagos.buscarPorPedido(id).orElse(null));
        model.addAttribute("comprobante", comprobantes.buscarPorPedido(id).orElse(null));
        model.addAttribute("metodos", MetodoPago.values());
        model.addAttribute("cajaAbierta", caja.sesionAbierta().isPresent());
        model.addAttribute("config", configuracion.obtener());
        model.addAttribute("activo", "pedidos");
        return "pedidos/detalle";
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Integer id,
                                @RequestParam(required = false) EstadoPedido estado,
                                RedirectAttributes flash) {
        try {
            Pedido p = pedidos.cambiarEstado(id, estado);
            flash.addFlashAttribute("ok", "Estado del pedido #" + id + " actualizado a "
                    + p.getEstado().getEtiqueta() + ".");
            return "redirect:/pedidos/" + id;
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/pedidos/" + id;
        }
    }

    @GetMapping("/{id}/agregar")
    public String agregarForm(@PathVariable Integer id, Model model, RedirectAttributes flash) {
        Optional<Pedido> opt = pedidos.buscar(id);
        if (opt.isEmpty()) {
            flash.addFlashAttribute("error", "El pedido no existe.");
            return "redirect:/pedidos";
        }
        Pedido p = opt.get();
        if (p.isPagado() || p.getEstado() == EstadoPedido.ENTREGADO || p.getEstado() == EstadoPedido.CANCELADO) {
            flash.addFlashAttribute("error", "No se pueden agregar platos a este pedido.");
            return "redirect:/pedidos/" + id;
        }
        model.addAttribute("pedido", p);
        model.addAttribute("platosDisp", platos.listarDisponibles());
        model.addAttribute("activo", "pedidos");
        return "pedidos/agregar";
    }

    @PostMapping("/{id}/agregar")
    public String agregar(@PathVariable Integer id,
                          @RequestParam(required = false) List<Integer> idPlatos,
                          @RequestParam(required = false) List<Integer> cantidades,
                          RedirectAttributes flash) {
        try {
            Pedido p = pedidos.agregarItems(id, idPlatos, cantidades);
            flash.addFlashAttribute("ok", "Platos agregados al pedido #" + id
                    + ". Nuevo total: S/ " + p.getTotal() + ".");
            return "redirect:/pedidos/" + id;
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/pedidos/" + id + "/agregar";
        }
    }

    @PostMapping("/{id}/pagar")
    public String pagar(@PathVariable Integer id,
                        @RequestParam(required = false) MetodoPago metodo,
                        @RequestParam(required = false) BigDecimal montoRecibido,
                        @RequestParam(required = false) BigDecimal propina,
                        @RequestParam(required = false) String referencia,
                        @RequestParam(defaultValue = "false") boolean entregar,
                        @AuthenticationPrincipal Usuario usuario,
                        RedirectAttributes flash) {
        try {
            Pago pago = pagos.cobrar(id, metodo, montoRecibido, propina, referencia, entregar, usuario);
            StringBuilder msg = new StringBuilder("Pago registrado: ").append(pago.getMetodo().getEtiqueta()).append(".");
            if (pago.getVuelto() != null && pago.getVuelto().compareTo(BigDecimal.ZERO) > 0) {
                msg.append(" Vuelto: S/ ").append(pago.getVuelto()).append(".");
            }
            flash.addFlashAttribute("ok", msg.toString());
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/pedidos/" + id;
    }

    @GetMapping("/{id}/comprobante/emitir")
    public String formularioComprobante(@PathVariable Integer id, Model model, RedirectAttributes flash) {
        Optional<Pedido> opt = pedidos.buscar(id);
        if (opt.isEmpty()) {
            flash.addFlashAttribute("error", "El pedido no existe.");
            return "redirect:/pedidos";
        }
        if (comprobantes.buscarPorPedido(id).isPresent()) {
            flash.addFlashAttribute("ok", "El comprobante de este pedido ya fue emitido.");
            return "redirect:/pedidos/" + id;
        }
        Pedido p = opt.get();
        String tipo = p.getTipoComprobante();
        ComprobanteDatos datos = new ComprobanteDatos();
        datos.setTipoComprobante(tipo);
        datos.setTipoDocIdentidad("FACTURA".equals(tipo) ? "RUC" : "DNI");
        datos.setNumDocIdentidad("");
        if (p.getCliente() != null) {
            datos.setNombreCompleto(p.getCliente().getNombre());
            datos.setCorreo(p.getCliente().getCorreo());
            datos.setTelefono(p.getCliente().getTelefono());
        }
        datos.setDireccion(p.getDireccion());

        model.addAttribute("pedido", p);
        model.addAttribute("datos", datos);
        model.addAttribute("config", configuracion.obtener());
        model.addAttribute("activo", "pedidos");
        return "pedidos/comprobante_form";
    }

    @PostMapping("/{id}/comprobante/generar")
    public Object generarComprobante(@PathVariable Integer id,
                                     @ModelAttribute ComprobanteDatos datos,
                                     @AuthenticationPrincipal Usuario usuario,
                                     RedirectAttributes flash) {
        try {
            Comprobante c = comprobantes.emitir(id, datos, usuario);
            Pedido p = pedidos.buscar(id)
                    .orElseThrow(() -> new ReglaNegocioException("El pedido no existe."));
            return respuestaPdf(p, c, false);
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/pedidos/" + id + "/comprobante/emitir";
        }
    }

    @GetMapping("/{id}/comprobante")
    public Object descargarComprobante(@PathVariable Integer id,
                                       @RequestParam(defaultValue = "false") boolean descargar,
                                       RedirectAttributes flash) {
        Optional<Pedido> pedidoOpt = pedidos.buscar(id);
        if (pedidoOpt.isEmpty()) {
            flash.addFlashAttribute("error", "El pedido no existe.");
            return "redirect:/pedidos";
        }
        Optional<Comprobante> comprobanteOpt = comprobantes.buscarPorPedido(id);
        if (comprobanteOpt.isEmpty()) {
            flash.addFlashAttribute("error", "Este pedido todavía no tiene un comprobante emitido.");
            return "redirect:/pedidos/" + id + "/comprobante/emitir";
        }
        return respuestaPdf(pedidoOpt.get(), comprobanteOpt.get(), descargar);
    }

    @PostMapping("/{id}/eliminar")
    @PreAuthorize("hasRole('ADMIN')")
    public String eliminar(@PathVariable Integer id, RedirectAttributes flash) {
        try {
            pedidos.eliminar(id);
            flash.addFlashAttribute("ok", "Pedido #" + id + " eliminado.");
            return "redirect:/pedidos";
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/pedidos/" + id;
        } catch (DataIntegrityViolationException e) {
            flash.addFlashAttribute("error", "No se puede eliminar el pedido porque tiene un comprobante emitido.");
            return "redirect:/pedidos/" + id;
        }
    }

    private ResponseEntity<byte[]> respuestaPdf(Pedido pedido, Comprobante comprobante, boolean descargar) {
        Pago pago = pagos.buscarPorPedido(pedido.getId()).orElse(null);
        Configuracion config = configuracion.obtener();
        byte[] pdf = boletaPdf.generar(comprobante, pedido, config, pago);
        String disposicion = (descargar ? "attachment" : "inline")
                + "; filename=\"" + comprobante.getArchivoPdf() + "\"";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposicion)
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(pdf.length)
                .body(pdf);
    }
}
