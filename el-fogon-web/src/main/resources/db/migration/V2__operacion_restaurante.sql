-- ============================================================
-- El Fogón de Piura · V2: operación real del restaurante
-- Personal con roles, configuración, mesas, cupones avanzados,
-- pagos, caja, comprobantes correlativos y seguimiento de pedidos.
-- Compatible con MySQL 8.x y MariaDB 10.4+
-- ============================================================

-- ---------- Personal del restaurante ----------
CREATE TABLE usuario (
  id_usuario INT AUTO_INCREMENT PRIMARY KEY,
  nombre     VARCHAR(100) NOT NULL,
  correo     VARCHAR(100) NOT NULL UNIQUE,
  contrasena VARCHAR(100) NOT NULL,
  rol        ENUM('ADMIN','CAJA','MOZO','COCINA') NOT NULL,
  activo     BOOLEAN NOT NULL DEFAULT TRUE,
  creado_en  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ---------- Configuración del negocio ----------
CREATE TABLE configuracion (
  id_configuracion  INT PRIMARY KEY,
  nombre_comercial  VARCHAR(100) NOT NULL,
  razon_social      VARCHAR(120) NOT NULL,
  ruc               VARCHAR(11) NOT NULL,
  direccion         VARCHAR(150),
  telefono          VARCHAR(20),
  correo            VARCHAR(100),
  simbolo_moneda    VARCHAR(5) NOT NULL DEFAULT 'S/',
  igv               DECIMAL(5,2) NOT NULL DEFAULT 18.00,
  costo_envio       DECIMAL(8,2) NOT NULL DEFAULT 6.00,
  serie_boleta      VARCHAR(4) NOT NULL DEFAULT 'B001',
  serie_factura     VARCHAR(4) NOT NULL DEFAULT 'F001',
  mensaje_pie       VARCHAR(200),
  actualizado_en    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO configuracion
  (id_configuracion, nombre_comercial, razon_social, ruc, direccion, telefono, correo,
   simbolo_moneda, igv, costo_envio, serie_boleta, serie_factura, mensaje_pie)
VALUES
  (1, 'El Fogón de Piura', 'El Fogón de Piura S.A.C.', '20123456789', 'Av. Grau 456, Piura',
   '073-123456', 'hola@elfogondepiura.pe', 'S/', 18.00, 6.00, 'B001', 'F001',
   '¡Gracias por su preferencia!');

-- ---------- Los clientes ya no inician sesión con contraseña en texto plano ----------
ALTER TABLE cliente MODIFY COLUMN contrasena VARCHAR(100) NULL;

-- ---------- Mesas reales por zona ----------
CREATE TABLE mesa (
  id_mesa    INT AUTO_INCREMENT PRIMARY KEY,
  id_zona    INT NOT NULL,
  numero     INT NOT NULL,
  capacidad  INT NOT NULL DEFAULT 4,
  activo     BOOLEAN NOT NULL DEFAULT TRUE,
  UNIQUE KEY uk_mesa_zona_numero (id_zona, numero),
  CONSTRAINT fk_mesa_zona FOREIGN KEY (id_zona) REFERENCES zona(id_zona)
);

INSERT INTO mesa (id_zona, numero, capacidad)
SELECT z.id_zona, n.num, 4
FROM zona z
JOIN (
  SELECT 1 AS num UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
  UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8
) n
WHERE z.nombre IN ('Salón principal', 'Terraza', 'Zona familiar')
  AND ((z.nombre = 'Salón principal' AND n.num <= 8) OR (z.nombre <> 'Salón principal' AND n.num <= 4));

-- ---------- Cupones con reglas ----------
ALTER TABLE cupon
  ADD COLUMN tipo ENUM('MONTO_FIJO','PORCENTAJE') NOT NULL DEFAULT 'MONTO_FIJO' AFTER descuento,
  ADD COLUMN monto_minimo DECIMAL(8,2) NOT NULL DEFAULT 0.00 AFTER tipo,
  ADD COLUMN descuento_maximo DECIMAL(8,2) NULL AFTER monto_minimo,
  ADD COLUMN fecha_inicio DATE NULL AFTER descuento_maximo,
  ADD COLUMN fecha_fin DATE NULL AFTER fecha_inicio,
  ADD COLUMN usos_maximos INT NULL AFTER fecha_fin,
  ADD COLUMN usos INT NOT NULL DEFAULT 0 AFTER usos_maximos,
  ADD COLUMN activo BOOLEAN NOT NULL DEFAULT TRUE AFTER usos;

INSERT INTO cupon (codigo, descuento, tipo, monto_minimo, descuento_maximo, fecha_inicio, fecha_fin, usos_maximos, usos, activo)
VALUES
  ('BIENVENIDO10', 10.00, 'PORCENTAJE', 30.00, 15.00, NULL, NULL, 200, 0, TRUE),
  ('PIURA20', 20.00, 'MONTO_FIJO', 80.00, NULL, NULL, NULL, 50, 0, TRUE);

-- ---------- Pedidos: mesa, seguimiento, pago, notas y nuevos estados ----------
ALTER TABLE pedido
  MODIFY COLUMN id_cliente INT NULL,
  MODIFY COLUMN estado ENUM('RECIBIDO','EN_PREPARACION','LISTO','EN_CAMINO','ENTREGADO','CANCELADO') NOT NULL DEFAULT 'RECIBIDO',
  ADD COLUMN id_mesa INT NULL AFTER id_cliente,
  ADD COLUMN codigo VARCHAR(12) NULL AFTER id_pedido,
  ADD COLUMN notas VARCHAR(300) NULL AFTER direccion,
  ADD COLUMN metodo_pago_preferido VARCHAR(20) NULL AFTER notas,
  ADD COLUMN origen VARCHAR(10) NOT NULL DEFAULT 'POS' AFTER estado,
  ADD COLUMN pagado BOOLEAN NOT NULL DEFAULT FALSE AFTER origen,
  ADD CONSTRAINT fk_pedido_mesa FOREIGN KEY (id_mesa) REFERENCES mesa(id_mesa);

UPDATE pedido SET codigo = CONCAT('LEG-', LPAD(id_pedido, 6, '0')) WHERE codigo IS NULL;
ALTER TABLE pedido MODIFY COLUMN codigo VARCHAR(12) NOT NULL;
ALTER TABLE pedido ADD UNIQUE KEY uk_pedido_codigo (codigo);
UPDATE pedido SET pagado = TRUE WHERE estado = 'ENTREGADO';

CREATE INDEX ix_pedido_fecha ON pedido (fecha);
CREATE INDEX ix_pedido_estado ON pedido (estado);
CREATE INDEX ix_reserva_fecha ON reserva (fecha);

-- ---------- Nota por línea de pedido ----------
ALTER TABLE detalle_pedido ADD COLUMN nota VARCHAR(150) NULL AFTER precio_unitario;

-- ---------- Sesiones de caja ----------
CREATE TABLE sesion_caja (
  id_sesion_caja INT AUTO_INCREMENT PRIMARY KEY,
  id_usuario     INT NOT NULL,
  fecha_apertura DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  monto_inicial  DECIMAL(8,2) NOT NULL DEFAULT 0.00,
  fecha_cierre   DATETIME NULL,
  monto_esperado DECIMAL(8,2) NULL,
  monto_contado  DECIMAL(8,2) NULL,
  observacion    VARCHAR(200) NULL,
  estado         ENUM('ABIERTA','CERRADA') NOT NULL DEFAULT 'ABIERTA',
  CONSTRAINT fk_sesion_caja_usuario FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario)
);

-- ---------- Pagos ----------
CREATE TABLE pago (
  id_pago        INT AUTO_INCREMENT PRIMARY KEY,
  id_pedido      INT NOT NULL,
  id_usuario     INT NULL,
  id_sesion_caja INT NULL,
  metodo         ENUM('EFECTIVO','TARJETA','YAPE','PLIN','TRANSFERENCIA') NOT NULL,
  monto          DECIMAL(8,2) NOT NULL,
  monto_recibido DECIMAL(8,2) NULL,
  vuelto         DECIMAL(8,2) NOT NULL DEFAULT 0.00,
  propina        DECIMAL(8,2) NOT NULL DEFAULT 0.00,
  referencia     VARCHAR(60) NULL,
  fecha          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_pago_pedido (id_pedido),
  CONSTRAINT fk_pago_pedido FOREIGN KEY (id_pedido) REFERENCES pedido(id_pedido),
  CONSTRAINT fk_pago_usuario FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario),
  CONSTRAINT fk_pago_sesion FOREIGN KEY (id_sesion_caja) REFERENCES sesion_caja(id_sesion_caja)
);

CREATE INDEX ix_pago_fecha ON pago (fecha);

-- ---------- Comprobantes emitidos (correlativos por tipo y serie) ----------
CREATE TABLE comprobante (
  id_comprobante INT AUTO_INCREMENT PRIMARY KEY,
  id_pedido      INT NOT NULL,
  tipo           ENUM('BOLETA','FACTURA') NOT NULL,
  serie          VARCHAR(4) NOT NULL,
  numero         INT NOT NULL,
  tipo_doc       VARCHAR(12) NOT NULL,
  num_doc        VARCHAR(15) NOT NULL,
  nombre_cliente VARCHAR(120) NOT NULL,
  direccion      VARCHAR(150) NULL,
  correo         VARCHAR(100) NULL,
  telefono       VARCHAR(20) NULL,
  subtotal       DECIMAL(8,2) NOT NULL,
  impuesto       DECIMAL(8,2) NOT NULL DEFAULT 0.00,
  envio          DECIMAL(8,2) NOT NULL DEFAULT 0.00,
  descuento      DECIMAL(8,2) NOT NULL DEFAULT 0.00,
  total          DECIMAL(8,2) NOT NULL,
  fecha_emision  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  id_usuario     INT NULL,
  UNIQUE KEY uk_comprobante_pedido (id_pedido),
  UNIQUE KEY uk_comprobante_serie_numero (tipo, serie, numero),
  CONSTRAINT fk_comprobante_pedido FOREIGN KEY (id_pedido) REFERENCES pedido(id_pedido),
  CONSTRAINT fk_comprobante_usuario FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario)
);
