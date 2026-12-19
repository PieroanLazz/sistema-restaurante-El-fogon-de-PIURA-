package pe.elfogon.web.service;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;
import pe.elfogon.web.exception.ReglaNegocioException;
import pe.elfogon.web.model.Plato;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Carrito de compras del pedido web, almacenado en la sesión HTTP.
 * Mapa: idPlato → cantidad.
 */
@Service
public class CarritoService {

    public static final String ATTR = "carritoWeb";
    private static final int CANTIDAD_MAXIMA = 99;

    private final PlatoService platos;

    public CarritoService(PlatoService platos) {
        this.platos = platos;
    }

    /** Línea del carrito con datos actuales del plato. */
    public static class LineaCarrito {
        private final Plato plato;
        private final int cantidad;
        public LineaCarrito(Plato plato, int cantidad) {
            this.plato = plato; this.cantidad = cantidad;
        }
        public Plato getPlato() { return plato; }
        public int getCantidad() { return cantidad; }
        public BigDecimal getSubtotal() {
            BigDecimal precio = plato.getPrecio() != null ? plato.getPrecio() : BigDecimal.ZERO;
            return precio.multiply(BigDecimal.valueOf(cantidad)).setScale(2, RoundingMode.HALF_UP);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<Integer, Integer> mapa(HttpSession session) {
        Object actual = session.getAttribute(ATTR);
        if (actual instanceof Map<?, ?> m) {
            return (Map<Integer, Integer>) m;
        }
        Map<Integer, Integer> nuevo = new LinkedHashMap<>();
        session.setAttribute(ATTR, nuevo);
        return nuevo;
    }

    public void agregar(HttpSession session, Integer platoId, int cantidad) {
        Plato plato = platos.buscar(platoId)
                .orElseThrow(() -> new ReglaNegocioException("El plato seleccionado no existe."));
        if (!plato.isDisponible()) {
            throw new ReglaNegocioException("El plato '" + plato.getNombre() + "' está agotado por ahora.");
        }
        if (cantidad <= 0) cantidad = 1;
        Map<Integer, Integer> map = mapa(session);
        int nueva = Math.min(CANTIDAD_MAXIMA, map.getOrDefault(platoId, 0) + cantidad);
        map.put(platoId, nueva);
    }

    public void actualizar(HttpSession session, List<Integer> ids, List<Integer> cantidades) {
        if (ids == null || cantidades == null) return;
        Map<Integer, Integer> map = mapa(session);
        for (int i = 0; i < ids.size(); i++) {
            Integer id = ids.get(i);
            if (id == null || !map.containsKey(id)) continue;
            Integer cant = i < cantidades.size() ? cantidades.get(i) : null;
            if (cant == null || cant <= 0) {
                map.remove(id);
            } else {
                map.put(id, Math.min(CANTIDAD_MAXIMA, cant));
            }
        }
    }

    public void quitar(HttpSession session, Integer platoId) {
        mapa(session).remove(platoId);
    }

    public void vaciar(HttpSession session) {
        session.removeAttribute(ATTR);
    }

    public int cantidadTotal(HttpSession session) {
        Object actual = session.getAttribute(ATTR);
        if (!(actual instanceof Map<?, ?> m)) return 0;
        int total = 0;
        for (Object valor : m.values()) {
            if (valor instanceof Integer i) total += i;
        }
        return total;
    }

    public List<LineaCarrito> lineas(HttpSession session) {
        Map<Integer, Integer> map = mapa(session);
        List<LineaCarrito> out = new ArrayList<>();
        List<Integer> quitar = new ArrayList<>();
        for (Map.Entry<Integer, Integer> e : map.entrySet()) {
            Optional<Plato> plato = platos.buscar(e.getKey());
            if (plato.isEmpty()) {
                quitar.add(e.getKey());
                continue;
            }
            out.add(new LineaCarrito(plato.get(), e.getValue()));
        }
        if (!quitar.isEmpty()) quitar.forEach(map::remove);
        return out;
    }

    public BigDecimal subtotal(List<LineaCarrito> lineas) {
        return lineas.stream().map(LineaCarrito::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
    }

    public List<Integer> ids(List<LineaCarrito> lineas) {
        return lineas.stream().map(l -> l.getPlato().getId()).toList();
    }

    public List<Integer> cantidades(List<LineaCarrito> lineas) {
        return lineas.stream().map(LineaCarrito::getCantidad).toList();
    }
}
