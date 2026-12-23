# El Fogón de Piura — Sistema Web de Restaurante (v3.1)

<p align="center">
  <img src="docs/logo-el-fogon.jpg" alt="Logo El Fogón de Piura" width="260"/>
</p>

Sistema web completo para operar un restaurante real: **carta digital con pedidos en línea**, **control de mesas por zona**, **POS con cupones y pagos**, **pantalla de cocina (KDS)**, **caja con arqueo**, **comprobantes PDF (boleta/factura)**, **reservas**, **reportes con exportación CSV**, **configuración del negocio** y **usuarios con roles**.

Desarrollado con **Spring Boot 3.3.5**, **Spring Security 6**, **Thymeleaf**, **Bootstrap 5**, **Spring Data JPA**, **Flyway** e **iText 7** sobre **MySQL/MariaDB**. Mantiene la identidad visual y la estructura del proyecto original del curso *Marcos de Desarrollo Web (UTP)*, ampliado para uso operativo.

Su interfaz usa el tema *Cálido premium* (tipografías **Fraunces** + **Plus Jakarta Sans**, paleta brasa/dorado/crema) con **navegación lateral** estilo panel profesional: sidebar fijo en PC y menú deslizante en celular/tablet.

---

## 1. Requisitos

- **JDK 17 o superior** (probado con Java 21). En esta máquina ya está instalado **Eclipse Temurin JDK 21** en `C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot`, con `JAVA_HOME` configurado a nivel de usuario; `iniciar.bat` además lo detecta automáticamente.
- **MySQL 8.x o MariaDB 10.x** (XAMPP sirve para desarrollo local)
- **Maven** incluido vía wrapper (`mvnw.cmd` / `./mvnw`)
- Opcional: **Docker + Docker Compose** para levantar todo con un comando

---

## 2. Puesta en marcha rápida

### Opción A — Lanzador automático en Windows

Haz doble clic en `iniciar.bat` (o ejecútalo desde `cmd`). El script:

1. Verifica que MySQL escuche en el puerto 3306; si no, intenta iniciarlo desde XAMPP (`C:\xampp\mysql\bin\mysqld.exe`).
2. Busca un JDK 17+: usa tu `JAVA_HOME` si es válido; si no, detecta solo un JDK de **Eclipse Adoptium (Temurin)** instalado; si no, busca `java` en el `PATH`.
3. Elige el puerto automáticamente: usa **8080** si está libre; si está ocupado por otro programa, usa **8091**.
4. Ejecuta `mvnw.cmd spring-boot:run`.

Luego abre la URL que te indica la consola: **http://localhost:8080** o **http://localhost:8091** (si el 8080 estaba ocupado).

> En el primer arranque Flyway crea las tablas en la base de datos `el_fogon_piura` (la crea vacía si no existe) y carga la configuración, mesas, cupones y platos de ejemplo si la BD está nueva.

### Opción B — Maven desde PowerShell

```powershell
# En esta máquina el JDK 21 (Temurin) ya está instalado:
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot"
.\mvnw.cmd spring-boot:run
```

> Si el puerto 8080 está ocupado por otro programa, agrega antes `$env:PORT = "8091"`.

### Opción C — Docker Compose (aplicación + MySQL 8.4)

```bash
docker compose up --build
```

- Aplicación: **http://localhost:8080**
- MySQL: `localhost:3307` (usuario `elfogon` / contraseña `elfogon123`, BD `el_fogon_piura`)
- Los datos persisten en el volumen `fogon_mysql_data`.
- Variables opcionales: `APP_PORT`, `MYSQL_HOST_PORT`, `DB_PASSWORD`, `MYSQL_ROOT_PASSWORD`, `DEMO_DATA`, `SEED_STAFF`.

```bash
docker compose down          # detener (conserva datos)
docker compose down -v       # detener y borra el volumen de la BD
```

> La imagen se construye en dos etapas (`Dockerfile`): Maven + JDK 17 para compilar y JRE 17 con usuario sin privilegios para ejecutar.

---

## 3. Variables de entorno

| Variable | Valor por defecto | Descripción |
|---|---|---|
| `DB_HOST` | `localhost` | Host de MySQL/MariaDB |
| `DB_PORT` | `3306` | Puerto de MySQL |
| `DB_NAME` | `el_fogon_piura` | Nombre de la base de datos |
| `DB_USER` | `root` | Usuario de la base de datos |
| `DB_PASSWORD` | *(vacío)* | Contraseña de la base de datos |
| `PORT` | `8080` | Puerto HTTP de la aplicación |
| `DEMO_DATA` | `true` | Crea una sesión de caja abierta de ejemplo para `caja@elfogon.pe` si aún no hay sesiones |
| `SEED_STAFF` | `true` | Crea los usuarios de demostración si la tabla `usuario` está vacía |
| `THYMELEAF_CACHE` | `false` | Ponlo en `true` en producción |

Todas se pueden definir en el entorno o en un archivo `.env` junto a `docker-compose.yml` (Docker Compose lo lee automáticamente para las variables sustituidas).

---

## 4. Base de datos y migraciones (Flyway)

- El esquema y los datos se administran con **Flyway** (`src/main/resources/db/migration/`):
  - `V1__esquema_inicial.sql`: esquema y datos del Avance 2 (categorías, platos, clientes, zonas, reservas, pedidos).
  - `V2__operacion_restaurante.sql`: usuarios/roles, configuración, mesas reales, reglas de cupones, pagos, caja, comprobantes y estados de pedido.
- `spring.jpa.hibernate.ddl-auto=none`: Hibernate nunca modifica el esquema por su cuenta.
- **Sobre una base de datos existente del Avance 2** (con pedidos, clientes, etc.): Flyway registra la línea base en `V1` y aplica solo `V2`, conservando los datos. Los clientes antiguos conservan su contraseña en la columna `cliente.contrasena`, que ahora es opcional y ya no se usa para iniciar sesión (son los clientes quienes piden desde la web; el personal usa la tabla `usuario`).
- **Para una instalación limpia** basta con tener la BD vacía (o no tenerla) y arrancar la aplicación: Flyway crea `V1` + `V2` y `DatosIniciales` crea la configuración y los usuarios/platos de ejemplo.
- El archivo `sql/el_fogon_piura.sql` ya **no** contiene `DROP DATABASE`; solo incluye un `CREATE DATABASE IF NOT EXISTS` seguro. El diagrama `docs/modelo_fisico_ER.png` corresponde al Avance 2 (pre-Flyway V2).

> **Importante:** si vas a migrar una BD existente, haz un respaldo antes (`mysqldump`). No borres la tabla `flyway_schema_history`.

---

## 5. Usuarios y roles

### Usuarios de demostración (se crean si `SEED_STAFF=true` y no hay usuarios)

| Rol | Correo | Contraseña inicial |
|---|---|---|
| Administrador | `admin@elfogon.pe` | `admin123` |
| Cajero | `caja@elfogon.pe` | `caja123` |
| Mozo | `mozo@elfogon.pe` | `mozo123` |
| Cocinero | `cocina@elfogon.pe` | `cocina123` |

> ⚠️ **Cambia estas contraseñas antes de usar el sistema en un restaurante real** (menú *Usuarios* o *Mi perfil*). En producción define `SEED_STAFF=false` y crea las cuentas que necesites (o crea las tuyas y cambia las claves de inmediato). Las contraseñas se guardan cifradas con BCrypt.

### Matriz de permisos

| Sección / ruta | ADMIN | CAJA | MOZO | COCINA | Público |
|---|:---:|:---:|:---:|:---:|:---:|
| `/carta`, `/carrito`, `/checkout`, `/pedido/{codigo}`, `/reservar` | ✔ | ✔ | ✔ | ✔ | ✔ |
| `/` (panel), `/perfil` | ✔ | ✔ | ✔ | ✔ | — |
| `/cocina` (KDS) | ✔ | — | — | ✔ | — |
| `/caja` (apertura/cierre/arqueo) | ✔ | ✔ | ✔ | — | — |
| `/mesas`, `/pedidos`, `/clientes` | ✔ | ✔ | ✔ | — | — |
| `/reservas` | ✔ | — | ✔ | — | — |
| `/reportes/ventas`, `/reportes/ventas.csv` | ✔ | ✔ | — | — | — |
| `/platos` (carta y disponibilidad) | ✔ | — | — | ✔ | — |
| `/categorias`, `/zonas`, `/cupones`, `/usuarios`, `/configuracion` | ✔ | — | — | — | — |
| `/api/platos/**`, `/api/categorias/**` (HTTP Basic) | ✔ | — | — | — | — |
| `/api/public/menu` | ✔ | ✔ | ✔ | ✔ | ✔ |
| `/actuator/health`, `/actuator/info` | ✔ | ✔ | ✔ | ✔ | ✔ |

- El acceso no autenticado a páginas privadas redirige a `/login`; sin permisos muestra `/403`.
- La API REST administrativa (`/api/**`) usa **HTTP Basic** y cierra con `401` (sin credenciales) o `403` (sin rol `ADMIN`).
- Los formularios web están protegidos con CSRF; la API REST (`/api/**`) lo omite porque se autentica con Basic por petición.

---

## 6. Módulos y rutas

### Sitio público (sin iniciar sesión)

| Ruta | Descripción |
|---|---|
| `/carta` | Carta digital con categorías, platos disponibles, precios y botón para agregar al carrito. |
| `/carrito` | Carrito de compras: actualizar cantidades, quitar ítems y ver totales. |
| `/checkout` | Registro del pedido: datos del cliente, modalidad (delivery o recojo), dirección, cupón, método de pago preferido, notas y creación del pedido. |
| `/pedido/{codigo}` | Seguimiento del pedido por su código (`P-XXXXXXXX`), con estado y pago. |
| `/reservar` | Formulario público de reserva (zona, fecha, hora, personas, datos de contacto). |
| `/api/public/menu` | Carta en JSON de solo lectura (restaurante, categorías y platos con disponibilidad). |

### Operación del personal

| Módulo | Ruta | Descripción |
|---|---|---|
| **Login / Logout** | `/login`, `/logout` | Sesión del personal. |
| **Panel** | `/` | Métricas en tiempo real: platos, disponibilidad, reservas, pedidos activos/de hoy, caja. |
| **Cocina (KDS)** | `/cocina` | Pedidos activos del más antiguo al más reciente; botones para avanzar estado. |
| **Pedidos** | `/pedidos` | Listado filtrable por estado; detalle, agregar platos, cambiar estado, cobrar, emitir comprobante y eliminar (solo no pagados). |
| **Mesas / Zonas** | `/mesas` | Mesas reales por zona con estado (libre/ocupada); acciones para crear pedido, ver pedido activo y cobrar. `/zonas` administra las zonas. |
| **Caja** | `/caja` | Apertura de sesión, cobros de la sesión, arqueo y cierre, historial de sesiones. |
| **Clientes** | `/clientes` | Mantenimiento de clientes. |
| **Reservas** | `/reservas` | Registro y gestión de reservas (validación de capacidad por zona). |
| **Carta / Platos** | `/platos`, `/categorias` | Platos con buscador, precios, disponibilidad; categorías con sus platos. |
| **Cupones** | `/cupones` | Reglas de cupones (tipo, monto mínimo, tope, fechas, usos, activo). |
| **Usuarios / Perfil** | `/usuarios`, `/perfil` | Cuentas del personal con rol y estado; cambio de contraseña propio. |
| **Configuración** | `/configuracion` | Datos del negocio: razón social, RUC, dirección, teléfono, correo, moneda, IGV, costo de envío, series de boleta/factura, mensaje de pie. |
| **Reportes** | `/reportes/ventas`, `/reportes/ventas.csv` | Ventas por rango: indicadores, por día, modalidad, método de pago, top platos y detalle; exportación CSV. |

### Navegación y tema visual (interfaz renovada)

- **Escritorio (PC):** barra lateral fija con la marca, secciones *Operación* y *Administración* (según rol) y la tarjeta de cuenta al pie, con menú desplegable (mi perfil, carta pública, carrito y cerrar sesión).
- **Celular/tablet:** barra superior delgada con botón de menú ☰ que desliza el mismo menú lateral, más el icono del carrito con su contador.
- **Tema "Cálido premium"** (`src/main/resources/static/css/fogon.css`): paleta brasa/algarrobo/arena/tinta, tipografías Fraunces (títulos) y Plus Jakarta Sans (texto), tarjetas y botones con degradados y sombras suaves, y favicon 🔥.
- Bootstrap, Bootstrap Icons y las fuentes se cargan por CDN (jsdelivr / Google Fonts): la primera carga necesita internet.

---

## 7. Reglas de negocio implementadas

### Pedidos y estados

- Estados: `RECIBIDO → EN_PREPARACION → LISTO → EN_CAMINO → ENTREGADO`, más `CANCELADO`.
- `EN_CAMINO` solo para `DELIVERY`. `ENTREGADO` exige pago previo. `CANCELADO` solo si el pedido **no** está pagado.
- Al cobrar se puede marcar `ENTREGADO` directamente.
- Un pedido pagado no se puede eliminar ni modificar; queda para reportes y comprobantes.
- Una mesa solo puede tener **un pedido activo** (estados que ocupan mesa: `RECIBIDO`, `EN_PREPARACION`, `LISTO`, `EN_CAMINO`). Se pueden **agregar más platos** a un pedido abierto de mesa.
- Código público único `P-XXXXXXXX` para seguimiento.
- Los totales se recalculan siempre en el servidor: `total = subtotal + envío (solo delivery) − descuento`.

### Cupones

- Tipos: `MONTO_FIJO` (soles) o `PORCENTAJE` (% del subtotal).
- Reglas: activo, vigencia desde/hasta (fecha de hoy en `America/Lima`), consumo mínimo (`monto_minimo`), tope de descuento (`descuento_maximo`, aplica a porcentaje), límite de usos (`usos_maximos`).
- El descuento nunca supera el subtotal.
- El contador de usos se incrementa **al registrar el pago**; si el cupón agotó sus usos mientras el pedido estaba abierto, el cobro se rechaza y se debe retirar el cupón.
- Al agregar platos a un pedido, si el cupón deja de cumplir las reglas se retira automáticamente (no bloquea la operación).

### Pagos y caja

- Todo cobro requiere una **sesión de caja abierta** (solo puede haber una a la vez).
- Métodos: `EFECTIVO`, `TARJETA`, `YAPE`, `PLIN`, `TRANSFERENCIA`.
- En efectivo se registra el monto recibido (debe cubrir total + propina) y se calcula el **vuelto**.
- Propina opcional (máx. S/ 999.99).
- El pago guarda pedido, usuario, sesión de caja, método, monto, propina, referencia y fecha.
- **Resumen de caja de la sesión**:
  - `ventas` = suma de montos pagados (sin propina).
  - `propinas` = suma de propinas.
  - `esperadoEnCaja` = `montoInicial` + pagos en **EFECTIVO** (monto + propina). Los pagos por otros medios no entran a la caja física.
- Al cerrar se ingresa el **efectivo contado**, se guarda el esperado, la diferencia y una observación.
- Al cobrar se valida que el pedido no esté ya pagado ni cancelado.

### Comprobantes (PDF)

- Tipos: **Boleta de venta** (`BOLETA`, serie por defecto `B001`) y **Factura** (`FACTURA`, serie `F001`), configurables en `/configuracion`.
- Numeración correlativa por tipo + serie (`B001-00000001`, `F001-00000001`, …), sin saltos ni duplicados; un pedido tiene a lo sumo un comprobante (si ya existe, se devuelve el mismo).
- Validaciones: boleta con DNI (8 dígitos), CE o Pasaporte (4-12 alfanuméricos); factura obligatoriamente con RUC de 11 dígitos que empiece con 10 o 20 y con dirección fiscal. Correo válido si se ingresa. No se emite para pedidos cancelados.
- El **IGV (18% por defecto) está incluido** en los precios de venta: `impuesto = total − total / (1 + IGV/100)`.
- El PDF (iText 7) muestra datos del negocio, cliente, ítems, subtotal, envío, descuento, total, IGV incluido, método de pago, propina/vuelto en efectivo y pie configurable.

### Reportes

- `/reportes/ventas` (y el enlace legado `/pedidos/reportes`): filtro por rango de fechas (desde/hasta); indicadores de ventas pagadas, cantidad de ventas, ticket promedio, pedidos cancelados, propinas; ventas **por día**, **por modalidad** (Salón, Delivery, Recojo), **cobros por método de pago**, **top 10 platos más vendidos** y detalle de pedidos del rango. La fuente de verdad de las ventas son los pedidos pagados (no cancelados) por su fecha.
- `/reportes/ventas.csv`: exportación del rango en CSV con BOM UTF-8 y separador `;` (columnas: Código, Fecha, Cliente, Modalidad, Estado, Pagado, Subtotal, Envío, Descuento, Total; números con punto decimal).
- El rango incluye la fecha inicial y excluye la medianoche del día siguiente al final.

### Reservas y clientes

- Reserva con zona, fecha, hora, cantidad de personas y contacto; se valida la capacidad de la zona.
- Los clientes se guardan con correo único y teléfono.

---

## 8. API REST

### Pública (sin autenticación)

```bash
curl http://localhost:8080/api/public/menu
```

```json
{
  "restaurante": { "nombre": "El Fogón de Piura", "simboloMoneda": "S/", "costoEnvio": 6.00, "direccion": "..." },
  "categorias": [
    { "id": 1, "nombre": "Entradas", "platos": [
      { "id": 1, "nombre": "Ceviche", "descripcion": "...", "precio": 28.00, "disponible": true }
    ] }
  ]
}
```

### Administrativa (HTTP Basic, rol `ADMIN`)

```bash
# Listar / buscar platos
curl -u admin@elfogon.pe:admin123 http://localhost:8080/api/platos
curl -u admin@elfogon.pe:admin123 "http://localhost:8080/api/platos?q=ceviche"

# Crear un plato
curl -u admin@elfogon.pe:admin123 -H "Content-Type: application/json" \
  -X POST http://localhost:8080/api/platos \
  -d '{"nombre":"Seco de res","descripcion":"Con frejoles","precio":32.00,"disponible":true,"categoria":{"id":1}}'

# Actualizar / eliminar
curl -u admin@elfogon.pe:admin123 -H "Content-Type: application/json" \
  -X PUT http://localhost:8080/api/platos/1 \
  -d '{"nombre":"Seco de res","descripcion":"Con frejoles","precio":34.00,"disponible":true,"categoria":{"id":1}}'
curl -u admin@elfogon.pe:admin123 -X DELETE http://localhost:8080/api/platos/1
```

- `GET /api/categorias`, `GET /api/categorias/{id}`.
- Respuestas: `200/201/204`; `400` reglas de negocio; `401` sin credenciales; `403` sin rol `ADMIN`; `404` no existe; `409` si un plato está en pedidos y no se puede eliminar.

### Salud

```bash
curl http://localhost:8080/actuator/health
```

---

## 9. Pruebas

```powershell
.\mvnw.cmd test
```

- **33 pruebas** con JUnit 5, Mockito, Spring Boot Test y MockMvc sobre **H2 en modo MySQL** (no necesitas MySQL levantado):
  - `CuponServiceTest` (8): reglas y validaciones de cupones.
  - `OperacionRestauranteIntegrationTest` (14): pedidos, mesas, delivery, cupones, pagos, caja, comprobantes PDF, reportes y CSV.
  - `SecurityWebTest` (11): acceso público, login/logout, Basic Auth, CSRF y matriz de roles.
- Configuración de pruebas en `src/test/resources/application.properties` (H2, Flyway desactivado, sin datos demo).

---

## 10. Puesta en producción (checklist)

1. **Base de datos:** crea un usuario dedicado con permisos solo sobre `el_fogon_piura` (no uses `root`) y define `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`. Respalda periódicamente (`mysqldump`).
2. **Usuarios:** define `SEED_STAFF=false` y `DEMO_DATA=false`; crea el administrador y el personal con contraseñas fuertes. Si arrancaste con los datos demo, cambia inmediatamente todas las contraseñas.
3. **Sesión y HTTP:** publica la aplicación detrás de un proxy inverso con **HTTPS** (Nginx, Caddy, Apache o el balanceador del proveedor). La cookie de sesión debe viajar solo por HTTPS; si lo configuras, activa `server.servlet.session.cookie.secure=true` y `server.forward-headers-strategy=framework`.
4. **Rendimiento:** `THYMELEAF_CACHE=true`, `DEMO_DATA=false`, `SEED_STAFF=false`; asigna memoria al JVM (`JAVA_OPTS=-Xms256m -Xmx512m` según carga).
5. **Datos iniciales del negocio:** revisa `/configuracion` (RUC, razón social, dirección, series de boleta/factura, IGV, costo de envío, moneda) y `/categorias`, `/platos`, `/zonas`, `/mesas`, `/cupones`.
6. **Respaldo y monitoreo:** programa copias de la BD y revisa `/actuator/health` desde el monitor. Los logs van a consola (`docker compose logs -f app`).
7. **Zona horaria:** la aplicación usa `America/Lima` para fechas de negocio y conexión JDBC.

### Limitaciones y pendientes conocidos (importante)

- **Facturación electrónica SUNAT:** los comprobantes son PDFs internos con numeración correlativa y formato de boleta/factura; **no** se firman digitalmente ni se envían a SUNAT/OSE. Para cumplir con SUNAT hay que integrar un PSE/OSE o implementar UBL 2.1 + firma digital + envío y consulta de CDR.
- **Pasarela de pagos en línea:** los métodos `TARJETA`, `YAPE`, `PLIN` y `TRANSFERENCIA` registran el cobro en caja (pago presencial/confirmado manualmente); no hay integración automática con una pasarela (Niubiz, Culqi, Mercado Pago, etc.).
- **Notificaciones:** no se envían correos, SMS ni WhatsApp automáticos (confirmación de pedido/reserva, comprobantes). El seguimiento es por la página `/pedido/{codigo}`.
- **Delivery:** no hay asignación de repartidores ni seguimiento GPS.
- **Multi-sucursal / multi-caja:** una sola caja abierta a la vez y un solo local por instalación.
- **Kardex/inventario:** el control de stock de insumos no está implementado; solo disponibilidad del plato.
- **Facturación electrónica y gateway pagos** son los dos pendientes principales antes de cobrar con tarjeta automatizada o emitir comprobantes válidos ante SUNAT.

---

## 11. Estructura del proyecto

```text
el-fogon-web/
├── Dockerfile
├── docker-compose.yml
├── iniciar.bat
├── pom.xml
├── src/main/java/pe/elfogon/web/
│   ├── config/        SecurityConfig, DatosIniciales (usuarios demo, BCrypt)
│   ├── controller/    Vistas Thymeleaf + PublicApiController + rest/ (API Basic)
│   ├── form/          Formularios con validación (Bean Validation)
│   ├── model/         Entidades JPA (Pedido, Mesa, Pago, SesionCaja, Comprobante, …)
│   ├── repository/    Spring Data JPA
│   └── service/       Reglas de negocio (Pedido, Cupón, Pago, Caja, Comprobante, PDF, Reportes…)
├── src/main/resources/
│   ├── application.properties
│   ├── db/migration/  V1__esquema_inicial.sql, V2__operacion_restaurante.sql
│   ├── static/css/fogon.css
│   └── templates/     Vistas Thymeleaf (Bootstrap 5)
├── src/test/          Pruebas unitarias, de integración y de seguridad
├── sql/el_fogon_piura.sql   (nota segura; ya no borra la BD)
└── docs/              Diagrama del Avance 2 (referencia histórica)
```

---

## 12. Solución rápida de problemas

- **`Port 8080 was already in use`**: `iniciar.bat` ya lo resuelve solo (cambia a 8091 automáticamente). Si ejecutas Maven a mano, define `$env:PORT="8091"` (o `docker compose` con `APP_PORT=8091`).
- **`JAVA_HOME not found` / no encuentra Java**: usa `iniciar.bat` (detecta el JDK de Temurin instalado) o define `JAVA_HOME` apuntando a `C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot`.
- **`Access denied for user`**: revisa `DB_USER`/`DB_PASSWORD`; en XAMPP el usuario suele ser `root` sin contraseña.
- **`No hay una caja abierta`**: entra a `/caja` y abre una sesión con el monto inicial antes de cobrar.
- **No aparecen los usuarios demo**: solo se crean si `SEED_STAFF=true` y la tabla `usuario` está vacía.
- **`Flyway detected applied migration ...`**: no edites migraciones ya aplicadas; crea una nueva `V3__...sql`. Para desarrollo local puedes respaldar y reinstalar la BD, pero **nunca** borres datos en producción.