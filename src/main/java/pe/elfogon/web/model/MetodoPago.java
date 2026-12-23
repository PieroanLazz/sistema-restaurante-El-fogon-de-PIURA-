package pe.elfogon.web.model;

/** Medios de pago aceptados en caja. */
public enum MetodoPago {
    EFECTIVO("Efectivo", "cash-coin"),
    TARJETA("Tarjeta / POS", "credit-card"),
    YAPE("Yape", "phone"),
    PLIN("Plin", "phone"),
    TRANSFERENCIA("Transferencia", "bank");

    private final String etiqueta;
    private final String icono;

    MetodoPago(String etiqueta, String icono) {
        this.etiqueta = etiqueta;
        this.icono = icono;
    }

    public String getEtiqueta() { return etiqueta; }
    public String getIcono() { return icono; }
    public boolean esEfectivo() { return this == EFECTIVO; }
}
