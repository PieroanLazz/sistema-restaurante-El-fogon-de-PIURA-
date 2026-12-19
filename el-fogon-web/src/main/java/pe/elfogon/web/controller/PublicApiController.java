package pe.elfogon.web.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.elfogon.web.model.Categoria;
import pe.elfogon.web.model.Configuracion;
import pe.elfogon.web.model.Plato;
import pe.elfogon.web.service.CategoriaService;
import pe.elfogon.web.service.ConfiguracionService;
import pe.elfogon.web.service.PlatoService;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** API pública de solo lectura para la carta digital. */
@RestController
@RequestMapping("/api/public")
public class PublicApiController {

    private final ConfiguracionService configuracion;
    private final CategoriaService categorias;
    private final PlatoService platos;

    public PublicApiController(ConfiguracionService configuracion, CategoriaService categorias, PlatoService platos) {
        this.configuracion = configuracion;
        this.categorias = categorias;
        this.platos = platos;
    }

    @GetMapping("/menu")
    public Map<String, Object> menu() {
        Configuracion config = configuracion.obtener();

        Map<String, Object> restaurante = new LinkedHashMap<>();
        restaurante.put("nombre", config.getNombreComercial());
        restaurante.put("simboloMoneda", config.getSimboloMoneda());
        restaurante.put("costoEnvio", config.getCostoEnvio());
        restaurante.put("direccion", config.getDireccion());

        List<Map<String, Object>> listaCategorias = new ArrayList<>();
        for (Categoria categoria : categorias.listar()) {
            Map<String, Object> catMap = new LinkedHashMap<>();
            catMap.put("id", categoria.getId());
            catMap.put("nombre", categoria.getNombre());
            List<Map<String, Object>> listaPlatos = new ArrayList<>();
            for (Plato plato : platos.listarPorCategoria(categoria)) {
                Map<String, Object> platoMap = new LinkedHashMap<>();
                platoMap.put("id", plato.getId());
                platoMap.put("nombre", plato.getNombre());
                platoMap.put("descripcion", plato.getDescripcion());
                platoMap.put("precio", plato.getPrecio());
                platoMap.put("disponible", plato.isDisponible());
                listaPlatos.add(platoMap);
            }
            catMap.put("platos", listaPlatos);
            listaCategorias.add(catMap);
        }

        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("restaurante", restaurante);
        respuesta.put("categorias", listaCategorias);
        return respuesta;
    }
}
