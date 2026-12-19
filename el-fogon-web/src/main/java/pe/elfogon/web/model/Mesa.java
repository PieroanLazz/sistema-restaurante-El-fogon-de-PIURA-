package pe.elfogon.web.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Mesa física del restaurante, ubicada en una zona. */
@Entity
@Table(name = "mesa", uniqueConstraints = @UniqueConstraint(columnNames = {"id_zona", "numero"}))
public class Mesa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_mesa")
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_zona", nullable = false)
    private Zona zona;

    @NotNull(message = "El número de mesa es obligatorio")
    @Min(value = 1, message = "El número de mesa debe ser mayor a 0")
    @Max(value = 99, message = "Máximo 99 mesas por zona")
    @Column(name = "numero", nullable = false)
    private Integer numero;

    @NotNull(message = "La capacidad es obligatoria")
    @Min(value = 1, message = "La capacidad mínima es 1")
    @Max(value = 50, message = "La capacidad máxima es 50")
    @Column(name = "capacidad", nullable = false)
    private Integer capacidad = 4;

    @Column(name = "activo", nullable = false)
    private boolean activo = true;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Zona getZona() { return zona; }
    public void setZona(Zona zona) { this.zona = zona; }
    public Integer getNumero() { return numero; }
    public void setNumero(Integer numero) { this.numero = numero; }
    public Integer getCapacidad() { return capacidad; }
    public void setCapacidad(Integer capacidad) { this.capacidad = capacidad; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    /** Nombre legible: "Mesa 2 · Terraza". */
    public String getEtiqueta() {
        String z = zona != null ? zona.getNombre() : "";
        return "Mesa " + numero + (z.isBlank() ? "" : " · " + z);
    }
}
