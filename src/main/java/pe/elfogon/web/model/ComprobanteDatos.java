package pe.elfogon.web.model;

public class ComprobanteDatos {

    private String tipoComprobante = "BOLETA"; // BOLETA o FACTURA
    private String tipoDocIdentidad = "DNI";    // DNI o RUC
    private String numDocIdentidad;             // 8 dígitos para DNI, 11 para RUC
    private String nombreCompleto;              // Nombre o Razón Social
    private String direccion;
    private String correo;
    private String telefono;

    public ComprobanteDatos() {}

    public String getTipoComprobante() { return tipoComprobante; }
    public void setTipoComprobante(String tipoComprobante) { this.tipoComprobante = tipoComprobante; }

    public String getTipoDocIdentidad() { return tipoDocIdentidad; }
    public void setTipoDocIdentidad(String tipoDocIdentidad) { this.tipoDocIdentidad = tipoDocIdentidad; }

    public String getNumDocIdentidad() { return numDocIdentidad; }
    public void setNumDocIdentidad(String numDocIdentidad) { this.numDocIdentidad = numDocIdentidad; }

    public String getNombreCompleto() { return nombreCompleto; }
    public void setNombreCompleto(String nombreCompleto) { this.nombreCompleto = nombreCompleto; }

    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
}

