package pe.elfogon.web.model;

import jakarta.persistence.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Objects;

/**
 * Clave primaria compuesta (id_pedido, id_plato).
 */
@Embeddable
public class DetallePedidoId implements Serializable {
    @Column(name = "id_pedido")
    private Integer idPedido;

    @Column(name = "id_plato")
    private Integer idPlato;

    public DetallePedidoId() {}
    public DetallePedidoId(Integer idPedido, Integer idPlato) {
        this.idPedido = idPedido;
        this.idPlato = idPlato;
    }

    public Integer getIdPedido() { return idPedido; }
    public void setIdPedido(Integer idPedido) { this.idPedido = idPedido; }
    public Integer getIdPlato() { return idPlato; }
    public void setIdPlato(Integer idPlato) { this.idPlato = idPlato; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DetallePedidoId that)) return false;
        return Objects.equals(idPedido, that.idPedido) && Objects.equals(idPlato, that.idPlato);
    }

    @Override
    public int hashCode() { return Objects.hash(idPedido, idPlato); }
}

