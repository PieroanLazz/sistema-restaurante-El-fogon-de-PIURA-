package pe.elfogon.web.controller;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.elfogon.web.model.Cliente;
import pe.elfogon.web.service.ClienteService;

@Controller
@RequestMapping("/clientes")
public class ClienteController {

    private final ClienteService clientes;

    public ClienteController(ClienteService clientes) { this.clientes = clientes; }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("clientes", clientes.listar());
        model.addAttribute("activo", "clientes");
        return "clientes/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("cliente", new Cliente());
        return formulario(model, "Nuevo cliente");
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Integer id, Model model, RedirectAttributes flash) {
        return clientes.buscar(id).map(c -> {
            model.addAttribute("cliente", c);
            return formulario(model, "Editar cliente");
        }).orElseGet(() -> {
            flash.addFlashAttribute("error", "El cliente no existe.");
            return "redirect:/clientes";
        });
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("cliente") Cliente cliente, BindingResult br,
                          Model model, RedirectAttributes flash) {
        if (!br.hasFieldErrors("correo") && clientes.correoRepetido(cliente)) {
            br.rejectValue("correo", "duplicado", "Ya existe un cliente con ese correo");
        }
        if (br.hasErrors()) {
            return formulario(model, cliente.getId() == null ? "Nuevo cliente" : "Editar cliente");
        }
        boolean nuevo = cliente.getId() == null;
        clientes.guardar(cliente);
        flash.addFlashAttribute("ok", nuevo ? "Cliente registrado correctamente." : "Cliente actualizado correctamente.");
        return "redirect:/clientes";
    }

    @PostMapping("/{id}/eliminar")
    @PreAuthorize("hasAnyRole('ADMIN','CAJA')")
    public String eliminar(@PathVariable Integer id, RedirectAttributes flash) {
        try {
            clientes.eliminar(id);
            flash.addFlashAttribute("ok", "Cliente eliminado.");
        } catch (DataIntegrityViolationException ex) {
            flash.addFlashAttribute("error", "No se puede eliminar: el cliente tiene reservas o pedidos.");
        }
        return "redirect:/clientes";
    }

    private String formulario(Model model, String titulo) {
        model.addAttribute("titulo", titulo);
        model.addAttribute("activo", "clientes");
        return "clientes/form";
    }
}
