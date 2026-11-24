package pe.elfogon.web.model;

/** Valores del ENUM reserva.estado definido en el script SQL. */
public enum EstadoReserva {
    PENDIENTE("Pendiente", "warning"),
    CONFIRMADA("Confirmada", "success"),
    CANCELADA("Cancelada", "danger");

    private final String etiqueta;
    private final String color;

    EstadoReserva(String etiqueta, String color) {
        this.etiqueta = etiqueta;
        this.color = color;
    }

    public String getEtiqueta() { return etiqueta; }
    /** Color de Bootstrap para el badge. */
    public String getColor() { return color; }
}
