package pe.elfogon.web.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "cupon")
public class Cupon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cupon")
    private Integer id;

    @NotBlank(message = "El código es obligatorio")
    @Size(max = 20, message = "Máximo 20 caracteres")
    @Pattern(regexp = "[A-Za-z0-9_-]+", message = "Solo letras, números, guion o guion bajo")
    @Column(name = "codigo", nullable = false, length = 20, unique = true)
    private String codigo;

    @NotNull(message = "El descuento es obligatorio")
    @DecimalMin(value = "0.01", message = "El descuento debe ser mayor a 0")
    @DecimalMax(value = "999.99", message = "El descuento es demasiado alto")
    @Column(name = "descuento", nullable = false, precision = 8, scale = 2)
    private BigDecimal descuento;

    @NotNull(message = "Selecciona el tipo de descuento")
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false)
    private TipoCupon tipo = TipoCupon.MONTO_FIJO;

    @NotNull(message = "El monto mínimo es obligatorio")
    @DecimalMin(value = "0.00", message = "El monto mínimo no puede ser negativo")
    @Column(name = "monto_minimo", nullable = false, precision = 8, scale = 2)
    private BigDecimal montoMinimo = BigDecimal.ZERO;

    @DecimalMin(value = "0.01", message = "El tope debe ser mayor a 0")
    @Column(name = "descuento_maximo", precision = 8, scale = 2)
    private BigDecimal descuentoMaximo;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @Column(name = "fecha_inicio")
    private LocalDate fechaInicio;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @Column(name = "fecha_fin")
    private LocalDate fechaFin;

    @Min(value = 1, message = "El límite de usos debe ser al menos 1")
    @Column(name = "usos_maximos")
    private Integer usosMaximos;

    @Column(name = "usos", nullable = false)
    private int usos = 0;

    @Column(name = "activo", nullable = false)
    private boolean activo = true;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public BigDecimal getDescuento() { return descuento; }
    public void setDescuento(BigDecimal descuento) { this.descuento = descuento; }
    public TipoCupon getTipo() { return tipo; }
    public void setTipo(TipoCupon tipo) { this.tipo = tipo; }
    public BigDecimal getMontoMinimo() { return montoMinimo; }
    public void setMontoMinimo(BigDecimal montoMinimo) { this.montoMinimo = montoMinimo; }
    public BigDecimal getDescuentoMaximo() { return descuentoMaximo; }
    public void setDescuentoMaximo(BigDecimal descuentoMaximo) { this.descuentoMaximo = descuentoMaximo; }
    public LocalDate getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(LocalDate fechaInicio) { this.fechaInicio = fechaInicio; }
    public LocalDate getFechaFin() { return fechaFin; }
    public void setFechaFin(LocalDate fechaFin) { this.fechaFin = fechaFin; }
    public Integer getUsosMaximos() { return usosMaximos; }
    public void setUsosMaximos(Integer usosMaximos) { this.usosMaximos = usosMaximos; }
    public int getUsos() { return usos; }
    public void setUsos(int usos) { this.usos = usos; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    /** Texto corto del descuento para tablas: "S/ 5.00" o "10 %". */
    public String getResumenDescuento() {
        if (tipo == TipoCupon.PORCENTAJE) {
            return descuento.stripTrailingZeros().toPlainString() + " %";
        }
        return "S/ " + descuento.toPlainString();
    }
}
