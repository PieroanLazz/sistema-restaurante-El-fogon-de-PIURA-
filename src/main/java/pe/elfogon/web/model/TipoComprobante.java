package pe.elfogon.web.model;

public enum TipoComprobante {
    BOLETA("Boleta de venta"),
    FACTURA("Factura");

    private final String etiqueta;

    TipoComprobante(String etiqueta) { this.etiqueta = etiqueta; }

    public String getEtiqueta() { return etiqueta; }

    public static TipoComprobante desde(String valor) {
        if (valor != null && valor.trim().equalsIgnoreCase("FACTURA")) return FACTURA;
        return BOLETA;
    }
}
