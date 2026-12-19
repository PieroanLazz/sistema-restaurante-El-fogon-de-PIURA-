package pe.elfogon.web.form;

import jakarta.validation.constraints.*;
import pe.elfogon.web.model.Modalidad;

/** Datos del cliente para un pedido web (checkout como invitado). */
public class CheckoutForm {

    @NotBlank(message = "Ingresa tu nombre completo")
    @Size(max = 100, message = "Máximo 100 caracteres")
    private String nombre;

    @NotBlank(message = "Ingresa tu correo electrónico")
    @Email(message = "Ingresa un correo válido")
    @Size(max = 100, message = "Máximo 100 caracteres")
    private String correo;

    @NotBlank(message = "Ingresa tu teléfono")
    @Pattern(regexp = "\\d{9}", message = "El teléfono debe tener 9 dígitos")
    private String telefono;

    @NotNull(message = "Selecciona cómo recibir tu pedido")
    private Modalidad modalidad = Modalidad.DELIVERY;

    @Size(max = 150, message = "Máximo 150 caracteres")
    private String direccion;

    @Size(max = 20, message = "Máximo 20 caracteres")
    private String codigoCupon;

    @Size(max = 300, message = "Máximo 300 caracteres")
    private String notas;

    private String metodoPagoPreferido = "EFECTIVO";

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public Modalidad getModalidad() { return modalidad; }
    public void setModalidad(Modalidad modalidad) { this.modalidad = modalidad; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public String getCodigoCupon() { return codigoCupon; }
    public void setCodigoCupon(String codigoCupon) { this.codigoCupon = codigoCupon; }
    public String getNotas() { return notas; }
    public void setNotas(String notas) { this.notas = notas; }
    public String getMetodoPagoPreferido() { return metodoPagoPreferido; }
    public void setMetodoPagoPreferido(String metodoPagoPreferido) { this.metodoPagoPreferido = metodoPagoPreferido; }
}
