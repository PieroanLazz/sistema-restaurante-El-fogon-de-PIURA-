package pe.elfogon.web.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.elfogon.web.model.*;
import pe.elfogon.web.repository.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class PedidoService {

    private final PedidoRepository repo;
    private final ClienteRepository clientes;
    private final PlatoRepository platos;
    private final CuponRepository cupones;

    public PedidoService(PedidoRepository repo, ClienteRepository clientes,
                         PlatoRepository platos, CuponRepository cupones) {
        this.repo = repo;
        this.clientes = clientes;
        this.platos = platos;
        this.cupones = cupones;
    }

    public List<Pedido> listar(EstadoPedido estado) {
        return estado == null ? repo.findAllByOrderByFechaDesc()
                              : repo.findByEstadoOrderByFechaDesc(estado);
    }

    public List<Pedido> listarPorModalidad(Modalidad modalidad) {
        return repo.findByModalidadOrderByFechaDesc(modalidad);
    }

    public Optional<Pedido> buscar(Integer id) {
        return repo.findById(id);
    }

    public long contarPorEstado(EstadoPedido estado) {
        return repo.countByEstado(estado);
    }

    /** Registra un pedido nuevo con sus detalles. */
    @Transactional
    public Pedido registrar(Integer idCliente, Modalidad modalidad, String direccion,
                            String codigoCupon, List<Integer> idPlatos, List<Integer> cantidades) {

        Cliente cliente = null;
        if (idCliente != null) {
            cliente = clientes.findById(idCliente).orElse(null);
        }
        if (cliente == null) {
            // Si no se seleccionó cliente (ej. pedido rápido en mesa), asignamos el cliente genérico o el primero
            cliente = clientes.findAll().stream().findFirst().orElseThrow(
                    () -> new IllegalArgumentException("No hay clientes registrados en el sistema"));
        }

        Pedido pedido = new Pedido();
        pedido.setCliente(cliente);
        pedido.setModalidad(modalidad);
        pedido.setDireccion(direccion);
        pedido.setFecha(LocalDateTime.now());
        pedido.setEstado(EstadoPedido.RECIBIDO);

        BigDecimal subtotal = BigDecimal.ZERO;
        for (int i = 0; i < idPlatos.size(); i++) {
            Plato plato = platos.findById(idPlatos.get(i)).orElseThrow(
                    () -> new IllegalArgumentException("Plato no encontrado"));

            int cant = cantidades.get(i);
            if (cant <= 0) continue;

            DetallePedido det = new DetallePedido();
            det.setPedido(pedido);
            det.setPlato(plato);
            det.setCantidad(cant);
            det.setPrecioUnitario(plato.getPrecio());
            pedido.getDetalles().add(det);

            subtotal = subtotal.add(plato.getPrecio().multiply(BigDecimal.valueOf(cant)));
        }

        if (pedido.getDetalles().isEmpty()) {
            throw new IllegalArgumentException("El pedido debe tener al menos un plato");
        }

        pedido.setSubtotal(subtotal);

        // Envío: S/ 6.00 para Delivery, gratis para los demás
        BigDecimal envio = modalidad == Modalidad.DELIVERY ? new BigDecimal("6.00") : BigDecimal.ZERO;
        pedido.setEnvio(envio);

        // Cupón de descuento
        BigDecimal descuento = BigDecimal.ZERO;
        if (codigoCupon != null && !codigoCupon.isBlank()) {
            Optional<Cupon> optCupon = cupones.findByCodigoIgnoreCase(codigoCupon.trim());
            if (optCupon.isPresent()) {
                Cupon cupon = optCupon.get();
                pedido.setCupon(cupon);
                descuento = cupon.getDescuento();
            }
        }
        pedido.setDescuento(descuento);

        // Total = subtotal + envío - descuento
        BigDecimal total = subtotal.add(envio).subtract(descuento);
        if (total.compareTo(BigDecimal.ZERO) < 0) total = BigDecimal.ZERO;
        pedido.setTotal(total);

        return repo.save(pedido);
    }

    /** Cambia el estado de un pedido. */
    @Transactional
    public void cambiarEstado(Integer id, EstadoPedido nuevoEstado) {
        Pedido pedido = repo.findById(id).orElseThrow(
                () -> new IllegalArgumentException("Pedido no encontrado"));
        pedido.setEstado(nuevoEstado);
        repo.save(pedido);
    }

    @Transactional
    public void eliminar(Integer id) {
        repo.deleteById(id);
        repo.flush();
    }

    // ----------- Reportes -----------

    public List<Pedido> reportePorMesAnio(int anio, int mes) {
        return repo.findByMesYAnio(anio, mes);
    }

    public List<Integer> aniosDisponibles() {
        return repo.findAniosConPedidos();
    }
}

