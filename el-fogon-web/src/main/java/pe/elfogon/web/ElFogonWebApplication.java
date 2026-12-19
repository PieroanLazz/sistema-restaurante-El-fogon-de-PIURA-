package pe.elfogon.web;

import jakarta.annotation.PostConstruct;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.TimeZone;

@SpringBootApplication
public class ElFogonWebApplication {

    @PostConstruct
    public void configurarZonaHoraria() {
        // Todas las fechas/horas del negocio se manejan en hora de Perú.
        TimeZone.setDefault(TimeZone.getTimeZone("America/Lima"));
    }

    public static void main(String[] args) {
        SpringApplication.run(ElFogonWebApplication.class, args);
    }
}
