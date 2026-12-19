package pe.elfogon.web.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Datos del restaurante que se usan en la carta pública, los comprobantes PDF
 * y el cálculo del envío. Solo existe una fila (id = 1).
 */
@Entity
@Table(name = "configuracion")
public class Configuracion {

    @Id
    @Column(name = "id_configuracion")
    private Integer id = 1;

    @NotBlank(message = "El nombre comercial es obligatorio")
    @Size(max = 100, message = "Máximo 100 caracteres")
    @Column(name = "nombre_comercial", nullable = false, length = 100)
    private String nombreComercial;

    @NotBlank(message = "La razón social es obligatoria")
    @Size(max = 120, message = "Máximo 120 caracteres")
    @Column(name = "razon_social", nullable = false, length = 120)
    private String razonSocial;

    @NotBlank(message = "El RUC es obligatorio")
    @Pattern(regexp = "\\d{11}", message = "El RUC debe tener 11 dígitos")
    @Column(name = "ruc", nullable = false, length = 11)
    private String ruc;

    @Size(max = 150, message = "Máximo 150 caracteres")
    @Column(name = "direccion", length = 150)
    private String direccion;

    @Size(max = 20, message = "Máximo 20 caracteres")
    @Column(name = "telefono", length = 20)
    private String telefono;

    @Email(message = "Ingresa un correo válido")
    @Size(max = 100, message = "Máximo 100 caracteres")
    @Column(name = "correo", length = 100)
    private String correo;

    @NotBlank(message = "El símbolo de moneda es obligatorio")
    @Size(max = 5, message = "Máximo 5 caracteres")
    @Column(name = "simbolo_moneda", nullable = false, length = 5)
    private String simboloMoneda = "S/";

    @NotNull(message = "El IGV es obligatorio")
    @DecimalMin(value = "0.00", message = "El IGV no puede ser negativo")
    @DecimalMax(value = "100.00", message = "El IGV no puede superar 100%")
    @Column(name = "igv", nullable = false, precision = 5, scale = 2)
    private BigDecimal igv = new BigDecimal("18.00");

    @NotNull(message = "El costo de envío es obligatorio")
    @DecimalMin(value = "0.00", message = "El envío no puede ser negativo")
    @DecimalMax(value = "999.99", message = "El envío es demasiado alto")
    @Column(name = "costo_envio", nullable = false, precision = 8, scale = 2)
    private BigDecimal costoEnvio = new BigDecimal("6.00");

    @NotBlank(message = "La serie de boleta es obligatoria")
    @Pattern(regexp = "[A-Za-z0-9]{4}", message = "La serie debe tener 4 letras o dígitos")
    @Column(name = "serie_boleta", nullable = false, length = 4)
    private String serieBoleta = "B001";

    @NotBlank(message = "La serie de factura es obligatoria")
    @Pattern(regexp = "[A-Za-z0-9]{4}", message = "La serie debe tener 4 letras o dígitos")
    @Column(name = "serie_factura", nullable = false, length = 4)
    private String serieFactura = "F001";

    @Size(max = 200, message = "Máximo 200 caracteres")
    @Column(name = "mensaje_pie", length = 200)
    private String mensajePie = "¡Gracias por su preferencia!";

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn = LocalDateTime.now();

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNombreComercial() { return nombreComercial; }
    public void setNombreComercial(String nombreComercial) { this.nombreComercial = nombreComercial; }
    public String getRazonSocial() { return razonSocial; }
    public void setRazonSocial(String razonSocial) { this.razonSocial = razonSocial; }
    public String getRuc() { return ruc; }
    public void setRuc(String ruc) { this.ruc = ruc; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getSimboloMoneda() { return simboloMoneda; }
    public void setSimboloMoneda(String simboloMoneda) { this.simboloMoneda = simboloMoneda; }
    public BigDecimal getIgv() { return igv; }
    public void setIgv(BigDecimal igv) { this.igv = igv; }
    public BigDecimal getCostoEnvio() { return costoEnvio; }
    public void setCostoEnvio(BigDecimal costoEnvio) { this.costoEnvio = costoEnvio; }
    public String getSerieBoleta() { return serieBoleta; }
    public void setSerieBoleta(String serieBoleta) { this.serieBoleta = serieBoleta; }
    public String getSerieFactura() { return serieFactura; }
    public void setSerieFactura(String serieFactura) { this.serieFactura = serieFactura; }
    public String getMensajePie() { return mensajePie; }
    public void setMensajePie(String mensajePie) { this.mensajePie = mensajePie; }
    public LocalDateTime getActualizadoEn() { return actualizadoEn; }
    public void setActualizadoEn(LocalDateTime actualizadoEn) { this.actualizadoEn = actualizadoEn; }
}
