package pe.elfogon.web.service;

import org.springframework.stereotype.Service;
import pe.elfogon.web.model.*;
import pe.elfogon.web.repository.DetallePedidoRepository;
import pe.elfogon.web.repository.PagoRepository;
import pe.elfogon.web.repository.PedidoRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class ReporteService {

    private static final DateTimeFormatter FMT_FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FMT_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final PedidoRepository pedidos;
    private final PagoRepository pagos;
    private final DetallePedidoRepository detalles;

    public ReporteService(PedidoRepository pedidos, PagoRepository pagos, DetallePedidoRepository detalles) {
        this.pedidos = pedidos;
        this.pagos = pagos;
        this.detalles = detalles;
    }

    /** Reporte de ventas de un rango de fechas (ambas inclusive). */
    public ReporteVentas generar(LocalDate desde, LocalDate hasta) {
        if (desde == null) desde = LocalDate.now().withDayOfMonth(1);
        if (hasta == null) hasta = LocalDate.now();
        if (desde.isAfter(hasta)) {
            LocalDate tmp = desde;
            desde = hasta;
            hasta = tmp;
        }
        LocalDateTime inicio = desde.atStartOfDay();
        LocalDateTime finExclusivo = hasta.plusDays(1).atStartOfDay();

        // Los pedidos se filtran por fecha [inicio, finExclusivo).
        List<Pedido> enRango = pedidos.findByFechaGreaterThanEqualAndFechaLessThanOrderByFechaDesc(inicio, finExclusivo);
        List<Pago> pagosRango = pagos.listarPorRango(inicio, finExclusivo);

        List<Pedido> ventas = enRango.stream()
                .filter(p -> p.isPagado() && p.getEstado() != EstadoPedido.CANCELADO)
                .toList();

        BigDecimal totalVentas = ventas.stream().map(Pedido::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        int cantidadVentas = ventas.size();
        BigDecimal ticketPromedio = cantidadVentas == 0 ? BigDecimal.ZERO
                : totalVentas.divide(BigDecimal.valueOf(cantidadVentas), 2, RoundingMode.HALF_UP);
        long cancelados = enRango.stream().filter(p -> p.getEstado() == EstadoPedido.CANCELADO).count();

        // ---- Ventas por día (se completan todos los días del rango) ----
        Map<LocalDate, BigDecimal> totalPorDia = new TreeMap<>();
        Map<LocalDate, Integer> cantidadPorDia = new TreeMap<>();
        for (LocalDate d = desde; !d.isAfter(hasta); d = d.plusDays(1)) {
            totalPorDia.put(d, BigDecimal.ZERO);
            cantidadPorDia.put(d, 0);
        }
        for (Pedido p : ventas) {
            LocalDate d = p.getFecha().toLocalDate();
            totalPorDia.merge(d, p.getTotal(), BigDecimal::add);
            cantidadPorDia.merge(d, 1, Integer::sum);
        }
        List<DiaVenta> porDia = new ArrayList<>();
        for (Map.Entry<LocalDate, BigDecimal> e : totalPorDia.entrySet()) {
            porDia.add(new DiaVenta(e.getKey(), cantidadPorDia.get(e.getKey()), e.getValue().setScale(2, RoundingMode.HALF_UP)));
        }

        // ---- Ventas por modalidad ----
        Map<Modalidad, BigDecimal> totalPorModalidad = new EnumMap<>(Modalidad.class);
        Map<Modalidad, Integer> cantidadPorModalidad = new EnumMap<>(Modalidad.class);
        for (Modalidad m : Modalidad.values()) {
            totalPorModalidad.put(m, BigDecimal.ZERO);
            cantidadPorModalidad.put(m, 0);
        }
        for (Pedido p : ventas) {
            totalPorModalidad.merge(p.getModalidad(), p.getTotal(), BigDecimal::add);
            cantidadPorModalidad.merge(p.getModalidad(), 1, Integer::sum);
        }
        List<TotalModalidad> porModalidad = new ArrayList<>();
        for (Modalidad m : Modalidad.values()) {
            porModalidad.add(new TotalModalidad(m, cantidadPorModalidad.get(m),
                    totalPorModalidad.get(m).setScale(2, RoundingMode.HALF_UP)));
        }

        // ---- Cobros por método de pago ----
        Map<MetodoPago, BigDecimal> montoPorMetodo = new EnumMap<>(MetodoPago.class);
        Map<MetodoPago, BigDecimal> propinaPorMetodo = new EnumMap<>(MetodoPago.class);
        Map<MetodoPago, Integer> cantidadPorMetodo = new EnumMap<>(MetodoPago.class);
        for (Pago p : pagosRango) {
            BigDecimal monto = p.getMonto() != null ? p.getMonto() : BigDecimal.ZERO;
            BigDecimal propina = p.getPropina() != null ? p.getPropina() : BigDecimal.ZERO;
            montoPorMetodo.merge(p.getMetodo(), monto, BigDecimal::add);
            propinaPorMetodo.merge(p.getMetodo(), propina, BigDecimal::add);
            cantidadPorMetodo.merge(p.getMetodo(), 1, Integer::sum);
        }
        List<TotalMetodo> porMetodo = new ArrayList<>();
        for (MetodoPago m : MetodoPago.values()) {
            if (cantidadPorMetodo.getOrDefault(m, 0) == 0) continue;
            porMetodo.add(new TotalMetodo(m, cantidadPorMetodo.get(m),
                    montoPorMetodo.get(m).setScale(2, RoundingMode.HALF_UP),
                    propinaPorMetodo.get(m).setScale(2, RoundingMode.HALF_UP)));
        }
        BigDecimal totalPropinas = pagosRango.stream()
                .map(p -> p.getPropina() != null ? p.getPropina() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);

        // ---- Platos más vendidos ----
        List<PlatoVendido> topPlatos = new ArrayList<>();
        for (Object[] fila : detalles.topPlatos(inicio, finExclusivo, EstadoPedido.CANCELADO)) {
            String nombre = (String) fila[0];
            long unidades = ((Number) fila[1]).longValue();
            BigDecimal importe = fila[2] instanceof BigDecimal b ? b : new BigDecimal(fila[2].toString());
            topPlatos.add(new PlatoVendido(nombre, unidades, importe.setScale(2, RoundingMode.HALF_UP)));
            if (topPlatos.size() == 10) break;
        }

        return new ReporteVentas(desde, hasta, totalVentas, cantidadVentas, ticketPromedio,
                enRango.size(), cancelados, totalPropinas, enRango, porDia, porModalidad, porMetodo, topPlatos);
    }

    /** Exporta los pedidos del rango en CSV (separado por punto y coma para Excel en español). */
    public String csv(ReporteVentas r) {
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("Codigo;Fecha;Cliente;Modalidad;Estado;Pagado;Subtotal;Envio;Descuento;Total\n");
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        for (Pedido p : r.getPedidos()) {
            sb.append(csvCampo(p.getCodigo())).append(';')
              .append(fmt.format(p.getFecha())).append(';')
              .append(csvCampo(p.getCliente() != null ? p.getCliente().getNombre() : "Cliente en mesa")).append(';')
              .append(p.getModalidad().getEtiqueta()).append(';')
              .append(p.getEstado().getEtiqueta()).append(';')
              .append(p.isPagado() ? "SI" : "NO").append(';')
              .append(p.getSubtotal().toPlainString()).append(';')
              .append(p.getEnvio().toPlainString()).append(';')
              .append(p.getDescuento().toPlainString()).append(';')
              .append(p.getTotal().toPlainString()).append('\n');
        }
        return sb.toString();
    }

    private String csvCampo(String s) {
        if (s == null) return "";
        String limpio = s.replace("\"", "\"\"");
        if (limpio.contains(";") || limpio.contains("\"") || limpio.contains("\n")) {
            return "\"" + limpio + "\"";
        }
        return limpio;
    }

    // ==================== Clases de resultado (POJO para Thymeleaf) ====================

    public static class ReporteVentas {
        private final LocalDate desde, hasta;
        private final BigDecimal totalVentas, ticketPromedio, totalPropinas;
        private final int cantidadVentas;
        private final int totalPedidos;
        private final long pedidosCancelados;
        private final List<Pedido> pedidos;
        private final List<DiaVenta> porDia;
        private final List<TotalModalidad> porModalidad;
        private final List<TotalMetodo> porMetodo;
        private final List<PlatoVendido> topPlatos;

        public ReporteVentas(LocalDate desde, LocalDate hasta, BigDecimal totalVentas, int cantidadVentas,
                             BigDecimal ticketPromedio, int totalPedidos, long pedidosCancelados,
                             BigDecimal totalPropinas, List<Pedido> pedidos, List<DiaVenta> porDia,
                             List<TotalModalidad> porModalidad, List<TotalMetodo> porMetodo,
                             List<PlatoVendido> topPlatos) {
            this.desde = desde; this.hasta = hasta; this.totalVentas = totalVentas;
            this.cantidadVentas = cantidadVentas; this.ticketPromedio = ticketPromedio;
            this.totalPedidos = totalPedidos; this.pedidosCancelados = pedidosCancelados;
            this.totalPropinas = totalPropinas; this.pedidos = pedidos; this.porDia = porDia;
            this.porModalidad = porModalidad; this.porMetodo = porMetodo; this.topPlatos = topPlatos;
        }

        public LocalDate getDesde() { return desde; }
        public LocalDate getHasta() { return hasta; }
        public BigDecimal getTotalVentas() { return totalVentas; }
        public int getCantidadVentas() { return cantidadVentas; }
        public BigDecimal getTicketPromedio() { return ticketPromedio; }
        public int getTotalPedidos() { return totalPedidos; }
        public long getPedidosCancelados() { return pedidosCancelados; }
        public BigDecimal getTotalPropinas() { return totalPropinas; }
        public List<Pedido> getPedidos() { return pedidos; }
        public List<DiaVenta> getPorDia() { return porDia; }
        public List<TotalModalidad> getPorModalidad() { return porModalidad; }
        public List<TotalMetodo> getPorMetodo() { return porMetodo; }
        public List<PlatoVendido> getTopPlatos() { return topPlatos; }
    }

    public static class DiaVenta {
        private final LocalDate fecha;
        private final int cantidad;
        private final BigDecimal total;
        public DiaVenta(LocalDate fecha, int cantidad, BigDecimal total) {
            this.fecha = fecha; this.cantidad = cantidad; this.total = total;
        }
        public LocalDate getFecha() { return fecha; }
        public int getCantidad() { return cantidad; }
        public BigDecimal getTotal() { return total; }
    }

    public static class TotalModalidad {
        private final Modalidad modalidad;
        private final int cantidad;
        private final BigDecimal total;
        public TotalModalidad(Modalidad modalidad, int cantidad, BigDecimal total) {
            this.modalidad = modalidad; this.cantidad = cantidad; this.total = total;
        }
        public Modalidad getModalidad() { return modalidad; }
        public int getCantidad() { return cantidad; }
        public BigDecimal getTotal() { return total; }
    }

    public static class TotalMetodo {
        private final MetodoPago metodo;
        private final int cantidad;
        private final BigDecimal total;
        private final BigDecimal propinas;
        public TotalMetodo(MetodoPago metodo, int cantidad, BigDecimal total, BigDecimal propinas) {
            this.metodo = metodo; this.cantidad = cantidad; this.total = total; this.propinas = propinas;
        }
        public MetodoPago getMetodo() { return metodo; }
        public int getCantidad() { return cantidad; }
        public BigDecimal getTotal() { return total; }
        public BigDecimal getPropinas() { return propinas; }
    }

    public static class PlatoVendido {
        private final String nombre;
        private final long unidades;
        private final BigDecimal importe;
        public PlatoVendido(String nombre, long unidades, BigDecimal importe) {
            this.nombre = nombre; this.unidades = unidades; this.importe = importe;
        }
        public String getNombre() { return nombre; }
        public long getUnidades() { return unidades; }
        public BigDecimal getImporte() { return importe; }
    }
}
