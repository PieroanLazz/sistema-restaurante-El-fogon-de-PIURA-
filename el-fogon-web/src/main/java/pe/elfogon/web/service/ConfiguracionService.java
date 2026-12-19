package pe.elfogon.web.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.elfogon.web.model.Configuracion;
import pe.elfogon.web.repository.ConfiguracionRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
public class ConfiguracionService {

    private final ConfiguracionRepository repo;

    public ConfiguracionService(ConfiguracionRepository repo) {
        this.repo = repo;
    }

    /** Devuelve la configuración del negocio; si no existe crea una por defecto. */
    @Transactional
    public Configuracion obtener() {
        return repo.findById(1).orElseGet(() -> {
            Configuracion c = new Configuracion();
            c.setId(1);
            c.setNombreComercial("Mi Restaurante");
            c.setRazonSocial("Mi Restaurante S.A.C.");
            c.setRuc("20000000001");
            c.setSimboloMoneda("S/");
            c.setIgv(new BigDecimal("18.00"));
            c.setCostoEnvio(new BigDecimal("6.00"));
            c.setSerieBoleta("B001");
            c.setSerieFactura("F001");
            c.setMensajePie("¡Gracias por su preferencia!");
            return repo.save(c);
        });
    }

    @Transactional
    public Configuracion guardar(Configuracion c) {
        c.setId(1);
        c.setNombreComercial(limpiar(c.getNombreComercial()));
        c.setRazonSocial(limpiar(c.getRazonSocial()));
        c.setRuc(limpiar(c.getRuc()));
        c.setDireccion(limpiarONull(c.getDireccion()));
        c.setTelefono(limpiarONull(c.getTelefono()));
        c.setCorreo(limpiarONull(c.getCorreo()));
        c.setSimboloMoneda(limpiar(c.getSimboloMoneda()));
        c.setSerieBoleta(limpiar(c.getSerieBoleta()).toUpperCase());
        c.setSerieFactura(limpiar(c.getSerieFactura()).toUpperCase());
        c.setMensajePie(limpiarONull(c.getMensajePie()));
        c.setActualizadoEn(LocalDateTime.now());
        return repo.save(c);
    }

    private String limpiar(String s) {
        return s == null ? null : s.trim();
    }

    private String limpiarONull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
