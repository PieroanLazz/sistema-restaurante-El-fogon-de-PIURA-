package pe.elfogon.web.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.elfogon.web.exception.ReglaNegocioException;
import pe.elfogon.web.model.SesionCaja;
import pe.elfogon.web.model.Usuario;
import pe.elfogon.web.service.CajaService;
import pe.elfogon.web.service.ConfiguracionService;

import java.math.BigDecimal;

@Controller
@RequestMapping("/caja")
public class CajaController {

    private final CajaService caja;
    private final ConfiguracionService configuracion;

    public CajaController(CajaService caja, ConfiguracionService configuracion) {
        this.caja = caja;
        this.configuracion = configuracion;
    }

    @GetMapping
    public String ver(Model model) {
        SesionCaja sesionAbierta = caja.sesionAbierta().orElse(null);
        model.addAttribute("sesionAbierta", sesionAbierta);
        model.addAttribute("pagos", caja.pagosDe(sesionAbierta));
        model.addAttribute("resumen", sesionAbierta != null ? caja.resumen(sesionAbierta) : null);
        model.addAttribute("historial", caja.historial());
        model.addAttribute("config", configuracion.obtener());
        model.addAttribute("activo", "caja");
        return "caja/caja";
    }

    @PostMapping("/abrir")
    @PreAuthorize("hasAnyRole('ADMIN','CAJA')")
    public String abrir(@RequestParam(required = false) BigDecimal montoInicial,
                        @AuthenticationPrincipal Usuario usuario,
                        RedirectAttributes flash) {
        try {
            caja.abrir(montoInicial, usuario);
            flash.addFlashAttribute("ok", "Caja abierta correctamente.");
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/caja";
    }

    @PostMapping("/cerrar")
    @PreAuthorize("hasAnyRole('ADMIN','CAJA')")
    public String cerrar(@RequestParam Integer idSesion,
                         @RequestParam(required = false) BigDecimal montoContado,
                         @RequestParam(required = false) String observacion,
                         RedirectAttributes flash) {
        try {
            SesionCaja s = caja.cerrar(idSesion, montoContado, observacion);
            flash.addFlashAttribute("ok", "Caja cerrada. Efectivo esperado: S/ "
                    + s.getMontoEsperado() + " · Contado: S/ " + s.getMontoContado() + ".");
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/caja";
    }
}
