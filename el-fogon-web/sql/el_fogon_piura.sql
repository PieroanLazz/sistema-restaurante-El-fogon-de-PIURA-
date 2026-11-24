-- ============================================================
-- El Fogón de Piura - Base de datos (Avance 2)
-- ============================================================
DROP DATABASE IF EXISTS el_fogon_piura;
CREATE DATABASE el_fogon_piura CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE el_fogon_piura;
SET NAMES utf8mb4;
SET CHARACTER SET utf8mb4;

CREATE TABLE categoria (
  id_categoria INT AUTO_INCREMENT PRIMARY KEY,
  nombre       VARCHAR(40) NOT NULL UNIQUE
);

CREATE TABLE plato (
  id_plato     INT AUTO_INCREMENT PRIMARY KEY,
  id_categoria INT NOT NULL,
  nombre       VARCHAR(80) NOT NULL,
  descripcion  VARCHAR(200),
  precio       DECIMAL(8,2) NOT NULL CHECK (precio > 0),
  disponible   BOOLEAN NOT NULL DEFAULT TRUE,
  FOREIGN KEY (id_categoria) REFERENCES categoria(id_categoria)
);

CREATE TABLE cliente (
  id_cliente INT AUTO_INCREMENT PRIMARY KEY,
  nombre     VARCHAR(100) NOT NULL,
  correo     VARCHAR(100) NOT NULL UNIQUE,
  contrasena VARCHAR(100) NOT NULL,
  telefono   VARCHAR(15)
);

CREATE TABLE zona (
  id_zona   INT AUTO_INCREMENT PRIMARY KEY,
  nombre    VARCHAR(40) NOT NULL UNIQUE,
  capacidad INT NOT NULL
);

CREATE TABLE reserva (
  id_reserva    INT AUTO_INCREMENT PRIMARY KEY,
  id_cliente    INT NOT NULL,
  id_zona       INT NOT NULL,
  fecha         DATE NOT NULL,
  hora          TIME NOT NULL,
  num_personas  INT NOT NULL CHECK (num_personas > 0),
  nota          VARCHAR(200),
  estado        ENUM('PENDIENTE','CONFIRMADA','CANCELADA') NOT NULL DEFAULT 'PENDIENTE',
  FOREIGN KEY (id_cliente) REFERENCES cliente(id_cliente),
  FOREIGN KEY (id_zona)    REFERENCES zona(id_zona)
);

CREATE TABLE cupon (
  id_cupon  INT AUTO_INCREMENT PRIMARY KEY,
  codigo    VARCHAR(20) NOT NULL UNIQUE,
  descuento DECIMAL(8,2) NOT NULL
);

CREATE TABLE pedido (
  id_pedido  INT AUTO_INCREMENT PRIMARY KEY,
  id_cliente INT NOT NULL,
  id_cupon   INT NULL,
  fecha      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  modalidad  ENUM('DELIVERY','RECOJO','MESA') NOT NULL,
  direccion  VARCHAR(150),
  subtotal   DECIMAL(8,2) NOT NULL,
  envio      DECIMAL(8,2) NOT NULL DEFAULT 0,
  descuento  DECIMAL(8,2) NOT NULL DEFAULT 0,
  total      DECIMAL(8,2) NOT NULL,
  estado     ENUM('RECIBIDO','EN_PREPARACION','EN_CAMINO','ENTREGADO') NOT NULL DEFAULT 'RECIBIDO',
  FOREIGN KEY (id_cliente) REFERENCES cliente(id_cliente),
  FOREIGN KEY (id_cupon)   REFERENCES cupon(id_cupon)
);

CREATE TABLE detalle_pedido (
  id_pedido       INT,
  id_plato        INT,
  cantidad        INT NOT NULL CHECK (cantidad > 0),
  precio_unitario DECIMAL(8,2) NOT NULL,
  PRIMARY KEY (id_pedido, id_plato),
  FOREIGN KEY (id_pedido) REFERENCES pedido(id_pedido) ON DELETE CASCADE,
  FOREIGN KEY (id_plato)  REFERENCES plato(id_plato)
);

-- ------------------------- DATOS DE PRUEBA -------------------------
INSERT INTO categoria (nombre) VALUES ('Entradas'),('Marinos'),('Criollos'),('Bebidas'),('Postres');

INSERT INTO plato (id_categoria,nombre,descripcion,precio) VALUES
(1,'Tamal verde piurano','Maíz tierno, culantro y ají amarillo.',12.00),
(1,'Yuquitas con chimbombo','Yuca frita, queso fresco y chorizo piurano.',15.00),
(2,'Cebiche norteño','Pescado del día y limón de Chulucanas.',28.00),
(2,'Arroz con mariscos','Mariscos frescos, culantro y ají panca.',30.00),
(2,'Sudado de pescado','En salsa de tomate, cebolla y culantro.',26.00),
(3,'Seco de cabrito','Cabrito norteño con frejol zarandaja.',32.00),
(3,'Seco de chavelo','Carne seca deshilachada, plátano y yuca.',29.00),
(4,'Chicha de jora','Preparación tradicional, jarra 1L.',14.00);

INSERT INTO cliente (nombre,correo,contrasena,telefono) VALUES
('Piero Lazo','piero@correo.com','1234','987654321'),
('María Rojas','maria@correo.com','1234','955111222'),
('Carlos Vega','carlos@correo.com','1234','944333555');

INSERT INTO zona (nombre,capacidad) VALUES ('Salón principal',30),('Terraza',15),('Zona familiar',15);

INSERT INTO reserva (id_cliente,id_zona,fecha,hora,num_personas,nota,estado) VALUES
(1,2,'2026-10-10','13:00:00',4,'Cumpleaños','CONFIRMADA'),
(2,1,'2026-10-11','20:00:00',2,NULL,'PENDIENTE');

INSERT INTO cupon (codigo,descuento) VALUES ('FOGON5',5.00);

INSERT INTO pedido (id_cliente,id_cupon,modalidad,direccion,subtotal,envio,descuento,total,estado)
VALUES (1,1,'DELIVERY','Av. Grau 123, Piura',74.00,6.00,5.00,75.00,'EN_PREPARACION');

INSERT INTO detalle_pedido VALUES (1,3,1,28.00),(1,6,1,32.00),(1,8,1,14.00);
