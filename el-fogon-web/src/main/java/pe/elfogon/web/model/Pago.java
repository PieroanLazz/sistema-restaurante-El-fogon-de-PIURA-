package pe.elfogon.web.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Pago registrado para un pedido. Un pedido solo puede tener un pago
 * (si se necesita dividir el cobro, se registra como pagos separados en caja).
 */
@Entity
@Table(name = "pago")
public class Pago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pago")
    private Integer id;

    @OneToOne(optional = false)
    @JoinColumn(name = "id_pedido", nullable = false, unique = true)
    private Pedido pedido;

    @ManyToOne
    @JoinColumn(name = "id_usuario")
    private Usuario usuario;

    @ManyToOne
    @JoinColumn(name = "id_sesion_caja")
    private SesionCaja sesionCaja;

    @Enumerated(EnumType.STRING)
    @Column(name = "metodo", nullable = false)
    private MetodoPago metodo;

    @Column(name = "monto", nullable = false, precision = 8, scale = 2)
    private BigDecimal monto = BigDecimal.ZERO;

    @Column(name = "monto_recibido", precision = 8, scale = 2)
    private BigDecimal montoRecibido;

    @Column(name = "vuelto", nullable = false, precision = 8, scale = 2)
    private BigDecimal vuelto = BigDecimal.ZERO;

    @Column(name = "propina", nullable = false, precision = 8, scale = 2)
    private BigDecimal propina = BigDecimal.ZERO;

    @Column(name = "referencia", length = 60)
    private String referencia;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha = LocalDateTime.now();

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Pedido getPedido() { return pedido; }
    public void setPedido(Pedido pedido) { this.pedido = pedido; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public SesionCaja getSesionCaja() { return sesionCaja; }
    public void setSesionCaja(SesionCaja sesionCaja) { this.sesionCaja = sesionCaja; }
    public MetodoPago getMetodo() { return metodo; }
    public void setMetodo(MetodoPago metodo) { this.metodo = metodo; }
    public BigDecimal getMonto() { return monto; }
    public void setMonto(BigDecimal monto) { this.monto = monto; }
    public BigDecimal getMontoRecibido() { return montoRecibido; }
    public void setMontoRecibido(BigDecimal montoRecibido) { this.montoRecibido = montoRecibido; }
    public BigDecimal getVuelto() { return vuelto; }
    public void setVuelto(BigDecimal vuelto) { this.vuelto = vuelto; }
    public BigDecimal getPropina() { return propina; }
    public void setPropina(BigDecimal propina) { this.propina = propina; }
    public String getReferencia() { return referencia; }
    public void setReferencia(String referencia) { this.referencia = referencia; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }

    /** Monto total que ingresó por este pago (incluye propina). */
    public BigDecimal getTotalCobrado() {
        BigDecimal p = propina != null ? propina : BigDecimal.ZERO;
        return (monto != null ? monto : BigDecimal.ZERO).add(p);
    }
}
