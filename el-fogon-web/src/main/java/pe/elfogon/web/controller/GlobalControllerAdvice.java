package pe.elfogon.web.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import pe.elfogon.web.model.Cliente;

@ControllerAdvice
public class GlobalControllerAdvice {

    @ModelAttribute("usuarioLogueado")
    public Cliente usuarioLogueado(HttpSession session) {
        Object user = session.getAttribute("usuarioLogueado");
        return (user instanceof Cliente c) ? c : null;
    }
}

