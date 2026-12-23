package pe.elfogon.web.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.elfogon.web.exception.ReglaNegocioException;
import pe.elfogon.web.model.Cupon;
import pe.elfogon.web.model.TipoCupon;
import pe.elfogon.web.repository.CuponRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class CuponService {

    /** Resultado de validar un cupón: cupón aplicado y descuento en soles. */
    public record ResultadoCupon(Cupon cupon, BigDecimal descuento) {}

    private static final BigDecimal CIEN = new BigDecimal("100");

    private final CuponRepository repo;

    public CuponService(CuponRepository repo) {
        this.repo = repo;
    }

    public List<Cupon> listar() { return repo.findAllByOrderByCodigoAsc(); }

    public Optional<Cupon> buscar(Integer id) { return repo.findById(id); }

    public Optional<Cupon> buscarPorCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) return Optional.empty();
        return repo.findByCodigoIgnoreCase(codigo.trim());
    }

    public boolean codigoRepetido(Cupon c) {
        String codigo = c.getCodigo() == null ? "" : c.getCodigo().trim();
        return c.getId() == null
                ? repo.existsByCodigoIgnoreCase(codigo)
                : repo.existsByCodigoIgnoreCaseAndIdNot(codigo, c.getId());
    }

    /**
     * Valida las reglas del cupón para un subtotal y momento dados.
     * Lanza {@link ReglaNegocioException} con un mensaje claro si no se puede usar.
     */
    public ResultadoCupon evaluar(String codigo, BigDecimal subtotal, LocalDateTime momento) {
        if (codigo == null || codigo.isBlank()) {
            throw new ReglaNegocioException("Ingresa un código de cupón.");
        }
        Cupon cupon = repo.findByCodigoIgnoreCase(codigo.trim())
                .orElseThrow(() -> new ReglaNegocioException("El cupón '" + codigo.trim() + "' no existe."));

        if (!cupon.isActivo()) {
            throw new ReglaNegocioException("El cupón '" + cupon.getCodigo() + "' no está activo.");
        }
        LocalDate hoy = momento.toLocalDate();
        if (cupon.getFechaInicio() != null && hoy.isBefore(cupon.getFechaInicio())) {
            throw new ReglaNegocioException("El cupón '" + cupon.getCodigo() + "' aún no está vigente.");
        }
        if (cupon.getFechaFin() != null && hoy.isAfter(cupon.getFechaFin())) {
            throw new ReglaNegocioException("El cupón '" + cupon.getCodigo() + "' está vencido.");
        }
        if (cupon.getUsosMaximos() != null && cupon.getUsos() >= cupon.getUsosMaximos()) {
            throw new ReglaNegocioException("El cupón '" + cupon.getCodigo() + "' ya alcanzó su límite de usos.");
        }
        BigDecimal minimo = cupon.getMontoMinimo() != null ? cupon.getMontoMinimo() : BigDecimal.ZERO;
        if (subtotal.compareTo(minimo) < 0) {
            throw new ReglaNegocioException("El cupón '" + cupon.getCodigo() + "' requiere un consumo mínimo de S/ "
                    + minimo.setScale(2, RoundingMode.HALF_UP).toPlainString() + ".");
        }

        BigDecimal descuento;
        if (cupon.getTipo() == TipoCupon.PORCENTAJE) {
            descuento = subtotal.multiply(cupon.getDescuento()).divide(CIEN, 2, RoundingMode.HALF_UP);
            if (cupon.getDescuentoMaximo() != null && descuento.compareTo(cupon.getDescuentoMaximo()) > 0) {
                descuento = cupon.getDescuentoMaximo();
            }
        } else {
            descuento = cupon.getDescuento();
        }
        if (descuento.compareTo(subtotal) > 0) descuento = subtotal;
        if (descuento.compareTo(BigDecimal.ZERO) < 0) descuento = BigDecimal.ZERO;
        descuento = descuento.setScale(2, RoundingMode.HALF_UP);
        return new ResultadoCupon(cupon, descuento);
    }

    @Transactional
    public void guardar(Cupon c) {
        c.setCodigo(c.getCodigo() == null ? "" : c.getCodigo().trim().toUpperCase());
        if (c.getMontoMinimo() == null) c.setMontoMinimo(BigDecimal.ZERO);
        if (c.getTipo() == null) c.setTipo(TipoCupon.MONTO_FIJO);
        if (c.getTipo() == TipoCupon.PORCENTAJE) {
            if (c.getDescuento() == null || c.getDescuento().compareTo(CIEN) > 0) {
                throw new ReglaNegocioException("Un descuento porcentual no puede superar 100%.");
            }
        } else {
            c.setDescuentoMaximo(null);
        }
        if (c.getFechaInicio() != null && c.getFechaFin() != null && c.getFechaFin().isBefore(c.getFechaInicio())) {
            throw new ReglaNegocioException("La fecha de fin no puede ser anterior a la fecha de inicio.");
        }
        if (c.getId() == null) {
            c.setUsos(0);
        } else {
            Cupon actual = repo.findById(c.getId())
                    .orElseThrow(() -> new ReglaNegocioException("El cupón no existe."));
            c.setUsos(actual.getUsos());
        }
        repo.save(c);
    }

    @Transactional
    public void eliminar(Integer id) {
        repo.deleteById(id);
        repo.flush();
    }
}
