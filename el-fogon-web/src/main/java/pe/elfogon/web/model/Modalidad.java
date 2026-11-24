package pe.elfogon.web.model;

/** Valores del ENUM pedido.modalidad definido en el script SQL. */
public enum Modalidad {
    DELIVERY("Delivery"),
    RECOJO("Recojo en tienda"),
    MESA("En mesa");

    private final String etiqueta;

    Modalidad(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() { return etiqueta; }
}

