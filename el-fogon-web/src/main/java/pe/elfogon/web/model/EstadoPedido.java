package pe.elfogon.web.model;

/** Valores del ENUM pedido.estado definido en el script SQL. */
public enum EstadoPedido {
    RECIBIDO("Recibido", "info"),
    EN_PREPARACION("En preparación", "warning"),
    EN_CAMINO("En camino", "primary"),
    ENTREGADO("Entregado", "success");

    private final String etiqueta;
    private final String color;

    EstadoPedido(String etiqueta, String color) {
        this.etiqueta = etiqueta;
        this.color = color;
    }

    public String getEtiqueta() { return etiqueta; }
    /** Color de Bootstrap para el badge. */
    public String getColor() { return color; }
}

