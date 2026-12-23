package pe.elfogon.web.model;

/** Roles del personal del restaurante. */
public enum Rol {
    ADMIN("Administrador", "shield-lock"),
    CAJA("Cajero", "cash-stack"),
    MOZO("Mozo / Salón", "person-badge"),
    COCINA("Cocina", "fire");

    private final String etiqueta;
    private final String icono;

    Rol(String etiqueta, String icono) {
        this.etiqueta = etiqueta;
        this.icono = icono;
    }

    public String getEtiqueta() { return etiqueta; }
    public String getIcono() { return icono; }
}
