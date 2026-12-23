package pe.elfogon.web.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.elfogon.web.exception.ReglaNegocioException;
import pe.elfogon.web.model.*;
import pe.elfogon.web.repository.PagoRepository;
import pe.elfogon.web.repository.SesionCajaRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class CajaService {

    /** Resumen de una sesión de caja calculado a partir de sus pagos. */
    public record ResumenCaja(int cantidadPagos, BigDecimal ventas, BigDecimal propinas,
                              BigDecimal efectivo, BigDecimal otrosMedios, BigDecimal esperadoEnCaja) {}

    private final SesionCajaRepository repo;
    private final PagoRepository pagos;

    public CajaService(SesionCajaRepository repo, PagoRepository pagos) {
        this.repo = repo;
        this.pagos = pagos;
    }

    public Optional<SesionCaja> sesionAbierta() {
        return repo.findFirstByEstadoOrderByFechaAperturaDesc(EstadoSesionCaja.ABIERTA);
    }

    public List<SesionCaja> historial() {
        return repo.findAllByOrderByFechaAperturaDesc();
    }

    public Optional<SesionCaja> buscar(Integer id) { return repo.findById(id); }

    public List<Pago> pagosDe(SesionCaja sesion) {
        if (sesion == null || sesion.getId() == null) return List.of();
        return pagos.findBySesionCajaIdOrderByFechaDesc(sesion.getId());
    }

    @Transactional
    public SesionCaja abrir(BigDecimal montoInicial, Usuario usuario) {
        if (usuario == null) throw new ReglaNegocioException("Debes iniciar sesión para abrir la caja.");
        if (sesionAbierta().isPresent()) {
            throw new ReglaNegocioException("Ya hay una sesión de caja abierta. Ciérrala antes de abrir otra.");
        }
        BigDecimal inicial = montoInicial == null ? BigDecimal.ZERO : montoInicial.setScale(2, RoundingMode.HALF_UP);
        if (inicial.compareTo(BigDecimal.ZERO) < 0) throw new ReglaNegocioException("El monto inicial no puede ser negativo.");
        if (inicial.compareTo(new BigDecimal("999999.99")) > 0) throw new ReglaNegocioException("El monto inicial es demasiado alto.");

        SesionCaja s = new SesionCaja();
        s.setUsuario(usuario);
        s.setMontoInicial(inicial);
        s.setFechaApertura(LocalDateTime.now());
        s.setEstado(EstadoSesionCaja.ABIERTA);
        return repo.save(s);
    }

    @Transactional
    public SesionCaja cerrar(Integer idSesion, BigDecimal montoContado, String observacion) {
        SesionCaja s = repo.findById(idSesion)
                .orElseThrow(() -> new ReglaNegocioException("La sesión de caja no existe."));
        if (s.getEstado() != EstadoSesionCaja.ABIERTA) {
            throw new ReglaNegocioException("La sesión de caja ya está cerrada.");
        }
        if (montoContado == null) {
            throw new ReglaNegocioException("Ingresa el monto de efectivo contado al cierre.");
        }
        BigDecimal contado = montoContado.setScale(2, RoundingMode.HALF_UP);
        if (contado.compareTo(BigDecimal.ZERO) < 0) throw new ReglaNegocioException("El monto contado no puede ser negativo.");

        ResumenCaja resumen = resumen(s);
        s.setFechaCierre(LocalDateTime.now());
        s.setMontoEsperado(resumen.esperadoEnCaja());
        s.setMontoContado(contado);
        s.setObservacion(observacion == null || observacion.isBlank() ? null : observacion.trim());
        s.setEstado(EstadoSesionCaja.CERRADA);
        return repo.save(s);
    }

    /** Calcula ventas, propinas y efectivo esperado en caja para la sesión. */
    public ResumenCaja resumen(SesionCaja s) {
        List<Pago> lista = pagosDe(s);
        BigDecimal ventas = BigDecimal.ZERO;
        BigDecimal propinas = BigDecimal.ZERO;
        BigDecimal efectivo = BigDecimal.ZERO;
        BigDecimal otros = BigDecimal.ZERO;
        for (Pago p : lista) {
            BigDecimal monto = p.getMonto() != null ? p.getMonto() : BigDecimal.ZERO;
            BigDecimal propina = p.getPropina() != null ? p.getPropina() : BigDecimal.ZERO;
            ventas = ventas.add(monto);
            propinas = propinas.add(propina);
            if (p.getMetodo() == MetodoPago.EFECTIVO) {
                efectivo = efectivo.add(monto).add(propina);
            } else {
                otros = otros.add(monto).add(propina);
            }
        }
        BigDecimal inicial = s != null && s.getMontoInicial() != null ? s.getMontoInicial() : BigDecimal.ZERO;
        BigDecimal esperado = inicial.add(efectivo).setScale(2, RoundingMode.HALF_UP);
        return new ResumenCaja(lista.size(), ventas.setScale(2, RoundingMode.HALF_UP),
                propinas.setScale(2, RoundingMode.HALF_UP), efectivo.setScale(2, RoundingMode.HALF_UP),
                otros.setScale(2, RoundingMode.HALF_UP), esperado);
    }
}
