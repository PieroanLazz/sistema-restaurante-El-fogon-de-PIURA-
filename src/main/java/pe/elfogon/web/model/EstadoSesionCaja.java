package pe.elfogon.web.model;

public enum EstadoSesionCaja {
    ABIERTA("Abierta", "success"),
    CERRADA("Cerrada", "secondary");

    private final String etiqueta;
    private final String color;

    EstadoSesionCaja(String etiqueta, String color) {
        this.etiqueta = etiqueta;
        this.color = color;
    }

    public String getEtiqueta() { return etiqueta; }
    public String getColor() { return color; }
}
