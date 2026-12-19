package pe.elfogon.web.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.elfogon.web.exception.ReglaNegocioException;
import pe.elfogon.web.model.Cupon;
import pe.elfogon.web.model.TipoCupon;
import pe.elfogon.web.repository.CuponRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CuponServiceTest {

    @Mock
    private CuponRepository repo;

    @InjectMocks
    private CuponService service;

    private Cupon cupon(String codigo, TipoCupon tipo, String descuento) {
        Cupon c = new Cupon();
        c.setId(1);
        c.setCodigo(codigo);
        c.setTipo(tipo);
        c.setDescuento(new BigDecimal(descuento));
        c.setMontoMinimo(BigDecimal.ZERO);
        c.setActivo(true);
        return c;
    }

    private void existente(Cupon c) {
        when(repo.findByCodigoIgnoreCase(anyString())).thenReturn(Optional.of(c));
    }

    @Test
    void porcentajeAplicaTopeMaximo() {
        Cupon c = cupon("PORC", TipoCupon.PORCENTAJE, "20");
        c.setDescuentoMaximo(new BigDecimal("15.00"));
        existente(c);
        LocalDateTime ahora = LocalDateTime.now();

        CuponService.ResultadoCupon r1 = service.evaluar("porc", new BigDecimal("100.00"), ahora);
        assertEquals(new BigDecimal("15.00"), r1.descuento());
        assertSame(c, r1.cupon());

        CuponService.ResultadoCupon r2 = service.evaluar("PORC", new BigDecimal("50.00"), ahora);
        assertEquals(new BigDecimal("10.00"), r2.descuento());
    }

    @Test
    void montoFijoNoSuperaElSubtotal() {
        Cupon c = cupon("FIJO", TipoCupon.MONTO_FIJO, "8.00");
        existente(c);
        LocalDateTime ahora = LocalDateTime.now();

        assertEquals(new BigDecimal("8.00"), service.evaluar("FIJO", new BigDecimal("20.00"), ahora).descuento());
        assertEquals(new BigDecimal("5.00"), service.evaluar("FIJO", new BigDecimal("5.00"), ahora).descuento());
    }

    @Test
    void rechazaCuponInexistenteOCodigoVacio() {
        when(repo.findByCodigoIgnoreCase("NADA")).thenReturn(Optional.empty());
        ReglaNegocioException e1 = assertThrows(ReglaNegocioException.class,
                () -> service.evaluar("NADA", new BigDecimal("50"), LocalDateTime.now()));
        assertTrue(e1.getMessage().contains("no existe"));

        ReglaNegocioException e2 = assertThrows(ReglaNegocioException.class,
                () -> service.evaluar("  ", new BigDecimal("50"), LocalDateTime.now()));
        assertTrue(e2.getMessage().contains("código"));
    }

    @Test
    void rechazaInactivo() {
        Cupon c = cupon("OFF", TipoCupon.MONTO_FIJO, "5");
        c.setActivo(false);
        existente(c);
        ReglaNegocioException e = assertThrows(ReglaNegocioException.class,
                () -> service.evaluar("OFF", new BigDecimal("50"), LocalDateTime.now()));
        assertTrue(e.getMessage().contains("no está activo"));
    }

    @Test
    void validaVentanaDeFechasInclusiva() {
        Cupon c = cupon("FECHAS", TipoCupon.MONTO_FIJO, "5");
        LocalDate hoy = LocalDate.of(2026, 6, 15);
        c.setFechaInicio(hoy);
        c.setFechaFin(hoy);
        existente(c);

        assertEquals(new BigDecimal("5.00"),
                service.evaluar("FECHAS", new BigDecimal("20"), hoy.atTime(10, 0)).descuento());

        ReglaNegocioException antes = assertThrows(ReglaNegocioException.class,
                () -> service.evaluar("FECHAS", new BigDecimal("20"), hoy.minusDays(1).atTime(23, 59)));
        assertTrue(antes.getMessage().contains("no está vigente"));

        ReglaNegocioException despues = assertThrows(ReglaNegocioException.class,
                () -> service.evaluar("FECHAS", new BigDecimal("20"), hoy.plusDays(1).atTime(0, 0)));
        assertTrue(despues.getMessage().contains("vencido"));
    }

    @Test
    void validaMontoMinimoYLimiteDeUsos() {
        Cupon c = cupon("MIN", TipoCupon.MONTO_FIJO, "5");
        c.setMontoMinimo(new BigDecimal("30.00"));
        existente(c);
        LocalDateTime ahora = LocalDateTime.now();

        ReglaNegocioException min = assertThrows(ReglaNegocioException.class,
                () -> service.evaluar("MIN", new BigDecimal("29.99"), ahora));
        assertTrue(min.getMessage().contains("consumo mínimo"));
        assertEquals(new BigDecimal("5.00"), service.evaluar("MIN", new BigDecimal("30.00"), ahora).descuento());

        c.setUsosMaximos(2);
        c.setUsos(2);
        ReglaNegocioException usos = assertThrows(ReglaNegocioException.class,
                () -> service.evaluar("MIN", new BigDecimal("50.00"), ahora));
        assertTrue(usos.getMessage().contains("límite de usos"));
    }

    @Test
    void guardarNormalizaCodigoYValidaReglas() {
        when(repo.save(any(Cupon.class))).thenAnswer(inv -> inv.getArgument(0));

        Cupon nuevo = cupon(" promo10 ", TipoCupon.PORCENTAJE, "10");
        nuevo.setId(null);
        nuevo.setUsos(0);
        nuevo.setMontoMinimo(null);
        service.guardar(nuevo);
        assertEquals("PROMO10", nuevo.getCodigo());
        assertEquals(0, nuevo.getMontoMinimo().compareTo(BigDecimal.ZERO));
        assertEquals(0, nuevo.getUsos());

        Cupon porcentajeInvalido = cupon("MALO", TipoCupon.PORCENTAJE, "101");
        ReglaNegocioException e1 = assertThrows(ReglaNegocioException.class, () -> service.guardar(porcentajeInvalido));
        assertTrue(e1.getMessage().contains("100%"));

        Cupon fechasInvalidas = cupon("FECHAS", TipoCupon.MONTO_FIJO, "5");
        fechasInvalidas.setFechaInicio(LocalDate.of(2026, 5, 10));
        fechasInvalidas.setFechaFin(LocalDate.of(2026, 5, 9));
        ReglaNegocioException e2 = assertThrows(ReglaNegocioException.class, () -> service.guardar(fechasInvalidas));
        assertTrue(e2.getMessage().contains("fecha de fin"));
    }

    @Test
    void guardarConservaUsosEnActualizacionYMontoFijoLimpiaTope() {
        Cupon actual = cupon("EDIT", TipoCupon.MONTO_FIJO, "5");
        actual.setUsos(7);
        when(repo.findById(1)).thenReturn(Optional.of(actual));
        when(repo.save(any(Cupon.class))).thenAnswer(inv -> inv.getArgument(0));

        Cupon editado = cupon("edit", TipoCupon.MONTO_FIJO, "6");
        editado.setDescuentoMaximo(new BigDecimal("3.00"));
        editado.setUsos(0);
        service.guardar(editado);

        assertEquals("EDIT", editado.getCodigo());
        assertEquals(7, editado.getUsos());
        assertNull(editado.getDescuentoMaximo());
    }
}
