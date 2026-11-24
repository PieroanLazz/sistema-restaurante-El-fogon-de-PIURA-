package pe.elfogon.web.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "cupon")
public class Cupon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cupon")
    private Integer id;

    @NotBlank(message = "El código es obligatorio")
    @Size(max = 20, message = "Máximo 20 caracteres")
    @Column(name = "codigo", nullable = false, length = 20, unique = true)
    private String codigo;

    @Column(name = "descuento", nullable = false, precision = 8, scale = 2)
    private java.math.BigDecimal descuento;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public java.math.BigDecimal getDescuento() { return descuento; }
    public void setDescuento(java.math.BigDecimal descuento) { this.descuento = descuento; }
}

