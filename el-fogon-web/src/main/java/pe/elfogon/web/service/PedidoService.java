package pe.elfogon.web.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.elfogon.web.exception.ReglaNegocioException;
import pe.elfogon.web.model.*;
import pe.elfogon.web.repository.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class PedidoService {

    /** Pedidos que aún requieren atención de cocina / salón. */
    public static final List<EstadoPedido> ESTADOS_ACTIVOS =
            List.of(EstadoPedido.RECIBIDO, EstadoPedido.EN_PREPARACION, EstadoPedido.LISTO, EstadoPedido.EN_CAMINO);

    /** Pedidos que mantienen una mesa ocupada. */
    public static final List<EstadoPedido> ESTADOS_QUE_OCUPAN_MESA =
            List.of(EstadoPedido.RECIBIDO, EstadoPedido.EN_PREPARACION, EstadoPedido.LISTO, EstadoPedido.EN_CAMINO);

    private static final int CANTIDAD_MAXIMA_POR_PLATO = 99;
    private static final String ALFABETO_CODIGO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final PedidoRepository repo;
    private final ClienteRepository clientes;
    private final PlatoRepository platos;
    private final MesaRepository mesas;
    private final ConfiguracionService configuracion;
    private final CuponService cupones;

    public PedidoService(PedidoRepository repo, ClienteRepository clientes, PlatoRepository platos,
                         MesaRepository mesas, ConfiguracionService configuracion, CuponService cupones) {
        this.repo = repo;
        this.clientes = clientes;
        this.platos = platos;
        this.mesas = mesas;
        this.configuracion = configuracion;
        this.cupones = cupones;
    }

    // ---------------- Consultas ----------------

    public List<Pedido> listar(EstadoPedido estado) {
        return estado == null ? repo.findAllByOrderByFechaDesc()
                              : repo.findByEstadoOrderByFechaDesc(estado);
    }

    public List<Pedido> listarPorModalidad(Modalidad modalidad) {
        return repo.findByModalidadOrderByFechaDesc(modalidad);
    }

    /** Pedidos activos ordenados del más antiguo al más reciente (ideal para cocina). */
    public List<Pedido> listarActivos() {
        return repo.findByEstadoInOrderByFechaAsc(ESTADOS_ACTIVOS);
    }

    public List<Pedido> ultimos() { return repo.findTop5ByOrderByFechaDesc(); }

    public Optional<Pedido> buscar(Integer id) { return repo.findById(id); }

    public Optional<Pedido> buscarPorCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) return Optional.empty();
        return repo.findByCodigoIgnoreCase(codigo.trim());
    }

    public long contarPorEstado(EstadoPedido estado) { return repo.countByEstado(estado); }

    public long contarActivos() { return repo.countByEstadoIn(ESTADOS_ACTIVOS); }

    /** Pedidos creados hoy (de cualquier estado). */
    public List<Pedido> pedidosDeHoy() {
        LocalDateTime inicio = LocalDateTime.now().toLocalDate().atStartOfDay();
        return repo.findByFechaGreaterThanEqualAndFechaLessThanOrderByFechaDesc(inicio, inicio.plusDays(1));
    }

    /** Pedido activo de una mesa, si existe. */
    public Optional<Pedido> pedidoActivoDeMesa(Integer idMesa) {
        return repo.findByMesaIdAndEstadoInOrderByFechaDesc(idMesa, ESTADOS_QUE_OCUPAN_MESA)
                .stream().findFirst();
    }

    /** Transiciones de estado válidas según el estado actual y la modalidad. */
    public List<EstadoPedido> transicionesPermitidas(Pedido p) {
        EstadoPedido actual = p.getEstado();
        if (actual == null) return List.of();
        return switch (actual) {
            case RECIBIDO -> List.of(EstadoPedido.EN_PREPARACION, EstadoPedido.CANCELADO);
            case EN_PREPARACION -> List.of(EstadoPedido.LISTO, EstadoPedido.CANCELADO);
            case LISTO -> {
                List<EstadoPedido> opciones = new ArrayList<>();
                if (p.getModalidad() == Modalidad.DELIVERY) opciones.add(EstadoPedido.EN_CAMINO);
                if (p.isPagado()) opciones.add(EstadoPedido.ENTREGADO);
                opciones.add(EstadoPedido.CANCELADO);
                yield opciones;
            }
            case EN_CAMINO -> p.isPagado()
                    ? List.of(EstadoPedido.ENTREGADO)
                    : List.of();
            case ENTREGADO, CANCELADO -> List.of();
        };
    }

    // ---------------- Registro ----------------

    /**
     * Registra un pedido (POS, mesa o web) con sus platos, cupón y totales calculados.
     *
     * @param origen "POS" o "WEB"
     */
    @Transactional
    public Pedido registrar(Integer idCliente, Integer idMesa, Modalidad modalidad, String direccion,
                            String codigoCupon, String notas, List<Integer> idPlatos, List<Integer> cantidades,
                            String origen, String metodoPagoPreferido) {
        if (modalidad == null) {
            throw new ReglaNegocioException("Selecciona la modalidad del pedido.");
        }

        Cliente cliente = null;
        if (idCliente != null) {
            cliente = clientes.findById(idCliente)
                    .orElseThrow(() -> new ReglaNegocioException("El cliente seleccionado no existe."));
        }
        if (modalidad != Modalidad.MESA && cliente == null) {
            throw new ReglaNegocioException("Selecciona un cliente para pedidos de delivery o recojo.");
        }

        Mesa mesa = null;
        if (modalidad == Modalidad.MESA) {
            if (idMesa == null) {
                throw new ReglaNegocioException("Selecciona la mesa para el pedido en salón.");
            }
            mesa = mesas.findById(idMesa)
                    .orElseThrow(() -> new ReglaNegocioException("La mesa seleccionada no existe."));
            if (!mesa.isActivo()) {
                throw new ReglaNegocioException("La mesa " + mesa.getEtiqueta() + " está inactiva.");
            }
            Optional<Pedido> activo = pedidoActivoDeMesa(mesa.getId());
            if (activo.isPresent()) {
                throw new ReglaNegocioException("La " + mesa.getEtiqueta() + " ya tiene el pedido #"
                        + activo.get().getId() + " activo. Agrega los platos a ese pedido o cóbralo primero.");
            }
        }

        String dir = limpiarONull(direccion);
        if (modalidad == Modalidad.DELIVERY && dir == null) {
            throw new ReglaNegocioException("Ingresa la dirección de entrega para el delivery.");
        }
        if (modalidad != Modalidad.DELIVERY) dir = null;

        LocalDateTime ahora = LocalDateTime.now();
        Pedido pedido = new Pedido();
        pedido.setCodigo(generarCodigoUnico());
        pedido.setCliente(cliente);
        pedido.setMesa(mesa);
        pedido.setModalidad(modalidad);
        pedido.setDireccion(dir);
        pedido.setNotas(limpiarONull(notas));
        pedido.setOrigen("WEB".equalsIgnoreCase(origen) ? "WEB" : "POS");
        pedido.setMetodoPagoPreferido(limpiarONull(metodoPagoPreferido));
        pedido.setFecha(ahora);
        pedido.setEstado(EstadoPedido.RECIBIDO);
        pedido.setPagado(false);

        Map<Integer, Integer> cantidadesPorPlato = normalizarCantidades(idPlatos, cantidades);
        if (cantidadesPorPlato.isEmpty()) {
            throw new ReglaNegocioException("Agrega al menos un plato al pedido.");
        }
        for (Map.Entry<Integer, Integer> e : cantidadesPorPlato.entrySet()) {
            Plato plato = platos.findById(e.getKey())
                    .orElseThrow(() -> new ReglaNegocioException("Uno de los platos seleccionados ya no existe."));
            if (!plato.isDisponible()) {
                throw new ReglaNegocioException("El plato '" + plato.getNombre() + "' no está disponible.");
            }
            DetallePedido det = new DetallePedido();
            det.setPedido(pedido);
            det.setPlato(plato);
            det.setCantidad(e.getValue());
            det.setPrecioUnitario(plato.getPrecio());
            pedido.getDetalles().add(det);
        }

        recalcularTotales(pedido, codigoCupon, ahora, true);
        return repo.save(pedido);
    }

    /**
     * Agrega más platos a un pedido abierto (mismo pedido de mesa) y recalcula totales.
     */
    @Transactional
    public Pedido agregarItems(Integer pedidoId, List<Integer> idPlatos, List<Integer> cantidades) {
        Pedido pedido = repo.findById(pedidoId)
                .orElseThrow(() -> new ReglaNegocioException("El pedido no existe."));
        if (pedido.getEstado() == EstadoPedido.ENTREGADO || pedido.getEstado() == EstadoPedido.CANCELADO) {
            throw new ReglaNegocioException("No se pueden agregar platos a un pedido entregado o cancelado.");
        }
        if (pedido.isPagado()) {
            throw new ReglaNegocioException("El pedido ya fue pagado. Registra un pedido nuevo si deseas agregar más platos.");
        }
        Map<Integer, Integer> cantidadesPorPlato = normalizarCantidades(idPlatos, cantidades);
        if (cantidadesPorPlato.isEmpty()) {
            throw new ReglaNegocioException("Indica al menos un plato con cantidad mayor a 0.");
        }

        for (Map.Entry<Integer, Integer> e : cantidadesPorPlato.entrySet()) {
            Plato plato = platos.findById(e.getKey())
                    .orElseThrow(() -> new ReglaNegocioException("Uno de los platos seleccionados ya no existe."));
            if (!plato.isDisponible()) {
                throw new ReglaNegocioException("El plato '" + plato.getNombre() + "' no está disponible.");
            }
            DetallePedido existente = pedido.getDetalles().stream()
                    .filter(d -> d.getPlato() != null && d.getPlato().getId().equals(plato.getId()))
                    .findFirst().orElse(null);
            if (existente != null) {
                int nuevaCantidad = existente.getCantidad() + e.getValue();
                if (nuevaCantidad > CANTIDAD_MAXIMA_POR_PLATO) {
                    throw new ReglaNegocioException("La cantidad máxima por plato es " + CANTIDAD_MAXIMA_POR_PLATO + ".");
                }
                existente.setCantidad(nuevaCantidad);
            } else {
                DetallePedido det = new DetallePedido();
                det.setPedido(pedido);
                det.setPlato(plato);
                det.setCantidad(e.getValue());
                det.setPrecioUnitario(plato.getPrecio());
                pedido.getDetalles().add(det);
            }
        }
        LocalDateTime ahora = LocalDateTime.now();
        String codigoCupon = pedido.getCupon() != null ? pedido.getCupon().getCodigo() : null;
        recalcularTotales(pedido, codigoCupon, ahora, false);
        return repo.save(pedido);
    }

    // ---------------- Estados ----------------

    /** Cambia el estado validando transiciones, pago y modalidad. */
    @Transactional
    public Pedido cambiarEstado(Integer id, EstadoPedido nuevoEstado) {
        if (nuevoEstado == null) {
            throw new ReglaNegocioException("Selecciona el nuevo estado del pedido.");
        }
        Pedido pedido = repo.findById(id)
                .orElseThrow(() -> new ReglaNegocioException("El pedido no existe."));
        EstadoPedido actual = pedido.getEstado();
        if (actual == nuevoEstado) return pedido;

        if (nuevoEstado == EstadoPedido.EN_CAMINO && pedido.getModalidad() != Modalidad.DELIVERY) {
            throw new ReglaNegocioException("Solo los pedidos de delivery pueden pasar a 'En camino'.");
        }
        if (nuevoEstado == EstadoPedido.CANCELADO && pedido.isPagado()) {
            throw new ReglaNegocioException("No se puede cancelar un pedido que ya fue pagado.");
        }
        if (nuevoEstado == EstadoPedido.ENTREGADO && !pedido.isPagado()) {
            throw new ReglaNegocioException("Primero registra el pago del pedido antes de marcarlo como entregado.");
        }
        boolean permitido = switch (actual) {
            case RECIBIDO -> nuevoEstado == EstadoPedido.EN_PREPARACION || nuevoEstado == EstadoPedido.CANCELADO;
            case EN_PREPARACION -> nuevoEstado == EstadoPedido.LISTO || nuevoEstado == EstadoPedido.CANCELADO;
            case LISTO -> nuevoEstado == EstadoPedido.EN_CAMINO || nuevoEstado == EstadoPedido.ENTREGADO
                    || nuevoEstado == EstadoPedido.CANCELADO;
            case EN_CAMINO -> nuevoEstado == EstadoPedido.ENTREGADO;
            case ENTREGADO, CANCELADO -> false;
        };
        if (!permitido) {
            throw new ReglaNegocioException("No se puede cambiar el pedido de '" + actual.getEtiqueta()
                    + "' a '" + nuevoEstado.getEtiqueta() + "'.");
        }
        pedido.setEstado(nuevoEstado);
        return repo.save(pedido);
    }

    @Transactional
    public void eliminar(Integer id) {
        Pedido pedido = repo.findById(id)
                .orElseThrow(() -> new ReglaNegocioException("El pedido no existe."));
        if (pedido.isPagado()) {
            throw new ReglaNegocioException("No se puede eliminar un pedido pagado. Puedes consultarlo en los reportes.");
        }
        repo.delete(pedido);
        repo.flush();
    }

    // ---------------- Cálculo de totales ----------------

    /**
     * Recalcula subtotal, envío, descuento y total del pedido.
     * @param estricto si true, un cupón inválido lanza error; si false, se descarta el cupón.
     */
    private void recalcularTotales(Pedido pedido, String codigoCupon, LocalDateTime momento, boolean estricto) {
        BigDecimal subtotal = BigDecimal.ZERO;
        for (DetallePedido d : pedido.getDetalles()) {
            subtotal = subtotal.add(d.getSubtotalLinea());
        }
        subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);

        Configuracion config = configuracion.obtener();
        BigDecimal envio = BigDecimal.ZERO;
        if (pedido.getModalidad() == Modalidad.DELIVERY) {
            envio = config.getCostoEnvio() != null ? config.getCostoEnvio() : BigDecimal.ZERO;
        }
        envio = envio.setScale(2, RoundingMode.HALF_UP);

        Cupon cupon = null;
        BigDecimal descuento = BigDecimal.ZERO;
        if (codigoCupon != null && !codigoCupon.isBlank()) {
            try {
                CuponService.ResultadoCupon res = cupones.evaluar(codigoCupon, subtotal, momento);
                cupon = res.cupon();
                descuento = res.descuento();
            } catch (ReglaNegocioException ex) {
                if (estricto) throw ex;
                // Al agregar platos, si el cupón dejó de ser válido se retira sin bloquear el pedido.
                cupon = null;
                descuento = BigDecimal.ZERO;
            }
        }

        BigDecimal total = subtotal.add(envio).subtract(descuento).setScale(2, RoundingMode.HALF_UP);
        if (total.compareTo(BigDecimal.ZERO) < 0) total = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        pedido.setCupon(cupon);
        pedido.setSubtotal(subtotal);
        pedido.setEnvio(envio);
        pedido.setDescuento(descuento.setScale(2, RoundingMode.HALF_UP));
        pedido.setTotal(total);
    }

    /** Une platos repetidos en un solo mapa Plato → Cantidad y valida cantidades. */
    private Map<Integer, Integer> normalizarCantidades(List<Integer> idPlatos, List<Integer> cantidades) {
        Map<Integer, Integer> mapa = new LinkedHashMap<>();
        if (idPlatos == null || cantidades == null) return mapa;
        for (int i = 0; i < idPlatos.size(); i++) {
            Integer idPlato = idPlatos.get(i);
            if (idPlato == null) continue;
            Integer cant = i < cantidades.size() ? cantidades.get(i) : null;
            if (cant == null || cant <= 0) continue;
            if (cant > CANTIDAD_MAXIMA_POR_PLATO) {
                throw new ReglaNegocioException("La cantidad máxima por plato es " + CANTIDAD_MAXIMA_POR_PLATO + ".");
            }
            int acumulada = mapa.getOrDefault(idPlato, 0) + cant;
            if (acumulada > CANTIDAD_MAXIMA_POR_PLATO) {
                throw new ReglaNegocioException("La cantidad máxima por plato es " + CANTIDAD_MAXIMA_POR_PLATO + ".");
            }
            mapa.put(idPlato, acumulada);
        }
        return mapa;
    }

    private String generarCodigoUnico() {
        for (int intento = 0; intento < 25; intento++) {
            StringBuilder sb = new StringBuilder("P-");
            for (int i = 0; i < 8; i++) {
                sb.append(ALFABETO_CODIGO.charAt(RANDOM.nextInt(ALFABETO_CODIGO.length())));
            }
            String codigo = sb.toString();
            if (!repo.existsByCodigoIgnoreCase(codigo)) return codigo;
        }
        throw new IllegalStateException("No se pudo generar un código único para el pedido.");
    }

    private String limpiarONull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
