package pe.elfogon.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import pe.elfogon.web.exception.ReglaNegocioException;
import pe.elfogon.web.model.*;
import pe.elfogon.web.repository.*;
import pe.elfogon.web.service.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas de integración de las reglas de operación del restaurante
 * (pedidos, cupones, cocina, pagos, caja, comprobantes y reportes) sobre H2.
 */
@SpringBootTest
@Transactional
class OperacionRestauranteIntegrationTest {

    @Autowired private PedidoService pedidos;
    @Autowired private PagoService pagos;
    @Autowired private CajaService caja;
    @Autowired private CuponService cupones;
    @Autowired private ComprobanteService comprobantes;
    @Autowired private BoletaPdfService boletaPdf;
    @Autowired private ConfiguracionService configuracion;
    @Autowired private ReporteService reportes;
    @Autowired private PasswordEncoder encoder;

    @Autowired private CategoriaRepository categoriaRepo;
    @Autowired private PlatoRepository platoRepo;
    @Autowired private ZonaRepository zonaRepo;
    @Autowired private MesaRepository mesaRepo;
    @Autowired private ClienteRepository clienteRepo;
    @Autowired private UsuarioRepository usuarioRepo;
    @Autowired private CuponRepository cuponRepo;
    @Autowired private PedidoRepository pedidoRepo;

    private Cliente cliente;
    private Mesa mesa1;
    private Mesa mesa2;
    private Plato platoFondo;   // 42.00
    private Plato platoEntrada; // 28.00
    private Plato platoBebida;  // 10.00
    private Plato platoAgotado;
    private Usuario admin;
    private Usuario cajero;
    private Usuario mozo;

    @BeforeEach
    void setUp() {
        configuracion.obtener();

        Categoria categoria = new Categoria();
        categoria.setNombre("Carta de prueba");
        categoria = categoriaRepo.save(categoria);

        platoFondo = crearPlato(categoria, "Arroz con pato", "42.00", true);
        platoEntrada = crearPlato(categoria, "Cebiche norteño", "28.00", true);
        platoBebida = crearPlato(categoria, "Chicha de jora", "10.00", true);
        platoAgotado = crearPlato(categoria, "Especial agotado", "15.00", false);

        Zona zona = new Zona();
        zona.setNombre("Salón principal");
        zona.setCapacidad(30);
        zona = zonaRepo.save(zona);
        mesa1 = crearMesa(zona, 1);
        mesa2 = crearMesa(zona, 2);

        cliente = new Cliente();
        cliente.setNombre("Cliente Prueba");
        cliente.setCorreo("cliente@test.pe");
        cliente.setTelefono("999888777");
        cliente = clienteRepo.save(cliente);

        admin = crearUsuario("Admin Prueba", "admin@test.pe", "admin123", Rol.ADMIN);
        cajero = crearUsuario("Cajero Prueba", "caja@test.pe", "caja123", Rol.CAJA);
        mozo = crearUsuario("Mozo Prueba", "mozo@test.pe", "mozo123", Rol.MOZO);
    }

    // ---------- helpers ----------

    private Plato crearPlato(Categoria cat, String nombre, String precio, boolean disponible) {
        Plato p = new Plato();
        p.setCategoria(cat);
        p.setNombre(nombre);
        p.setPrecio(new BigDecimal(precio));
        p.setDisponible(disponible);
        return platoRepo.save(p);
    }

    private Mesa crearMesa(Zona zona, int numero) {
        Mesa m = new Mesa();
        m.setZona(zona);
        m.setNumero(numero);
        m.setCapacidad(4);
        m.setActivo(true);
        return mesaRepo.save(m);
    }

    private Usuario crearUsuario(String nombre, String correo, String password, Rol rol) {
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setCorreo(correo);
        u.setContrasena(encoder.encode(password));
        u.setRol(rol);
        u.setActivo(true);
        return usuarioRepo.save(u);
    }

    private Cupon crearCupon(String codigo, TipoCupon tipo, String descuento, String minimo,
                             String maximo, Integer usosMaximos) {
        Cupon c = new Cupon();
        c.setCodigo(codigo);
        c.setTipo(tipo);
        c.setDescuento(new BigDecimal(descuento));
        c.setMontoMinimo(new BigDecimal(minimo));
        if (maximo != null) c.setDescuentoMaximo(new BigDecimal(maximo));
        c.setUsosMaximos(usosMaximos);
        c.setActivo(true);
        cupones.guardar(c);
        return cuponRepo.findByCodigoIgnoreCase(codigo).orElseThrow();
    }

    private Pedido registrarMesa(Mesa mesa, Plato plato, int cantidad, String codigoCupon) {
        return pedidos.registrar(cliente.getId(), mesa.getId(), Modalidad.MESA, null, codigoCupon,
                null, List.of(plato.getId()), List.of(cantidad), "POS", null);
    }

    private Pedido registrarRecojo(Plato plato, int cantidad, String codigoCupon) {
        return pedidos.registrar(cliente.getId(), null, Modalidad.RECOJO, null, codigoCupon,
                null, List.of(plato.getId()), List.of(cantidad), "POS", null);
    }

    private Pedido registrarDelivery(Plato plato, int cantidad) {
        return pedidos.registrar(cliente.getId(), null, Modalidad.DELIVERY, "Av. Siempre Viva 123",
                null, "Sin cebolla", List.of(plato.getId()), List.of(cantidad), "WEB", "YAPE");
    }

    private static void assertMensaje(ReglaNegocioException e, String parte) {
        assertTrue(e.getMessage().toLowerCase().contains(parte.toLowerCase()),
                "Mensaje inesperado: " + e.getMessage());
    }

    // ---------- pedidos y cupones ----------

    @Test
    void registraPedidoMesaConCuponYBloqueaSegundoPedidoActivo() {
        crearCupon("TEST10", TipoCupon.PORCENTAJE, "10", "20", "8", 1);

        Pedido p = registrarMesa(mesa1, platoFondo, 2, "test10");

        assertNotNull(p.getId());
        assertTrue(p.getCodigo().startsWith("P-"));
        assertEquals(EstadoPedido.RECIBIDO, p.getEstado());
        assertEquals(Modalidad.MESA, p.getModalidad());
        assertEquals("POS", p.getOrigen());
        assertFalse(p.isPagado());
        assertEquals(mesa1.getId(), p.getMesa().getId());
        assertEquals(cliente.getId(), p.getCliente().getId());
        assertNotNull(p.getCupon());
        assertEquals(new BigDecimal("84.00"), p.getSubtotal());
        assertEquals(new BigDecimal("0.00"), p.getEnvio());
        assertEquals(new BigDecimal("8.00"), p.getDescuento());
        assertEquals(new BigDecimal("76.00"), p.getTotal());
        assertEquals(1, p.getDetalles().size());
        assertEquals(2, p.getDetalles().get(0).getCantidad());

        // La mesa ya tiene un pedido activo.
        ReglaNegocioException e = assertThrows(ReglaNegocioException.class,
                () -> registrarMesa(mesa1, platoEntrada, 1, null));
        assertMensaje(e, "activo");
        assertTrue(pedidos.pedidoActivoDeMesa(mesa1.getId()).isPresent());

        // Otra mesa sí puede recibir un pedido.
        assertDoesNotThrow(() -> registrarMesa(mesa2, platoEntrada, 1, null));
    }

    @Test
    void deliverySumaEnvioYExigeDireccionYCliente() {
        ReglaNegocioException sinDireccion = assertThrows(ReglaNegocioException.class,
                () -> pedidos.registrar(cliente.getId(), null, Modalidad.DELIVERY, "  ", null,
                        null, List.of(platoFondo.getId()), List.of(1), "POS", null));
        assertMensaje(sinDireccion, "dirección");

        ReglaNegocioException sinCliente = assertThrows(ReglaNegocioException.class,
                () -> pedidos.registrar(null, null, Modalidad.DELIVERY, "Av. Lima 123", null,
                        null, List.of(platoFondo.getId()), List.of(1), "POS", null));
        assertMensaje(sinCliente, "cliente");

        Pedido delivery = registrarDelivery(platoFondo, 1);
        assertEquals(new BigDecimal("42.00"), delivery.getSubtotal());
        assertEquals(new BigDecimal("6.00"), delivery.getEnvio());
        assertEquals(new BigDecimal("48.00"), delivery.getTotal());
        assertEquals("WEB", delivery.getOrigen());
        assertEquals("YAPE", delivery.getMetodoPagoPreferido());
        assertEquals("Av. Siempre Viva 123", delivery.getDireccion());

        Pedido recojo = registrarRecojo(platoEntrada, 1, null);
        assertEquals(new BigDecimal("0.00"), recojo.getEnvio());
        assertEquals(new BigDecimal("28.00"), recojo.getTotal());
    }

    @Test
    void registrarValidaPlatosDisponiblesYCantidades() {
        ReglaNegocioException agotado = assertThrows(ReglaNegocioException.class,
                () -> registrarRecojo(platoAgotado, 1, null));
        assertMensaje(agotado, "no está disponible");

        ReglaNegocioException sinPlatos = assertThrows(ReglaNegocioException.class,
                () -> pedidos.registrar(cliente.getId(), null, Modalidad.RECOJO, null, null,
                        null, List.of(), List.of(), "POS", null));
        assertMensaje(sinPlatos, "al menos un plato");

        ReglaNegocioException cantidadCero = assertThrows(ReglaNegocioException.class,
                () -> pedidos.registrar(cliente.getId(), null, Modalidad.RECOJO, null, null,
                        null, List.of(platoFondo.getId()), List.of(0), "POS", null));
        assertMensaje(cantidadCero, "al menos un plato");
    }

    @Test
    void agregarItemsRecalculaTotalesYRetiraCuponSiDejaDeSerValido() {
        crearCupon("FIJO5", TipoCupon.MONTO_FIJO, "5", "30", null, null);
        Pedido p = registrarMesa(mesa1, platoFondo, 1, "FIJO5");
        assertEquals(new BigDecimal("42.00"), p.getSubtotal());
        assertEquals(new BigDecimal("5.00"), p.getDescuento());
        assertEquals(new BigDecimal("37.00"), p.getTotal());

        Pedido actualizado = pedidos.agregarItems(p.getId(), List.of(platoEntrada.getId()), List.of(1));
        assertEquals(new BigDecimal("70.00"), actualizado.getSubtotal());
        assertEquals(new BigDecimal("5.00"), actualizado.getDescuento());
        assertEquals(new BigDecimal("65.00"), actualizado.getTotal());
        assertEquals(2, actualizado.getDetalles().size());

        // Si el cupón alcanza su límite de usos, al agregar platos se retira sin bloquear el pedido.
        crearCupon("UNICO", TipoCupon.PORCENTAJE, "10", "0", "5", 1);
        Pedido pedidoCupon = registrarRecojo(platoFondo, 1, "UNICO");
        assertEquals(new BigDecimal("4.20"), pedidoCupon.getDescuento()); // 10% de 42
        Cupon unico = cuponRepo.findByCodigoIgnoreCase("UNICO").orElseThrow();
        unico.setUsos(1);
        cuponRepo.save(unico);

        Pedido sinCupon = pedidos.agregarItems(pedidoCupon.getId(), List.of(platoBebida.getId()), List.of(1));
        assertNull(sinCupon.getCupon());
        assertEquals(new BigDecimal("52.00"), sinCupon.getSubtotal());
        assertEquals(new BigDecimal("0.00"), sinCupon.getDescuento());
        assertEquals(new BigDecimal("52.00"), sinCupon.getTotal());
    }

    // ---------- estados / cocina ----------

    @Test
    void transicionesDeEstadoRespetanPagoYModalidad() {
        Pedido p = registrarMesa(mesa1, platoFondo, 1, null);

        ReglaNegocioException salto = assertThrows(ReglaNegocioException.class,
                () -> pedidos.cambiarEstado(p.getId(), EstadoPedido.LISTO));
        assertMensaje(salto, "No se puede cambiar");

        pedidos.cambiarEstado(p.getId(), EstadoPedido.EN_PREPARACION);
        pedidos.cambiarEstado(p.getId(), EstadoPedido.LISTO);
        assertEquals(EstadoPedido.LISTO, pedidos.buscar(p.getId()).orElseThrow().getEstado());

        ReglaNegocioException enCaminoMesa = assertThrows(ReglaNegocioException.class,
                () -> pedidos.cambiarEstado(p.getId(), EstadoPedido.EN_CAMINO));
        assertMensaje(enCaminoMesa, "delivery");

        ReglaNegocioException entregarSinPago = assertThrows(ReglaNegocioException.class,
                () -> pedidos.cambiarEstado(p.getId(), EstadoPedido.ENTREGADO));
        assertMensaje(entregarSinPago, "pago");

        caja.abrir(new BigDecimal("0"), cajero);
        pagos.cobrar(p.getId(), MetodoPago.EFECTIVO, new BigDecimal("50"), null, null, false, cajero);
        Pedido entregado = pedidos.cambiarEstado(p.getId(), EstadoPedido.ENTREGADO);
        assertEquals(EstadoPedido.ENTREGADO, entregado.getEstado());

        ReglaNegocioException cancelarPagado = assertThrows(ReglaNegocioException.class,
                () -> pedidos.cambiarEstado(p.getId(), EstadoPedido.CANCELADO));
        assertMensaje(cancelarPagado, "ya fue pagado");

        // Un pedido impago sí puede cancelarse.
        Pedido recojo = registrarRecojo(platoEntrada, 1, null);
        assertEquals(EstadoPedido.CANCELADO, pedidos.cambiarEstado(recojo.getId(), EstadoPedido.CANCELADO).getEstado());
    }

    @Test
    void deliveryPuedeIrEnCaminoPeroEntregarExigePago() {
        Pedido delivery = registrarDelivery(platoFondo, 1);
        pedidos.cambiarEstado(delivery.getId(), EstadoPedido.EN_PREPARACION);
        pedidos.cambiarEstado(delivery.getId(), EstadoPedido.LISTO);
        Pedido enCamino = pedidos.cambiarEstado(delivery.getId(), EstadoPedido.EN_CAMINO);
        assertEquals(EstadoPedido.EN_CAMINO, enCamino.getEstado());

        ReglaNegocioException sinPago = assertThrows(ReglaNegocioException.class,
                () -> pedidos.cambiarEstado(delivery.getId(), EstadoPedido.ENTREGADO));
        assertMensaje(sinPago, "pago");

        caja.abrir(BigDecimal.ZERO, cajero);
        pagos.cobrar(delivery.getId(), MetodoPago.YAPE, null, null, "OP-123", false, cajero);
        assertEquals(EstadoPedido.ENTREGADO,
                pedidos.cambiarEstado(delivery.getId(), EstadoPedido.ENTREGADO).getEstado());
    }

    // ---------- pagos y caja ----------

    @Test
    void cobroEnEfectivoCalculaVueltoPropinaYActualizaCupon() {
        crearCupon("PAGO10", TipoCupon.PORCENTAJE, "10", "20", "8", 1);
        Pedido p = registrarMesa(mesa1, platoFondo, 2, "PAGO10"); // 84 - 8 = 76
        caja.abrir(new BigDecimal("100"), cajero);

        ReglaNegocioException sinCaja = assertThrows(ReglaNegocioException.class,
                () -> pagos.cobrar(p.getId(), MetodoPago.EFECTIVO, new BigDecimal("80"), new BigDecimal("-1"),
                        null, false, cajero));
        assertMensaje(sinCaja, "propina");

        ReglaNegocioException cajaOcupada = assertThrows(ReglaNegocioException.class,
                () -> caja.abrir(BigDecimal.ZERO, cajero));
        assertMensaje(cajaOcupada, "Ya hay una sesión");

        Pago pago = pagos.cobrar(p.getId(), MetodoPago.EFECTIVO, new BigDecimal("100"),
                new BigDecimal("2"), null, false, cajero);

        assertEquals(MetodoPago.EFECTIVO, pago.getMetodo());
        assertEquals(new BigDecimal("76.00"), pago.getMonto());
        assertEquals(new BigDecimal("100.00"), pago.getMontoRecibido());
        assertEquals(new BigDecimal("22.00"), pago.getVuelto()); // 100 - (76 + 2)
        assertEquals(new BigDecimal("2.00"), pago.getPropina());
        assertEquals(cajero.getId(), pago.getUsuario().getId());
        assertNotNull(pago.getSesionCaja());
        assertTrue(pago.getSesionCaja().isAbierta());

        Pedido trasPago = pedidos.buscar(p.getId()).orElseThrow();
        assertTrue(trasPago.isPagado());
        assertEquals(EstadoPedido.RECIBIDO, trasPago.getEstado());
        assertEquals(1, cuponRepo.findByCodigoIgnoreCase("PAGO10").orElseThrow().getUsos());

        ReglaNegocioException doble = assertThrows(ReglaNegocioException.class,
                () -> pagos.cobrar(p.getId(), MetodoPago.EFECTIVO, new BigDecimal("100"), null, null, false, cajero));
        assertMensaje(doble, "ya fue pagado");

        // Efectivo insuficiente
        Pedido p2 = registrarMesa(mesa2, platoEntrada, 1, null); // 28
        ReglaNegocioException insuficiente = assertThrows(ReglaNegocioException.class,
                () -> pagos.cobrar(p2.getId(), MetodoPago.EFECTIVO, new BigDecimal("20"), null, null, false, cajero));
        assertMensaje(insuficiente, "menor al total");
        assertFalse(pedidos.buscar(p2.getId()).orElseThrow().isPagado());
        assertTrue(pagos.buscarPorPedido(p2.getId()).isEmpty());

        // Pago electrónico con entrega inmediata
        Pago yape = pagos.cobrar(p2.getId(), MetodoPago.YAPE, null, null, "OP-778899", true, cajero);
        assertNull(yape.getMontoRecibido());
        assertEquals(new BigDecimal("0.00"), yape.getVuelto());
        assertEquals("OP-778899", yape.getReferencia());
        assertEquals(EstadoPedido.ENTREGADO, pedidos.buscar(p2.getId()).orElseThrow().getEstado());
    }

    @Test
    void cobroValidaUsuarioMetodoCajaAbiertaYCuponAgotado() {
        Pedido p = registrarRecojo(platoFondo, 1, null);

        ReglaNegocioException sinUsuario = assertThrows(ReglaNegocioException.class,
                () -> pagos.cobrar(p.getId(), MetodoPago.EFECTIVO, new BigDecimal("50"), null, null, false, null));
        assertMensaje(sinUsuario, "iniciar sesión");

        caja.abrir(BigDecimal.ZERO, cajero);
        ReglaNegocioException sinMetodo = assertThrows(ReglaNegocioException.class,
                () -> pagos.cobrar(p.getId(), null, new BigDecimal("50"), null, null, false, cajero));
        assertMensaje(sinMetodo, "método de pago");

        // Caja cerrada rechaza el cobro
        SesionCaja sesion = caja.sesionAbierta().orElseThrow();
        caja.cerrar(sesion.getId(), BigDecimal.ZERO, null);
        ReglaNegocioException sinCaja = assertThrows(ReglaNegocioException.class,
                () -> pagos.cobrar(p.getId(), MetodoPago.EFECTIVO, new BigDecimal("50"), null, null, false, cajero));
        assertMensaje(sinCaja, "caja abierta");
        assertFalse(pedidos.buscar(p.getId()).orElseThrow().isPagado());

        // Cupón agotado entre el registro y el cobro
        caja.abrir(BigDecimal.ZERO, cajero);
        crearCupon("AGOTA", TipoCupon.MONTO_FIJO, "5", "0", null, 1);
        Pedido conCupon = registrarRecojo(platoEntrada, 1, "AGOTA");
        Cupon cupon = cuponRepo.findByCodigoIgnoreCase("AGOTA").orElseThrow();
        cupon.setUsos(1);
        cuponRepo.save(cupon);
        ReglaNegocioException agotado = assertThrows(ReglaNegocioException.class,
                () -> pagos.cobrar(conCupon.getId(), MetodoPago.EFECTIVO, new BigDecimal("50"), null, null,
                        false, cajero));
        assertMensaje(agotado, "límite de usos");
        assertTrue(pagos.buscarPorPedido(conCupon.getId()).isEmpty());
    }

    @Test
    void cajaCalculaResumenYCierraSesion() {
        assertTrue(caja.sesionAbierta().isEmpty());
        ReglaNegocioException negativo = assertThrows(ReglaNegocioException.class,
                () -> caja.abrir(new BigDecimal("-1"), cajero));
        assertMensaje(negativo, "negativo");

        SesionCaja sesion = caja.abrir(new BigDecimal("50"), cajero);
        assertEquals(new BigDecimal("50.00"), sesion.getMontoInicial());
        assertTrue(caja.sesionAbierta().isPresent());

        Pedido p1 = registrarRecojo(platoFondo, 1, null);   // 42, efectivo, propina 2 -> 44
        Pedido p2 = registrarRecojo(platoEntrada, 1, null); // 28, YAPE
        Pedido p3 = registrarRecojo(platoBebida, 1, null);  // 10, tarjeta, propina 1 -> 11
        pagos.cobrar(p1.getId(), MetodoPago.EFECTIVO, new BigDecimal("50"), new BigDecimal("2"), null, false, cajero);
        pagos.cobrar(p2.getId(), MetodoPago.YAPE, null, null, "YAPE-1", false, cajero);
        pagos.cobrar(p3.getId(), MetodoPago.TARJETA, null, new BigDecimal("1"), "VISA-1", false, cajero);

        CajaService.ResumenCaja resumen = caja.resumen(sesion);
        assertEquals(3, resumen.cantidadPagos());
        assertEquals(new BigDecimal("80.00"), resumen.ventas());
        assertEquals(new BigDecimal("3.00"), resumen.propinas());
        assertEquals(new BigDecimal("44.00"), resumen.efectivo());
        assertEquals(new BigDecimal("39.00"), resumen.otrosMedios());
        assertEquals(new BigDecimal("94.00"), resumen.esperadoEnCaja()); // 50 + 44
        assertEquals(3, caja.pagosDe(sesion).size());

        ReglaNegocioException sinContado = assertThrows(ReglaNegocioException.class,
                () -> caja.cerrar(sesion.getId(), null, null));
        assertMensaje(sinContado, "monto de efectivo");

        SesionCaja cerrada = caja.cerrar(sesion.getId(), new BigDecimal("94"), "Cuadra caja");
        assertEquals(EstadoSesionCaja.CERRADA, cerrada.getEstado());
        assertEquals(new BigDecimal("94.00"), cerrada.getMontoEsperado());
        assertEquals(new BigDecimal("94.00"), cerrada.getMontoContado());
        assertEquals(0, cerrada.getDiferencia().compareTo(BigDecimal.ZERO));
        assertEquals("Cuadra caja", cerrada.getObservacion());
        assertNotNull(cerrada.getFechaCierre());
        assertTrue(caja.sesionAbierta().isEmpty());

        ReglaNegocioException dobleCierre = assertThrows(ReglaNegocioException.class,
                () -> caja.cerrar(sesion.getId(), BigDecimal.ZERO, null));
        assertMensaje(dobleCierre, "ya está cerrada");

        // Se puede abrir una nueva sesión tras cerrar y cobrar con ella.
        SesionCaja nueva = caja.abrir(BigDecimal.ZERO, cajero);
        Pedido p4 = registrarRecojo(platoBebida, 1, null);
        pagos.cobrar(p4.getId(), MetodoPago.EFECTIVO, new BigDecimal("10"), null, null, true, cajero);
        assertEquals(new BigDecimal("10.00"), caja.resumen(nueva).esperadoEnCaja());
    }

    // ---------- comprobantes ----------

    @Test
    void boletaConCorrelativoIgvYpdf() {
        Pedido p1 = registrarRecojo(platoFondo, 2, null); // 84.00
        ComprobanteDatos datos = new ComprobanteDatos();
        datos.setTipoComprobante("BOLETA");
        datos.setTipoDocIdentidad("DNI");
        datos.setNumDocIdentidad("12345678");
        datos.setNombreCompleto("Piero Lazo");
        datos.setCorreo("piero@correo.com");

        Comprobante c1 = comprobantes.emitir(p1.getId(), datos, cajero);
        assertEquals(TipoComprobante.BOLETA, c1.getTipo());
        assertEquals("B001", c1.getSerie());
        assertEquals(1, c1.getNumero());
        assertEquals("B001-00000001", c1.getNumeroFormateado());
        assertEquals("boleta_B001-00000001.pdf", c1.getArchivoPdf());
        assertEquals("DNI", c1.getTipoDoc());
        assertEquals(new BigDecimal("84.00"), c1.getSubtotal());
        assertEquals(new BigDecimal("0.00"), c1.getEnvio());
        assertEquals(new BigDecimal("0.00"), c1.getDescuento());
        assertEquals(new BigDecimal("84.00"), c1.getTotal());
        assertEquals(new BigDecimal("12.81"), c1.getImpuesto()); // IGV incluido 18%
        assertEquals(cajero.getId(), c1.getUsuario().getId());

        // Reemitir devuelve el mismo comprobante (no consume otro número).
        Comprobante repetido = comprobantes.emitir(p1.getId(), datos, cajero);
        assertEquals(c1.getId(), repetido.getId());
        assertEquals(1, repetido.getNumero());

        // El correlativo sigue por tipo y serie.
        Pedido p2 = registrarRecojo(platoEntrada, 1, null);
        datos.setNumDocIdentidad("87654321");
        datos.setNombreCompleto("Ana Torres");
        Comprobante c2 = comprobantes.emitir(p2.getId(), datos, cajero);
        assertEquals(2, c2.getNumero());
        assertEquals(1, comprobantes.buscarPorPedido(p1.getId()).orElseThrow().getNumero());

        byte[] pdf = boletaPdf.generar(c1, p1, configuracion.obtener(), null);
        assertTrue(pdf.length > 1000);
        assertEquals("%PDF", new String(pdf, 0, 4));
    }

    @Test
    void facturaValidaRucDireccionYReglasDeDocumento() {
        Pedido p = registrarRecojo(platoFondo, 1, null); // 42.00

        ComprobanteDatos datos = new ComprobanteDatos();
        datos.setTipoComprobante("FACTURA");
        datos.setTipoDocIdentidad("DNI");
        datos.setNumDocIdentidad("12345678");
        datos.setNombreCompleto("Empresa SAC");
        datos.setDireccion("Av. Fiscal 123");
        ReglaNegocioException dni = assertThrows(ReglaNegocioException.class,
                () -> comprobantes.emitir(p.getId(), datos, cajero));
        assertMensaje(dni, "RUC");

        datos.setTipoDocIdentidad("RUC");
        datos.setNumDocIdentidad("30123456789");
        ReglaNegocioException rucInvalido = assertThrows(ReglaNegocioException.class,
                () -> comprobantes.emitir(p.getId(), datos, cajero));
        assertMensaje(rucInvalido, "empezar con 10 o 20");

        datos.setNumDocIdentidad("20123456789");
        datos.setDireccion(" ");
        ReglaNegocioException sinDireccion = assertThrows(ReglaNegocioException.class,
                () -> comprobantes.emitir(p.getId(), datos, cajero));
        assertMensaje(sinDireccion, "dirección fiscal");

        datos.setDireccion("Av. Fiscal 123, Piura");
        datos.setCorreo("facturacion@empresa.pe");
        Comprobante factura = comprobantes.emitir(p.getId(), datos, cajero);
        assertEquals(TipoComprobante.FACTURA, factura.getTipo());
        assertEquals("F001", factura.getSerie());
        assertEquals(1, factura.getNumero());
        assertEquals("factura_F001-00000001.pdf", factura.getArchivoPdf());
        assertEquals("20123456789", factura.getNumDoc());
        assertEquals(new BigDecimal("42.00"), factura.getTotal());

        byte[] pdf = boletaPdf.generar(factura, p, configuracion.obtener(), null);
        assertEquals("%PDF", new String(pdf, 0, 4));
    }

    @Test
    void comprobanteValidaDocumentoYRechazaPedidoCancelado() {
        Pedido p = registrarRecojo(platoEntrada, 1, null);
        ComprobanteDatos datos = new ComprobanteDatos();
        datos.setTipoComprobante("BOLETA");
        datos.setTipoDocIdentidad("DNI");
        datos.setNumDocIdentidad("12345"); // DNI inválido
        datos.setNombreCompleto("Cliente");
        ReglaNegocioException dni = assertThrows(ReglaNegocioException.class,
                () -> comprobantes.emitir(p.getId(), datos, cajero));
        assertMensaje(dni, "8 dígitos");

        datos.setNumDocIdentidad("12345678");
        datos.setNombreCompleto(" ");
        ReglaNegocioException nombre = assertThrows(ReglaNegocioException.class,
                () -> comprobantes.emitir(p.getId(), datos, cajero));
        assertMensaje(nombre, "nombre");

        datos.setNombreCompleto("Cliente");
        datos.setCorreo("correo-malo");
        ReglaNegocioException correo = assertThrows(ReglaNegocioException.class,
                () -> comprobantes.emitir(p.getId(), datos, cajero));
        assertMensaje(correo, "correo");

        // CE válido
        datos.setCorreo(null);
        datos.setTipoDocIdentidad("CE");
        datos.setNumDocIdentidad("AB123456");
        Comprobante ce = comprobantes.emitir(p.getId(), datos, cajero);
        assertEquals("CE", ce.getTipoDoc());

        Pedido cancelado = registrarRecojo(platoBebida, 1, null);
        pedidos.cambiarEstado(cancelado.getId(), EstadoPedido.CANCELADO);
        ReglaNegocioException canceladoEx = assertThrows(ReglaNegocioException.class,
                () -> comprobantes.emitir(cancelado.getId(), datos, cajero));
        assertMensaje(canceladoEx, "cancelado");
    }

    // ---------- reportes ----------

    @Test
    void reporteVentasConsideraSoloPedidosPagadosDelRangoYCsv() {
        caja.abrir(BigDecimal.ZERO, cajero);

        Pedido p1 = registrarRecojo(platoFondo, 1, null);   // 42
        Pedido p2 = registrarDelivery(platoEntrada, 1);     // 28 + 6 = 34
        Pedido p3 = registrarRecojo(platoBebida, 1, null);  // 10 (quedará impago)
        Pedido cancelado = registrarRecojo(platoBebida, 1, null);
        pedidos.cambiarEstado(cancelado.getId(), EstadoPedido.CANCELADO);

        pagos.cobrar(p1.getId(), MetodoPago.EFECTIVO, new BigDecimal("50"), new BigDecimal("2"), null, false, cajero);
        pagos.cobrar(p2.getId(), MetodoPago.YAPE, null, new BigDecimal("1"), "OP-1", false, cajero);

        ReporteService.ReporteVentas r = reportes.generar(LocalDate.now(), LocalDate.now());
        assertEquals(new BigDecimal("76.00"), r.getTotalVentas()); // 42 + 34
        assertEquals(2, r.getCantidadVentas());
        assertEquals(new BigDecimal("38.00"), r.getTicketPromedio());
        assertEquals(new BigDecimal("3.00"), r.getTotalPropinas());
        assertEquals(4, r.getTotalPedidos());
        assertEquals(1, r.getPedidosCancelados());
        assertEquals(1, r.getPorDia().size());
        assertEquals(new BigDecimal("76.00"), r.getPorDia().get(0).getTotal());
        assertEquals(2, r.getPorMetodo().size());
        assertEquals(1, r.getPorModalidad().stream()
                .filter(tm -> tm.getModalidad() == Modalidad.DELIVERY)
                .findFirst().orElseThrow().getCantidad());
        assertEquals(2, r.getTopPlatos().size());
        assertEquals("Arroz con pato", r.getTopPlatos().get(0).getNombre());
        assertEquals(new BigDecimal("42.00"), r.getTopPlatos().get(0).getImporte());

        // Rango sin ventas
        ReporteService.ReporteVentas vacio = reportes.generar(LocalDate.now().minusDays(10), LocalDate.now().minusDays(5));
        assertEquals(0, vacio.getCantidadVentas());
        assertEquals(0, vacio.getTotalVentas().compareTo(BigDecimal.ZERO));

        String csv = reportes.csv(r);
        assertTrue(csv.startsWith("\uFEFFCodigo;Fecha;Cliente;Modalidad;Estado;Pagado;Subtotal;Envio;Descuento;Total"));
        assertTrue(csv.contains(p1.getCodigo()));
        assertTrue(csv.contains(cancelado.getCodigo()));
        assertTrue(csv.contains("Cliente Prueba"));
        assertTrue(csv.contains("Delivery"));
        assertTrue(csv.contains(";NO;"));
    }

    @Test
    void reporteExcluyePedidoDeLaMedianocheSiguiente() {
        caja.abrir(BigDecimal.ZERO, cajero);
        Pedido p = registrarRecojo(platoFondo, 1, null);
        pagos.cobrar(p.getId(), MetodoPago.EFECTIVO, new BigDecimal("50"), null, null, false, cajero);

        // Llevar el pedido exactamente al inicio del día siguiente.
        LocalDate hoy = LocalDate.now();
        LocalDate manana = hoy.plusDays(1);
        p.setFecha(manana.atStartOfDay());
        pedidoRepo.save(p);

        ReporteService.ReporteVentas rHoy = reportes.generar(hoy, hoy);
        assertEquals(0, rHoy.getTotalPedidos());
        assertEquals(0, rHoy.getCantidadVentas());

        ReporteService.ReporteVentas rManana = reportes.generar(manana, manana);
        assertEquals(1, rManana.getTotalPedidos());
        assertEquals(1, rManana.getCantidadVentas());
        assertEquals(new BigDecimal("42.00"), rManana.getTotalVentas());
    }
}
