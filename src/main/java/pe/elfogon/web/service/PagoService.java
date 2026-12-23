package pe.elfogon.web.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.elfogon.web.exception.ReglaNegocioException;
import pe.elfogon.web.model.*;
import pe.elfogon.web.repository.CuponRepository;
import pe.elfogon.web.repository.PagoRepository;
import pe.elfogon.web.repository.PedidoRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class PagoService {

    private static final BigDecimal PROPINA_MAXIMA = new BigDecimal("999.99");

    private final PagoRepository pagos;
    private final PedidoRepository pedidos;
    private final CuponRepository cupones;
    private final CajaService caja;

    public PagoService(PagoRepository pagos, PedidoRepository pedidos, CuponRepository cupones, CajaService caja) {
        this.pagos = pagos;
        this.pedidos = pedidos;
        this.cupones = cupones;
        this.caja = caja;
    }

    public Optional<Pago> buscarPorPedido(Integer idPedido) {
        return pagos.findByPedidoId(idPedido);
    }

    /**
     * Registra el cobro de un pedido: valida caja abierta, efectivo recibido,
     * límite de usos del cupón, marca el pedido como pagado y, si se solicita,
     * lo deja en estado ENTREGADO.
     */
    @Transactional
    public Pago cobrar(Integer pedidoId, MetodoPago metodo, BigDecimal montoRecibido, BigDecimal propina,
                       String referencia, boolean entregar, Usuario usuario) {
        if (usuario == null) throw new ReglaNegocioException("Debes iniciar sesión para registrar un pago.");
        if (metodo == null) throw new ReglaNegocioException("Selecciona el método de pago.");

        Pedido pedido = pedidos.findById(pedidoId)
                .orElseThrow(() -> new ReglaNegocioException("El pedido no existe."));
        if (pedido.isPagado() || pagos.findByPedidoId(pedidoId).isPresent()) {
            throw new ReglaNegocioException("El pedido #" + pedidoId + " ya fue pagado.");
        }
        if (pedido.getEstado() == EstadoPedido.CANCELADO) {
            throw new ReglaNegocioException("No se puede cobrar un pedido cancelado.");
        }

        BigDecimal total = pedido.getTotal() != null ? pedido.getTotal().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal prop = propina == null ? BigDecimal.ZERO : propina.setScale(2, RoundingMode.HALF_UP);
        if (prop.compareTo(BigDecimal.ZERO) < 0) throw new ReglaNegocioException("La propina no puede ser negativa.");
        if (prop.compareTo(PROPINA_MAXIMA) > 0) throw new ReglaNegocioException("La propina es demasiado alta.");
        BigDecimal aCobrar = total.add(prop).setScale(2, RoundingMode.HALF_UP);

        // El cupón pudo alcanzar su límite de usos mientras el pedido estaba abierto.
        if (pedido.getCupon() != null) {
            Cupon c = pedido.getCupon();
            if (c.getUsosMaximos() != null && c.getUsos() >= c.getUsosMaximos()) {
                throw new ReglaNegocioException("El cupón '" + c.getCodigo()
                        + "' ya alcanzó su límite de usos. Retíralo del pedido antes de cobrar.");
            }
        }

        SesionCaja sesion = caja.sesionAbierta()
                .orElseThrow(() -> new ReglaNegocioException("No hay una caja abierta. Abre la caja antes de cobrar."));

        Pago pago = new Pago();
        pago.setPedido(pedido);
        pago.setUsuario(usuario);
        pago.setSesionCaja(sesion);
        pago.setMetodo(metodo);
        pago.setMonto(total);
        pago.setPropina(prop);
        pago.setReferencia(limpiarONull(referencia));
        pago.setFecha(LocalDateTime.now());

        if (metodo == MetodoPago.EFECTIVO) {
            if (montoRecibido == null) {
                throw new ReglaNegocioException("Ingresa el monto recibido en efectivo.");
            }
            BigDecimal recibido = montoRecibido.setScale(2, RoundingMode.HALF_UP);
            if (recibido.compareTo(aCobrar) < 0) {
                throw new ReglaNegocioException("El monto recibido (S/ " + recibido.toPlainString()
                        + ") es menor al total a cobrar (S/ " + aCobrar.toPlainString() + ").");
            }
            pago.setMontoRecibido(recibido);
            pago.setVuelto(recibido.subtract(aCobrar).setScale(2, RoundingMode.HALF_UP));
        } else {
            pago.setMontoRecibido(null);
            pago.setVuelto(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        }

        Pago guardado = pagos.save(pago);

        pedido.setPagado(true);
        if (pedido.getCupon() != null) {
            Cupon c = pedido.getCupon();
            c.setUsos(c.getUsos() + 1);
            cupones.save(c);
        }
        if (entregar && pedido.getEstado() != EstadoPedido.CANCELADO) {
            pedido.setEstado(EstadoPedido.ENTREGADO);
        }
        pedidos.save(pedido);
        return guardado;
    }

    private String limpiarONull(String s) {
        if (s == null) return null;
        String t = s.trim();
        if (t.isEmpty()) return null;
        return t.length() > 60 ? t.substring(0, 60) : t;
    }
}
