package pe.elfogon.web.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.elfogon.web.exception.ReglaNegocioException;
import pe.elfogon.web.model.*;
import pe.elfogon.web.repository.ComprobanteRepository;
import pe.elfogon.web.repository.PedidoRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class ComprobanteService {

    private final ComprobanteRepository repo;
    private final PedidoRepository pedidos;
    private final ConfiguracionService configuracion;

    public ComprobanteService(ComprobanteRepository repo, PedidoRepository pedidos,
                              ConfiguracionService configuracion) {
        this.repo = repo;
        this.pedidos = pedidos;
        this.configuracion = configuracion;
    }

    public List<Comprobante> listar() { return repo.findAll(); }

    public Optional<Comprobante> buscarPorPedido(Integer idPedido) {
        return repo.findByPedidoId(idPedido);
    }

    /**
     * Emite (o devuelve si ya existe) el comprobante de un pedido, validando
     * documento de identidad, RUC, dirección fiscal y correo. Asigna el
     * siguiente número correlativo por tipo y serie.
     */
    @Transactional
    public Comprobante emitir(Integer pedidoId, ComprobanteDatos datos, Usuario usuario) {
        Pedido pedido = pedidos.findById(pedidoId)
                .orElseThrow(() -> new ReglaNegocioException("El pedido no existe."));
        Optional<Comprobante> existente = repo.findByPedidoId(pedidoId);
        if (existente.isPresent()) return existente.get();
        if (pedido.getEstado() == EstadoPedido.CANCELADO) {
            throw new ReglaNegocioException("No se puede emitir comprobante de un pedido cancelado.");
        }
        if (datos == null) datos = new ComprobanteDatos();

        Configuracion config = configuracion.obtener();
        TipoComprobante tipo = TipoComprobante.desde(datos.getTipoComprobante());
        String tipoDoc = upper(limpiar(datos.getTipoDocIdentidad(), "DNI"));
        String numDoc = limpiar(datos.getNumDocIdentidad(), "");
        String nombre = limpiar(datos.getNombreCompleto(), "");
        String direccion = limpiarONull(datos.getDireccion());
        String correo = limpiarONull(datos.getCorreo());
        String telefono = limpiarONull(datos.getTelefono());

        if (nombre.isEmpty()) throw new ReglaNegocioException("Ingresa el nombre completo o razón social del cliente.");
        if (nombre.length() > 100) throw new ReglaNegocioException("El nombre o razón social no puede superar 100 caracteres.");
        if (numDoc.isEmpty()) throw new ReglaNegocioException("Ingresa el número de documento de identidad.");

        if (tipo == TipoComprobante.FACTURA) {
            if (!"RUC".equals(tipoDoc)) {
                throw new ReglaNegocioException("Para una factura el documento del cliente debe ser RUC (11 dígitos).");
            }
            if (!numDoc.matches("(10|20)\\d{9}")) {
                throw new ReglaNegocioException("El RUC debe tener 11 dígitos y empezar con 10 o 20.");
            }
            if (direccion == null) {
                throw new ReglaNegocioException("Para la factura la dirección fiscal es obligatoria.");
            }
        } else {
            if ("DNI".equals(tipoDoc)) {
                if (!numDoc.matches("\\d{8}")) throw new ReglaNegocioException("El DNI debe tener exactamente 8 dígitos.");
            } else if ("CE".equals(tipoDoc) || "PASAPORTE".equals(tipoDoc)) {
                if (!numDoc.matches("[A-Za-z0-9]{4,12}")) {
                    throw new ReglaNegocioException("El número de " + tipoDoc + " debe tener entre 4 y 12 caracteres alfanuméricos.");
                }
            } else if ("RUC".equals(tipoDoc)) {
                throw new ReglaNegocioException("Para un RUC debes emitir una factura.");
            } else {
                throw new ReglaNegocioException("Selecciona un tipo de documento válido (DNI, CE o Pasaporte).");
            }
        }
        if (correo != null && !correo.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new ReglaNegocioException("Ingresa un correo electrónico válido.");
        }
        if (telefono != null && telefono.length() > 20) {
            throw new ReglaNegocioException("El teléfono no puede superar 20 caracteres.");
        }
        if (correo != null && correo.length() > 100) throw new ReglaNegocioException("El correo es demasiado largo.");
        if (direccion != null && direccion.length() > 150) throw new ReglaNegocioException("La dirección no puede superar 150 caracteres.");

        String serie = (tipo == TipoComprobante.FACTURA ? config.getSerieFactura() : config.getSerieBoleta());
        if (serie == null || serie.isBlank()) serie = tipo == TipoComprobante.FACTURA ? "F001" : "B001";
        serie = serie.trim().toUpperCase();
        int numero = repo.findTopByTipoAndSerieOrderByNumeroDesc(tipo, serie)
                .map(c -> c.getNumero() + 1).orElse(1);

        BigDecimal subtotal = escala2(pedido.getSubtotal());
        BigDecimal envio = escala2(pedido.getEnvio());
        BigDecimal descuento = escala2(pedido.getDescuento());
        BigDecimal total = escala2(pedido.getTotal());

        // IGV incluido en el precio de venta (precios finales al público).
        BigDecimal impuesto = BigDecimal.ZERO;
        BigDecimal igv = config.getIgv() != null ? config.getIgv() : BigDecimal.ZERO;
        if (igv.compareTo(BigDecimal.ZERO) > 0 && total.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal factor = BigDecimal.ONE.add(igv.divide(new BigDecimal("100"), 6, RoundingMode.HALF_UP));
            impuesto = total.subtract(total.divide(factor, 2, RoundingMode.HALF_UP)).setScale(2, RoundingMode.HALF_UP);
        }

        Comprobante c = new Comprobante();
        c.setPedido(pedido);
        c.setTipo(tipo);
        c.setSerie(serie);
        c.setNumero(numero);
        c.setTipoDoc(tipoDoc);
        c.setNumDoc(numDoc);
        c.setNombreCliente(nombre);
        c.setDireccion(direccion);
        c.setCorreo(correo);
        c.setTelefono(telefono);
        c.setSubtotal(subtotal);
        c.setImpuesto(impuesto);
        c.setEnvio(envio);
        c.setDescuento(descuento);
        c.setTotal(total);
        c.setFechaEmision(LocalDateTime.now());
        c.setUsuario(usuario);
        return repo.save(c);
    }

    private BigDecimal escala2(BigDecimal v) {
        return (v != null ? v : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    private String limpiar(String s, String defecto) {
        return s == null || s.isBlank() ? defecto : s.trim();
    }

    private String upper(String s) { return s == null ? "" : s.trim().toUpperCase(); }

    private String limpiarONull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
