package pe.elfogon.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import pe.elfogon.web.model.*;
import pe.elfogon.web.repository.CategoriaRepository;
import pe.elfogon.web.repository.PlatoRepository;
import pe.elfogon.web.repository.UsuarioRepository;
import pe.elfogon.web.service.ConfiguracionService;

import java.math.BigDecimal;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Pruebas de autenticación, roles y endpoints públicos de la capa web. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecurityWebTest {

    @Autowired private MockMvc mvc;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private CategoriaRepository categorias;
    @Autowired private PlatoRepository platos;
    @Autowired private PasswordEncoder encoder;
    @Autowired private ConfiguracionService configuracion;

    private static final String ADMIN = "admin@test.pe";
    private static final String MOZO = "mozo@test.pe";

    @BeforeEach
    void setUp() {
        configuracion.obtener();
        crearUsuario("Administrador", ADMIN, "admin123", Rol.ADMIN, true);
        crearUsuario("Mozo", MOZO, "mozo123", Rol.MOZO, true);

        Categoria cat = new Categoria();
        cat.setNombre("Piqueos");
        cat = categorias.save(cat);
        Plato plato = new Plato();
        plato.setCategoria(cat);
        plato.setNombre("Chifles piuranos");
        plato.setPrecio(new BigDecimal("12.00"));
        plato.setDisponible(true);
        platos.save(plato);
    }

    private Usuario crearUsuario(String nombre, String correo, String password, Rol rol, boolean activo) {
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setCorreo(correo);
        u.setContrasena(encoder.encode(password));
        u.setRol(rol);
        u.setActivo(activo);
        return usuarios.save(u);
    }

    @Test
    void paginasYApiPublicaSonAccesiblesSinLogin() throws Exception {
        mvc.perform(get("/carta")).andExpect(status().isOk());
        mvc.perform(get("/login")).andExpect(status().isOk());
        mvc.perform(get("/api/public/menu"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.restaurante.nombre").exists())
                .andExpect(jsonPath("$.categorias[0].nombre").value("Piqueos"))
                .andExpect(jsonPath("$.categorias[0].platos[0].nombre").value("Chifles piuranos"));
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void paginasPrivadasRedirigenAlLogin() throws Exception {
        mvc.perform(get("/")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/pedidos")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/cocina")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/zonas")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void apiRestExigeBasicYrolAdmin() throws Exception {
        mvc.perform(get("/api/platos")).andExpect(status().isUnauthorized());

        mvc.perform(get("/api/platos").with(httpBasic(ADMIN, "admin123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Chifles piuranos"));

        mvc.perform(get("/api/platos").with(httpBasic(MOZO, "mozo123")))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/platos").with(httpBasic(ADMIN, "clave-mala")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginFormularioFuncionaYRechazaCredencialesInvalidas() throws Exception {
        mvc.perform(post("/login").with(csrf())
                        .param("username", ADMIN).param("password", "admin123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(authenticated().withUsername(ADMIN));

        mvc.perform(post("/login").with(csrf())
                        .param("username", ADMIN).param("password", "incorrecta"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    void usuarioInactivoNoPuedeIniciarSesion() throws Exception {
        Usuario mozo = usuarios.findByCorreoIgnoreCase(MOZO).orElseThrow();
        mozo.setActivo(false);
        usuarios.save(mozo);

        mvc.perform(post("/login").with(csrf())
                        .param("username", MOZO).param("password", "mozo123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    void csrfProtegeFormulariosPost() throws Exception {
        mvc.perform(post("/login").param("username", ADMIN).param("password", "admin123"))
                .andExpect(status().isForbidden());
    }

    @Test
    void logoutRedirigeAlLoginConMensaje() throws Exception {
        mvc.perform(post("/logout").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout"));
    }

    @Test
    @WithMockUser(username = "mozo@test.pe", roles = "MOZO")
    void mozoOperaPedidosYMesasPeroNoAdministracion() throws Exception {
        mvc.perform(get("/pedidos")).andExpect(status().isOk());
        mvc.perform(get("/mesas")).andExpect(status().isOk());
        mvc.perform(get("/caja")).andExpect(status().isOk());
        mvc.perform(get("/cocina")).andExpect(status().isForbidden());
        mvc.perform(get("/zonas")).andExpect(status().isForbidden());
        mvc.perform(get("/usuarios")).andExpect(status().isForbidden());
        mvc.perform(get("/reportes/ventas")).andExpect(status().isForbidden());
        mvc.perform(get("/platos")).andExpect(status().isForbidden());
        // Aunque la URL esté permitida para el rol, @PreAuthorize bloquea abrir caja a un mozo.
        mvc.perform(post("/caja/abrir").with(csrf()).param("montoInicial", "10"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "cocina@test.pe", roles = "COCINA")
    void cocinaSoloAccedeATableroYPlatos() throws Exception {
        mvc.perform(get("/cocina")).andExpect(status().isOk());
        mvc.perform(get("/platos")).andExpect(status().isOk());
        mvc.perform(get("/pedidos")).andExpect(status().isForbidden());
        mvc.perform(get("/caja")).andExpect(status().isForbidden());
        mvc.perform(get("/zonas")).andExpect(status().isForbidden());
        mvc.perform(get("/platos/nuevo")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "caja@test.pe", roles = "CAJA")
    void cajaAccedeACajaYReportesPeroNoAdministracion() throws Exception {
        mvc.perform(get("/caja")).andExpect(status().isOk());
        mvc.perform(get("/reportes/ventas")).andExpect(status().isOk());
        mvc.perform(get("/pedidos")).andExpect(status().isOk());
        mvc.perform(get("/cocina")).andExpect(status().isForbidden());
        mvc.perform(get("/configuracion")).andExpect(status().isForbidden());
        mvc.perform(get("/cupones")).andExpect(status().isForbidden());
        mvc.perform(get("/usuarios")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@test.pe", roles = "ADMIN")
    void adminAccedeATodosLosModulos() throws Exception {
        for (String url : new String[]{"/", "/pedidos", "/pedidos/nuevo", "/cocina", "/caja", "/mesas",
                "/zonas", "/categorias", "/platos", "/platos/nuevo", "/cupones", "/usuarios",
                "/configuracion", "/reportes/ventas", "/reservas", "/clientes", "/perfil"}) {
            mvc.perform(get(url)).andExpect(status().isOk());
        }
    }
}
