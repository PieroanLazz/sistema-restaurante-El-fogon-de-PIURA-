package pe.elfogon.web.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import pe.elfogon.web.model.Usuario;
import pe.elfogon.web.service.CarritoService;

/** Datos comunes a todas las vistas: usuario autenticado y contador del carrito. */
@ControllerAdvice
public class GlobalControllerAdvice {

    private final CarritoService carrito;

    public GlobalControllerAdvice(CarritoService carrito) {
        this.carrito = carrito;
    }

    @ModelAttribute("usuarioActual")
    public Usuario usuarioActual(Authentication auth) {
        if (auth != null && auth.getPrincipal() instanceof Usuario u && u.isActivo()) {
            return u;
        }
        return null;
    }

    @ModelAttribute("carritoCantidad")
    public int carritoCantidad(HttpSession session) {
        return carrito.cantidadTotal(session);
    }
}
