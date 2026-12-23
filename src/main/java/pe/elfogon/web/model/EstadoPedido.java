package pe.elfogon.web.model;

/** Valores del ENUM pedido.estado definido en la base de datos. */
public enum EstadoPedido {
    RECIBIDO("Recibido", "info"),
    EN_PREPARACION("En preparación", "warning"),
    LISTO("Listo", "primary"),
    EN_CAMINO("En camino", "primary"),
    ENTREGADO("Entregado", "success"),
    CANCELADO("Cancelado", "danger");

    private final String etiqueta;
    private final String color;

    EstadoPedido(String etiqueta, String color) {
        this.etiqueta = etiqueta;
        this.color = color;
    }

    public String getEtiqueta() { return etiqueta; }
    /** Color de Bootstrap para el badge. */
    public String getColor() { return color; }

    /** Estados que la cocina necesita atender. */
    public boolean esActivo() {
        return this == RECIBIDO || this == EN_PREPARACION || this == LISTO;
    }

    /** Estados que mantienen una mesa ocupada. */
    public boolean mantieneMesaOcupada() {
        return this != ENTREGADO && this != CANCELADO;
    }
}
