package pe.elfogon.web.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "pedido")
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pedido")
    private Integer id;

    /** Código público para que el cliente siga su pedido (ej. P-7K2M9QXA). */
    @Column(name = "codigo", nullable = false, length = 12, unique = true)
    private String codigo;

    @ManyToOne
    @JoinColumn(name = "id_cliente")
    private Cliente cliente;

    @ManyToOne
    @JoinColumn(name = "id_mesa")
    private Mesa mesa;

    @ManyToOne
    @JoinColumn(name = "id_cupon")
    private Cupon cupon;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha = LocalDateTime.now();

    @NotNull(message = "Selecciona una modalidad")
    @Enumerated(EnumType.STRING)
    @Column(name = "modalidad", nullable = false)
    private Modalidad modalidad;

    @Size(max = 150, message = "Máximo 150 caracteres")
    @Column(name = "direccion", length = 150)
    private String direccion;

    @Size(max = 300, message = "Máximo 300 caracteres")
    @Column(name = "notas", length = 300)
    private String notas;

    @Column(name = "metodo_pago_preferido", length = 20)
    private String metodoPagoPreferido;

    @Column(name = "subtotal", nullable = false, precision = 8, scale = 2)
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(name = "envio", nullable = false, precision = 8, scale = 2)
    private BigDecimal envio = BigDecimal.ZERO;

    @Column(name = "descuento", nullable = false, precision = 8, scale = 2)
    private BigDecimal descuento = BigDecimal.ZERO;

    @Column(name = "total", nullable = false, precision = 8, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @NotNull(message = "Selecciona un estado")
    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false)
    private EstadoPedido estado = EstadoPedido.RECIBIDO;

    /** POS (mostrador/mozo) o WEB (pedido en línea). */
    @Column(name = "origen", nullable = false, length = 10)
    private String origen = "POS";

    @Column(name = "pagado", nullable = false)
    private boolean pagado = false;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<DetallePedido> detalles = new ArrayList<>();

    // ---------- Getters & Setters ----------
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }
    public Mesa getMesa() { return mesa; }
    public void setMesa(Mesa mesa) { this.mesa = mesa; }
    public Cupon getCupon() { return cupon; }
    public void setCupon(Cupon cupon) { this.cupon = cupon; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
    public Modalidad getModalidad() { return modalidad; }
    public void setModalidad(Modalidad modalidad) { this.modalidad = modalidad; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public String getNotas() { return notas; }
    public void setNotas(String notas) { this.notas = notas; }
    public String getMetodoPagoPreferido() { return metodoPagoPreferido; }
    public void setMetodoPagoPreferido(String metodoPagoPreferido) { this.metodoPagoPreferido = metodoPagoPreferido; }
    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
    public BigDecimal getEnvio() { return envio; }
    public void setEnvio(BigDecimal envio) { this.envio = envio; }
    public BigDecimal getDescuento() { return descuento; }
    public void setDescuento(BigDecimal descuento) { this.descuento = descuento; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public EstadoPedido getEstado() { return estado; }
    public void setEstado(EstadoPedido estado) { this.estado = estado; }
    public String getOrigen() { return origen; }
    public void setOrigen(String origen) { this.origen = origen; }
    public boolean isPagado() { return pagado; }
    public void setPagado(boolean pagado) { this.pagado = pagado; }
    public List<DetallePedido> getDetalles() { return detalles; }
    public void setDetalles(List<DetallePedido> detalles) { this.detalles = detalles; }

    /** Tipo de comprobante sugerido: factura desde S/ 700, boleta en caso contrario. */
    public String getTipoComprobante() {
        return total != null && total.compareTo(BigDecimal.valueOf(700)) >= 0 ? "FACTURA" : "BOLETA";
    }

    /** Cantidad total de platos del pedido. */
    public int getCantidadPlatos() {
        return detalles.stream().mapToInt(d -> d.getCantidad() != null ? d.getCantidad() : 0).sum();
    }
}
