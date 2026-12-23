package pe.elfogon.web.controller;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.elfogon.web.exception.ReglaNegocioException;
import pe.elfogon.web.form.UsuarioForm;
import pe.elfogon.web.model.Rol;
import pe.elfogon.web.model.Usuario;
import pe.elfogon.web.service.UsuarioService;

@Controller
public class UsuarioController {

    private final UsuarioService usuarios;

    public UsuarioController(UsuarioService usuarios) {
        this.usuarios = usuarios;
    }

    @GetMapping("/usuarios")
    @PreAuthorize("hasRole('ADMIN')")
    public String listar(Model model) {
        model.addAttribute("usuarios", usuarios.listar());
        model.addAttribute("activo", "usuarios");
        return "usuarios/lista";
    }

    @GetMapping("/usuarios/nuevo")
    @PreAuthorize("hasRole('ADMIN')")
    public String nuevo(Model model) {
        UsuarioForm form = new UsuarioForm();
        form.setRol(Rol.MOZO);
        form.setActivo(true);
        model.addAttribute("form", form);
        return formulario(model, "Nuevo usuario");
    }

    @GetMapping("/usuarios/{id}/editar")
    @PreAuthorize("hasRole('ADMIN')")
    public String editar(@PathVariable Integer id, Model model, RedirectAttributes flash) {
        return usuarios.buscar(id).map(u -> {
            model.addAttribute("form", usuarios.aFormulario(u));
            return formulario(model, "Editar usuario");
        }).orElseGet(() -> {
            flash.addFlashAttribute("error", "El usuario no existe.");
            return "redirect:/usuarios";
        });
    }

    @PostMapping("/usuarios/guardar")
    @PreAuthorize("hasRole('ADMIN')")
    public String guardar(@Valid @ModelAttribute("form") UsuarioForm form, BindingResult br,
                          @AuthenticationPrincipal Usuario actual, Model model, RedirectAttributes flash) {
        if (form.getId() == null && (form.getContrasena() == null || form.getContrasena().isBlank())) {
            br.rejectValue("contrasena", "required", "La contraseña es obligatoria para un usuario nuevo");
        }
        if (!br.hasFieldErrors("correo") && usuarios.correoRepetido(form)) {
            br.rejectValue("correo", "duplicado", "Ya existe un usuario con ese correo");
        }
        if (br.hasErrors()) {
            return formulario(model, form.getId() == null ? "Nuevo usuario" : "Editar usuario");
        }
        boolean nuevo = form.getId() == null;
        try {
            usuarios.guardar(form, actual);
            flash.addFlashAttribute("ok", nuevo ? "Usuario registrado correctamente." : "Usuario actualizado correctamente.");
            return "redirect:/usuarios";
        } catch (ReglaNegocioException e) {
            model.addAttribute("error", e.getMessage());
            return formulario(model, nuevo ? "Nuevo usuario" : "Editar usuario");
        }
    }

    @PostMapping("/usuarios/{id}/eliminar")
    @PreAuthorize("hasRole('ADMIN')")
    public String eliminar(@PathVariable Integer id, @AuthenticationPrincipal Usuario actual,
                           RedirectAttributes flash) {
        try {
            usuarios.eliminar(id, actual);
            flash.addFlashAttribute("ok", "Usuario desactivado. Ya no podrá iniciar sesión.");
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/usuarios";
    }

    // ---------- Perfil del usuario autenticado ----------

    @GetMapping("/perfil")
    public String perfil(Model model) {
        model.addAttribute("activo", "perfil");
        return "usuarios/perfil";
    }

    @PostMapping("/perfil/password")
    public String cambiarPassword(@RequestParam(required = false) String actual,
                                  @RequestParam(required = false) String nueva,
                                  @RequestParam(required = false) String confirmacion,
                                  @AuthenticationPrincipal Usuario usuario,
                                  RedirectAttributes flash) {
        try {
            if (usuario == null) throw new ReglaNegocioException("Debes iniciar sesión.");
            usuarios.cambiarContrasena(usuario.getId(), actual, nueva, confirmacion);
            flash.addFlashAttribute("ok", "Contraseña actualizada correctamente.");
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/perfil";
    }

    private String formulario(Model model, String titulo) {
        model.addAttribute("roles", Rol.values());
        model.addAttribute("titulo", titulo);
        model.addAttribute("activo", "usuarios");
        return "usuarios/form";
    }
}
