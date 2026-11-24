package pe.elfogon.web.controller;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.elfogon.web.model.Cliente;
import pe.elfogon.web.model.EstadoReserva;
import pe.elfogon.web.model.Reserva;
import pe.elfogon.web.model.Zona;
import pe.elfogon.web.service.ClienteService;
import pe.elfogon.web.service.ReservaService;
import pe.elfogon.web.service.ZonaService;

import java.time.LocalDate;

@Controller
@RequestMapping("/reservas")
public class ReservaController {

    private final ReservaService reservas;
    private final ClienteService clientes;
    private final ZonaService zonas;

    public ReservaController(ReservaService reservas, ClienteService clientes, ZonaService zonas) {
        this.reservas = reservas;
        this.clientes = clientes;
        this.zonas = zonas;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) EstadoReserva estado, Model model) {
        model.addAttribute("reservas", reservas.listar(estado));
        model.addAttribute("estados", EstadoReserva.values());
        model.addAttribute("estadoSel", estado);
        model.addAttribute("activo", "reservas");
        return "reservas/lista";
    }

    @GetMapping("/nueva")
    public String nueva(Model model, jakarta.servlet.http.HttpSession session) {
        Reserva r = new Reserva();
        Object user = session.getAttribute("usuarioLogueado");
        if (user instanceof Cliente c) {
            r.setCliente(c);
        }
        model.addAttribute("reserva", r);
        return formulario(model, "Nueva reserva");
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Integer id, Model model, RedirectAttributes flash) {
        return reservas.buscar(id).map(r -> {
            model.addAttribute("reserva", r);
            return formulario(model, "Editar reserva");
        }).orElseGet(() -> {
            flash.addFlashAttribute("error", "La reserva no existe.");
            return "redirect:/reservas";
        });
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("reserva") Reserva reserva, BindingResult br,
                          Model model, RedirectAttributes flash) {
        if (reserva.getCliente() == null) reserva.setCliente(new Cliente());
        if (reserva.getZona() == null) reserva.setZona(new Zona());
        if (reserva.getCliente().getId() == null) {
            br.rejectValue("cliente.id", "required", "Selecciona un cliente");
        }
        if (reserva.getZona().getId() == null) {
            br.rejectValue("zona.id", "required", "Selecciona una zona");
        }
        // Al crear una reserva, la fecha no puede estar en el pasado.
        if (reserva.getFecha() != null && reserva.getFecha().isBefore(LocalDate.now())
                && reserva.getEstado() != EstadoReserva.CANCELADA && reserva.getId() == null) {
            br.rejectValue("fecha", "pasada", "La fecha no puede ser anterior a hoy");
        }
        if (!br.hasFieldErrors("numPersonas") && !br.hasFieldErrors("zona.id") && reservas.excedeCapacidad(reserva)) {
            Integer cap = reservas.capacidadDe(reserva.getZona().getId());
            br.rejectValue("numPersonas", "capacidad", "La zona seleccionada solo admite " + cap + " personas");
        }
        if (br.hasErrors()) {
            return formulario(model, reserva.getId() == null ? "Nueva reserva" : "Editar reserva");
        }
        boolean nueva = reserva.getId() == null;
        reservas.guardar(reserva);
        flash.addFlashAttribute("ok", nueva ? "Reserva registrada correctamente." : "Reserva actualizada correctamente.");
        return "redirect:/reservas";
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Integer id, RedirectAttributes flash) {
        try {
            reservas.eliminar(id);
            flash.addFlashAttribute("ok", "Reserva eliminada.");
        } catch (DataIntegrityViolationException ex) {
            flash.addFlashAttribute("error", "No se pudo eliminar la reserva.");
        }
        return "redirect:/reservas";
    }

    private String formulario(Model model, String titulo) {
        model.addAttribute("clientes", clientes.listar());
        model.addAttribute("zonas", zonas.listar());
        model.addAttribute("estados", EstadoReserva.values());
        model.addAttribute("titulo", titulo);
        model.addAttribute("activo", "reservas");
        return "reservas/form";
    }
}
