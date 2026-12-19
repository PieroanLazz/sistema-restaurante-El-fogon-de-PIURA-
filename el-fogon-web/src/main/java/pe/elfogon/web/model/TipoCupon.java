package pe.elfogon.web.model;

public enum TipoCupon {
    MONTO_FIJO("Monto fijo", "S/"),
    PORCENTAJE("Porcentaje", "%");

    private final String etiqueta;
    private final String sufijo;

    TipoCupon(String etiqueta, String sufijo) {
        this.etiqueta = etiqueta;
        this.sufijo = sufijo;
    }

    public String getEtiqueta() { return etiqueta; }
    public String getSufijo() { return sufijo; }
}
