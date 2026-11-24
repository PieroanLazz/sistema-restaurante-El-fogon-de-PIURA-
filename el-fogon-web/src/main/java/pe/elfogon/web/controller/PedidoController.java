package pe.elfogon.web.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.elfogon.web.model.*;
import pe.elfogon.web.service.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/pedidos")
public class PedidoController {

    private final PedidoService pedidos;
    private final ClienteService clientes;
    private final PlatoService platos;
    private final BoletaPdfService boletaPdf;

    public PedidoController(PedidoService pedidos, ClienteService clientes,
                            PlatoService platos, BoletaPdfService boletaPdf) {
        this.pedidos = pedidos;
        this.clientes = clientes;
        this.platos = platos;
        this.boletaPdf = boletaPdf;
    }

    /** Lista de pedidos con filtro opcional por estado. */
    @GetMapping
    public String listar(@RequestParam(required = false) EstadoPedido estado, Model model) {
        model.addAttribute("pedidos", pedidos.listar(estado));
        model.addAttribute("estados", EstadoPedido.values());
        model.addAttribute("estadoSel", estado);
        model.addAttribute("activo", "pedidos");
        return "pedidos/lista";
    }

    /** Formulario para registrar un nuevo pedido. */
    @GetMapping("/nuevo")
    public String nuevo(@RequestParam(required = false) Modalidad modalidad,
                        @RequestParam(required = false) String direccion,
                        Model model) {
        model.addAttribute("clientes", clientes.listar());
        model.addAttribute("platosDisp", platos.listar(null).stream()
                .filter(Plato::isDisponible).toList());
        model.addAttribute("modalidades", Modalidad.values());
        model.addAttribute("modalidadPrevia", modalidad);
        model.addAttribute("direccionPrevia", direccion);
        model.addAttribute("activo", "pedidos");
        return "pedidos/form";
    }

    /** Registra el pedido con los datos del formulario. */
    @PostMapping("/guardar")
    public String guardar(@RequestParam(required = false) Integer idCliente,
                          @RequestParam Modalidad modalidad,
                          @RequestParam(required = false) String direccion,
                          @RequestParam(required = false) String codigoCupon,
                          @RequestParam List<Integer> idPlatos,
                          @RequestParam List<Integer> cantidades,
                          RedirectAttributes flash) {
        try {
            Pedido pedido = pedidos.registrar(idCliente, modalidad, direccion, codigoCupon, idPlatos, cantidades);
            flash.addFlashAttribute("ok", "Pedido #" + pedido.getId() + " registrado correctamente. Total: S/ " + pedido.getTotal());
            return "redirect:/pedidos";
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
            return "redirect:/pedidos/nuevo";
        }
    }

    /** Ver detalle de un pedido. */
    @GetMapping("/{id}")
    public String ver(@PathVariable Integer id, Model model, RedirectAttributes flash) {
        return pedidos.buscar(id).map(p -> {
            model.addAttribute("pedido", p);
            model.addAttribute("estados", EstadoPedido.values());
            model.addAttribute("activo", "pedidos");
            return "pedidos/detalle";
        }).orElseGet(() -> {
            flash.addFlashAttribute("error", "El pedido no existe.");
            return "redirect:/pedidos";
        });
    }

    /** Cambia el estado de un pedido (ej: a ENTREGADO). */
    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Integer id,
                                @RequestParam EstadoPedido estado,
                                RedirectAttributes flash) {
        pedidos.cambiarEstado(id, estado);
        flash.addFlashAttribute("ok", "Estado del pedido #" + id + " actualizado a " + estado.getEtiqueta() + ".");
        return "redirect:/pedidos/" + id;
    }

    /** Formulario previo para validar datos de emisión de boleta/factura */
    @GetMapping("/{id}/comprobante/emitir")
    public String formularioComprobante(@PathVariable Integer id, Model model, RedirectAttributes flash) {
        return pedidos.buscar(id).map(p -> {
            ComprobanteDatos datos = new ComprobanteDatos();
            datos.setTipoComprobante(p.getTipoComprobante());
            datos.setTipoDocIdentidad("DNI");
            datos.setNombreCompleto(p.getCliente().getNombre());
            datos.setCorreo(p.getCliente().getCorreo());
            datos.setTelefono(p.getCliente().getTelefono());
            datos.setDireccion(p.getDireccion());

            model.addAttribute("pedido", p);
            model.addAttribute("datos", datos);
            model.addAttribute("activo", "pedidos");
            return "pedidos/comprobante_form";
        }).orElseGet(() -> {
            flash.addFlashAttribute("error", "El pedido no existe.");
            return "redirect:/pedidos";
        });
    }

    /** Procesa y descarga la boleta o factura con los datos validados del cliente */
    @PostMapping("/{id}/comprobante/generar")
    public ResponseEntity<byte[]> generarComprobanteConDatos(@PathVariable Integer id,
                                                            @ModelAttribute ComprobanteDatos datos) {
        Pedido pedido = pedidos.buscar(id)
                .orElseThrow(() -> new IllegalArgumentException("Pedido no encontrado"));

        byte[] pdf = boletaPdf.generar(pedido, datos);
        String tipo = (datos.getTipoComprobante() != null ? datos.getTipoComprobante() : pedido.getTipoComprobante()).toLowerCase();
        String filename = tipo + "_" + String.format("%06d", pedido.getId()) + ".pdf";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(pdf.length)
                .body(pdf);
    }

    /** Genera y descarga la boleta/factura en PDF directa */
    @GetMapping("/{id}/boleta")
    public ResponseEntity<byte[]> descargarBoleta(@PathVariable Integer id) {
        Pedido pedido = pedidos.buscar(id)
                .orElseThrow(() -> new IllegalArgumentException("Pedido no encontrado"));

        byte[] pdf = boletaPdf.generar(pedido);
        String tipo = pedido.getTipoComprobante().toLowerCase();
        String filename = tipo + "_pedido_" + String.format("%06d", pedido.getId()) + ".pdf";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(pdf.length)
                .body(pdf);
    }

    /** Elimina un pedido. */
    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Integer id, RedirectAttributes flash) {
        pedidos.eliminar(id);
        flash.addFlashAttribute("ok", "Pedido eliminado.");
        return "redirect:/pedidos";
    }

    // =================== REPORTES ===================

    /** Reporte de ventas por mes/año (admite /pedidos/reportes y /reportes/ventas). */
    @GetMapping({"/reportes", "/reportes/ventas"})
    public String reportes(@RequestParam(required = false) Integer anio,
                           @RequestParam(required = false) Integer mes,
                           Model model) {
        List<Integer> anios = pedidos.aniosDisponibles();
        if (anios.isEmpty()) {
            anios = List.of(LocalDate.now().getYear());
        }
        if (anio == null) anio = anios.get(0);
        if (mes == null) mes = LocalDate.now().getMonthValue();

        List<Pedido> ventas = pedidos.reportePorMesAnio(anio, mes);

        BigDecimal totalVentas = ventas.stream()
                .map(Pedido::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long pedidosEntregados = ventas.stream()
                .filter(p -> p.getEstado() == EstadoPedido.ENTREGADO)
                .count();

        model.addAttribute("anios", anios);
        model.addAttribute("anioSel", anio);
        model.addAttribute("mesSel", mes);
        model.addAttribute("ventas", ventas);
        model.addAttribute("totalVentas", totalVentas);
        model.addAttribute("totalPedidos", ventas.size());
        model.addAttribute("pedidosEntregados", pedidosEntregados);
        model.addAttribute("activo", "reportes");
        return "pedidos/reportes";
    }
}

