# El Fogón de Piura – Entrega Final (Proyecto Web)

Sistema web completo para el restaurante **El Fogón de Piura**, desarrollado con Spring Boot, Thymeleaf, Bootstrap 5, MySQL y JPA/Hibernate para el curso **Marcos de Desarrollo Web (UTP)**.

---

## 1. Requisitos del Entorno
- **JDK 17 o superior** (Java 21 soportado)
- **Maven 3.9+** (incluye wrapper `mvnw.cmd`)
- **MySQL 8.x o MariaDB 10.x** (disponible en XAMPP)

---

## 2. Puesta en Marcha Rápida (Exposición)

### Opción 1: Con el lanzador automático
Solo haz doble clic sobre el archivo:
```text
iniciar.bat
```
El script verificará el servicio de MySQL, configurará la variable `JAVA_HOME` y levantará Spring Boot en:
👉 **http://localhost:8080**

### Opción 2: Desde terminal PowerShell
```powershell
$env:JAVA_HOME = "C:\Users\piero\.antigravity\extensions\redhat.java-1.54.0-win32-x64\jre\21.0.10-win32-x86_64"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
.\mvnw.cmd spring-boot:run
```

---

## 3. Módulos y Funcionalidades del Proyecto

| Módulo | Ruta | Descripción |
|---|---|---|
| **Inicio** | `/` | Panel con métricas en tiempo real: platos, disponibles, reservas y pedidos. |
| **Platos** | `/platos` | Listado con buscador dinámico, registro, edición y disponibilidad. |
| **Categorías** | `/categorias` | **Pestañas interactivas**: al hacer clic en una categoría se despliegan de inmediato todos sus platos asociados. |
| **Zonas y Mesas** | `/zonas` | **Control visual de mesas**: muestra cuadrículas de mesas (libres/ocupadas) con acciones rápidas: *Agregar pedido*, *Ver pedido* y *Cobrar*. |
| **Reservas** | `/reservas` | Registro, filtro por estado y validación de capacidad según la zona. |
| **Clientes** | `/clientes` | Mantenimiento de clientes, correos únicos y números de contacto. |
| **Pedidos** | `/pedidos` | Ciclo completo de delivery y salón: registro interactivo con selección de platos y cupones. |
| **Facturación / PDF** | `/pedidos/{id}/comprobante/emitir` | Formulario de validación de identidad (DNI o RUC, nombres/razón social) previo a la generación de **Boleta o Factura en PDF (iText 7)**. |
| **Reportes** | `/reportes/ventas` | Reporte financiero de ventas agrupado por mes y año con totales recaudados. |

---

## 4. Criterios de Evaluación Cubiertos
1. **Cierre de Proceso y Flujo de Venta:** Registro de pedidos, aplicación de cupones, cálculo de totales, cobro, validación de DNI/RUC, emisión de comprobantes en PDF y cambio de estado a `ENTREGADO`.
2. **Navegación Total y Retorno:** Cada una de las páginas posee botones de retorno contextuales (`Volver al inicio` o `Volver`).
3. **Reportes por Período:** Reporte de ventas filtrable por mes y año con indicadores clave.
