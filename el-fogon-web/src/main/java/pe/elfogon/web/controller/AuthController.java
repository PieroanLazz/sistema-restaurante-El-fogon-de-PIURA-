package pe.elfogon.web.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import pe.elfogon.web.model.Usuario;

@Controller
public class AuthController {

    @Value("${app.demo-data:true}")
    private boolean demoData;

    @GetMapping("/login")
    public String login(Authentication auth, @RequestParam(required = false) String error,
                        @RequestParam(required = false) String logout, Model model) {
        if (auth != null && auth.getPrincipal() instanceof Usuario) {
            return "redirect:/";
        }
        if (error != null) {
            model.addAttribute("errorLogin", "Correo o contraseña incorrectos. Verifica tus datos.");
        }
        if (logout != null) {
            model.addAttribute("okLogin", "Has cerrado sesión correctamente.");
        }
        model.addAttribute("demoData", demoData);
        model.addAttribute("activo", "login");
        return "login";
    }

    /** Acepta GET y también el FORWARD de un POST denegado (AccessDeniedHandler). */
    @RequestMapping("/403")
    public String prohibido(Model model) {
        model.addAttribute("activo", "");
        return "errores/403";
    }
}
