package pe.elfogon.web.controller;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import pe.elfogon.web.service.ConfiguracionService;
import pe.elfogon.web.service.ReporteService;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@Controller
@PreAuthorize("hasAnyRole('ADMIN','CAJA')")
public class ReporteController {

    private final ReporteService reportes;
    private final ConfiguracionService configuracion;

    public ReporteController(ReporteService reportes, ConfiguracionService configuracion) {
        this.reportes = reportes;
        this.configuracion = configuracion;
    }

    /** Reporte de ventas por rango de fechas. También responde al enlace legado /pedidos/reportes. */
    @GetMapping({"/reportes/ventas", "/pedidos/reportes"})
    public String ventas(@RequestParam(required = false)
                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                         @RequestParam(required = false)
                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                         Model model) {
        ReporteService.ReporteVentas r = reportes.generar(desde, hasta);
        model.addAttribute("r", r);
        model.addAttribute("hoy", LocalDate.now());
        model.addAttribute("config", configuracion.obtener());
        model.addAttribute("activo", "reportes");
        return "reportes/ventas";
    }

    @GetMapping("/reportes/ventas.csv")
    public ResponseEntity<byte[]> ventasCsv(@RequestParam(required = false)
                                            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                            @RequestParam(required = false)
                                            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        ReporteService.ReporteVentas r = reportes.generar(desde, hasta);
        byte[] csv = reportes.csv(r).getBytes(StandardCharsets.UTF_8);
        String filename = "reporte_ventas_" + r.getDesde() + "_" + r.getHasta() + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .contentLength(csv.length)
                .body(csv);
    }
}
