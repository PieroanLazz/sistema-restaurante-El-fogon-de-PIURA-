package pe.elfogon.web.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.elfogon.web.model.Cliente;
import pe.elfogon.web.service.ClienteService;

import java.util.Optional;

@Controller
public class AuthController {

    private final ClienteService clientes;

    public AuthController(ClienteService clientes) {
        this.clientes = clientes;
    }

    @GetMapping("/login")
    public String loginForm(HttpSession session, Model model) {
        if (session.getAttribute("usuarioLogueado") != null) {
            return "redirect:/";
        }
        model.addAttribute("activo", "login");
        return "login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String correo,
                        @RequestParam String contrasena,
                        HttpSession session,
                        RedirectAttributes flash) {
        Optional<Cliente> opt = clientes.autenticar(correo, contrasena);
        if (opt.isPresent()) {
            Cliente cliente = opt.get();
            session.setAttribute("usuarioLogueado", cliente);
            flash.addFlashAttribute("ok", "¡Bienvenido, " + cliente.getNombre() + "!");
            return "redirect:/";
        }
        flash.addFlashAttribute("error", "Correo o contraseña incorrectos. Verifica tus datos.");
        return "redirect:/login";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session, RedirectAttributes flash) {
        session.removeAttribute("usuarioLogueado");
        session.invalidate();
        flash.addFlashAttribute("ok", "Has cerrado sesión correctamente.");
        return "redirect:/login";
    }
}

