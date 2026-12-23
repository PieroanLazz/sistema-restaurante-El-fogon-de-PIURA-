package pe.elfogon.web.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pe.elfogon.web.model.*;
import pe.elfogon.web.repository.SesionCajaRepository;
import pe.elfogon.web.repository.UsuarioRepository;
import pe.elfogon.web.service.ConfiguracionService;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Crea los datos mínimos para que el sistema arranque en un restaurante nuevo:
 * configuración, cuentas del personal (contraseñas cifradas con BCrypt) y,
 * en modo demostración, una caja abierta.
 *
 * En producción define SEED_STAFF=false y crea tus propios usuarios desde la BD
 * o cambia las contraseñas inmediatamente.
 */
@Component
public class DatosIniciales implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);

    private final UsuarioRepository usuarios;
    private final SesionCajaRepository sesiones;
    private final ConfiguracionService configuracion;
    private final PasswordEncoder encoder;

    @Value("${app.demo-data:true}")
    private boolean demoData;

    @Value("${app.seed-staff:true}")
    private boolean seedStaff;

    public DatosIniciales(UsuarioRepository usuarios, SesionCajaRepository sesiones,
                          ConfiguracionService configuracion, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.sesiones = sesiones;
        this.configuracion = configuracion;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        configuracion.obtener();

        if (seedStaff && usuarios.count() == 0) {
            crear("Administrador", "admin@elfogon.pe", "admin123", Rol.ADMIN);
            crear("Cajero", "caja@elfogon.pe", "caja123", Rol.CAJA);
            crear("Mozo", "mozo@elfogon.pe", "mozo123", Rol.MOZO);
            crear("Cocinero", "cocina@elfogon.pe", "cocina123", Rol.COCINA);
            log.warn("Se crearon usuarios de demostración (admin@elfogon.pe / admin123, etc.). "
                    + "CAMBIA SUS CONTRASEÑAS antes de usar el sistema en producción.");
        }

        if (demoData && sesiones.count() == 0) {
            usuarios.findByCorreoIgnoreCase("caja@elfogon.pe").ifPresent(cajero -> {
                SesionCaja s = new SesionCaja();
                s.setUsuario(cajero);
                s.setMontoInicial(BigDecimal.ZERO.setScale(2));
                s.setFechaApertura(LocalDateTime.now());
                s.setEstado(EstadoSesionCaja.ABIERTA);
                sesiones.save(s);
                log.info("Caja de demostración abierta a nombre de {}", cajero.getCorreo());
            });
        }
    }

    private void crear(String nombre, String correo, String password, Rol rol) {
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setCorreo(correo);
        u.setContrasena(encoder.encode(password));
        u.setRol(rol);
        u.setActivo(true);
        u.setCreadoEn(LocalDateTime.now());
        usuarios.save(u);
    }
}
